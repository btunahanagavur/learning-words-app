package com.snapword.app.data.repository

import com.snapword.app.data.local.PackStore
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.BackupPack
import com.snapword.app.domain.BackupPackReview
import com.snapword.app.domain.BackupPackWord
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackPreviewItem
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackSummary
import com.snapword.app.domain.PackSyncMark
import com.snapword.app.domain.PackTextParser
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.classroom.ClassPack
import com.snapword.app.domain.classroom.ClassQr
import com.snapword.app.domain.classroom.ClassResultRecord
import com.snapword.app.domain.classroom.ClassroomHelper
import com.snapword.app.domain.classroom.StudentResult
import com.snapword.app.domain.study.ExamPlanner
import com.snapword.app.platform.ioDispatcher
import com.snapword.app.platform.nowMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

/**
 * Kullanıcı kelime paketleri için depo.
 * Paket verileri günlük `words` ve `reviews` tablolarından tamamen ayrı tutulur.
 */
class PackRepository(
    private val store: PackStore,
    private val txRunner: TransactionRunner = DirectTransactionRunner
) {
    fun observePackReviewDays(): Flow<List<String>> = store.observePackReviewDays()
    fun observePackDailyStats(): Flow<List<com.snapword.app.data.local.DailyReviewStat>> = store.observePackDailyStats()

    private suspend fun markPack(packId: Long, now: Long) {
        val uid = store.getPackById(packId)?.uid.orEmpty()
        if (uid.isNotBlank()) store.putSyncMarks(listOf(PackSyncMark(PackSyncMark.pack(uid), updatedAt = now)))
    }

    private suspend fun markWords(packId: Long, wordKeys: Collection<String>, now: Long, content: Boolean = false, srs: Boolean = false) {
        val uid = store.getPackById(packId)?.uid.orEmpty()
        if (uid.isBlank() || wordKeys.isEmpty()) return
        store.putSyncMarks(wordKeys.flatMap { k ->
            listOfNotNull(
                if (content) PackSyncMark(PackSyncMark.content(uid, k), updatedAt = now) else null,
                if (srs) PackSyncMark(PackSyncMark.srs(uid, k), updatedAt = now) else null
            )
        })
    }

    fun observeClassResults(classId: String): Flow<List<ClassResultRecord>> = store.observeClassResults(classId)

    suspend fun getClassResultsOnce(classId: String): List<ClassResultRecord> = withContext(ioDispatcher) {
        store.getClassResultsOnce(classId)
    }

    suspend fun createClassPackFromQr(
        classPack: ClassPack,
        previewItems: List<PackPreviewItem>,
        srcLang: String = "en",
        dstLang: String = "tr",
        now: Long = nowMillis()
    ): Long = withContext(ioDispatcher) {
        val metaByKey = previewItems.associateBy { SearchFold.normalizeKey(it.word) }
        txRunner.run {
            val packId = store.insertPack(
                Pack(
                    name = classPack.name.trim().ifEmpty { "Sınıf paketi" },
                    srcLang = srcLang.ifBlank { "en" },
                    dstLang = dstLang.ifBlank { "tr" },
                    createdAt = now,
                    classId = classPack.id,
                    uid = generatePackUid()
                )
            )
            val words = classPack.words.mapIndexed { idx, (word, meaning) ->
                val cleanWord = word.trim()
                val key = SearchFold.normalizeKey(cleanWord)
                val meta = metaByKey[key]
                PackWord(
                    packId = packId,
                    position = idx,
                    word = cleanWord,
                    wordKey = key,
                    meaning = meaning.trim(),
                    phonetic = meta?.phonetic?.trim().orEmpty(),
                    partOfSpeech = meta?.partOfSpeech?.trim().orEmpty(),
                    exampleSource = meta?.exampleSource?.trim().orEmpty(),
                    exampleTarget = meta?.exampleTarget?.trim().orEmpty(),
                    dueAt = 0L
                )
            }
            if (words.isNotEmpty()) {
                store.insertPackWords(words)
            }
            packId
        }
    }

    suspend fun enableClassModeOnPack(packId: Long): ClassPack = withContext(ioDispatcher) {
        txRunner.run {
            val pack = store.getPackById(packId)
                ?: throw IllegalArgumentException("Paket bulunamadı.")
            val words = store.getPackWordsOnce(packId)
                .sortedWith(compareBy<PackWord> { it.position }.thenBy { it.id })
            require(words.size in 1..ClassQr.MAX_WORDS) {
                "Bir sınıf paketi 1 ile ${ClassQr.MAX_WORDS} kelime arasında olmalı."
            }
            val pairs = words.map { it.word to it.meaning }
            val cid = ClassQr.packId(pairs)
            store.updatePackClassId(packId, cid)
            markPack(packId, nowMillis())
            ClassPack(id = cid, name = pack.name, words = pairs)
        }
    }

    suspend fun saveScannedStudentResult(
        packId: Long,
        qrText: String,
        now: Long = nowMillis()
    ): StudentResult? = withContext(ioDispatcher) {
        val pack = store.getPackById(packId) ?: return@withContext null
        if (pack.classId.isBlank()) return@withContext null
        val words = store.getPackWordsOnce(packId)
        val classPack = ClassroomHelper.toClassPack(pack, words)
        val result = ClassQr.decodeResult(qrText.trim(), classPack) ?: return@withContext null
        store.upsertClassResult(
            ClassResultRecord(
                classId = classPack.id,
                number = result.number,
                payload = ClassQr.encodeResult(result),
                scannedAt = now
            )
        )
        result
    }

    fun observePackSummaries(nowProvider: () -> Long = { nowMillis() }): Flow<List<PackSummary>> =
        combine(store.observePacks(), store.observeAllPackWords()) { packs, allWords ->
            val now = nowProvider()
            val today = ExamPlanner.epochDayOf(now)
            val startOfToday = ExamPlanner.startOfEpochDayMillis(today)
            val byPack = allWords.groupBy { it.packId }
            packs.map { pack ->
                val words = byPack[pack.id].orEmpty()
                val dueReviews = words.count { !it.isUnseen && it.dueAt <= now }
                val unseen = words.count { it.isUnseen }
                val activeExam = pack.examDay > today
                val plan = if (activeExam) {
                    ExamPlanner.plan(
                        unseen = unseen,
                        today = today,
                        examDay = pack.examDay,
                        startDay = pack.examStartDay.takeIf { it > 0L } ?: today,
                        chosenPerDay = pack.dailyNew
                    )
                } else null
                val introducedToday = if (activeExam || pack.dailyNew > 0) {
                    store.countPackWordsIntroducedSince(pack.id, startOfToday)
                } else 0
                val newToday = if (plan != null) {
                    minOf(unseen, (plan.newPerDay - introducedToday).coerceAtLeast(0))
                } else if (pack.dailyNew > 0) {
                    minOf(unseen, (pack.dailyNew - introducedToday).coerceAtLeast(0))
                } else unseen
                val dueTotal = if (plan != null || pack.dailyNew > 0) dueReviews + newToday else words.count { it.dueAt <= now }
                PackSummary(
                    pack = pack,
                    totalCount = words.size,
                    studiedCount = words.count { !it.isUnseen },
                    learnedCount = words.count { it.learned },
                    dueCount = dueTotal,
                    unseenCount = unseen,
                    examPlan = plan,
                    dueReviewsCount = dueReviews,
                    newTodayCount = newToday,
                    introducedTodayCount = introducedToday
                )
            }
        }

    suspend fun setPackExamDate(packId: Long, examDay: Long, now: Long = nowMillis()) = withContext(ioDispatcher) {
        val today = ExamPlanner.epochDayOf(now)
        txRunner.run {
            if (examDay <= today) {
                store.updatePackExam(packId, 0L, 0L)
            } else {
                store.updatePackExam(packId, examDay, today)
            }
            markPack(packId, now)
        }
    }

    /** Kullanıcının seçtiği günlük yeni kelime sayısı. 0 otomatik hesaba döner. */
    suspend fun setPackDailyNew(packId: Long, dailyNew: Int, now: Long = nowMillis()) = withContext(ioDispatcher) {
        txRunner.run {
            store.updatePackDailyNew(packId, dailyNew.coerceIn(0, ExamPlanner.MAX_CHOSEN_PER_DAY))
            markPack(packId, now)
        }
    }

    suspend fun countPackWordsIntroducedToday(packId: Long, now: Long = nowMillis()): Int = withContext(ioDispatcher) {
        val startOfToday = ExamPlanner.startOfEpochDayMillis(ExamPlanner.epochDayOf(now))
        store.countPackWordsIntroducedSince(packId, startOfToday)
    }

    suspend fun estimateUserSecondsPerAnswer(packId: Long, now: Long = nowMillis()): Double? = withContext(ioDispatcher) {
        val packReviews = store.getPackReviewsForPackOnce(packId)
        val source = if (packReviews.size >= ExamPlanner.MIN_SPEED_SAMPLES) packReviews else store.getAllPackReviewsOnce()
        ExamPlanner.estimateSecondsPerAnswer(source.map { it.reviewedAt }, now)
    }

    fun observePackWords(packId: Long): Flow<List<PackWord>> = store.observePackWords(packId)

    suspend fun getPacksOnce(): List<Pack> = withContext(ioDispatcher) { store.getPacksOnce() }

    suspend fun getPackById(id: Long): Pack? = withContext(ioDispatcher) { store.getPackById(id) }

    suspend fun findPackByName(name: String): Pack? = withContext(ioDispatcher) {
        val target = name.trim()
        if (target.isEmpty()) return@withContext null
        store.findPackByName(target)
            ?: store.getPacksOnce().firstOrNull { SearchFold.normalizeKey(it.name) == SearchFold.normalizeKey(target) }
    }

    suspend fun getPackWordsOnce(packId: Long): List<PackWord> = withContext(ioDispatcher) {
        store.getPackWordsOnce(packId)
    }

    suspend fun getPackWordById(id: Long): PackWord? = withContext(ioDispatcher) {
        store.getPackWordById(id)
    }

    suspend fun createPackWithPreview(
        name: String,
        items: List<PackPreviewItem>,
        srcLang: String = "en",
        dstLang: String = "tr",
        now: Long = nowMillis()
    ): Long = withContext(ioDispatcher) {
        val cleanName = name.trim().ifEmpty { "Yeni Paket" }
        txRunner.run {
            val packId = store.insertPack(
                Pack(
                    name = cleanName,
                    srcLang = srcLang.ifBlank { "en" },
                    dstLang = dstLang.ifBlank { "tr" },
                    createdAt = now,
                    uid = generatePackUid()
                )
            )
            val seen = HashSet<String>()
            val words = mutableListOf<PackWord>()
            for (item in items) {
                val word = item.word.trim()
                if (word.isEmpty()) continue
                val key = SearchFold.normalizeKey(word)
                if (key.isEmpty() || !seen.add(key)) continue
                if (words.size >= PackTextParser.MAX_WORDS_PER_PACK) break
                words.add(
                    PackWord(
                        packId = packId,
                        position = words.size,
                        word = word,
                        wordKey = key,
                        meaning = item.meaning.trim(),
                        phonetic = item.phonetic.trim(),
                        partOfSpeech = item.partOfSpeech.trim(),
                        exampleSource = item.exampleSource.trim(),
                        exampleTarget = item.exampleTarget.trim(),
                        dueAt = 0L
                    )
                )
            }
            if (words.isNotEmpty()) {
                store.insertPackWords(words)
            }
            packId
        }
    }

    suspend fun createPackWithWords(
        name: String,
        lines: List<PackLine>,
        srcLang: String = "en",
        dstLang: String = "tr",
        now: Long = nowMillis()
    ): Long = createPackWithPreview(
        name = name,
        items = lines.map {
            PackPreviewItem(
                word = it.word,
                wordKey = SearchFold.normalizeKey(it.word),
                meaning = it.meaning,
                exampleSource = it.example,
                exampleTarget = it.exampleMeaning
            )
        },
        srcLang = srcLang,
        dstLang = dstLang,
        now = now
    )

    suspend fun createPackFromNotebookWords(
        name: String,
        entries: List<WordEntry>,
        now: Long = nowMillis()
    ): Long = createPackWithPreview(
        name = name,
        items = entries.map { e ->
            PackPreviewItem(
                word = e.word,
                wordKey = SearchFold.normalizeKey(e.word),
                meaning = e.turkish,
                phonetic = e.phonetic,
                partOfSpeech = e.partOfSpeech,
                exampleSource = e.exampleEn,
                exampleTarget = e.exampleTr
            )
        },
        now = now
    )

    suspend fun addWordsToPack(
        packId: Long,
        items: List<PackPreviewItem>
    ): Int = withContext(ioDispatcher) {
        txRunner.run {
            val pack = store.getPackById(packId)
            if (pack != null && pack.classId.isNotBlank()) {
                throw IllegalStateException("Sınıf paketindeki kelimelerin sırası değiştirilemez.")
            }
            val existing = store.getPackWordsOnce(packId)
            val existingKeys = existing.mapTo(HashSet()) { it.wordKey }
            var nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
            val toInsert = mutableListOf<PackWord>()
            for (item in items) {
                if (existing.size + toInsert.size >= PackTextParser.MAX_WORDS_PER_PACK) break
                val word = item.word.trim()
                if (word.isEmpty()) continue
                val key = SearchFold.normalizeKey(word)
                if (key.isEmpty() || !existingKeys.add(key)) continue
                toInsert.add(
                    PackWord(
                        packId = packId,
                        position = nextPos++,
                        word = word,
                        wordKey = key,
                        meaning = item.meaning.trim(),
                        phonetic = item.phonetic.trim(),
                        partOfSpeech = item.partOfSpeech.trim(),
                        exampleSource = item.exampleSource.trim(),
                        exampleTarget = item.exampleTarget.trim(),
                        dueAt = 0L
                    )
                )
            }
            if (toInsert.isNotEmpty()) {
                store.insertPackWords(toInsert)
                markWords(packId, toInsert.map { it.wordKey }, nowMillis(), content = true)
            }
            toInsert.size
        }
    }

    /**
     * Aynı paket tekrar içe aktarıldığında ("Güncelle") ilerlemeyi ve tekrar geçmişini korur;
     * eşleşen kelimelerde yalnızca boş/güncellenebilir alanları günceller, yeni kelimeleri sona ekler.
     */
    suspend fun updatePackPreservingProgress(
        packId: Long,
        lines: List<PackLine>
    ): Pair<Int, Int> = withContext(ioDispatcher) {
        txRunner.run {
            val pack = store.getPackById(packId)
            if (pack != null && pack.classId.isNotBlank()) {
                throw IllegalStateException("Sınıf paketindeki kelimelerin sırası değiştirilemez.")
            }
            val existing = store.getPackWordsOnce(packId).associateBy { it.wordKey }.toMutableMap()
            var nextPos = (existing.values.maxOfOrNull { it.position } ?: -1) + 1
            var added = 0
            var updated = 0
            val toInsert = mutableListOf<PackWord>()
            for (line in lines) {
                val word = line.word.trim()
                if (word.isEmpty()) continue
                val key = SearchFold.normalizeKey(word)
                if (key.isEmpty()) continue
                val current = existing[key]
                if (current != null) {
                    val newMeaning = current.meaning.ifBlank { line.meaning.trim() }
                    val newEx = current.exampleSource.ifBlank { line.example.trim() }
                    val newExTr = current.exampleTarget.ifBlank { line.exampleMeaning.trim() }
                    if (newMeaning != current.meaning || newEx != current.exampleSource || newExTr != current.exampleTarget) {
                        store.updatePackWord(
                            current.copy(
                                meaning = newMeaning,
                                exampleSource = newEx,
                                exampleTarget = newExTr
                            )
                        )
                        updated++
                        markWords(packId, listOf(key), nowMillis(), content = true)
                    }
                } else if (existing.size + toInsert.size < PackTextParser.MAX_WORDS_PER_PACK) {
                    val created = PackWord(
                        packId = packId,
                        position = nextPos++,
                        word = word,
                        wordKey = key,
                        meaning = line.meaning.trim(),
                        exampleSource = line.example.trim(),
                        exampleTarget = line.exampleMeaning.trim(),
                        dueAt = 0L
                    )
                    existing[key] = created
                    toInsert.add(created)
                    added++
                }
            }
            if (toInsert.isNotEmpty()) {
                store.insertPackWords(toInsert)
                markWords(packId, toInsert.map { it.wordKey }, nowMillis(), content = true)
            }
            added to updated
        }
    }

    suspend fun renamePack(packId: Long, newName: String) = withContext(ioDispatcher) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) {
            txRunner.run {
                store.updatePackName(packId, clean)
                markPack(packId, nowMillis())
            }
        }
    }

    suspend fun deletePack(packId: Long) = withContext(ioDispatcher) {
        txRunner.run {
            val uid = store.getPackById(packId)?.uid.orEmpty()
            store.deletePackCascade(packId)
            if (uid.isNotBlank()) store.putSyncMarks(listOf(PackSyncMark(PackSyncMark.pack(uid), deletedAt = nowMillis())))
        }
    }

    suspend fun resetProgress(packId: Long, now: Long = nowMillis()) = withContext(ioDispatcher) {
        txRunner.run {
            store.resetPackProgress(packId, now)
            markWords(packId, store.getPackWordsOnce(packId).map { it.wordKey }, now, srs = true)
        }
    }

    /**
     * Seçilen paket kelimelerini günlük deftere sıfırdan ekler;
     * paketteki kopya ve ilerleme olduğu gibi kalır, defterde zaten varsa dokunmaz.
     */
    suspend fun copyWordsToNotebook(
        packWords: List<PackWord>,
        wordRepository: WordRepository,
        now: Long = nowMillis()
    ): Int = withContext(ioDispatcher) {
        var added = 0
        for (pw in packWords) {
            if (pw.meaning.isBlank()) continue
            val existing = wordRepository.findByWord(pw.word)
            if (existing != null) continue
            val entry = WordEntry(
                word = pw.word,
                phonetic = pw.phonetic,
                partOfSpeech = pw.partOfSpeech,
                turkish = pw.meaning,
                exampleEn = pw.exampleSource,
                exampleTr = pw.exampleTarget,
                learned = false,
                lookupCount = 1,
                createdAt = now,
                updatedAt = now,
                srsInterval = 0,
                srsEase = Srs.DEFAULT_EASE,
                srsReps = 0,
                dueAt = now,
                lastReviewedAt = 0L,
                correctCount = 0,
                wrongCount = 0,
                enrichState = WordEntry.ENRICH_DONE
            )
            val inserted = wordRepository.insertManualIfAbsent(entry)
            if (inserted) added++
        }
        added
    }

    suspend fun applyPackReview(
        packId: Long,
        wordId: Long,
        grade: Srs.Grade,
        practiceMode: Boolean,
        now: Long = nowMillis()
    ): WordEntry = withContext(ioDispatcher) {
        txRunner.run {
            val current = store.getPackWordById(wordId)
                ?: throw IllegalStateException("Paket kelimesi bulunamadı.")
            if (current.packId != packId) {
                throw IllegalStateException("Kelime bu pakete ait değil.")
            }
            if (practiceMode) {
                // "Yine de çalış": tekrar tarihlerini ve SRS ilerlemesini değiştirmez.
                return@run current.toWordEntry()
            }
            val pack = store.getPackById(packId)
            val r = Srs.schedule(current.toWordEntry(), grade, now)
            var finalDueAt = r.dueAt
            if (pack != null && pack.examDay > 0L) {
                val today = ExamPlanner.epochDayOf(now)
                if (pack.examDay <= today) {
                    store.updatePackExam(packId, 0L, 0L)
                    markPack(packId, now)
                } else if (r.interval > 0) {
                    val plannedDay = ExamPlanner.epochDayOf(r.dueAt)
                    val startDay = pack.examStartDay.takeIf { it > 0L } ?: today
                    val adjustedDay = ExamPlanner.dueDay(
                        plannedDay = plannedDay,
                        today = today,
                        startDay = startDay,
                        examDay = pack.examDay,
                        position = current.position
                    )
                    if (adjustedDay != plannedDay) {
                        finalDueAt = ExamPlanner.startOfEpochDayMillis(adjustedDay)
                    }
                }
            }
            val correct = grade != Srs.Grade.AGAIN
            val updatedWord = current.copy(
                srsInterval = r.interval,
                srsEase = r.ease,
                srsReps = r.reps,
                dueAt = finalDueAt,
                lastReviewedAt = now,
                learned = r.learned,
                correctCount = current.correctCount + if (correct) 1 else 0,
                wrongCount = current.wrongCount + if (correct) 0 else 1
            )
            store.updatePackWord(updatedWord)
            markWords(packId, listOf(current.wordKey), now, srs = true)
            store.insertPackReview(
                PackReview(
                    packWordId = wordId,
                    reviewedAt = now,
                    correct = correct
                )
            )
            updatedWord.toWordEntry()
        }
    }

    suspend fun exportPackVocabolt(packId: Long): String = withContext(ioDispatcher) {
        val pack = store.getPackById(packId)
            ?: throw IllegalStateException("Paket bulunamadı.")
        val words = store.getPackWordsOnce(packId)
        BackupManager.exportPackVocabolt(pack, words)
    }

    suspend fun exportPacksForBackup(): List<BackupPack> = withContext(ioDispatcher) {
        store.getPacksOnce().map { pack ->
            val words = store.getPackWordsOnce(pack.id)
            val idToKey = words.associate { it.id to it.wordKey }
            val reviews = store.getPackReviewsForPackOnce(pack.id).mapNotNull { r ->
                val key = idToKey[r.packWordId] ?: return@mapNotNull null
                BackupPackReview(wordKey = key, reviewedAt = r.reviewedAt, correct = r.correct)
            }
            BackupPack(
                name = pack.name,
                srcLang = pack.srcLang,
                dstLang = pack.dstLang,
                createdAt = pack.createdAt,
                examDay = pack.examDay,
                examStartDay = pack.examStartDay,
                classId = pack.classId,
                uid = pack.uid,
                dailyNew = pack.dailyNew,
                words = words.map { w ->
                    BackupPackWord(
                        word = w.word,
                        meaning = w.meaning,
                        phonetic = w.phonetic,
                        partOfSpeech = w.partOfSpeech,
                        exampleSource = w.exampleSource,
                        exampleTarget = w.exampleTarget,
                        position = w.position,
                        srsInterval = w.srsInterval,
                        srsEase = w.srsEase,
                        srsReps = w.srsReps,
                        dueAt = w.dueAt,
                        lastReviewedAt = w.lastReviewedAt,
                        learned = w.learned,
                        correctCount = w.correctCount,
                        wrongCount = w.wrongCount
                    )
                },
                reviews = reviews
            )
        }
    }

    suspend fun importPacksFromBackup(packs: List<BackupPack>): Int = withContext(ioDispatcher) {
        if (packs.isEmpty()) return@withContext 0
        txRunner.run {
            var imported = 0
            for (bp in packs) {
                val cleanName = bp.name.trim()
                if (cleanName.isEmpty()) continue
                val existingPack = store.findPackByName(cleanName)
                val packId = existingPack?.id ?: store.insertPack(
                    Pack(
                        name = cleanName,
                        srcLang = bp.srcLang.ifBlank { "en" },
                        dstLang = bp.dstLang.ifBlank { "tr" },
                        createdAt = bp.createdAt,
                        examDay = bp.examDay,
                        examStartDay = bp.examStartDay,
                        classId = bp.classId,
                        uid = bp.uid.ifBlank { generatePackUid() },
                        dailyNew = bp.dailyNew
                    )
                )
                val existingWords = store.getPackWordsOnce(packId).associateBy { it.wordKey }.toMutableMap()
                for ((idx, bw) in bp.words.withIndex()) {
                    val word = bw.word.trim()
                    if (word.isEmpty()) continue
                    val key = SearchFold.normalizeKey(word)
                    if (key.isEmpty()) continue
                    val cur = existingWords[key]
                    if (cur == null) {
                        val newWord = PackWord(
                            packId = packId,
                            position = bw.position.takeIf { it >= 0 } ?: idx,
                            word = word,
                            wordKey = key,
                            meaning = bw.meaning,
                            phonetic = bw.phonetic,
                            partOfSpeech = bw.partOfSpeech,
                            exampleSource = bw.exampleSource,
                            exampleTarget = bw.exampleTarget,
                            srsInterval = bw.srsInterval,
                            srsEase = bw.srsEase,
                            srsReps = bw.srsReps,
                            dueAt = bw.dueAt,
                            lastReviewedAt = bw.lastReviewedAt,
                            learned = bw.learned,
                            correctCount = bw.correctCount,
                            wrongCount = bw.wrongCount
                        )
                        val newId = store.insertPackWord(newWord)
                        existingWords[key] = newWord.copy(id = newId)
                    } else if (bw.lastReviewedAt > cur.lastReviewedAt) {
                        val updated = cur.copy(
                            meaning = cur.meaning.ifBlank { bw.meaning },
                            srsInterval = bw.srsInterval,
                            srsEase = bw.srsEase,
                            srsReps = bw.srsReps,
                            dueAt = bw.dueAt,
                            lastReviewedAt = bw.lastReviewedAt,
                            learned = bw.learned,
                            correctCount = maxOf(cur.correctCount, bw.correctCount),
                            wrongCount = maxOf(cur.wrongCount, bw.wrongCount)
                        )
                        store.updatePackWord(updated)
                        existingWords[key] = updated
                    }
                }
                for (r in bp.reviews) {
                    val pw = existingWords[r.wordKey] ?: continue
                    if (store.countMatchingPackReview(pw.id, r.reviewedAt) == 0) {
                        store.insertPackReview(
                            PackReview(
                                packWordId = pw.id,
                                reviewedAt = r.reviewedAt,
                                correct = r.correct
                            )
                        )
                    }
                }
                imported++
            }
            imported
        }
    }

    suspend fun exportSyncPacks(): com.snapword.app.domain.sync.LocalPackSyncData = withContext(ioDispatcher) {
        val packs = store.getPacksOnce()
        val wordsByPack = HashMap<Long, List<PackWord>>(packs.size)
        val reviewsByPack = HashMap<Long, List<PackReview>>(packs.size)
        for (p in packs) {
            wordsByPack[p.id] = store.getPackWordsOnce(p.id)
            reviewsByPack[p.id] = store.getPackReviewsForPackOnce(p.id)
        }
        com.snapword.app.domain.sync.LocalPackSyncData(
            packs = packs,
            wordsByPackId = wordsByPack,
            reviewsByPackId = reviewsByPack,
            marks = store.getSyncMarksOnce().associateBy { it.key }
        )
    }

    suspend fun applySyncMerge(
        mergedPacks: List<com.snapword.app.domain.sync.SyncPackMeta>,
        mergedPackWords: Map<String, com.snapword.app.domain.sync.SyncWord>,
        mergedPackCounters: Map<String, com.snapword.app.domain.sync.SyncPackWordCounters>,
        mergedPackReviews: List<com.snapword.app.domain.sync.SyncPackReviewDto>
    ) = withContext(ioDispatcher) {
        txRunner.run {
            val existingByUid = store.getPacksOnce()
                .filter { it.uid.isNotBlank() }
                .associateByTo(HashMap()) { it.uid }
            val localMarks = store.getSyncMarksOnce().associateBy { it.key }
            val newMarks = LinkedHashMap<String, PackSyncMark>()
            fun remember(key: String, updatedAt: Long, deletedAt: Long) {
                val m = PackSyncMark(key, updatedAt, deletedAt)
                if (localMarks[key] != m) newMarks[key] = m
            }

            for (pm in mergedPacks) {
                if (pm.uid.isBlank()) continue
                val existing = existingByUid[pm.uid]
                val packMark = localMarks[PackSyncMark.pack(pm.uid)]
                // Eşitleme sürerken bu cihazda yapılan daha yeni değişiklik ezilmesin
                if (packMark != null && maxOf(packMark.updatedAt, packMark.deletedAt) > maxOf(pm.updatedAt, pm.deletedAt)) continue
                remember(PackSyncMark.pack(pm.uid), pm.updatedAt, pm.deletedAt)
                if (pm.isDeleted) {
                    if (existing != null) {
                        store.deletePackCascade(existing.id)
                        existingByUid.remove(pm.uid)
                    }
                    continue
                }
                if (existing == null) {
                    val newId = store.insertPack(
                        Pack(
                            name = pm.name.trim().ifEmpty { "Paket" },
                            srcLang = pm.srcLang.ifBlank { "en" },
                            dstLang = pm.dstLang.ifBlank { "tr" },
                            createdAt = pm.createdAt.takeIf { it > 0L } ?: nowMillis(),
                            examDay = pm.examDay,
                            examStartDay = pm.examStartDay,
                            classId = pm.classId,
                            uid = pm.uid,
                            dailyNew = pm.dailyNew
                        )
                    )
                    existingByUid[pm.uid] = Pack(
                        id = newId,
                        name = pm.name,
                        srcLang = pm.srcLang,
                        dstLang = pm.dstLang,
                        createdAt = pm.createdAt,
                        examDay = pm.examDay,
                        examStartDay = pm.examStartDay,
                        classId = pm.classId,
                        uid = pm.uid,
                        dailyNew = pm.dailyNew
                    )
                } else {
                    if (pm.dailyNew != existing.dailyNew) store.updatePackDailyNew(existing.id, pm.dailyNew)
                    if (pm.name.isNotBlank() && pm.name != existing.name) {
                        store.updatePackName(existing.id, pm.name)
                    }
                    if (pm.examDay != existing.examDay || pm.examStartDay != existing.examStartDay) {
                        store.updatePackExam(existing.id, pm.examDay, pm.examStartDay)
                    }
                    if (pm.classId.isNotBlank() && pm.classId != existing.classId) {
                        store.updatePackClassId(existing.id, pm.classId)
                    }
                }
            }

            val wordIdByComposite = HashMap<String, Long>()
            val existingWordsByPackId = HashMap<Long, MutableMap<String, PackWord>>()
            for ((uid, pack) in existingByUid) {
                val map = store.getPackWordsOnce(pack.id).associateByTo(HashMap()) { it.wordKey }
                existingWordsByPackId[pack.id] = map
                map.forEach { (wk, pw) -> wordIdByComposite["$uid/$wk"] = pw.id }
            }

            for ((compositeKey, sw) in mergedPackWords) {
                val sep = compositeKey.indexOf('/')
                if (sep <= 0 || sep >= compositeKey.length - 1) continue
                val uid = compositeKey.substring(0, sep)
                val wk = compositeKey.substring(sep + 1)
                val pack = existingByUid[uid] ?: continue
                val packMap = existingWordsByPackId.getOrPut(pack.id) { HashMap() }
                val existing = packMap[wk]
                val contentPart = sw.parts[com.snapword.app.domain.sync.SyncPayload.PART_CONTENT]
                val srsPart = sw.parts[com.snapword.app.domain.sync.SyncPayload.PART_SRS]
                val keepContent = existing != null && (localMarks[PackSyncMark.content(uid, wk)]?.updatedAt ?: 0L) > (contentPart?.at ?: 0L)
                val keepSrs = existing != null && (localMarks[PackSyncMark.srs(uid, wk)]?.updatedAt ?: 0L) > (srsPart?.at ?: 0L)
                if (!keepContent) remember(PackSyncMark.content(uid, wk), contentPart?.at ?: 0L, sw.deletedAt)
                if (!keepSrs && (srsPart?.at ?: 0L) > 0L) remember(PackSyncMark.srs(uid, wk), srsPart?.at ?: 0L, 0L)
                if (sw.isDeleted) {
                    if (existing != null) {
                        store.deletePackWordById(existing.id)
                        packMap.remove(wk)
                        wordIdByComposite.remove(compositeKey)
                    }
                    continue
                }
                val content = contentPart
                    ?.let { com.snapword.app.domain.sync.SyncPayload.decodePackWordContent(it.json) }
                    ?: continue
                val srs = srsPart
                    ?.let { com.snapword.app.domain.sync.SyncPayload.decodePackWordSrs(it.json) }
                val ctr = mergedPackCounters[compositeKey]
                // Hiç çalışılmamış ya da sıfırlanmış kelimede eski sayaç geri gelmesin
                val untouched = srs != null && srs.lastReviewedAt == 0L
                val incoming = PackWord(
                    id = existing?.id ?: 0L,
                    packId = pack.id,
                    position = content.position.coerceAtLeast(0),
                    word = content.word.trim().ifEmpty { existing?.word ?: wk },
                    wordKey = wk,
                    meaning = content.meaning,
                    phonetic = content.phonetic,
                    partOfSpeech = content.partOfSpeech,
                    exampleSource = content.exampleSource,
                    exampleTarget = content.exampleTarget,
                    srsInterval = srs?.srsInterval ?: existing?.srsInterval ?: 0,
                    srsEase = srs?.srsEase ?: existing?.srsEase ?: Srs.DEFAULT_EASE,
                    srsReps = srs?.srsReps ?: existing?.srsReps ?: 0,
                    dueAt = srs?.dueAt ?: existing?.dueAt ?: 0L,
                    lastReviewedAt = srs?.lastReviewedAt ?: existing?.lastReviewedAt ?: 0L,
                    learned = srs?.learned ?: existing?.learned ?: false,
                    correctCount = if (untouched) 0 else maxOf(ctr?.correctCount ?: 0, existing?.correctCount ?: 0),
                    wrongCount = if (untouched) 0 else maxOf(ctr?.wrongCount ?: 0, existing?.wrongCount ?: 0)
                )
                var nextWord = incoming
                if (existing != null && keepContent) nextWord = nextWord.copy(
                    position = existing.position, word = existing.word, meaning = existing.meaning, phonetic = existing.phonetic,
                    partOfSpeech = existing.partOfSpeech, exampleSource = existing.exampleSource, exampleTarget = existing.exampleTarget
                )
                if (existing != null && keepSrs) nextWord = nextWord.copy(
                    srsInterval = existing.srsInterval, srsEase = existing.srsEase, srsReps = existing.srsReps, dueAt = existing.dueAt,
                    lastReviewedAt = existing.lastReviewedAt, learned = existing.learned,
                    correctCount = existing.correctCount, wrongCount = existing.wrongCount
                )
                if (nextWord == existing) continue // Değişmeyen satırı yeniden yazma
                if (existing == null) {
                    val newId = store.insertPackWord(nextWord)
                    packMap[wk] = nextWord.copy(id = newId)
                    wordIdByComposite[compositeKey] = newId
                } else {
                    store.updatePackWord(nextWord)
                    if (existing.lastReviewedAt > 0L && nextWord.lastReviewedAt == 0L) store.deletePackReviewsForWord(existing.id)
                    packMap[wk] = nextWord
                }
            }
            if (newMarks.isNotEmpty()) store.putSyncMarks(newMarks.values.toList())

            for (pr in mergedPackReviews) {
                val compositeKey = "${pr.packUid}/${SearchFold.normalizeKey(pr.wordKey)}"
                // İlerlemesi sıfırlanan kelimenin eski cevapları geri gelmesin
                val wk = SearchFold.normalizeKey(pr.wordKey)
                val current = existingByUid[pr.packUid]?.let { existingWordsByPackId[it.id]?.get(wk) }
                if (current != null && current.lastReviewedAt == 0L) continue
                val pwId = wordIdByComposite[compositeKey] ?: continue
                if (store.countMatchingPackReview(pwId, pr.reviewedAt) == 0) {
                    store.insertPackReview(
                        PackReview(
                            packWordId = pwId,
                            reviewedAt = pr.reviewedAt,
                            correct = pr.correct
                        )
                    )
                }
            }
        }
    }

    private fun generatePackUid(): String =
        kotlin.random.Random.nextBytes(8).joinToString("") { byte ->
            (byte.toInt() and 0xFF).toString(16).padStart(2, '0')
        }
}
