# Boltfolio Tarayıcı Eklentisi (Chrome / Edge / Brave)

Web sayfalarında bir İngilizce kelimeyi fareyle seçtiğinde üzerinde küçük bir **⚡** simgesi çıkar; tıklayınca Boltfolio masaüstü uygulamasının çevrimdışı sözlüğünden anında çeviri gösterir ve tek tıkla deftere kaydeder.

## 3 Adımda Kurulum

1. Chrome'da `chrome://extensions` (Edge'de `edge://extensions`) adresini aç ve sağ üstten **Geliştirici modu**nu aç.
2. **Paketi açılmış öğe yükle** düğmesine bas ve bu **`chrome-extension/`** klasörünü seç.
3. Boltfolio masaüstü uygulamasında **Ayarlar → Sistem ve görünüm → Tarayıcı eklentisi köprüsü** seçeneğini aç.

## Gizlilik & Güvenlik

- Eklenti hiçbir harici sunucuya bağlanmaz; yalnızca kendi bilgisayarındaki `http://127.0.0.1:47831` yerel adresine (Boltfolio PC) konuşur.
- Kredi kartı, IBAN, TCKN, e-posta ve anahtar benzeri hassas metinler yerel olarak engellenir.
- Boltfolio PC kapalıysa kaydettiğin kelimeler eklenti içinde tutulur; eklenti simgesinden tek tıkla **`.vocabolt`** dosyası olarak indirip telefona veya bilgisayara aktarabilirsin.
