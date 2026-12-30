# VocaBolt — Durum Özeti (Aşama 6)

- **Dal:** `stage-6-mixed-writing` (taban: `stage-5-teacher-qr` / `eca2f6e`)
- **Sürümler:** Android `5.1` (`com.vocabolt.app`), Windows `1.0`, iOS `1.0` (donduruldu — `docs/IOS_BEKLEYENLER.md` güncellendi)
- **Kapsam:** Aşama 1–5 + **Aşama 6 (Türkçe-İngilizce karışık yazma, Windows `Ctrl+Shift+Y` yerinde değiştirme, Android `WriteTextActivity` `standard` `PROCESS_TEXT` etkinliği, çevrimdışı `MixedText` önerileri, hassas veri geçidi)**. `app/debug.keystore`, `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS` ve `ProcessTextActivity` (`singleTask`) korundu; `CAMERA` izni yok.

## Aşama 6'da Yapılanlar
- **6.1 Çekirdek (`MixedText`, `MixedWriter`, `GeminiTranslator.completeMixed`):** KMP/iOS uyumlu `Char.isLetter()` döngüsüyle `MixedText.kt` (`\p{L}` yok, cümle ortası büyük harfli özel adları atlar, çıplak `ı` harfini tek başına kanıt saymaz). `GeminiTranslator.completeMixed` 400 karakter sınırı, enjeksiyona dirençli JSON istemi ve boş / 3 katı aşan yanıt reddi uygular. `MixedWriter.kt` çevrimiçi+anahtar+`SensitiveText` geçidi, 8 sn zaman aşımı, çevrimdışı `tr_index` önerileri ve geri alma desteği içerir.
- **6.2 Windows (`Ctrl+Shift+Y`):** `HotkeySpec.DEFAULT_WRITE = "Ctrl+Shift+Y"` (`Ctrl+Shift+E` değil), çakışma kontrollü çift kısayol (`WindowsHotkeyManager` `0x5643`), `WindowsSelectionCapturer.replaceSelection` (panoyu yedekle → Unicode yaz → yalnızca `Ctrl+V` → 300 ms bekle → sıra numarası değişmediyse geri yükle; `Enter`/`Delete` yok). Bekleme sırasında pencere veya seçim değişirse yapıştırmayı iptal edip `MixedWritePopupWindow` (Kopyala/Kaydet/Geri al) açar.
- **6.3 Android (`WriteTextActivity`):** `ProcessTextActivity` (`singleTask`) dokunulmadan korundu. Ayrı `standard` açılan `WriteTextActivity` (`"İngilizceye tamamla"`) yazılabilir alanda `RESULT_OK` + `EXTRA_PROCESS_TEXT` ile yerinde değiştirir, salt okunur alanda yalnızca **Kopyala** gösterir.
- **6.4 Sıraya Alma & i18n:** `words` listesindeki her `en` için işlev kelimeleri atlanır, mevcut defter kaydının içeriği ezilmez, yeni kayıtlar `tags = "yazarken"`, `contextSentence` ve `LookupEventRecord.SOURCE_WRITE` ile eklenir; "Geri al" yalnızca yeni eklenenleri siler. `tools/i18n/strings.json` içine `write_text_label` + 12 TR/EN/DE anahtar eklendi.

## Boyut Ölçümleri
| Çıktı | Aşama 5 | Aşama 6 |
|---|---|---|
| Sözlük (`snapword_dict.db.bin`) | `4.681.501` bayt (v4) | `4.681.501` bayt (v4, değişmedi) |
| Android Debug APK | `92.619.807` bayt (`88,33 MiB`) | **`92.619.807` bayt (`88,33 MiB`, +0 B)** |
| Android `CAMERA` izni (kaynak + birleşik manifest) | yok | **yok** (`False` / `False`) |
| Windows paketli EXE | denenmedi | denenmedi (Windows CI'da ölçülecek) |

## Geçen Doğrulamalar
- `python3 tools/gen_i18n.py --check` → OK
- `python3 tools/dict_coverage.py` → `56527` kayıt, top-5k `4757/5000 (%95,14)`, CSV terimleri `2459/2459`, tüm v4 kontroller OK
- `:core:jvmTest` → **24 suite, 105 test**, 0 hata (`Stage6MixedWriterTest` dahil)
- `:app:testDebugUnitTest` → **15 suite, 103 test**, 0 hata
- `:app:lintDebug` → 0 hata
- `:app:assembleDebug` → OK (`88,33 MiB`)
- `:desktop:test` → **14 suite, 47 test**, 0 hata (`Stage6DesktopWriteTest` dahil)
- `:desktop:run --args="--smoke-test"` → `SMOKE_TEST_OK`

## Nasıl Denenir (3 Adım)
1. Windows'ta Ayarlar → **Karışık yaz kısayolu** (`Ctrl+Shift+Y`) alanını kontrol et; bir metin kutusunda `"I want to başvurmak tomorrow."` seçip `Ctrl+Shift+Y` tuşla.
2. Çevrimiçi + API anahtarı açıksa cümle yerinde İngilizceye tamamlanır ve odak almayan **Geri al** bildirimi çıkar; çevrimdışıysa sözlük önerileri penceresi açılır.
3. Android'de yazılabilir bir alanda karışık cümle seç → menüden **İngilizceye tamamla** → **Yerine yaz** (salt okunurda **Kopyala**).

## Denenmeyenler
- Canlı Windows uygulamalarıyla (Word, Gmail/Edge, WhatsApp Web, Not Defteri) gerçek pano/yapıştırma testi, fiziksel Android cihazda `PROCESS_TEXT` menü uyumluluğu ve iOS arayüzü (Aşama 9 sonrası).
