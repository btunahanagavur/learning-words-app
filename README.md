# VocaBolt (Android v5.1, Windows PC v1.0 & iOS v1.0)

**VocaBolt**, okurken karşılaştığın kelimeleri Android, Windows ve iPhone/iPad'de **anında çevirip kaydetmeni**, çevrimdışı Wiktionary + Tatoeba sözlüğünden milisaniyeler içinde yanıt almanı ve **SM-2 aralıklı tekrar (SRS)** tabanlı **"Bugünkü 5 dakikan"** oturumlarıyla kalıcı öğrenmeni sağlayan açık ve gizlilik odaklı bir kelime defteridir.

## Modüller

- **`:core`** — Kotlin Multiplatform ortak motor (`jvm`, `iosArm64`, `iosSimulatorArm64`, `iosX64`): `design/DesignTokens`, `i18n/AppStrings` (TR/EN/DE), `domain/` (`WordStatus`, `FunctionWords`, `Srs`, `BackupManager` `.vocabolt` v5/v1, `PackModels`, `PackTextParser`, `WordListSplitter`, `CopiedText`, `SpellSuggester`, `domain/study/`), `data/remote/` (`HttpTransport`, `OkHttpTransport`, `IosHttpTransport`, `FreeServerCooldown`, `ModelCatalog`, `GeminiTranslator`, `FreeTranslator`), `DictionaryQueries`, `WordStore`, `PackStore`, `WordRepository`, `PackRepository`, `TranslationPipeline`, `EnrichExecutor`, `DailySessionController`, `LookupController`.
- **`:core-test`** — Çoklu platform sözleşme testleri (`WordStoreContractTest`, `PackStoreContractTest`).
- **`:app`** — Android **v5.1** (`com.vocabolt.app`), Jetpack Compose + Figtree + nötr kömür/`#FFC531`, Room v4 + FTS4, Keystore AES-256-GCM, Quick Settings karesi, ana ekran widget'ı, kelime paketleri, TR/EN/DE arayüz dili, isteğe bağlı ML Kit çeviri ve haftalık doğrulanmış SAF yedekleme.
- **`:desktop`** — Windows PC **v1.0** (`%LOCALAPPDATA%\VocaBoltData\`), Logi Options+ tarzı birleşik çerçevesiz pencere, Figtree + kömür/`#FFC531`, 200dp metin kenar çubuğu, `sqlite-jdbc` (Room v4 + FTS4 uyumlu), kelime paketleri, TR/EN/DE arayüz dili, JNA `RegisterHotKey`, güvenli pano yakalama, Windows DPAPI ve SAPI TTS.
- **`:ui` + `iosApp/`** — iOS **v1.0** (`com.vocabolt.ios`), Compose Multiplatform static `VocaBoltUi.framework`, `androidx.sqlite:sqlite-bundled` (Room v4 + FTS4 otomatik geri dönüş), uygulama paketinde salt okunur açılmış `snapword_dict.db`, Keychain API anahtarı, `NSUserDefaults`, `AVSpeechSynthesizer` (`en-US`), yerel günlük hatırlatma, `vocabolt://lookup?text=` URL şeması, `.vocabolt` dosya desteği, iPhone/iPad uyumlu yerleşim ve haftalık Dosyalar klasörü yedeği.

## Windows PC 1.0 Kısayolları

- **Global kısayol:** `Ctrl+Shift+Space` (Edge, PDF, Word vb. seç → imlecin yanında çevir; Ayarlar'dan değiştirilebilir)
- **Oturum:** `1`–`4` şık seç, `Enter` onayla/ilerle, `F1` ipucu, `Space` anlamı göster, `Esc` çık
- **Defter:** `Ctrl+F` arama kutusuna odaklan, `Ctrl+tık` çoklu seç, `Shift+tık` aralık seç, `Ctrl+A` tümünü seç, `Esc` seçimi/aramayı temizle
- **Hızlı Çeviri penceresi (`440×470`):** `1`–`6` Türkçe aday veya yazım önerisi seç, `Esc` veya dışarı tıklama ile kapat

## iPhone'a Kurma (Windows'tan — Sideloadly)

App Store veya Mac gerekmeden imzasız `.ipa` dosyasını Windows'tan kurabilirsin:

1. GitHub → **Actions** → **`ios`** workflow'unu çalıştır (varsayılan `macos-15`, gerekirse `macos-15-intel`) ve **`VocaBolt-ipa`** dosyasını indir.
2. Windows'a **Sideloadly** kur. **iTunes'un Apple sitesindeki sürümü** gerekir; Microsoft Store sürümü çalışmaz.
3. iPhone'u kabloyla bağla, `.ipa` dosyasını Sideloadly'ye sürükle, Apple hesabını gir ve başlat.
4. iPhone'da: **Ayarlar → Genel → VPN ve Aygıt Yönetimi** → hesabına güven. iOS 16 ve üstünde istenirse **Geliştirici Modu**'nu aç.

**Bilinmesi gerekenler:**
- Ücretsiz Apple hesabında uygulama **7 gün** sonra açılmaz. Sideloadly'de otomatik yenileme açılabilir.
- Aynı anda en çok **3 uygulama** kurulabilir.
- Sideloadly üçüncü taraf bir programdır ve Apple hesabı ister. Ana hesap yerine **ayrı bir Apple hesabı** kullan.
- Yenilerken **uygulamayı silme**, üstüne kur. Silinirse defter de silinir.
- Bundle kimliği (`com.vocabolt.ios`) hiç değişmemeli; değişirse yeni uygulama olarak kurulur.

**Yedekleme notu:** iOS uygulaması haftada bir `.vocabolt` yedeğini **Dosyalar → iPhone'umda → VocaBolt** klasörüne yazar. Klasör uygulamayla birlikte silindiği için Ayarlar'daki **"Yedeği başka yere kaydet"** düğmesiyle düzenli olarak iCloud/PC/USB'ye kopya al.

**Seçili metni gönderme (Apple Kısayollar):**
`VocaBolt'ta çevir` kısayolu oluştur: *Paylaşılan metni al* → *URL olarak kodla* → `vocabolt://lookup?text=[Kodlanmış Metin]` adresini aç. Ayrıca ana ekrandaki **"Yapıştır ve çevir"** düğmesi panoyu yalnızca sen bastığında okur.

## Sürüm ve Kurulumlar (GitHub Releases)

Her `main` push işleminde iki otomatik GitHub Actions akışı çalışır; iOS elle tetiklenir:
- **Android APK:** `android-v5.1.X` (`VocaBolt-Android-5.1.X.apk`, `CN=SnapWord Debug` imzalı, `com.vocabolt.app`)
- **Windows PC:** `pc-v1.0.X` (`VocaBolt-PC-1.0.X.msi` ve `VocaBolt-PC-1.0.X.exe`, kullanıcı bazlı kurulum, Java gerekmez, paketli `VocaBolt.exe --smoke-test` doğrulamalı)
- **iOS IPA:** `.github/workflows/ios.yml` (`workflow_dispatch`, imzasız `VocaBolt-ipa` + simülatör ekran görüntüsü `VocaBolt-iOS-Screenshot`)

## Sözlük & Cümle Verisi Atıfları

Gömülü çevrimdışı sözlük (`app/src/main/assets/snapword_dict.db.bin`):
- **Sözlük Verileri:** Wiktionary — [Kaikki.org](https://kaikki.org/) (Ekim 2026, [CC-BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/))
- **Çift Dilli Örnek Cümleler:** [Tatoeba Project](https://tatoeba.org/) ([CC-BY 2.0](https://creativecommons.org/licenses/by/2.0/))

## Geliştirme & Derleme

```bash
python3 tools/gen_i18n.py --check
./gradlew :core:jvmTest :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :desktop:test
./gradlew :desktop:run --args="--smoke-test"
```

Tek dosyalık mimari inceleme paketi üretmek için:
```bash
python3 scripts/export_review_bundle.py --out docs/snapword_review_bundle.md
```
