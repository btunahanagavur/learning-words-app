package com.snapword.app.domain

enum class ShareCardType { BADGE, WEEKLY, STREAK, MONTHLY }

/**
 * Cihazda 1080x1350 PNG olarak çizilecek paylaşım kartının içeriği.
 * Varsayılan olarak yalnızca sayı, rozet ve uygulama adı içerir; kelime listesi kapalıdır.
 */
data class ShareCardContent(
    val type: ShareCardType,
    val headline: String,
    val metric: String,
    val subtitle: String,
    val footer: String = "Boltfolio",
    val badgeTitle: String = "",
    val badgeLevel: Int = 0,
    val optionalWords: List<String> = emptyList()
) {
    companion object {
        fun fromStats(
            type: ShareCardType,
            stats: DashboardStats,
            badges: List<BadgeState>,
            includeWords: Boolean = false,
            sampleWords: List<String> = emptyList(),
            topField: String? = null
        ): ShareCardContent {
            val safeWords = if (includeWords) {
                sampleWords.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(6)
            } else {
                emptyList()
            }
            return when (type) {
                ShareCardType.BADGE -> {
                    val best = badges.filter { it.level > 0 }.maxByOrNull { it.level }
                        ?: badges.firstOrNull()
                    val title = best?.title ?: "Kelime Avcısı"
                    val lvl = best?.level ?: 0
                    ShareCardContent(
                        type = type,
                        headline = title,
                        metric = if (lvl > 0) "Seviye $lvl" else "${best?.value ?: 0}",
                        subtitle = if (best?.nextTarget != null) "Sonraki hedef: ${best.nextTarget}" else "${stats.learned} kelime öğrenildi",
                        badgeTitle = title,
                        badgeLevel = lvl,
                        optionalWords = safeWords
                    )
                }
                ShareCardType.WEEKLY -> {
                    val delta = stats.weekCurrent - stats.weekPrevious
                    val diffText = when {
                        stats.weekPrevious <= 0 -> "Haftalık toplam cevap"
                        delta >= 0 -> "Geçen haftanın aynı gününe göre +$delta"
                        else -> "Geçen haftanın aynı gününe göre $delta"
                    }
                    ShareCardContent(
                        type = type,
                        headline = "Haftalık Özet",
                        metric = "${stats.weekCurrent}",
                        subtitle = "$diffText · %${stats.accuracyPct} doğruluk",
                        optionalWords = safeWords
                    )
                }
                ShareCardType.STREAK -> ShareCardContent(
                    type = type,
                    headline = "Günlük Seri",
                    metric = "${stats.streak} gün",
                    subtitle = "En uzun seri: ${stats.bestStreak} gün · ${stats.freezesLeft} dondurma",
                    optionalWords = safeWords
                )
                ShareCardType.MONTHLY -> {
                    val fieldSuffix = if (!topField.isNullOrBlank()) " · En güçlü alan: $topField" else ""
                    ShareCardContent(
                        type = type,
                        headline = "Aylık Özet",
                        metric = "${stats.monthCurrent}",
                        subtitle = "${stats.learned} öğrenilen kelime$fieldSuffix",
                        optionalWords = safeWords
                    )
                }
            }
        }
    }
}
