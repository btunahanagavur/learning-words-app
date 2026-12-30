# VocaBolt Anahtarsız Yapay Zekâ Aracısı (Cloudflare Workers)

Bu klasör, kendi Gemini API anahtarı olmayan kullanıcılar için günlük sınırlı `mixed` ve `sentence` isteklerini güvenli şekilde Google Gemini'ye yönlendiren Cloudflare Worker kodunu içerir.

## Güvenlik Özellikleri
- **Anahtar yalnızca sunucuda:** `GEMINI_KEY` gizli değer olarak saklanır, uygulamaya gömülmez.
- **Google RS256 doğrulama:** Gelen `Authorization: Bearer <id_token>` belirtecinin imzası, süresi (`exp`), yayınlayıcısı (`iss`) ve uygulama kimliği (`aud` / `CLIENT_IDS`) doğrulanır.
- **İzinli işler:** Yalnızca `mixed` (en fazla 400 karakter) ve `sentence` (en fazla 1000 karakter) kabul edilir; serbest istem reddedilir.
- **D1 kota koruması:** Kişi başı `DAILY_LIMIT` (429 `daily_limit`) ve genel `TOTAL_LIMIT` (503 `busy`) dolduğunda Gemini'ye hiç istek atılmaz.
- **Uzaktan kapatma:** `GET /config` (veya `/v1/config`) ile `DISABLE_PROXY`, `DISABLE_MIXED`, `DISABLE_SENTENCE` bayrakları okunur.
- **Sıfır metin/anahtar logu:** Kullanıcı metni ve API anahtarı loglanmaz. `scheduled` cron görevi 2 günden eski `usage` satırlarını siler.

## Kurulum
1. Cloudflare D1 veritabanı oluştur ve şemayı yükle:
   ```bash
   wrangler d1 create vocabolt-usage
   wrangler d1 execute vocabolt-usage --file=./sunucu/schema.sql
   ```
2. `sunucu/wrangler.toml` içindeki `database_id` ve `CLIENT_IDS` (virgülle ayrılmış Android/Windows OAuth client ID'leri) alanlarını güncelle.
3. Gemini anahtarını gizli değer olarak ekle:
   ```bash
   wrangler secret put GEMINI_KEY
   ```
4. Yayınla:
   ```bash
   wrangler deploy -c sunucu/wrangler.toml
   ```

## Türkiye Bölge Notu
Gemini API bazı çıkış bölgelerinden gelen istekleri `"location not supported"` ile reddedebilir. Yayın sonrası Türkiye'den gerçek bir istekle doğrula; gerekirse Cloudflare Worker konum/placement ayarını desteklenen bir bölgeye sabitle.

## Yerel Testler
```bash
node --test sunucu/worker.test.mjs
```
