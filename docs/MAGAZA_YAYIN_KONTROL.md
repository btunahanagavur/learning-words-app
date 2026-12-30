# VocaBolt Mağaza Yayın Kontrol Listesi

## Android (Google Play)
- [ ] **İmza Anahtarı:** Üretim `.jks` dosyası ve parolası iki ayrı güvenli yerde yedeklendi; GitHub `release` environment secret'ları (`SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`, `SIGNING_CERT_SHA256`) tanımlandı.
- [ ] **`targetSdk 36` Geçişi (ayrı PR, açık kullanıcı onayıyla):** Mevcut dal `compileSdk/targetSdk = 35` olarak korunmuştur. Play Store yayını öncesi AGP, Compose BOM ve `compileSdk`/`targetSdk` birlikte 36'ya yükseltilip tüm testler yeniden koşulacak.
- [ ] **Kapalı Test:** Yeni kişisel geliştirici hesaplarında 12 test kullanıcısıyla kesintisiz 14 gün kapalı test tamamlandı.
- [ ] **Geliştirici Doğrulaması:** Play dışı APK dağıtım gereklilikleri (2027 yayılımı) kontrol edildi.
- [ ] **Veri Güvenliği Formu:** `docs/GIZLILIK_VE_KVKK.md` ile birebir uyumlu dolduruldu; çevrilen metnin üçüncü tarafa gönderildiği ve çökme kayıtlarının otomatik gönderilmediği beyan edildi.
- [ ] **Hukuki İnceleme:** `docs/GIZLILIK_VE_KVKK.md`, MyMemory/Free Dictionary ticari şartları ve 18+ yaş kararı onaylandı.

## Windows (Microsoft Store)
- [ ] **MSIX Paketleme:** Bireysel ücretsiz geliştirici hesabı üzerinden Microsoft Store'a MSIX olarak yüklenir (imzayı mağaza atar, SmartScreen uyarısı çıkmaz, güncellemeler otomatik gelir).
- [ ] **Doğrudan Dağıtım (GitHub Releases):** `pc-v*` etiketiyle ProGuard'lı tek EXE + `SHA256SUMS.txt` üretilir.
- [ ] **Masaüstü OAuth:** Google Cloud Console'da OAuth izin ekranı **"In production"** durumuna alındı ("Testing" durumunda belirteç 7 günde düşer).

## Yayın ve Geri Dönüş (Rollout)
- [ ] Kademeli yayın: **%10 → %50 → %100**.
- [ ] Veritabanı geçişinden önce otomatik güvenlik yedeği doğrulanmış durumda.
- [ ] Kötü sürüm senaryosunda geri dönüş ve `DISABLE_PROXY` / `DISABLE_MIXED` / `DISABLE_SENTENCE` acil kapatma anahtarları test edildi.
