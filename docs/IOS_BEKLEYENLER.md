# iOS Durum & Bekleyen Yerel Ekstralar

- **Durum:** iOS **v1.3.0** (`com.vocabolt.ios`, build `4`, Aşama 1–10 kod eşitliği; iOS yayını geliştirme süresince duraklatıldı, son IPA: `ios-v1.2.0`).
- **Hedef CI:** GitHub Actions `ios.yml` (`macos-15`, `mode=full`: `:core:iosSimulatorArm64Test`, `:ui:iosSimulatorArm64Test` (`IosParityTest` dahil), `:ui:unpackIosDictionary`, `:ui:linkReleaseFrameworkIosArm64`, `xcodebuild archive` `VocaBolt.ipa`, simülatör `VOCABOLT_IOS_BOOT` ve ekran görüntüsü).
- **Korunan Kurallar:**
  - `com.vocabolt.ios`, statik `VocaBoltUi.framework`, Room v6 `IosDatabase`, gitignored `iosApp/iosApp/Resources/snapword_dict.db`.
  - `UIPasteboard` yalnızca kullanıcı açıkça **Yapıştır** düğmesine dokunduğunda okunur.
  - Tüm dış çağrılar `onlineConsentAsked && onlineEnrichment` ve `SensitiveText` kapısından geçer.

## v1.2.0'da Eşitlenenler & Eklenenler
- **Google Drive `appDataFolder` Eşitleme:** `core/src/iosMain/.../IosDriveAppDataClient.kt` (`DRIVE_SYNC_HOSTS` doğrulama, 20 MB sınır, `NSMutableData` multipart, `Date` başlığı), çoklu hesap Keychain (`IosSecretStore.kt`), `ASWebAuthenticationSession` + PKCE S256 (`IosDriveAuth.kt` — `drive.appdata` ve `openid` ayrı), `IosSyncService.kt` (güvenlik yedeği, periyodik/oturum sonu eşitleme), Ayarlar ekranında tam Drive kartı ve onay pencereleri.
- **Anahtarsız AI Aracısı (Aşama 9):** `AiProxyConfigCache` uzak kapatma anahtarı + yapılandırılabilir HTTPS aracı adresi + bağımsız `openid` girişi (`IosAppController.kt` + `SettingsScreen.kt`).
- **Canlı Kamera QR Okuyucu:** `IosQrScanner.kt` (`AVCaptureSession` + `AVMetadataObjectTypeQRCode`, simülatör/izin reddi durumunda nazik metin/pano yedeği), `Info.plist` `NSCameraUsageDescription`, `PacksScreen.kt` liste + `QrPasteDialog` kamera tarama düğmeleri.
- **Başarı Paylaşım Kartı (`1080×1350` PNG):** `IosShareCardRenderer.kt` (`CoreGraphics`/`UIKit` + `UIActivityViewController`, varsayılan `includeWords = false`), `StatsScreen.kt` paylaşım penceresi.
- **AI Mini Hikâye (Aşama 7):** `StorySheet.kt`, `recentStoryPlanKeys` kalıcılığı, 3 anlama sorusu, tür/CEFR seçici, hedef kelime vurgusu ve TTS.
- **Arayüz İyileştirmeleri:** `LookupSheet.kt` (`RecallGate` ilk gösterim ipucu ve `markRecallGateIntroSeen`), `PacksScreen.kt` (`ExamPlanner` özel tarih girişi, yük tahmini, ÖSYM kontrol uyarısı, `isClassStale` uyarısı, `classMakePackFromHardest`, `classDelete`).
- **Testler:** `ui/src/iosTest/kotlin/com/vocabolt/ui/IosParityTest.kt` (4 kart türü için PNG imza testi, `IosDriveAppDataClient` host/HTTPS engeli, `IosPrefsStore` kalıcılığı).

## v1.1.0'da Eşitlenenler (Aşama 1–9 Temel)
- `GzipCodec.ios.kt` (gerçek `platform.zlib`), sertleştirilmiş `IosHttpTransport.kt` & `IosPackDownloadTransport.kt`, tam v5 `IosDatabase.kt`, `IosOfflineDictionary.kt`, `IosBackupService.kt` (20 MB sınır), tüm Aşama 1–9 Compose ekranları.

## Kalan Platforma Özgü İsteğe Bağlı Ekstra
1. **WidgetKit Uzantısı:** `:core` `WidgetSnapshot` hazır; SwiftUI WidgetKit hedefi imzalı Apple geliştirici hesabı ve App Groups provizyonu gerektirdiğinden eklenmedi.

## Yapılandırma Notu
- `iosApp/iosApp/Info.plist` içindeki `VocaBoltGoogleClientId` (Google Drive ve `openid` OAuth için) ve `VocaBoltAiProxyUrl` (varsayılan HTTPS aracı adresi) anahtarları boş bırakılmıştır; gerçek değerler asla repoya commit edilmemelidir.
