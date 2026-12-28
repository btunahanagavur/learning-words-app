package com.snapword.app.data.remote

import com.snapword.app.platform.nowMillis
import kotlin.concurrent.Volatile

/**
 * Shared 10-minute cooldown after an HTTP 429 from the free translation server so both
 * background workers and popup sentence/word lookups immediately skip hammering it.
 */
class FreeServerCooldown(
    private val clock: () -> Long = { nowMillis() },
    private val cooldownMs: Long = COOLDOWN_MS
) {
    @Volatile
    private var rateLimitedUntilMs: Long = 0L

    fun markRateLimited(customCooldownMs: Long = cooldownMs) {
        val next = clock() + customCooldownMs
        if (next > rateLimitedUntilMs) {
            rateLimitedUntilMs = next
        }
    }

    fun remainingMs(): Long = (rateLimitedUntilMs - clock()).coerceAtLeast(0L)

    fun isActive(): Boolean = remainingMs() > 0L

    fun clear() {
        rateLimitedUntilMs = 0L
    }

    companion object {
        const val COOLDOWN_MS = 10 * 60_000L
        val shared = FreeServerCooldown()
    }
}
