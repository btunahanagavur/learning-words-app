# Boltfolio (eski adı: VocaBolt / SnapWord) — Durum Özeti

- **Sürümler:** Android **`5.3.1`** (`versionName` yalnızca etiket build'lerinde `GITHUB_REF_NAME`'den okunur; imzasız `assembleRelease` engeli korunur), Windows **`1.3.0`** (`pc-v1.3.0`, `68,381,696` B), iOS **`1.3.0`** build **`4`** (yalnızca kod eşitliği; son IPA `ios-v1.2.0`: `18,435,880` B).
- **Araç Zinciri:** Gradle **`8.11.1`**, AGP **`8.10.1`** (R8 Kotlin `2.2` metadata uyarısı `135` → **`0`**), Kotlin `2.2.21`, Compose Multiplatform `1.9.3`, KSP `2.2.21-2.0.5`, Room `2.7.2`, `compileSdk`/`targetSdk = 35`.
- **Korunan Kurallar:** Repoda `*.keystore`/`*.jks`/`*.p12`/`*.pem` yok (`app/debug.keystore` git geçmişinden silindi; imzalama yalnızca GitHub Secrets `SIGNING_*` ile yapılır). Bu turda imza, `debug.keystore`, OAuth sırrı, `desktop/build.gradle.kts`, `DesktopDriveAuth.kt` ve `.github/workflows/*` dosyalarına dokunulmadı; push/tag/release yapılmadı. `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS`, `app/schemas/1..6.json`, Room DB v6, `targetSdk = 35`, Android `CAMERA` izni yok, `upgradeUuid = "c7d4e9b2-6f1a-4b83-9c52-8e4f1a2d3b70"`.

## Güvenlik: İmza Anahtarı Rotasyonu
- `app/debug.keystore` çalışma dizininden ve tüm git geçmişinden (dallar ve etiketler dahil) tamamen temizlendi; `.gitignore` dosyasına `*.keystore`, `*.jks`, `*.p12`, `*.pem` kuralları eklendi.
- Yeni **4096-bit RSA** imza anahtarı (`alias: boltfolio`) yalnızca GitHub Actions Secrets'a (`SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`, `SIGNING_CERT_SHA256`) yüklendi; hem `release` hem `dev-release` işleri bu gizli anahtarla imzalayıp SHA-256 doğrulaması yapar.

## Bu Pakette Yapılanlar (`main` — Yerel Commit, Yayın/Push Yok)
- **İkonlar (ayrı commit `4ca02f1`):** `VocaBolt_Ikon/dosyalar` içindeki 9 dosya ve `chrome_eklentisi/icons/{16,48,128}.png` hiçbir değişiklik/yeniden çizim olmadan birebir (SHA-256 doğrulamalı) kopyalandı; `chrome-extension/manifest.json` ikon alanları eklendi.
- **Sözlük v5 (`2026.12.5`):** `tools/dictionary/vocabolt_sinav_kelimeleri.csv` eklendi, `dict_upgrade.py` ile küratörlü `duel_words` tablosu (seviye 1: `471`, 2: `466`, 3: `313`) oluşturuldu ve `snapword_dict.db.bin` yeniden üretildi (`56,623` kayıt, top-5000 `%95.14`, `3766/3766` CSV).
- **Veritabanı v6 & Eşitleme v6 (`app/schemas/.../6.json`):** Android (`MIGRATION_5_6`), Masaüstü (`SqliteWordStore` v3/v4/v5→v6) ve iOS (`IosDatabase` v6) için `packs.daily_new` ve `pack_sync_marks` eklendi. `SyncEngine` SHA-256 değişmeyen yüklemeleri atlar; silinen paket/yeniden adlandırma tombstone'ları ve `WordRepository` paket günlük istatistikleri/sözlük tabanlı `findByWordOrForm` eklendi (`SqliteSyncTwoDevicesTest` dahil).
- **Kalıcı Ana Ekran "Panodan ekle" & UX:** Android `StudyHomeScreen` üzerinde "Panodan ekle / çevir" çubuğu kalıcı görünür yapıldı (Android 12+ pano okuma uyarısı olmadan `peekMeta` vurgusu; gerçek okuma yalnızca dokunuşta); Masaüstü `TodayDesktopScreen` + `DesktopAppState.openQuickLookupFromClipboard()` eşitliği eklendi. Ayrıca `RestoredDataPrompt` (Android), Windows veri temizleme + isteğe bağlı `SelectionBolt`, `BoltReveal` animasyonu (Android/Desktop), `WHOLE_PACK` + günlük `dailyNew` planı, düz metin QR yedeği (`ClassQr.plainTextPart`), `AudioStudy` `keepScreenOn`, etiket tabanlı `versionName`.
- **Tam TR / EN / DE Yerelleştirme:** `tools/i18n/strings.json` `750` anahtara ulaştı; Android ve Masaüstü ekranlarındaki görünür sabit Türkçe metinler ve `VbDialog` varsayılan İptal metni yerelleştirildi.
- **Hibrit Tarayıcı Eklentisi (`chrome-extension/`):** Dahili `dict.json.gz` (`56,623` kayıt, `lookup.js` kök/yalancı eş uyarısı) + açıksa `DesktopBrowserBridge` (`127.0.0.1:47831`) desteği, site bazlı kapatma, liste kopyalama ve düzeltilmiş `type: "pack"` `.vocabolt` dışa aktarımı eklendi.
- **Önceki Hazır Özellikler (`91672c9`):** Boltfolio yeniden markalama, 12 Ed25519 imzalı paket (`packs-catalog/`, `5,454` kelime), FSRS-4.5, `WordAnalyticsHelper`, `PackDetailView`/`PackDialogs` ayrımı, WordDuel zorluk/VS kartı, RecallGate açılma/vurgu, Mastery Ring, AudioStudy dalga/halka, `packRoundSize` `0/10/20/30`, `DesktopBrowserBridge`, `DebugProbesKt.bin` hariç tutma.

## Android Boyut & R8 Doğrulaması
- AGP `8.9.1` temel ölçümü: **`135`** Kotlin metadata uyarısı, `app-arm64-v8a-dev.apk`: `24,491,645` B.
- AGP **`8.10.1`** (korundu): **`0`** R8 uyarısı, `app-arm64-v8a-dev.apk`: **`24,508,029` B** (`+0.07%`), `app-universal-dev.apk`: `70,820,860` B.

## Kalan / Gerçek Cihaz Kontrolleri
- **Gerçek cihaz testleri (denenmedi):** R8 APK kurulumu, kalıcı "Panodan ekle" (TR/EN pano + `ProcessTextActivity`), ML Kit indirme, QR kamera okuma, Drive eşitleme, `RestoredDataPrompt`, Windows `SelectionBolt` ve veri silme akışı.
- **Ertelenenler:** ML Kit Dynamic Feature Module, tam `:ui` + Room Multiplatform birleşmesi, mağaza imzalı `android-v*` / `targetSdk 36`, Windows MSIX, iOS WidgetKit/mağaza imzalaması.

