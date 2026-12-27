package com.vocabolt.desktop.data

import java.io.File

class DesktopPaths(val rootDir: File = defaultRootDir()) {
    val dbFile: File get() = File(rootDir, "vocabolt.db")
    val dictDir: File get() = File(rootDir, "dict")
    val settingsFile: File get() = File(rootDir, "settings.json")
    val secretFile: File get() = File(rootDir, "secret.bin")
    val crashLogFile: File get() = File(rootDir, "last_crash.txt")
    val safetyBackupDir: File get() = File(rootDir, "safety-backups")
    val lockFile: File get() = File(rootDir, "instance.lock")
    val portFile: File get() = File(rootDir, "instance.port")

    fun ensureDirectories() {
        rootDir.mkdirs()
        dictDir.mkdirs()
        safetyBackupDir.mkdirs()
    }

    companion object {
        fun isWindows(): Boolean =
            System.getProperty("os.name").orEmpty().lowercase().contains("win")

        fun defaultRootDir(): File {
            val localAppData = System.getenv("LOCALAPPDATA")
            return if (isWindows() && !localAppData.isNullOrBlank()) {
                File(localAppData, "VocaBolt")
            } else {
                File(System.getProperty("user.home"), ".local/share/VocaBolt")
            }
        }
    }
}
