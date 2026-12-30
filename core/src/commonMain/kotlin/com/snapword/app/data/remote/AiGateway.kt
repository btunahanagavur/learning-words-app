package com.snapword.app.data.remote

import com.snapword.app.domain.MixedWord
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface GatewayOutcome<out T> {
    data class Ok<T>(val value: T, val viaProxy: Boolean) : GatewayOutcome<T>
    data class DailyLimit(val message: String = AiGateway.DAILY_LIMIT_MESSAGE) : GatewayOutcome<Nothing>
    data object Busy : GatewayOutcome<Nothing>
    data object Unauthorized : GatewayOutcome<Nothing>
    data class Failed(val message: String) : GatewayOutcome<Nothing>
}

@Serializable
data class RemoteFeatureConfig(
    val proxyEnabled: Boolean = true,
    val mixedEnabled: Boolean = true,
    val sentenceEnabled: Boolean = true
)

@Serializable
private data class ProxyTaskRequest(
    val task: String,
    val text: String
)

@Serializable
private data class ProxySentencePayload(
    val text: String = ""
)

@Serializable
private data class ProxyMixedWordPayload(
    val tr: String = "",
    val en: String = ""
)

@Serializable
private data class ProxyMixedPayload(
    val text: String = "",
    val words: List<ProxyMixedWordPayload> = emptyList()
)

expect fun createProxyHttpTransport(proxyBaseUrl: String, allowLocalHttpForTests: Boolean = false): HttpTransport

/**
 * Anahtarsız yapay zekâ yönlendirme katmanı.
 * Sıra: kullanıcının kendi Gemini anahtarı -> aracı (Google ID token ile) -> çağıranın ücretsiz çeviri / sözlük yedeği.
 */
object AiGateway {
    const val DAILY_LIMIT_MESSAGE =
        "Bugünkü yapay zekâ hakkın bitti. Yarın yenilenir veya kendi anahtarını ekleyebilirsin."

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun completeMixed(
        text: String,
        userApiKey: String,
        model: String,
        idTokenProvider: suspend () -> String,
        proxyBaseUrl: String,
        directTransport: HttpTransport = defaultHttpTransport(),
        proxyTransport: HttpTransport? = null,
        allowLocalHttpForTests: Boolean = false
    ): GatewayOutcome<GeminiTranslator.MixedCompletion> {
        val ownKey = userApiKey.trim()
        if (ownKey.isNotEmpty()) {
            return try {
                val res = GeminiTranslator.completeMixed(
                    text = text,
                    apiKey = ownKey,
                    model = model,
                    transport = directTransport
                )
                GatewayOutcome.Ok(res, viaProxy = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                GatewayOutcome.Failed(e.message ?: "Tamamlama başarısız.")
            }
        }

        val cleanProxy = proxyBaseUrl.trim()
        if (cleanProxy.isEmpty()) return GatewayOutcome.Busy
        val idToken = runCatching { idTokenProvider().trim() }.getOrDefault("")
        if (idToken.isEmpty()) return GatewayOutcome.Busy

        return callProxy(
            proxyBaseUrl = cleanProxy,
            idToken = idToken,
            task = "mixed",
            text = text,
            proxyTransport = proxyTransport,
            allowLocalHttpForTests = allowLocalHttpForTests
        ) { body ->
            val parsed = runCatching { json.decodeFromString<ProxyMixedPayload>(body) }.getOrNull()
                ?: return@callProxy GatewayOutcome.Failed("Aracı geçersiz yanıt döndürdü.")
            val completed = parsed.text.trim()
            if (completed.isEmpty() || completed.length > text.length * 3 + 40) {
                return@callProxy GatewayOutcome.Failed("Aracı geçersiz yanıt döndürdü.")
            }
            val words = parsed.words.mapNotNull { w ->
                val tr = w.tr.trim()
                val en = w.en.trim()
                if (tr.isEmpty() || en.isEmpty()) null else MixedWord(tr = tr, en = en)
            }
            GatewayOutcome.Ok(
                GeminiTranslator.MixedCompletion(text = completed, words = words, usedModel = "proxy"),
                viaProxy = true
            )
        }
    }

    suspend fun translateSentence(
        sentence: String,
        userApiKey: String,
        model: String,
        idTokenProvider: suspend () -> String,
        proxyBaseUrl: String,
        directTransport: HttpTransport = defaultHttpTransport(),
        proxyTransport: HttpTransport? = null,
        allowLocalHttpForTests: Boolean = false
    ): GatewayOutcome<SentenceTranslation> {
        val ownKey = userApiKey.trim()
        if (ownKey.isNotEmpty()) {
            return try {
                val res = GeminiTranslator.translateSentence(
                    sentence = sentence,
                    apiKey = ownKey,
                    model = model,
                    transport = directTransport
                )
                GatewayOutcome.Ok(res, viaProxy = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                GatewayOutcome.Failed(e.message ?: "Çeviri başarısız.")
            }
        }

        val cleanProxy = proxyBaseUrl.trim()
        if (cleanProxy.isEmpty()) return GatewayOutcome.Busy
        val idToken = runCatching { idTokenProvider().trim() }.getOrDefault("")
        if (idToken.isEmpty()) return GatewayOutcome.Busy

        return callProxy(
            proxyBaseUrl = cleanProxy,
            idToken = idToken,
            task = "sentence",
            text = sentence,
            proxyTransport = proxyTransport,
            allowLocalHttpForTests = allowLocalHttpForTests
        ) { body ->
            val parsed = runCatching { json.decodeFromString<ProxySentencePayload>(body) }.getOrNull()
                ?: return@callProxy GatewayOutcome.Failed("Aracı geçersiz yanıt döndürdü.")
            val translated = parsed.text.trim()
            if (translated.isEmpty()) {
                return@callProxy GatewayOutcome.Failed("Aracı boş yanıt döndürdü.")
            }
            GatewayOutcome.Ok(
                SentenceTranslation(original = sentence, translation = translated),
                viaProxy = true
            )
        }
    }

    suspend fun fetchConfig(
        proxyBaseUrl: String,
        proxyTransport: HttpTransport? = null,
        allowLocalHttpForTests: Boolean = false
    ): RemoteFeatureConfig {
        val cleanProxy = proxyBaseUrl.trim().trimEnd('/')
        if (cleanProxy.isEmpty()) return RemoteFeatureConfig()
        return runCatching {
            AllowedRemoteHosts.validateProxyUrl(cleanProxy, allowHttpForLocalTests = allowLocalHttpForTests)
            val transport = proxyTransport ?: createProxyHttpTransport(cleanProxy, allowLocalHttpForTests)
            val resp = transport.execute(
                HttpRequest(url = "$cleanProxy/config", method = "GET"),
                timeoutMs = 5_000L
            )
            if (!resp.isSuccessful) {
                RemoteFeatureConfig()
            } else {
                json.decodeFromString<RemoteFeatureConfig>(resp.body)
            }
        }.getOrDefault(RemoteFeatureConfig())
    }

    private suspend fun <T> callProxy(
        proxyBaseUrl: String,
        idToken: String,
        task: String,
        text: String,
        proxyTransport: HttpTransport?,
        allowLocalHttpForTests: Boolean,
        parseOk: (String) -> GatewayOutcome<T>
    ): GatewayOutcome<T> {
        return try {
            AllowedRemoteHosts.validateProxyUrl(proxyBaseUrl, allowHttpForLocalTests = allowLocalHttpForTests)
            val transport = proxyTransport ?: createProxyHttpTransport(proxyBaseUrl, allowLocalHttpForTests)
            val req = HttpRequest(
                url = proxyBaseUrl,
                method = "POST",
                headers = mapOf(
                    "Authorization" to "Bearer $idToken",
                    "Content-Type" to "application/json; charset=UTF-8"
                ),
                body = json.encodeToString(ProxyTaskRequest(task = task, text = text))
            )
            val resp = transport.execute(req, timeoutMs = 10_000L)
            when (resp.code) {
                in 200..299 -> parseOk(resp.body)
                429 -> GatewayOutcome.DailyLimit(DAILY_LIMIT_MESSAGE)
                503 -> GatewayOutcome.Busy
                401 -> GatewayOutcome.Unauthorized
                else -> GatewayOutcome.Failed("Aracı hatası (HTTP ${resp.code}).")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            GatewayOutcome.Busy
        }
    }
}
