package com.snapword.app.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.local.SecretStore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface AndroidAuthResult {
    data class Authorized(val accessToken: String) : AndroidAuthResult
    data class NeedsResolution(val pendingIntent: PendingIntent) : AndroidAuthResult
    data class Failed(val message: String) : AndroidAuthResult
}

/**
 * Android Google Identity `AuthorizationClient` istemcisi.
 * Yalnızca `https://www.googleapis.com/auth/drive.appdata` izni istenir.
 */
class AndroidDriveAuth(
    private val context: Context,
    private val secretStore: SecretStore,
    private val prefs: PrefsStore
) {
    private val client by lazy { Identity.getAuthorizationClient(context.applicationContext) }

    suspend fun authorizeSilent(): AndroidAuthResult {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(SCOPE_APP_DATA)))
            .build()
        return runCatching {
            val result = client.authorize(request).awaitTask()
            mapResult(result)
        }.getOrElse { err ->
            AndroidAuthResult.Failed(err.message ?: "Google yetkilendirmesi başarısız.")
        }
    }

    fun handleAuthorizationResult(data: Intent?): AndroidAuthResult {
        if (data == null) return AndroidAuthResult.Failed("Google girişi iptal edildi.")
        return runCatching {
            val result = client.getAuthorizationResultFromIntent(data)
            mapResult(result)
        }.getOrElse { err ->
            AndroidAuthResult.Failed(err.message ?: "Google yetkilendirmesi alınamadı.")
        }
    }

    fun signOut() {
        secretStore.setDriveToken("")
        prefs.setSyncDisconnected()
    }

    private fun mapResult(result: AuthorizationResult): AndroidAuthResult {
        if (result.hasResolution()) {
            val intent = result.pendingIntent
                ?: return AndroidAuthResult.Failed("Google giriş penceresi açılamadı.")
            return AndroidAuthResult.NeedsResolution(intent)
        }
        val token = result.accessToken?.trim().orEmpty()
        if (token.isEmpty()) {
            return AndroidAuthResult.Failed("Erişim belirteci alınamadı.")
        }
        secretStore.setDriveToken(token)
        prefs.setSyncConnected("")
        return AndroidAuthResult.Authorized(token)
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { res ->
            if (!cont.isCancelled) cont.resume(res)
        }
        addOnFailureListener { err ->
            if (!cont.isCancelled) cont.resumeWithException(err)
        }
    }

    companion object {
        const val SCOPE_APP_DATA = "https://www.googleapis.com/auth/drive.appdata"
    }
}
