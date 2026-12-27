package com.vocabolt.desktop.platform

import java.io.BufferedReader
import java.io.Closeable
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Aynı veritabanını iki kopyanın birden açmasını önler.
 * İkinci kopya açılırsa ilk kopyaya loopback soketten SHOW sinyali gönderir.
 */
class SingleInstanceGuard(
    private val lockFile: File,
    private val portFile: File
) : Closeable {

    private var raf: RandomAccessFile? = null
    private var channel: FileChannel? = null
    private var lock: FileLock? = null
    private var server: ServerSocket? = null
    private val running = AtomicBoolean(false)
    private var acceptThread: Thread? = null
    private var token: String = ""

    fun acquireOrSignalExisting(onShowRequested: () -> Unit): Boolean {
        lockFile.parentFile?.mkdirs()
        val openedRaf = RandomAccessFile(lockFile, "rw")
        val openedChannel = openedRaf.channel
        val acquired = runCatching { openedChannel.tryLock() }.getOrNull()
        if (acquired == null) {
            runCatching { openedChannel.close() }
            runCatching { openedRaf.close() }
            signalExisting()
            return false
        }
        raf = openedRaf
        channel = openedChannel
        lock = acquired
        token = UUID.randomUUID().toString()

        val ss = ServerSocket(0, 4, InetAddress.getLoopbackAddress())
        server = ss
        portFile.writeText("${ss.localPort}:$token", Charsets.UTF_8)
        running.set(true)
        acceptThread = Thread({
            while (running.get()) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
                runCatching {
                    client.soTimeout = 1_000
                    client.use { s ->
                        val line = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8)).readLine()
                        if (line == "$token:SHOW") {
                            onShowRequested()
                        }
                    }
                }
            }
        }, "vocabolt-single-instance").apply {
            isDaemon = true
            start()
        }
        return true
    }

    private fun signalExisting() {
        runCatching {
            if (!portFile.exists()) return
            val parts = portFile.readText(Charsets.UTF_8).trim().split(":", limit = 2)
            if (parts.size != 2) return
            val port = parts[0].toIntOrNull() ?: return
            val existingToken = parts[1]
            Socket(InetAddress.getLoopbackAddress(), port).use { s ->
                s.soTimeout = 1_000
                OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8).use { w ->
                    w.write("$existingToken:SHOW\n")
                    w.flush()
                }
            }
        }
    }

    override fun close() {
        running.set(false)
        runCatching { server?.close() }
        runCatching { acceptThread?.join(500) }
        runCatching { portFile.delete() }
        runCatching { lock?.release() }
        runCatching { channel?.close() }
        runCatching { raf?.close() }
        server = null
        lock = null
        channel = null
        raf = null
    }
}
