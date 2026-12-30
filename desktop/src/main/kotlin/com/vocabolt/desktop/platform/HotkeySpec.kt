package com.vocabolt.desktop.platform

import com.sun.jna.platform.win32.WinUser
import java.awt.event.KeyEvent

data class HotkeySpec(
    val ctrl: Boolean = true,
    val shift: Boolean = true,
    val alt: Boolean = false,
    val win: Boolean = false,
    val keyCode: Int = VK_SPACE,
    val keyLabel: String = "Space"
) {
    fun format(): String = buildList {
        if (ctrl) add("Ctrl")
        if (shift) add("Shift")
        if (alt) add("Alt")
        if (win) add("Win")
        add(keyLabel)
    }.joinToString("+")

    fun winModifiers(): Int {
        var mod = MOD_NOREPEAT
        if (ctrl) mod = mod or WinUser.MOD_CONTROL
        if (shift) mod = mod or WinUser.MOD_SHIFT
        if (alt) mod = mod or WinUser.MOD_ALT
        if (win) mod = mod or WinUser.MOD_WIN
        return mod
    }

    fun validationWarning(): String? {
        if (!ctrl && !alt && !win) {
            return "En az bir değiştirici tuş (Ctrl, Alt veya Win) seçmelisin."
        }
        // Türkçe klavyede Ctrl+Alt+harf AltGr ile çakışır!
        if (ctrl && alt && isLetterKey(keyCode)) {
            return "Ctrl+Alt+harf Türkçe klavyede AltGr ile çakışır; Ctrl+Shift kombinasyonu seç."
        }
        if (ctrl && shift && !alt && !win && keyCode == 'S'.code) {
            return "Ctrl+Shift+S, Edge'de ekran görüntüsü aracını açar; önerilen kısayol Ctrl+Shift+Space."
        }
        return null
    }

    fun isBlocked(): Boolean {
        if (!ctrl && !alt && !win) return true
        return ctrl && alt && isLetterKey(keyCode)
    }

    companion object {
        const val DEFAULT = "Ctrl+Shift+Space"
        const val DEFAULT_WRITE = "Ctrl+Shift+Y"
        const val MOD_NOREPEAT = 0x4000
        const val VK_SPACE = 0x20

        val PRESETS = listOf(
            "Ctrl+Shift+Space",
            "Ctrl+Shift+Q",
            "Ctrl+Shift+D",
            "Alt+Shift+Space"
        )

        val WRITE_PRESETS = listOf(
            "Ctrl+Shift+Y",
            "Ctrl+Shift+W",
            "Ctrl+Shift+K",
            "Alt+Shift+Y"
        )

        private fun isLetterKey(vk: Int): Boolean = vk in 'A'.code..'Z'.code

        fun parse(raw: String): HotkeySpec? {
            val parts = raw.split('+').map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.isEmpty()) return null
            var ctrl = false
            var shift = false
            var alt = false
            var win = false
            var keyToken: String? = null
            for (part in parts) {
                when (part.lowercase()) {
                    "ctrl", "control" -> ctrl = true
                    "shift" -> shift = true
                    "alt" -> alt = true
                    "win", "meta", "super" -> win = true
                    else -> keyToken = part
                }
            }
            val token = keyToken ?: return null
            val (vk, label) = parseKey(token) ?: return null
            return HotkeySpec(ctrl, shift, alt, win, vk, label)
        }

        fun fromAwtKeyCode(awtCode: Int, ctrl: Boolean, shift: Boolean, alt: Boolean, win: Boolean): HotkeySpec? {
            val (vk, label) = when {
                awtCode == KeyEvent.VK_SPACE -> VK_SPACE to "Space"
                awtCode in KeyEvent.VK_A..KeyEvent.VK_Z -> {
                    val ch = ('A'.code + (awtCode - KeyEvent.VK_A))
                    ch to ch.toChar().toString()
                }
                awtCode in KeyEvent.VK_0..KeyEvent.VK_9 -> {
                    val ch = ('0'.code + (awtCode - KeyEvent.VK_0))
                    ch to ch.toChar().toString()
                }
                awtCode in KeyEvent.VK_F1..KeyEvent.VK_F12 -> {
                    val idx = awtCode - KeyEvent.VK_F1 + 1
                    (0x70 + idx - 1) to "F$idx"
                }
                else -> return null
            }
            return HotkeySpec(ctrl, shift, alt, win, vk, label)
        }

        private fun parseKey(token: String): Pair<Int, String>? {
            val upper = token.uppercase()
            if (upper == "SPACE") return VK_SPACE to "Space"
            if (upper.length == 1 && upper[0] in 'A'..'Z') return upper[0].code to upper
            if (upper.length == 1 && upper[0] in '0'..'9') return upper[0].code to upper
            if (upper.startsWith("F")) {
                val n = upper.drop(1).toIntOrNull()
                if (n != null && n in 1..12) return (0x70 + n - 1) to "F$n"
            }
            return null
        }
    }
}
