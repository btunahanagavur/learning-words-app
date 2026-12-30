# VocaBolt — Durum Özeti (Aşama 5)

- **Dal:** `stage-5-teacher-qr` (taban: `stage-4-exam-packs` / `e312002`)
- **Sürümler:** Android `5.1` (`com.vocabolt.app`), Windows `1.0`, iOS `1.0` (donduruldu — `docs/IOS_BEKLEYENLER.md` güncellendi)
- **Kapsam:** Aşama 1–4 + **Aşama 5 (Öğretmen QR paketleri, saf KMP `QrEncoder`, ZXing tabanlı `QrImageDecoder`, Play Services Code Scanner kamera izinsiz tarama, çevrimdışı öğrenci sonuç toplama ve sınıf özeti)**. `app/debug.keystore`, `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS` ve `AndroidManifest.xml` (`CAMERA` izni yok) korundu.

## Aşama 5'te Yapılanlar
- **5.1 Sınıf QR Protokolü (`ClassQr` + `ClassroomHelper`):** `kod/ClassQr.kt` birebir `core/src/commonMain/.../domain/classroom/ClassQr.kt` olarak eklendi. `ClassroomHelper.kt` öğrenci sonucu (`learned <= studied`, en zor 10 kelime), sınıf paketi dönüşümü, 180 günlük bayatlama kontrolü ve zor kelimeleri geri eşleme mantığını sağlar.
- **5.2 Saf KMP QR Üretici & Resim Çözücü:** `QrEncoder.kt` sıfır JVM/Android bağımlılığıyla ISO/IEC 18004 (UTF-8 ECI `0111`+`26`, sürüm 1..40, ECC L/M, Nayuki N1–N4 ceza puanı) uygular. `QrImageDecoder.kt` (`core/jvmMain`) ZXing `3.5.3` ile `HybridBinarizer` → `GlobalHistogramBinarizer` → `PURE_BARCODE` sırasıyla QR okur.
- **5.3 Depo ve Kurallar:** Room/SQLite/iOS **v5** korundu (şema değişmedi). `PackStore`, `PackDao`, `RoomPackStore`, `SqliteWordStore` ve `IosDatabase` içine `observeClassResults`, `getClassResultsOnce`, `upsertClassResult`, `deleteClassResults`, `updatePackClassId` ve `deletePackCascade` içinde sınıf sonuçlarını silme eklendi. Sınıf paketlerinde kelime sırası kilitlidir (`addWordsToPack` / `updatePackPreservingProgress` reddeder). `class_results` yedeğe (`BackupManager.exportJson`) girmez.
- **5.4 Ayarlar & Yerelleştirme:** `teacherMode` (`Öğretmenim`) anahtarı Android ve Windows ayarlarına eklendi (yeni alt sekme yok). `tools/i18n/strings.json` içine 21 TR/EN/DE anahtar eklendi.
- **5.5 Masaüstü & Android UI:** `QrCodeBox` karanlık/AMOLED modda da beyaz 4-modül çerçeveli QR çizer. Öğrenci **QR ile paket ekle** (parçaları herhangi bir sırada birleştirir) ve **Sonucumu göster** (yalnızca sıra no, ad alanı yok, QR öncesi okunabilir özet); Öğretmen **Sınıflarım**, **Sınıf paketi yap (QR)** (≤400 kelime), **Paket QR'larını göster** (`1 / N`, Windows'ta PNG kaydet), **Sonuç topla** (Android'de sürekli Play Services tarama döngüsü + resim/metin yedekleri), **Sınıf özeti** (doğruluk uyarısıyla, "Bu kelimelerden paket yap", 180 gün uyarısı, **Sınıfı sil**).

## Boyut Ölçümleri
| Çıktı | Aşama 4 | Aşama 5 |
|---|---|---|
| Sözlük (`snapword_dict.db.bin`) | `4.681.501` bayt (v4) | `4.681.501` bayt (v4, değişmedi) |
| Android Debug APK | `92.619.413` bayt (`88,33 MiB`) | **`92.619.807` bayt (`88,33 MiB`, +394 B)** |
| Android `CAMERA` izni (kaynak + birleşik manifest) | yok | **yok** (`False` / `False`) |
| Windows paketli EXE | denenmedi | denenmedi (Windows CI'da ölçülecek) |

## Geçen Doğrulamalar
- `python3 tools/gen_i18n.py --check` → OK
- `python3 tools/dict_coverage.py` → `56527` kayıt, top-5k `4757/5000 (%95,14)`, CSV terimleri `2459/2459`, tüm v4 kontroller OK
- `:core:jvmTest` → **23 suite, 101 test**, 0 hata (`Stage5ClassQrTest`: 200.000 bozuk metin fuzz, `QrEncoder` ↔ ZXing `QrImageDecoder` + normal `HybridBinarizer` `px=2`, sınıf sırası kilidi, yedek dışı bırakma dahil)
- `:app:testDebugUnitTest` → **15 suite, 103 test**, 0 hata (`PackStoreContractTest` `class_results` testi dahil)
- `:app:lintDebug` → 0 hata
- `:app:assembleDebug` → OK (`88,33 MiB`)
- `:desktop:test` → **13 suite, 44 test**, 0 hata (`PackStoreContractTest` `class_results` testi dahil)
- `:desktop:run --args="--smoke-test"` → `SMOKE_TEST_OK`

## Nasıl Denenir (3 Adım)
1. Ayarlar → **Öğretmenim** anahtarını aç → Paketler'de bir paketi açıp **Sınıf paketi yap (QR)** seç → beyaz çerçeveli `1 / N` QR parçalarını gör (Windows'ta PNG kaydet veya metni kopyala).
2. İkinci cihazda/uygulamada Paketler → **QR ile paket ekle** → parçaları sırasız okut/yapıştır → önizleme sonrası sınıf paketi olarak kaydet ve kelime ekleme/sıra değiştirme işleminin kilitli olduğunu gör.
3. Öğrenci paketinde **Sonucumu göster** ile sıra numarası gir → QR öncesi özet listesini kontrol et → Öğretmen ekranında **Sonuç topla** ile okut → **Sınıf özeti** kartında öğrenci sayısı, ortalama %, en zor kelimeler ve **Bu kelimelerden paket yap** düğmesini doğrula.

## Denenmeyenler
- Gerçek telefon kamerası ile ekran üstü QR okuma (`play-services-code-scanner` / Play Hizmetleri olmadan yedek akış), Windows PNG/pano ile uçtan uca sınıf denemesi ve iOS QR UI güncellemesi (tüm aşamalar bittikten sonra).
