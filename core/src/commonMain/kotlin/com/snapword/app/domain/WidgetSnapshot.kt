package com.snapword.app.domain

/**
 * Android widget'ları ve Windows mini kartının paylaştığı veritabanı/API anahtarı bağımsız özet.
 */
data class WidgetSnapshot(
    val dueCount: Int,
    val streak: Int,
    val todayAnswers: Int,
    val goal: Int,
    val wordId: Long = 0L,
    val wordEn: String = "",
    val wordTr: String = "",
    val wordMeta: String = "",
    val exampleEn: String = "",
    val updatedAt: Long = 0L
)
