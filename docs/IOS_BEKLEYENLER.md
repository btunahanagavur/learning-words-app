# iOS Durum & Bekleyen Yerel Ekstralar

- **Durum:** iOS **v1.1.0** (`com.vocabolt.ios`, build `2`) Aşama 1–9 eşitleme güncellemesiyle `ios-catchup` dalında tamamlandı.
- **Hedef CI:** GitHub Actions `ios.yml` (`macos-15`, `mode=full`: `:core:iosSimulatorArm64Test`, `:ui:iosSimulatorArm64Test`, `:ui:unpackIosDictionary`, `:ui:linkReleaseFrameworkIosArm64`, `xcodebuild archive` `VocaBolt.ipa`, simülatör `VOCABOLT_IOS_BOOT` ve ekran görüntüsü).
- **Korunan Kurallar:**
  - `com.vocabolt.ios`, statik `VocaBoltUi.framework`, Room v5 `IosDatabase`, gitignored `iosApp/iosApp/Resources/snapword_dict.db`.
  - `UIPasteboard` yalnızca kullanıcı açıkça **Yapıştır** düğmesine dokunduğunda okunur.
  - Tüm dış çağrılar `onlineConsentAsked && onlineEnrichment` ve `SensitiveText` kapısından geçer.

## v1.1.0'da Eşitlenenler (Aşama 1–9)
- **`:core`/`iosMain`:** Gerçek `platform.zlib` `GzipCodec.ios.kt` (RFC 1952 + sınırlı açma), host izin listesi / yönlendirme / 1 MB sınır / `Date` başlıklı `IosHttpTransport.kt`, proxy alan adına kilitli `ProxyTransport.ios.kt`, sınırlı `NSURLSession` `IosPackDownloadTransport.kt`.
- **Veritabanı & Tercihler:** `IosDatabase.kt` tüm 9 v5 `WordStore` (`lookup_events`, `deleted_words`) metodu; `IosOfflineDictionary.kt` (`lookupTrLink`, `fieldsForWords`, `trapWords`, `examplesForWord`); `IosPrefsStore.kt` (Aşama 1–9 anahtarları); `IosBackupService.kt` (20 MB sınır).
- **Ekranlar:**
  - `VocaBoltIosApp.kt`: İlk açılış çevrimiçi izin penceresi.
  - `TodayScreen.kt`: TR/EN/DE `today_*` yerelleştirme, dondurma hakkı rozeti, `MixedWriteDialog` ("Karışık Yaz"), oturum sonu yeni rozetler.
  - `LookupSheet.kt`: Etkileşimli `NeedsConsent` düğmeleri, `RecallGate` ("Anlamı göster" / "Biliyordum" / "Unutmuşum" / "Bunu kapat"), `TrLink` ipucu/tuzak uyarısı, hata altında satır içi anlam yazma.
  - `LibraryScreen.kt`: Katlanabilir "Çıkmayanlar" kartı (kopyalama, Gemini toplu tamamlama, temizleme).
  - `PacksScreen.kt`: Hazır Paketler kataloğu (Ed25519 + SHA-256), `ExamPlanner` hızlı sınav tarihi önayarları, saf KMP `QrEncoder` Compose `Canvas` QR gösterici/sayfalayıcı, `QR / Kod yapıştır`, öğrenci sonuç QR'ı ve öğretmen sınıf raporu (`ClassQr.report`).
  - `StatsScreen.kt`: Aşama 7 dondurmalı seri + haftalık/aylık karşılaştırma + 30 günlük ısı haritası + rozetler/`topField`, Aşama 3 `LearningReport` ve zorlanılanları çalışma.
  - `SettingsScreen.kt`: `recallGateEnabled`, `teacherMode`, `aiProxyEnabled` (ilk kullanım onay diyaloğu), maskeli API anahtarı (`••••XXXX`) + "Anahtarım çalındıysa" yardımı, açık kaynak lisansları ve gizlilik özeti.

## Kalan Platforma Özgü İsteğe Bağlı Ekstralar
1. **Google Drive iOS OAuth Ekranı:** `GzipCodec.ios.kt` ve `:core` `SyncEngine` hazır; `ASWebAuthenticationSession` + PKCE ve Ayarlar eşitleme ekranı ayrı iOS istemci kimliğiyle eklenecek.
2. **WidgetKit Uzantısı:** `:core` `WidgetSnapshot` hazır; SwiftUI WidgetKit hedefi imzalı Apple geliştirici hesabı gerektirdiğinden eklenmedi.
3. **Canlı Kamera QR Okuyucu:** `AVCaptureSession` yerine metin/pano tabanlı `QR / Kod yapıştır` ile çalışır; canlı kamera tarama ileride eklenebilir.
