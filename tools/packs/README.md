# VocaBolt Hazır Sınav Paketleri (`tools/packs/`)

Bu klasördeki CSV dosyaları **uygulamalara gömülmez** (`app/src/main/assets/` veya `desktop/src/main/resources/` içine kopyalanmaz).
Yalnızca ayrı ve herkese açık `vocabolt-packs` GitHub deposunun Releases bölümünde yayınlanacak `.vocabolt` v1 dosyalarını ve Ed25519 imzalı `index.json` dosyasını üretmek için kullanılır.

> **Önemli:** Bu listeler proje için derlenmiş başlangıç listeleridir; **çıkmış soru değildir** ve ÖSYM tarafından hazırlanmamış veya onaylanmamıştır. Yayınlamadan önce bir İngilizce öğretmeninin gözden geçirmesi önerilir.

## 1. Ed25519 imza anahtarı üret (tek sefer, depoya commit etme)
```bash
openssl genpkey -algorithm ed25519 -out vocabolt_packs_ed25519.pem
```
Özel anahtarı güvenli iki ayrı yerde sakla.

## 2. Yayın dosyalarını üret ve imzala
```bash
python3 tools/packs/build_pack_release.py \
  --out /tmp/vocabolt-packs-release \
  --base-url https://github.com/btunahanagavur/vocabolt-packs/releases/latest/download \
  --private-key vocabolt_packs_ed25519.pem
```
Opsiyonel olarak ÖSYM takviminden doğrulanmış sınav tarihlerini `--exam-dates exam_dates.json` ile ekleyebilirsin:
```json
[
  {"exam": "yds", "label": "YDS 2027/1", "date": "2027-04-11"}
]
```

## 3. Açık anahtarı uygulamaya ekle ve Release yayınla
1. Çıktıdaki `publicKeyHex` değerini `core/src/commonMain/kotlin/com/snapword/app/data/remote/PackCatalog.kt` içindeki `CATALOG_PUBLIC_KEY_HEX` sabitine yapıştır.
2. `/tmp/vocabolt-packs-release/` içindeki `*.vocabolt`, `index.json` ve `index.json.sig` dosyalarını ayrı `btunahanagavur/vocabolt-packs` deposunda yeni bir Release olarak yükle.
