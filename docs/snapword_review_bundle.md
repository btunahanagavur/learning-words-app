# SnapWord v4.1 — Architecture & Core Source Bundle

> Bu dosya yalnızca mimari inceleme ve tavsiye almak için çekirdek kaynak kodlarını içerir.
> `app/debug.keystore`, `local.properties` ve ikili sözlük verisi (`snapword_dict.db.bin`) güvenlik ve boyut nedeniyle hariç tutulmuştur.

## Stack Summary
- **Package:** `com.snapword.app` (Android minSdk 26, compileSdk/targetSdk 35)
- **UI:** Jetpack Compose + Material 3 (4-tab NavigationBar, SYSTEM/LIGHT/DARK/AMOLED themes)
- **Persistence:** Room + FTS4 (`words`, `words_fts`, `reviews`) + Read-only offline SQLite dictionary (`Wiktionary CC-BY-SA 4.0` + `Tatoeba CC-BY 2.0`)
- **Network:** OkHttp + Kotlinx Serialization (`GeminiTranslator` 2026 free-tier models with fallback + parallel `FreeTranslator`)
- **Security:** Android Keystore AES-256-GCM (`SecretStore`) + backup exclusion rules
- **Background:** WorkManager (`DailyReminderWorker`), Quick Settings Tile (`SnapWordTileService`), Home Widget (`WordWidgetProvider`)

## Included Files
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/snapword/app/SnapWordApp.kt`
- `app/src/main/java/com/snapword/app/di/AppContainer.kt`
- `app/src/main/java/com/snapword/app/domain/Srs.kt`
- `app/src/main/java/com/snapword/app/domain/SearchFold.kt`
- `app/src/main/java/com/snapword/app/domain/WordFormat.kt`
- `app/src/main/java/com/snapword/app/domain/TextTokenizer.kt`
- `app/src/main/java/com/snapword/app/data/local/SnapWordDatabase.kt`
- `app/src/main/java/com/snapword/app/data/local/WordDao.kt`
- `app/src/main/java/com/snapword/app/data/local/OfflineDictionary.kt`
- `app/src/main/java/com/snapword/app/data/local/SecretStore.kt`
- `app/src/main/java/com/snapword/app/data/local/PrefsStore.kt`
- `app/src/main/java/com/snapword/app/data/repository/WordRepository.kt`
- `app/src/main/java/com/snapword/app/data/repository/TranslationPipeline.kt`
- `app/src/main/java/com/snapword/app/data/remote/GeminiTranslator.kt`
- `app/src/main/java/com/snapword/app/data/remote/FreeTranslator.kt`
- `app/src/main/java/com/snapword/app/ui/theme/Theme.kt`
- `app/src/main/java/com/snapword/app/ui/MainActivity.kt`
- `app/src/main/java/com/snapword/app/ui/popup/ProcessTextActivity.kt`
- `app/src/main/java/com/snapword/app/ui/popup/SnapWordTileService.kt`

## `app/build.gradle.kts`
```gradle
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.snapword.app"
    compileSdk = 35

    val runNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0

    defaultConfig {
        applicationId = "com.snapword.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 100 + runNumber
        versionName = if (runNumber > 0) "4.1.$runNumber" else "4.1"
    }

    androidResources {
        noCompress += "bin"
    }

    signingConfigs {
        val debugKeystore = file("debug.keystore")
        if (debugKeystore.exists()) {
            getByName("debug") {
                storeFile = debugKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }

        val releasePath = System.getenv("SIGNING_KEYSTORE_PATH")
        if (!releasePath.isNullOrBlank() && file(releasePath).exists()) {
            create("release") {
                storeFile = file(releasePath)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")

    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.navigation:navigation-compose:2.8.3")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.work:work-runtime-ktx:2.9.1")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
```

## `app/src/main/AndroidManifest.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <queries>
        <intent>
            <action android:name="android.intent.action.TTS_SERVICE" />
        </intent>
    </queries>

    <application
        android:name=".SnapWordApp"
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.SnapWord">

        <activity
            android:name=".ui.MainActivity"
            android:exported="true"
            android:launchMode="singleTop"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <activity
            android:name=".ui.popup.ProcessTextActivity"
            android:exported="true"
            android:label="@string/process_text_label"
            android:launchMode="singleTask"
            android:theme="@style/Theme.SnapWord.Popup"
            android:taskAffinity=""
            android:excludeFromRecents="true">
            <intent-filter>
                <action android:name="android.intent.action.PROCESS_TEXT" />
                <category android:name="android.intent.category.DEFAULT" />
                <data android:mimeType="text/plain" />
            </intent-filter>
            <intent-filter>
                <action android:name="android.intent.action.SEND" />
                <category android:name="android.intent.category.DEFAULT" />
                <data android:mimeType="text/plain" />
            </intent-filter>
        </activity>

        <receiver
            android:name=".widget.WordWidgetProvider"
            android:exported="true"
            android:label="@string/app_name">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
                <action android:name="com.snapword.app.ACTION_WIDGET_NEXT" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/word_widget_info" />
        </receiver>

        <service
            android:name=".ui.popup.SnapWordTileService"
            android:exported="true"
            android:icon="@drawable/ic_stat_snapword"
            android:label="@string/tile_label"
            android:permission="android.permission.BIND_QUICK_SETTINGS_TILE">
            <intent-filter>
                <action android:name="android.service.quicksettings.action.QS_TILE" />
            </intent-filter>
        </service>

    </application>

</manifest>
```

## `app/src/main/java/com/snapword/app/SnapWordApp.kt`
```kotlin
package com.snapword.app

import android.app.Application
import com.snapword.app.di.AppContainer
import com.snapword.app.worker.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SnapWordApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.offlineDictionary.warmUp()
        }
        val settings = container.prefs.settings.value
        if (settings.reminderEnabled) {
            ReminderScheduler.scheduleNext(this, settings.reminderHour)
        }
    }
}
```

## `app/src/main/java/com/snapword/app/di/AppContainer.kt`
```kotlin
package com.snapword.app.di

import android.content.Context
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.local.SecretStore
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val secretStore: SecretStore by lazy { SecretStore(appContext) }
    val prefs: PrefsStore by lazy { PrefsStore(appContext, secretStore) }
    val database: SnapWordDatabase by lazy { SnapWordDatabase.getInstance(appContext) }
    val offlineDictionary: OfflineDictionary by lazy { OfflineDictionary(appContext) }
    val repository: WordRepository by lazy { WordRepository(appContext, database.wordDao()) }
    val translationPipeline: TranslationPipeline by lazy {
        TranslationPipeline(repository, offlineDictionary, prefs)
    }
}
```

## `app/src/main/java/com/snapword/app/domain/Srs.kt`
```kotlin
package com.snapword.app.domain

import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Basitleştirilmiş SM-2 aralıklı tekrar algoritması.
 * Aralık (gün) [LEARNED_THRESHOLD_DAYS] değerine ulaşınca kelime "öğrenildi" sayılır.
 */
object Srs {
    const val DEFAULT_EASE = 2.5
    private const val MIN_EASE = 1.3
    const val LEARNED_THRESHOLD_DAYS = 21
    const val DAY_MS = 24L * 60 * 60 * 1000
    private const val AGAIN_DELAY_MS = 10L * 60 * 1000

    enum class Grade(val label: String) {
        AGAIN("Bilemedim"),
        HARD("Zor"),
        GOOD("İyi"),
        EASY("Kolay")
    }

    data class Result(
        val interval: Int,
        val ease: Double,
        val reps: Int,
        val dueAt: Long,
        val learned: Boolean
    )

    fun schedule(entry: WordEntry, grade: Grade, now: Long = System.currentTimeMillis()): Result {
        var ease = entry.srsEase
        var reps = entry.srsReps
        val interval: Int

        when (grade) {
            Grade.AGAIN -> {
                ease = max(MIN_EASE, ease - 0.2)
                reps = 0
                interval = 0
            }
            Grade.HARD -> {
                ease = max(MIN_EASE, ease - 0.15)
                interval = max(1, (entry.srsInterval * 1.2).roundToInt())
                reps += 1
            }
            Grade.GOOD -> {
                interval = when (reps) {
                    0 -> 1
                    1 -> 3
                    else -> max(entry.srsInterval + 1, (entry.srsInterval * ease).roundToInt())
                }
                reps += 1
            }
            Grade.EASY -> {
                interval = when (reps) {
                    0 -> 4
                    else -> max(entry.srsInterval + 2, (entry.srsInterval * ease * 1.3).roundToInt())
                }
                ease += 0.15
                reps += 1
            }
        }

        val dueAt = if (interval == 0) now + AGAIN_DELAY_MS else now + interval * DAY_MS
        return Result(
            interval = interval,
            ease = ease,
            reps = reps,
            dueAt = dueAt,
            learned = interval >= LEARNED_THRESHOLD_DAYS
        )
    }

    fun preview(entry: WordEntry, grade: Grade, now: Long = System.currentTimeMillis()): String {
        val r = schedule(entry, grade, now)
        return formatInterval(r.interval)
    }

    fun formatInterval(days: Int): String = when {
        days <= 0 -> "10 dk"
        days < 30 -> "$days gün"
        days < 365 -> "${(days / 30.0).roundToInt()} ay"
        else -> String.format(Locale.US, "%.1f yıl", days / 365.0)
    }

    fun dueLabel(entry: WordEntry, now: Long = System.currentTimeMillis()): String {
        if (entry.learned) return "Öğrenildi"
        val diff = entry.dueAt - now
        if (diff <= 0) return "Tekrar zamanı"
        val days = (diff / DAY_MS).toInt()
        return when {
            days == 0 -> "Bugün tekrar"
            days == 1 -> "Yarın tekrar"
            else -> "$days gün sonra"
        }
    }
}
```

## `app/src/main/java/com/snapword/app/domain/SearchFold.kt`
```kotlin
package com.snapword.app.domain

import java.util.Locale

object SearchFold {
    val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")

    fun normalizeKey(word: String): String = word.trim().lowercase(Locale.ROOT)

    /** Büyük/küçük harf ve Türkçe karakter farkını yok sayan arama anahtarı. */
    fun fold(raw: String): String = raw.lowercase(TR_LOCALE)
        .replace("\u0307", "")
        .replace('ı', 'i')
        .replace('ş', 's')
        .replace('ğ', 'g')
        .replace('ç', 'c')
        .replace('ö', 'o')
        .replace('ü', 'u')

    fun buildSearchNorm(
        word: String,
        turkish: String,
        note: String = "",
        tags: String = "",
        synonyms: String = ""
    ): String = fold("$word $turkish $note $tags $synonyms").replace(Regex("\\s+"), " ").trim()

    /** SQLite FTS4 MATCH sorgusuna güvenli prefix tokens üretir. */
    fun toFtsQuery(raw: String): String {
        val tokens = fold(raw)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }
            .take(8)
        return tokens.joinToString(" ") { "$it*" }
    }
}
```

## `app/src/main/java/com/snapword/app/domain/WordFormat.kt`
```kotlin
package com.snapword.app.domain

data class ExamplePair(
    val en: String,
    val tr: String = ""
)

object WordFormat {

    fun meta(e: WordEntry): String =
        listOf(e.phonetic, e.partOfSpeech).filter { it.isNotBlank() }.joinToString("  •  ")

    fun examples(e: WordEntry): List<ExamplePair> {
        val enLines = e.exampleEn.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val trLines = e.exampleTr.lines().map { it.trim() }
        if (enLines.isEmpty()) return emptyList()
        return enLines.mapIndexed { idx, en ->
            ExamplePair(en = en, tr = trLines.getOrNull(idx).orEmpty())
        }
    }

    fun extra(e: WordEntry): String {
        val parts = mutableListOf<String>()
        if (e.level.isNotBlank()) parts.add("Seviye: ${e.level}")
        if (e.synonyms.isNotBlank()) parts.add("Eş anlam: ${e.synonyms}")
        if (e.antonyms.isNotBlank()) parts.add("Zıt anlam: ${e.antonyms}")
        return parts.joinToString("\n")
    }

    fun tagList(rawTags: String): List<String> =
        rawTags.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { SearchFold.fold(it) }

    fun mergeTags(existing: String, incoming: String): String =
        (tagList(existing) + tagList(incoming))
            .distinctBy { SearchFold.fold(it) }
            .joinToString(", ")

    fun mergeWordFields(base: WordEntry, enrichment: WordEntry, preferEnrichment: Boolean = true): WordEntry {
        fun pick(primary: String, secondary: String) = primary.trim().ifEmpty { secondary.trim() }
        return if (preferEnrichment) {
            base.copy(
                word = pick(enrichment.word, base.word),
                phonetic = pick(enrichment.phonetic, base.phonetic),
                partOfSpeech = pick(enrichment.partOfSpeech, base.partOfSpeech),
                turkish = pick(enrichment.turkish, base.turkish),
                exampleEn = pick(enrichment.exampleEn, base.exampleEn),
                exampleTr = pick(enrichment.exampleTr, base.exampleTr),
                synonyms = pick(enrichment.synonyms, base.synonyms),
                antonyms = pick(enrichment.antonyms, base.antonyms),
                level = pick(enrichment.level, base.level),
                tags = mergeTags(base.tags, enrichment.tags)
            )
        } else {
            base.copy(
                word = pick(base.word, enrichment.word),
                phonetic = pick(base.phonetic, enrichment.phonetic),
                partOfSpeech = pick(base.partOfSpeech, enrichment.partOfSpeech),
                turkish = pick(base.turkish, enrichment.turkish),
                exampleEn = pick(base.exampleEn, enrichment.exampleEn),
                exampleTr = pick(base.exampleTr, enrichment.exampleTr),
                synonyms = pick(base.synonyms, enrichment.synonyms),
                antonyms = pick(base.antonyms, enrichment.antonyms),
                level = pick(base.level, enrichment.level),
                tags = mergeTags(base.tags, enrichment.tags)
            )
        }
    }
}
```

## `app/src/main/java/com/snapword/app/domain/TextTokenizer.kt`
```kotlin
package com.snapword.app.domain

/**
 * WhatsApp/Instagram mesajı veya pano metninden seçilebilir kelimeleri ayıklar
 * ve pano içeriğinin çeviri önerisine uygun olup olmadığını denetler.
 */
object TextTokenizer {
    private val URL_REGEX = Regex("(https?://|www\\.)\\S+", RegexOption.IGNORE_CASE)
    private val EMAIL_REGEX = Regex("^[\\w.+-]+@[\\w.-]+\\.[a-z]{2,}$", RegexOption.IGNORE_CASE)
    private val MANY_DIGITS_REGEX = Regex("\\d{5,}")
    private val WORD_TOKEN_REGEX = Regex("[A-Za-zçğıöşüÇĞİÖŞÜ]+(?:'[A-Za-z]+)?")

    fun normalize(raw: String): String =
        raw.replace(Regex("\\s+"), " ").trim()

    fun shouldOfferWordPicker(raw: String): Boolean {
        val tokens = extractPickableWords(raw)
        return tokens.size >= 3
    }

    fun extractPickableWords(raw: String, maxCount: Int = 28): List<String> {
        val clean = normalize(raw)
        if (clean.isEmpty()) return emptyList()
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        for (match in WORD_TOKEN_REGEX.findAll(clean)) {
            val tok = match.value.trim('\'')
            if (tok.length < 2) continue
            val key = SearchFold.fold(tok)
            if (seen.add(key)) {
                result.add(tok)
                if (result.size >= maxCount) break
            }
        }
        return result
    }

    fun isUsefulClipboardText(raw: String?): Boolean {
        val clean = normalize(raw.orEmpty())
        if (clean.length < 2 || clean.length > 240) return false
        if (URL_REGEX.containsMatchIn(clean)) return false
        if (EMAIL_REGEX.matches(clean)) return false
        if (MANY_DIGITS_REGEX.containsMatchIn(clean)) return false
        return clean.any { it.isLetter() }
    }

    fun preview(raw: String, maxLen: Int = 44): String {
        val clean = normalize(raw)
        return if (clean.length <= maxLen) clean else clean.take(maxLen - 1).trimEnd() + "…"
    }
}
```

## `app/src/main/java/com/snapword/app/data/local/SnapWordDatabase.kt`
```kotlin
package com.snapword.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WordEntity::class, WordFtsEntity::class, ReviewLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SnapWordDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao

    companion object {
        private const val DB_NAME = "snapword.db"

        @Volatile
        private var instance: SnapWordDatabase? = null

        fun getInstance(context: Context): SnapWordDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SnapWordDatabase::class.java,
                    DB_NAME
                ).build().also { instance = it }
            }
    }
}
```

## `app/src/main/java/com/snapword/app/data/local/WordDao.kt`
```kotlin
package com.snapword.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Query("SELECT * FROM words ORDER BY updated_at DESC")
    fun observeAllWords(): Flow<List<WordEntity>>

    @Query(
        """
        SELECT words.* FROM words
        JOIN words_fts ON words.id = words_fts.rowid
        WHERE words_fts MATCH :ftsQuery
        ORDER BY words.updated_at DESC
        """
    )
    fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntity>>

    @Query("SELECT * FROM reviews ORDER BY reviewed_at DESC")
    fun observeAllReviews(): Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM words WHERE word_lower = :wordLower LIMIT 1")
    suspend fun findByWordLower(wordLower: String): WordEntity?

    @Query("SELECT * FROM words WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WordEntity?

    @Query("SELECT * FROM words ORDER BY updated_at DESC")
    suspend fun getAllWordsOnce(): List<WordEntity>

    @Query("SELECT * FROM words WHERE learned = 0 AND due_at <= :now ORDER BY due_at ASC")
    suspend fun getDueWordsOnce(now: Long): List<WordEntity>

    @Query("SELECT COUNT(*) FROM words WHERE learned = 0 AND due_at <= :now")
    suspend fun getDueCountOnce(now: Long): Int

    @Query("SELECT * FROM words WHERE id != :excludeId ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomWordExcluding(excludeId: Long): WordEntity?

    @Query("SELECT * FROM words ORDER BY RANDOM() LIMIT 1")
    suspend fun getAnyRandomWord(): WordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWord(entity: WordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRestore(entity: WordEntity): Long

    @Update
    suspend fun updateWord(entity: WordEntity)

    @Query("DELETE FROM words WHERE id = :id")
    suspend fun deleteWordById(id: Long)

    @Insert
    suspend fun insertReview(review: ReviewLogEntity): Long

    @Query(
        """
        DELETE FROM reviews WHERE id = (
            SELECT id FROM reviews WHERE word_id = :wordId ORDER BY reviewed_at DESC, id DESC LIMIT 1
        )
        """
    )
    suspend fun deleteLatestReviewForWord(wordId: Long)

    @Query("UPDATE words SET correct_count = correct_count + 1 WHERE id = :wordId")
    suspend fun incrementCorrect(wordId: Long)

    @Query("UPDATE words SET wrong_count = wrong_count + 1 WHERE id = :wordId")
    suspend fun incrementWrong(wordId: Long)
}
```

## `app/src/main/java/com/snapword/app/data/local/OfflineDictionary.kt`
```kotlin
package com.snapword.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.util.Locale
import java.util.zip.GZIPInputStream

data class DictHit(
    val word: String,
    val ipa: String = "",
    val pos: String = "",
    val turkish: String,
    val exampleEn: String = "",
    val exampleTr: String = "",
    val synonyms: String = "",
    val antonyms: String = "",
    val matchedFromLemma: String? = null
) {
    fun toWordEntry(): WordEntry = WordEntry(
        word = word,
        phonetic = ipa,
        partOfSpeech = pos,
        turkish = turkish,
        exampleEn = exampleEn,
        exampleTr = exampleTr,
        synonyms = synonyms,
        antonyms = antonyms
    )
}

data class DictMeta(
    val version: String = "—",
    val entryCount: Int = 0,
    val lemmaCount: Int = 0,
    val trIndexCount: Int = 0,
    val exampleCount: Int = 0,
    val bilingualExampleCount: Int = 0,
    val source: String = "Wiktionary (CC-BY-SA 4.0) & Tatoeba (CC-BY 2.0)",
    val error: String? = null
)

/**
 * Ekim 2026 Kaikki.org Wiktionary + Tatoeba çevrimdışı SQLite sözlüğünü (.db.bin)
 * tek sefer atomik olarak noBackupFilesDir'e açar ve salt-okunur <5 ms sorgular sunar.
 * Gzip magic-byte (0x1f 0x8b) kontrolü sayesinde hem sıkıştırılmış hem ham SQLite'ı güvenle okur.
 */
class OfflineDictionary(context: Context) {

    private val appContext = context.applicationContext
    private val openMutex = Mutex()

    @Volatile
    private var db: SQLiteDatabase? = null

    @Volatile
    private var lastError: String? = null

    suspend fun warmUp() {
        withContext(Dispatchers.IO) { ensureDb() }
    }

    suspend fun getMeta(): DictMeta = withContext(Dispatchers.IO) {
        val database = ensureDb()
        if (database == null) {
            return@withContext DictMeta(error = lastError ?: "Sözlük dosyası açılamadı.")
        }
        val map = mutableMapOf<String, String>()
        runCatching {
            database.rawQuery("SELECT k, v FROM meta", null).use { c ->
                while (c.moveToNext()) map[c.getString(0)] = c.getString(1)
            }
        }
        DictMeta(
            version = map["version"] ?: "2026.10.2",
            entryCount = map["entry_count"]?.toIntOrNull() ?: 0,
            lemmaCount = map["lemma_count"]?.toIntOrNull() ?: 0,
            trIndexCount = map["tr_index_count"]?.toIntOrNull() ?: 0,
            exampleCount = map["example_count"]?.toIntOrNull() ?: 0,
            bilingualExampleCount = map["bilingual_example_count"]?.toIntOrNull() ?: 0,
            source = map["source"] ?: "Wiktionary (Kaikki.org, CC-BY-SA 4.0) & Tatoeba (CC-BY 2.0)"
        )
    }

    suspend fun lookup(rawQuery: String): DictHit? = withContext(Dispatchers.IO) {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) return@withContext null
        val database = ensureDb() ?: return@withContext null
        val lower = clean.lowercase(Locale.ROOT)

        queryEntry(database, lower)?.let { return@withContext it }

        queryLemma(database, lower)?.let { base ->
            queryEntry(database, base)?.let { return@withContext it.copy(matchedFromLemma = lower) }
        }

        for (stem in candidateStems(lower)) {
            queryEntry(database, stem)?.let { return@withContext it.copy(matchedFromLemma = lower) }
        }

        val trFold = SearchFold.fold(clean)
        queryTrIndex(database, trFold)?.let { enKey ->
            queryEntry(database, enKey)?.let { return@withContext it }
        }

        null
    }

    suspend fun autocomplete(rawPrefix: String, limit: Int = 6): List<DictHit> = withContext(Dispatchers.IO) {
        val clean = rawPrefix.trim()
        if (clean.length < 2) return@withContext emptyList()
        val database = ensureDb() ?: return@withContext emptyList()
        val lower = clean.lowercase(Locale.ROOT)
        val out = LinkedHashMap<String, DictHit>()

        val upper = nextPrefixBound(lower)
        if (upper != null) {
            runCatching {
                database.rawQuery(
                    """
                    SELECT word_lower, word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms
                    FROM entries
                    WHERE word_lower >= ? AND word_lower < ?
                    ORDER BY LENGTH(word_lower) ASC, word_lower ASC
                    LIMIT ?
                    """.trimIndent(),
                    arrayOf(lower, upper, limit.toString())
                ).use { c ->
                    while (c.moveToNext()) {
                        out[c.getString(0)] = c.toDictHit(1)
                    }
                }
            }
        }

        if (out.size < 2 || clean.any { it in "çğıöşüÇĞİÖŞÜ" }) {
            val trFold = SearchFold.fold(clean)
            val trUpper = nextPrefixBound(trFold)
            if (trUpper != null) {
                runCatching {
                    database.rawQuery(
                        """
                        SELECT e.word_lower, e.word, e.ipa, e.pos, e.turkish, e.example_en, e.example_tr, e.synonyms, e.antonyms
                        FROM tr_index t
                        JOIN entries e ON t.word_lower = e.word_lower
                        WHERE t.tr_fold >= ? AND t.tr_fold < ?
                        ORDER BY LENGTH(t.tr_fold) ASC
                        LIMIT ?
                        """.trimIndent(),
                        arrayOf(trFold, trUpper, limit.toString())
                    ).use { c ->
                        while (c.moveToNext() && out.size < limit) {
                            val key = c.getString(0)
                            if (!out.containsKey(key)) out[key] = c.toDictHit(1)
                        }
                    }
                }
            }
        }

        out.values.toList()
    }

    private suspend fun ensureDb(): SQLiteDatabase? {
        db?.let { if (it.isOpen) return it }
        return openMutex.withLock {
            db?.let { if (it.isOpen) return@withLock it }
            runCatching {
                val targetDir = appContext.noBackupFilesDir
                val targetFile = File(targetDir, DB_FILE_NAME)
                if (!targetFile.exists() || targetFile.length() < 10_000L) {
                    targetDir.listFiles { f -> f.name.startsWith("snapword_dict_") && f.name != DB_FILE_NAME }
                        ?.forEach { it.delete() }
                    val tmpFile = File(targetDir, "$DB_FILE_NAME.tmp")
                    BufferedInputStream(appContext.assets.open(ASSET_NAME), 32 * 1024).use { bis ->
                        bis.mark(4)
                        val b0 = bis.read()
                        val b1 = bis.read()
                        bis.reset()
                        val isGzip = (b0 == 0x1F && b1 == 0x8B)
                        val source = if (isGzip) GZIPInputStream(bis) else bis
                        source.use { input ->
                            tmpFile.outputStream().use { out ->
                                input.copyTo(out, bufferSize = 32 * 1024)
                            }
                        }
                    }
                    if (!tmpFile.renameTo(targetFile)) {
                        tmpFile.copyTo(targetFile, overwrite = true)
                        tmpFile.delete()
                    }
                }
                SQLiteDatabase.openDatabase(
                    targetFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
                ).also {
                    db = it
                    lastError = null
                }
            }.onFailure { err ->
                lastError = err.localizedMessage ?: "Sözlük yüklenemedi."
            }.getOrNull()
        }
    }

    private fun queryEntry(database: SQLiteDatabase, wordLower: String): DictHit? =
        runCatching {
            database.rawQuery(
                """
                SELECT word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms
                FROM entries WHERE word_lower = ? LIMIT 1
                """.trimIndent(),
                arrayOf(wordLower)
            ).use { c -> if (c.moveToFirst()) c.toDictHit(0) else null }
        }.getOrNull()

    private fun queryLemma(database: SQLiteDatabase, formLower: String): String? =
        runCatching {
            database.rawQuery(
                "SELECT lemma_lower FROM lemmas WHERE form_lower = ? LIMIT 1",
                arrayOf(formLower)
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull()

    private fun queryTrIndex(database: SQLiteDatabase, trFold: String): String? =
        runCatching {
            database.rawQuery(
                "SELECT word_lower FROM tr_index WHERE tr_fold = ? LIMIT 1",
                arrayOf(trFold)
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull()

    private fun android.database.Cursor.toDictHit(offset: Int): DictHit = DictHit(
        word = getString(offset),
        ipa = getString(offset + 1),
        pos = getString(offset + 2),
        turkish = getString(offset + 3),
        exampleEn = getString(offset + 4),
        exampleTr = getString(offset + 5),
        synonyms = getString(offset + 6),
        antonyms = getString(offset + 7)
    )

    private fun nextPrefixBound(prefix: String): String? {
        if (prefix.isEmpty()) return null
        val chars = prefix.toCharArray()
        for (i in chars.indices.reversed()) {
            if (chars[i] < Char.MAX_VALUE) {
                chars[i] = (chars[i].code + 1).toChar()
                return String(chars, 0, i + 1)
            }
        }
        return null
    }

    private fun candidateStems(lower: String): List<String> {
        if (lower.contains(' ') || lower.length < 4) return emptyList()
        val stems = LinkedHashSet<String>()
        if (lower.endsWith("ies") && lower.length > 4) stems.add(lower.dropLast(3) + "y")
        if (lower.endsWith("es") && lower.length > 4) stems.add(lower.dropLast(2))
        if (lower.endsWith("s") && !lower.endsWith("ss")) stems.add(lower.dropLast(1))
        if (lower.endsWith("ied") && lower.length > 4) stems.add(lower.dropLast(3) + "y")
        if (lower.endsWith("ed") && lower.length > 4) {
            val base = lower.dropLast(2)
            stems.add(base)
            stems.add(base + "e")
            if (base.length >= 3 && base.last() == base[base.length - 2]) stems.add(base.dropLast(1))
        }
        if (lower.endsWith("ing") && lower.length > 5) {
            val base = lower.dropLast(3)
            stems.add(base)
            stems.add(base + "e")
            if (base.length >= 3 && base.last() == base[base.length - 2]) stems.add(base.dropLast(1))
        }
        if (lower.endsWith("er") && lower.length > 4) stems.add(lower.dropLast(2))
        if (lower.endsWith("est") && lower.length > 5) stems.add(lower.dropLast(3))
        if (lower.endsWith("ly") && lower.length > 4) stems.add(lower.dropLast(2))
        return stems.toList()
    }

    companion object {
        private const val ASSET_NAME = "snapword_dict.db.bin"
        private const val DB_FILE_NAME = "snapword_dict_2026_10_v2.db"
    }
}
```

## `app/src/main/java/com/snapword/app/data/local/SecretStore.kt`
```kotlin
package com.snapword.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Gemini API anahtarını Android Keystore AES-256-GCM ile şifreleyerek saklar.
 * Deprecate edilmiş alpha security-crypto kütüphanesine ihtiyaç duymaz.
 */
class SecretStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getApiKey(): String {
        val raw = prefs.getString(KEY_API_ENCRYPTED, null)
        if (!raw.isNullOrBlank()) {
            val decrypted = runCatching { decrypt(raw) }.getOrNull()
            if (decrypted != null) return decrypted.trim()
        }
        return prefs.getString(KEY_API_FALLBACK, "")?.trim().orEmpty()
    }

    fun setApiKey(apiKey: String) {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            prefs.edit()
                .remove(KEY_API_ENCRYPTED)
                .remove(KEY_API_FALLBACK)
                .apply()
            return
        }
        val encrypted = runCatching { encrypt(clean) }.getOrNull()
        if (encrypted != null) {
            prefs.edit()
                .putString(KEY_API_ENCRYPTED, encrypted)
                .remove(KEY_API_FALLBACK)
                .apply()
        } else {
            // Keystore bozuk olan çok nadir cihazlarda çökme yerine private prefs'e yaz
            prefs.edit()
                .putString(KEY_API_FALLBACK, clean)
                .remove(KEY_API_ENCRYPTED)
                .apply()
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val packed = ByteArray(1 + iv.size + ciphertext.size)
        packed[0] = iv.size.toByte()
        System.arraycopy(iv, 0, packed, 1, iv.size)
        System.arraycopy(ciphertext, 0, packed, 1 + iv.size, ciphertext.size)
        return Base64.encodeToString(packed, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val packed = Base64.decode(encoded, Base64.NO_WRAP)
        val ivLen = packed[0].toInt() and 0xFF
        val iv = packed.copyOfRange(1, 1 + ivLen)
        val ciphertext = packed.copyOfRange(1 + ivLen, packed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    companion object {
        const val PREFS_NAME = "snapword_secrets"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "snapword_gemini_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_API_ENCRYPTED = "gemini_api_key_enc"
        private const val KEY_API_FALLBACK = "gemini_api_key_fb"
    }
}
```

## `app/src/main/java/com/snapword/app/data/local/PrefsStore.kt`
```kotlin
package com.snapword.app.data.local

import android.content.Context
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val hasApiKey: Boolean = false,
    val model: String = PrefsStore.DEFAULT_MODEL,
    val autoSave: Boolean = true,
    val autoSpeak: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val sortMode: SortMode = SortMode.RECENT,
    val flashReverse: Boolean = false,
    val speechRate: Float = 0.9f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dailyGoal: Int = 10,
    val freeBannerDismissed: Boolean = false
)

class PrefsStore(
    context: Context,
    private val secretStore: SecretStore
) {
    private val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val rawModel = sp.getString(KEY_MODEL, DEFAULT_MODEL)?.trim().orEmpty()
        val model = if (rawModel.isEmpty() || rawModel in DEPRECATED_MODELS) {
            sp.edit().putString(KEY_MODEL, DEFAULT_MODEL).apply()
            DEFAULT_MODEL
        } else rawModel

        val sortMode = runCatching {
            SortMode.valueOf(sp.getString(KEY_SORT, SortMode.RECENT.name) ?: SortMode.RECENT.name)
        }.getOrDefault(SortMode.RECENT)

        val themeMode = runCatching {
            ThemeMode.valueOf(sp.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        return AppSettings(
            hasApiKey = secretStore.getApiKey().isNotBlank(),
            model = model,
            autoSave = sp.getBoolean(KEY_AUTO_SAVE, true),
            autoSpeak = sp.getBoolean(KEY_AUTO_SPEAK, false),
            reminderEnabled = sp.getBoolean(KEY_REMINDER_ENABLED, false),
            reminderHour = sp.getInt(KEY_REMINDER_HOUR, 20).coerceIn(0, 23),
            sortMode = sortMode,
            flashReverse = sp.getBoolean(KEY_FLASH_REVERSE, false),
            speechRate = sp.getFloat(KEY_SPEECH_RATE, 0.9f).coerceIn(0.6f, 1.4f),
            themeMode = themeMode,
            dailyGoal = sp.getInt(KEY_DAILY_GOAL, 10).coerceIn(5, 50),
            freeBannerDismissed = sp.getBoolean(KEY_FREE_BANNER_DISMISSED, false)
        )
    }

    private fun refresh() {
        _settings.value = loadSettings()
    }

    fun getApiKey(): String = secretStore.getApiKey()

    fun setApiKey(key: String) {
        secretStore.setApiKey(key)
        refresh()
    }

    fun getModel(): String = _settings.value.model
    fun setModel(model: String) {
        sp.edit().putString(KEY_MODEL, model.trim().ifEmpty { DEFAULT_MODEL }).apply()
        refresh()
    }

    fun setAutoSave(v: Boolean) {
        sp.edit().putBoolean(KEY_AUTO_SAVE, v).apply()
        refresh()
    }

    fun setAutoSpeak(v: Boolean) {
        sp.edit().putBoolean(KEY_AUTO_SPEAK, v).apply()
        refresh()
    }

    fun setReminderEnabled(v: Boolean) {
        sp.edit().putBoolean(KEY_REMINDER_ENABLED, v).apply()
        refresh()
    }

    fun setReminderHour(hour: Int) {
        sp.edit().putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23)).apply()
        refresh()
    }

    fun setSortMode(mode: SortMode) {
        sp.edit().putString(KEY_SORT, mode.name).apply()
        refresh()
    }

    fun setFlashReverse(v: Boolean) {
        sp.edit().putBoolean(KEY_FLASH_REVERSE, v).apply()
        refresh()
    }

    fun setSpeechRate(rate: Float) {
        sp.edit().putFloat(KEY_SPEECH_RATE, rate.coerceIn(0.6f, 1.4f)).apply()
        refresh()
    }

    fun setThemeMode(mode: ThemeMode) {
        sp.edit().putString(KEY_THEME_MODE, mode.name).apply()
        refresh()
    }

    fun setDailyGoal(goal: Int) {
        sp.edit().putInt(KEY_DAILY_GOAL, goal.coerceIn(5, 50)).apply()
        refresh()
    }

    fun setFreeBannerDismissed(v: Boolean) {
        sp.edit().putBoolean(KEY_FREE_BANNER_DISMISSED, v).apply()
        refresh()
    }

    companion object {
        const val PREF_NAME = "snapword_prefs"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_AUTO_SAVE = "auto_save"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_SORT = "sort_mode"
        private const val KEY_FLASH_REVERSE = "flash_reverse"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DAILY_GOAL = "daily_goal"
        private const val KEY_FREE_BANNER_DISMISSED = "free_banner_dismissed"

        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
        val SUGGESTED_MODELS = listOf("gemini-3.5-flash-lite", "gemini-3.6-flash", "gemma-4-31b-it")
        val FALLBACK_MODELS = listOf("gemini-3.5-flash-lite", "gemma-4-31b-it", "gemini-3.6-flash")

        private val DEPRECATED_MODELS = setOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite",
            "gemini-3.5-flash"
        )
    }
}
```

## `app/src/main/java/com/snapword/app/data/repository/WordRepository.kt`
```kotlin
package com.snapword.app.data.repository

import android.content.Context
import com.snapword.app.data.local.ReviewLogEntity
import com.snapword.app.data.local.WordDao
import com.snapword.app.data.local.toEntity
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.DayActivity
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.ImportStats
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.Srs
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.widget.WordWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class WordRepository(
    context: Context,
    private val dao: WordDao
) {
    private val appContext = context.applicationContext

    fun observeAllWords(): Flow<List<WordEntry>> =
        dao.observeAllWords().map { list -> list.map { it.toDomain() } }

    fun observeWords(
        query: String,
        filter: FilterMode,
        tag: String?,
        sort: SortMode
    ): Flow<List<WordEntry>> {
        val trimmed = query.trim()
        val ftsQuery = if (trimmed.isNotEmpty()) SearchFold.toFtsQuery(trimmed) else ""
        val sourceFlow = if (ftsQuery.isNotEmpty()) {
            dao.observeFtsSearch(ftsQuery).map { it.map { e -> e.toDomain() } }
        } else {
            dao.observeAllWords().map { it.map { e -> e.toDomain() } }
        }

        val foldQuery = SearchFold.fold(trimmed)
        val foldTag = tag?.takeIf { it.isNotBlank() }?.let { SearchFold.fold(it) }

        return sourceFlow.map { list ->
            val now = System.currentTimeMillis()
            val filtered = list.filter { w ->
                val matchesQuery = trimmed.isEmpty() || ftsQuery.isNotEmpty() ||
                    SearchFold.buildSearchNorm(w.word, w.turkish, w.note, w.tags, w.synonyms)
                        .contains(foldQuery)
                val matchesFilter = when (filter) {
                    FilterMode.ALL -> true
                    FilterMode.DUE -> !w.learned && w.dueAt <= now
                    FilterMode.LEARNING -> !w.learned
                    FilterMode.LEARNED -> w.learned
                }
                val matchesTag = foldTag == null ||
                    w.tagList().any { SearchFold.fold(it) == foldTag }
                matchesQuery && matchesFilter && matchesTag
            }

            when (sort) {
                SortMode.RECENT -> filtered.sortedByDescending { it.updatedAt }
                SortMode.ALPHABETIC -> filtered.sortedBy { it.word.lowercase() }
                SortMode.MOST_LOOKED -> filtered.sortedWith(
                    compareByDescending<WordEntry> { it.lookupCount }.thenByDescending { it.updatedAt }
                )
                SortMode.DUE_SOON -> filtered.sortedWith(
                    compareBy<WordEntry> { it.learned }.thenBy { it.dueAt }
                )
                SortMode.HARDEST -> filtered.sortedWith(
                    compareByDescending<WordEntry> { it.wrongCount }.thenByDescending { it.lookupCount }
                )
            }
        }.flowOn(Dispatchers.Default)
    }

    fun observeDashboardStats(dailyGoal: Int): Flow<DashboardStats> =
        combine(dao.observeAllWords(), dao.observeAllReviews()) { wordEntities, reviews ->
            val words = wordEntities.map { it.toDomain() }
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)

            val countsByDay = mutableMapOf<LocalDate, Int>()
            val activeDays = HashSet<LocalDate>()
            var correctReviews = 0
            for (r in reviews) {
                val day = Instant.ofEpochMilli(r.reviewedAt).atZone(zone).toLocalDate()
                countsByDay[day] = (countsByDay[day] ?: 0) + 1
                activeDays.add(day)
                if (r.correct) correctReviews++
            }
            for (w in words) {
                activeDays.add(Instant.ofEpochMilli(w.createdAt).atZone(zone).toLocalDate())
            }

            var streakDay = today
            if (!activeDays.contains(streakDay)) streakDay = streakDay.minusDays(1)
            var streak = 0
            while (activeDays.contains(streakDay)) {
                streak++
                streakDay = streakDay.minusDays(1)
            }

            val start7 = today.minusDays(6)
            val last7 = (0 until 7).map { offset ->
                val d = start7.plusDays(offset.toLong())
                DayActivity(d, countsByDay[d] ?: 0)
            }

            val allTags = words.flatMap { it.tagList() }
                .distinctBy { SearchFold.fold(it) }
                .sortedBy { SearchFold.fold(it) }

            DashboardStats(
                total = words.size,
                learned = words.count { it.learned },
                due = words.count { !it.learned && it.dueAt <= now },
                streak = streak,
                todayCount = countsByDay[today] ?: 0,
                dailyGoal = dailyGoal,
                totalReviews = reviews.size,
                correctReviews = correctReviews,
                last7Days = last7,
                mostLooked = words.sortedWith(
                    compareByDescending<WordEntry> { it.lookupCount }.thenByDescending { it.updatedAt }
                ).take(5),
                hardest = words.filter { it.wrongCount > 0 }
                    .sortedWith(compareByDescending<WordEntry> { it.wrongCount }.thenBy { it.correctCount })
                    .take(5),
                allTags = allTags
            )
        }.flowOn(Dispatchers.Default)

    suspend fun findByWord(word: String): WordEntry? =
        dao.findByWordLower(SearchFold.normalizeKey(word))?.toDomain()

    suspend fun getById(id: Long): WordEntry? = dao.getById(id)?.toDomain()

    suspend fun getAllWordsOnce(): List<WordEntry> =
        dao.getAllWordsOnce().map { it.toDomain() }

    suspend fun getDueWordsOnce(now: Long = System.currentTimeMillis()): List<WordEntry> =
        dao.getDueWordsOnce(now).map { it.toDomain() }

    suspend fun getRandomWord(excludeId: Long = -1L): WordEntry? =
        (if (excludeId > 0) dao.getRandomWordExcluding(excludeId) else null)?.toDomain()
            ?: dao.getAnyRandomWord()?.toDomain()

    suspend fun upsertWord(
        entry: WordEntry,
        overwriteContent: Boolean = false,
        incrementLookup: Boolean = true
    ): UpsertResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = dao.findByWordLower(SearchFold.normalizeKey(entry.word))?.toDomain()
        val result = if (existing != null) {
            val merged = if (overwriteContent) {
                existing.copy(
                    word = entry.word.trim(),
                    phonetic = entry.phonetic.trim(),
                    partOfSpeech = entry.partOfSpeech.trim(),
                    turkish = entry.turkish.trim(),
                    exampleEn = entry.exampleEn.trim(),
                    exampleTr = entry.exampleTr.trim(),
                    synonyms = entry.synonyms.trim(),
                    antonyms = entry.antonyms.trim(),
                    level = entry.level.trim(),
                    note = entry.note.ifBlank { existing.note },
                    tags = WordFormat.mergeTags(existing.tags, entry.tags),
                    updatedAt = now
                )
            } else {
                WordFormat.mergeWordFields(existing, entry, preferEnrichment = false).copy(updatedAt = now)
            }
            val finalEntry = if (incrementLookup) registerLookupOn(merged, now) else merged
            dao.updateWord(finalEntry.toEntity())
            UpsertResult(
                id = existing.id,
                lookupCount = finalEntry.lookupCount,
                wasExisting = true,
                previous = existing
            )
        } else {
            val fresh = entry.copy(
                id = 0L,
                word = entry.word.trim(),
                learned = false,
                lookupCount = 1,
                createdAt = now,
                updatedAt = now,
                dueAt = now,
                srsInterval = 0,
                srsEase = Srs.DEFAULT_EASE,
                srsReps = 0
            )
            val id = dao.insertWord(fresh.toEntity())
            UpsertResult(id = id, lookupCount = 1, wasExisting = false, previous = null)
        }
        requestWidgetRefresh()
        result
    }

    suspend fun registerLookup(id: Long): UpsertResult? = withContext(Dispatchers.IO) {
        val existing = dao.getById(id)?.toDomain() ?: return@withContext null
        val updated = registerLookupOn(existing, System.currentTimeMillis())
        dao.updateWord(updated.toEntity())
        requestWidgetRefresh()
        UpsertResult(id = id, lookupCount = updated.lookupCount, wasExisting = true, previous = existing)
    }

    private fun registerLookupOn(e: WordEntry, now: Long): WordEntry =
        if (e.learned) {
            e.copy(
                lookupCount = e.lookupCount + 1,
                updatedAt = now,
                learned = false,
                srsInterval = 0,
                srsReps = 0,
                dueAt = now,
                srsEase = (e.srsEase - 0.2).coerceAtLeast(1.3)
            )
        } else {
            e.copy(
                lookupCount = e.lookupCount + 1,
                updatedAt = now,
                dueAt = minOf(e.dueAt, now)
            )
        }

    suspend fun updateWordContent(entry: WordEntry): Boolean = withContext(Dispatchers.IO) {
        val other = dao.findByWordLower(SearchFold.normalizeKey(entry.word))
        if (other != null && other.id != entry.id) return@withContext false
        dao.updateWord(entry.copy(updatedAt = System.currentTimeMillis()).toEntity())
        requestWidgetRefresh()
        true
    }

    suspend fun setLearned(id: Long, learned: Boolean) = withContext(Dispatchers.IO) {
        val e = dao.getById(id)?.toDomain() ?: return@withContext
        val now = System.currentTimeMillis()
        val updated = if (learned) {
            val interval = maxOf(e.srsInterval, Srs.LEARNED_THRESHOLD_DAYS)
            e.copy(learned = true, srsInterval = interval, dueAt = now + interval * Srs.DAY_MS, updatedAt = now)
        } else {
            e.copy(learned = false, srsInterval = 0, srsReps = 0, dueAt = now, updatedAt = now)
        }
        dao.updateWord(updated.toEntity())
        requestWidgetRefresh()
    }

    suspend fun applyReview(entry: WordEntry, grade: Srs.Grade): WordEntry = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val current = dao.getById(entry.id)?.toDomain() ?: entry
        val r = Srs.schedule(current, grade, now)
        val correct = grade != Srs.Grade.AGAIN
        val updated = current.copy(
            srsInterval = r.interval,
            srsEase = r.ease,
            srsReps = r.reps,
            dueAt = r.dueAt,
            learned = r.learned,
            lastReviewedAt = now,
            correctCount = current.correctCount + if (correct) 1 else 0,
            wrongCount = current.wrongCount + if (correct) 0 else 1
        )
        dao.updateWord(updated.toEntity())
        dao.insertReview(ReviewLogEntity(wordId = entry.id, reviewedAt = now, correct = correct, kind = "review"))
        requestWidgetRefresh()
        updated
    }

    suspend fun undoReview(previous: WordEntry) = withContext(Dispatchers.IO) {
        dao.upsertRestore(previous.toEntity())
        dao.deleteLatestReviewForWord(previous.id)
        requestWidgetRefresh()
    }

    suspend fun logPracticeReview(wordId: Long, correct: Boolean) = withContext(Dispatchers.IO) {
        if (correct) dao.incrementCorrect(wordId) else dao.incrementWrong(wordId)
        dao.insertReview(
            ReviewLogEntity(
                wordId = wordId,
                reviewedAt = System.currentTimeMillis(),
                correct = correct,
                kind = "practice"
            )
        )
    }

    suspend fun logQuizAnswer(wordId: Long, correct: Boolean) = withContext(Dispatchers.IO) {
        if (correct) dao.incrementCorrect(wordId) else dao.incrementWrong(wordId)
        dao.insertReview(
            ReviewLogEntity(
                wordId = wordId,
                reviewedAt = System.currentTimeMillis(),
                correct = correct,
                kind = "quiz"
            )
        )
    }

    suspend fun deleteWord(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteWordById(id)
        requestWidgetRefresh()
    }

    suspend fun restoreWord(entry: WordEntry) = withContext(Dispatchers.IO) {
        dao.upsertRestore(entry.toEntity())
        requestWidgetRefresh()
    }

    suspend fun importWords(entries: List<WordEntry>): ImportStats = withContext(Dispatchers.IO) {
        var added = 0
        var updated = 0
        var skipped = 0
        val now = System.currentTimeMillis()
        for (incoming in entries) {
            val cleanWord = incoming.word.trim()
            val cleanTr = incoming.turkish.trim()
            if (cleanWord.isEmpty() || cleanTr.isEmpty()) {
                skipped++
                continue
            }
            val existing = dao.findByWordLower(SearchFold.normalizeKey(cleanWord))?.toDomain()
            if (existing == null) {
                dao.insertWord(
                    incoming.copy(
                        id = 0L,
                        word = cleanWord,
                        turkish = cleanTr,
                        createdAt = incoming.createdAt.takeIf { it > 0 } ?: now,
                        updatedAt = incoming.updatedAt.takeIf { it > 0 } ?: now,
                        dueAt = incoming.dueAt.takeIf { it > 0 } ?: now
                    ).toEntity()
                )
                added++
            } else {
                val merged = WordFormat.mergeWordFields(existing, incoming, preferEnrichment = false).copy(
                    note = existing.note.ifBlank { incoming.note },
                    updatedAt = maxOf(existing.updatedAt, incoming.updatedAt)
                )
                dao.updateWord(merged.toEntity())
                updated++
            }
        }
        requestWidgetRefresh()
        ImportStats(added = added, updated = updated, skipped = skipped)
    }

    private fun requestWidgetRefresh() {
        runCatching { WordWidgetProvider.requestUpdate(appContext) }
    }
}
```

## `app/src/main/java/com/snapword/app/data/repository/TranslationPipeline.kt`
```kotlin
package com.snapword.app.data.repository

import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.FreeTranslator
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

enum class LookupSource(val badge: String) {
    SAVED("Defterinde kayıtlı"),
    OFFLINE_DICT("Çevrimdışı sözlük"),
    AI("Gemini AI"),
    FREE_ONLINE("Ücretsiz sözlük")
}

sealed interface LookupEvent {
    data class Loading(val query: String) : LookupEvent
    data class Ready(
        val entry: WordEntry,
        val source: LookupSource,
        val isEnriching: Boolean,
        val upsertResult: UpsertResult? = null,
        val enrichmentNote: String? = null
    ) : LookupEvent

    data class Error(
        val message: String,
        val isConfigError: Boolean = false,
        val isNetworkOffline: Boolean = false
    ) : LookupEvent
}

/**
 * Hibrit çeviri hattı:
 * 1) Defterimde zaten varsa <10 ms'de göster
 * 2) Ekim 2026 Wiktionary çevrimdışı sözlüğünde varsa <30 ms'de anında göster
 * 3) Çevrimiçi olarak Gemini AI (veya API anahtarsız FreeTranslator) ile sessizce zenginleştir
 */
class TranslationPipeline(
    private val repository: WordRepository,
    private val offlineDictionary: OfflineDictionary,
    private val prefs: PrefsStore
) {
    fun lookupAndEnrich(
        rawText: String,
        forceRefresh: Boolean = false,
        autoSave: Boolean = true,
        initialTags: String = ""
    ): Flow<LookupEvent> = flow {
        val clean = GeminiTranslator.sanitizeInput(rawText)
        if (clean.isEmpty()) {
            emit(LookupEvent.Error("Geçerli bir kelime seçilmedi."))
            return@flow
        }

        // 1. Saved DB hit
        if (!forceRefresh) {
            val saved = repository.findByWord(clean)
            if (saved != null) {
                val withTags = if (initialTags.isNotBlank()) {
                    saved.copy(tags = WordFormat.mergeTags(saved.tags, initialTags))
                } else saved
                val upsert = if (autoSave) {
                    if (initialTags.isNotBlank()) {
                        repository.upsertWord(withTags, overwriteContent = false, incrementLookup = true)
                    } else {
                        repository.registerLookup(saved.id)
                    }
                } else null
                val shown = if (upsert != null) repository.getById(upsert.id) ?: withTags else withTags
                emit(
                    LookupEvent.Ready(
                        entry = shown,
                        source = LookupSource.SAVED,
                        isEnriching = false,
                        upsertResult = upsert
                    )
                )
                return@flow
            }
        }

        // 2. Instant offline dictionary hit (<30 ms)
        val offlineHit = if (!forceRefresh) offlineDictionary.lookup(clean) else null
        var baselineEntry: WordEntry? = null
        var initialUpsert: UpsertResult? = null

        if (offlineHit != null) {
            val base = offlineHit.toWordEntry().copy(tags = initialTags.trim())
            if (autoSave) {
                initialUpsert = repository.upsertWord(base, overwriteContent = false, incrementLookup = true)
                baselineEntry = repository.getById(initialUpsert.id) ?: base.copy(id = initialUpsert.id)
            } else {
                baselineEntry = base
            }
            emit(
                LookupEvent.Ready(
                    entry = baselineEntry,
                    source = LookupSource.OFFLINE_DICT,
                    isEnriching = true,
                    upsertResult = initialUpsert
                )
            )
        } else {
            emit(LookupEvent.Loading(clean))
        }

        // 3. Background online enrichment (Gemini AI or zero-key FreeTranslator)
        val apiKey = prefs.getApiKey()
        val useAi = apiKey.isNotBlank()
        val onlineResult = runCatching {
            if (useAi) {
                GeminiTranslator.translate(clean, apiKey, prefs.getModel())
            } else {
                FreeTranslator.translate(clean)
            }
        }

        val enriched = onlineResult.getOrNull()
        if (enriched != null) {
            val tagged = enriched.copy(tags = initialTags.trim())
            val merged = if (baselineEntry != null) {
                WordFormat.mergeWordFields(baselineEntry, tagged, preferEnrichment = true)
            } else {
                tagged
            }

            val finalUpsert: UpsertResult? = if (autoSave) {
                if (initialUpsert != null) {
                    // Do NOT double-increment lookupCount; preserve original `previous` for safe Undo!
                    val updatedRow = repository.upsertWord(
                        entry = merged,
                        overwriteContent = true,
                        incrementLookup = false
                    )
                    initialUpsert.copy(
                        id = updatedRow.id,
                        lookupCount = updatedRow.lookupCount
                    )
                } else {
                    repository.upsertWord(
                        entry = merged,
                        overwriteContent = forceRefresh,
                        incrementLookup = true
                    )
                }
            } else {
                null
            }

            val shown = if (finalUpsert != null) {
                repository.getById(finalUpsert.id) ?: merged.copy(id = finalUpsert.id)
            } else {
                merged
            }

            emit(
                LookupEvent.Ready(
                    entry = shown,
                    source = if (useAi) LookupSource.AI else LookupSource.FREE_ONLINE,
                    isEnriching = false,
                    upsertResult = finalUpsert
                )
            )
        } else {
            val err = onlineResult.exceptionOrNull()
            if (baselineEntry != null) {
                // Keep offline dictionary hit seamlessly — no jarring error screen!
                val note = if ((err as? GeminiTranslator.TranslationException)?.isNetworkOffline == true) {
                    "Çevrimdışı mod — Wiktionary"
                } else {
                    "Çevrimdışı sözlük gösteriliyor"
                }
                emit(
                    LookupEvent.Ready(
                        entry = baselineEntry,
                        source = LookupSource.OFFLINE_DICT,
                        isEnriching = false,
                        upsertResult = initialUpsert,
                        enrichmentNote = note
                    )
                )
            } else {
                val tx = err as? GeminiTranslator.TranslationException
                emit(
                    LookupEvent.Error(
                        message = tx?.message ?: "Çeviri alınamadı. İnternet bağlantını kontrol et.",
                        isConfigError = tx?.isConfigError == true,
                        isNetworkOffline = tx?.isNetworkOffline == true
                    )
                )
            }
        }
    }

    /** Manuel Ekle için "✨ Boş alanları doldur": kullanıcının yazdığı alanları ASLA ezmez. */
    suspend fun fillMissingFields(partial: WordEntry): WordEntry {
        val target = partial.word.trim().ifEmpty { partial.turkish.trim() }
        if (target.isEmpty()) {
            throw GeminiTranslator.TranslationException("Önce İngilizce kelime veya Türkçe anlam yaz.")
        }

        var working = partial
        // 1. Offline dictionary fills empty fields instantly
        offlineDictionary.lookup(target)?.let { hit ->
            working = WordFormat.mergeWordFields(working, hit.toWordEntry(), preferEnrichment = false)
        }

        // 2. If key fields are still blank, enrich online without overwriting user text
        val needsOnline = working.turkish.isBlank() ||
            working.word.isBlank() ||
            working.exampleEn.isBlank() ||
            working.exampleTr.isBlank() ||
            working.phonetic.isBlank() ||
            working.level.isBlank()

        if (needsOnline) {
            val apiKey = prefs.getApiKey()
            val online = runCatching {
                if (apiKey.isNotBlank()) {
                    GeminiTranslator.enrichWord(working, apiKey, prefs.getModel())
                } else {
                    val free = FreeTranslator.translate(target)
                    WordFormat.mergeWordFields(working, free, preferEnrichment = false)
                }
            }.getOrNull()
            if (online != null) working = online
        }

        return working
    }
}
```

## `app/src/main/java/com/snapword/app/data/remote/GeminiTranslator.kt`
```kotlin
package com.snapword.app.data.remote

import com.snapword.app.data.local.PrefsStore
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object GeminiTranslator {

    class TranslationException(
        message: String,
        val isConfigError: Boolean = false,
        val isNetworkOffline: Boolean = false
    ) : Exception(message)

    data class StoryResult(
        val title: String,
        val storyEn: String,
        val storyTr: String,
        val usedModel: String
    )

    private const val MAX_INPUT_LENGTH = 120
    private val jsonMediaType = "application/json; charset=UTF-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true }

    fun sanitizeInput(raw: String): String {
        val cleaned = raw
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(
                '.', ',', '!', '?', ';', ':', '"', '\'', '(', ')', '[', ']', '{', '}',
                '“', '”', '‘', '’', '«', '»', '-', '–', '—', '*', '…'
            )
        if (cleaned.length <= MAX_INPUT_LENGTH) return cleaned
        val cut = cleaned.substring(0, MAX_INPUT_LENGTH)
        val lastSpace = cut.lastIndexOf(' ')
        return (if (lastSpace > 40) cut.substring(0, lastSpace) else cut).trim()
    }

    fun sanitizeModel(model: String): String =
        model.trim()
            .removePrefix("models/")
            .replace(Regex("[^a-zA-Z0-9._-]"), "")
            .ifEmpty { PrefsStore.DEFAULT_MODEL }

    /** Gemma / düşünen modellerin metne sızdırabileceği `<thought>...</thought>` bloklarını temizler. */
    fun stripThoughtTags(raw: String): String = raw
        .replace(Regex("<thought>.*?</thought>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
        .replace(Regex("<\\|thought\\|>.*?<\\|/thought\\|>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
        .trim()

    suspend fun translate(
        word: String,
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): WordEntry = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw TranslationException(
                "Gemini API anahtarı ayarlanmamış. Ayarlar'dan ücretsiz anahtarını gir.",
                isConfigError = true
            )
        }
        val cleanWord = sanitizeInput(word)
        if (cleanWord.isEmpty()) {
            throw TranslationException("Geçerli bir kelime seçilmedi.")
        }
        val (text, _) = callWithFallback(
            prompt = buildPrompt(cleanWord),
            apiKey = apiKey.trim(),
            preferredModel = sanitizeModel(model),
            initialThinkingLevel = "MINIMAL",
            client = client
        )
        parseResult(text, cleanWord)
    }

    suspend fun enrichWord(
        partial: WordEntry,
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): WordEntry = withContext(Dispatchers.IO) {
        val target = partial.word.ifBlank { partial.turkish }
        val fresh = translate(target, apiKey, model, client)
        fun pick(existing: String, ai: String) = existing.trim().ifEmpty { ai.trim() }
        partial.copy(
            word = pick(partial.word, fresh.word),
            phonetic = pick(partial.phonetic, fresh.phonetic),
            partOfSpeech = pick(partial.partOfSpeech, fresh.partOfSpeech),
            turkish = pick(partial.turkish, fresh.turkish),
            exampleEn = pick(partial.exampleEn, fresh.exampleEn),
            exampleTr = pick(partial.exampleTr, fresh.exampleTr),
            synonyms = pick(partial.synonyms, fresh.synonyms),
            antonyms = pick(partial.antonyms, fresh.antonyms),
            level = pick(partial.level, fresh.level)
        )
    }

    suspend fun generateStory(
        words: List<WordEntry>,
        level: String,
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): StoryResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw TranslationException(
                "Hikâye üretmek için Ayarlar'dan ücretsiz Gemini API anahtarını gir.",
                isConfigError = true
            )
        }
        val cleanWords = words.map { it.word.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanWords.size < 2) {
            throw TranslationException("Hikâye üretmek için en az 2 kelime gerekli.")
        }
        val safeLevel = level.uppercase().takeIf { it.matches(Regex("[ABC][12]")) } ?: "B1"

        val (text, usedModel) = callWithFallback(
            prompt = buildStoryPrompt(cleanWords, safeLevel),
            apiKey = apiKey.trim(),
            preferredModel = sanitizeModel(model),
            initialThinkingLevel = "LOW",
            client = client
        )

        val parsed = try {
            json.parseToJsonElement(extractJsonObject(stripThoughtTags(text))).jsonObject
        } catch (_: Exception) {
            throw TranslationException("Hikâye yanıtı anlaşılamadı, tekrar dene.")
        }
        val storyEn = parsed.optString("storyEn")
        val storyTr = parsed.optString("storyTr")
        val title = parsed.optString("title").ifEmpty { "Mini Hikâye" }
        if (storyEn.isEmpty()) {
            throw TranslationException("Hikâye boş döndü, tekrar dene.")
        }
        StoryResult(title = title, storyEn = storyEn, storyTr = storyTr, usedModel = usedModel)
    }

    suspend fun testConnection(
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            throw TranslationException("Önce API anahtarını gir.", isConfigError = true)
        }
        val cleanModel = sanitizeModel(model)
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$cleanModel")
            .get()
            .addHeader("x-goog-api-key", cleanKey)
            .build()

        try {
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw TranslationException(
                        friendlyHttpMessage(resp.code, cleanModel, body),
                        isConfigError = resp.code in listOf(400, 401, 403, 404)
                    )
                }
                val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
                root?.optString("displayName")?.ifBlank { cleanModel } ?: cleanModel
            }
        } catch (e: TranslationException) {
            throw e
        } catch (_: UnknownHostException) {
            throw TranslationException("İnternet bağlantısı yok.", isNetworkOffline = true)
        } catch (_: SocketTimeoutException) {
            throw TranslationException("Sunucu zamanında yanıt vermedi.")
        } catch (e: Exception) {
            throw TranslationException("Bağlantı hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private suspend fun callWithFallback(
        prompt: String,
        apiKey: String,
        preferredModel: String,
        initialThinkingLevel: String,
        client: OkHttpClient
    ): Pair<String, String> {
        val modelsToTry = (listOf(preferredModel) + PrefsStore.FALLBACK_MODELS).distinct()
        var lastError: TranslationException? = null

        for (candidateModel in modelsToTry) {
            var thinkingLevel: String? = initialThinkingLevel
            var includeJsonMime = true
            var attempt = 0

            modelLoop@ while (true) {
                attempt++
                try {
                    val text = callApi(
                        prompt = prompt,
                        apiKey = apiKey,
                        model = candidateModel,
                        thinkingLevel = thinkingLevel,
                        includeJsonMime = includeJsonMime,
                        client = client
                    )
                    return text to candidateModel
                } catch (e: HttpError) {
                    val bodyLower = e.body.lowercase()
                    when {
                        e.code == 401 || e.code == 403 -> {
                            throw TranslationException(
                                friendlyHttpMessage(e.code, candidateModel, e.body),
                                isConfigError = true
                            )
                        }
                        e.code == 400 && bodyLower.contains("api key") -> {
                            throw TranslationException(
                                friendlyHttpMessage(e.code, candidateModel, e.body),
                                isConfigError = true
                            )
                        }
                        e.code == 400 && thinkingLevel != null -> {
                            thinkingLevel = if (thinkingLevel == "MINIMAL") "LOW" else null
                            continue@modelLoop
                        }
                        e.code == 400 && includeJsonMime -> {
                            includeJsonMime = false
                            continue@modelLoop
                        }
                        (e.code == 500 || e.code == 503) && attempt < 2 -> {
                            delay(800L * attempt)
                            continue@modelLoop
                        }
                        e.code == 429 || e.code == 404 || e.code == 500 || e.code == 503 -> {
                            lastError = TranslationException(friendlyHttpMessage(e.code, candidateModel, e.body))
                            break@modelLoop
                        }
                        else -> {
                            throw TranslationException(
                                friendlyHttpMessage(e.code, candidateModel, e.body),
                                isConfigError = e.code == 400
                            )
                        }
                    }
                } catch (e: TranslationException) {
                    throw e
                } catch (_: UnknownHostException) {
                    throw TranslationException(
                        "İnternet bağlantısı yok. Bağlantını kontrol edip tekrar dene.",
                        isNetworkOffline = true
                    )
                } catch (_: SocketTimeoutException) {
                    if (attempt < 2) continue@modelLoop
                    lastError = TranslationException("Sunucu zamanında yanıt vermedi. Tekrar dene.")
                    break@modelLoop
                } catch (e: Exception) {
                    throw TranslationException("Bağlantı veya ayrıştırma hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
                }
            }
        }
        throw lastError ?: TranslationException("Ücretsiz Gemini modellerine şu an ulaşılamıyor.")
    }

    private class HttpError(val code: Int, val body: String) : Exception("HTTP $code")

    private fun callApi(
        prompt: String,
        apiKey: String,
        model: String,
        thinkingLevel: String?,
        includeJsonMime: Boolean,
        client: OkHttpClient
    ): String {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        val payload = buildJsonObject {
            put(
                "contents",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put(
                                "parts",
                                buildJsonArray {
                                    add(buildJsonObject { put("text", prompt) })
                                }
                            )
                        }
                    )
                }
            )
            put(
                "generationConfig",
                buildJsonObject {
                    if (includeJsonMime) {
                        put("responseMimeType", "application/json")
                    }
                    if (thinkingLevel != null) {
                        put("thinkingConfig", buildJsonObject { put("thinkingLevel", thinkingLevel) })
                    }
                }
            )
        }

        val req = Request.Builder()
            .url(endpoint)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .addHeader("Content-Type", "application/json; charset=UTF-8")
            .addHeader("x-goog-api-key", apiKey)
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw HttpError(resp.code, body)

            val root = json.parseToJsonElement(body).jsonObject
            val candidates = root["candidates"]?.jsonArray
            if (candidates.isNullOrEmpty()) {
                val blockReason = root["promptFeedback"]?.jsonObject?.optString("blockReason").orEmpty()
                throw TranslationException(
                    if (blockReason.isNotEmpty()) "İçerik filtrelendi ($blockReason)."
                    else "Model boş yanıt döndü, tekrar dene."
                )
            }
            val parts = candidates[0].jsonObject["content"]?.jsonObject?.get("parts")?.jsonArray
                ?: throw TranslationException("Model boş yanıt döndü, tekrar dene.")
            var text = ""
            for (partEl in parts) {
                val p = partEl.jsonObject
                val isThought = (p["thought"] as? JsonPrimitive)?.booleanOrNull == true
                if (!isThought && p.containsKey("text")) {
                    text = p["text"]?.jsonPrimitive?.content.orEmpty()
                }
            }
            if (text.isBlank()) throw TranslationException("Model boş yanıt döndü, tekrar dene.")
            return text
        }
    }

    internal fun parseResult(rawText: String, cleanWord: String): WordEntry {
        val parsed = try {
            json.parseToJsonElement(extractJsonObject(stripThoughtTags(rawText))).jsonObject
        } catch (_: Exception) {
            throw TranslationException("Yanıt anlaşılamadı, tekrar dene.")
        }

        val turkish = parsed.optString("turkish")
        if (turkish.isEmpty()) throw TranslationException("Çeviri yanıtı boş döndü, tekrar dene.")

        val level = parsed.optString("level").uppercase().take(2)
            .takeIf { it.matches(Regex("[ABC][12]")) }.orEmpty()

        val enList = mutableListOf<String>()
        val trList = mutableListOf<String>()
        val exArr = parsed["examples"]?.let { runCatching { it.jsonArray }.getOrNull() }
        if (exArr != null) {
            for (el in exArr) {
                val obj = runCatching { el.jsonObject }.getOrNull() ?: continue
                val en = obj.optString("en")
                val tr = obj.optString("tr")
                if (en.isNotEmpty()) {
                    enList.add(en)
                    trList.add(tr)
                }
            }
        }
        if (enList.isEmpty()) {
            val legacyEn = parsed.optString("exampleEn")
            val legacyTr = parsed.optString("exampleTr")
            if (legacyEn.isNotEmpty()) {
                enList.add(legacyEn)
                trList.add(legacyTr)
            }
        }

        return WordEntry(
            word = parsed.optString("word").ifEmpty { cleanWord },
            phonetic = parsed.optString("phonetic"),
            partOfSpeech = parsed.optString("partOfSpeech"),
            turkish = turkish,
            exampleEn = enList.take(2).joinToString("\n"),
            exampleTr = trList.take(2).joinToString("\n"),
            synonyms = parsed.optString("synonyms"),
            antonyms = parsed.optString("antonyms"),
            level = level
        )
    }

    internal fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }

    private fun buildPrompt(cleanWord: String): String {
        val quoted = Json.encodeToString(cleanWord)
        return """
            You are a concise English-to-Turkish vocabulary tutor.
            The user selected this text: $quoted

            Rules:
            - If the text is English, analyze it as an English word or short expression.
            - If the text is Turkish, find the most common English equivalent and analyze THAT English word.
            - If the text is an inflected form (e.g. "running", "went", "mice"), use the base/dictionary form in "word"
              unless the inflected form is itself a common lexical item.
            - If it is a long sentence, pick the most important/difficult word or idiom in it.

            Return ONLY a valid JSON object (no markdown, no explanation) with these exact keys:
            {
              "word": "cleaned English word or phrase as normally written",
              "phonetic": "brief IPA pronunciation like /ˈwɜːrd/ (empty string for long phrases)",
              "partOfSpeech": "Turkish part of speech label like fiil, isim, sıfat, zarf, deyim, edat",
              "turkish": "most common, natural Turkish meanings (max 3, separated by commas)",
              "examples": [
                { "en": "first natural everyday English sentence using the word", "tr": "natural Turkish translation" },
                { "en": "second natural work/academic English sentence showing another context", "tr": "natural Turkish translation" }
              ],
              "synonyms": "up to 3 common English synonyms separated by commas (empty if none)",
              "antonyms": "up to 2 common English antonyms separated by commas (empty if none)",
              "level": "CEFR level estimate: A1, A2, B1, B2, C1 or C2"
            }
        """.trimIndent()
    }

    private fun buildStoryPrompt(words: List<String>, level: String): String {
        val quotedList = words.joinToString(", ") { Json.encodeToString(it) }
        return """
            You are an engaging English tutor for Turkish learners.
            Write a cohesive, memorable short story (110 to 160 words) at CEFR level $level.
            You MUST naturally include ALL of these target English words/phrases in the story: $quotedList.

            Return ONLY a valid JSON object (no markdown, no explanation) with these exact keys:
            {
              "title": "short catchy English title",
              "storyEn": "the English short story using all target words naturally",
              "storyTr": "natural Turkish translation of the entire story"
            }
        """.trimIndent()
    }

    private fun friendlyHttpMessage(code: Int, model: String, body: String): String {
        val apiMsg = runCatching {
            json.parseToJsonElement(body).jsonObject["error"]?.jsonObject?.optString("message").orEmpty()
        }.getOrDefault("")
        return when {
            code == 400 && apiMsg.contains("API key", ignoreCase = true) ->
                "API anahtarı geçersiz. Ayarlar'dan kontrol et."
            code == 400 -> "İstek reddedildi (HTTP 400). Model adını kontrol et.${if (apiMsg.isNotEmpty()) "\n$apiMsg" else ""}"
            code == 401 || code == 403 -> "API anahtarı geçersiz veya yetkisiz (HTTP $code). Ayarlar'ı kontrol et."
            code == 404 -> "Seçili model ($model) bulunamadı. Ayarlar'dan model adını kontrol et."
            code == 429 -> "Ücretsiz API kullanım sınırına ulaşıldı. Biraz bekleyip tekrar dene."
            code >= 500 -> "Gemini sunucusu şu an yanıt veremiyor (HTTP $code). Biraz sonra tekrar dene."
            else -> "Sunucu hatası (HTTP $code)."
        }
    }

    private fun JsonObject.optString(key: String): String =
        (this[key] as? JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content
            ?.trim()
            ?.let { if (it == "null") "" else it }
            .orEmpty()
}
```

## `app/src/main/java/com/snapword/app/data/remote/FreeTranslator.kt`
```kotlin
package com.snapword.app.data.remote

import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.Locale

/**
 * API anahtarı gerektirmeyen ücretsiz hibrit çeviri ve sözlük motoru:
 * - Free Dictionary API (IPA, tür, örnek cümle, eş/zıt anlam)
 * - MyMemory Public REST API (EN ↔ TR çeviri)
 * İki istek paralel çalışarak bekleme süresini yarıya indirir.
 */
object FreeTranslator {

    data class DictInfo(
        val word: String,
        val phonetic: String = "",
        val partOfSpeech: String = "",
        val exampleEn: String = "",
        val synonyms: String = "",
        val antonyms: String = ""
    )

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun translate(
        rawWord: String,
        client: OkHttpClient = HttpClientFactory.client
    ): WordEntry = withContext(Dispatchers.IO) {
        val cleanWord = GeminiTranslator.sanitizeInput(rawWord)
        if (cleanWord.isEmpty()) {
            throw GeminiTranslator.TranslationException("Geçerli bir kelime seçilmedi.")
        }

        try {
            if (looksTurkish(cleanWord)) {
                return@withContext translateFromTurkish(cleanWord, client)
            }

            val (dict, trMeaning) = coroutineScope {
                val dictDeferred = async { runCatching { fetchDictionary(cleanWord, client) }.getOrNull() }
                val trDeferred = async { fetchMyMemory(cleanWord, "en|tr", client) }
                dictDeferred.await() to trDeferred.await()
            }

            val enWord = dict?.word?.ifBlank { cleanWord } ?: cleanWord

            // Türkçe diakritiksiz yazılmış kelime (ör. "kalem") ise ters yönü dene
            if (dict == null && (trMeaning.isBlank() || trMeaning.equals(cleanWord, ignoreCase = true))) {
                val reverseEn = fetchMyMemory(cleanWord, "tr|en", client)
                if (reverseEn.isNotBlank() && !reverseEn.equals(cleanWord, ignoreCase = true)) {
                    val primaryEn = reverseEn.substringBefore(',').trim()
                    val reverseDict = runCatching { fetchDictionary(primaryEn, client) }.getOrNull()
                    val exampleTr = reverseDict?.exampleEn?.takeIf { it.isNotBlank() }
                        ?.let { runCatching { fetchMyMemory(it, "en|tr", client) }.getOrDefault("") }
                        .orEmpty()
                    return@withContext WordEntry(
                        word = reverseDict?.word?.ifBlank { primaryEn } ?: primaryEn,
                        phonetic = reverseDict?.phonetic.orEmpty(),
                        partOfSpeech = reverseDict?.partOfSpeech.orEmpty(),
                        turkish = cleanWord.lowercase(Locale.forLanguageTag("tr-TR")),
                        exampleEn = reverseDict?.exampleEn.orEmpty(),
                        exampleTr = exampleTr,
                        synonyms = reverseDict?.synonyms.orEmpty(),
                        antonyms = reverseDict?.antonyms.orEmpty()
                    )
                }
            }

            if (trMeaning.isBlank()) {
                throw GeminiTranslator.TranslationException("Ücretsiz sözlükten çeviri alınamadı, tekrar dene.")
            }

            val exampleEn = dict?.exampleEn.orEmpty()
            val exampleTr = if (exampleEn.isNotBlank()) {
                runCatching { fetchMyMemory(exampleEn, "en|tr", client) }.getOrDefault("")
            } else ""

            WordEntry(
                word = enWord,
                phonetic = dict?.phonetic.orEmpty(),
                partOfSpeech = dict?.partOfSpeech.orEmpty(),
                turkish = trMeaning,
                exampleEn = exampleEn,
                exampleTr = exampleTr,
                synonyms = dict?.synonyms.orEmpty(),
                antonyms = dict?.antonyms.orEmpty()
            )
        } catch (e: GeminiTranslator.TranslationException) {
            throw e
        } catch (_: UnknownHostException) {
            throw GeminiTranslator.TranslationException(
                "İnternet bağlantısı yok. Bağlantını kontrol edip tekrar dene.",
                isNetworkOffline = true
            )
        } catch (_: SocketTimeoutException) {
            throw GeminiTranslator.TranslationException("Sözlük sunucusu zamanında yanıt vermedi. Tekrar dene.")
        } catch (e: Exception) {
            throw GeminiTranslator.TranslationException("Ücretsiz çeviri hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private suspend fun translateFromTurkish(cleanTr: String, client: OkHttpClient): WordEntry {
        val enCandidate = fetchMyMemory(cleanTr, "tr|en", client).substringBefore(',').trim()
        if (enCandidate.isEmpty()) {
            throw GeminiTranslator.TranslationException("Türkçe kelimenin İngilizce karşılığı bulunamadı.")
        }
        val dict = runCatching { fetchDictionary(enCandidate, client) }.getOrNull()
        val finalEn = dict?.word?.ifBlank { enCandidate } ?: enCandidate
        val exampleEn = dict?.exampleEn.orEmpty()
        val exampleTr = if (exampleEn.isNotBlank()) {
            runCatching { fetchMyMemory(exampleEn, "en|tr", client) }.getOrDefault("")
        } else ""
        return WordEntry(
            word = finalEn,
            phonetic = dict?.phonetic.orEmpty(),
            partOfSpeech = dict?.partOfSpeech.orEmpty(),
            turkish = cleanTr,
            exampleEn = exampleEn,
            exampleTr = exampleTr,
            synonyms = dict?.synonyms.orEmpty(),
            antonyms = dict?.antonyms.orEmpty()
        )
    }

    private fun fetchMyMemory(text: String, langPair: String, client: OkHttpClient): String {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val encodedPair = URLEncoder.encode(langPair, "UTF-8")
        val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=$encodedPair"
        val body = httpGet(url, client) ?: return ""
        return parseMyMemoryJson(body, text)
    }

    private fun fetchDictionary(word: String, client: OkHttpClient): DictInfo? {
        val trimmed = word.trim()
        if (trimmed.isEmpty() || trimmed.split(' ').size > 2) return null
        val encoded = URLEncoder.encode(trimmed.lowercase(Locale.ROOT), "UTF-8").replace("+", "%20")
        val url = "https://api.dictionaryapi.dev/api/v2/entries/en/$encoded"
        val body = httpGet(url, client, ignore404 = true) ?: return null
        return runCatching { parseDictionaryJson(body, trimmed) }.getOrNull()
    }

    private fun httpGet(url: String, client: OkHttpClient, ignore404: Boolean = false): String? {
        val req = Request.Builder()
            .url(url)
            .get()
            .addHeader("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.code == 404 && ignore404) return null
            if (!resp.isSuccessful) {
                if (ignore404) return null
                throw GeminiTranslator.TranslationException("Ücretsiz çeviri sunucusu hata döndü (HTTP ${resp.code}).")
            }
            return resp.body?.string()
        }
    }

    fun looksTurkish(text: String): Boolean =
        text.any { it in "çğıöşüÇĞİÖŞÜ" }

    fun mapPartOfSpeech(en: String): String = when (en.trim().lowercase(Locale.ROOT)) {
        "noun" -> "isim"
        "verb" -> "fiil"
        "adjective" -> "sıfat"
        "adverb" -> "zarf"
        "pronoun" -> "zamir"
        "preposition" -> "edat"
        "conjunction" -> "bağlaç"
        "interjection" -> "ünlem"
        else -> en.trim()
    }

    fun parseMyMemoryJson(rawJson: String, source: String): String {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val candidates = mutableListOf<String>()

        val trLocale = Locale.forLanguageTag("tr-TR")
        val sourceTrimmed = source.trim()
        val sourceIsSingleLower = !sourceTrimmed.contains(' ') && sourceTrimmed.firstOrNull()?.isLowerCase() == true

        fun addCandidate(raw: String) {
            var clean = raw.trim().trim('.', '"', '\'')
            if (clean.isEmpty()) return
            if (clean.contains("MYMEMORY WARNING", ignoreCase = true)) return
            if (sourceTrimmed.split(' ').size <= 3 && clean.equals(sourceTrimmed, ignoreCase = true)) return
            if (clean.length > 140) return
            if (sourceIsSingleLower && clean.split(' ').size <= 2 && clean.firstOrNull()?.isUpperCase() == true) {
                clean = clean.replaceFirstChar { it.lowercase(trLocale) }
            }
            if (candidates.none { it.equals(clean, ignoreCase = true) }) {
                candidates.add(clean)
            }
        }

        val primary = root["responseData"]?.jsonObject?.optString("translatedText").orEmpty()
        addCandidate(primary)

        val matches = root["matches"] as? JsonArray
        if (matches != null && source.split(' ').size <= 3) {
            for (el in matches) {
                val m = el as? JsonObject ?: continue
                val seg = m.optString("segment")
                val trans = m.optString("translation")
                val quality = (m["quality"] as? JsonPrimitive)?.doubleOrNull ?: 0.0
                if (seg.equals(source.trim(), ignoreCase = true) && quality >= 50.0 && !trans.equals(source.trim(), ignoreCase = true)) {
                    addCandidate(trans)
                }
                if (candidates.size >= 3) break
            }
        }

        return candidates.take(3).joinToString(", ")
    }

    fun parseDictionaryJson(rawJson: String, fallbackWord: String): DictInfo {
        val arr = json.parseToJsonElement(rawJson).jsonArray
        if (arr.isEmpty()) return DictInfo(word = fallbackWord)
        val entry = arr[0].jsonObject
        val word = entry.optString("word").ifEmpty { fallbackWord }

        var phonetic = entry.optString("phonetic")
        if (phonetic.isEmpty()) {
            val phonetics = entry["phonetics"] as? JsonArray
            if (phonetics != null) {
                for (el in phonetics) {
                    val t = (el as? JsonObject)?.optString("text").orEmpty()
                    if (t.isNotEmpty()) {
                        phonetic = t
                        break
                    }
                }
            }
        }

        var pos = ""
        var exampleEn = ""
        val synonyms = linkedSetOf<String>()
        val antonyms = linkedSetOf<String>()

        val meanings = entry["meanings"] as? JsonArray
        if (meanings != null) {
            for (el in meanings) {
                val m = el as? JsonObject ?: continue
                if (pos.isEmpty()) pos = mapPartOfSpeech(m.optString("partOfSpeech"))
                collectStrings(m["synonyms"] as? JsonArray, synonyms, 3)
                collectStrings(m["antonyms"] as? JsonArray, antonyms, 2)
                val defs = m["definitions"] as? JsonArray
                if (defs != null) {
                    for (defEl in defs) {
                        val d = defEl as? JsonObject ?: continue
                        if (exampleEn.isEmpty()) exampleEn = d.optString("example")
                        collectStrings(d["synonyms"] as? JsonArray, synonyms, 3)
                        collectStrings(d["antonyms"] as? JsonArray, antonyms, 2)
                    }
                }
            }
        }

        return DictInfo(
            word = word,
            phonetic = phonetic,
            partOfSpeech = pos,
            exampleEn = exampleEn,
            synonyms = synonyms.joinToString(", "),
            antonyms = antonyms.joinToString(", ")
        )
    }

    private fun collectStrings(arr: JsonArray?, target: MutableSet<String>, limit: Int) {
        if (arr == null) return
        for (el in arr) {
            val s = (el as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.trim().orEmpty()
            if (s.isNotEmpty() && target.size < limit) target.add(s)
        }
    }

    private fun JsonObject.optString(key: String): String =
        (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.trim().orEmpty()
}
```

## `app/src/main/java/com/snapword/app/ui/theme/Theme.kt`
```kotlin
package com.snapword.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.snapword.app.domain.ThemeMode

@Immutable
data class SnapColors(
    val isDark: Boolean,
    val cardBorder: Color,
    val buttonShadow: Color,
    val streakOrange: Color,
    val streakSoftBg: Color,
    val successGreen: Color,
    val successShadow: Color,
    val successSoftBg: Color,
    val dangerRed: Color,
    val dangerShadow: Color,
    val dangerSoftBg: Color,
    val infoSky: Color,
    val infoShadow: Color,
    val infoSoftBg: Color,
    val violetAccent: Color,
    val violetSoftBg: Color,
    val softAccentBg: Color,
    val subtleText: Color
)

private val LightSnapColors = SnapColors(
    isDark = false,
    cardBorder = LightBorder,
    buttonShadow = Color(0xFFD0D7E6),
    streakOrange = Amber600,
    streakSoftBg = AmberSoftLight,
    successGreen = Emerald500,
    successShadow = Emerald600,
    successSoftBg = EmeraldSoftLight,
    dangerRed = Coral500,
    dangerShadow = Coral600,
    dangerSoftBg = CoralSoftLight,
    infoSky = Sky500,
    infoShadow = Sky600,
    infoSoftBg = SkySoftLight,
    violetAccent = Violet500,
    violetSoftBg = VioletSoftLight,
    softAccentBg = IndigoSoftLight,
    subtleText = LightTextSecondary
)

private val DarkSnapColors = SnapColors(
    isDark = true,
    cardBorder = DarkBorder,
    buttonShadow = Color(0xFF141824),
    streakOrange = Amber500,
    streakSoftBg = AmberSoftDark,
    successGreen = Emerald400,
    successShadow = Emerald600,
    successSoftBg = EmeraldSoftDark,
    dangerRed = Coral500,
    dangerShadow = Color(0xFFB91C1C),
    dangerSoftBg = CoralSoftDark,
    infoSky = Sky500,
    infoShadow = Sky600,
    infoSoftBg = SkySoftDark,
    violetAccent = Violet500,
    violetSoftBg = VioletSoftDark,
    softAccentBg = IndigoSoftDark,
    subtleText = DarkTextSecondary
)

private val AmoledSnapColors = DarkSnapColors.copy(
    cardBorder = AmoledBorder,
    buttonShadow = Color(0xFF0A0C12)
)

private val LightScheme = lightColorScheme(
    primary = Indigo500,
    onPrimary = Color.White,
    primaryContainer = IndigoSoftLight,
    onPrimaryContainer = Indigo600,
    secondary = Indigo500,
    onSecondary = Color.White,
    secondaryContainer = IndigoSoftLight,
    onSecondaryContainer = Indigo600,
    tertiary = Amber500,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = Coral500,
    onError = Color.White
)

private val DarkScheme = darkColorScheme(
    primary = Indigo400,
    onPrimary = Color(0xFF110C3A),
    primaryContainer = IndigoSoftDark,
    onPrimaryContainer = Indigo300,
    secondary = Indigo400,
    onSecondary = Color(0xFF110C3A),
    secondaryContainer = IndigoSoftDark,
    onSecondaryContainer = Indigo300,
    tertiary = Amber500,
    onTertiary = Color(0xFF281800),
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = Coral500,
    onError = Color.White
)

private val AmoledScheme = DarkScheme.copy(
    background = AmoledBg,
    surface = AmoledSurface,
    surfaceVariant = AmoledSurfaceVariant,
    outline = AmoledBorder
)

val LocalSnapColors = staticCompositionLocalOf { LightSnapColors }

object SnapTheme {
    val colors: SnapColors
        @Composable get() = LocalSnapColors.current
}

@Composable
fun SnapWordTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    updateSystemBars: Boolean = true,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val scheme = when {
        !dark -> LightScheme
        themeMode == ThemeMode.AMOLED -> AmoledScheme
        else -> DarkScheme
    }
    val snapColors = when {
        !dark -> LightSnapColors
        themeMode == ThemeMode.AMOLED -> AmoledSnapColors
        else -> DarkSnapColors
    }

    val view = LocalView.current
    if (updateSystemBars && !view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalSnapColors provides snapColors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = SnapTypography,
            content = content
        )
    }
}
```

## `app/src/main/java/com/snapword/app/ui/MainActivity.kt`
```kotlin
package com.snapword.app.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.snapword.app.SnapWordApp
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.Speaker
import com.snapword.app.domain.TextTokenizer
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.components.AddEditWordSheet
import com.snapword.app.ui.popup.ProcessTextActivity
import com.snapword.app.ui.screens.FlashcardScreen
import com.snapword.app.ui.screens.FlashcardViewModel
import com.snapword.app.ui.screens.LibraryScreen
import com.snapword.app.ui.screens.QuizScreen
import com.snapword.app.ui.screens.QuizViewModel
import com.snapword.app.ui.screens.SettingsScreen
import com.snapword.app.ui.screens.StatsScreen
import com.snapword.app.ui.screens.StoryScreen
import com.snapword.app.ui.screens.StoryViewModel
import com.snapword.app.ui.screens.StudyHomeScreen
import com.snapword.app.ui.theme.SnapWordTheme
import kotlinx.coroutines.launch

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val BOTTOM_TABS = listOf(
    BottomTab(MainActivity.ROUTE_STUDY, "Çalış", Icons.Rounded.PlayArrow),
    BottomTab(MainActivity.ROUTE_LIBRARY, "Defterim", Icons.Rounded.Book),
    BottomTab(MainActivity.ROUTE_STATS, "İstatistik", Icons.Rounded.BarChart),
    BottomTab(MainActivity.ROUTE_SETTINGS, "Ayarlar", Icons.Rounded.Settings)
)

class MainActivity : ComponentActivity() {

    private lateinit var speaker: Speaker
    private var pendingStartRoute by mutableStateOf<String?>(null)
    private var clipboardSuggestion by mutableStateOf<String?>(null)
    private var lastDismissedClip by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as SnapWordApp).container
        speaker = Speaker(this) { container.prefs.settings.value.speechRate }
        pendingStartRoute = intent?.getStringExtra(EXTRA_START_ROUTE)

        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle()
            SnapWordTheme(themeMode = settings.themeMode) {
                SnapWordRoot(
                    app = application as SnapWordApp,
                    speaker = speaker,
                    clipboardSuggestion = clipboardSuggestion,
                    onUseClipboard = { text ->
                        lastDismissedClip = text
                        clipboardSuggestion = null
                        startActivity(
                            Intent(this, ProcessTextActivity::class.java).apply {
                                putExtra(ProcessTextActivity.EXTRA_INITIAL_TEXT, text)
                            }
                        )
                    },
                    onDismissClipboard = {
                        lastDismissedClip = clipboardSuggestion.orEmpty()
                        clipboardSuggestion = null
                    },
                    startRouteExtra = pendingStartRoute,
                    onConsumeStartRoute = { pendingStartRoute = null }
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        val text = runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@runCatching ""
            val clip = cm.primaryClip ?: return@runCatching ""
            if (clip.itemCount <= 0) return@runCatching ""
            clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
        }.getOrDefault("")
        val normalized = TextTokenizer.normalize(text)
        clipboardSuggestion = if (TextTokenizer.isUsefulClipboardText(normalized) && normalized != lastDismissedClip) {
            normalized
        } else {
            null
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_START_ROUTE)?.let { pendingStartRoute = it }
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_START_ROUTE = "start_route"
        const val ROUTE_STUDY = "study"
        const val ROUTE_LIBRARY = "library"
        const val ROUTE_STATS = "stats"
        const val ROUTE_SETTINGS = "settings"
        const val ROUTE_FLASHCARDS = "flashcards"
        const val ROUTE_QUIZ = "quiz"
        const val ROUTE_STORY = "story"
    }
}

@Composable
private fun SnapWordRoot(
    app: SnapWordApp,
    speaker: Speaker,
    clipboardSuggestion: String?,
    onUseClipboard: (String) -> Unit,
    onDismissClipboard: () -> Unit,
    startRouteExtra: String?,
    onConsumeStartRoute: () -> Unit
) {
    val container = app.container
    val prefs = container.prefs
    val repo = container.repository
    val settings by prefs.settings.collectAsStateWithLifecycle()
    val stats by remember(settings.dailyGoal) {
        repo.observeDashboardStats(settings.dailyGoal)
    }.collectAsStateWithLifecycle(initialValue = com.snapword.app.domain.DashboardStats(dailyGoal = settings.dailyGoal))
    val isSpeaking by speaker.isSpeaking.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showBottomBar = currentRoute in BOTTOM_TABS.map { it.route }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(FilterMode.ALL) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    val libraryWords by remember(searchQuery, filterMode, selectedTag, settings.sortMode) {
        repo.observeWords(searchQuery, filterMode, selectedTag, settings.sortMode)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var showAddSheet by remember { mutableStateOf(false) }
    var addInitialTab by remember { mutableIntStateOf(0) }
    var editingWord by remember { mutableStateOf<WordEntry?>(null) }

    androidx.compose.runtime.LaunchedEffect(startRouteExtra) {
        if (!startRouteExtra.isNullOrBlank()) {
            navController.navigate(startRouteExtra) { launchSingleTop = true }
            onConsumeStartRoute()
        }
    }

    fun showToastMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
        }
    }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    BOTTOM_TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = MainActivity.ROUTE_STUDY
            ) {
                composable(MainActivity.ROUTE_STUDY) {
                    StudyHomeScreen(
                        stats = stats,
                        settings = settings,
                        clipboardSuggestion = clipboardSuggestion,
                        onUseClipboard = onUseClipboard,
                        onDismissClipboard = onDismissClipboard,
                        onOpenFlashcards = { navController.navigate(MainActivity.ROUTE_FLASHCARDS) },
                        onOpenQuiz = { navController.navigate(MainActivity.ROUTE_QUIZ) },
                        onOpenStory = { navController.navigate(MainActivity.ROUTE_STORY) },
                        onOpenAdd = { tab ->
                            editingWord = null
                            addInitialTab = tab
                            showAddSheet = true
                        },
                        onOpenLibrary = { navigateTab(MainActivity.ROUTE_LIBRARY) },
                        onOpenSettings = { navigateTab(MainActivity.ROUTE_SETTINGS) },
                        onDismissBanner = { prefs.setFreeBannerDismissed(true) }
                    )
                }

                composable(MainActivity.ROUTE_LIBRARY) {
                    LibraryScreen(
                        words = libraryWords,
                        allTags = stats.allTags,
                        query = searchQuery,
                        filter = filterMode,
                        selectedTag = selectedTag,
                        sortMode = settings.sortMode,
                        onQueryChange = { searchQuery = it },
                        onFilterChange = { filterMode = it },
                        onTagChange = { selectedTag = it },
                        onSortChange = { prefs.setSortMode(it) },
                        onSpeak = { speaker.speak(it) },
                        onToggleLearned = { item ->
                            scope.launch { repo.setLearned(item.id, !item.learned) }
                        },
                        onDeleteWithUndo = { item ->
                            scope.launch {
                                repo.deleteWord(item.id)
                                val res = snackbarHostState.showSnackbar(
                                    message = "\"${item.word}\" silindi",
                                    actionLabel = "Geri Al",
                                    duration = SnackbarDuration.Short
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    repo.restoreWord(item)
                                }
                            }
                        },
                        onEditWord = { item ->
                            editingWord = item
                            showAddSheet = true
                        },
                        onOpenAdd = {
                            editingWord = null
                            addInitialTab = 0
                            showAddSheet = true
                        }
                    )
                }

                composable(MainActivity.ROUTE_STATS) {
                    StatsScreen(
                        stats = stats,
                        onSpeak = { speaker.speak(it) }
                    )
                }

                composable(MainActivity.ROUTE_SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        prefs = prefs,
                        repository = repo,
                        offlineDictionary = container.offlineDictionary,
                        onSpeakSample = { speaker.speak(it) },
                        onShowMessage = ::showToastMessage
                    )
                }

                composable(MainActivity.ROUTE_FLASHCARDS) {
                    val vm: FlashcardViewModel = viewModel(factory = FlashcardViewModel.factory(repo, prefs))
                    FlashcardScreen(
                        viewModel = vm,
                        autoSpeak = settings.autoSpeak,
                        onSpeak = { speaker.speak(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(MainActivity.ROUTE_QUIZ) {
                    val vm: QuizViewModel = viewModel(factory = QuizViewModel.factory(repo))
                    QuizScreen(
                        viewModel = vm,
                        onSpeak = { speaker.speak(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(MainActivity.ROUTE_STORY) {
                    val vm: StoryViewModel = viewModel(factory = StoryViewModel.factory(repo, prefs))
                    StoryScreen(
                        viewModel = vm,
                        isSpeaking = isSpeaking,
                        onSpeak = { speaker.speak(it) },
                        onStopSpeak = { speaker.stop() },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddEditWordSheet(
            editingWord = editingWord,
            initialTab = addInitialTab,
            offlineDictionary = container.offlineDictionary,
            pipeline = container.translationPipeline,
            onSpeak = { speaker.speak(it) },
            onUndoQuickSave = { upsert ->
                if (upsert.previous != null) repo.restoreWord(upsert.previous)
                else repo.deleteWord(upsert.id)
            },
            onReSaveQuickWord = { entry ->
                repo.upsertWord(entry, overwriteContent = false, incrementLookup = true)
            },
            onSaveManual = { entry ->
                if (editingWord != null) {
                    repo.updateWordContent(entry)
                } else {
                    val existing = repo.findByWord(entry.word)
                    if (existing != null) false
                    else {
                        repo.upsertWord(entry, overwriteContent = false, incrementLookup = false)
                        showToastMessage("\"${entry.word}\" eklendi.")
                        true
                    }
                }
            },
            onDelete = if (editingWord != null) {
                { item ->
                    repo.deleteWord(item.id)
                    showToastMessage("\"${item.word}\" silindi.")
                }
            } else null,
            onDismiss = {
                showAddSheet = false
                editingWord = null
            }
        )
    }
}
```

## `app/src/main/java/com/snapword/app/ui/popup/ProcessTextActivity.kt`
```kotlin
package com.snapword.app.ui.popup

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.snapword.app.SnapWordApp
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.domain.Speaker
import com.snapword.app.domain.TextTokenizer
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.components.CefrBadge
import com.snapword.app.ui.components.PillBadge
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.ui.theme.SnapWordTheme
import kotlinx.coroutines.launch

/**
 * Herhangi bir uygulamada kelime seçilince, paylaşıldığında veya Quick Settings Tile'a dokunulduğunda
 * açılan transparan Compose Bottom Sheet popup.
 * - Uzun WhatsApp/Instagram mesajlarını tıklanabilir kelime chip'lerine böler.
 * - Android 10+ pano okuma kuralına uyarak pencere odağı kazanınca panoyu okur.
 */
class ProcessTextActivity : ComponentActivity() {

    private lateinit var speaker: Speaker
    private var incomingText by mutableStateOf("")
    private var pendingClipboardRead by mutableStateOf(false)
    private var clipboardChecked by mutableStateOf(false)
    private var triggerCounter by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as SnapWordApp).container
        speaker = Speaker(this) { container.prefs.settings.value.speechRate }
        handleIncomingIntent(intent)

        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle()
            SnapWordTheme(themeMode = settings.themeMode, updateSystemBars = false) {
                PopupSheetContent(
                    rawInput = incomingText,
                    triggerKey = triggerCounter,
                    waitingForClipboard = pendingClipboardRead && !clipboardChecked,
                    autoSave = settings.autoSave,
                    autoSpeak = settings.autoSpeak,
                    app = application as SnapWordApp,
                    onSpeak = { speaker.speak(it) },
                    onDismiss = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && pendingClipboardRead) {
            pendingClipboardRead = false
            val clipText = readClipboardText()
            if (clipText.isNotBlank()) {
                incomingText = clipText
                triggerCounter++
            }
            clipboardChecked = true
        }
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == ACTION_CLIPBOARD_POPUP) {
            incomingText = ""
            pendingClipboardRead = true
            clipboardChecked = false
            triggerCounter++
            return
        }
        val text = when (intent.action) {
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            else -> intent.getStringExtra(EXTRA_INITIAL_TEXT)
                ?: intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        }.trim()
        pendingClipboardRead = false
        clipboardChecked = true
        incomingText = text
        triggerCounter++
    }

    private fun readClipboardText(): String = runCatching {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@runCatching ""
        val clip = cm.primaryClip ?: return@runCatching ""
        if (clip.itemCount <= 0) return@runCatching ""
        clip.getItemAt(0).coerceToText(this)?.toString()?.trim().orEmpty()
    }.getOrDefault("")

    companion object {
        const val ACTION_CLIPBOARD_POPUP = "com.snapword.app.ACTION_CLIPBOARD_POPUP"
        const val EXTRA_INITIAL_TEXT = "extra_initial_text"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopupSheetContent(
    rawInput: String,
    triggerKey: Int,
    waitingForClipboard: Boolean,
    autoSave: Boolean,
    autoSpeak: Boolean,
    app: SnapWordApp,
    onSpeak: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val container = app.container
    val scope = rememberCoroutineScope()
    val colors = SnapTheme.colors

    val pickableWords = remember(rawInput) {
        if (TextTokenizer.shouldOfferWordPicker(rawInput)) TextTokenizer.extractPickableWords(rawInput)
        else emptyList()
    }
    var activeQuery by remember(rawInput, triggerKey) {
        mutableStateOf(if (pickableWords.isEmpty()) rawInput.trim() else "")
    }
    var manualBoxText by remember(triggerKey) { mutableStateOf("") }
    var event by remember { mutableStateOf<LookupEvent?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var savedManually by remember { mutableStateOf(false) }
    var undone by remember { mutableStateOf(false) }
    var lastUpsert by remember { mutableStateOf<UpsertResult?>(null) }
    var spokenKey by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    LaunchedEffect(activeQuery, triggerKey, refreshKey) {
        val q = activeQuery.trim()
        if (q.isEmpty()) {
            event = null
            return@LaunchedEffect
        }
        savedManually = false
        undone = false
        lastUpsert = null
        event = LookupEvent.Loading(q)
        container.translationPipeline.lookupAndEnrich(
            rawText = q,
            forceRefresh = refreshKey > 0,
            autoSave = autoSave
        ).collect { incoming ->
            event = incoming
            if (incoming is LookupEvent.Ready) {
                incoming.upsertResult?.let { lastUpsert = it }
                val currentSpeakKey = "$triggerKey:$q"
                if (autoSpeak && spokenKey != currentSpeakKey) {
                    spokenKey = currentSpeakKey
                    onSpeak(incoming.entry.word)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .background(colors.cardBorder, RoundedCornerShape(999.dp))
                            .align(Alignment.CenterHorizontally)
                    )

                    // Multi-word picker strip for copied WhatsApp / Instagram messages
                    if (pickableWords.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mesajdan kelime seç",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            pickableWords.forEach { token ->
                                FilterChip(
                                    selected = activeQuery.equals(token, ignoreCase = true),
                                    onClick = {
                                        refreshKey = 0
                                        activeQuery = token
                                    },
                                    label = { Text(token) }
                                )
                            }
                            FilterChip(
                                selected = activeQuery == rawInput.trim(),
                                onClick = {
                                    refreshKey = 0
                                    activeQuery = rawInput.trim()
                                },
                                label = { Text("Tümünü çevir") }
                            )
                        }
                    }

                    // Empty clipboard / inline manual quick input
                    if (waitingForClipboard) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text("Pano kontrol ediliyor...", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else if (pickableWords.isEmpty() && activeQuery.isBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SnapWord Hızlı Çeviri",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                            }
                        }
                        Text(
                            text = "Panoda uygun metin bulunamadı. Çevirmek istediğin kelimeyi veya mesajı yaz:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = manualBoxText,
                            onValueChange = { manualBoxText = it },
                            placeholder = { Text("Örn: resilient, give up...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileButton(
                            onClick = {
                                if (manualBoxText.isNotBlank()) {
                                    refreshKey = 0
                                    activeQuery = manualBoxText.trim()
                                }
                            },
                            enabled = manualBoxText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Çevir & Kaydet")
                        }
                    }

                    // Active lookup state
                    when (val state = event) {
                        null -> Unit
                        is LookupEvent.Loading -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                                Column {
                                    Text(text = state.query, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "Çevriliyor...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is LookupEvent.Error -> {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.dangerRed
                            )
                            TactileButton(onClick = { refreshKey++ }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Tekrar Dene")
                            }
                        }

                        is LookupEvent.Ready -> {
                            val entry = state.entry
                            PopupWordBody(
                                entry = entry,
                                source = state.source,
                                isEnriching = state.isEnriching,
                                enrichmentNote = state.enrichmentNote,
                                autoSave = autoSave,
                                savedManually = savedManually,
                                undone = undone,
                                showCloseIcon = pickableWords.isEmpty(),
                                onSpeak = onSpeak,
                                onRefresh = { refreshKey++ },
                                onSaveManual = {
                                    scope.launch {
                                        val res = container.repository.upsertWord(
                                            entry = entry,
                                            overwriteContent = false,
                                            incrementLookup = true
                                        )
                                        lastUpsert = res
                                        savedManually = true
                                        undone = false
                                    }
                                },
                                onUndo = {
                                    val u = lastUpsert ?: return@PopupWordBody
                                    scope.launch {
                                        if (u.previous != null) {
                                            container.repository.restoreWord(u.previous)
                                        } else {
                                            container.repository.deleteWord(u.id)
                                        }
                                        undone = true
                                        savedManually = false
                                    }
                                },
                                onDismiss = onDismiss
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupWordBody(
    entry: WordEntry,
    source: LookupSource,
    isEnriching: Boolean,
    enrichmentNote: String?,
    autoSave: Boolean,
    savedManually: Boolean,
    undone: Boolean,
    showCloseIcon: Boolean,
    onSpeak: (String) -> Unit,
    onRefresh: () -> Unit,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SnapTheme.colors
    val examples = remember(entry.exampleEn, entry.exampleTr) { WordFormat.examples(entry) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = entry.word,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                if (entry.level.isNotBlank()) CefrBadge(entry.level)
            }
            val meta = WordFormat.meta(entry)
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = { onSpeak(entry.word) }) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onRefresh) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Yenile")
        }
        if (showCloseIcon) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PillBadge(
            text = source.badge,
            backgroundColor = if (source == LookupSource.AI) colors.violetSoftBg else colors.softAccentBg,
            contentColor = if (source == LookupSource.AI) colors.violetAccent else MaterialTheme.colorScheme.primary
        )
        if (isEnriching) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                Text(
                    text = "AI ile zenginleştiriliyor...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (!enrichmentNote.isNullOrBlank()) {
            Text(
                text = enrichmentNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Text(
        text = entry.turkish,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary
    )

    if (examples.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            examples.forEach { ex ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ex.en,
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic)
                            )
                            if (ex.tr.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = ex.tr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onSpeak(ex.en) }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Örneği seslendir",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val extra = WordFormat.extra(entry)
    if (extra.isNotBlank()) {
        Text(
            text = extra,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Spacer(Modifier.height(2.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (autoSave || savedManually) {
            if (!undone) {
                TactileSecondaryButton(onClick = onUndo, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Geri Al")
                }
            } else {
                TactileButton(onClick = onSaveManual, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Tekrar Kaydet")
                }
            }
            TactileButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text(if (undone) "Kapat" else "Kaydedildi ✓")
            }
        } else {
            TactileSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text("Kapat")
            }
            TactileButton(onClick = onSaveManual, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Defterime Kaydet")
            }
        }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/popup/SnapWordTileService.kt`
```kotlin
package com.snapword.app.ui.popup

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * WhatsApp, Instagram gibi metin seçilemeyen uygulamalarda:
 * mesajı kopyala → bildirim panelini indir → "SnapWord Çevir" karesine dokun!
 */
class SnapWordTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "SnapWord Çevir"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, ProcessTextActivity::class.java).apply {
            action = ProcessTextActivity.ACTION_CLIPBOARD_POPUP
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                4301,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            startActivityAndCollapseLegacy(intent)
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startActivityAndCollapseLegacy(intent: Intent) {
        // Guarded strictly by SDK_INT < UPSIDE_DOWN_CAKE (API 34)
        startActivityAndCollapse(intent)
    }
}
```
