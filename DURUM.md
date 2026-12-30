# VocaBolt — Durum Özeti (Aşama 4)

- **Dal:** `stage-4-exam-packs` (taban: `stage-3-recall-tr` / `fa41ca8`)
- **Sürümler:** Android `5.1` (`com.vocabolt.app`), Windows `1.0`, iOS `1.0` (donduruldu — `docs/IOS_BEKLEYENLER.md` güncellendi)
- **Kapsam:** Aşama 1–3 + **Aşama 4 (`ExamPlanner`, saf KMP `CryptoPrimitives` / Ed25519, `PackCatalogClient`, paketlere gömülmeyen 4 sınav başlangıç paketi, Windows + Android Paketler UI)**. `app/debug.keystore`, `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS` ve `iosApp/` değiştirilmedi.

## Aşama 4'te Yapılanlar
- **4.1 Sınav Planı (`ExamPlanner`):** `core/src/commonMain/.../domain/study/ExamPlan.kt` eklendi (`ExamPreset`: YDS, YÖKDİL Sağlık/Fen/Sosyal, YKS-DİL, Başka bir tarih — **ALES yok**). Son tekrar penceresi başlangıcı sabitlenir, aralığı sınavı aşan kelimeler `dueDay` ile eşit dağıtılır, geçmiş sınav tarihi sessizce temizlenir. Günlük yeni kelime sayısı `plan.newPerDay - introducedToday` ile sınırlanır (Room/SQLite şema sürümü değişmedi, v5 korundu). Oturum yükü >150 olduğunda `roundSize == 0` için 50'lik oturumlara bölünür.
- **4.2 İmzalı Hazır Paket Kataloğu (`PackCatalogClient`):** Android API 26+ uyumlu saf Kotlin RFC 8032 `Ed25519.verify` + `Sha256` + `Sha512` (`CryptoPrimitives.kt`) eklendi. `AllowedRemoteHosts.PACK_DOWNLOAD_HOSTS` ayrı tanımlandı; `JvmPackDownloadTransport` kimlik bilgisi taşımayan ayrı `OkHttpClient` ile en fazla 5 izinli yönlendirme ve 5 MB sınırı uygular. `index.json` ham baytları Ed25519 ile, paketler SHA-256 ile doğrulanır.
- **4.3 Hazır Sınav Paketleri (`tools/packs/`):** 4 başlangıç CSV'si (`yds_ortak_cekirdek.csv` 422, `yokdil_saglik.csv` 562, `yokdil_fen.csv` 731, `yokdil_sosyal.csv` 192), `build_pack_release.py` ve `README.md` eklendi. **APK ve Desktop JAR içine paket gömülmedi.**
- **4.4 Depo ve Kontratlar:** `PackStore` (`updatePackExam`, `countPackWordsIntroducedSince`), `PackDao`, `RoomPackStore`, `SqliteWordStore`, `IosDatabase` (stub), `PackRepository`, `PackStudySource`, `DailySessionController` ve `PackStoreContractTest` güncellendi.
- **4.5 Windows & Android UI + Yerelleştirme:** `tools/i18n/strings.json` içine 19 TR/EN/DE anahtar eklendi. `PacksDesktopScreen` ve `PacksScreen` ekranlarına **Hazır paket indir** kataloğu (ÖSYM feragat metniyle), paket özet kartında sınav geri sayımı, detayda sınav şeridi ve **Sınav tarihi seçici** (canlı yük tahmini, hızlı `+30g/+60g/+90g/+180g`, önbellekli tarihler + `Tarihi ÖSYM'den kontrol et`) eklendi.

## Boyut Ölçümleri
| Çıktı | Aşama 3 | Aşama 4 |
|---|---|---|
| Sözlük (`snapword_dict.db.bin`) | `4.681.501` bayt (v4) | `4.681.501` bayt (v4, değişmedi) |
| Android Debug APK | `88,33 MiB` (`92.619.413` bayt) | **`88,33 MiB`** (`92.619.413` bayt, +0 bayt) |
| Android/Desktop gömülü paket sızıntısı | yok | **0 eşleşme** (`yds_ortak|yokdil_`) |
| Android Release (`arm64-v8a`, R8) | çalıştırılmadı | çalıştırılmadı (yalnızca sürüm/etikette) |
| Windows paketli EXE | denenmedi | denenmedi (Windows CI'da ölçülecek) |

## Geçen Doğrulamalar
- `python3 tools/gen_i18n.py --check` → OK
- `python3 tools/dict_coverage.py` → `56527` kayıt, top-5k `4757/5000 (%95,14)`, CSV terimleri `2459/2459`, tüm v4 kontroller OK
- `python3 tools/packs/build_pack_release.py --out /tmp/vb-packs-test` → 4 `.vocabolt` + `index.json` OK
- `:core:jvmTest` → **22 suite, 97 test**, 0 hata (RFC 8032 Ed25519 vektörleri + 25 JDK çapraz kontrol, 4 çok günlük sınav simülasyonu, yerel HTTP yönlendirme/boyut/imza testleri dahil)
- `:app:testDebugUnitTest` → **15 suite, 102 test**, 0 hata
- `:app:lintDebug` → 0 hata
- `:app:assembleDebug` → OK (`88,33 MiB`)
- `:desktop:test` → **13 suite, 43 test**, 0 hata
- `:desktop:run --args="--smoke-test"` → `SMOKE_TEST_OK`

## Nasıl Denenir (3 Adım)
1. Paketler → bir paket aç → **Sınav tarihi belirle** → `YDS` seç, `+90g` veya tarih gir → günlük yeni kelime, tahmini cevap ve dakika önizlemesini görüp kaydet.
2. Paket kartına ve detay şeridine dön → kalan gün, bugünkü yeni/tekrar sayısı ve (yük >150 ise) bölünme uyarısını doğrula; **Tarihi kaldır** ile temizle.
3. Paketler üst çubuğunda **Hazır paket indir** aç → henüz açık anahtar sabitlenmediği için güvenli hata ve ÖSYM feragat metninin göründüğünü doğrula.

## Denenmeyenler
- `btunahanagavur/vocabolt-packs` deposuna gerçek GitHub Release yükleme ve `PackCatalogClient.CATALOG_PUBLIC_KEY_HEX` anahtar sabitlemesi.
- Gerçek telefon / Windows PC elle testi ve iOS `sim-only` derlemesi (tüm aşamalar bittikten sonra iOS güncellemesiyle birlikte çalıştırılacak).
