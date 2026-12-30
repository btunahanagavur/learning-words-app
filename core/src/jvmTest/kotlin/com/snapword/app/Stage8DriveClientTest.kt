package com.snapword.app

import com.snapword.app.data.remote.AllowedRemoteHosts
import com.snapword.app.data.remote.DriveAppDataClient
import com.snapword.app.domain.sync.GzipCodec
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class Stage8DriveClientTest {

    @Test
    fun driveClientHandlesListUploadDownloadPatchAndDeleteWithBinaryGzip() = runBlocking {
        val storage = ConcurrentHashMap<String, ByteArray>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port

        server.createContext("/drive/v3/files") { ex ->
            ex.responseHeaders.add("Date", "Wed, 30 Dec 2026 07:25:00 GMT")
            when (ex.requestMethod) {
                "GET" -> {
                    val path = ex.requestURI.path
                    val query = ex.requestURI.rawQuery.orEmpty()
                    if (query.contains("alt=media")) {
                        val id = path.substringAfterLast('/')
                        val data = storage[id] ?: ByteArray(0)
                        ex.sendResponseHeaders(200, data.size.toLong())
                        ex.responseBody.use { it.write(data) }
                    } else {
                        val items = storage.entries.joinToString(",") { (id, bytes) ->
                            """{"id":"$id","name":"vocabolt-pc.json.gz","md5Checksum":"m${bytes.size}","modifiedTime":"2026-12-30T07:25:00Z","size":"${bytes.size}"}"""
                        }
                        val json = """{"files":[$items]}""".toByteArray(Charsets.UTF_8)
                        ex.responseHeaders.add("Content-Type", "application/json")
                        ex.sendResponseHeaders(200, json.size.toLong())
                        ex.responseBody.use { it.write(json) }
                    }
                }
                "DELETE" -> {
                    val id = ex.requestURI.path.substringAfterLast('/')
                    storage.remove(id)
                    ex.sendResponseHeaders(204, -1)
                }
                else -> ex.sendResponseHeaders(405, -1)
            }
        }

        server.createContext("/upload/drive/v3/files") { ex ->
            val raw = ex.requestBody.readBytes()
            val id = if (ex.requestMethod == "PATCH") ex.requestURI.path.substringAfterLast('/') else "file-1"
            val payload = if (ex.requestMethod == "POST") {
                val marker = "Content-Type: application/gzip\r\n\r\n".toByteArray(Charsets.UTF_8)
                val start = indexOfBytes(raw, marker) + marker.size
                val endMarker = "\r\n--vocabolt_boundary_".toByteArray(Charsets.UTF_8)
                val end = indexOfBytes(raw, endMarker, start)
                raw.copyOfRange(start, end)
            } else {
                raw
            }
            storage[id] = payload
            val resp = """{"id":"$id","name":"vocabolt-pc.json.gz","md5Checksum":"m${payload.size}","size":"${payload.size}"}"""
                .toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }

        server.start()
        try {
            val client = DriveAppDataClient(
                accessTokenProvider = { "test-token" },
                client = OkHttpClient.Builder().followRedirects(false).build(),
                baseUrl = "http://127.0.0.1:$port",
                allowLocalHttpForTests = true
            )
            val original = GzipCodec.compress("""{"format":1,"words":[]}""".toByteArray(Charsets.UTF_8))
            val created = client.uploadBytes(null, "vocabolt-pc.json.gz", "application/gzip", original)
            assertEquals("file-1", created.id)

            val listed = client.listFiles()
            assertEquals(1, listed.files.size)
            assertNotNull(listed.serverTimeMillis)

            val downloaded = client.downloadBytes(created.id)
            assertContentEquals(original, downloaded)

            val updatedBytes = GzipCodec.compress("""{"format":1,"words":["x"]}""".toByteArray(Charsets.UTF_8))
            client.uploadBytes(created.id, "vocabolt-pc.json.gz", "application/gzip", updatedBytes)
            assertContentEquals(updatedBytes, client.downloadBytes(created.id))

            client.deleteFile(created.id)
            assertTrue(client.listFiles().files.isEmpty())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun driveHostAllowlistRejectsUnknownHostsAndGzipRejectsZipBomb() {
        assertFailsWith<IllegalArgumentException> {
            AllowedRemoteHosts.validateUrl("https://evil.example/drive/v3/files", AllowedRemoteHosts.DRIVE_SYNC_HOSTS)
        }
        assertFailsWith<IllegalArgumentException> {
            AllowedRemoteHosts.validateUrl("https://www.googleapis.com/drive/v3/files", AllowedRemoteHosts.ALLOWED_HOSTS)
        }
        val huge = ByteArray(100_000) { 'A'.code.toByte() }
        val gz = GzipCodec.compress(huge)
        assertFailsWith<IllegalStateException> {
            GzipCodec.decompress(gz, maxBytes = 1024L)
        }
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, fromIndex: Int = 0): Int {
        outer@ for (i in fromIndex..haystack.size - needle.size) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
