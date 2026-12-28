package com.snapword.app.domain

import com.snapword.app.platform.defaultSystemLanguageCode

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    TR("tr"),
    EN("en"),
    DE("de");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: SYSTEM

        fun resolve(
            setting: AppLanguage,
            systemLanguageCode: String = defaultSystemLanguageCode()
        ): AppLanguage {
            if (setting != SYSTEM) return setting
            val lower = systemLanguageCode.trim().lowercase()
            return when {
                lower.startsWith("tr") -> TR
                lower.startsWith("de") -> DE
                lower.startsWith("en") -> EN
                else -> EN
            }
        }
    }
}
