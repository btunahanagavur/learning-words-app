package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.DeletedWordRecord
import com.snapword.app.data.local.LookupEventRecord
import com.snapword.app.data.local.PackStore
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.sync.DEFAULT_MAX_GZIP_BYTES
import com.snapword.app.domain.sync.DriveAppDataPort
import com.snapword.app.domain.sync.DriveListResult
import com.snapword.app.domain.sync.GzipCodec
import com.snapword.app.domain.sync.Part
import com.snapword.app.domain.sync.RemoteFileInfo
import com.snapword.app.domain.sync.SyncDecodeResult
import com.snapword.app.domain.sync.SyncDocument
import com.snapword.app.domain.sync.SyncEngine
import com.snapword.app.domain.sync.SyncMerge
import com.snapword.app.domain.sync.SyncOutcome
import com.snapword.app.domain.sync.SyncPayload
import com.snapword.app.domain.sync.SyncWord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Stage8SyncTest {

    @Test
    fun syncMergeSatisfiesAlgebraAcross200kRandomMerges() {
        val rng = Random(42)
        val keys = listOf("content", "personal", "srs")
        fun randomWord(key: String): SyncWord {
            val parts = LinkedHashMap<String, Part>()
            for (p in keys) {
                if (rng.nextInt(4) != 0) {
                    parts[p] = Part(json = "v${rng.nextInt(5)}", at = rng.nextInt(6).toLong())
                }
            }
            val del = if (rng.nextInt(4) == 0) rng.nextInt(6).toLong() else 0L
            return SyncWord(key = key, parts = parts, deletedAt = del)
        }

        repeat(200_000) {
            val a = randomWord("w")
            val b = randomWord("w")
            val c = randomWord("w")
            assertEquals(SyncMerge.merge(a, b), SyncMerge.merge(b, a), "commutativity failed")
            assertEquals(
                SyncMerge.merge(SyncMerge.merge(a, b), c),
                SyncMerge.merge(a, SyncMerge.merge(b, c)),
                "associativity failed"
            )
            assertEquals(a, SyncMerge.merge(a, a), "idempotence failed")
        }
    }

    @Test
    fun threeDevicesConvergeAcross3000OfflineScenarios() {
        val rng = Random(2026)
        val vocab = listOf("apple", "bridge", "cipher", "delta", "ember")

        repeat(3_000) {
            val devices = Array(3) { HashMap<String, SyncWord>() }
            // Each device performs random offline mutations
            for (d in 0 until 3) {
                val ops = rng.nextInt(1, 8)
                for (op in 0 until ops) {
                    val key = vocab[rng.nextInt(vocab.size)]
                    val ts = rng.nextLong(1L, 100L)
                    val cur = devices[d][key] ?: SyncWord(key, emptyMap(), 0L)
                    val next = when (rng.nextInt(4)) {
                        0 -> cur.copy(parts = cur.parts + ("content" to Part("tr-$d-$op", ts)))
                        1 -> cur.copy(parts = cur.parts + ("personal" to Part("note-$d-$op", ts)))
                        2 -> cur.copy(parts = cur.parts + ("srs" to Part("srs-$d-$op", ts)))
                        else -> cur.copy(deletedAt = maxOf(cur.deletedAt, ts))
                    }
                    devices[d][key] = next
                }
            }

            // Converge via pairwise syncs in random order, then verify identical state
            val pairs = listOf(0 to 1, 1 to 2, 0 to 2, 0 to 1, 1 to 2)
            for ((i, j) in pairs.shuffled(rng)) {
                val merged = SyncMerge.mergeAll(listOf(devices[i].values, devices[j].values))
                devices[i].clear()
                devices[i].putAll(merged)
                devices[j].clear()
                devices[j].putAll(merged)
            }

            assertEquals(devices[0], devices[1])
            assertEquals(devices[1], devices[2])
        }
    }

    @Test
    fun splitDomainMergeAndUndoReviewTombstoneAndDeleteResurrectWork() = runBlocking {
        val storeA = MemWordStore()
        val storeB = MemWordStore()
        val repoA = WordRepository(storeA)
        val repoB = WordRepository(storeB)

        val base = WordEntry(
            word = "resilient",
            turkish = "dayanıklı",
            note = "",
            srsInterval = 0,
            dueAt = 1000L,
            createdAt = 1000L,
            updatedAt = 1000L,
            contentAt = 1000L,
            personalAt = 1000L,
            srsAt = 1000L
        )
        val idA = storeA.insertWord(base)
        val idB = storeB.insertWord(base)

        // Device A studies SRS and then undoes one review; Device B edits personal note
        repoA.applyReview(storeA.getById(idA)!!, Srs.Grade.GOOD)
        val revAt = storeA.getAllReviewsOnce().single().reviewedAt
        repoA.undoReview(storeA.getById(idA)!!.copy(srsInterval = 0, srsReps = 0, dueAt = 1000L, lastReviewedAt = 0L, correctCount = 0))
        // Simulate B already had that review active (undone = false)
        storeB.insertReview(ReviewRecord(wordId = idB, reviewedAt = revAt, correct = true, kind = "review", grade = "GOOD", undone = false))
        val entryB = storeB.getById(idB)!!
        storeB.updateWord(entryB.copy(note = "çok önemli", tags = "yds", personalAt = entryB.personalAt + 5_000L))
        // Device A also did an active SRS update newer than B
        val entryA = storeA.getById(idA)!!
        storeA.updateWord(entryA.copy(srsInterval = 7, srsReps = 2, learned = false, srsAt = entryA.srsAt + 10_000L))

        val docA = SyncPayload.buildDocument("dev-a", "A", "android", 20_000L, repoA.exportSyncData())
        val docB = SyncPayload.buildDocument("dev-b", "B", "windows", 20_000L, repoB.exportSyncData())
        val merged = SyncPayload.mergeDocuments(docA, listOf(docB))

        repoA.applySyncMerge(merged.words, merged.counters, merged.reviews)
        repoB.applySyncMerge(merged.words, merged.counters, merged.reviews)

        val finalA = repoA.findByWord("resilient")!!
        val finalB = repoB.findByWord("resilient")!!
        assertEquals("çok önemli", finalA.note)
        assertEquals("yds", finalA.tags)
        assertEquals(7, finalA.srsInterval)
        assertEquals(finalA.note, finalB.note)
        assertEquals(finalA.srsInterval, finalB.srsInterval)

        // Undone review stays undone=true on BOTH devices
        assertTrue(storeA.getAllReviewsOnce().single().undone)
        assertTrue(storeB.getAllReviewsOnce().single().undone)

        // Delete on A -> undo/restore beats tombstone and keeps word alive across merge
        val now = 9_999_999_999_000L
        val snap = repoA.findByWord("resilient")!!
        storeA.deleteWordById(snap.id)
        storeA.recordDeletedWord("resilient", now - 5000L)
        repoA.restoreWord(snap) // sets contentAt = nowMillis() (or >= now? ensure tombstone older than now)
        val afterRestoreDocA = SyncPayload.buildDocument("dev-a", "A", "android", now, repoA.exportSyncData())
        val afterDelDocB = SyncPayload.buildDocument(
            "dev-b",
            "B",
            "windows",
            now,
            com.snapword.app.domain.sync.LocalWordSyncData(
                words = emptyList(),
                reviews = emptyList(),
                deletedWords = listOf(DeletedWordRecord("resilient", 1_000L))
            )
        )
        val resurrected = SyncPayload.mergeDocuments(afterRestoreDocA, listOf(afterDelDocB))
        assertFalse(resurrected.words["resilient"]!!.isDeleted)

        // Backup restore also clears tombstone and stays alive
        val backupJson = BackupManager.exportJson(listOf(snap), emptyList(), now = now)
        val parsed = BackupManager.parseBackup(backupJson, now = now)
        val storeC = MemWordStore()
        val repoC = WordRepository(storeC)
        storeC.recordDeletedWord("resilient", 1_000L)
        repoC.importBackup(parsed)
        assertNotNull(repoC.findByWord("resilient"))
        assertTrue(storeC.getDeletedWordsOnce().isEmpty())
    }

    @Test
    fun syncEngineGuardsClockSkewFormatFirstConfirmLargeDeleteAndMd5Skip() = runBlocking {
        val now = 1_767_079_500_000L
        val fakeDrive = FakeDrivePort(serverTimeMillis = now + 10 * 60_000L) // +10 min skew
        val store = MemWordStore()
        val repo = WordRepository(store)
        store.insertWord(WordEntry(word = "alpha", turkish = "alfa", createdAt = now, updatedAt = now, contentAt = now))
        var applied = 0
        var backupCalls = 0

        val engine = SyncEngine(
            port = fakeDrive,
            exportLocalDoc = { SyncPayload.buildDocument("d1", "D1", "windows", now, repo.exportSyncData()) },
            applyMerged = { m ->
                applied++
                repo.applySyncMerge(m.words, m.counters, m.reviews)
            },
            onBeforeFirstSyncBackup = { backupCalls++ },
            clock = { now }
        )

        // 1. Clock skew > 5 min
        assertIs<SyncOutcome.ClockSkew>(engine.sync("d1", emptyMap(), firstSyncConfirmed = true))
        assertEquals(0, applied)

        // 2. Newer format = 2 file aborts without writing
        fakeDrive.serverTimeMillis = now
        val futureJson = """{"format":2,"deviceId":"d2","extraFutureField":true}"""
        fakeDrive.putFile("f-d2", "vocabolt-d2.json.gz", "md5-v2", GzipCodec.compress(futureJson.encodeToByteArray()))
        assertIs<SyncOutcome.UpdateRequired>(engine.sync("d1", emptyMap(), firstSyncConfirmed = true))
        assertEquals(0, applied)

        // 3. Valid remote file -> First sync requires confirm before touching DB
        val remoteDoc = SyncDocument(
            format = 1,
            deviceId = "d2",
            exportedAt = now,
            words = listOf(
                SyncPayload.buildDocument(
                    "d2",
                    "D2",
                    "android",
                    now,
                    com.snapword.app.domain.sync.LocalWordSyncData(
                        words = listOf(WordEntry(id = 99L, word = "beta", turkish = "beta anlam", createdAt = now, updatedAt = now, contentAt = now)),
                        reviews = emptyList(),
                        deletedWords = emptyList()
                    )
                ).words.single()
            )
        )
        fakeDrive.putFile("f-d2", "vocabolt-d2.json.gz", "md5-beta", GzipCodec.compress(SyncPayload.encodeJson(remoteDoc).encodeToByteArray()))
        val firstRes = engine.sync("d1", emptyMap(), firstSyncConfirmed = false)
        val first = assertIs<SyncOutcome.NeedsFirstSyncConfirm>(firstRes)
        assertEquals(1, first.localWordCount)
        assertEquals(1, first.remoteWordCount)
        assertEquals(2, first.mergedWordCount)
        assertEquals(0, applied)
        assertEquals(0, backupCalls)

        // Confirm first sync -> triggers safety backup & applies merge
        val ok1 = assertIs<SyncOutcome.Success>(engine.sync("d1", emptyMap(), firstSyncConfirmed = false, confirmFirstSync = true))
        assertEquals(1, backupCalls)
        assertEquals(1, ok1.downloadedFiles)
        assertEquals(2, ok1.mergedWords)
        assertNotNull(repo.findByWord("beta"))

        // 4. md5Checksum unchanged skips downloadBytes
        val prevDownloads = fakeDrive.downloadCount
        val ok2 = assertIs<SyncOutcome.Success>(engine.sync("d1", ok1.updatedChecksums, firstSyncConfirmed = true))
        assertEquals(prevDownloads, fakeDrive.downloadCount)
        assertEquals(1, ok2.skippedFiles)
        assertEquals(0, ok2.downloadedFiles)

        // 5. >30% local delete requires confirm
        val delRemoteDoc = SyncPayload.buildDocument(
            "d3",
            "D3",
            "android",
            now + 5_000L,
            com.snapword.app.domain.sync.LocalWordSyncData(
                words = emptyList(),
                reviews = emptyList(),
                deletedWords = listOf(DeletedWordRecord("alpha", now + 5_000L))
            )
        )
        fakeDrive.putFile("f-d3", "vocabolt-d3.json.gz", "md5-del", GzipCodec.compress(SyncPayload.encodeJson(delRemoteDoc).encodeToByteArray()))
        val delGuard = assertIs<SyncOutcome.NeedsLargeDeleteConfirm>(engine.sync("d1", ok2.updatedChecksums, firstSyncConfirmed = true))
        assertEquals(2, delGuard.localWordCount)
        assertEquals(1, delGuard.deleteCount)
        assertNotNull(repo.findByWord("alpha"))

        val ok3 = assertIs<SyncOutcome.Success>(
            engine.sync("d1", ok2.updatedChecksums, firstSyncConfirmed = true, confirmLargeDelete = true)
        )
        assertEquals(1, ok3.mergedWords)
        assertNull(repo.findByWord("alpha"))
    }

    @Test
    fun payloadExcludesSecretsAndLookupEventsAndClassResultsAndSyncsPacksByUid() = runBlocking {
        val store = MemWordStore()
        val packStoreA = MemPackStore()
        val packStoreB = MemPackStore()
        val repo = WordRepository(store)
        val packRepoA = PackRepository(packStoreA)
        val packRepoB = PackRepository(packStoreB)

        store.insertWord(WordEntry(word = "anchor", turkish = "çapa", createdAt = 1000L, updatedAt = 1000L, contentAt = 1000L))
        store.insertLookupEvent(LookupEventRecord(wordLower = "secret-lookup", at = 1000L, source = "popup", result = "knew"))
        val pIdA = packStoreA.insertPack(Pack(name = "YDS", uid = "uid-yds-fixed", createdAt = 1000L))
        val pwIdA = packStoreA.insertPackWord(PackWord(packId = pIdA, position = 0, word = "mitigate", meaning = "azaltmak", dueAt = 1000L))
        packStoreA.insertPackReview(PackReview(packWordId = pwIdA, reviewedAt = 2000L, correct = true))

        // Different local integer ID on device B (offset IDs)
        val dummyPack = packStoreB.insertPack(Pack(name = "Other", uid = "uid-other", createdAt = 900L))
        val pIdB = packStoreB.insertPack(Pack(name = "YDS", uid = "uid-yds-fixed", createdAt = 1000L))
        packStoreB.insertPackWord(
            PackWord(packId = pIdB, position = 0, word = "mitigate", meaning = "azaltmak", srsInterval = 14, lastReviewedAt = 5000L, dueAt = 9000L)
        )
        assertTrue(dummyPack != pIdB && pIdA != pIdB)

        val docA = SyncPayload.buildDocument("a", "A", "windows", 6000L, repo.exportSyncData(), packRepoA.exportSyncPacks())
        val encoded = SyncPayload.encodeJson(docA)
        assertFalse(encoded.contains("secret-lookup"))
        assertFalse(encoded.contains("AIza"))
        assertFalse(encoded.contains("lookup_events"))
        assertFalse(encoded.contains("class_results"))
        assertIs<SyncDecodeResult.Ok>(SyncPayload.decodeJson(encoded))

        val docB = SyncPayload.buildDocument("b", "B", "android", 6000L, repo.exportSyncData(), packRepoB.exportSyncPacks())
        val merged = SyncPayload.mergeDocuments(docA, listOf(docB))
        packRepoA.applySyncMerge(merged.packs, merged.packWords, merged.packCounters, merged.packReviews)
        packRepoB.applySyncMerge(merged.packs, merged.packWords, merged.packCounters, merged.packReviews)

        val pwA = packStoreA.findPackWordByKey(pIdA, "mitigate")!!
        val pwB = packStoreB.findPackWordByKey(pIdB, "mitigate")!!
        assertEquals(14, pwA.srsInterval)
        assertEquals(14, pwB.srsInterval)
        assertEquals(1, packStoreA.getPackReviewsForPackOnce(pIdA).size)
        assertEquals(1, packStoreB.getPackReviewsForPackOnce(pIdB).size)
    }

    @Test
    fun parseHttpDateMillisParsesRfc1123() {
        val epoch = SyncPayload.parseHttpDateMillis("Thu, 01 Jan 1970 00:00:00 GMT")
        assertEquals(0L, epoch)
        val later = SyncPayload.parseHttpDateMillis("Wed, 30 Dec 2026 07:25:00 GMT")
        assertNotNull(later)
        assertTrue(later > 1_790_000_000_000L)
        assertNull(SyncPayload.parseHttpDateMillis("invalid"))
    }

    private class FakeDrivePort(var serverTimeMillis: Long? = null) : DriveAppDataPort {
        private val files = LinkedHashMap<String, Pair<RemoteFileInfo, ByteArray>>()
        var downloadCount = 0

        fun putFile(id: String, name: String, md5: String, bytes: ByteArray) {
            files[id] = RemoteFileInfo(id = id, name = name, md5Checksum = md5, size = bytes.size.toLong()) to bytes
        }

        override suspend fun listFiles(): DriveListResult =
            DriveListResult(files.values.map { it.first }, serverTimeMillis)

        override suspend fun downloadBytes(fileId: String, maxBytes: Long): ByteArray {
            downloadCount++
            return files[fileId]?.second ?: error("Not found: $fileId")
        }

        override suspend fun uploadBytes(
            existingFileId: String?,
            fileName: String,
            contentType: String,
            bytes: ByteArray
        ): RemoteFileInfo {
            val id = existingFileId ?: "f-$fileName"
            val info = RemoteFileInfo(id = id, name = fileName, md5Checksum = "md5-${bytes.size}-${files.size}", size = bytes.size.toLong())
            files[id] = info to bytes
            return info
        }

        override suspend fun deleteFile(fileId: String) {
            files.remove(fileId)
        }
    }

    private class MemWordStore : WordStore {
        private val words = MutableStateFlow<List<WordEntry>>(emptyList())
        private val reviews = mutableListOf<ReviewRecord>()
        private val deleted = LinkedHashMap<String, Long>()
        private val events = mutableListOf<LookupEventRecord>()
        private var nextWordId = 1L
        private var nextRevId = 1L

        override fun observeAllWords(): Flow<List<WordEntry>> = words
        override fun observeById(id: Long): Flow<WordEntry?> = words.map { l -> l.firstOrNull { it.id == id } }
        override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = words
        override fun observeTotalCount(): Flow<Int> = words.map { it.size }
        override fun observeLearnedCount(): Flow<Int> = words.map { l -> l.count { it.learned } }
        override fun observeDueCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeDueReviewCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeUnseenCount(now: Long): Flow<Int> = flowOf(0)
        override fun observeIntroducedSince(since: Long): Flow<Int> = flowOf(0)
        override fun observeMostLooked(): Flow<List<WordEntry>> = words
        override fun observeHardest(): Flow<List<WordEntry>> = words
        override fun observeNonEmptyTags(): Flow<List<String>> = flowOf(emptyList())
        override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> = flowOf(emptyList())
        override fun observeWordCreationDays(): Flow<List<String>> = flowOf(emptyList())

        override suspend fun findByWordLower(wordLower: String): WordEntry? =
            words.value.firstOrNull { SearchFold.normalizeKey(it.word) == wordLower }
        override suspend fun getById(id: Long): WordEntry? = words.value.firstOrNull { it.id == id }
        override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = emptyList()
        override suspend fun requeueFailed() = Unit
        override suspend fun getAllWordsOnce(): List<WordEntry> = words.value
        override suspend fun getDueWordsOnce(now: Long): List<WordEntry> = emptyList()
        override suspend fun getDueCountOnce(now: Long): Int = 0
        override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = null
        override suspend fun getAnyRandomWord(): WordEntry? = null

        override suspend fun insertWord(entry: WordEntry): Long {
            val id = if (entry.id > 0L) entry.id else nextWordId++
            if (id >= nextWordId) nextWordId = id + 1L
            words.value = words.value + entry.copy(id = id)
            return id
        }

        override suspend fun upsertRestore(entry: WordEntry): Long {
            val existing = findByWordLower(SearchFold.normalizeKey(entry.word))
            return if (existing != null) {
                updateWord(entry.copy(id = existing.id))
                existing.id
            } else {
                insertWord(entry)
            }
        }

        override suspend fun updateWord(entry: WordEntry) {
            words.value = words.value.map { if (it.id == entry.id) entry else it }
        }

        override suspend fun deleteWordById(id: Long) {
            words.value = words.value.filterNot { it.id == id }
        }

        override suspend fun getAllReviewsOnce(): List<ReviewRecord> = reviews.toList()
        override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int =
            reviews.count { it.wordId == wordId && it.reviewedAt == reviewedAt && it.kind == kind }

        override suspend fun insertReview(review: ReviewRecord): Long {
            val id = nextRevId++
            reviews += review.copy(id = id)
            return id
        }

        override suspend fun deleteLatestReviewForWord(wordId: Long) {
            val idx = reviews.indexOfLast { it.wordId == wordId }
            if (idx >= 0) reviews.removeAt(idx)
        }

        override suspend fun markLatestReviewUndone(wordId: Long) {
            val idx = reviews.indexOfLast { it.wordId == wordId && !it.undone }
            if (idx >= 0) reviews[idx] = reviews[idx].copy(undone = true)
        }

        override suspend fun markReviewUndone(wordId: Long, reviewedAt: Long, kind: String) {
            for (i in reviews.indices) {
                val r = reviews[i]
                if (r.wordId == wordId && r.reviewedAt == reviewedAt && r.kind == kind) {
                    reviews[i] = r.copy(undone = true)
                }
            }
        }

        override suspend fun insertLookupEvent(event: LookupEventRecord): Long {
            events += event
            return events.size.toLong()
        }

        override suspend fun recordDeletedWord(wordLower: String, deletedAt: Long) {
            deleted[wordLower] = deletedAt
        }

        override suspend fun removeDeletedWord(wordLower: String) {
            deleted.remove(wordLower)
        }

        override suspend fun getDeletedWordsOnce(): List<DeletedWordRecord> =
            deleted.entries.map { DeletedWordRecord(it.key, it.value) }

        override suspend fun incrementCorrect(wordId: Long) = Unit
        override suspend fun incrementWrong(wordId: Long) = Unit
        override suspend fun decrementCorrect(wordId: Long) = Unit
        override suspend fun decrementWrong(wordId: Long) = Unit
    }

    private class MemPackStore : PackStore {
        private val packs = mutableListOf<Pack>()
        private val words = mutableListOf<PackWord>()
        private val reviews = mutableListOf<PackReview>()
        private var nextPackId = 1L
        private var nextWordId = 1L
        private var nextRevId = 1L

        override fun observePacks(): Flow<List<Pack>> = flowOf(packs.toList())
        override fun observePackWords(packId: Long): Flow<List<PackWord>> = flowOf(words.filter { it.packId == packId })
        override fun observeAllPackWords(): Flow<List<PackWord>> = flowOf(words.toList())
        override fun observePackReviewDays(): Flow<List<String>> = flowOf(emptyList())
        override suspend fun getPacksOnce(): List<Pack> = packs.toList()
        override suspend fun getPackById(id: Long): Pack? = packs.firstOrNull { it.id == id }
        override suspend fun findPackByName(name: String): Pack? = packs.firstOrNull { it.name == name }

        override suspend fun insertPack(pack: Pack): Long {
            val id = nextPackId++
            packs += pack.copy(id = id)
            return id
        }

        override suspend fun updatePackName(packId: Long, name: String) {
            val idx = packs.indexOfFirst { it.id == packId }
            if (idx >= 0) packs[idx] = packs[idx].copy(name = name)
        }

        override suspend fun deletePackCascade(packId: Long) {
            val wids = words.filter { it.packId == packId }.map { it.id }.toSet()
            words.removeAll { it.packId == packId }
            reviews.removeAll { it.packWordId in wids }
            packs.removeAll { it.id == packId }
        }

        override suspend fun getPackWordsOnce(packId: Long): List<PackWord> = words.filter { it.packId == packId }
        override suspend fun getPackWordById(id: Long): PackWord? = words.firstOrNull { it.id == id }
        override suspend fun findPackWordByKey(packId: Long, wordKey: String): PackWord? =
            words.firstOrNull { it.packId == packId && it.wordKey == wordKey }

        override suspend fun insertPackWord(word: PackWord): Long {
            val id = nextWordId++
            words += word.copy(id = id)
            return id
        }

        override suspend fun insertPackWords(words: List<PackWord>) {
            words.forEach { insertPackWord(it) }
        }

        override suspend fun updatePackWord(word: PackWord) {
            val idx = words.indexOfFirst { it.id == word.id }
            if (idx >= 0) words[idx] = word
        }

        override suspend fun deletePackWordById(id: Long) {
            words.removeAll { it.id == id }
        }

        override suspend fun resetPackProgress(packId: Long, now: Long) = Unit

        override suspend fun insertPackReview(review: PackReview): Long {
            val id = nextRevId++
            reviews += review.copy(id = id)
            return id
        }

        override suspend fun getAllPackReviewsOnce(): List<PackReview> = reviews.toList()
        override suspend fun getPackReviewsForPackOnce(packId: Long): List<PackReview> {
            val wids = words.filter { it.packId == packId }.map { it.id }.toSet()
            return reviews.filter { it.packWordId in wids }
        }

        override suspend fun countMatchingPackReview(packWordId: Long, reviewedAt: Long): Int =
            reviews.count { it.packWordId == packWordId && it.reviewedAt == reviewedAt }
    }
}
