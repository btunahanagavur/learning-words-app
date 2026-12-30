# VocaBolt — Durum Özeti (Aşama 10 / Geliştirme Sürümleri)

- **Sürümler:** Android **`5.3`** (`android-dev-v5.3.0` geliştirme APK'sı), Windows **`1.3.0`** (`pc-v1.3.0`), iOS **`1.3.0`** build **`4`** (yalnızca kod güncellendi; iOS yayını yapılmadı).
- **Korunan Kurallar:** `app/debug.keystore`, `ModelCatalog`, `AllowedRemoteHosts.ALLOWED_HOSTS`, `app/schemas/`, Room DB v5, `targetSdk = 35`, Android `CAMERA` izni yok, `app/build.gradle.kts` imzasız `assembleRelease` engeli, `upgradeUuid = "c7d4e9b2-6f1a-4b83-9c52-8e4f1a2d3b70"`.

## Aşama 10'da Tamamlananlar
- **`:core` (Saf KMP + Testler):**
  - `domain/duel/WordDuel.kt`: 10 soruluk çevrimdışı Kelime Düellosu (`VBD1|...` / `VBDR1|...` FNV-1a doğrulamalı QR metni, tuzak çeldirici desteği, skor + süre karşılaştırması).
  - `domain/study/AudioStudy.kt`: `AudioStudyPlanner` ve `AudioStudyController` (İngilizce kelime → düşünme geri sayımı → Türkçe anlam → isteğe bağlı örnek döngüsü).
  - `domain/study/BestStudyHour.kt`: Son 90 gündeki yerel `ReviewRecord` kayıtlarıyla Empirical Bayes düzeltmeli "En iyi saatin" analizi (en az 20 tekrar ve bir saatte 5 kayıt eşiği).
  - `domain/study/PackExam.kt`: Herhangi bir paketten süreli deneme sınavı motoru (tuzak çeldirici ve yanlış/boş raporu).
  - `core/src/commonTest/.../Stage10FeaturesTest.kt` eklendi.
- **Windows (`:desktop`, v1.3.0):**
  - `AudioStudyDesktopScreen.kt`, `WordDuelDesktopScreen.kt`, `PackExamDesktopScreen.kt`, `DesktopSpeaker` isteğe bağlı `TR|` Türkçe ses + `speakAndWait`, `QrCodeBox` düello ön ekleri (`VBD1|`/`VBDR1|`).
  - Sistem tepsisi günlük hatırlatıcısı (`DesktopPrefsStore` + `DesktopAppState.startDailyReminderLoop`), `StatsDesktopScreen` "En iyi saatin" grafiği + tek tık hatırlatma ve `SettingsDesktopScreen` hatırlatma ayarları.
- **Android (`:app`, v5.3):**
  - `AudioStudyScreen.kt`, `WordDuelScreen.kt` (Google Code Scanner + galeri + kod yapıştırma; yeni izin yok), `PackExamDialog.kt`.
  - `Speaker.kt` (`speakAndWait` + Türkçe ses desteği), `StatsViewModel.bestHour`, `StatsScreen` "En iyi saatin" + Android 13+ bildirim izinli tek tık hatırlatma.
  - `.github/workflows/main.yml`: mevcut imzalı `release` işi korunarak `android-dev-v*` / `dev_apk` geliştirme Debug APK yayın işi eklendi.
- **iOS (`:ui` + `iosApp/`, v1.3.0 build `4` — yalnızca kod):**
  - `IosSpeaker.kt` (`tr-TR` ses + `speakAndWait`), `AudioStudySheet.kt`, `WordDuelSheet.kt`, `PackExamSheet.kt`, `StatsScreen` "En iyi saatin", `TodayScreen` ve `PacksScreen` bağlantıları eklendi.

## Nasıl Denenir (3 Adım)
1. **Bugün** ekranında **Kulaklıkla 5 dk** veya **Kelime düellosu** düğmesine dokunup kaynak (Defter/Paket) seçerek başlat.
2. **Paketler** sekmesinde en az 4 kelimeli bir paketi açıp **Sınav yap** ile süreli deneme sınavını çöz ve yanlışları deftere ekle.
3. **İstatistik** sekmesinde **En iyi saatin** kartını gör; yeterli kayıt varsa tek tıkla hatırlatmayı o saate kur.

## Kapsam Dışı / Sonraya Bırakılanlar
- **Canlı sınıf (sunuculu):** Sunucu, veli onayı ve hukuk kontrolü gerektirdiği için bilinçli olarak uygulanmadı.
- **Mağaza/imzalı yayın:** Geliştirme aşamasında `android-dev-v*` debug APK'sı ve Windows EXE kullanılıyor; imzalı `android-v*` ve iOS WidgetKit/mağaza imzalaması yayın aşamasında açılacak.
