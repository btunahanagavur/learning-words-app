# VocaBolt — Durum Özeti (Android v5.3.1 / Aşama 10)

- **Sürümler:** Android **`5.3.1`** (`android-dev-v5.3.1`, R8 küçültmeli geliştirme APK'sı), Windows **`1.3.0`** (`pc-v1.3.0`, `68,381,696` B), iOS **`1.3.0`** build **`4`** (yalnızca kod güncellendi; son IPA `ios-v1.2.0`: `18,435,880` B).
- **Korunan Kurallar:** `app/debug.keystore`, `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS`, `app/schemas/`, Room DB v5, `targetSdk = 35`, Android `CAMERA` izni yok, `app/build.gradle.kts` imzasız `assembleRelease` engeli, `upgradeUuid = "c7d4e9b2-6f1a-4b83-9c52-8e4f1a2d3b70"`.

## Android v5.3.1 Kurulum ve Boyut Düzeltmeleri
- **Boyut düşüşü (`83.2 MB` → `24.5 MB`):** `5.1.21`'de eklenen `com.google.mlkit:translate:17.0.3`, 4 ABI için sıkıştırılmamış `libtranslate_jni.so` (`62.64 MB`) ekliyordu; `5.3.0` ham `assembleDebug` olduğu için `83,235,808` B idi. Yeni `:app` `dev` buildType'ı (R8 + kaynak küçültme + `-PenableAbiSplits=true`) ile:
  - `arm64-v8a` APK: **`24,479,466` B** (`~23.3 MiB`; `16.36 MB` ML Kit + `4.68 MB` sözlük + `2.45 MB` tek `classes.dex`).
  - `universal` APK: **`70,792,816` B** (`~67.5 MiB`, eski 32-bit/x86 cihazlar için).
- **Kurulum güvenilirliği:**
  - `dev` buildType: `isDebuggable = false`, `PreviewActivity` çıkarıldı, `versionCode = 5300 + runNumber`, mevcut `app/debug.keystore` ile `v1 + v2 + v3` imza (`SHA-256: 3bef1883e36bb464fe1ac5003bcd479c0986a0d0af310c2558450e6dbd77f1f4`).
  - `AndroidManifest.xml`: `android.hardware.screen.portrait` (`required="false"`) eklendi (`GmsBarcodeScanningDelegateActivity` kaynaklı zorunlu özellik kaldırıldı).
  - Uyarlanabilir simgeler: API 33+ `<monochrome>` etiketi `mipmap-anydpi-v33/` altına taşındı (`mipmap-anydpi-v26/` API 26–32 için temizlendi).
  - `proguard-rules.pro`: Room `*Row` ve `*_Impl` sınıfları, `SnapWordApp`, `MainActivity` koruma kuralları eklendi; `mapping.txt` ile doğrulandı.
  - `.github/workflows/main.yml`: `dev-release` işi `assembleDev -PenableAbiSplits=true`, `apksigner` + `zipalign -P 16` doğrulaması ve iki APK yayını yapacak şekilde güncellendi (imzalı `release` işi ve koruma değişmedi).

## Nasıl Denenir (3 Adım)
1. Modern telefonda `VocaBolt-Android-5.3.1-arm64-v8a.apk` dosyasını indirip kur (önceki `5.1.x`/`5.3.0` debug imzalı sürümle aynı anahtarı taşır; kurulum yine takılırsa önce **Ayarlar → Defterimi taşı** ile yedek alıp eski sürümü kaldır ve tekrar kur).
2. **Bugün** ekranında **Kulaklıkla 5 dk** veya **Kelime düellosu** modunu aç.
3. **Paketler** sekmesinde **Sınav yap** ile süreli deneme sınavını, **İstatistik** sekmesinde **En iyi saatin** kartını dene.

## Doğrulanan Testler
- `python3 tools/gen_i18n.py --check` — OK.
- `python3 tools/dict_coverage.py` — `2459/2459`, top-5000 `%95.14`.
- `node --test sunucu/worker.test.mjs` — `4/4` geçti.
- `:core:jvmTest` (`29` suite, `131` test), `:app:testDebugUnitTest` (`15` suite, `103` test), `:desktop:test` (`16` suite, `51` test) — `0` hata.
- `:app:lintDebug` — `0` hata, `102` uyarı.
- `:app:assembleDev -PenableAbiSplits=true` — başarılı; `apksigner` `v1+v2+v3` OK, `zipalign -c -v -P 16 4` OK, gizli anahtar taraması temiz.
- İmzasız `:app:assembleRelease` — imza korumasıyla beklendiği gibi durduruldu.
- `:desktop:run --args="--smoke-test"` — `SMOKE_TEST_OK`.

## Kalan / İsteğe Bağlı ve Ertelenen İşler
- **Aşama 1.10 (P2):** Android/Desktop UI ekranlarındaki bazı sabit Türkçe metinlerin `tools/i18n/strings.json` kataloğuna taşınması sürüyor.
- **Gerçek cihaz testleri (denenmedi):** Telefon üzerinde `5.3.1` R8 APK kurulumu, ML Kit indirme, QR kamera okuma ve Drive eşitleme.
- **Ertelenenler:** Canlı sınıf (sunucu/veli onayı/hukuk), mağaza imzalı `android-v*` ve `targetSdk 36`, Windows MSIX, iOS WidgetKit/mağaza imzalaması.
