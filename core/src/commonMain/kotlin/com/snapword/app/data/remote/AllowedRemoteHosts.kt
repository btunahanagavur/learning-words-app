package com.snapword.app.data.remote

/**
 * Uygulamanın genel çeviri istemcisinin bağlanabileceği tek izinli alan adı listesi.
 * Yalnızca HTTPS kabul edilir; yönlendirme kapalıdır.
 */
object AllowedRemoteHosts {
    const val GEMINI_HOST = "generativelanguage.googleapis.com"
    const val MYMEMORY_HOST = "api.mymemory.translated.net"
    const val FREE_DICTIONARY_HOST = "api.dictionaryapi.dev"

    val ALLOWED_HOSTS: Set<String> = setOf(
        GEMINI_HOST,
        MYMEMORY_HOST,
        FREE_DICTIONARY_HOST
    )

    val PACK_DOWNLOAD_HOSTS: Set<String> = setOf(
        "github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    val DRIVE_SYNC_HOSTS: Set<String> = setOf(
        "www.googleapis.com",
        "oauth2.googleapis.com",
        "accounts.google.com"
    )

    private val LOCAL_TEST_HOSTS: Set<String> = setOf("127.0.0.1", "localhost")

    fun validateUrl(
        rawUrl: String,
        allowedHosts: Set<String> = ALLOWED_HOSTS,
        allowHttpForLocalTests: Boolean = false
    ) {
        val schemeSep = rawUrl.indexOf("://")
        require(schemeSep > 0) { "Geçersiz adres şeması" }
        val scheme = rawUrl.substring(0, schemeSep).lowercase()
        val afterScheme = rawUrl.substring(schemeSep + 3)
        val authorityEnd = afterScheme.indexOfFirst { it == '/' || it == '?' || it == '#' }
            .let { if (it < 0) afterScheme.length else it }
        val authority = afterScheme.substring(0, authorityEnd)
        require(authority.isNotEmpty() && '@' !in authority) { "İzin verilmeyen adres" }

        val host = if (authority.startsWith("[")) {
            val close = authority.indexOf(']')
            require(close > 1) { "Geçersiz adres" }
            authority.substring(1, close).lowercase()
        } else {
            authority.substringBefore(':').lowercase()
        }

        val schemeOk = when (scheme) {
            "https" -> true
            "http" -> allowHttpForLocalTests && host in LOCAL_TEST_HOSTS
            else -> false
        }
        require(schemeOk) { "Yalnızca HTTPS adreslere izin verilir" }
        require(host in allowedHosts) { "İzin verilmeyen adres: $host" }
    }

    /**
     * Yapılandırılan aracı (Cloudflare Worker) adresinin HTTPS ve kullanıcı bilgisiz (`@` yok) olduğunu doğrular.
     * `ALLOWED_HOSTS` listesi değiştirilmez.
     */
    fun validateProxyUrl(rawUrl: String, allowHttpForLocalTests: Boolean = false): String {
        val clean = rawUrl.trim()
        val schemeSep = clean.indexOf("://")
        require(schemeSep > 0) { "Geçersiz aracı adresi" }
        val scheme = clean.substring(0, schemeSep).lowercase()
        val afterScheme = clean.substring(schemeSep + 3)
        val authorityEnd = afterScheme.indexOfFirst { it == '/' || it == '?' || it == '#' }
            .let { if (it < 0) afterScheme.length else it }
        val authority = afterScheme.substring(0, authorityEnd)
        require(authority.isNotEmpty() && '@' !in authority) { "İzin verilmeyen aracı adresi" }
        val host = if (authority.startsWith("[")) {
            val close = authority.indexOf(']')
            require(close > 1) { "Geçersiz aracı adresi" }
            authority.substring(1, close).lowercase()
        } else {
            authority.substringBefore(':').lowercase()
        }
        require(host.isNotEmpty()) { "Geçersiz aracı adresi" }
        val schemeOk = when (scheme) {
            "https" -> true
            "http" -> allowHttpForLocalTests && host in LOCAL_TEST_HOSTS
            else -> false
        }
        require(schemeOk) { "Aracı yalnızca HTTPS olmalıdır" }
        return host
    }
}
