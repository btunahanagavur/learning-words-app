package com.vocabolt.desktop.service

import com.snapword.app.data.remote.AllowedRemoteHosts
import com.snapword.app.data.remote.HttpClientFactory
import com.snapword.app.domain.Sha256
import com.snapword.app.domain.sync.OAuthHelper
import com.sun.net.httpserver.HttpServer
import com.vocabolt.desktop.data.DesktopSecretStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.awt.Desktop
import java.net.InetSocketAddress
import java.net.URI
import java.security.SecureRandom

/**
 * Anahtarsız AI aracısı için Drive eşitlemesinden bağımsız masaüstü Google ID token girişi (`openid`).
 * Yalnızca `openid` kapsamı istenir; `drive.appdata` kesinlikle istenmez.
 */
class DesktopAiProxyAuth(
    private val secretStore: DesktopSecretStore,
    private val client: OkHttpClient = HttpClientFactory.client,
    private val clientIdProvider: () -> String = {
        System.getenv("VOCABOLT_AI_PROXY_OAUTH_CLIENT_ID")?.trim()
            .takeUnless { it.isNullOrEmpty() }
            ?: System.getenv("VOCABOLT_DESKTOP_OAUTH_CLIENT_ID")?.trim()
                .takeUnless { it.isNullOrEmpty() }
            ?: System.getProperty("vocabolt.desktop.oauthClientId")?.trim().orEmpty()
    },
    private val clientSecretProvider: () -> String = {
        System.getenv("VOCABOLT_AI_PROXY_OAUTH_CLIENT_SECRET")?.trim()
            .takeUnless { it.isNullOrEmpty() }
            ?: System.getenv("VOCABOLT_DESKTOP_OAUTH_CLIENT_SECRET")?.trim().orEmpty()
    }
) {
    private val random = SecureRandom()

    @Volatile
    private var cachedIdToken: String = ""

    @Volatile
    private var cachedExpiresAtMs: Long = 0L

    fun isConfigured(): Boolean = clientIdProvider().isNotBlank()

    fun isSignedIn(): Boolean = secretStore.hasAiProxyRefreshToken() || cachedIdToken.isNotBlank()

    suspend fun signInInteractive(): DesktopAuthResult = withContext(Dispatchers.IO) {
        val clientId = clientIdProvider()
        if (clientId.isBlank()) {
            return@withContext DesktopAuthResult.NotConfigured(
                "AI aracısı için Google istemci kimliği yapılandırılmamış (VOCABOLT_AI_PROXY_OAUTH_CLIENT_ID)."
            )
        }

        val verifier = OAuthHelper.base64UrlNoPadding(ByteArray(32).also { random.nextBytes(it) })
        val challenge = OAuthHelper.base64UrlNoPadding(Sha256.digest(verifier.encodeToByteArray()))
        val state = OAuthHelper.base64UrlNoPadding(ByteArray(16).also { random.nextBytes(it) })

        val codeDeferred = CompletableDeferred<Result<String>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        val redirectUri = "http://127.0.0.1:$port/callback"

        server.createContext("/callback") { exchange ->
            val params = OAuthHelper.parseQueryParams(exchange.requestURI.rawQuery.orEmpty())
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
                    "<html><body style='font-family:sans-serif;padding:32px'><h2>Google kimliği hazır</h2><p>Boltfolio'ya dönebilir, bu sekmeyi kapatabilirsin.</p></body></html>"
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
                append("?client_id=").append(OAuthHelper.percentEncode(clientId))
                append("&redirect_uri=").append(OAuthHelper.percentEncode(redirectUri))
                append("&response_type=code")
                append("&scope=").append(OAuthHelper.percentEncode(SCOPE_OPENID))
                append("&code_challenge=").append(OAuthHelper.percentEncode(challenge))
                append("&code_challenge_method=S256")
                append("&state=").append(OAuthHelper.percentEncode(state))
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

    suspend fun getValidIdToken(): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (cachedIdToken.isNotBlank() && now < cachedExpiresAtMs - 60_000L) {
            return@withContext cachedIdToken
        }
        val refresh = secretStore.getAiProxyRefreshToken()
        val clientId = clientIdProvider()
        if (refresh.isBlank() || clientId.isBlank()) return@withContext ""
        when (val res = refreshIdToken(clientId, refresh)) {
            is DesktopAuthResult.Success -> res.accessToken
            else -> ""
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val tokenToRevoke = secretStore.getAiProxyRefreshToken()
        if (tokenToRevoke.isNotBlank()) {
            runCatching {
                val url = "https://oauth2.googleapis.com/revoke"
                AllowedRemoteHosts.validateUrl(url, AllowedRemoteHosts.DRIVE_SYNC_HOSTS)
                val body = FormBody.Builder().add("token", tokenToRevoke).build()
                val req = Request.Builder().url(url).post(body).build()
                client.newCall(req).execute().close()
            }
        }
        cachedIdToken = ""
        cachedExpiresAtMs = 0L
        secretStore.setAiProxyRefreshToken("")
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
                    return@runCatching DesktopAuthResult.Failed("OAuth belirteci alınamadı (HTTP ${resp.code}).")
                }
                val parsed = OAuthHelper.parseTokenResponse(resp.body?.string().orEmpty())
                if (parsed.id_token.isBlank()) {
                    return@runCatching DesktopAuthResult.Failed("Google ID token alınamadı.")
                }
                cachedIdToken = parsed.id_token
                cachedExpiresAtMs = System.currentTimeMillis() + parsed.expires_in * 1_000L
                if (parsed.refresh_token.isNotBlank()) {
                    secretStore.setAiProxyRefreshToken(parsed.refresh_token)
                }
                DesktopAuthResult.Success(parsed.id_token)
            }
        }.getOrElse { DesktopAuthResult.Failed("Google giriş sunucusuna bağlanılamadı.") }
    }

    private fun refreshIdToken(clientId: String, refreshToken: String): DesktopAuthResult {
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
                    return@runCatching DesktopAuthResult.Failed("Kimlik yenilenemedi (HTTP ${resp.code}).")
                }
                val parsed = OAuthHelper.parseTokenResponse(resp.body?.string().orEmpty())
                if (parsed.id_token.isBlank()) {
                    return@runCatching DesktopAuthResult.Failed("Geçersiz kimlik yanıtı.")
                }
                cachedIdToken = parsed.id_token
                cachedExpiresAtMs = System.currentTimeMillis() + parsed.expires_in * 1_000L
                DesktopAuthResult.Success(parsed.id_token)
            }
        }.getOrElse { DesktopAuthResult.Failed("Google giriş sunucusuna bağlanılamadı.") }
    }

    companion object {
        const val SCOPE_OPENID = "openid"
        private const val AUTH_TIMEOUT_MS = 3L * 60L * 1_000L
    }
}
