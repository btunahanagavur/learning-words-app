package com.snapword.app.domain

import java.util.Locale

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    TR("tr"),
    EN("en"),
    DE("de");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: SYSTEM

        fun resolve(setting: AppLanguage, systemLanguageCode: String = Locale.getDefault().language): AppLanguage {
            if (setting != SYSTEM) return setting
            val lower = systemLanguageCode.trim().lowercase(Locale.ROOT)
            return when {
                lower.startsWith("tr") -> TR
                lower.startsWith("de") -> DE
                lower.startsWith("en") -> EN
                else -> EN
            }
        }
    }
}
