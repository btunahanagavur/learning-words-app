package com.vocabolt.desktop.platform

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import com.vocabolt.desktop.data.DesktopPaths

object WindowsAutostart {
    private const val RUN_KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Run"
    private const val VALUE_NAME = "Boltfolio"
    private const val LEGACY_VALUE_NAME = "VocaBolt"

    fun isSupported(): Boolean = DesktopPaths.isWindows() && resolveExecutablePath() != null

    fun setEnabled(enabled: Boolean): Boolean {
        if (!DesktopPaths.isWindows()) return false
        return runCatching {
            if (enabled) {
                val exe = resolveExecutablePath() ?: return false
                Advapi32Util.registrySetStringValue(
                    WinReg.HKEY_CURRENT_USER,
                    RUN_KEY,
                    VALUE_NAME,
                    "\"$exe\" --tray"
                )
                if (Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, LEGACY_VALUE_NAME)) {
                    Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, LEGACY_VALUE_NAME)
                }
            } else {
                if (Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME)) {
                    Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME)
                }
                if (Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, LEGACY_VALUE_NAME)) {
                    Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, LEGACY_VALUE_NAME)
                }
            }
            true
        }.getOrDefault(false)
    }

    /** Eski sürümden kalan `VocaBolt` kaydını veya `--tray` eksik başlangıç kaydını `Boltfolio` olarak yeniler. */
    fun refreshIfEnabled() {
        if (!DesktopPaths.isWindows()) return
        runCatching {
            val hasNew = Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME)
            val hasLegacy = Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, LEGACY_VALUE_NAME)
            if (!hasNew && !hasLegacy) return
            val exe = resolveExecutablePath() ?: return
            val expected = "\"$exe\" --tray"
            if (hasLegacy) {
                Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME, expected)
                Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, LEGACY_VALUE_NAME)
            } else {
                val current = Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME)
                if (current != expected) {
                    Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME, expected)
                }
            }
        }
    }

    fun isEnabled(): Boolean {
        if (!DesktopPaths.isWindows()) return false
        return runCatching {
            Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME) ||
                Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, LEGACY_VALUE_NAME)
        }.getOrDefault(false)
    }

    private fun resolveExecutablePath(): String? {
        val cmd = ProcessHandle.current().info().command().orElse(null) ?: return null
        val lower = cmd.lowercase()
        return cmd.takeIf { lower.endsWith("boltfolio.exe") || lower.endsWith("vocabolt.exe") }
    }
}
