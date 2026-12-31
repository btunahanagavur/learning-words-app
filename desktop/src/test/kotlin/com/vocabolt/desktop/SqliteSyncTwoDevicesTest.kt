package com.vocabolt.desktop

import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.PackPreviewItem
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.ExamPlanner
import com.snapword.app.domain.sync.DriveAppDataPort
import com.snapword.app.domain.sync.DriveListResult
import com.snapword.app.domain.sync.RemoteFileInfo
import com.snapword.app.domain.sync.SyncEngine
import com.snapword.app.domain.sync.SyncOutcome
import com.snapword.app.domain.sync.SyncPayload
import com.vocabolt.desktop.data.SqliteWordStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gerçek SQLite veritabanlı iki cihaz ve bellekte sahte Drive. */
class SqliteSyncTwoDevicesTest {
    private class Drive : DriveAppDataPort {
        val files = LinkedHashMap<String, Triple<String, ByteArray, Int>>()
        var version = 0
        private fun info(id: String) = files.getValue(id).let { RemoteFileInfo(id, it.first, md5Checksum = "v${it.third}", size = it.second.size.toLong()) }
        override suspend fun listFiles() = DriveListResult(files.keys.map { info(it) })
        override suspend fun downloadBytes(fileId: String, maxBytes: Long) = files.getValue(fileId).second
        override suspend fun uploadBytes(existingFileId: String?, fileName: String, contentType: String, bytes: ByteArray): RemoteFileInfo {
            val id = existingFileId ?: "id-$fileName"
            files[id] = Triple(fileName, bytes, ++version)
            return info(id)
        }
        override suspend fun deleteFile(fileId: String) { files.remove(fileId) }
    }

    private class Device(val name: String, drive: Drive) {
        val store = SqliteWordStore(null)
        val words = WordRepository(store, store, packDailyFlow = store.observePackDailyStats(), packReviews = store::getAllPackReviewsOnce)
        val packs = PackRepository(store, store)
        private var sums = emptyMap<String, String>()
        private val engine = SyncEngine(
            port = drive,
            exportLocalDoc = { SyncPayload.buildDocument(name, name, "test", System.currentTimeMillis(), words.exportSyncData(), packs.exportSyncPacks()) },
            applyMerged = { m ->
                words.applySyncMerge(m.words, m.counters, m.reviews)
                packs.applySyncMerge(m.packs, m.packWords, m.packCounters, m.packReviews)
            }
        )
        suspend fun sync(): SyncOutcome.Success {
            delay(3)
            val r = engine.sync(name, sums, firstSyncConfirmed = true, confirmLargeDelete = true)
            assertTrue(r.toString(), r is SyncOutcome.Success)
            sums = (r as SyncOutcome.Success).updatedChecksums
            delay(3)
            return r
        }
        suspend fun pack(n: String) = store.findPackByName(n)
    }

    private fun item(w: String, m: String) = PackPreviewItem(word = w, wordKey = w, meaning = m)

    private fun scenario(block: suspend (phone: Device, pc: Device, drive: Drive) -> Unit) = runBlocking {
        val drive = Drive(); val phone = Device("tel", drive); val pc = Device("pc", drive)
        val id = phone.packs.createPackWithPreview(name = "YDS", items = listOf(item("issue", "yayın"), item("claim", "iddia")), now = System.currentTimeMillis())
        phone.packs.applyPackReview(id, phone.store.findPackWordByKey(id, "issue")!!.id, Srs.Grade.GOOD, false)
        phone.sync(); pc.sync()
        assertEquals("yayın", pc.store.findPackWordByKey(pc.pack("YDS")!!.id, "issue")!!.meaning)
        block(phone, pc, drive)
        // Yeniden eşitlemek sonucu değiştirmemeli
        val before = phone.packs.exportPacksForBackup() to pc.packs.exportPacksForBackup()
        repeat(2) { phone.sync(); pc.sync() }
        assertEquals(before.first.map { it.copy(createdAt = 0) }, phone.packs.exportPacksForBackup().map { it.copy(createdAt = 0) })
        assertEquals(before.second.map { it.copy(createdAt = 0) }, pc.packs.exportPacksForBackup().map { it.copy(createdAt = 0) })
    }

    @Test fun silinenPaketGeriGelmez() = scenario { phone, pc, _ ->
        phone.packs.deletePack(phone.pack("YDS")!!.id)
        phone.sync(); pc.sync(); phone.sync()
        assertNull(pc.pack("YDS")); assertNull(phone.pack("YDS"))
    }

    @Test fun kaldirilanSinavTarihiVeSecilenGunlukSayiKorunur() = scenario { phone, pc, _ ->
        val day = ExamPlanner.epochDayOf(System.currentTimeMillis())
        phone.packs.setPackExamDate(phone.pack("YDS")!!.id, day + 60); phone.packs.setPackDailyNew(phone.pack("YDS")!!.id, 25)
        phone.sync(); pc.sync()
        assertEquals(day + 60, pc.pack("YDS")!!.examDay); assertEquals(25, pc.pack("YDS")!!.dailyNew)
        phone.packs.setPackExamDate(phone.pack("YDS")!!.id, 0)
        phone.sync(); pc.sync(); phone.sync()
        assertEquals(0L, pc.pack("YDS")!!.examDay); assertEquals(0L, phone.pack("YDS")!!.examDay)
    }

    @Test fun adDegisikligiVeIlerlemeSifirlamaKorunur() = scenario { phone, pc, _ ->
        val id = phone.pack("YDS")!!.id
        phone.packs.renamePack(id, "A Listesi"); phone.packs.resetProgress(id)
        phone.sync(); pc.sync(); phone.sync()
        for (d in listOf(phone, pc)) {
            val p = d.pack("A Listesi"); assertNotNull(d.name, p)
            val w = d.store.findPackWordByKey(p!!.id, "issue")!!
            assertEquals(0, w.srsInterval); assertEquals(0L, w.lastReviewedAt); assertEquals(0, w.correctCount)
            assertTrue(d.store.getPackReviewsForPackOnce(p.id).isEmpty())
        }
    }

    @Test fun ikiCihazdaCalisilanFarkliKelimelerBirlesir() = scenario { phone, pc, _ ->
        val pid = pc.pack("YDS")!!.id
        pc.packs.applyPackReview(pid, pc.store.findPackWordByKey(pid, "claim")!!.id, Srs.Grade.GOOD, false)
        phone.packs.addWordsToPack(phone.pack("YDS")!!.id, listOf(item("yield", "verim")))
        phone.sync(); pc.sync(); phone.sync()
        for (d in listOf(phone, pc)) {
            val id = d.pack("YDS")!!.id
            assertEquals(3, d.store.getPackWordsOnce(id).size)
            assertTrue(d.store.findPackWordByKey(id, "claim")!!.lastReviewedAt > 0L)
        }
    }

    @Test fun degisiklikYokkenYuklemeVeYazmaOlmaz() = scenario { phone, pc, drive ->
        phone.sync(); pc.sync(); phone.sync()
        val v = drive.version; val writes = phone.store.dataVersion.value to pc.store.dataVersion.value
        repeat(3) { assertEquals(0, phone.sync().uploadedBytes); assertEquals(0, pc.sync().uploadedBytes) }
        assertEquals(v, drive.version)
        assertEquals(writes, phone.store.dataVersion.value to pc.store.dataVersion.value)
    }

    @Test fun yazimiDuzeltilenKelimeIkiyeCikmaz() = scenario { phone, pc, _ ->
        phone.words.upsertWord(WordEntry(word = "recieve", turkish = "almak"), overwriteContent = true, incrementLookup = false)
        phone.sync(); pc.sync()
        val w = phone.words.findByWord("recieve")!!
        assertTrue(phone.words.updateWordContent(w.copy(word = "receive")))
        phone.sync(); pc.sync(); phone.sync()
        for (d in listOf(phone, pc)) assertEquals(listOf("receive"), d.store.getAllWordsOnce().map { it.word })
    }

    @Test fun yalnizPaketCalisaninSerisiIlerler() = runBlocking {
        val d = Device("tek", Drive())
        val id = d.packs.createPackWithPreview(name = "P", items = (1..5).map { item("word$it", "anlam$it") }, now = System.currentTimeMillis())
        val ws = d.store.getPackWordsOnce(id)
        ws.take(4).forEach { d.packs.applyPackReview(id, it.id, Srs.Grade.GOOD, false) }
        assertEquals(0, d.words.observeDashboardStats(20).first().streak)
        d.packs.applyPackReview(id, ws.last().id, Srs.Grade.GOOD, false)
        val s = d.words.observeDashboardStats(20).first()
        assertEquals(1, s.streak); assertEquals(5, s.todayCount)
        assertEquals(5, d.words.computeBestStudyHour().totalReviewsAnalyzed)
    }

    @Test fun defterdekiKisaKelimeAramaninOnuneGecmez() = runBlocking {
        val d = Device("tek", Drive())
        for ((w, t) in listOf("let" to "izin vermek", "cove" to "koy", "off" to "kapalı", "hat" to "şapka", "involve" to "içermek"))
            d.words.upsertWord(WordEntry(word = w, turkish = t), overwriteContent = true, incrementLookup = false)
        val dict = mapOf("letter" to "letter", "cover" to "cover", "offer" to "offer", "hated" to "hate", "involves" to "involve")
        for (q in listOf("letter", "cover", "offer", "hated")) assertNull(q, d.words.findByWordOrForm(q) { dict[it] })
        assertEquals("involve", d.words.findByWordOrForm("involves") { dict[it] }?.word)
        assertEquals("involve", d.words.findByWordOrForm("involves")?.word)
    }
}
