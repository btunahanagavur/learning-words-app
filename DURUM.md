# Boltfolio (eski adı: VocaBolt / SnapWord) — Durum Özeti

- **Sürümler:** Android **`5.3.1`** (`versionName` yalnızca etiket build'lerinde `GITHUB_REF_NAME`'den okunur; imzasız `assembleRelease` engeli korunur), Windows **`1.3.0`** (`pc-v1.3.0`, `68,381,696` B), iOS **`1.3.0`** build **`4`** (yalnızca kod eşitliği; son IPA `ios-v1.2.0`: `18,435,880` B).
- **Araç Zinciri:** Gradle **`8.11.1`**, AGP **`8.10.1`** (R8 Kotlin `2.2` metadata uyarısı `135` → **`0`**), Kotlin `2.2.21`, Compose Multiplatform `1.9.3`, KSP `2.2.21-2.0.5`, Room `2.7.2`, `compileSdk`/`targetSdk = 35`.
- **Korunan Kurallar:** Repoda `*.keystore`/`*.jks`/`*.p12`/`*.pem` yok (`app/debug.keystore` git geçmişinden silindi; imzalama yalnızca GitHub Secrets `SIGNING_*` ile yapılır). Bu turda imza, `debug.keystore`, OAuth sırrı, `desktop/build.gradle.kts`, `DesktopDriveAuth.kt` ve `.github/workflows/*` dosyalarına dokunulmadı; push/tag/release yapılmadı. `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS`, `app/schemas/1..6.json`, Room DB v6, `targetSdk = 35`, Android `CAMERA` izni yok, `upgradeUuid = "c7d4e9b2-6f1a-4b83-9c52-8e4f1a2d3b70"`.

## Güvenlik: İmza Anahtarı Rotasyonu
- `app/debug.keystore` çalışma dizininden ve tüm git geçmişinden (dallar ve etiketler dahil) tamamen temizlendi; `.gitignore` dosyasına `*.keystore`, `*.jks`, `*.p12`, `*.pem` kuralları eklendi.
- Yeni **4096-bit RSA** imza anahtarı (`alias: boltfolio`) yalnızca GitHub Actions Secrets'a (`SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`, `SIGNING_CERT_SHA256`) yüklendi; hem `release` hem `dev-release` işleri bu gizli anahtarla imzalayıp SHA-256 doğrulaması yapar.

## İnceleme Aşama 1 (`inceleme-asama-1` — `main` @ `0cdfe0c` üzerine yerel commit, yayın/push yok)
- **Yama & Sözlük v6 (`2027.1.1`):** `Boltfolio_Inceleme/boltfolio.patch` çakışmasız uygulandı (46 dosya); `app/src/main/assets/snapword_dict.db.bin` (`4,697,870` B, `snapword_dict_2027_01_v6.db`) kopyalandı. `boltfolio_duzeltmeler.csv` (1.432 kelime) ve 12 sınav paketi CSV'si güncellendi; `python3 tools/build_extension_dict.py` ile `chrome-extension/dict.json.gz` üretildi (`56,623` kelime, `2,379,129` B).
- **Uygulanan Düzeltmeler:** Chrome eklentisi (varsayılan kapalı çevrimiçi arama + "İnternette ara", kapalı Shadow DOM, `flushPending`, sabit `key`/kimlik), `DesktopBrowserBridge` (`ALLOWED_ORIGINS`, `Host` kontrolü, sabit iş parçacığı havuzu, güvenli JSON okuma), FSRS `stabilityOf` / `MAX_INTERVAL_DAYS = 365`, `SelectionBoltWatcher` boşta yavaşlama ve bayrak düzeltmesi, `MainActivity` `configChanges`, `DictionaryQueries.randomDuelWords` sadeleştirme, workflow `surum` doğrulaması, `SECURITY.md`, `dependabot.yml`, `docs/snapword_review_bundle.md` ve `scripts/export_review_bundle.py` temizliği.
- **Test Uyarlaması (2 satır):** Yeni `Fsrs.stabilityOf` formülüne göre yamada yer almayan iki Android birim testi beklentisi güncellendi: `SrsTest.kt:48` (`24→26`), `DailySessionViewModelTest.kt:137` (`65→72`).
- **Doğrulama Sonuçları:** `gen_i18n.py --check` OK; `dict_coverage.py` PASSED (`56,623` kayıt, top-5000 `%95.14`, `3766/3766` CSV); `node --check` (`background.js`, `content.js`, `popup.js`) OK; `:core:jvmTest` `146/146` (ilk paralel koşuda 1 zaman aşımı, ikinci koşuda 0 hata); `:desktop:test` `73/73`; `:app:testDebugUnitTest` `109/109`; `:app:lintDebug` OK; `:app:assembleDev` OK (`app-dev.apk`: `70,815,132` B); `:desktop:run --args="--smoke-test"` `SMOKE_TEST_OK`.
- **Dokunulmayanlar:** `signingConfigs`, `debug.keystore`, GitHub Secrets, `ModelCatalog`, `compileSdk`/`targetSdk = 35`, `namespace`, `upgradeUuid`, Room v6 şeması, logolar, iOS, `packs-catalog/` (imza aşaması). Push, etiket ve release yapılmadı.

## Önceki Pakette Yapılanlar (`main` — `0cdfe0c` ve öncesi)
- **İkonlar (ayrı commit `4ca02f1`):** `VocaBolt_Ikon/dosyalar` içindeki 9 dosya ve `chrome_eklentisi/icons/{16,48,128}.png` hiçbir değişiklik/yeniden çizim olmadan birebir (SHA-256 doğrulamalı) kopyalandı; `chrome-extension/manifest.json` ikon alanları eklendi.
- **Sözlük v5 (`2026.12.5`):** `tools/dictionary/vocabolt_sinav_kelimeleri.csv` eklendi, `dict_upgrade.py` ile küratörlü `duel_words` tablosu (seviye 1: `471`, 2: `466`, 3: `313`) oluşturuldu (`56,623` kayıt). Aşama 1 ile v6 (`2027.1.1`)'ya yükseltildi.
- **Veritabanı v6 & Eşitleme v6 (`app/schemas/.../6.json`):** Android (`MIGRATION_5_6`), Masaüstü (`SqliteWordStore` v3/v4/v5→v6) ve iOS (`IosDatabase` v6) için `packs.daily_new` ve `pack_sync_marks` eklendi. `SyncEngine` SHA-256 değişmeyen yüklemeleri atlar; silinen paket/yeniden adlandırma tombstone'ları ve `WordRepository` paket günlük istatistikleri/sözlük tabanlı `findByWordOrForm` eklendi (`SqliteSyncTwoDevicesTest` dahil).
- **Kalıcı Ana Ekran "Panodan ekle" & UX:** Android `StudyHomeScreen` üzerinde "Panodan ekle / çevir" çubuğu kalıcı görünür yapıldı; Masaüstü `TodayDesktopScreen` + `DesktopAppState.openQuickLookupFromClipboard()` eşitliği eklendi. Ayrıca `RestoredDataPrompt`, Windows veri temizleme + `SelectionBolt`, `BoltReveal`, `WHOLE_PACK` + `dailyNew`, `ClassQr.plainTextPart`, `AudioStudy` `keepScreenOn`, etiket tabanlı `versionName`.
- **Tam TR / EN / DE Yerelleştirme:** `tools/i18n/strings.json` `750` anahtar (`gen_i18n.py --check` uyumlu).
- **Önceki Hazır Özellikler (`91672c9`..`0cdfe0c`):** Boltfolio yeniden markalama, 12 Ed25519 imzalı paket, FSRS-4.5, WordDuel QR/zorluk/VS kartı, `StudyMode` seçici, Android/Desktop Onboarding, Windows `Boltfolio` marka geçişi, kalıcı `SelectionBoltWindow`.

## Android Boyut & R8 Doğrulaması
- AGP `8.9.1` temel ölçümü: **`135`** Kotlin metadata uyarısı, `app-arm64-v8a-dev.apk`: `24,491,645` B.
- AGP **`8.10.1`** (korundu): **`0`** R8 uyarısı, `app-arm64-v8a-dev.apk`: **`24,508,029` B** (`+0.07%`), `app-universal-dev.apk`: `70,820,860` B (Aşama 1 `app-dev.apk`: `70,815,132` B).

## Kalan / Bekleyen İşler
- **Aşama 2 (kullanıcı başında):** `packs-catalog/` dizinini kullanıcının özel Ed25519 anahtarıyla `tools/packs/build_pack_release.py` üzerinden yeniden imzalama (`publicKeyHex` kontrolü zorunlu).
- **Aşama 3 & gerçek cihaz testleri (denenmedi):** Kalan sabit Türkçe metinler, `allowAutoSave` temizliği, eski dallar, PC+eklenti birlikte güncelleme, `SelectionBolt` (Word/Chrome/PDF, %150 ölçek, ikinci ekran), Android döndürmede düello ve popup `commit`/`user`/`bank` kontrolü.
- **Ertelenenler:** ML Kit Dynamic Feature Module, tam `:ui` + Room Multiplatform birleşmesi, `targetSdk 36`, Windows MSIX, iOS WidgetKit/mağaza imzalaması.
