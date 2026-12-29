# VocaBolt — Durum Özeti (Aşama 1)

- **Dal:** `stage-1-security` (taban: `main` / `b0f3585`)
- **Sürümler:** Android `5.1` (`com.vocabolt.app`), Windows `1.0`, iOS `1.0` (donduruldu — yalnızca `NeedsConsent` derleme uyumu eklendi, `docs/IOS_BEKLEYENLER.md` güncellendi)
- **Kapsam:** Yalnızca **Aşama 1 (1.1–1.10)** — güvenlik, yayın imzası hattı, boyut küçültme, CI sıkılaştırma. `snapword_dict.db.bin`, `app/debug.keystore`, `ModelCatalog`, `iosApp/` ve `.github/workflows/ios.yml` değiştirilmedi.

## Yapılanlar
- **1.1 Yayın imzası & R8:** `main.yml` push/PR'da yalnızca test/lint çalıştırır; imzalı `assembleRelease -PenableAbiSplits=true` yalnızca `android-v*` etiketi veya elle `yayinla=true` + `release` environment ile çalışır. `apksigner` SHA-256 doğrulaması ve `AIza`/`PRIVATE KEY` taraması eklendi. İmzasız release derlemesi Gradle koruma kuralıyla engelli kalır.
- **1.2 Ağ istemcisi:** `AllowedRemoteHosts` (HTTPS + yalnızca Gemini/MyMemory/Free Dictionary), `callTimeout(30s)`, `followRedirects(false)`, `followSslRedirects(false)`, `boundedString(1 MB)` ve Android `network_security_config.xml` (düz HTTP kapalı).
- **1.3 Hassas metin & ilk onay:** `SensitiveText` (KMP/iOS uyumlu, `(?i)`/lookbehind yok), `TranslationPipeline`/`EnrichExecutor`/`LookupController` içinde tek noktada onay ve bağlam cümlesi temizleme, Android + Windows ilk açılış tek seferlik internet onayı (yanıt verilene kadar kapalı). `ClipboardReader.readText` içinde API 33+ `EXTRA_IS_SENSITIVE` engeli.
- **1.4 Dış dosya sınırları:** `InputStream.readAtMost` / `File.readAtMost` (paket 5 MB, yedek 20 MB), `MAX_BACKUP_WORDS = 50_000`, alan sınırları (120/500/1.000/2.000) + `truncatedFieldCount` bildirimi, `csvCell` / `unescapeCsvCell` (ve `PackTextParser` `'=1+1` düzeltmesi), Anki HTML kaçışı, daraltılmış Android `VIEW` intent filtresi, dış `PROCESS_TEXT`/`SEND` için 5.000 karakter sınırı ve otomatik kaydetme kapalı.
- **1.5 Windows sertleştirme:** `DesktopSpeaker` mutlak `powershell.exe` yolu + 5 sn `READY` zaman aşımı (alt süreçleri ve ham `inputStream`'i kapatma kilitlenme düzeltmesiyle), kurulum klasöründen yerel DLL yükleme (`jna.boot.library.path`, `org.sqlite.lib.path`).
- **1.6 API anahtarı & çökme kaydı:** Android `FLAG_SECURE`, kayıt sonrası alan temizliği, maskeli son 4 karakter ipucu (`••••XXXX`), "Anahtarım çalındıysa" yardımı, `CrashLog` ve `DesktopCrashLog` üzerinde `redactForLogs`.
- **1.7 Derleme hattı:** Tüm GitHub Actions eylemleri 40 karakterlik commit SHA ile sabitlendi, üst düzey `permissions: contents: read`, haftalık `.github/dependabot.yml`, `SHA256SUMS.txt` ve >%5 boyut artış uyarısı.
- **1.8 Boyut:** `:app` ve `:desktop` içinden `material-icons-extended` kaldırıldı (`VbIcons`), Windows tek EXE + ProGuard + non-Windows native `.so`/`.dylib`/`.dll` temizleme (19 SQLite + 26 JNA girdisi kaldırıldı), Android ABI split (`arm64-v8a` + `universal`).
- **1.9–1.10 Testler & i18n:** 6 yeni güvenlik test dosyası eklendi; `strings.json` (TR/EN/DE) ve ana ekran/ayarlar metinleri güncellendi.

## Boyut Ölçümleri
| Paket | Önceki | Aşama 1 Sonrası |
|---|---|---|
| Android Debug APK | `84,0 MiB` | `83,86 MiB` (`87.937.854` bayt) |
| Android Release (`arm64-v8a`, R8) | — | **`22,49 MiB`** (`23.581.942` bayt) |
| Android Release (`universal`, R8) | — | `66,66 MiB` (`69.894.773` bayt) |
| Desktop ProGuard JAR toplamı | — | `42,70 MiB` (`44.773.507` bayt, 54 JAR) |
| Windows paketli EXE | `113,2 MiB` | denenmedi (Windows CI'da ölçülecek) |

## Geçen Doğrulamalar
- `python3 tools/gen_i18n.py --check` → OK
- `:core:jvmTest` → 18 suite, **82 test**, 0 hata
- `:app:testDebugUnitTest` → 15 suite, **100 test**, 0 hata
- `:app:lintDebug` → 0 hata
- `:desktop:test` → 13 suite, **40 test**, 0 hata
- `:desktop:proguardReleaseJars -PstripNonWindowsNatives=true` → OK (19 SQLite + 26 JNA Windows-dışı native silindi)
- `:desktop:run --args="--smoke-test"` → `SMOKE_TEST_OK`
- İmzasız `:app:assembleRelease` koruma kontrolü → beklenen şekilde engellendi
- Geçici test anahtarıyla R8 `:app:assembleRelease -PenableAbiSplits=true` → OK, `apksigner verify` OK, `arm64-v8a` yalnız `lib/arm64-v8a/`, gizli kalıp taraması temiz (geçici anahtar silindi)

## Denenmeyenler
- Gerçek Android telefon ve Windows PC üzerinde elle deneme (R8 çalışma zamanı: Room, ML Kit, WorkManager, yedek açma dahil)
- Kullanıcının gerçek yayın anahtarıyla (`vocabolt-release.jks`) GitHub Actions yayını
- Windows runner üzerinde `packageReleaseExe` çıktısının derlenmesi ve kesin EXE boyutu
- Canlı MyMemory / Free Dictionary servislerinin normal çalışmada yönlendirme (301/302) davranışı
- iOS `sim-only` derlemesi (plan gereği her iki aşamada bir elle çalıştırılacak)
