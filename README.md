# SnapWord v4.1

**SnapWord**, Android üzerinde herhangi bir uygulamada kelime seçip **anında çevirip kaydetmeni**, çevrimdışı sözlükten **<30 ms** yanıt almanı ve **SM-2 aralıklı tekrar (SRS)**, **Quiz** ve **AI Mini Hikâye** ile kalıcı öğrenmeni sağlayan modern bir kelime defteri uygulamasıdır.

## Öne Çıkan Özellikler (v4.1)
- **Bağımsız Uygulama:** `com.snapword.app` paket adıyla sıfırdan, modern mimariyle yazıldı.
- **Modern Android Mimarisi:** Jetpack Compose + Material 3, MVVM + `ViewModel` + `StateFlow`, **Room + FTS4** (Türkçe karakter duyarlı hızlı arama), **WorkManager** (güvenilir günlük hatırlatma), **OkHttp** (HTTP/2) ve **Kotlinx Serialization**.
- **Anlık Çevrimdışı Sözlük + İki Dilli Örnekler:** `app/src/main/assets/snapword_dict.db.bin` (`noCompress += "bin"`, gzip magic-byte kontrolü) ile **Ekim 2026 Wiktionary EN↔TR** + **Tatoeba insan çevirili EN+TR cümle çiftleri** gömülü olarak gelir.
- **Hibrit Çeviri & 2'li AI Örnekler:** Popup ve uygulama içi **Hızlı Ekle** önizlemesi önce defterden / çevrimdışı sözlükten anında açılır; internet varsa arka planda **Gemini AI** (2026 ücretsiz tier, 2 farklı bağlamda EN+TR örnek) veya API anahtarsız paralel **FreeTranslator** ile zenginleştirir.
- **WhatsApp & Instagram Desteği:**
  - **Quick Settings Tile (`SnapWord Çevir`):** Metin seçilemeyen uygulamalarda mesajı kopyala → bildirim panelinden kareye dokun (Android 13+ için Ayarlar'da tek tıkla ekleme butonu).
  - **Kelime Seçici (Word Picker):** Uzun mesajlar otomatik tıklanabilir kelime chip'lerine bölünür.
  - **Akıllı Pano Önerisi:** SnapWord'e döndüğünde panoda anlamlı bir metin varsa ana ekranda tek dokunuşluk, kapatılabilir öneri kartı çıkar (rahatsız edici arka plan bildirimi yok).
- **Uygulama İçi Önizleme & Detay Görünümü:** Hızlı Ekle'de kelime direkt kaybolmak yerine tüm anlam, IPA, örnek cümle ve seslendirme kontrolleriyle önizleme kartı açar; Defterim'de kelimelere dokununca önce **Detay Görünümü** açılır.
- **Elit Arayüz & Temalar:** Uyumlu indigo-mor palet, 3D dokunsal butonlar, animasyonlu günlük hedef halkası, 3D çevirmeli flashcard'lar, **Sistem / Açık / Koyu / AMOLED** tema desteği ve ana ekran widget'ı.
- **Güvenlik:** Gemini API anahtarı **Android Keystore (AES-256-GCM)** ile şifrelenir ve bulut yedeklemesinden hariç tutulur.

## Sözlük & Cümle Verisi Atıfları
Gömülü çevrimdışı sözlük `scripts/build_dictionary.py` betiğiyle üretilmiştir:
- **Sözlük Verileri:** Wiktionary — [Kaikki.org](https://kaikki.org/) (Ekim 2026, [CC-BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/))
- **Çift Dilli Örnek Cümleler:** [Tatoeba Project](https://tatoeba.org/) ([CC-BY 2.0](https://creativecommons.org/licenses/by/2.0/))

## Geliştirme & Derleme
```bash
gradle testDebugUnitTest lintDebug assembleDebug
```

Çevrimdışı sözlüğü yeniden üretmek için:
```bash
python3 scripts/build_dictionary.py --out app/src/main/assets/snapword_dict.db.bin
```

Tek dosyalık mimari inceleme paketi üretmek için:
```bash
python3 scripts/export_review_bundle.py --out snapword_review_bundle.md
```

Her `main` push işleminde GitHub Actions testleri, lint'i ve `CN=SnapWord Debug` imza kontrolünü çalıştırıp doğrudan indirilebilir **`SnapWord-v4.1.X.apk`** Release sürümünü yayınlar.
