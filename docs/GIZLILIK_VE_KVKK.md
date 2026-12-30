# VocaBolt Gizlilik Politikası ve KVKK Aydınlatma Metni (Taslak)

> **Önemli:** Bu belge teknik taslaktır. Herkese açık yayından önce **bir hukukçu tarafından incelenip onaylanmalıdır**.

## 1. Veri Saklama İlkesi
VocaBolt yerel öncelikli çalışır. Kelime defterin, paketlerin, istatistiklerin ve çökme kayıtların varsayılan olarak yalnızca cihazında tutulur. Uygulamanın geliştiricisine ait bir kullanıcı veritabanı yoktur.

## 2. Dış Servisler ve Aktarılan Veriler
| Servis | Gönderilen Veri | Amaç | Saklama / Not |
|---|---|---|---|
| **MyMemory** (`api.mymemory.translated.net`) | Çevrimdışı sözlükte bulunmayan kelime veya çevrilmek istenen cümle | Ücretsiz çevrimiçi çeviri | Yalnızca çevrimiçi izin açıksa. Ticari kullanım şartları yayından önce yazılı doğrulanmalı. |
| **Free Dictionary** (`api.dictionaryapi.dev`) | İngilizce kelime | Telaffuz, örnek ve tür bilgisi | Yalnızca çevrimiçi izin açıksa. Ticari kullanım şartları yayından önce yazılı doğrulanmalı. |
| **Google Gemini** (`generativelanguage.googleapis.com`) | Kullanıcının kendi API anahtarıyla seçtiği kelime, bağlam cümlesi veya hikâye isteği | Zenginleştirme, hikâye, cümle ve karışık yazma | Hassas metin algılanırsa onay alınmadan gönderilmez. |
| **VocaBolt Anahtarsız AI Aracısı** (Cloudflare Workers) | Google ID belirteci (`openid`) ve yalnızca `mixed` (≤400 kr) / `sentence` (≤1000 kr) metni | Kendi anahtarı olmayanlar için günlük sınırlı Gemini erişimi | Metin ve anahtar loglanmaz. Günlük kota sayacı (`usage`) 2 günden eski kayıtlar için otomatik silinir. |
| **Google Drive** (`drive.appdata`) | Sıkıştırılmış defter/paket eşitleme dosyaları (`vocabolt-<cihazId>.json.gz`) | Cihazlar arası eşitleme | Yalnızca eşitleme açıksa ve kullanıcının kendi gizli uygulama klasöründe. API anahtarı, ayarlar, `lookup_events` ve `class_results` eşitlenmez. |

## 3. Silme ve İzinleri Kaldırma
- **Uygulama içi silme:** Ayarlar → Google Drive Eşitleme → **Buluttaki veriyi sil** düğmesi Drive'daki tüm VocaBolt eşitleme dosyalarını kaldırır.
- **Web üzerinden izin iptali:** Google Hesabı → Güvenlik → Üçüncü taraf uygulama bağlantıları bölümünden VocaBolt erişimi iptal edilebilir.
- **Yerel veri:** Android'de uygulama verisini temizleme/kaldırma, Windows'ta `%LOCALAPPDATA%\VocaBoltData` klasörünü silme tüm yerel veriyi temizler.

## 4. Yaş Kısıtı ve Bölgesel Uyum (Yayından Önce Karar)
- **Gemini API 18 yaş sınırı:** Gemini API kullanım şartları 18 yaş altının doğrudan kullanımına uygun değildir. Hedef kitle liselileri kapsayacaksa aracının arkasındaki yapay zekâ sağlayıcısı değiştirilmelidir.
- **AEA / İsviçre / İngiltere:** Ücretsiz Gemini kotasında metinler ürün geliştirme amaçlı işlenebilir. Avrupa bölgesine sunulacaksa ücretli API kotası zorunludur.
- **Google Play Veri Güvenliği Formu:** Çevrilen metnin seçilen üçüncü taraf servise gönderildiği açıkça beyan edilmelidir.
