package com.vocabolt.ui.platform

import com.snapword.app.data.remote.AllowedRemoteHosts
import com.snapword.app.domain.Sha256
import com.snapword.app.domain.sync.OAuthHelper
import com.snapword.app.platform.nowMillis
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AuthenticationServices.ASPresentationAnchor
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setHTTPBody
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.random.Random

sealed interface IosAuthResult {
    data class Success(val token: String) : IosAuthResult
    data class NotConfigured(val message: String) : IosAuthResult
    data class Failed(val message: String) : IosAuthResult
}

/**
 * iOS `ASWebAuthenticationSession` + PKCE (S256) Google OAuth yöneticisi.
 * - Drive eşitleme (`drive.appdata`) ve anahtarsız AI aracısı (`openid`) belirteçleri ve Keychain kayıtları birbirinden tamamen ayrıdır.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosDriveAuth(
    private val secretStore: IosSecretStore,
    private val prefs: IosPrefsStore,
    private val clientIdProvider: () -> String = {
        (NSBundle.mainBundle.objectForInfoDictionaryKey("VocaBoltGoogleClientId") as? String)
            ?.trim().orEmpty()
    }
) {
    private var activeSession: ASWebAuthenticationSession? = null
    private var activeProvider: NSObject? = null

    private var cachedDriveAccessToken: String = ""
    private var cachedDriveExpiresAtMs: Long = 0L

    private var cachedAiIdToken: String = ""
    private var cachedAiExpiresAtMs: Long = 0L

    fun isDriveConfigured(): Boolean =
        clientIdProvider().let { it.isNotBlank() && OAuthHelper.reversedIosClientScheme(it) != null }

    fun isDriveSignedIn(): Boolean =
        secretStore.hasDriveRefreshToken() && prefs.settings.value.syncEnabled

    fun isAiProxySignedIn(): Boolean =
        secretStore.hasAiProxyRefreshToken() || cachedAiIdToken.isNotBlank()

    suspend fun signInDrive(): IosAuthResult =
        signInWithPkce(scope = SCOPE_APP_DATA, isDrive = true)

    suspend fun signInAiProxy(): IosAuthResult =
        signInWithPkce(scope = SCOPE_OPENID, isDrive = false)

    suspend fun getValidDriveAccessToken(): IosAuthResult {
        val now = nowMillis()
        if (cachedDriveAccessToken.isNotBlank() && now < cachedDriveExpiresAtMs - 60_000L) {
            return IosAuthResult.Success(cachedDriveAccessToken)
        }
        val refresh = secretStore.getDriveRefreshToken()
        if (refresh.isBlank()) return IosAuthResult.Failed("Google hesabı bağlı değil.")
        val clientId = clientIdProvider()
        if (clientId.isBlank()) return notConfiguredResult()
        return refreshToken(clientId = clientId, refreshToken = refresh, isDrive = true)
    }

    suspend fun getValidAiProxyIdToken(): String {
        val now = nowMillis()
        if (cachedAiIdToken.isNotBlank() && now < cachedAiExpiresAtMs - 60_000L) {
            return cachedAiIdToken
        }
        val refresh = secretStore.getAiProxyRefreshToken()
        val clientId = clientIdProvider()
        if (refresh.isBlank() || clientId.isBlank()) return ""
        return when (val res = refreshToken(clientId = clientId, refreshToken = refresh, isDrive = false)) {
            is IosAuthResult.Success -> res.token
            else -> ""
        }
    }

    suspend fun signOutDrive() {
        val tok = secretStore.getDriveRefreshToken().ifBlank { cachedDriveAccessToken }
        revokeTokenQuietly(tok)
        cachedDriveAccessToken = ""
        cachedDriveExpiresAtMs = 0L
        secretStore.setDriveRefreshToken("")
        prefs.setSyncDisconnected()
    }

    suspend fun signOutAiProxy() {
        val tok = secretStore.getAiProxyRefreshToken()
        revokeTokenQuietly(tok)
        cachedAiIdToken = ""
        cachedAiExpiresAtMs = 0L
        secretStore.setAiProxyRefreshToken("")
        prefs.refreshAiProxySignIn()
    }

    private fun notConfiguredResult(): IosAuthResult.NotConfigured =
        IosAuthResult.NotConfigured(
            "iOS Google istemci kimliği Info.plist (VocaBoltGoogleClientId) içinde yapılandırılmamış."
        )

    private suspend fun signInWithPkce(scope: String, isDrive: Boolean): IosAuthResult {
        val clientId = clientIdProvider()
        val scheme = OAuthHelper.reversedIosClientScheme(clientId)
            ?: return notConfiguredResult()
        val redirectUri = "$scheme:/oauth2redirect/google"
        val verifier = OAuthHelper.base64UrlNoPadding(randomBytes(32))
        val challenge = OAuthHelper.base64UrlNoPadding(Sha256.digest(verifier.encodeToByteArray()))
        val state = OAuthHelper.base64UrlNoPadding(randomBytes(16))

        val authUrlStr = buildString {
            append("https://accounts.google.com/o/oauth2/v2/auth")
            append("?client_id=").append(OAuthHelper.percentEncode(clientId))
            append("&redirect_uri=").append(OAuthHelper.percentEncode(redirectUri))
            append("&response_type=code")
            append("&scope=").append(OAuthHelper.percentEncode(scope))
            append("&code_challenge=").append(OAuthHelper.percentEncode(challenge))
            append("&code_challenge_method=S256")
            append("&state=").append(OAuthHelper.percentEncode(state))
            append("&access_type=offline")
            append("&prompt=consent")
        }
        AllowedRemoteHosts.validateUrl(authUrlStr, AllowedRemoteHosts.DRIVE_SYNC_HOSTS)
        val authUrl = NSURL.URLWithString(authUrlStr)
            ?: return IosAuthResult.Failed("Google giriş adresi oluşturulamadı.")

        val callbackDeferred = CompletableDeferred<Result<NSURL>>()
        val provider = object : NSObject(), ASWebAuthenticationPresentationContextProvidingProtocol {
            override fun presentationAnchorForWebAuthenticationSession(
                session: ASWebAuthenticationSession
            ): ASPresentationAnchor = keyWindow() ?: UIWindow()
        }

        NSOperationQueue.mainQueue.addOperationWithBlock {
            val session = ASWebAuthenticationSession(
                uRL = authUrl,
                callbackURLScheme = scheme,
                completionHandler = { url, error ->
                    activeSession = null
                    activeProvider = null
                    when {
                        error != null -> callbackDeferred.complete(
                            Result.failure(IllegalStateException("Giriş iptal edildi."))
                        )
                        url == null -> callbackDeferred.complete(
                            Result.failure(IllegalStateException("OAuth yanıtı alınamadı."))
                        )
                        else -> callbackDeferred.complete(Result.success(url))
                    }
                }
            )
            session.presentationContextProvider = provider
            session.prefersEphemeralWebBrowserSession = false
            activeProvider = provider
            activeSession = session
            if (!session.start()) {
                activeSession = null
                activeProvider = null
                callbackDeferred.complete(Result.failure(IllegalStateException("Tarayıcı oturumu başlatılamadı.")))
            }
        }

        val callbackUrl = callbackDeferred.await().getOrElse {
            return IosAuthResult.Failed(it.message ?: "Giriş tamamlanamadı.")
        }
        val params = OAuthHelper.parseQueryParams(callbackUrl.query.orEmpty())
        if (params["error"] != null) {
            return IosAuthResult.Failed("Giriş iptal edildi.")
        }
        val returnedState = params["state"].orEmpty()
        val code = params["code"].orEmpty()
        if (returnedState != state || code.isEmpty()) {
            return IosAuthResult.Failed("Geçersiz OAuth yanıtı.")
        }
        return exchangeCode(
            clientId = clientId,
            code = code,
            verifier = verifier,
            redirectUri = redirectUri,
            isDrive = isDrive
        )
    }

    private suspend fun exchangeCode(
        clientId: String,
        code: String,
        verifier: String,
        redirectUri: String,
        isDrive: Boolean
    ): IosAuthResult {
        val form = buildString {
            append("client_id=").append(OAuthHelper.percentEncode(clientId))
            append("&code=").append(OAuthHelper.percentEncode(code))
            append("&code_verifier=").append(OAuthHelper.percentEncode(verifier))
            append("&grant_type=authorization_code")
            append("&redirect_uri=").append(OAuthHelper.percentEncode(redirectUri))
        }
        return postTokenForm(form = form, isDrive = isDrive, allowMissingRefresh = false)
    }

    private suspend fun refreshToken(
        clientId: String,
        refreshToken: String,
        isDrive: Boolean
    ): IosAuthResult {
        val form = buildString {
            append("client_id=").append(OAuthHelper.percentEncode(clientId))
            append("&refresh_token=").append(OAuthHelper.percentEncode(refreshToken))
            append("&grant_type=refresh_token")
        }
        return postTokenForm(form = form, isDrive = isDrive, allowMissingRefresh = true)
    }

    private suspend fun postTokenForm(
        form: String,
        isDrive: Boolean,
        allowMissingRefresh: Boolean
    ): IosAuthResult {
        val url = "https://oauth2.googleapis.com/token"
        AllowedRemoteHosts.validateUrl(url, AllowedRemoteHosts.DRIVE_SYNC_HOSTS)
        return runCatching {
            val (code, body) = executeFormPost(url, form)
            if (code !in 200..299) {
                return@runCatching IosAuthResult.Failed("OAuth belirteci alınamadı (HTTP $code).")
            }
            val parsed = OAuthHelper.parseTokenResponse(body)
            if (isDrive) {
                if (parsed.access_token.isBlank()) {
                    return@runCatching IosAuthResult.Failed("Erişim belirteci alınamadı.")
                }
                cachedDriveAccessToken = parsed.access_token
                cachedDriveExpiresAtMs = nowMillis() + parsed.expires_in * 1_000L
                if (parsed.refresh_token.isNotBlank()) {
                    secretStore.setDriveRefreshToken(parsed.refresh_token)
                } else if (!allowMissingRefresh && !secretStore.hasDriveRefreshToken()) {
                    return@runCatching IosAuthResult.Failed("Yenileme belirteci alınamadı.")
                }
                prefs.setSyncConnected("")
                IosAuthResult.Success(parsed.access_token)
            } else {
                if (parsed.id_token.isBlank()) {
                    return@runCatching IosAuthResult.Failed("Google ID token alınamadı.")
                }
                cachedAiIdToken = parsed.id_token
                cachedAiExpiresAtMs = nowMillis() + parsed.expires_in * 1_000L
                if (parsed.refresh_token.isNotBlank()) {
                    secretStore.setAiProxyRefreshToken(parsed.refresh_token)
                }
                prefs.refreshAiProxySignIn()
                IosAuthResult.Success(parsed.id_token)
            }
        }.getOrElse {
            IosAuthResult.Failed("Google giriş sunucusuna bağlanılamadı.")
        }
    }

    private suspend fun revokeTokenQuietly(token: String) {
        if (token.isBlank()) return
        runCatching {
            val url = "https://oauth2.googleapis.com/revoke"
            AllowedRemoteHosts.validateUrl(url, AllowedRemoteHosts.DRIVE_SYNC_HOSTS)
            executeFormPost(url, "token=${OAuthHelper.percentEncode(token)}")
        }
    }

    private suspend fun executeFormPost(url: String, formBody: String): Pair<Int, String> {
        val nsUrl = NSURL.URLWithString(url) ?: error("Invalid URL")
        val req = NSMutableURLRequest.requestWithURL(
            URL = nsUrl,
            cachePolicy = 0u,
            timeoutInterval = 20.0
        )
        req.setHTTPMethod("POST")
        req.setValue("application/x-www-form-urlencoded; charset=UTF-8", forHTTPHeaderField = "Content-Type")
        val bytes = formBody.encodeToByteArray()
        req.setHTTPBody(
            bytes.usePinned { pinned ->
                NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
            }
        )
        return suspendCancellableCoroutine { cont ->
            val task = NSURLSession.sharedSession.dataTaskWithRequest(req) { data, response, error ->
                if (cont.isCancelled) return@dataTaskWithRequest
                if (error != null) {
                    cont.resumeWithException(IllegalStateException(error.localizedDescription))
                    return@dataTaskWithRequest
                }
                val httpResp = response as? NSHTTPURLResponse
                if (httpResp == null) {
                    cont.resumeWithException(IllegalStateException("Non-HTTP response"))
                    return@dataTaskWithRequest
                }
                val text = if (data != null && data.length > 0uL) {
                    NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString().orEmpty()
                } else ""
                cont.resume(httpResp.statusCode.toInt() to text)
            }
            cont.invokeOnCancellation { task.cancel() }
            task.resume()
        }
    }

    private fun keyWindow(): UIWindow? {
        val app = UIApplication.sharedApplication
        val scenes = app.connectedScenes.filterIsInstance<UIWindowScene>()
        val active = scenes.firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
            ?: scenes.firstOrNull()
        return active?.windows?.filterIsInstance<UIWindow>()?.firstOrNull { it.isKeyWindow() }
            ?: active?.windows?.filterIsInstance<UIWindow>()?.firstOrNull()
            ?: app.keyWindow
    }

    private fun randomBytes(count: Int): ByteArray {
        val buf = ByteArray(count)
        val status = buf.usePinned { pinned ->
            SecRandomCopyBytes(kSecRandomDefault, count.toULong(), pinned.addressOf(0))
        }
        return if (status == errSecSuccess) buf else Random.nextBytes(count)
    }

    companion object {
        const val SCOPE_APP_DATA = "https://www.googleapis.com/auth/drive.appdata"
        const val SCOPE_OPENID = "openid"
    }
}
