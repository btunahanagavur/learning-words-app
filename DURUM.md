# VocaBolt — Durum Özeti (Aşama 3)

- **Dal:** `stage-3-recall-tr` (taban: `stage-2-dictionary` / `7a84c8d`)
- **Sürümler:** Android `5.1` (`com.vocabolt.app`), Windows `1.0`, iOS `1.0` (donduruldu — `docs/IOS_BEKLEYENLER.md` güncellendi)
- **Kapsam:** Aşama 1–2 + **Aşama 3 (Aktif Hatırlama / `RecallGate`, 30 Günlük Öğrenme Karnesi, Çıkmayanlar, Türkçe Köprüleri / `TrLink`, Room/SQLite v5)**. `app/debug.keystore`, `ModelCatalog`, `iosApp/` ve `.github/workflows/ios.yml` değiştirilmedi.

## Aşama 3'te Yapılanlar
- **3.1 Room / SQLite v5 şeması:** `words` tablosuna alan bazlı zaman damgaları (`content_at`, `personal_at`, `srs_at`), `reviews` tablosuna `undone`, `packs` tablosuna `exam_day`, `exam_start_day`, `class_id`, `uid` eklendi. `deleted_words`, `lookup_events`, `class_results` tabloları oluşturuldu (`app/schemas/com.snapword.app.data.local.SnapWordDatabase/5.json`, `identity_hash: 7307fe719a476eaca5e5ff464fa6ed85`). `MIGRATION_4_5`, v4→v5 `.v4.bak` yedekleme/göç (`SqliteWordStore.kt`) ve `IosDatabase.kt` v5 stub eklendi. `observeStatusCounts()` tek sorguluk `SUM(...)` agregasyonuna geçirildi.
- **3.2 Aktif Hatırlama (`RecallGate`):** Kayıtlı bir kelimeye `>= 12 saat` sonra tekrar bakıldığında anlam gizleniyor (`recallGateEnabled` varsayılan açık; `autoSave == false` olsa da sorulur, ancak `pendingRecallAutoSave` koruması sayesinde cevaplamadan kapatmada ceza yazılmaz). Erken "Biliyordum" cevabı aralığı bozmuyor; cevap sonrası alt çubuk "Defterde" gösteriyor. İlk kullanımda "Bunu kapat" bağlantısı mevcut. Masaüstünde `Boşluk` (arama kutusu odaklı değilken) anlamı açar.
- **3.3 Öğrenme Karnesi (`LearningReport`):** Son 30 gündeki `RecallGate` cevaplarından hesaplanır (`< 20` cevapta yanıltıcı yüzde göstermez). `>= 20` cevapta hatırlama oranı, ortanca unutma süresi ve en sık unutulan kelimeler + "Bunları çalış" düğmesi Windows ve Android İstatistik ekranlarında eklendi.
- **3.4 Çıkmayanlar (`missing`):** Sözlükte bulunamayan hassas olmayan aramalar kaydediliyor. Windows ve Android Defter ekranında katlanabilir `Çıkmayanlar (N)` satırı, tek istekte `GeminiTranslator.translateBatch` ile ≤20 güvenli kelime doldurma ("Hepsini tamamla"), liste kopyalama, elle anlam ekleme ve `×` ile silme eklendi. Ayrıca popup hata durumuna satır içi "Anlamını yaz", "Tekrar dene" ve "Gemini anahtarı ekle" eklendi.
- **3.5 Türkçe Köprüleri (`TrLink`):** v4 sözlük `tr_links` tablosu okunuyor (`same` / `trap` + `TrLink.capitalizeTr`). Popup (yalnızca anlam açıldıktan sonra) ve Defter detayında gösterilir; `QuestionFactory` `MEANING_CHOICE` sorularında yanlış arkadaş (`trap`) benzerini çeldirici olarak kullanır.
- **Yerelleştirme:** `tools/i18n/strings.json` içine 23 TR/EN/DE anahtar eklendi, `tools/gen_i18n.py` ile `AppStrings.kt` ve `strings.xml` yenilendi.

## Boyut Ölçümleri
| Çıktı | Aşama 2 | Aşama 3 |
|---|---|---|
| Sözlük (`snapword_dict.db.bin`) | `4.681.501` bayt (v4) | `4.681.501` bayt (v4, değişmedi) |
| Android Debug APK | `88,33 MiB` (`92.619.413` bayt) | **`88,33 MiB`** (`92.619.413` bayt) |
| Android Release (`arm64-v8a`, R8) | `22,91 MiB` (`24.028.446` bayt) | çalıştırılmadı (yalnızca sürüm/etikette) |
| Windows paketli EXE | denenmedi | denenmedi (Windows CI'da ölçülecek) |

## Geçen Doğrulamalar
- `python3 tools/gen_i18n.py --check` → OK
- `python3 tools/dict_coverage.py` → `56527` kayıt, top-5k `4757/5000 (%95,14)`, CSV terimleri `2459/2459`, tüm v4 kontroller OK
- `:core:jvmTest` → **20 suite, 91 test**, 0 hata (`Stage3CoreTest` 6/6 dahil)
- `:app:testDebugUnitTest` → **15 suite, 101 test**, 0 hata (`migration4To5AddsV5TablesAndBackfillsTimestampsAndPackUid` dahil)
- `:app:lintDebug` → 0 hata
- `:app:assembleDebug` → OK (`88,33 MiB`)
- `:desktop:test` → **13 suite, 42 test**, 0 hata (v4→v5 göç, `.v4.bak`, `tr_links` testleri dahil)
- `:desktop:run --args="--smoke-test"` → `SMOKE_TEST_OK`

## Nasıl Denenir (3 Adım)
1. Defterde en az 12 saat önce eklenmiş bir kelimeyi popup'ta aç → anlam gizlenip `Biliyordum / Unutmuşum` sorulmalı; masaüstünde `Boşluk` anlamı açmalı, cevap sonrası alt çubukta `Defterde` görünmeli.
2. `receipt` ve `panic` ara → `receipt` altında yanlış arkadaş (`reçete` değil — fiş, makbuz), `panic` altında `Türkçedeki 'Panik' ile aynı` satırı görünmeli; `RecallGate` açıkken bu ipucu anlam açılana kadar gizli kalmalı.
3. Sözlükte olmayan bir kelime ara → popup'ta `Anlamını yaz` çıkmalı; Defter'de `Çıkmayanlar (1)` satırı açılıp liste kopyalama / Gemini ile doldurma / elle ekleme denenmeli.

## Denenmeyenler
- Gerçek telefon ve Windows PC üzerinde elle test, gerçek Gemini API ile toplu `Hepsini tamamla`, Windows EXE boyutu, iOS `sim-only` derlemesi (Aşama 4 sonunda önerilecek).

