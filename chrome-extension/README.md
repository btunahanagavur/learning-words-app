# Boltfolio Tarayıcı Eklentisi (Chrome / Edge / Brave)

Web sayfalarında bir İngilizce kelimeyi fareyle seçtiğinde üzerinde küçük bir **⚡** simgesi çıkar; tıklayınca **dahili çevrimdışı sözlükten** (`dict.json.gz`, `56.623` kayıt — internetsiz ve PC uygulaması kapalıyken bile) ya da açıksa **Boltfolio PC köprüsünden** anında çeviri gösterir ve tek tıkla kaydeder.

## Kurulum

1. Chrome'da `chrome://extensions` (Edge'de `edge://extensions`) adresini aç ve sağ üstten **Geliştirici modu**nu aç.
2. **Paketi açılmış öğe yükle** düğmesine bas ve bu **`chrome-extension/`** klasörünü seç.
3. Açık sayfaları bir kez yenile.
4. *(İsteğe bağlı)* Doğrudan PC defterine kaydetmek için Boltfolio masaüstü uygulamasında **Ayarlar → Sistem ve görünüm → Tarayıcı eklentisi köprüsü** seçeneğini aç.

## Aktarım & Özellikler

- **Yalancı eş ve kök algılama:** Çekimli kelimelerin kökünü ve Türkçe yalancı eş (`trap`) uyarılarını doğrudan kartta gösterir.
- **Site bazlı kapatma:** Eklenti simgesinden geçerli siteyi devre dışı bırakabilirsin.
- **Aktarma:** Boltfolio PC kapalıysa kelimeler yerel listede tutulur; tek tıkla **`word = meaning`** olarak kopyalayabilir veya Boltfolio uyumlu **`.vocabolt` (`type: "pack"`, `version: 1`)** dosyası olarak indirebilirsin.

## Gizlilik & Lisanslar

- Eklenti hiçbir harici sunucuya bağlanmaz; yalnızca açıksa kendi bilgisayarındaki `http://127.0.0.1:47831` yerel adresine (Boltfolio PC) konuşur.
- Kredi kartı, IBAN, TCKN, e-posta ve anahtar benzeri hassas metinler yerel olarak engellenir.
- Kelime verisi: Wiktionary / Kaikki.org (CC BY-SA 4.0). Örnek cümleler: Tatoeba (CC BY 2.0).
