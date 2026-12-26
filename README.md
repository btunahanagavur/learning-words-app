# SnapWord v4

**SnapWord**, Android üzerinde herhangi bir uygulamada kelime seçip **anında çevirip kaydetmeni**, çevrimdışı sözlükten **<30 ms** yanıt almanı ve **SM-2 aralıklı tekrar (SRS)**, **Quiz** ve **AI Mini Hikâye** ile kalıcı öğrenmeni sağlayan modern bir kelime defteri uygulamasıdır.

## Öne Çıkan Özellikler (v4 Faz 1)
- **Bağımsız Uygulama:** `com.snapword.app` paket adıyla sıfırdan, modern mimariyle yeniden yazıldı.
- **Modern Android Mimarisi:** Jetpack Compose + Material 3, MVVM + `ViewModel` + `StateFlow`, **Room + FTS4** (Türkçe karakter duyarlı hızlı arama), **WorkManager** (güvenilir günlük hatırlatma), **OkHttp** (HTTP/2) ve **Kotlinx Serialization**.
- **Anlık Çevrimdışı Sözlük (Ekim 2026):** Uygulamaya gömülü sıkıştırılmış Wiktionary EN↔TR SQLite veritabanı (`app/src/main/assets/snapword_dict.db.gz`), kök (lemma) çözümleme ve Türkçe ters arama desteğiyle internetsiz bile anında popup ve otomatik tamamlama sunar.
- **Hibrit Çeviri & Zenginleştirme:** Popup önce defterinden / çevrimdışı sözlükten anında açılır; internet varsa arka planda **Gemini AI** (2026 ücretsiz tier: `gemini-3.5-flash-lite`, `gemini-3.6-flash`, `gemma-4-31b-it`, otomatik fallback) veya API anahtarsız **FreeTranslator** (paralel Free Dictionary API + MyMemory) ile sessizce zenginleştirir.
- **Hızlı & Manuel Kelime Ekleme:** 2 sekmeli (`Hızlı Ekle` / `Manuel Ekle`) ekleme ekranı, anlık çevrimdışı öneriler ve `"Boş alanları doldur"` desteği.
- **Elit Arayüz & Temalar:** Dokunsal 3D butonlar, animasyonlu günlük hedef halkası, 3D çevirmeli flashcard'lar, **Sistem / Açık / Koyu / AMOLED** tema desteği ve ana ekran widget'ı.
- **Güvenlik:** Gemini API anahtarı cihazda **Android Keystore (AES-256-GCM)** ile şifrelenir ve Android bulut yedeklemesinden hariç tutulur.
- **Yedekleme & Aktarım:** JSON (v1/v2/v3 uyumlu tam yedek), Anki TSV, CSV (Excel/Sheets uyumlu UTF-8 BOM) ve Düz Metin/Pano içe aktarma.

## Sözlük Verisi & Atıf
Gömülü çevrimdışı sözlük `scripts/build_dictionary.py` betiğiyle üretilmiştir:
- **Kaynak:** Wiktionary verileri — [Kaikki.org](https://kaikki.org/) (Ekim 2026 derlemesi)
- **Lisans:** [Creative Commons Attribution-ShareAlike 4.0 (CC-BY-SA 4.0)](https://creativecommons.org/licenses/by-sa/4.0/)

## Geliştirme & Derleme
Gereksinimler: JDK 17, Gradle 8.8, Android SDK (`compileSdk 35`, `minSdk 26`).

```bash
gradle testDebugUnitTest lintDebug assembleDebug
```

Çevrimdışı sözlüğü yeniden üretmek için:
```bash
python3 scripts/build_dictionary.py --out app/src/main/assets/snapword_dict.db.gz
```

APK çıktısı: `app/build/outputs/apk/debug/app-debug.apk`  
GitHub Actions her PR ve `main` push işleminde testleri, lint'i ve APK imza kontrolünü (`CN=SnapWord Debug`) çalıştırarak **`SnapWord-APK`** artifact'ini üretir.
