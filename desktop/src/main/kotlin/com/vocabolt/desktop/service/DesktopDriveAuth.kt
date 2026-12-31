package com.vocabolt.desktop.service

import com.snapword.app.data.remote.AllowedRemoteHosts
import com.snapword.app.data.remote.HttpClientFactory
import com.snapword.app.domain.Sha256
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.awt.Desktop
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.Base64

@Serializable
private data class OAuthTokenResponse(
    val access_token: String = "",
    val refresh_token: String = "",
    val expires_in: Long = 3600L
)

@Serializable
private data class OAuthErrorResponse(
    val error: String = ""
)

sealed interface DesktopAuthResult {
    data class Success(val accessToken: String) : DesktopAuthResult
    data class NotConfigured(val message: String) : DesktopAuthResult
    data class Failed(val message: String) : DesktopAuthResult
}

/**
 * Windows masaüstü için sistem tarayıcısı + loopback (`127.0.0.1:0`) + PKCE (S256) Google Drive girişi.
 * Yalnızca `drive.appdata` kapsamı istenir; yenileme anahtarı yalnızca `DesktopSecretStore` (DPAPI) içinde durur.
 */
class DesktopDriveAuth(
    private val secretStore: DesktopSecretStore,
    private val prefs: DesktopPrefsStore,
    private val client: OkHttpClient = HttpClientFactory.client,
    private val clientIdProvider: () -> String = {
        System.getenv("VOCABOLT_DESKTOP_OAUTH_CLIENT_ID")?.trim()
            .takeUnless { it.isNullOrEmpty() }
            ?: System.getProperty("vocabolt.desktop.oauthClientId")?.trim()
                .takeUnless { it.isNullOrEmpty() }
            ?: bundledOAuth("client_id").takeUnless { it.isBlank() }
            ?: prefs.settings.value.customOAuthClientId.trim()
    },
    private val clientSecretProvider: () -> String = {
        System.getenv("VOCABOLT_DESKTOP_OAUTH_CLIENT_SECRET")?.trim()
            .takeUnless { it.isNullOrEmpty() }
            ?: bundledOAuth("client_secret").takeUnless { it.isBlank() }
            ?: secretStore.getCustomOAuthClientSecret()
    }
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val random = SecureRandom()

    @Volatile
    private var cachedAccessToken: String = ""

    @Volatile
    private var cachedExpiresAtMs: Long = 0L

    fun isConfigured(): Boolean = clientIdProvider().isNotBlank()

    fun isSignedIn(): Boolean = secretStore.hasDriveRefreshToken() && prefs.settings.value.syncEnabled

    suspend fun signInInteractive(): DesktopAuthResult = withContext(Dispatchers.IO) {
        val clientId = clientIdProvider()
        if (clientId.isBlank()) {
            return@withContext DesktopAuthResult.NotConfigured(
                "Masaüstü Google Drive istemci kimliği yapılandırılmamış (VOCABOLT_DESKTOP_OAUTH_CLIENT_ID)."
            )
        }

        val verifierBytes = ByteArray(32).also { random.nextBytes(it) }
        val verifier = base64Url(verifierBytes)
        val challenge = base64Url(Sha256.digest(verifier.encodeToByteArray()))
        val state = base64Url(ByteArray(16).also { random.nextBytes(it) })

        val codeDeferred = CompletableDeferred<Result<String>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        val redirectUri = "http://127.0.0.1:$port/callback"

        server.createContext("/callback") { exchange ->
            val query = exchange.requestURI.rawQuery.orEmpty()
            val params = query.split('&')
                .mapNotNull { part ->
                    val idx = part.indexOf('=')
                    if (idx <= 0) null else part.substring(0, idx) to java.net.URLDecoder.decode(part.substring(idx + 1), Charsets.UTF_8.name())
                }
                .toMap()

            val returnedState = params["state"].orEmpty()
            val error = params["error"]
            val code = params["code"]
            val html = when {
                error != null -> {
                    codeDeferred.complete(Result.failure(IllegalStateException("Giriş iptal edildi.")))
                    "<html><body style='font-family:sans-serif;padding:32px'><h2>Giriş iptal edildi</h2><p>Bu sekmeyi kapatabilirsin.</p></body></html>"
                }
                returnedState != state || code.isNullOrBlank() -> {
                    codeDeferred.complete(Result.failure(IllegalStateException("Geçersiz OAuth yanıtı.")))
                    "<html><body style='font-family:sans-serif;padding:32px'><h2>Doğrulama başarısız</h2><p>Lütfen Boltfolio'dan tekrar dene.</p></body></html>"
                }
                else -> {
                    codeDeferred.complete(Result.success(code))
                    "<html><body style='font-family:sans-serif;padding:32px'><h2>Bağlantı hazır</h2><p>Boltfolio'ya dönebilir, bu sekmeyi kapatabilirsin.</p></body></html>"
                }
            }
            val bytes = html.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "text/html; charset=UTF-8")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }

        try {
            server.start()
            val authUrl = buildString {
                append("https://accounts.google.com/o/oauth2/v2/auth")
                append("?client_id=").append(enc(clientId))
                append("&redirect_uri=").append(enc(redirectUri))
                append("&response_type=code")
                append("&scope=").append(enc(SCOPE_APP_DATA))
                append("&code_challenge=").append(enc(challenge))
                append("&code_challenge_method=S256")
                append("&state=").append(enc(state))
                append("&access_type=offline")
                append("&prompt=consent")
            }
            AllowedRemoteHosts.validateUrl(authUrl, AllowedRemoteHosts.DRIVE_SYNC_HOSTS)
            val opened = runCatching {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().browse(URI(authUrl))
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (!opened) {
                return@withContext DesktopAuthResult.Failed("Varsayılan tarayıcı açılamadı.")
            }

            val codeResult = withTimeoutOrNull(AUTH_TIMEOUT_MS) { codeDeferred.await() }
                ?: return@withContext DesktopAuthResult.Failed("Giriş zaman aşımına uğradı.")
            val code = codeResult.getOrElse {
                return@withContext DesktopAuthResult.Failed(it.message ?: "Giriş tamamlanamadı.")
            }
            exchangeCode(clientId, code, verifier, redirectUri)
        } finally {
            runCatching { server.stop(0) }
        }
    }

    suspend fun getValidAccessToken(): DesktopAuthResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (cachedAccessToken.isNotBlank() && now < cachedExpiresAtMs - 60_000L) {
            return@withContext DesktopAuthResult.Success(cachedAccessToken)
        }
        val refresh = secretStore.getDriveRefreshToken()
        if (refresh.isBlank()) {
            return@withContext DesktopAuthResult.Failed("Google hesabı bağlı değil.")
        }
        val clientId = clientIdProvider()
        if (clientId.isBlank()) {
            return@withContext DesktopAuthResult.NotConfigured(
                "Masaüstü Google Drive istemci kimliği yapılandırılmamış (VOCABOLT_DESKTOP_OAUTH_CLIENT_ID)."
            )
        }
        refreshAccessToken(clientId, refresh)
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val tokenToRevoke = secretStore.getDriveRefreshToken().ifBlank { cachedAccessToken }
        if (tokenToRevoke.isNotBlank()) {
            runCatching {
                val url = "https://oauth2.googleapis.com/revoke"
                AllowedRemoteHosts.validateUrl(url, AllowedRemoteHosts.DRIVE_SYNC_HOSTS)
                val body = FormBody.Builder().add("token", tokenToRevoke).build()
                val req = Request.Builder().url(url).post(body).build()
                client.newCall(req).execute().close()
            }
        }
        cachedAccessToken = ""
        cachedExpiresAtMs = 0L
        secretStore.setDriveRefreshToken("")
        prefs.setSyncDisconnected()
    }

    private fun exchangeCode(
        clientId: String,
        code: String,
        verifier: String,
        redirectUri: String
    ): DesktopAuthResult {
        val url = "https://oauth2.googleapis.com/token"
        AllowedRemoteHosts.validateUrl(url, AllowedRemoteHosts.DRIVE_SYNC_HOSTS)
        val form = FormBody.Builder()
            .add("client_id", clientId)
            .add("code", code)
            .add("code_verifier", verifier)
            .add("grant_type", "authorization_code")
            .add("redirect_uri", redirectUri)
        val secret = clientSecretProvider()
        if (secret.isNotBlank()) form.add("client_secret", secret)
        val req = Request.Builder().url(url).post(form.build()).build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val errCode = runCatching {
                        json.decodeFromString<OAuthErrorResponse>(resp.body?.string().orEmpty()).error.trim()
                    }.getOrDefault("")
                    val suffix = if (errCode.isNotEmpty()) ": $errCode" else ""
                    return@runCatching DesktopAuthResult.Failed("OAuth belirteci alınamadı (HTTP ${resp.code}$suffix).")
                }
                val parsed = json.decodeFromString<OAuthTokenResponse>(resp.body?.string().orEmpty())
                if (parsed.access_token.isBlank()) {
                    return@runCatching DesktopAuthResult.Failed("Geçersiz OAuth yanıtı.")
                }
                cachedAccessToken = parsed.access_token
                cachedExpiresAtMs = System.currentTimeMillis() + parsed.expires_in * 1_000L
                if (parsed.refresh_token.isNotBlank()) {
                    secretStore.setDriveRefreshToken(parsed.refresh_token)
                }
                prefs.setSyncConnected("")
                DesktopAuthResult.Success(parsed.access_token)
            }
        }.getOrElse { DesktopAuthResult.Failed("Google giriş sunucusuna bağlanılamadı.") }
    }

    private fun refreshAccessToken(clientId: String, refreshToken: String): DesktopAuthResult {
        val url = "https://oauth2.googleapis.com/token"
        AllowedRemoteHosts.validateUrl(url, AllowedRemoteHosts.DRIVE_SYNC_HOSTS)
        val form = FormBody.Builder()
            .add("client_id", clientId)
            .add("refresh_token", refreshToken)
            .add("grant_type", "refresh_token")
        val secret = clientSecretProvider()
        if (secret.isNotBlank()) form.add("client_secret", secret)
        val req = Request.Builder().url(url).post(form.build()).build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val errCode = runCatching {
                        json.decodeFromString<OAuthErrorResponse>(resp.body?.string().orEmpty()).error.trim()
                    }.getOrDefault("")
                    val suffix = if (errCode.isNotEmpty()) ": $errCode" else ""
                    return@runCatching DesktopAuthResult.Failed("Oturum yenilenemedi (HTTP ${resp.code}$suffix).")
                }
                val parsed = json.decodeFromString<OAuthTokenResponse>(resp.body?.string().orEmpty())
                if (parsed.access_token.isBlank()) {
                    return@runCatching DesktopAuthResult.Failed("Geçersiz yenileme yanıtı.")
                }
                cachedAccessToken = parsed.access_token
                cachedExpiresAtMs = System.currentTimeMillis() + parsed.expires_in * 1_000L
                DesktopAuthResult.Success(parsed.access_token)
            }
        }.getOrElse { DesktopAuthResult.Failed("Google giriş sunucusuna bağlanılamadı.") }
    }

    private fun base64Url(bytes: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    private fun enc(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

    companion object {
        /**
         * Derlemede eklenen masaüstü istemci bilgisi. Kurulu uygulamadaki "secret" gizli sayılmaz,
         * girişi PKCE ve `state` korur. Gemini anahtarı asla buraya konmaz.
         */
        fun bundledOAuth(key: String): String = runCatching {
            DesktopDriveAuth::class.java.getResourceAsStream("/oauth.properties")?.use { input ->
                java.util.Properties().apply { load(input) }.getProperty(key)
            }
        }.getOrNull()?.trim().orEmpty()

        const val SCOPE_APP_DATA = "https://www.googleapis.com/auth/drive.appdata"
        private const val AUTH_TIMEOUT_MS = 3L * 60L * 1_000L
    }
}
