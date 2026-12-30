# VocaBolt — Durum Özeti (Aşama 7)

- **Dal:** `stage-7-progress-variety` (taban: `stage-6-mixed-writing` / `d00170e`)
- **Sürümler:** Android `5.1` (`com.vocabolt.app`), Windows `1.0`, iOS `1.0` (donduruldu — `docs/IOS_BEKLEYENLER.md` güncellendi)
- **Kapsam:** Aşama 1–6 + **Aşama 7 (Dondurmalı seri, rozetler, 1080×1350 paylaşım kartları, Android widget'ları & tek renkli simge, Windows mini kart, 4 örnek + hikâye tür/soru çeşitliliği)**. `app/debug.keystore`, `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS` ve `app/schemas/` korundu; `CAMERA` izni yok.

## Aşama 7'de Yapılanlar
- **7.1–7.2 İlerleme & Seri (`Progress.kt`, `Badges`):** Seri yalnızca çalışma kaydından (günde en az 5 cevap) hesaplanır; kelime eklemek seriyi sürdürmez. Dondurma hakkı, haftalık/aylık karşılaştırma, 30 günlük ısı haritası, en güçlü alan (`topField`), yumuşak kırılma/kural bildirimleri ve `ProgressAnalytics.computeFacts` (elle "öğrenildi" işaretlenenleri hariç tutar) eklendi.
- **7.3 Rozetler & Paylaşım Kartı:** `Badges.evaluate` + oturum sonu yeni kazanılan rozet özeti (`DailySessionController.newlyEarnedBadges`), Android/Desktop Canvas rozet amblemi, `ShareCardContent` (`includeWords = false` varsayılan), `AndroidShareCardRenderer` (`1080×1350` PNG + `FileProvider`) ve masaüstü `ShareCardRenderer` (panoya kopyala / PNG kaydet).
- **7.4 Widget'lar & Mini Kart:** Android `CompactStreakWidgetProvider` (2×1), `WordOfDayWidgetProvider` (4×2, dokunarak anlam açma + Hatırladım/Unuttum eylemleri), yenilenmiş `WordWidgetProvider`, tek renkli adaptive simge (`ic_launcher_monochrome.xml`); Windows'ta sürüklenebilir, her zaman üstte kalan `MiniCardWindow` (280×120).
- **7.5 Çeşitlilik:** `ClozeBuilder`/`QuestionFactory` çoklu örnek ve tekrar önleyici döndürme; `GeminiTranslator` 4 örnek cümle ve `StoryPlanner` ile tür seçicili + 3 anlam sorulu hikâye üretimi (son 20 plan kaydı). `SqliteWordStore.dataVersion` salt okunur `StateFlow<Long>` olarak dışa açıldı.

## Boyut Ölçümleri
| Çıktı | Aşama 6 | Aşama 7 |
|---|---|---|
| Sözlük (`snapword_dict.db.bin`) | `4.681.501` bayt (v4) | `4.681.501` bayt (v4, değişmedi) |
| Android Debug APK | `92.619.807` bayt (`88,33 MiB`) | **`92.620.204` bayt (`88,33 MiB`, +397 B)** |
| Android `CAMERA` izni (kaynak + birleşik manifest) | yok | **yok** |
| Windows paketli EXE | denenmedi | denenmedi (Windows CI'da ölçülecek) |

## Geçen Doğrulamalar
- `python3 tools/gen_i18n.py --check` → OK
- `python3 tools/dict_coverage.py` → `56527` kayıt, top-5k `4757/5000 (%95,14)`, CSV terimleri `2459/2459`, tüm v4 kontroller OK
- `:core:jvmTest` → **25 suite, 110 test**, 0 hata (`Stage7ProgressVarietyTest` dahil)
- `:app:testDebugUnitTest` → **15 suite, 103 test**, 0 hata
- `:app:lintDebug` → 0 hata
- `:app:assembleDebug` → OK (`88,33 MiB`)
- `:desktop:test` → **15 suite, 49 test**, 0 hata (`Stage7DesktopShareTest` dahil)
- `:desktop:run --args="--smoke-test"` → `SMOKE_TEST_OK`

## Nasıl Denenir (3 Adım)
1. İstatistik ekranında seri dondurma sayacını, 30 günlük ısı haritasını, rozetleri ve **Paylaş** (`1080×1350` kart) penceresini kontrol et.
2. Android ana ekranına **VocaBolt Seri (2×1)** ve **Günün Kelimesi (4×2)** widget'larını ekleyip anlam açma ve Hatırladım/Unuttum düğmelerini dene; Windows'ta Ayarlar'dan **Mini Kart**'ı aç.
3. Hikâye ekranında tür seçip hikâye üret, 3 anlama sorusunu yanıtla ve **Başka hikâye** ile yeni plan geldiğini doğrula.

## Denenmeyenler
- Gerçek Android ana ekranında widget yenileme/tıklama ve themed icon görünümü, canlı Gemini ile 4 örnek + 3 sorulu hikâye yanıtı, Windows'ta çoklu monitörde `MiniCardWindow` konumlama ve iOS arayüzü (Aşama 9 sonrası).
