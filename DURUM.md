# Boltfolio (eski adı: VocaBolt / SnapWord) — Durum Özeti

- **Sürümler:** Android **`5.3.1`** (`android-dev-v5.3.1`, yeni sürüm ikonu seçildikten sonra yayınlanacak), Windows **`1.3.0`** (`pc-v1.3.0`, `68,381,696` B), iOS **`1.3.0`** build **`4`** (yalnızca kod eşitliği; son IPA `ios-v1.2.0`: `18,435,880` B).
- **Korunan Kurallar:** Repoda `*.keystore`/`*.jks`/`*.p12`/`*.pem` yok (`app/debug.keystore` git geçmişinden silindi; imzalama yalnızca GitHub Secrets `SIGNING_*` ile yapılır), `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS`, `app/schemas/`, Room DB v5, `targetSdk = 35`, Android `CAMERA` izni yok, `app/build.gradle.kts` imzasız `assembleRelease` engeli, `upgradeUuid = "c7d4e9b2-6f1a-4b83-9c52-8e4f1a2d3b70"`.

## Güvenlik: İmza Anahtarı Rotasyonu
- `app/debug.keystore` çalışma dizininden ve tüm git geçmişinden (dallar ve etiketler dahil) tamamen temizlendi; `.gitignore` dosyasına `*.keystore`, `*.jks`, `*.p12`, `*.pem` kuralları eklendi.
- Yeni **4096-bit RSA** imza anahtarı (`alias: boltfolio`) yalnızca GitHub Actions Secrets'a (`SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`, `SIGNING_CERT_SHA256`) yüklendi; hem `release` hem `dev-release` işleri bu gizli anahtarla imzalayıp SHA-256 doğrulaması yapar.

## Bu Pakette Yapılanlar (`main` — Yayın Bekliyor)
- **Boltfolio Yeniden Markalama & Küçük Temizlikler:** Görünür uygulama adı Android/Windows/iOS/Paylaşım kartları ve `tools/i18n/strings.json` kataloğunda **Boltfolio** yapıldı; `DebugProbesKt.bin` `app/build.gradle.kts` ile çıkarıldı; `widget_compact.xml` ve `widget_word_of_day.xml` sabit yer tutucuları `@string/widget_*` ile değiştirildi; `docs/IOS_BEKLEYENLER.md` başlığı `v1.3.0 build 4` yapıldı; `InMemoryWordDao.kt` içindeki `TODO()` stub'ları temizlendi.
- **İsteğe Bağlı İndirilebilir Paket Kataloğu (`packs-catalog/`, 1.3 MB):** APK'yı büyütmeden `raw.githubusercontent.com/.../main/packs-catalog/` üzerinden Ed25519 imzalı 12 sözlük-doğrulanmış paket (`5.454` kelime: YDS, YÖKDİL Sağlık/Fen/Sosyal, LGS 8, YDT/YKS-DİL, Üni Hazırlık, TOEFL iBT, IELTS, Akademik Lisansüstü, Günlük A2–B1, İş/Teknoloji) yayınlanmaya hazırlandı (`PackCatalog.kt`).
- **FSRS-4.5 & Modül Bölünmesi:** `core/.../Fsrs.kt` (hedef tutma `0.92`, şema değişikliği olmadan `srsEase` üzerine eşlenmiş) devreye alındı; `WordAnalyticsHelper.kt` ayrıldı; Android `PacksScreen.kt`, `PackDetailView.kt` ve `PackDialogs.kt` olarak bölündü.
- **Tasarım & Çalışma Deneyimi:**
  - **Kelime Düellosu:** `"Sözlükten rastgele"` modu (`DuelDifficulty`: Kolay/Orta/Zor/Karışık) ve sade yüksek kontrastlı **VS Kazanan Kartı** (Android/Windows/iOS).
  - **RecallGate & Popup:** Amber çerçeveli şimşekli gizli kart + `AnimatedContent` açılma animasyonu ve kayıt onayında altın yaylı vurgu.
  - **Bugün, Sesli Çalışma & Paketler:** Kompakt `Canvas` ustalık halkası, `AudioStudy` 5 çubuklu ses dalgası + `THINKING` geri sayım halkası, `10 / 20 / 30 / Tümü` tur boyutu (3 platformda), günlük vs tüm paket çalışma düğmeleri, sınav ilerleme çubuğu ve öğretmen modu gerekmeden doğrudan QR paylaşım (≤400 kelime).
- **Tarayıcı Eklentisi & PC Köprüsü:** Sıfır derleme adımlı **`chrome-extension/`** (Manifest V3, seçim üzerinde ⚡ simgesi + karanlık Boltfolio popup + `.vocabolt` dışa aktarma) ve yalnızca `127.0.0.1:47831` loopback dinleyen **`DesktopBrowserBridge.kt`** (`SensitiveText` korumalı, varsayılan kapalı).

## Android Boyut & Doğrulama (Yerel `main`)
- `app-arm64-v8a-dev.apk`: **`24,478,864` B** (`~23.3 MiB`), `DebugProbesKt.bin` yok, `apksigner` `v1+v2+v3` OK, `zipalign -c -v -P 16 4` OK.
- `app-universal-dev.apk`: **`70,792,230` B** (`~67.5 MiB`).
- İmzasız `:app:assembleRelease`: imza korumasıyla beklendiği gibi durduruldu.

## Doğrulanan Testler
- `python3 tools/gen_i18n.py --check` — OK.
- `python3 tools/dict_coverage.py` — `2459/2459`, top-5000 `%95.14`.
- `node --test sunucu/worker.test.mjs` — `4/4` geçti.
- `:core:jvmTest` (`30` suite, `137` test), `:app:testDebugUnitTest` (`15` suite, `103` test), `:desktop:test` (`17` suite, `52` test) — `0` hata.
- `:app:lintDebug` — `0` hata, `98` uyarı.
- `:desktop:run --args="--smoke-test"` — `SMOKE_TEST_OK`.
- `chrome-extension/` JS/JSON söz dizimi kontrolleri — OK.

## Kalan / İsteğe Bağlı ve Ertelenen İşler
- **İkon seçimi bekliyor:** Kullanıcı 4 Boltfolio ikon konseptinden (`#1–#4`) seçim yaptıktan sonra ikon uygulanıp yeni Android geliştirme sürümü yayınlanacak.
- **Aşama 1.10 (P2):** Android/Desktop UI ekranlarındaki bazı sabit Türkçe metinlerin `tools/i18n/strings.json` kataloğuna taşınması sürüyor.
- **Gerçek cihaz testleri (denenmedi):** Telefon üzerinde R8 APK kurulumu, ML Kit indirme, QR kamera okuma ve Drive eşitleme.
- **Ertelenenler:** ML Kit Dynamic Feature Module, tam `:ui` + Room Multiplatform birleşmesi, mağaza imzalı `android-v*` / `targetSdk 36`, Windows MSIX, iOS WidgetKit/mağaza imzalaması.
