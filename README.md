# KelimeKartı (Android)

Herhangi bir uygulamada İngilizce (veya Türkçe) bir kelime seçtiğinde anlık çeviri, telaffuz, eş/zıt anlam ve örnek cümle gösteren; aralıklı tekrar sistemi (SRS) ile kalıcı öğrenmeyi sağlayan yerel Android uygulaması.

## Özellikler
- **Anlık Seç-Çevir-Kaydet (`PROCESS_TEXT` + `SEND`):** Chrome, PDF okuyucu, WhatsApp vb. uygulamalarda kelime seçip **"Çevir & Kaydet"** dediğinde sayfadan çıkmadan açılan kartta anlamı, IPA okunuşunu, CEFR seviyesini, eş/zıt anlamlıları ve örnek cümleyi gösterir.
- **Önce Yerel Kontrol & Akıllı Geri Al:** Daha önce kaydedilmiş kelimeler internet/kota harcamadan anında açılır. "Geri Al" yeni kelimeleri siler, mevcut kelimeleri ise silmek yerine eski hâline döndürür.
- **Hızlı Gemini Çevirisi:** `gemini-2.5-flash` üzerinde düşünme modu kapalı (`thinkingBudget: 0`), API anahtarı güvenli HTTP başlığında (`x-goog-api-key`) gönderilir ve 429/5xx hatalarında otomatik yeniden dener. Türkçe seçilen kelimelerin İngilizce karşılığını da bulur.
- **Aralıklı Tekrar (SRS Flashcard):** SM-2 benzeri algoritma (`Bilemedim / Zor / İyi / Kolay`), doğru ilerleme çubuğu, `EN→TR` ve `TR→EN` ters yön modu.
- **Sesli Telaffuz (TTS):** Popup, liste, kart, quiz ve istatistiklerde Android'in yerleşik (ücretsiz ve internetsiz) İngilizce seslendirmesi; ayarlanabilir okuma hızı.
- **Quiz Modları:** `EN → TR` çoktan seçmeli, `TR → EN` çoktan seçmeli ve harf ipuçlu **Yazarak** cevap modu.
- **İstatistikler & Seri (Streak):** Gün serisi, toplam/öğrenilen kelime, doğruluk oranı, son 7 gün aktivite grafiği, en çok bakılan ve en çok zorlanılan kelimeler.
- **Ana Ekran Widget'ı:** Günün kelimesi, tek dokunuşla yenileme ve tekrar bekleyen kelime sayısı.
- **Yedekleme & Geri Yükleme:** Tam **JSON** yedek + geri yükleme (Sadece yenileri ekle / Mevcutları güncelle), **CSV** (Excel/Sheets), **Anki TSV** dışa aktarma ve panoya kopyalama.
- **Günlük Hatırlatma:** İstediğin saatte tekrar zamanı gelen kelime sayısını bildiren günlük bildirim.
- **Kelime Yönetimi:** Türkçe karakter duyarsız anlık arama, sıralama (yeni, alfabetik, en çok bakılan, tekrar zamanı, en zor), elle ekleme/düzenleme ve kaydırarak silme (geri al destekli).

## Kurulum & Güncelleme
1. GitHub'da **Actions** sekmesine gir ve **Build Android APK** işinin bitmesini bekle.
2. **Artifacts** bölümünden `KelimeKarti-APK` dosyasını indir, zip içinden `app-debug.apk` dosyasını çıkar ve telefonuna kur.
3. Uygulamayı açıp **Ayarlar** kısmına [Google AI Studio](https://aistudio.google.com/apikey) üzerinden alacağın ücretsiz Gemini API anahtarını yapıştırıp **"Bağlantıyı Test Et"** ile doğrula.

> **Önemli (tek seferlik geçiş notu):** v2 ile birlikte repoya sabit debug imza anahtarı (`app/debug.keystore`) eklendi ve `versionCode` her CI derlemesinde otomatik artıyor. Eski rastgele anahtarla imzalı sürümden ilk geçişte uygulamayı bir kez kaldırıp yeniden kurman gerekir (öncesinde kelimelerini panoya yedeklemeyi unutma). Sonraki tüm güncellemeler veri kaybetmeden doğrudan eskisinin üstüne kurulur.

## Test ve Derleme (Yerel)
```bash
gradle testDebugUnitTest assembleDebug
```
