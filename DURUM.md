# VocaBolt — Durum Özeti (Aşama 8)

- **Dal:** `stage-8-sync` (taban: `stage-7-progress-variety` / `0fb7e12`)
- **Sürümler:** Android `5.1` (`com.vocabolt.app`), Windows `1.0`, iOS `1.0` (donduruldu — `docs/IOS_BEKLEYENLER.md` güncellendi)
- **Kapsam:** Aşama 1–7 + **Aşama 8 (Google Drive `appDataFolder` eşitleme: CRDT `SyncMerge`, cihaz başına `.json.gz`, `packs.uid` eşitleme, `undone` mezar taşı, Windows PKCE loopback, Android `AuthorizationClient`, koruma kalkanları)**. `app/debug.keystore`, `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS` ve `app/schemas/` korundu; `CAMERA` izni yok.

## Aşama 8'de Yapılanlar
- **8.1–8.3 Çekirdek (`SyncMerge`, `SyncPayload`, `SyncEngine`, `GzipCodec`):** Parçalı (`content` / `personal` / `srs`) birleştirme (`isDeleted` boş `parts` korumalı), sayaçlarda `maxOf`, tekrar kayıtlarında `undone = a || b` birleşimi ve `packs.uid` üzerinden paket eşitlemesi (`$uid/$wordKey`). API anahtarı, ayarlar, `lookup_events` ve `class_results` yükten tamamen hariç tutulur. `WordRepository.undoReview`/`undoPracticeAnswer` artık kaydı silmek yerine `markLatestReviewUndone` ile `undone = 1` işaretler; silme geri alma ve yedek geri yükleme `contentAt = now` damgalayıp `deleted_words` kaydını temizler.
- **8.4 Koruma Kalkanları & Drive İstemcisi (`DriveAppDataClient`):** Yalnızca `AllowedRemoteHosts.DRIVE_SYNC_HOSTS` alan adlarına HTTPS çağrısı, ikili `.json.gz` taşıma, 20 MB sınırlı açma (zip-bomb koruması), `md5Checksum` değişmemişse indirme atlama, `Date` başlığından >5 dk saat sapması durdurması (`SyncOutcome.ClockSkew`), `format > 1` koruması (`UpdateRequired`), ilk eşitleme özeti + güvenlik yedeği ve >%30 silme onayı.
- **8.5 Windows & Android:**
  - Windows: `DesktopDriveAuth` (sistem tarayıcısı + `127.0.0.1:0` PKCE S256, `VOCABOLT_DESKTOP_OAUTH_CLIENT_ID`), DPAPI şifreli `drive_refresh.bin`, `DesktopSyncService` (açılış, oturum sonu, 2 dk debounce, 15 dk periyot, elle), Ayarlar ekranında bağlı cihazlar ve bulut verisini silme.
  - Android: `play-services-auth:21.3.0`, `AndroidDriveAuth` (`Identity.getAuthorizationClient`, yalnızca `drive.appdata`), Keystore AES-256-GCM şifreli token, `AndroidSyncManager` + `SyncWorker`, `AndroidSafetyBackup`, Ayarlar ekranında `StartIntentSenderForResult` ve onay diyalogları.

## Boyut Ölçümleri
| Çıktı | Aşama 7 | Aşama 8 |
|---|---|---|
| Sözlük (`snapword_dict.db.bin`) | `4.681.501` bayt (v4) | `4.681.501` bayt (v4, değişmedi) |
| Android Debug APK | `92.620.204` bayt (`88,33 MiB`) | **`92.620.859` bayt (`88,33 MiB`, +655 B)** |
| Android `CAMERA` izni (kaynak + birleşik manifest) | yok | **yok** |
| Windows paketli EXE | denenmedi | denenmedi (Windows CI'da ölçülecek) |

## Geçen Doğrulamalar
- `python3 tools/gen_i18n.py --check` → OK
- `python3 tools/dict_coverage.py` → `56527` kayıt, top-5k `4757/5000 (%95,14)`, CSV terimleri `2459/2459`, tüm v4 kontroller OK
- `:core:jvmTest` → **27 suite, 118 test**, 0 hata (`Stage8SyncTest`: 200.000 rastgele birleştirme + 3.000 üç cihazlı senaryo + koruma testleri; `Stage8DriveClientTest`)
- `:app:testDebugUnitTest` → **15 suite, 103 test**, 0 hata (`RoomWordStoreContractTest` yeni `markLatestReviewUndone`/`markReviewUndone` dahil)
- `:app:lintDebug` → 0 hata
- `:app:assembleDebug` → OK (`88,33 MiB`)
- `:desktop:test` → **15 suite, 49 test**, 0 hata (`SqliteWordStoreContractTest` yeni undo tombstone dahil)
- `:desktop:run --args="--smoke-test"` → `SMOKE_TEST_OK`

## Nasıl Denenir (3 Adım)
1. Google Cloud Console'da **In production** OAuth istemcilerini (Android SHA-1 + Windows Desktop `VOCABOLT_DESKTOP_OAUTH_CLIENT_ID`) tanımla ve `drive.appdata` kapsamını aç.
2. Android ve PC'de Ayarlar → **Google Drive Eşitleme** bölümünden bağlan; ilk eşitleme özeti onaylanınca yerel güvenlik yedeği alınıp birleştirme yapılır.
3. İki cihazda uçak modunda farklı not/tekrar yap, interneti açıp eşitle; not, SRS aralığı, geri alınan cevaplar ve bağlı cihaz listesi tutarlı görünür.

## Denenmeyenler
- Gerçek Google OAuth istemci kimliğiyle canlı Android/Windows `appDataFolder` girişi, uçak modunda iki fiziksel cihazda canlı eşitleme ve iOS Drive eşitleme arayüzü (Aşama 9 sonrası).
