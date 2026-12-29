# VocaBolt — Durum Özeti (Aşama 2)

- **Dal:** `stage-2-dictionary` (taban: `stage-1-security` / `d3f3ce1`)
- **Sürümler:** Android `5.1` (`com.vocabolt.app`), Windows `1.0`, iOS `1.0` (donduruldu — `docs/IOS_BEKLEYENLER.md` güncellendi)
- **Kapsam:** Aşama 1 (güvenlik/R8/CI/boyut) + **Aşama 2 (v4 sözlük `2026.12.4`, `WordForms`, indeksli `tr_index`, kapsama kapısı)**. `app/debug.keystore`, `ModelCatalog`, `iosApp/` ve `.github/workflows/ios.yml` değiştirilmedi.

## Aşama 2'de Yapılanlar
- **2.1 Yeni sözlük v4 (`2026.12.4`):** Eski v3 `tools/dictionary/base_v3.db.bin` olarak korundu (uygulamalara paketlenmedi). `app/src/main/assets/snapword_dict.db.bin` dosyası plan zip'indeki v4 dosyayla değiştirildi (`SHA-256: e24330550dd3230933eaaaadb741dc6e30c749f59f5494d7d91894da7a0a02a9`). `tools/dictionary/` altına `dict_upgrade.py`, `sik_ingilizce.txt` ve 4 CSV kopyalandı. `dict_upgrade.py` yeniden çalıştırıldı: `silinen 1596, düzeltilen 462, eklenen 677, anlamı genişleyen 402, toplam 56527` (`4.67 MB`; gzip/SQLite sayfa başlığı nedeniyle SHA-256 `51d8352cb30f340bea00b613099e2b3ec749162fe1e90c28a5a16ba98c09dc44`). `tools/patch_dictionary.py` kullanım dışı uyarısıyla kapatıldı.
- **2.1 Eski dosya temizliği:** `OfflineDictionary.kt` ve `DesktopOfflineDictionary.kt` `DB_FILE_NAME` → `snapword_dict_2026_12_v4.db`; eski `snapword_dict_*.db` dosyaları açılışta her zaman silinir.
- **2.2 İndeksli Türkçe arama:** `DictionaryQueries.kt` içindeki `LIKE '%...%'` taraması ve `TurkishRanker` yolu kaldırıldı; `tr_index(tr_fold, rank, word_lower)` üzerinde `ORDER BY t.rank ASC LIMIT 20` + `.distinctBy` + `.take(fetchLimit)`. `autocomplete` de `t.rank ASC` ile sıralar.
- **2.3 Kelime biçimleri (`WordForms`):** `core/src/commonMain/.../WordForms.kt` eklendi; `DictionaryQueries.lookup()` ve `WordRepository.findByWordOrForm()` (+ `TranslationPipeline`) aynı aday listesini kullanır. Eski `candidateStems()` kaldırıldı.
- **2.4 Kapsama kapısı:** `tools/dict_coverage.py` `WordForms` kuralları, `%100` CSV terim kontrolü, top-5k eşik (`95.0%`) ve v4 regresyon testleriyle güncellendi ve `.github/workflows/main.yml` `test` işine eklendi.

## Boyut Ölçümleri
| Çıktı | Aşama 1 | Aşama 2 |
|---|---|---|
| Sözlük (`snapword_dict.db.bin`) | `4.234.995` bayt (v3) | `4.681.501` bayt (v4, `+446.506` bayt) |
| Android Debug APK | `83,86 MiB` | `88,33 MiB` (`92.619.413` bayt) |
| Android Release (`arm64-v8a`, R8) | `22,49 MiB` | **`22,91 MiB`** (`24.028.446` bayt) |
| Android Release (`universal`, R8) | `66,66 MiB` | `67,08 MiB` (`70.341.277` bayt) |
| Windows paketli EXE | denenmedi | denenmedi (Windows CI'da ölçülecek) |

## Geçen Doğrulamalar
- `python3 tools/gen_i18n.py --check` → OK
- `python3 tools/dict_coverage.py` → `56527` kayıt, top-5k `4757/5000 (%95,14)`, CSV terimleri `2459/2459`, tüm v4 kontroller OK
- `:core:jvmTest` → 19 suite, **85 test**, 0 hata (`WordFormsTest` dahil)
- `:app:testDebugUnitTest` → 15 suite, **100 test**, 0 hata (v4 sözlük & `kosmak` testleri dahil)
- `:app:lintDebug` → 0 hata
- `:desktop:test` → 13 suite, **41 test**, 0 hata (v4 sözlük & eski v3 dosya silme testi dahil)
- `:desktop:run --args="--smoke-test"` → `SMOKE_TEST_OK`
- Geçici anahtarla R8 `:app:assembleRelease -PenableAbiSplits=true` → OK (`base_v3.db.bin` APK ve desktop JAR içinde yok)

## Nasıl Denenir (3 Adım)
1. `cats`, `ate`, `mild`, `gate`, `prey`, `compound` ara → havacılık kısaltması yerine `cat`, `eat`, `hafif`, `kapı`, `av`, `bileşik` gelmeli.
2. `ev`, `koşmak` ve `kosmak` ara → ilk adaylar `home` (`house` da listede) ve `run` olmalı.
3. `cell membranes`, `sulphate`, `clothed`, `gaping` ara → `cell membrane`, `sulfate`, `clothe`, `gape` bulunmalı.

## Denenmeyenler
- Gerçek telefon ve Windows PC üzerinde elle test, gerçek yayın imzasıyla CI yayını, Windows EXE boyutu, iOS `sim-only` kontrolü (Aşama 2 sonunda plan gereği öneriliyor).
