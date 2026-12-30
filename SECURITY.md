# Güvenlik Politikası — VocaBolt

## Güvenlik Bildirimi
Bir güvenlik açığı, gizli anahtar sızıntısı veya veri koruma sorunu fark edersen lütfen herkese açık issue açmak yerine şu adrese bildir:

- **E-posta:** `security@vocabolt.app` *(yayından önce aktif ve izlenen gerçek adresle doğrulanmalıdır)*

## Veri veya Anahtar Sızıntısı Müdahale Planı
1. **Durdur ve anahtarı yenile:** Yapay zekâ aracısını (`DISABLE_PROXY=true`) hemen kapat; sızan `GEMINI_KEY` veya diğer anahtarları iptal edip yenile.
2. **Kapsamı belirle ve kaydet:** Ne sızdı, kaç kullanıcı etkilendi, ne zaman başladı ve ne zaman fark edildi — zaman çizelgesini yazılı tut.
3. **Açığı kapat ve test ekle:** Kök nedeni düzelt, regresyon testini ekle ve CI doğrulamasından geçir.
4. **Bildirim:** Kişisel veri etkilendiyse **KVKK kapsamında öngörülen en geç 72 saat içinde** Kurul'a ve etkilenen kullanıcılara açık dille bildirim yap (süreç hukukçu ile teyit edilir).
5. **Yayın sonrası izleme:** Etkilenen bileşeni kademeli (%10 → %50 → %100) geri aç.

## Çökme Kayıtları
- Çökme kayıtları **kendiliğinden hiçbir sunucuya gönderilmez**.
- Kayıt yalnızca cihazda saklanır; kullanıcı isterse içeriğini görerek paylaşabilir veya tek dokunuşla silebilir.

## Gizli Değer ve Ağ Hijyeni
- API anahtarları Android'de Keystore AES-256-GCM, Windows'ta DPAPI ile şifreli saklanır.
- Release APK/EXE çıktıları CI aşamasında `AIza...` ve özel anahtar kalıplarına karşı otomatik taranır.
- Tüm genel ağ istekleri yalnızca `AllowedRemoteHosts` izin listesindeki HTTPS adreslere gider; hassas metinler (`SensitiveText`) onay almadan gönderilmez.
