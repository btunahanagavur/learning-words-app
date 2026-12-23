# KelimeKartı (Android)

Herhangi bir uygulamada İngilizce (veya Türkçe) bir kelime seçtiğinde anlık çeviri, telaffuz, eş/zıt anlam ve örnek cümle gösteren; aralıklı tekrar sistemi (SRS) ile kalıcı öğrenmeyi sağlayan yerel Android uygulaması.

## Özellikler
- **API Anahtarsız Çalışma (Hibrit Çeviri Motoru):** APK'yı kuran herkes hiçbir ayar yapmadan **Ücretsiz Sözlük Modu** (MyMemory + Free Dictionary API) ile hemen çeviri, IPA okunuş, tür, eş/zıt anlam ve örnek cümle alabilir. İsteğe bağlı olarak ücretsiz Gemini API anahtarı girenlerde **Yapay Zekâ Modu** açılır (deyim analizi, doğal örnek cümleler ve AI Hikâye Pratiği).
- **Güncel Gemini 2026 Modelleri & Otomatik Yedekleme:** Varsayılan olarak `gemini-3.5-flash-lite` (`thinkingLevel: "MINIMAL"`), önerilerde `gemini-3.6-flash` ve `gemma-4-31b-it`. Kota (429) veya sunucu hatasında sıradaki ücretsiz modele, hepsi dolarsa otomatik olarak Ücretsiz Sözlük'e düşer.
- **Anlık Seç-Çevir-Kaydet (`PROCESS_TEXT` + `SEND`):** Önce yerel veritabanını kontrol eder (kayıtlı kelimeler internetsiz ve anında açılır). `singleTask` ile üst üste popup açılmaz; başarısız **Yenile** denemesinde mevcut kelime ekranda kalır. Güvenli **Geri Al**, mevcut kelimeyi silmeden eski hâline döndürür.
- **Aralıklı Tekrar (SRS Flashcard):** SM-2 benzeri algoritma (`Bilemedim / Zor / İyi / Kolay`), aralık önizlemeleri, `EN→TR` / `TR→EN` yön değiştirme, **son kartı geri alma (`↶`)** ve SRS'i bozmayan **Pratik Modu**.
- **AI Mini Hikâye Pratiği:** Seçtiğin 5–7 kelimeyle seviyene (`A2–C1`) uygun kısa hikâye yazar, hedef kelimeleri vurgular, seslendirir ve Türkçe çevirisini açıp kapatmana izin verir.
- **Etiket / Klasör Sistemi:** Kelimeleri (`Genel`, `İş`, `Dizi/Film`, `YDS/IELTS`, `Yazılım`, `Günlük` veya özel etiketlerle) gruplayıp liste, Flashcard, Quiz ve Hikâye'yi etikete göre filtrele.
- **Sesli Telaffuz (TTS):** Popup, liste, kart, quiz, hikâye ve istatistiklerde Android'in yerleşik (ücretsiz ve internetsiz) İngilizce seslendirmesi; ayarlanabilir okuma hızı.
- **Quiz Modları:** `EN → TR`, `TR → EN` çoktan seçmeli ve harf ipuçlu **Yazarak** cevap modu (ekran döndürme güvenli).
- **İstatistikler & Seri (Streak):** Gün serisi, toplam/öğrenilen kelime, doğruluk oranı, son 7 gün aktivite grafiği, en çok bakılan ve en çok zorlanılan kelimeler.
- **Ana Ekran Widget'ı:** Günün kelimesi, tek dokunuşla yenileme ve doğrudan tekrar ekranını açan bekleyen kelime rozeti.
- **Yedekleme & Geri Yükleme:** Tam **JSON (v3)** yedek/geri yükleme (etiketler ve SRS dahil), **Metin / Panodan İçe Aktarma** (eski v1 yedekleri için), **CSV**, **Anki TSV** ve panoya kopyalama.
- **Koyu / Açık / Sistem Teması:** Ayarlar'dan tek dokunuşla görünüm seçimi.
- **Güvenlik & Gizlilik:** API anahtarı şifre maskeli (göster/gizle), `x-goog-api-key` başlığında gönderilir ve Android Auto Backup / cihaz aktarımından hariç tutulur.
- **Günlük Hatırlatma:** İstediğin saatte bekleyen tekrar sayısını bildiren günlük bildirim (arka planda güvenli + erken tetiklenme korumalı).
- **Kelime Yönetimi:** Türkçe karakter duyarsız anlık arama, sıralama, elle ekleme/düzenleme (döndürmede taslak korunur) ve kırmızı görsel geri bildirimli kaydırarak silme (Geri Al destekli).

## Kurulum & Güncelleme
1. GitHub'da **Actions** sekmesine gir ve **Build Android APK** işinin bitmesini bekle.
2. **Artifacts** bölümünden `KelimeKarti-APK` dosyasını indir, zip içinden `app-debug.apk` dosyasını çıkar ve telefonuna kur.
3. İstersen hiçbir anahtar girmeden doğrudan kullan; Yapay Zekâ ve Hikâye modları için **Ayarlar**'a [Google AI Studio](https://aistudio.google.com/apikey) üzerinden alacağın ücretsiz Gemini API anahtarını yapıştırıp **"Bağlantıyı Test Et"** ile doğrula.

> **Önemli Not:** Repoda sabit debug imza anahtarı (`app/debug.keystore`) bulunduğundan v2 ve v3 güncellemeleri veri kaybı olmadan doğrudan eskisinin üstüne kurulur. (API anahtarın APK'nın içinde değil, yalnızca senin telefonunda saklanır; APK'yı başkalarıyla güvenle paylaşabilirsin.)

## Test ve Derleme (Yerel)
```bash
gradle testDebugUnitTest lintDebug assembleDebug
```
