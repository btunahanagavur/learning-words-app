# VocaBolt (Android v5.1 & Windows PC v1.0)

**VocaBolt**, okurken karşılaştığın kelimeleri hem Android'de hem de Windows'ta **anında çevirip kaydetmeni**, çevrimdışı Wiktionary + Tatoeba sözlüğünden milisaniyeler içinde yanıt almanı ve **SM-2 aralıklı tekrar (SRS)** tabanlı **"Bugünkü 5 dakikan"** oturumlarıyla kalıcı öğrenmeni sağlayan açık ve gizlilik odaklı bir kelime defteridir.

## Modüller

- **`:core`** — Saf Kotlin/JVM ortak motor (`domain/`, `domain/study/`, `data/remote/`, `DictionaryQueries`, `WordStore`, `WordRepository`, `TranslationPipeline`, `EnrichExecutor`, `DailySessionController`, `LookupController`). Sıfır Android bağımlılığı.
- **`:app`** — Android **v5.1** (`com.vocabolt.app`), Jetpack Compose + Material 3, Room v3 + FTS4, Keystore AES-256-GCM, Quick Settings karesi, ana ekran widget'ı ve haftalık doğrulanmış SAF yedekleme.
- **`:desktop`** — Windows PC **v1.0** (`%LOCALAPPDATA%\VocaBoltData\`), Compose Multiplatform Desktop, `sqlite-jdbc` (Room v3 şeması ve FTS4 tetikleyicileriyle birebir uyumlu), JNA `RegisterHotKey`, güvenli çok biçimli pano yakalama, PDF tire/satır sonu/ligatür temizleyici (`CopiedText`), çevrimdışı yazım önerileri (`SpellSuggester`), Windows DPAPI API anahtarı şifreleme ve Windows yerleşik seslendirme (kalıcı PowerShell stdin SAPI).

## Windows PC 1.0 Kısayolları

- **Global kısayol:** `Ctrl+Shift+Space` (Edge, PDF, Word vb. seç → imlecin yanında çevir; Ayarlar'dan değiştirilebilir)
- **Oturum (`Bugünkü 5 dakikan`):** `1`–`4` şık seç, `Enter` onayla/ilerle, `F1` ipucu, `Space` anlamı göster, `Esc` çık
- **Defter:** `Ctrl+F` arama kutusuna odaklan, `Esc` aramayı temizle
- **Hızlı Çeviri penceresi:** `1`–`6` Türkçe aday veya yazım önerisi seç, `Esc` veya dışarı tıklama ile kapat

## Sürüm ve Kurulumlar (GitHub Releases)

Her `main` push işleminde iki bağımsız GitHub Actions akışı çalışır:
- **Android APK:** `android-v5.1.X` (`VocaBolt-Android-5.1.X.apk`, `CN=SnapWord Debug` imzalı, eski SnapWord'den bağımsız `com.vocabolt.app` kimliğiyle kurulur)
- **Windows PC:** `pc-v1.0.X` (`VocaBolt-PC-1.0.X.msi` ve `VocaBolt-PC-1.0.X.exe`, kullanıcı bazlı kurulum, Java gerekmez, paketli `VocaBolt.exe --smoke-test` doğrulamalı)

## Sözlük & Cümle Verisi Atıfları

Gömülü çevrimdışı sözlük (`app/src/main/assets/snapword_dict.db.bin`):
- **Sözlük Verileri:** Wiktionary — [Kaikki.org](https://kaikki.org/) (Ekim 2026, [CC-BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/))
- **Çift Dilli Örnek Cümleler:** [Tatoeba Project](https://tatoeba.org/) ([CC-BY 2.0](https://creativecommons.org/licenses/by/2.0/))

## Geliştirme & Derleme

```bash
gradle :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :desktop:test
gradle :desktop:run --args="--smoke-test"
```

Tek dosyalık mimari inceleme paketi üretmek için:
```bash
python3 scripts/export_review_bundle.py --out docs/snapword_review_bundle.md
```
