# Boltfolio Tarayıcı Eklentisi (Chrome / Edge / Brave)

Web sayfalarında bir İngilizce kelimeyi fareyle seçtiğinde üzerinde küçük bir **⚡** simgesi çıkar; tıklayınca **dahili çevrimdışı sözlükten** (`dict.json.gz`, `56.623` kayıt — internetsiz ve PC uygulaması kapalıyken bile) ya da açıksa **Boltfolio PC köprüsünden** anında çeviri gösterir ve tek tıkla kaydeder.

## Kurulum

1. Chrome'da `chrome://extensions` (Edge'de `edge://extensions`) adresini aç ve sağ üstten **Geliştirici modu**nu aç.
2. **Paketi açılmış öğe yükle** düğmesine bas ve bu **`chrome-extension/`** klasörünü seç.
3. Açık sayfaları bir kez yenile.
4. *(İsteğe bağlı)* Doğrudan PC defterine kaydetmek için Boltfolio masaüstü uygulamasında **Ayarlar → Sistem ve görünüm → Tarayıcı eklentisi köprüsü** seçeneğini aç.

## Aktarım & Özellikler

- **Tek kelime ve çoklu cümle seçimi:** Tek kelimeyi anında çevirir; uzun bir cümle seçtiğinde tıklanabilir kelime çipleri açar. Bir kelimeye tıklayınca çipler tek satırlık şeride daralıp anlam hemen üstte görünür; **Cümleyi çevir** yalnızca sen basınca çevrimiçi çalışır.
- **Yalancı eş ve kök algılama:** Çekimli kelimelerin kökünü ve Türkçe yalancı eş (`trap`) uyarılarını doğrudan kartta gösterir.
- **Site bazlı kapatma:** Eklenti simgesinden geçerli siteyi devre dışı bırakabilirsin.
- **Aktarma:** Boltfolio PC kapalıysa kelimeler yerel listede tutulur, uygulama açılınca ilk kayıtta veya eklenti penceresini açınca deftere kendiliğinden aktarılır; tek tıkla **`word = meaning`** olarak kopyalayabilir veya Boltfolio uyumlu **`.vocabolt` (`type: "pack"`, `version: 1`)** dosyası olarak indirebilirsin.

## Gizlilik & Lisanslar

- Arama önce eklentinin içindeki sözlükte yapılır. Boltfolio PC açıksa kendi bilgisayarındaki `http://127.0.0.1:47831` adresiyle konuşur.
- Kelime sözlükte yoksa **İnternette ara** düğmesi çıkar; çoklu seçimde **Cümleyi çevir** düğmesi vardır. Yalnızca bunlara basarsan (veya ayarı kendin açarsan) seçtiğin metin `api.mymemory.translated.net` ve `api.dictionaryapi.dev` adreslerine gider.
- Kart kapalı gölge kökünde çizilir, açık olan site içeriğini okuyamaz.
- Kredi kartı, IBAN, TCKN, e-posta ve anahtar benzeri hassas metinler yerel olarak engellenir.
- Kelime verisi: Wiktionary / Kaikki.org (CC BY-SA 4.0). Örnek cümleler: Tatoeba (CC BY 2.0).
