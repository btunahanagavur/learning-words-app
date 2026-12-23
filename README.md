# KelimeKartı (Android)

Herhangi bir uygulamada İngilizce bir kelime seçtiğinde anlık çeviri + örnek cümle gösteren ve otomatik olarak yerel kelime defterine kaydeden Android uygulaması.

## Özellikler
- **Anlık Seç-Çevir-Kaydet (`PROCESS_TEXT` + `SEND`):** Chrome, PDF okuyucu, WhatsApp vb. uygulamalarda kelime seçip **"Çevir & Kaydet"** dediğinde sayfadan çıkmadan açılan kartta Türkçe anlamı ve örnek cümleyi gösterir, otomatik kaydeder.
- **Akıllı Tekrar Sayacı:** Aynı kelimeye daha sonra tekrar bakarsan üzerine yazar ve kaç kez baktığını (`2x`, `3x`) gösterir.
- **Flashcard Tekrar Modu:** Öğrenilecek kelimeleri karıştırıp kart çevirme yöntemiyle çalışabilirsin.
- **Arama, Filtreleme ve Pano Yedeği:** Tümü / Öğrenilecek / Öğrenildi filtreleri ve tek dokunuşla yedekleme.

## GitHub Actions ile APK Derleme
1. Bu klasörün içindeki tüm dosyaları yeni bir GitHub reposuna yükle (`.github/workflows/build-apk.yml` dahil).
2. GitHub'da **Actions** sekmesine gir ve **Build Android APK** işinin bitmesini bekle (~2-3 dk).
3. İş bittiğinde sayfanın altındaki **Artifacts** bölümünden `KelimeKarti-APK` dosyasını indir, zip içinden `app-debug.apk` dosyasını çıkar ve telefonuna kur.
4. Uygulamayı açıp **Ayarlar** kısmına `https://aistudio.google.com/apikey` üzerinden alacağın ücretsiz Gemini API anahtarını yapıştır.
