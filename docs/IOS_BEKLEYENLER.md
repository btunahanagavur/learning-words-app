# iOS Bekleyenler (Donduruldu)

- **Durum:** iOS **v1.0.0** (`com.vocabolt.ios`) donduruldu. Kullanıcının iPhone'u yok.
- **Son doğrulanan CI çalışması:** GitHub Actions `ios.yml` run `52445153788` (`b0f3585`, `macos-15`, `full`, `22m29s`, simülatör açılış + `VocaBolt-ipa` doğrulandı).
- **Kural:**
  - Yeni iOS ekranı, sürümü veya özelliği eklenmez; mevcut iOS kodu silinmez.
  - `:core` arayüzleri büyüdüğünde yalnızca `iosMain` / `:ui` derlenebilirliğini koruyan minimal karşılık eklenir.
  - `.github/workflows/ios.yml` yalnızca `workflow_dispatch` ile elle başlatılır (iki aşamada bir `sim-only`).

## Bilinen Eksikler
1. Simülatör/cihaz dili İngilizce iken Bugün ekranında bazı sabit Türkçe metinler kalıyor (`Yapıştır ve çevir`, `Bugünlük hazır`, `Yeni`, `Bugün`, `Başlamak için yukarıdan kelime ara veya yapıştır.`, `Son 7 gün`).
2. **Aşama 1 (Güvenlik)** kapsamında yalnızca derleme uyumluluğu için `LookupSheet.kt` içine `LookupEvent.NeedsConsent` / `SentenceLookupEvent.NeedsConsent` uyarı metni eklendi; aşağıdakiler iOS dondurulduğu için **uygulanmadı**:
   - İlk açılış çevrimiçi izin penceresi (`onlineConsentAsked`).
   - `NeedsConsent` üzerinde etkileşimli "Yine de gönder / Vazgeç" düğmeleri.
   - API anahtarı son-4 maskeleme ve "Anahtarım çalındıysa" yardım ekranı.
   - Dosya içe aktarmada akış bazlı (`readAtMost`) boyut sınırı ve kısaltılan alan bildirimi.
   - `IosHttpTransport` üzerinde izinli host ve cevap boyutu sınırı doğrulaması (iOS yeniden açılınca `:core` ile eşitlenecek).
3. **Aşama 2 (Sözlük v4 & `WordForms`):** `:core` içindeki `DictionaryQueries` (indeksli `tr_index`) ve `WordForms` otomatik olarak `IosOfflineDictionary` tarafından devralındı; `iosApp/iosApp/Resources/snapword_dict.db` gitignored olduğu için bir sonraki elle `sim-only` `ios.yml` derlemesi yeni `app/src/main/assets/snapword_dict.db.bin` (v4 `2026.12.4`) dosyasını açarak kontrol edilmeli.
4. **Aşama 3 (Aktif Hatırlama, Öğrenme Karnesi, Çıkmayanlar & Türkçe Köprüleri):** `IosDatabase.kt` yalnızca derleme ve şema uyumluluğu için Room **v5** şema/migrasyon karşılığına yükseltildi (`identity_hash: 7307fe719a476eaca5e5ff464fa6ed85`); aşağıdakiler iOS dondurulduğu için **uygulanmadı**:
   - `RecallGate` aktif hatırlama akışı ("Anlamı göster", "Biliyordum / Unutmuşum", "Bunu kapat" bağlantısı ve `recallGateEnabled` / `recallGateIntroSeen` ayarları).
   - İstatistik ekranında 30 günlük `LearningReport` ("Öğrenme karnesi") kartı ve sık unutulanları çalışma düğmesi.
   - Defter ekranında "Çıkmayanlar" katlanabilir satırı, Gemini toplu tamamlama ve liste kopyalama.
   - Lookup/Defter ekranlarında `TrLink` ("Türkçedeki ... ile aynı" / yanlış arkadaş uyarısı) satırı.
   - `LookupEvent.Error` altında satır içi "Anlamını yaz" akışı ve `DailySessionController`'a `trLinkLookup` bağlantısı.
5. **Aşama 4 (Sınav Planı & İmzalı Hazır Paketler):** `IosDatabase.kt` v5 `packs` sütunları (`exam_day`, `exam_start_day`, `class_id`, `uid`), `updatePackExam`, `countPackWordsIntroducedSince` ve `IosPackDownloadTransport.kt` yalnızca derleme uyumluluğu için minimal karşılık olarak eklendi; aşağıdakiler henüz iOS ekranlarına eklenmedi:
   - Paketler ekranında `ExamPlanner` sınav tarihi seçici, günlük yük tahmini ve özet şeridi.
   - Hazır Sınav Paketleri kataloğu (`PackCatalogClient`, Ed25519 + SHA-256 doğrulamalı indirme ve ÖSYM feragat metni).
   - `IosPackDownloadTransport` için gerçek `NSURLSession` yönlendirme/boyut sınırı uygulaması.
6. **Aşama 5 (Öğretmen QR Paketleri & Çevrimdışı Sonuç Toplama):** `IosDatabase.kt` v5 `class_results` CRUD ve `deletePackCascade` karşılıkları eklendi (`QrEncoder` saf KMP olarak `commonMain`'de hazır); aşağıdakiler henüz iOS ekranlarına eklenmedi:
   - Ayarlar'da `teacherMode` ("Öğretmenim") anahtarı ve Paketler ekranında "Sınıflarım" bölümü.
   - Öğrenci "QR ile paket ekle" (`AVCaptureSession` veya `VNDetectBarcodesRequest`), `Sonucumu göster` QR diyaloğu.
   - Öğretmen "Paket QR'larını göster", `Sonuç topla`, sınıf özeti ve "Bu kelimelerden paket yap" akışları.


7. **Aşama 6 (Türkçe Karışık Yaz):** `:core` içindeki `MixedText.kt` (Kotlin/Native uyumlu `Char.isLetter()` döngüsü, `\p{L}` regex yok), `MixedWriter.kt` ve `GeminiTranslator.completeMixed` KMP/iOS derlemeye hazır olarak eklendi; iOS kullanıcı arayüzü (paylaşım / metin tamamlama ekranı ve pano eylemi) Aşama 9 sonrası iOS güncellemesine bırakıldı.
8. **Aşama 7 (İlerleme, Rozetler, Paylaşım Kartı, Widget'lar & Çeşitlilik):** `:core` içindeki `Progress.kt` (dondurmalı seri, en az 5 cevap/gün, haftalık/aylık karşılaştırma, `topField`), `Badges.kt` (`ProgressAnalytics`), `WidgetSnapshot.kt`, `ShareCardModel.kt` (`includeWords = false`), `StoryPlanner.kt`, `ClozeBuilder`/`QuestionFactory` cümle döndürme ve `GeminiTranslator` 4 örnek + 3 hikâye sorusu KMP/iOS derlemeye hazır; iOS UI (dondurmalı seri/rozetler ekranı, paylaşım kartı, WidgetKit widget'ları, hikâye tür/soru akışı) Aşama 9 sonrası iOS güncellemesine bırakıldı.
9. **Aşama 8 (Google Drive Eşitleme):** `:core` içindeki `SyncMerge.kt`, `SyncPayload.kt` (parçalı alan birleştirme, `packs.uid`, saf KMP RFC 1123 `Date` çözümleyici), `SyncEngine.kt` (saat sapması, `format > 1`, ilk eşitleme, >%30 silme ve `md5Checksum` korumaları) ve `IosDatabase.kt` (`markLatestReviewUndone` / `markReviewUndone`) KMP/iOS derlemeye hazır. `GzipCodec.ios.kt` derleme uyumlu taslak (stub) olarak eklendi; iOS OAuth (`ASWebAuthenticationSession` + PKCE), gerçek gzip (`zlib`/`Compression`) ve Drive eşitleme ekranı Aşama 9 sonrası iOS güncellemesine bırakıldı.
10. **Aşama 9 (Anahtarsız AI Aracısı, Güvenlik Belgeleri & Lisanslar):** `:core` içindeki `AiGateway.kt`, `ProxyTransport.ios.kt`, `OpenSourceLicenses.kt` ve `AllowedRemoteHosts.validateProxyUrl` KMP/iOS derlemeye hazır; iOS Ayarlar ekranındaki anahtarsız AI aracısı anahtarı, açık kaynak lisansları ve gizlilik özeti pencereleri Aşama 9 sonrası iOS güncellemesine bırakıldı.
