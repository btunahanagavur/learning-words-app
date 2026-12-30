# VocaBolt — Durum Özeti (v1.2.0 / Android v5.2 Eşitleme)

- **Dal:** `parity-v1.2` (taban: `main` / `2cef777`)
- **Sürümler:** Android **`5.2`** (`com.vocabolt.app`), Windows **`1.2.0`** (`pc-v1.2.0`), iOS **`1.2.0`** (`com.vocabolt.ios`, build `3`, `ios-v1.2.0` imzasız IPA)
- **Korunan Kurallar:** `app/debug.keystore`, `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS`, `app/schemas/`, `targetSdk = 35`, Android `CAMERA` izni yok, `app/build.gradle.kts` imzasız release engeli, `upgradeUuid = "c7d4e9b2-6f1a-4b83-9c52-8e4f1a2d3b70"`.

## Bu Sürümde Tamamlananlar
- **`:core` Altyapısı:**
  - `AiProxyConfigCache` (15 dk TTL uzak kapatma anahtarı önbelleği) ve `MixedWriter` `remoteConfigProvider` kontrolü.
  - Saf KMP `OAuthModels.kt` (`OAuthTokenPayload`, `OAuthHelper`: `base64UrlNoPadding`, `percentEncode`, `percentDecode`, `parseQueryParams`, `reversedIosClientScheme`).
  - `core/src/iosMain/.../IosDriveAppDataClient.kt` (`DRIVE_SYNC_HOSTS` doğrulama, 20 MB sınır, `NSMutableData` multipart, `Date` başlığı).
- **Aşama 9 Anahtarsız AI Aracısı Bağlantısı (Android, Windows, iOS):**
  - Android (`app/`): `BuildConfig.AI_PROXY_URL` / `AI_PROXY_WEB_CLIENT_ID` (env'den opsiyonel), `SecretStore` ayrı şifreli ID token, `AndroidAiProxyAuth` (Drive'dan bağımsız), `AppContainer` + `AndroidTranslationPipeline` bağlantısı, Ayarlar HTTPS URL + Google kimlik giriş/çıkış arayüzü.
  - Windows (`desktop/`): DPAPI `ai_proxy_refresh.bin`, `DesktopAiProxyAuth` (`openid` loopback PKCE S256, Drive'dan bağımsız), `DesktopAppState` bağlantısı, Ayarlar HTTPS URL + Google giriş/çıkış arayüzü.
  - iOS (`ui/`): `IosDriveAuth` (`openid` ayrı Keychain hesabı), `IosAppController` + `SettingsScreen` bağlantısı.
- **Aşama 7 AI Mini Hikâye Eşitlemesi (Windows & iOS):**
  - Windows `StoryDesktopScreen.kt` + `TodayDesktopScreen.kt` girişi + `storyActive` yönetimi.
  - iOS `StorySheet.kt` + `TodayScreen.kt` girişi + `recentStoryPlanKeys` kalıcılığı.
- **iOS Yerel Eşitleme (`v1.2.0`, build `3`):**
  - Çoklu hesap Keychain (`IosSecretStore`), Google Drive `appDataFolder` eşitleme (`IosDriveAuth` + `IosSyncService` + Ayarlar UI/guard pencereleri).
  - Canlı kamera QR okuyucu (`IosQrScanner`, `NSCameraUsageDescription`, simülatörde/izin reddinde yapıştırma yedeği).
  - `1080×1350` paylaşım kartı PNG çizici (`IosShareCardRenderer` + `StatsScreen` paylaşım penceresi).
  - `LookupSheet` `RecallGate` ilk gösterim ipucu ve `PacksScreen` özel sınav tarihi + yük tahmini + öğretmen sınıf araçları.

## Doğrulanan Test & Boyut Sonuçları
- `python3 tools/gen_i18n.py --check` → OK
- `python3 tools/dict_coverage.py` → `56527` kayıt, top-5k `4757/5000 (95.14%)`, CSV `2459/2459` OK
- `node --test sunucu/worker.test.mjs` → **4/4 geçti**
- `:core:jvmTest` → **28 suite, 126 test**, 0 hata (`AiProxyConfigCache`, `MixedWriter` kill-switch/own-key, `OAuthHelper` testleri dahil)
- `:app:testDebugUnitTest` → **15 suite, 103 test**, 0 hata
- `:app:lintDebug` → 0 hata
- `:app:assembleDebug` → OK (`83,104,728` bayt)
- `:desktop:test` → **15 suite, 49 test**, 0 hata
- `:desktop:run --args="--smoke-test"` → `SMOKE_TEST_OK`
- iOS CI (`ios.yml`) → `parity-v1.2` üzerinde çalıştırılacak (`IosParityTest` dahil).

## Dışarıdan Beklenen / Kapsam Dışı
- **İmzalı Android Release APK (`android-v5.2.0`):** GitHub `release` ortamında 5 signing secret kullanıcı tarafından eklenmeli.
- **iOS WidgetKit:** İmzalı Apple Developer hesabı ve App Groups provizyonu gerektirir.
- **Canlı Aracı & OAuth:** Cloudflare Worker dağıtımı ve Google OAuth istemci kimlikleri kullanıcı ortamında yapılandırılmalıdır.
- **Aşama 10:** Onay bekleyen fikirler (Düello, kulaklık, en verimli saat, canlı sınıf) uygulanmadı.
