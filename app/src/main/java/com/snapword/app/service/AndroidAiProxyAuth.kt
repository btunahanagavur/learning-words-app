package com.snapword.app.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.GetSignInIntentRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.tasks.Task
import com.snapword.app.BuildConfig
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.local.SecretStore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Anahtarsız AI aracısı için Drive eşitlemesinden bağımsız Google ID token girişi (`openid`).
 * Drive kapsamı (`drive.appdata`) kesinlikle istenmez.
 */
class AndroidAiProxyAuth(
    private val context: Context,
    private val secretStore: SecretStore,
    private val prefs: PrefsStore,
    private val serverClientIdProvider: () -> String = { BuildConfig.AI_PROXY_WEB_CLIENT_ID.trim() }
) {
    private val signInClient by lazy { Identity.getSignInClient(context.applicationContext) }

    fun isConfigured(): Boolean = serverClientIdProvider().isNotBlank()

    fun isSignedIn(): Boolean = secretStore.getAiProxyIdToken().isNotBlank()

    fun getStoredIdToken(): String = secretStore.getAiProxyIdToken()

    suspend fun createSignInIntent(): Result<PendingIntent> {
        val clientId = serverClientIdProvider()
        if (clientId.isBlank()) {
            return Result.failure(
                IllegalStateException("Google kimlik istemci kimliği yapılandırılmamış (VOCABOLT_AI_PROXY_WEB_CLIENT_ID).")
            )
        }
        val req = GetSignInIntentRequest.builder()
            .setServerClientId(clientId)
            .build()
        return runCatching { signInClient.getSignInIntent(req).awaitTask() }
    }

    fun handleSignInResult(data: Intent?): Result<String> {
        if (data == null) return Result.failure(IllegalStateException("Google girişi iptal edildi."))
        return runCatching {
            val credential = signInClient.getSignInCredentialFromIntent(data)
            val idToken = credential.googleIdToken?.trim().orEmpty()
            if (idToken.isEmpty()) {
                error("Google ID token alınamadı.")
            }
            secretStore.setAiProxyIdToken(idToken)
            prefs.refreshAiProxyAuthState()
            idToken
        }
    }

    fun signOut() {
        secretStore.setAiProxyIdToken("")
        prefs.refreshAiProxyAuthState()
        runCatching { signInClient.signOut() }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { res ->
            if (!cont.isCancelled) cont.resume(res)
        }
        addOnFailureListener { err ->
            if (!cont.isCancelled) cont.resumeWithException(err)
        }
    }
}
