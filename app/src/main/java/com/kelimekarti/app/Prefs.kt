package com.kelimekarti.app

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

object Prefs {
    private const val PREF_NAME = "kelimekarti_prefs"
    private const val KEY_API_KEY = "gemini_api_key"
    private const val KEY_MODEL = "gemini_model"
    private const val KEY_AUTO_SAVE = "auto_save"
    private const val KEY_AUTO_SPEAK = "auto_speak"
    private const val KEY_REMINDER_ENABLED = "reminder_enabled"
    private const val KEY_REMINDER_HOUR = "reminder_hour"
    private const val KEY_SORT = "sort_mode"
    private const val KEY_FLASH_REVERSE = "flash_reverse"
    private const val KEY_SPEECH_RATE = "speech_rate"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_FREE_BANNER_DISMISSED = "free_banner_dismissed"

    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
    val SUGGESTED_MODELS = listOf("gemini-3.5-flash-lite", "gemini-3.6-flash", "gemma-4-31b-it")
    val FALLBACK_MODELS = listOf("gemini-3.5-flash-lite", "gemma-4-31b-it", "gemini-3.6-flash")

    private val DEPRECATED_MODELS = setOf(
        "gemini-2.5-flash",
        "gemini-2.5-pro",
        "gemini-2.5-flash-lite",
        "gemini-2.0-flash",
        "gemini-2.0-flash-lite",
        "gemini-3.5-flash"
    )

    private fun sp(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getApiKey(context: Context): String =
        sp(context).getString(KEY_API_KEY, "")?.trim().orEmpty()

    fun setApiKey(context: Context, apiKey: String) =
        sp(context).edit().putString(KEY_API_KEY, apiKey.trim()).apply()

    fun getModel(context: Context): String {
        val prefs = sp(context)
        val saved = prefs.getString(KEY_MODEL, DEFAULT_MODEL)?.trim().orEmpty()
        if (saved.isEmpty() || saved in DEPRECATED_MODELS) {
            prefs.edit().putString(KEY_MODEL, DEFAULT_MODEL).apply()
            return DEFAULT_MODEL
        }
        return saved
    }

    fun setModel(context: Context, model: String) =
        sp(context).edit().putString(KEY_MODEL, model.trim().ifEmpty { DEFAULT_MODEL }).apply()

    /** Kapalıysa popup sadece çevirir, "Kaydet" butonuyla elle kaydedilir. */
    fun isAutoSave(context: Context) = sp(context).getBoolean(KEY_AUTO_SAVE, true)
    fun setAutoSave(context: Context, v: Boolean) = sp(context).edit().putBoolean(KEY_AUTO_SAVE, v).apply()

    /** Popup ve kartlarda kelimeyi otomatik seslendir. */
    fun isAutoSpeak(context: Context) = sp(context).getBoolean(KEY_AUTO_SPEAK, false)
    fun setAutoSpeak(context: Context, v: Boolean) = sp(context).edit().putBoolean(KEY_AUTO_SPEAK, v).apply()

    fun isReminderEnabled(context: Context) = sp(context).getBoolean(KEY_REMINDER_ENABLED, false)
    fun setReminderEnabled(context: Context, v: Boolean) =
        sp(context).edit().putBoolean(KEY_REMINDER_ENABLED, v).apply()

    fun getReminderHour(context: Context) = sp(context).getInt(KEY_REMINDER_HOUR, 20)
    fun setReminderHour(context: Context, hour: Int) =
        sp(context).edit().putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23)).apply()

    fun getSortMode(context: Context): SortMode =
        runCatching { SortMode.valueOf(sp(context).getString(KEY_SORT, SortMode.RECENT.name)!!) }
            .getOrDefault(SortMode.RECENT)

    fun setSortMode(context: Context, mode: SortMode) =
        sp(context).edit().putString(KEY_SORT, mode.name).apply()

    /** Kartlarda ters yön: Türkçe anlam gösterilir, İngilizcesi tahmin edilir. */
    fun isFlashReverse(context: Context) = sp(context).getBoolean(KEY_FLASH_REVERSE, false)
    fun setFlashReverse(context: Context, v: Boolean) =
        sp(context).edit().putBoolean(KEY_FLASH_REVERSE, v).apply()

    fun getSpeechRate(context: Context) = sp(context).getFloat(KEY_SPEECH_RATE, 0.9f)
    fun setSpeechRate(context: Context, rate: Float) =
        sp(context).edit().putFloat(KEY_SPEECH_RATE, rate.coerceIn(0.5f, 1.5f)).apply()

    fun getThemeMode(context: Context): Int =
        sp(context).getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    fun setThemeMode(context: Context, mode: Int) =
        sp(context).edit().putInt(KEY_THEME_MODE, mode).apply()

    fun isFreeBannerDismissed(context: Context) = sp(context).getBoolean(KEY_FREE_BANNER_DISMISSED, false)
    fun setFreeBannerDismissed(context: Context, v: Boolean) =
        sp(context).edit().putBoolean(KEY_FREE_BANNER_DISMISSED, v).apply()
}
