# VocaBolt — Durum Özeti (Aşama 9 + iOS v1.1.0 Eşitleme)

- **Dal:** `ios-catchup` (taban: `stage-9-release-prep` / `2a841bb`)
- **Sürümler:** Android `5.1` (`com.vocabolt.app`), Windows `1.1.0` (`pc-v1.1.0` yayınlanacak), iOS **`1.1.0`** (`com.vocabolt.ios`, build `2`, `ios-v1.1.0` imzasız IPA yayınlanacak)
- **Kapsam:** Aşama 1–9 + **iOS v1.1.0 eşitleme** (`GzipCodec.ios.kt` gerçek `platform.zlib`, sertleştirilmiş `IosHttpTransport` & `IosPackDownloadTransport`, tam v5 `IosDatabase`, tüm Aşama 1–9 Compose ekranları, TR/EN/DE `today_*` yerelleştirme). `app/debug.keystore`, `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS` ve `app/schemas/` korundu; `targetSdk = 35`; `CAMERA` izni yok.

## Aşama 9'da Yapılanlar
- **9.1 Sunucu (`sunucu/`):** `worker.js` (RS256 JWKS doğrulama, `mixed` ≤400 / `sentence` ≤1000, atomik D1 `DAILY_LIMIT`/`TOTAL_LIMIT`, `GET /config` acil kapatma anahtarları, `scheduled()` >2 gün temizlik, metin/anahtar loglanmaz), `schema.sql`, `wrangler.toml`, `README.md`, `worker.test.mjs` (`node --test`: **4/4**).
- **9.2 İstemci Yönlendirme (`AiGateway`):** Kendi Gemini anahtarı → anahtarsız AI aracı (`Authorization: Bearer`, `SensitiveText` engeli) → ücretsiz çeviri / çevrimdışı öneri sırası. `AllowedRemoteHosts.validateProxyUrl` eklendi; `ALLOWED_HOSTS` değişmedi. `ProxyTransport.jvm.kt` / `ProxyTransport.ios.kt`.
- **9.3 `AppStrings` & UI:** `tools/gen_i18n.py` JVM 255 parametre sınırını aşmamak için `interface AppStrings` + `object` kataloğuna geçirildi (8 yeni TR/EN/DE anahtarı). Android ve Windows Ayarlar'a bağımsız `aiProxyEnabled` anahtarı (ilk kullanım onay diyaloğuyla), açık kaynak lisansları (`OpenSourceLicenses.kt`) ve gizlilik özeti pencereleri eklendi.
- **9.4 Belgeler & Paketleme:** `SECURITY.md`, `docs/GIZLILIK_VE_KVKK.md`, `docs/MAGAZA_YAYIN_KONTROL.md`. `desktop/build.gradle.kts` `modules(...)` içine `jdk.httpserver`, `desktop/proguard-rules.pro` ve `app/proguard-rules.pro` içine ZXing/widget/popup kuralları eklendi.

## Boyut Ölçümleri
| Çıktı | Aşama 8 | Aşama 9 |
|---|---|---|
| Sözlük (`snapword_dict.db.bin`) | `4.681.501` bayt (v4) | `4.681.501` bayt (v4, değişmedi) |
| Android Debug APK | `92.620.859` bayt (`88,33 MiB`) | **`92.620.859` bayt (`88,33 MiB`)** |
| Android `CAMERA` izni | yok | **yok** |
| Windows paketli EXE | CI'da ölçülecek | CI'da ölçülecek |

## Geçen Doğrulamalar
- `node --test sunucu/worker.test.mjs` → **4/4 geçti**
- `python3 tools/gen_i18n.py --check` → OK
- `python3 tools/dict_coverage.py` → `56527` kayıt, top-5k `4757/5000 (%95,14)`, CSV `2459/2459` OK
- `:core:jvmTest` → **28 suite, 123 test**, 0 hata (`Stage9AiGatewayTest` dahil)
- `:app:testDebugUnitTest` → **15 suite, 103 test**, 0 hata
- `:app:lintDebug` → 0 hata
- `:app:assembleDebug` → OK (`88,33 MiB`)
- `:desktop:test` → **15 suite, 49 test**, 0 hata
- `:desktop:run --args="--smoke-test"` → `SMOKE_TEST_OK`
- Gizli kalıp taraması (yeni dosyalar) → temiz

## Nasıl Denenir (3 Adım)
1. `node --test sunucu/worker.test.mjs` ile aracı Worker doğrulamalarını çalıştır; yayına alacaksan `sunucu/README.md` adımlarıyla Cloudflare D1 + `wrangler deploy` yap.
2. Android veya Windows'ta Ayarlar → **Anahtarsız AI aracı** anahtarını açıp ilk kullanım onay metnini gör; kendi Gemini anahtarın kayıtlıysa her zaman doğrudan kendi anahtarın kullanılır.
3. Ayarlar → **Açık kaynak lisansları** ve **Gizlilik özeti** pencerelerini kontrol et.

## Denenmeyenler
- Canlı Cloudflare Worker dağıtımı, gerçek Google ID token ile uçtan uca proxy çağrısı, imzalı Android release APK (GitHub `release` ortamında 5 signing secret henüz tanımlı değil).
