package com.vocabolt.desktop.data

import java.io.File

class DesktopPaths(val rootDir: File = defaultRootDir()) {
    val dbFile: File get() = File(rootDir, "vocabolt.db")
    val dictDir: File get() = File(rootDir, "dict")
    val settingsFile: File get() = File(rootDir, "settings.json")
    val secretFile: File get() = File(rootDir, "secret.bin")
    val driveRefreshFile: File get() = File(rootDir, "drive_refresh.bin")
    val driveOAuthSecretFile: File get() = File(rootDir, "drive_oauth_secret.bin")
    val aiProxyRefreshFile: File get() = File(rootDir, "ai_proxy_refresh.bin")
    val crashLogFile: File get() = File(rootDir, "last_crash.txt")
    val safetyBackupDir: File get() = File(rootDir, "safety-backups")
    val lockFile: File get() = File(rootDir, "instance.lock")
    val portFile: File get() = File(rootDir, "instance.port")

    fun ensureDirectories() {
        rootDir.mkdirs()
        dictDir.mkdirs()
        safetyBackupDir.mkdirs()
    }

    private val wipeMarker: File get() = File(rootDir, "delete-on-next-start")

    /** "Tüm verilerimi sil": açık veritabanı silinemez, işaret bırakılır ve bir sonraki açılışta silinir. */
    fun requestWipe() {
        ensureDirectories()
        wipeMarker.writeText("1")
    }

    /**
     * Veritabanı açılmadan, tek kopya kilidi alındıktan sonra çağır. İşaret varsa yalnızca VocaBolt'un kendi dosyalarını siler.
     * Eski sürümden kalan kopya da silinir, yoksa ilk açılışta geri gelir.
     */
    fun applyPendingWipe(legacyDir: File? = defaultLegacyDir()): Boolean {
        if (!wipeMarker.exists()) return false
        val names = listOf("vocabolt.db", "vocabolt.db-wal", "vocabolt.db-shm", "settings.json", "secret.bin", "drive_refresh.bin", "drive_oauth_secret.bin", "ai_proxy_refresh.bin", "last_crash.txt")
        val dirs = listOf(rootDir) + listOfNotNull(legacyDir)
        for (dir in dirs) {
            names.forEach { File(dir, it).delete() }
            dir.listFiles { f -> f.isFile && f.name.startsWith("vocabolt.db.v") && f.name.endsWith(".bak") }?.forEach { it.delete() }
            File(dir, "safety-backups").listFiles { f -> f.isFile && f.name.endsWith(".json", ignoreCase = true) }?.forEach { it.delete() }
        }
        val clean = dirs.none { d -> names.any { File(d, it).exists() } }
        if (clean) wipeMarker.delete()
        return clean
    }

    /** Kurulum klasöründe kalmış eski veriyi bir kez kopyalar. Tek kopya kilidi alındıktan sonra, DB açılmadan çağır. */
    fun migrateLegacyData(legacyDir: File? = defaultLegacyDir()) {
        val old = legacyDir ?: return
        val sameDir = runCatching { old.canonicalFile == rootDir.canonicalFile }.getOrDefault(false)
        if (sameDir || dbFile.exists() || !File(old, "vocabolt.db").exists()) return
        ensureDirectories()
        // Ana DB en son kopyalanır; yarıda kalırsa sonraki açılışta yeniden denenir.
        listOf("vocabolt.db-wal", "settings.json", "secret.bin", "vocabolt.db").forEach { name ->
            val src = File(old, name)
            if (src.exists()) {
                runCatching { src.copyTo(File(rootDir, name), overwrite = true) }
            }
        }
        val oldSafety = File(old, "safety-backups")
        if (oldSafety.isDirectory) {
            oldSafety.listFiles { f -> f.isFile && f.name.endsWith(".json", ignoreCase = true) }
                ?.forEach { src ->
                    val dst = File(safetyBackupDir, src.name)
                    if (!dst.exists()) {
                        runCatching { src.copyTo(dst, overwrite = false) }
                    }
                }
        }
    }

    companion object {
        fun isWindows(): Boolean =
            System.getProperty("os.name").orEmpty().lowercase().contains("win")

        fun defaultRootDir(): File {
            val localAppData = System.getenv("LOCALAPPDATA")
            return if (isWindows() && !localAppData.isNullOrBlank()) {
                File(localAppData, "VocaBoltData")
            } else {
                File(System.getProperty("user.home"), ".local/share/VocaBoltData")
            }
        }

        fun defaultLegacyDir(): File? {
            val localAppData = System.getenv("LOCALAPPDATA")
            return if (isWindows() && !localAppData.isNullOrBlank()) {
                File(localAppData, "VocaBolt")
            } else {
                File(System.getProperty("user.home"), ".local/share/VocaBolt")
            }
        }
    }
}
