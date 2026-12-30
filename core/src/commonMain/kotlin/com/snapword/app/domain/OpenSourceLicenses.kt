package com.snapword.app.domain

data class LicenseNotice(
    val name: String,
    val license: String,
    val summary: String,
    val url: String
)

object OpenSourceLicenses {
    val items: List<LicenseNotice> = listOf(
        LicenseNotice(
            name = "Wiktionary (Kaikki.org)",
            license = "CC BY-SA 4.0",
            summary = "Çevrimdışı İngilizce–Türkçe sözlük tanımları, telaffuz (IPA) ve kelime türleri.",
            url = "https://kaikki.org/"
        ),
        LicenseNotice(
            name = "WikDict",
            license = "CC BY-SA 4.0",
            summary = "Çevrimdışı çift yönlü İngilizce–Türkçe karşılıklar.",
            url = "https://www.wikdict.com/"
        ),
        LicenseNotice(
            name = "Tatoeba",
            license = "CC BY 2.0",
            summary = "Çevrimdışı örnek cümleler ve çevirileri.",
            url = "https://tatoeba.org/"
        ),
        LicenseNotice(
            name = "FrequencyWords (hermitdave)",
            license = "MIT",
            summary = "Sözlük kapsama testi için kelime sıklık sıralama verisi.",
            url = "https://github.com/hermitdave/FrequencyWords"
        ),
        LicenseNotice(
            name = "Figtree",
            license = "SIL OFL 1.1",
            summary = "Uygulama içi ana yazı tipi.",
            url = "https://fonts.google.com/specimen/Figtree"
        ),
        LicenseNotice(
            name = "Kotlin / Compose Multiplatform / AndroidX / Room",
            license = "Apache 2.0",
            summary = "Çekirdek dil, çoklu platform arayüz, veritabanı ve arka plan bileşenleri.",
            url = "https://www.apache.org/licenses/LICENSE-2.0"
        ),
        LicenseNotice(
            name = "OkHttp / kotlinx.serialization / kotlinx.coroutines",
            license = "Apache 2.0",
            summary = "HTTPS ağ istemcisi, JSON serileştirme ve eşzamanlılık kütüphaneleri.",
            url = "https://square.github.io/okhttp/"
        ),
        LicenseNotice(
            name = "SQLite JDBC / JNA / ZXing",
            license = "Apache 2.0",
            summary = "Windows veritabanı, DPAPI/kısayol köprüsü ve QR kod çözümleme.",
            url = "https://github.com/xerial/sqlite-jdbc"
        )
    )

    const val PRIVACY_SUMMARY_TR =
        "VocaBolt yerel öncelikli çalışır. Kelime defterin, paketlerin ve çökme kayıtların yalnızca kendi cihazında tutulur.\n\n" +
            "Dış servisler (yalnızca ilgili özellik açıksa):\n" +
            "• MyMemory & Free Dictionary: Çevrimiçi kelime/cümle çevirisi (seçilen metin gönderilir).\n" +
            "• Google Gemini (kendi anahtarınla): Zenginleştirme, hikâye, cümle ve karışık yazma.\n" +
            "• Anahtarsız AI Aracısı (isteğe bağlı): Google kimliği doğrulanarak günlük sınırlı mixed/sentence isteğini Gemini'ye iletir; metin ve anahtar loglanmaz.\n" +
            "• Google Drive (drive.appdata): Yalnızca eşitlemeyi açarsan gizli uygulama klasörüne yedek/eşitleme dosyası yazar.\n\n" +
            "Hassas metin algılanırsa (şifre, kart, IBAN vb.) onay almadan internete gönderilmez. " +
            "Bulut verisini Ayarlar'dan tek dokunuşla silebilirsin. Bu özet bilgilendirme amaçlıdır; yayından önce hukukçu kontrolü gerektirir."
}
