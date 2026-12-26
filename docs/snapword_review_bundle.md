# SnapWord v5.0 — Architecture & Core Source Bundle

> Bu dosya yalnızca mimari inceleme ve tavsiye almak için çekirdek kaynak kodlarını içerir.
> `app/debug.keystore`, `local.properties` ve ikili sözlük verisi (`snapword_dict.db.bin`) güvenlik ve boyut nedeniyle hariç tutulmuştur.

## Stack Summary
- **Package:** `com.snapword.app` (Android minSdk 26, compileSdk/targetSdk 35, R8 enabled on release, `SourceFile,LineNumberTable` kept for `CrashLog`)
- **UI:** Jetpack Compose + Material 3 (4-tab NavigationBar, SYSTEM/LIGHT/DARK/AMOLED themes, `Bugünkü 5 dakikan` `DailySessionScreen`, compact `StudyHomeScreen`, `TurkishChoices`, `AutoBackupCard`, `CrashLogCard`)
- **Study Engine:** Pure-Kotlin `domain/study/` (`SessionPlanner`, `QuestionFactory`, `ClozeBuilder`, `AnswerChecker`), `DailySessionViewModel`, 6 question modes (meaning/word/cloze choice, typed cloze/word, self fallback)
- **Persistence:** Room v3 with exported schemas (`1.json`, `2.json`, `3.json`) + `MIGRATION_1_2` + `MIGRATION_2_3` + FTS4 + lossless `BackupManager` JSON v4 + weekly verified SAF `AutoBackupWorker` (keeps last 4)
- **Dictionary:** Bundled Wiktionary + Tatoeba SQLite (`OfflineDictionary`), <5 ms English lookup unchanged, Turkish multi-candidate `turkishCandidates` boundary search + `TurkishRanker`
- **Network & Security:** Cancellable OkHttp `await()` + `GeminiTranslator`, Android Keystore AES-256-GCM (`SecretStore`), privacy-safe `ClipboardReader`, local-only `CrashLog`
- **Background:** WorkManager (`DailyReminderWorker` targeting `ROUTE_SESSION`, `EnrichWordWorker`, chained `EnrichSweepWorker`, `AutoBackupWorker`), Quick Settings Tile, Home Widget

## Included Files
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/xml/backup_rules.xml`
- `app/src/main/res/xml/data_extraction_rules.xml`
- `app/proguard-rules.pro`
- `app/src/main/java/com/snapword/app/SnapWordApp.kt`
- `app/src/main/java/com/snapword/app/di/AppContainer.kt`
- `app/src/main/java/com/snapword/app/util/CrashLog.kt`
- `app/src/main/java/com/snapword/app/domain/WordEntry.kt`
- `app/src/main/java/com/snapword/app/domain/Srs.kt`
- `app/src/main/java/com/snapword/app/domain/SearchFold.kt`
- `app/src/main/java/com/snapword/app/domain/TurkishRanker.kt`
- `app/src/main/java/com/snapword/app/domain/WordFormat.kt`
- `app/src/main/java/com/snapword/app/domain/JsonExt.kt`
- `app/src/main/java/com/snapword/app/domain/TextTokenizer.kt`
- `app/src/main/java/com/snapword/app/domain/BackupManager.kt`
- `app/src/main/java/com/snapword/app/domain/study/StudyModels.kt`
- `app/src/main/java/com/snapword/app/domain/study/SessionPlanner.kt`
- `app/src/main/java/com/snapword/app/domain/study/ClozeBuilder.kt`
- `app/src/main/java/com/snapword/app/domain/study/AnswerChecker.kt`
- `app/src/main/java/com/snapword/app/domain/study/QuestionFactory.kt`
- `app/src/main/java/com/snapword/app/data/local/WordEntity.kt`
- `app/src/main/java/com/snapword/app/data/local/WordFtsEntity.kt`
- `app/src/main/java/com/snapword/app/data/local/ReviewLogEntity.kt`
- `app/src/main/java/com/snapword/app/data/local/SnapWordDatabase.kt`
- `app/src/main/java/com/snapword/app/data/local/WordDao.kt`
- `app/src/main/java/com/snapword/app/data/local/OfflineDictionary.kt`
- `app/src/main/java/com/snapword/app/data/local/SecretStore.kt`
- `app/src/main/java/com/snapword/app/data/local/PrefsStore.kt`
- `app/src/main/java/com/snapword/app/data/repository/WordRepository.kt`
- `app/src/main/java/com/snapword/app/data/repository/TranslationPipeline.kt`
- `app/src/main/java/com/snapword/app/data/remote/HttpClientFactory.kt`
- `app/src/main/java/com/snapword/app/data/remote/OkHttpExt.kt`
- `app/src/main/java/com/snapword/app/data/remote/GeminiTranslator.kt`
- `app/src/main/java/com/snapword/app/data/remote/FreeTranslator.kt`
- `app/src/main/java/com/snapword/app/worker/EnrichWordWorker.kt`
- `app/src/main/java/com/snapword/app/worker/EnrichSweepWorker.kt`
- `app/src/main/java/com/snapword/app/worker/DailyReminderWorker.kt`
- `app/src/main/java/com/snapword/app/worker/AutoBackupWorker.kt`
- `app/src/main/java/com/snapword/app/widget/WordWidgetProvider.kt`
- `app/src/main/java/com/snapword/app/ui/theme/Theme.kt`
- `app/src/main/java/com/snapword/app/ui/MainActivity.kt`
- `app/src/main/java/com/snapword/app/ui/components/AddEditWordSheet.kt`
- `app/src/main/java/com/snapword/app/ui/components/V5Cards.kt`
- `app/src/main/java/com/snapword/app/ui/screens/MainViewModels.kt`
- `app/src/main/java/com/snapword/app/ui/screens/StudyHomeScreen.kt`
- `app/src/main/java/com/snapword/app/ui/screens/DailySessionViewModel.kt`
- `app/src/main/java/com/snapword/app/ui/screens/DailySessionScreen.kt`
- `app/src/main/java/com/snapword/app/ui/screens/SettingsScreen.kt`
- `app/src/main/java/com/snapword/app/ui/screens/FlashcardScreen.kt`
- `app/src/main/java/com/snapword/app/ui/popup/ClipboardReader.kt`
- `app/src/main/java/com/snapword/app/ui/popup/LookupViewModel.kt`
- `app/src/main/java/com/snapword/app/ui/popup/ProcessTextActivity.kt`
- `app/src/main/java/com/snapword/app/ui/popup/SnapWordTileService.kt`
- `app/src/test/java/com/snapword/app/SnapWordDatabaseMigrationTest.kt`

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
        versionCode = 700 + runNumber
        versionName = if (runNumber > 0) "5.0.$runNumber" else "5.0"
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
            isMinifyEnabled = true
            isShrinkResources = true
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

gradle.taskGraph.whenReady {
    val releaseTasks = setOf("assembleRelease", "bundleRelease", "packageRelease", "packageReleaseBundle")
    val buildingRelease = allTasks.any { it.name in releaseTasks }
    if (buildingRelease && android.signingConfigs.findByName("release") == null) {
        throw GradleException("Release build requires SIGNING_KEYSTORE_PATH and signing credentials.")
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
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
    testImplementation("androidx.room:room-testing:2.6.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("org.robolectric:robolectric:4.14.1")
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

## `app/src/main/res/xml/backup_rules.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<full-backup-content>
    <exclude domain="sharedpref" path="snapword_prefs.xml" />
    <exclude domain="sharedpref" path="snapword_secrets.xml" />
</full-backup-content>
```

## `app/src/main/res/xml/data_extraction_rules.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<data-extraction-rules>
    <cloud-backup>
        <exclude domain="sharedpref" path="snapword_prefs.xml" />
        <exclude domain="sharedpref" path="snapword_secrets.xml" />
    </cloud-backup>
    <device-transfer>
        <exclude domain="sharedpref" path="snapword_prefs.xml" />
        <exclude domain="sharedpref" path="snapword_secrets.xml" />
    </device-transfer>
</data-extraction-rules>
```

## `app/proguard-rules.pro`
```text
# Paylaşılan hata kaydında satır numaraları okunabilsin
-keepattributes SourceFile,LineNumberTable

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.snapword.app.**$$serializer { *; }
-keepclassmembers class com.snapword.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.snapword.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database, DAOs, and Entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class com.snapword.app.** { *; }
-keep @androidx.room.Dao interface com.snapword.app.** { *; }
-dontwarn androidx.room.paging.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# WorkManager Workers
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Android Components (Widget & TileService)
-keep class com.snapword.app.widget.WordWidgetProvider { *; }
-keep class com.snapword.app.ui.popup.SnapWordTileService { *; }
```

## `app/src/main/java/com/snapword/app/SnapWordApp.kt`
```kotlin
package com.snapword.app

import android.app.Application
import android.util.Log
import com.snapword.app.di.AppContainer
import com.snapword.app.util.CrashLog
import com.snapword.app.worker.EnrichSweepWorker
import com.snapword.app.worker.ReminderScheduler
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SnapWordApp : Application() {
    lateinit var container: AppContainer
        private set

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("SnapWordApp", "Background startup error", throwable)
    }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        container = AppContainer(this)
        appScope.launch {
            runCatching { container.offlineDictionary.warmUp() }
                .onFailure { Log.e("SnapWordApp", "Dictionary warm-up failed", it) }
            if (container.prefs.settings.value.onlineEnrichment) {
                val hasPending = runCatching {
                    container.repository.getPendingWordIds(
                        before = System.currentTimeMillis() - EnrichSweepWorker.GRACE_PERIOD_MS,
                        limit = 1
                    ).isNotEmpty()
                }.onFailure {
                    Log.e("SnapWordApp", "Pending sweep lookup failed", it)
                }.getOrDefault(false)
                if (hasPending) {
                    EnrichSweepWorker.enqueue(this@SnapWordApp, includeRecent = false)
                }
            }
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
import androidx.room.withTransaction
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.local.SecretStore
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.data.repository.TransactionRunner
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.widget.WordWidgetProvider
import com.snapword.app.worker.EnrichSweepWorker
import com.snapword.app.worker.EnrichWordWorker

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val secretStore: SecretStore by lazy { SecretStore(appContext) }
    val prefs: PrefsStore by lazy { PrefsStore(appContext, secretStore) }
    val database: SnapWordDatabase by lazy { SnapWordDatabase.getInstance(appContext) }
    val offlineDictionary: OfflineDictionary by lazy { OfflineDictionary(appContext) }
    val repository: WordRepository by lazy {
        WordRepository(
            dao = database.wordDao(),
            txRunner = object : TransactionRunner {
                override suspend fun <T> run(block: suspend () -> T): T =
                    database.withTransaction { block() }
            },
            onWidgetRefresh = { WordWidgetProvider.requestUpdate(appContext) }
        )
    }
    val translationPipeline: TranslationPipeline by lazy {
        TranslationPipeline(
            repository = repository,
            offlineDictionary = offlineDictionary,
            prefs = prefs,
            onScheduleDeferredEnrich = { wordId -> EnrichWordWorker.enqueue(appContext, wordId) },
            onScheduleDelayedSweep = { EnrichSweepWorker.enqueueDelayed(appContext) }
        )
    }
}
```

## `app/src/main/java/com/snapword/app/util/CrashLog.kt`
```kotlin
package com.snapword.app.util

import android.content.Context
import android.os.Build
import com.snapword.app.BuildConfig
import java.io.File
import java.util.Date

/** Son çökmeyi cihazda saklar. Hiçbir yere kendiliğinden göndermez ve yedeğe girmez. */
object CrashLog {
    private const val FILE_NAME = "last_crash.txt"
    private const val MAX_CHARS = 20_000

    fun install(context: Context) {
        val file = file(context)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val header = "SnapWord ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                    "Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}\n${Date()}\n\n"
                file.writeText((header + error.stackTraceToString()).take(MAX_CHARS))
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun read(context: Context): String? =
        runCatching { file(context).takeIf { it.exists() }?.readText() }.getOrNull()?.takeIf { it.isNotBlank() }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    private fun file(context: Context) = File(context.applicationContext.noBackupFilesDir, FILE_NAME)
}
```

## `app/src/main/java/com/snapword/app/domain/WordEntry.kt`
```kotlin
package com.snapword.app.domain

import java.time.LocalDate

enum class FilterMode(val label: String) {
    ALL("Tümü"),
    DUE("Tekrar"),
    LEARNING("Öğreniliyor"),
    LEARNED("Öğrenildi")
}

enum class SortMode(val label: String) {
    RECENT("En yeni"),
    ALPHABETIC("Alfabetik (A-Z)"),
    MOST_LOOKED("En çok bakılan"),
    DUE_SOON("Tekrar zamanı yakın"),
    HARDEST("En çok zorlanılan")
}

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu"),
    AMOLED("AMOLED")
}

data class WordEntry(
    val id: Long = 0L,
    val word: String,
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val turkish: String,
    val exampleEn: String = "",
    val exampleTr: String = "",
    val synonyms: String = "",
    val antonyms: String = "",
    val level: String = "",
    val note: String = "",
    val tags: String = "",
    val learned: Boolean = false,
    val lookupCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val srsInterval: Int = 0,
    val srsEase: Double = Srs.DEFAULT_EASE,
    val srsReps: Int = 0,
    val dueAt: Long = System.currentTimeMillis(),
    val lastReviewedAt: Long = 0L,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val contextSentence: String = "",
    val suspended: Boolean = false,
    val enrichState: String = ENRICH_DONE
) {
    val isDue: Boolean get() = !suspended && dueAt <= System.currentTimeMillis()

    fun tagList(): List<String> = WordFormat.tagList(tags)

    companion object {
        const val ENRICH_PENDING = "PENDING"
        const val ENRICH_DONE = "DONE"
        const val ENRICH_FAILED = "FAILED"
    }
}

data class UpsertResult(
    val id: Long,
    val lookupCount: Int,
    val wasExisting: Boolean,
    val previous: WordEntry? = null
)

data class ImportStats(
    val added: Int,
    val updated: Int,
    val skipped: Int,
    val reviewsAdded: Int = 0
)

data class DayActivity(
    val date: LocalDate,
    val count: Int
)

data class DashboardStats(
    val total: Int = 0,
    val learned: Int = 0,
    val due: Int = 0,
    val streak: Int = 0,
    val todayCount: Int = 0,
    val dailyGoal: Int = 10,
    val totalReviews: Int = 0,
    val correctReviews: Int = 0,
    val last7Days: List<DayActivity> = emptyList(),
    val mostLooked: List<WordEntry> = emptyList(),
    val hardest: List<WordEntry> = emptyList(),
    val allTags: List<String> = emptyList()
) {
    val accuracyPct: Int
        get() = if (totalReviews <= 0) 0 else ((correctReviews * 100.0) / totalReviews).toInt().coerceIn(0, 100)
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
                    1 -> max(3, entry.srsInterval + 1)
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
        if (entry.suspended) return "Askıda"
        val diff = entry.dueAt - now
        if (diff <= 0) return "Tekrar zamanı"
        if (entry.learned) return "Öğrenildi"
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

## `app/src/main/java/com/snapword/app/domain/TurkishRanker.kt`
```kotlin
package com.snapword.app.domain

/** Türkçe aramada adayları sıralar: aranan sözcük, anlam listesinde ne kadar öndeyse o kadar iyidir. */
object TurkishRanker {
    fun <T> rank(
        query: String,
        hits: List<T>,
        limit: Int = 6,
        word: (T) -> String,
        turkish: (T) -> String,
        hasExample: (T) -> Boolean
    ): List<T> {
        val key = SearchFold.fold(query).trim()
        fun score(hit: T): Int {
            val meanings = turkish(hit).split(',', ';').map { SearchFold.fold(it).trim() }
            val position = meanings.indexOf(key).takeIf { it >= 0 } ?: NOT_EXACT
            val multiWord = if (word(hit).trim().contains(' ')) 2 else 0
            return position * 4 + multiWord + if (hasExample(hit)) 0 else 1
        }
        return hits.distinctBy { SearchFold.normalizeKey(word(it)) }
            .sortedWith(compareBy({ score(it) }, { word(it).length }))
            .take(limit)
    }

    private const val NOT_EXACT = 20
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

    /**
     * Picks exampleEn and exampleTr atomically as a pair so a new English example
     * with a missing Turkish translation is never paired with an unrelated old Turkish line.
     */
    private fun pickExamples(p: WordEntry, s: WordEntry): Pair<String, String> {
        val pEn = p.exampleEn.trim()
        val pTr = p.exampleTr.trim()
        val sEn = s.exampleEn.trim()
        val sTr = s.exampleTr.trim()
        return when {
            pEn.isEmpty() -> sEn to sTr
            pTr.isEmpty() && pEn == sEn -> pEn to sTr
            else -> pEn to pTr
        }
    }

    fun mergeWordFields(base: WordEntry, enrichment: WordEntry, preferEnrichment: Boolean = true): WordEntry {
        fun pick(primary: String, secondary: String) = primary.trim().ifEmpty { secondary.trim() }
        val primary = if (preferEnrichment) enrichment else base
        val secondary = if (preferEnrichment) base else enrichment
        val (exEn, exTr) = pickExamples(primary, secondary)
        return base.copy(
            word = pick(primary.word, secondary.word),
            phonetic = pick(primary.phonetic, secondary.phonetic),
            partOfSpeech = pick(primary.partOfSpeech, secondary.partOfSpeech),
            turkish = pick(primary.turkish, secondary.turkish),
            exampleEn = exEn,
            exampleTr = exTr,
            synonyms = pick(primary.synonyms, secondary.synonyms),
            antonyms = pick(primary.antonyms, secondary.antonyms),
            level = pick(primary.level, secondary.level),
            contextSentence = pick(primary.contextSentence, secondary.contextSentence),
            tags = mergeTags(base.tags, enrichment.tags)
        )
    }
}
```

## `app/src/main/java/com/snapword/app/domain/JsonExt.kt`
```kotlin
package com.snapword.app.domain

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

fun JsonObject.optString(key: String): String =
    (this[key] as? JsonPrimitive)
        ?.takeIf { it !is JsonNull }
        ?.content
        ?.trim()
        ?.takeIf { it != "null" }
        .orEmpty()

/** Preserves literal `"null"` string values (e.g., the English word "null") while skipping JSON `null`. */
fun JsonObject.optRawString(key: String): String =
    (this[key] as? JsonPrimitive)
        ?.takeIf { it !is JsonNull }
        ?.content
        ?.trim()
        .orEmpty()

fun JsonObject.optBoolean(key: String, default: Boolean): Boolean =
    (this[key] as? JsonPrimitive)?.booleanOrNull ?: default

fun JsonObject.optInt(key: String, default: Int): Int =
    (this[key] as? JsonPrimitive)?.intOrNull ?: default

fun JsonObject.optLong(key: String, default: Long): Long =
    (this[key] as? JsonPrimitive)?.longOrNull ?: default

fun JsonObject.optDouble(key: String, default: Double): Double =
    (this[key] as? JsonPrimitive)?.doubleOrNull ?: default
```

## `app/src/main/java/com/snapword/app/domain/TextTokenizer.kt`
```kotlin
package com.snapword.app.domain

/**
 * WhatsApp/Instagram mesajı veya pano metninden seçilebilir kelimeleri ayıklar,
 * gizlilik dostu tek-cümle bağlam çıkarır ve pano içeriğini denetler.
 */
object TextTokenizer {
    private val URL_REGEX = Regex("(https?://|www\\.)\\S+", RegexOption.IGNORE_CASE)
    private val EMAIL_REGEX = Regex("^[\\w.+-]+@[\\w.-]+\\.[a-z]{2,}$", RegexOption.IGNORE_CASE)
    private val INLINE_EMAIL_REGEX = Regex("[\\w.+-]+@[\\w.-]+\\.[a-z]{2,}", RegexOption.IGNORE_CASE)
    private val PHONE_OR_LONG_NUM_REGEX = Regex("\\+?\\d[\\d\\s\\-]{4,}\\d")
    private val MANY_DIGITS_REGEX = Regex("\\d{5,}")
    private val SENTENCE_SPLIT_REGEX = Regex("(?<=[.!?…])\\s+|\\r?\\n+")
    private val WORD_TOKEN_REGEX = Regex("[A-Za-zçğıöşüÇĞİÖŞÜ]+(?:'[A-Za-z]+)?")

    fun normalize(raw: String): String =
        raw.replace('’', '\'')
            .replace('‘', '\'')
            .replace('ʼ', '\'')
            .replace(Regex("\\s+"), " ")
            .trim()

    fun shouldOfferWordPicker(raw: String): Boolean {
        val tokens = extractPickableWords(raw)
        return tokens.size >= 3
    }

    fun extractPickableWords(raw: String, maxCount: Int = 28): List<String> {
        val normalized = normalize(raw)
        if (normalized.isEmpty()) return emptyList()
        val clean = INLINE_EMAIL_REGEX.replace(URL_REGEX.replace(normalized, " "), " ")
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

    /**
     * Mesajdan yalnızca [token] kelimesinin geçtiği tek cümleyi çıkarır;
     * URL, e-posta ve uzun sayı dizilerini (telefon/kod/IBAN) maskeler.
     */
    fun sentenceContaining(raw: String, token: String, maxLen: Int = 180): String {
        val cleanToken = normalize(token)
        if (cleanToken.isEmpty() || raw.isBlank()) return ""

        val cleanedRaw = raw
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace('ʼ', '\'')
            .let { URL_REGEX.replace(it, "[…]") }
            .let { INLINE_EMAIL_REGEX.replace(it, "[…]") }
            .let { PHONE_OR_LONG_NUM_REGEX.replace(it, "[…]") }
            .let { MANY_DIGITS_REGEX.replace(it, "[…]") }

        val sentences = cleanedRaw
            .split(SENTENCE_SPLIT_REGEX)
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotEmpty() }

        val boundaryRegex = Regex("(?i)(?<!\\p{L})${Regex.escape(cleanToken)}(?!\\p{L})")
        val matched = sentences.firstOrNull { boundaryRegex.containsMatchIn(it) } ?: return ""

        if (matched.length <= maxLen) return matched
        val match = boundaryRegex.find(matched) ?: return ""
        val center = (match.range.first + match.range.last + 1) / 2
        val start = (center - maxLen / 2).coerceIn(0, matched.length - maxLen)
        val end = (start + maxLen).coerceAtMost(matched.length)
        val window = matched.substring(start, end).trim()
        return (if (start > 0) "…" else "") + window + (if (end < matched.length) "…" else "")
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

## `app/src/main/java/com/snapword/app/domain/BackupManager.kt`
```kotlin
package com.snapword.app.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray

/**
 * Kelime defterini JSON (v4 tam yedek), CSV, Anki TSV ve düz metin olarak dışa/içe aktarır.
 * Tamamen pure Kotlin + kotlinx.serialization kullanır.
 */
data class BackupReview(
    val word: String,
    val reviewedAt: Long,
    val correct: Boolean,
    val kind: String = "review",
    val grade: String = "",
    val prevInterval: Int = 0,
    val ease: Double = Srs.DEFAULT_EASE
)

data class ParsedBackup(
    val words: List<WordEntry>,
    val reviews: List<BackupReview> = emptyList()
)

object BackupManager {

    private const val BACKUP_VERSION = 4

    private val VALID_ENRICH_STATES = setOf(
        WordEntry.ENRICH_PENDING,
        WordEntry.ENRICH_DONE,
        WordEntry.ENRICH_FAILED
    )

    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Serializable
    private data class BackupWordDto(
        val word: String,
        val phonetic: String = "",
        val partOfSpeech: String = "",
        val turkish: String,
        val exampleEn: String = "",
        val exampleTr: String = "",
        val synonyms: String = "",
        val antonyms: String = "",
        val level: String = "",
        val note: String = "",
        val tags: String = "",
        val learned: Boolean = false,
        val lookupCount: Int = 1,
        val createdAt: Long = 0L,
        val updatedAt: Long = 0L,
        val srsInterval: Int = 0,
        val srsEase: Double = Srs.DEFAULT_EASE,
        val srsReps: Int = 0,
        val dueAt: Long = 0L,
        val lastReviewedAt: Long = 0L,
        val correctCount: Int = 0,
        val wrongCount: Int = 0,
        val contextSentence: String = "",
        val suspended: Boolean = false,
        val enrichState: String = WordEntry.ENRICH_DONE
    )

    @Serializable
    private data class BackupReviewDto(
        val word: String,
        val reviewedAt: Long,
        val correct: Boolean,
        val kind: String = "review",
        val grade: String = "",
        val prevInterval: Int = 0,
        val ease: Double = Srs.DEFAULT_EASE
    )

    @Serializable
    private data class BackupEnvelopeDto(
        val version: Int = BACKUP_VERSION,
        val exportedAt: Long,
        val words: List<BackupWordDto>,
        val reviews: List<BackupReviewDto> = emptyList()
    )

    fun exportJson(
        words: List<WordEntry>,
        reviews: List<BackupReview> = emptyList(),
        now: Long = System.currentTimeMillis()
    ): String {
        val dto = BackupEnvelopeDto(
            version = BACKUP_VERSION,
            exportedAt = now,
            words = words.map { w ->
                BackupWordDto(
                    word = w.word,
                    phonetic = w.phonetic,
                    partOfSpeech = w.partOfSpeech,
                    turkish = w.turkish,
                    exampleEn = w.exampleEn,
                    exampleTr = w.exampleTr,
                    synonyms = w.synonyms,
                    antonyms = w.antonyms,
                    level = w.level,
                    note = w.note,
                    tags = w.tags,
                    learned = w.learned,
                    lookupCount = w.lookupCount,
                    createdAt = w.createdAt,
                    updatedAt = w.updatedAt,
                    srsInterval = w.srsInterval,
                    srsEase = w.srsEase,
                    srsReps = w.srsReps,
                    dueAt = w.dueAt,
                    lastReviewedAt = w.lastReviewedAt,
                    correctCount = w.correctCount,
                    wrongCount = w.wrongCount,
                    contextSentence = w.contextSentence,
                    suspended = w.suspended,
                    enrichState = w.enrichState
                )
            },
            reviews = reviews.map { r ->
                BackupReviewDto(
                    word = r.word,
                    reviewedAt = r.reviewedAt,
                    correct = r.correct,
                    kind = r.kind,
                    grade = r.grade,
                    prevInterval = r.prevInterval,
                    ease = r.ease
                )
            }
        )
        return prettyJson.encodeToString(dto)
    }

    /** v1/v2/v3/v4 nesne (`{ "words": [...], "reviews": [...] }`) veya doğrudan dizi (`[...]`) JSON yedeğini okur. */
    fun parseBackup(json: String, now: Long = System.currentTimeMillis()): ParsedBackup {
        val trimmed = json.trim().removePrefix("\uFEFF")
        val element = runCatching { prettyJson.parseToJsonElement(trimmed) }
            .getOrElse { throw IllegalArgumentException("Geçersiz JSON yedek dosyası.") }

        val legacy = (element as? JsonObject)?.optInt("version", 1)?.let { it < 3 } ?: true

        val arr: JsonArray = when (element) {
            is JsonObject -> element["words"]?.jsonArray
                ?: throw IllegalArgumentException("Yedek dosyasında 'words' alanı bulunamadı.")
            is JsonArray -> element
            else -> throw IllegalArgumentException("Geçersiz JSON yedek dosyası.")
        }

        val words = mutableListOf<WordEntry>()
        for (item in arr) {
            val obj = item as? JsonObject ?: continue
            val word = obj.optRawString("word")
            val turkish = obj.optRawString("turkish")
            if (word.isEmpty() || turkish.isEmpty()) continue
            val ease = obj.optDouble("srsEase", Srs.DEFAULT_EASE)
                .takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE
            val enrichState = obj.optRawString("enrichState")
                .takeIf { it in VALID_ENRICH_STATES } ?: WordEntry.ENRICH_DONE
            val learned = obj.optBoolean("learned", false)
            val reps = obj.optInt("srsReps", 0).coerceAtLeast(0)
            val due = obj.optLong("dueAt", now)
            words.add(
                WordEntry(
                    word = word,
                    phonetic = obj.optRawString("phonetic"),
                    partOfSpeech = obj.optRawString("partOfSpeech"),
                    turkish = turkish,
                    exampleEn = obj.optRawString("exampleEn"),
                    exampleTr = obj.optRawString("exampleTr"),
                    synonyms = obj.optRawString("synonyms"),
                    antonyms = obj.optRawString("antonyms"),
                    level = obj.optRawString("level"),
                    note = obj.optRawString("note"),
                    tags = obj.optRawString("tags"),
                    learned = learned,
                    lookupCount = obj.optInt("lookupCount", 1).coerceAtLeast(1),
                    createdAt = obj.optLong("createdAt", now),
                    updatedAt = obj.optLong("updatedAt", now),
                    srsInterval = obj.optInt("srsInterval", 0).coerceAtLeast(0),
                    srsEase = ease,
                    srsReps = if (learned) maxOf(reps, 2) else reps,
                    dueAt = if (legacy && learned && due < now) now + (words.size % 14) * Srs.DAY_MS else due,
                    lastReviewedAt = obj.optLong("lastReviewedAt", 0L),
                    correctCount = obj.optInt("correctCount", 0).coerceAtLeast(0),
                    wrongCount = obj.optInt("wrongCount", 0).coerceAtLeast(0),
                    contextSentence = obj.optRawString("contextSentence"),
                    suspended = obj.optBoolean("suspended", false),
                    enrichState = enrichState
                )
            )
        }

        val reviews = mutableListOf<BackupReview>()
        val reviewArr = if (element is JsonObject) element["reviews"] as? JsonArray else null
        if (reviewArr != null) {
            for (item in reviewArr) {
                val obj = item as? JsonObject ?: continue
                val word = obj.optRawString("word")
                val reviewedAt = obj.optLong("reviewedAt", 0L)
                if (word.isEmpty() || reviewedAt <= 0L) continue
                val ease = obj.optDouble("ease", Srs.DEFAULT_EASE)
                    .takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE
                val kind = obj.optRawString("kind").ifBlank { "review" }
                reviews.add(
                    BackupReview(
                        word = word,
                        reviewedAt = reviewedAt,
                        correct = obj.optBoolean("correct", false),
                        kind = kind,
                        grade = obj.optRawString("grade"),
                        prevInterval = obj.optInt("prevInterval", 0).coerceAtLeast(0),
                        ease = ease
                    )
                )
            }
        }

        return ParsedBackup(words = words, reviews = reviews)
    }

    /** v1/v2/v3/v4 nesne (`{ "words": [...] }`) veya doğrudan dizi (`[...]`) formatındaki JSON yedeğini okur. */
    fun parseJson(json: String, now: Long = System.currentTimeMillis()): List<WordEntry> =
        parseBackup(json, now).words

    /**
     * Düz metin / pano yedeğini ayrıştırır:
     * 1) `1. ubiquitous (sıfat) = her yerde bulunan` + sonraki `EN:` / `TR:` satırları
     * 2) `ubiquitous = her yerde bulunan`, `ubiquitous - her yerde bulunan`, `ubiquitous: her yerde bulunan`
     */
    fun parsePlainText(raw: String, now: Long = System.currentTimeMillis()): List<WordEntry> {
        val result = mutableListOf<WordEntry>()
        val headerRegex = Regex("^\\s*(?:\\d+[.)]\\s*)?(.+?)\\s*(?:\\(([^)]+)\\))?\\s*(?:=|\\s-\\s|\\s–\\s|:)\\s*(.+?)\\s*$")

        for (rawLine in raw.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("EN:", ignoreCase = true)) {
                if (result.isNotEmpty()) {
                    val last = result.removeAt(result.lastIndex)
                    result.add(last.copy(exampleEn = line.substring(3).trim()))
                }
                continue
            }
            if (line.startsWith("TR:", ignoreCase = true)) {
                if (result.isNotEmpty()) {
                    val last = result.removeAt(result.lastIndex)
                    result.add(last.copy(exampleTr = line.substring(3).trim()))
                }
                continue
            }

            val m = headerRegex.matchEntire(line) ?: continue
            val word = m.groupValues[1].trim()
            val pos = m.groupValues[2].trim()
            val turkish = m.groupValues[3].trim()
            if (word.isEmpty() || turkish.isEmpty()) continue
            result.add(
                WordEntry(
                    word = word,
                    partOfSpeech = pos,
                    turkish = turkish,
                    createdAt = now,
                    updatedAt = now + 1, // T1: user-authored content; AI only fills blank fields
                    dueAt = now,
                    enrichState = WordEntry.ENRICH_PENDING
                )
            )
        }
        return result
    }

    /** Excel ve Google Sheets uyumlu UTF-8 BOM'lu RFC-4180 CSV. */
    fun exportCsv(words: List<WordEntry>): String = buildString {
        append("\uFEFF")
        append("Word,Turkish,Phonetic,PartOfSpeech,Level,ExampleEN,ExampleTR,Synonyms,Antonyms,Note,Tags,Learned,LookupCount\r\n")
        for (w in words) {
            val cols = listOf(
                w.word,
                w.turkish,
                w.phonetic,
                w.partOfSpeech,
                w.level,
                w.exampleEn,
                w.exampleTr,
                w.synonyms,
                w.antonyms,
                w.note,
                w.tags,
                if (w.learned) "1" else "0",
                w.lookupCount.toString()
            )
            append(cols.joinToString(",") { csvEscape(it) })
            append("\r\n")
        }
    }

    /** Anki "Dosya → İçe Aktar" ile doğrudan açılabilen sekmeyle ayrılmış deste. */
    fun exportAnkiTsv(words: List<WordEntry>): String = buildString {
        for (w in words) {
            val front = if (w.phonetic.isNotBlank()) "${w.word} (${w.phonetic})" else w.word
            val backParts = mutableListOf(w.turkish)
            if (w.partOfSpeech.isNotBlank()) backParts.add("<i>${w.partOfSpeech}</i>")
            if (w.exampleEn.isNotBlank()) backParts.add(w.exampleEn)
            if (w.exampleTr.isNotBlank()) backParts.add("<i>${w.exampleTr}</i>")
            if (w.synonyms.isNotBlank()) backParts.add("Eş anlam: ${w.synonyms}")
            if (w.note.isNotBlank()) backParts.add("Not: ${w.note}")
            val tags = buildList {
                if (w.level.isNotBlank()) add(w.level)
                w.tagList().forEach { add(it.replace(' ', '_')) }
                add(if (w.learned) "learned" else "learning")
            }.joinToString(" ")
            append(tsvEscape(front))
            append('\t')
            append(tsvEscape(backParts.joinToString("<br>")))
            append('\t')
            append(tsvEscape(tags))
            append('\n')
        }
    }

    fun exportPlainText(words: List<WordEntry>): String {
        if (words.isEmpty()) return ""
        return buildString {
            words.forEachIndexed { index, item ->
                append("${index + 1}. ${item.word}")
                if (item.partOfSpeech.isNotBlank()) append(" (${item.partOfSpeech})")
                append(" = ${item.turkish}\n")
                if (item.exampleEn.isNotBlank()) append("   EN: ${item.exampleEn}\n")
                if (item.exampleTr.isNotBlank()) append("   TR: ${item.exampleTr}\n")
                append("\n")
            }
        }.trim()
    }

    private fun csvEscape(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuote) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }

    private fun tsvEscape(value: String): String =
        value.replace("\t", " ")
            .replace("\r\n", "<br>")
            .replace("\n", "<br>")
            .replace("\r", "<br>")
}
```

## `app/src/main/java/com/snapword/app/domain/study/StudyModels.kt`
```kotlin
package com.snapword.app.domain.study

import com.snapword.app.domain.WordEntry

/** Sorular kolaydan zora sıralıdır. SELF, yeterli çeldirici olmadığında kullanılan klasik karttır. */
enum class QuestionKind {
    MEANING_CHOICE,
    WORD_CHOICE,
    CLOZE_CHOICE,
    TYPE_CLOZE,
    TYPE_WORD,
    SELF;

    val isTyped: Boolean get() = this == TYPE_CLOZE || this == TYPE_WORD
    val isChoice: Boolean get() = this == MEANING_CHOICE || this == WORD_CHOICE || this == CLOZE_CHOICE
}

data class Cloze(
    val masked: String,
    /** Cümlede geçen biçim, ör. "running". */
    val surface: String,
    val translation: String = "",
    /** true ise cümle kullanıcının kendi mesajından gelir. */
    val fromUser: Boolean = false
)

data class Question(
    val entry: WordEntry,
    val kind: QuestionKind,
    val options: List<String> = emptyList(),
    val correctOption: String = "",
    val accepted: List<String> = emptyList(),
    val cloze: Cloze? = null
)

enum class Verdict { CORRECT, TYPO, WRONG }

data class SessionItem(
    val entry: WordEntry,
    val isNew: Boolean,
    val failures: Int = 0
)

data class SessionCounts(val reviews: Int, val fresh: Int) {
    val total: Int get() = reviews + fresh
}

val WordEntry.isUnseen: Boolean
    get() = lastReviewedAt == 0L && srsReps == 0 && !learned
```

## `app/src/main/java/com/snapword/app/domain/study/SessionPlanner.kt`
```kotlin
package com.snapword.app.domain.study

import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry

/** Günlük oturumu kurar: önce unutulmak üzere olanlar, araya az sayıda yeni kelime. */
object SessionPlanner {

    /** Ana sayfa, widget ve oturum aynı sayıyı göstersin diye tek hesap burada yapılır. */
    fun counts(dueReviews: Int, unseen: Int, newLeftToday: Int, size: Int): SessionCounts {
        val newBudget = minOf(unseen, newLeftToday).coerceAtLeast(0)
        val fresh = when {
            dueReviews >= size * 2 -> 0 // Birikme varken yeni kelime ekleme
            else -> minOf(newBudget, maxOf(size / 3, size - dueReviews))
        }
        return SessionCounts(reviews = minOf(dueReviews, size - fresh), fresh = fresh)
    }

    fun plan(words: List<WordEntry>, now: Long, newLeftToday: Int, size: Int): List<SessionItem> {
        val due = words.filter { !it.suspended && it.dueAt <= now }
        val (unseen, seen) = due.partition { it.isUnseen }
        val c = counts(seen.size, unseen.size, newLeftToday, size)
        val reviews = seen.sortedBy { it.dueAt }.take(c.reviews).map { SessionItem(it, isNew = false) }
        // Defterde yüzlerce kelime birikse de en çok aranan ve en taze olan öne geçer.
        val fresh = unseen
            .sortedWith(compareByDescending<WordEntry> { it.lookupCount }.thenByDescending { it.createdAt })
            .take(c.fresh)
            .map { SessionItem(it, isNew = true) }
        return interleave(reviews, fresh)
    }

    private fun interleave(reviews: List<SessionItem>, fresh: List<SessionItem>): List<SessionItem> {
        if (fresh.isEmpty()) return reviews
        val gap = reviews.size / fresh.size
        val out = ArrayList<SessionItem>(reviews.size + fresh.size)
        var r = 0
        for (item in fresh) {
            repeat(gap) { if (r < reviews.size) out += reviews[r++] }
            out += item
        }
        while (r < reviews.size) out += reviews[r++]
        return out
    }

    fun gradeFor(verdict: Verdict, usedHint: Boolean, alreadyKnown: Boolean = false): Srs.Grade = when {
        verdict == Verdict.WRONG -> Srs.Grade.AGAIN
        alreadyKnown -> Srs.Grade.EASY
        usedHint || verdict == Verdict.TYPO -> Srs.Grade.HARD
        else -> Srs.Grade.GOOD
    }
}
```

## `app/src/main/java/com/snapword/app/domain/study/ClozeBuilder.kt`
```kotlin
package com.snapword.app.domain.study

import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import java.util.Locale

/** Kelimeyi önce kullanıcının kendi cümlesinde, yoksa örnek cümlede boşluğa çevirir. */
object ClozeBuilder {
    const val BLANK = "_____"
    private const val MIN_OTHER_WORDS = 2
    private val WORD = Regex("\\p{L}+")

    private val IRREGULAR: Map<String, List<String>> = mapOf(
        "be" to listOf("am", "is", "are", "was", "were", "been", "being"),
        "become" to listOf("became"), "begin" to listOf("began", "begun"),
        "break" to listOf("broke", "broken"), "bring" to listOf("brought"),
        "build" to listOf("built"), "buy" to listOf("bought"), "catch" to listOf("caught"),
        "choose" to listOf("chose", "chosen"), "come" to listOf("came"),
        "do" to listOf("does", "did", "done"), "draw" to listOf("drew", "drawn"),
        "drive" to listOf("drove", "driven"), "eat" to listOf("ate", "eaten"),
        "fall" to listOf("fell", "fallen"), "feel" to listOf("felt"),
        "fight" to listOf("fought"), "find" to listOf("found"), "forget" to listOf("forgot", "forgotten"),
        "get" to listOf("got", "gotten"), "give" to listOf("gave", "given"),
        "go" to listOf("goes", "went", "gone"), "grow" to listOf("grew", "grown"),
        "have" to listOf("has", "had"), "hear" to listOf("heard"), "hold" to listOf("held"),
        "keep" to listOf("kept"), "know" to listOf("knew", "known"), "leave" to listOf("left"),
        "lead" to listOf("led"), "lose" to listOf("lost"), "make" to listOf("made"),
        "mean" to listOf("meant"), "meet" to listOf("met"), "pay" to listOf("paid"),
        "rise" to listOf("rose", "risen"), "run" to listOf("ran"), "say" to listOf("said"),
        "see" to listOf("saw", "seen"), "sell" to listOf("sold"), "send" to listOf("sent"),
        "speak" to listOf("spoke", "spoken"), "spend" to listOf("spent"),
        "stand" to listOf("stood"), "steal" to listOf("stole", "stolen"),
        "take" to listOf("took", "taken"), "teach" to listOf("taught"),
        "tell" to listOf("told"), "think" to listOf("thought"), "throw" to listOf("threw", "thrown"),
        "understand" to listOf("understood"), "wake" to listOf("woke", "woken"),
        "wear" to listOf("wore", "worn"), "win" to listOf("won"), "write" to listOf("wrote", "written"),
        "child" to listOf("children"), "man" to listOf("men"), "woman" to listOf("women"),
        "person" to listOf("people"), "foot" to listOf("feet"), "tooth" to listOf("teeth"),
        "mouse" to listOf("mice")
    )

    fun build(entry: WordEntry): Cloze? {
        val own = entry.contextSentence.trim()
        if (own.isNotEmpty()) {
            mask(own, entry.word)?.let { (masked, surface) ->
                return Cloze(masked = masked, surface = surface, fromUser = true)
            }
        }
        for (ex in WordFormat.examples(entry)) {
            mask(ex.en, entry.word)?.let { (masked, surface) ->
                return Cloze(masked = masked, surface = surface, translation = ex.tr)
            }
        }
        return null
    }

    /** Cümledeki tüm geçişleri kapatır; aksi hâlde cevap cümlenin devamında görünürdü. */
    internal fun mask(sentence: String, word: String): Pair<String, String>? {
        val base = word.trim()
        if (base.isEmpty()) return null
        val alternatives = forms(base).sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
        val regex = Regex("(?i)(?<![\\p{L}\\p{N}])(?:$alternatives)(?![\\p{L}\\p{N}])")
        val first = regex.find(sentence) ?: return null
        val masked = regex.replace(sentence, BLANK)
        if (WORD.findAll(masked).count() < MIN_OTHER_WORDS) return null
        return masked to first.value
    }

    internal fun forms(word: String): Set<String> {
        val lower = word.lowercase(Locale.ROOT)
        val head = lower.substringBefore(' ')
        val tail = lower.removePrefix(head)
        val out = linkedSetOf(lower)
        inflect(head).mapTo(out) { it + tail }
        return out
    }

    private fun inflect(w: String): List<String> {
        val out = mutableListOf<String>()
        IRREGULAR[w]?.let { out += it }
        if (w.length < 2) return out
        val last = w.last()
        val prev = w[w.length - 2]
        val consonantY = last == 'y' && prev !in "aeiou"
        val stemE = if (last == 'e') w.dropLast(1) else w
        out += if (consonantY) w.dropLast(1) + "ies" else w + "s"
        if (last in "sxz" || w.endsWith("ch") || w.endsWith("sh") || last == 'o') out += w + "es"
        out += if (consonantY) w.dropLast(1) + "ied" else stemE + "ed"
        out += stemE + "ing"
        if (w.endsWith("ie")) out += w.dropLast(2) + "ying"
        val canDouble = w.length >= 3 && last !in "aeiouwxy" && prev in "aeiou" && w[w.length - 3] !in "aeiou"
        if (canDouble) {
            out += w + last + "ed"
            out += w + last + "ing"
        }
        return out
    }
}
```

## `app/src/main/java/com/snapword/app/domain/study/AnswerChecker.kt`
```kotlin
package com.snapword.app.domain.study

import java.util.Locale
import kotlin.math.abs

/** Yazılan cevabı değerlendirir: küçük yazım hatasını hoş görür, başka bir gerçek kelimeyi görmez. */
object AnswerChecker {
    private val LEADING = Regex("^(?:to|a|an|the)\\s+")

    /** Türkçe klavyede kolayca karışan ı/İ harflerini de eşitler. */
    fun normalize(raw: String): String = raw
        .replace('’', '\'')
        .replace('‘', '\'')
        .replace('İ', 'i')
        .lowercase(Locale.ROOT)
        .replace("\u0307", "")
        .replace('ı', 'i')
        .replace(Regex("\\s+"), " ")
        .trim()
        .trim('.', ',', '!', '?', ';', ':', '"', '\'')

    /** @param otherWords Defterdeki diğer kelimeler; "form" yerine "from" yazmak yazım hatası sayılmaz. */
    fun check(typed: String, accepted: List<String>, otherWords: Set<String> = emptySet()): Verdict {
        val answer = normalize(typed)
        if (answer.isEmpty()) return Verdict.WRONG
        val targets = accepted.map(::normalize).filter { it.isNotEmpty() }
        if (targets.any { it == answer || bare(it) == bare(answer) }) return Verdict.CORRECT
        if (answer in otherWords) return Verdict.WRONG
        val close = targets.any { target ->
            val limit = when {
                target.length < 4 -> 0
                target.length < 8 -> 1
                else -> 2
            }
            limit > 0 && distance(bare(answer), bare(target)) <= limit
        }
        return if (close) Verdict.TYPO else Verdict.WRONG
    }

    private fun bare(s: String): String = LEADING.replace(s, "").ifEmpty { s }

    /** Yan yana iki harfin yer değişimini tek hata sayan Damerau-Levenshtein uzaklığı. */
    internal fun distance(a: String, b: String): Int {
        if (abs(a.length - b.length) > 2) return 3
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
                }
            }
        }
        return d[a.length][b.length]
    }
}
```

## `app/src/main/java/com/snapword/app/domain/study/QuestionFactory.kt`
```kotlin
package com.snapword.app.domain.study

import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import kotlin.random.Random

/** Kelimenin olgunluğuna göre soru tipi seçer ve çeldiricileri hazırlar. */
class QuestionFactory(
    private val pool: List<WordEntry>,
    private val typingEnabled: Boolean = true,
    private val random: Random = Random.Default
) {
    private val meaningKeys: Map<Long, Set<String>> = pool.associate { it.id to meaningKeys(it.turkish) }

    val knownWords: Set<String> = pool.mapTo(HashSet()) { AnswerChecker.normalize(it.word) }

    fun create(entry: WordEntry): Question {
        val cloze = ClozeBuilder.build(entry)
        val wanted = pickKind(entry, cloze)
        if (wanted.isTyped) {
            return Question(
                entry = entry,
                kind = wanted,
                accepted = listOfNotNull(entry.word, cloze?.surface.takeIf { wanted == QuestionKind.TYPE_CLOZE }),
                cloze = cloze.takeIf { wanted == QuestionKind.TYPE_CLOZE }
            )
        }
        val others = distractors(entry)
        if (others.size < OPTION_COUNT - 1) return Question(entry = entry, kind = QuestionKind.SELF, cloze = cloze)

        val label: (WordEntry) -> String =
            if (wanted == QuestionKind.MEANING_CHOICE) { e -> shortMeaning(e.turkish) } else { e -> e.word }
        val correct = label(entry)
        return Question(
            entry = entry,
            kind = wanted,
            options = (others.map(label) + correct).shuffled(random),
            correctOption = correct,
            cloze = cloze.takeIf { wanted == QuestionKind.CLOZE_CHOICE }
        )
    }

    private fun pickKind(entry: WordEntry, cloze: Cloze?): QuestionKind {
        val typable = typingEnabled && entry.word.length <= MAX_TYPED_LENGTH
        val recognition = if (cloze != null) QuestionKind.CLOZE_CHOICE else QuestionKind.WORD_CHOICE
        return when {
            entry.srsReps == 0 || entry.srsInterval <= 0 -> QuestionKind.MEANING_CHOICE
            entry.srsInterval < TYPING_FROM_DAYS || !typable -> recognition
            entry.srsInterval < RECALL_FROM_DAYS && cloze != null -> QuestionKind.TYPE_CLOZE
            else -> QuestionKind.TYPE_WORD
        }
    }

    /** Anlamı kesişen kelimeler elenir; yoksa iki şık birden doğru olurdu. */
    private fun distractors(entry: WordEntry): List<WordEntry> {
        val ownMeanings = meaningKeys(entry.turkish)
        val ownWord = SearchFold.normalizeKey(entry.word)
        val synonyms = entry.synonyms.split(',').map { SearchFold.normalizeKey(it) }.toSet()
        val pos = SearchFold.fold(entry.partOfSpeech)
        return pool.asSequence()
            .filter { it.id != entry.id }
            .filter { SearchFold.normalizeKey(it.word).let { w -> w != ownWord && w !in synonyms } }
            .filter { it.turkish.isNotBlank() && meaningKeys[it.id].orEmpty().none { m -> m in ownMeanings } }
            .toList()
            .shuffled(random)
            .sortedByDescending { pos.isNotEmpty() && SearchFold.fold(it.partOfSpeech) == pos }
            .distinctBy { SearchFold.fold(shortMeaning(it.turkish)) }
            .take(OPTION_COUNT - 1)
    }

    companion object {
        const val OPTION_COUNT = 4
        const val TYPING_FROM_DAYS = 4
        const val RECALL_FROM_DAYS = 21
        private const val MAX_TYPED_LENGTH = 24

        fun shortMeaning(turkish: String): String =
            turkish.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }.take(2).joinToString(", ")
                .ifEmpty { turkish.trim() }

        internal fun meaningKeys(turkish: String): Set<String> =
            turkish.split(',', ';', '/').map { SearchFold.fold(it).trim() }.filter { it.isNotEmpty() }.toSet()
    }
}
```

## `app/src/main/java/com/snapword/app/data/local/WordEntity.kt`
```kotlin
package com.snapword.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry

@Entity(
    tableName = "words",
    indices = [
        Index(value = ["word_lower"], unique = true),
        Index(value = ["due_at"]),
        Index(value = ["search_norm"]),
        Index(value = ["suspended", "due_at"])
    ]
)
data class WordEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "word") val word: String,
    @ColumnInfo(name = "word_lower") val wordLower: String,
    @ColumnInfo(name = "phonetic") val phonetic: String = "",
    @ColumnInfo(name = "part_of_speech") val partOfSpeech: String = "",
    @ColumnInfo(name = "turkish") val turkish: String,
    @ColumnInfo(name = "example_en") val exampleEn: String = "",
    @ColumnInfo(name = "example_tr") val exampleTr: String = "",
    @ColumnInfo(name = "synonyms") val synonyms: String = "",
    @ColumnInfo(name = "antonyms") val antonyms: String = "",
    @ColumnInfo(name = "level") val level: String = "",
    @ColumnInfo(name = "note") val note: String = "",
    @ColumnInfo(name = "tags") val tags: String = "",
    @ColumnInfo(name = "search_norm") val searchNorm: String = "",
    @ColumnInfo(name = "learned") val learned: Boolean = false,
    @ColumnInfo(name = "lookup_count") val lookupCount: Int = 1,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "srs_interval") val srsInterval: Int = 0,
    @ColumnInfo(name = "srs_ease") val srsEase: Double = Srs.DEFAULT_EASE,
    @ColumnInfo(name = "srs_reps") val srsReps: Int = 0,
    @ColumnInfo(name = "due_at") val dueAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "last_reviewed_at") val lastReviewedAt: Long = 0L,
    @ColumnInfo(name = "correct_count") val correctCount: Int = 0,
    @ColumnInfo(name = "wrong_count") val wrongCount: Int = 0,
    @ColumnInfo(name = "enrich_state", defaultValue = "'DONE'") val enrichState: String = WordEntry.ENRICH_DONE,
    @ColumnInfo(name = "suspended", defaultValue = "0") val suspended: Boolean = false,
    @ColumnInfo(name = "context_sentence", defaultValue = "''") val contextSentence: String = ""
) {
    fun toDomain(): WordEntry = WordEntry(
        id = id,
        word = word,
        phonetic = phonetic,
        partOfSpeech = partOfSpeech,
        turkish = turkish,
        exampleEn = exampleEn,
        exampleTr = exampleTr,
        synonyms = synonyms,
        antonyms = antonyms,
        level = level,
        note = note,
        tags = tags,
        learned = learned,
        lookupCount = lookupCount,
        createdAt = createdAt,
        updatedAt = updatedAt,
        srsInterval = srsInterval,
        srsEase = srsEase,
        srsReps = srsReps,
        dueAt = dueAt,
        lastReviewedAt = lastReviewedAt,
        correctCount = correctCount,
        wrongCount = wrongCount,
        contextSentence = contextSentence,
        suspended = suspended,
        enrichState = enrichState
    )
}

fun WordEntry.toEntity(): WordEntity = WordEntity(
    id = id,
    word = word.trim(),
    wordLower = SearchFold.normalizeKey(word),
    phonetic = phonetic.trim(),
    partOfSpeech = partOfSpeech.trim(),
    turkish = turkish.trim(),
    exampleEn = exampleEn.trim(),
    exampleTr = exampleTr.trim(),
    synonyms = synonyms.trim(),
    antonyms = antonyms.trim(),
    level = level.trim(),
    note = note.trim(),
    tags = tags.trim(),
    searchNorm = SearchFold.buildSearchNorm(word, turkish, note, tags, synonyms),
    learned = learned,
    lookupCount = lookupCount,
    createdAt = createdAt,
    updatedAt = updatedAt,
    srsInterval = srsInterval,
    srsEase = srsEase,
    srsReps = srsReps,
    dueAt = dueAt,
    lastReviewedAt = lastReviewedAt,
    correctCount = correctCount,
    wrongCount = wrongCount,
    enrichState = enrichState,
    suspended = suspended,
    contextSentence = contextSentence.trim()
)
```

## `app/src/main/java/com/snapword/app/data/local/WordFtsEntity.kt`
```kotlin
package com.snapword.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4

@Fts4(contentEntity = WordEntity::class)
@Entity(tableName = "words_fts")
data class WordFtsEntity(
    @ColumnInfo(name = "search_norm") val searchNorm: String
)
```

## `app/src/main/java/com/snapword/app/data/local/ReviewLogEntity.kt`
```kotlin
package com.snapword.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.snapword.app.domain.Srs

@Entity(
    tableName = "reviews",
    indices = [
        Index(value = ["word_id"]),
        Index(value = ["reviewed_at"]),
        Index(value = ["word_id", "reviewed_at"])
    ]
)
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "word_id") val wordId: Long,
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long,
    @ColumnInfo(name = "correct") val correct: Boolean,
    @ColumnInfo(name = "kind") val kind: String = "review",
    @ColumnInfo(name = "grade", defaultValue = "''") val grade: String = "",
    @ColumnInfo(name = "prev_interval", defaultValue = "0") val prevInterval: Int = 0,
    @ColumnInfo(name = "ease", defaultValue = "2.5") val ease: Double = Srs.DEFAULT_EASE
)
```

## `app/src/main/java/com/snapword/app/data/local/SnapWordDatabase.kt`
```kotlin
package com.snapword.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WordEntity::class, WordFtsEntity::class, ReviewLogEntity::class],
    version = 3,
    exportSchema = true
)
abstract class SnapWordDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao

    companion object {
        private const val DB_NAME = "snapword.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE words ADD COLUMN enrich_state TEXT NOT NULL DEFAULT 'DONE'")
                db.execSQL("ALTER TABLE words ADD COLUMN suspended INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE words ADD COLUMN context_sentence TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_words_suspended_due_at ON words(suspended, due_at)")
                db.execSQL("ALTER TABLE reviews ADD COLUMN grade TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE reviews ADD COLUMN prev_interval INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE reviews ADD COLUMN ease REAL NOT NULL DEFAULT 2.5")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reviews_word_id_reviewed_at ON reviews(word_id, reviewed_at)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE words SET srs_reps = 2 WHERE learned = 1 AND srs_reps < 2")
                db.execSQL(
                    """
                    UPDATE words
                    SET due_at = CAST(strftime('%s','now') AS INTEGER) * 1000 + (id % 14) * 86400000
                    WHERE learned = 1 AND due_at < CAST(strftime('%s','now') AS INTEGER) * 1000
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: SnapWordDatabase? = null

        fun getInstance(context: Context): SnapWordDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SnapWordDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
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
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class DailyReviewStatRow(
    val day: String,
    val total: Int,
    val correct: Int
)

@Dao
interface WordDao {
    @Query("SELECT * FROM words ORDER BY updated_at DESC")
    fun observeAllWords(): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<WordEntity?>

    @Query(
        """
        SELECT words.* FROM words
        JOIN words_fts ON words.id = words_fts.rowid
        WHERE words_fts MATCH :ftsQuery
        ORDER BY words.updated_at DESC
        """
    )
    fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntity>>

    @Query("SELECT COUNT(*) FROM words")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE learned = 1")
    fun observeLearnedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE suspended = 0 AND due_at <= :now")
    fun observeDueCount(now: Long): Flow<Int>

    // Yeni kelime: hiç tekrar edilmemiş ve elle "öğrenildi" yapılmamış (bkz. WordEntry.isUnseen)
    @Query(
        """
        SELECT COUNT(*) FROM words
        WHERE suspended = 0 AND due_at <= :now
          AND NOT (last_reviewed_at = 0 AND srs_reps = 0 AND learned = 0)
        """
    )
    fun observeDueReviewCount(now: Long): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM words
        WHERE suspended = 0 AND due_at <= :now
          AND last_reviewed_at = 0 AND srs_reps = 0 AND learned = 0
        """
    )
    fun observeUnseenCount(now: Long): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM (
            SELECT MIN(reviewed_at) AS first_at FROM reviews WHERE kind = 'review' GROUP BY word_id
        ) WHERE first_at >= :since
        """
    )
    fun observeIntroducedSince(since: Long): Flow<Int>

    @Query("SELECT * FROM words ORDER BY lookup_count DESC, updated_at DESC LIMIT 5")
    fun observeMostLooked(): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE wrong_count > 0 ORDER BY wrong_count DESC, correct_count ASC LIMIT 5")
    fun observeHardest(): Flow<List<WordEntity>>

    @Query("SELECT tags FROM words WHERE tags != ''")
    fun observeNonEmptyTags(): Flow<List<String>>

    @Query(
        """
        SELECT date(reviewed_at / 1000, 'unixepoch', 'localtime') AS day,
               COUNT(*) AS total,
               SUM(CASE WHEN correct = 1 THEN 1 ELSE 0 END) AS correct
        FROM reviews
        GROUP BY day
        ORDER BY day DESC
        """
    )
    fun observeDailyReviewStats(): Flow<List<DailyReviewStatRow>>

    @Query("SELECT DISTINCT date(created_at / 1000, 'unixepoch', 'localtime') FROM words ORDER BY 1 DESC")
    fun observeWordCreationDays(): Flow<List<String>>

    @Query("SELECT * FROM words WHERE word_lower = :wordLower LIMIT 1")
    suspend fun findByWordLower(wordLower: String): WordEntity?

    @Query("SELECT * FROM words WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WordEntity?

    @Query(
        """
        SELECT id FROM words
        WHERE enrich_state = 'PENDING' AND updated_at < :before
        ORDER BY updated_at ASC
        LIMIT :limit
        """
    )
    suspend fun getPendingWordIds(before: Long, limit: Int = 20): List<Long>

    @Query("UPDATE words SET enrich_state = 'PENDING' WHERE enrich_state = 'FAILED'")
    suspend fun requeueFailed()

    @Query("SELECT * FROM words ORDER BY updated_at DESC")
    suspend fun getAllWordsOnce(): List<WordEntity>

    @Query("SELECT * FROM words WHERE suspended = 0 AND due_at <= :now ORDER BY due_at ASC")
    suspend fun getDueWordsOnce(now: Long): List<WordEntity>

    @Query("SELECT COUNT(*) FROM words WHERE suspended = 0 AND due_at <= :now")
    suspend fun getDueCountOnce(now: Long): Int

    @Query("SELECT * FROM words WHERE id != :excludeId ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomWordExcluding(excludeId: Long): WordEntity?

    @Query("SELECT * FROM words ORDER BY RANDOM() LIMIT 1")
    suspend fun getAnyRandomWord(): WordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWord(entity: WordEntity): Long

    @Upsert
    suspend fun upsertRestore(entity: WordEntity): Long

    @Update
    suspend fun updateWord(entity: WordEntity)

    @Query("DELETE FROM words WHERE id = :id")
    suspend fun deleteWordById(id: Long)

    @Query("SELECT * FROM reviews ORDER BY reviewed_at ASC")
    suspend fun getAllReviewsOnce(): List<ReviewLogEntity>

    @Query("SELECT COUNT(*) FROM reviews WHERE word_id = :wordId AND reviewed_at = :reviewedAt AND kind = :kind")
    suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int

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

    @Query("UPDATE words SET correct_count = CASE WHEN correct_count > 0 THEN correct_count - 1 ELSE 0 END WHERE id = :wordId")
    suspend fun decrementCorrect(wordId: Long)

    @Query("UPDATE words SET wrong_count = CASE WHEN wrong_count > 0 THEN wrong_count - 1 ELSE 0 END WHERE id = :wordId")
    suspend fun decrementWrong(wordId: Long)
}
```

## `app/src/main/java/com/snapword/app/data/local/OfflineDictionary.kt`
```kotlin
package com.snapword.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.TurkishRanker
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
    val matchedFromLemma: String? = null,
    /** true ise eşleşme Türkçe dizinden geldi; birden fazla İngilizce karşılık olabilir. */
    val viaTurkish: Boolean = false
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
            queryEntry(database, enKey)?.let { return@withContext it.copy(viaTurkish = true) }
        }

        null
    }

    /** Türkçe bir sözcüğün İngilizce karşılıkları, en olası başta.
     *  `tr_index` tablosunda `tr_fold` PRIMARY KEY olduğu için tek satır döner; bu yüzden
     *  diakritik işaretlerini `tr_index` + ham girdiden toplayıp `entries.turkish` üzerinde
     *  virgül/noktalı virgül sınırlarıyla tüm eşleşenleri tararız. */
    suspend fun turkishCandidates(rawQuery: String, limit: Int = 6): List<DictHit> = withContext(Dispatchers.IO) {
        val key = SearchFold.fold(rawQuery).trim()
        if (key.isEmpty()) return@withContext emptyList()
        val database = ensureDb() ?: return@withContext emptyList()
        val trHits = runCatching {
            database.rawQuery(
                """
                SELECT e.word, e.ipa, e.pos, e.turkish, e.example_en, e.example_tr, e.synonyms, e.antonyms
                FROM tr_index t
                JOIN entries e ON t.word_lower = e.word_lower
                WHERE t.tr_fold = ?
                LIMIT 40
                """.trimIndent(),
                arrayOf(key)
            ).use { c -> buildList { while (c.moveToNext()) add(c.toDictHit(0)) } }
        }.getOrDefault(emptyList())

        val trLocale = Locale("tr", "TR")
        val canonicalTerms = LinkedHashSet<String>()
        rawQuery.trim().lowercase(trLocale).takeIf { it.isNotEmpty() }?.let { canonicalTerms.add(it) }
        for (hit in trHits) {
            hit.turkish.split(',', ';').forEach { part ->
                val cleanPart = part.trim()
                if (cleanPart.isNotEmpty() && SearchFold.fold(cleanPart) == key) {
                    canonicalTerms.add(cleanPart.lowercase(trLocale))
                }
            }
        }

        val entryHits = mutableListOf<DictHit>()
        for (term in canonicalTerms) {
            val escaped = term
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
            val rows = runCatching {
                database.rawQuery(
                    """
                    SELECT word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms
                    FROM entries
                    WHERE turkish = ?1
                       OR turkish LIKE ?2 || ',%' ESCAPE '\'
                       OR turkish LIKE '%, ' || ?2 ESCAPE '\'
                       OR turkish LIKE '%, ' || ?2 || ',%' ESCAPE '\'
                       OR turkish LIKE ?2 || ';%' ESCAPE '\'
                       OR turkish LIKE '%; ' || ?2 ESCAPE '\'
                       OR turkish LIKE '%; ' || ?2 || ';%' ESCAPE '\'
                    LIMIT 60
                    """.trimIndent(),
                    arrayOf(term, escaped)
                ).use { c -> buildList { while (c.moveToNext()) add(c.toDictHit(0)) } }
            }.getOrDefault(emptyList())
            entryHits.addAll(rows)
        }

        TurkishRanker.rank(
            query = rawQuery,
            hits = trHits + entryHits,
            limit = limit,
            word = { it.word },
            turkish = { it.turkish },
            hasExample = { it.exampleEn.isNotBlank() }
        )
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
 * - Düz metin yedeği tutmaz; Keystore arızasında anahtarı yalnızca bellekte tutar ve kullanıcıyı uyarır.
 * - decrypt() asla yeni anahtar üretmez.
 * - hasStoredKey() Keystore IPC yapmadan anında yanıt verir.
 */
class SecretStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedKey: String? = null

    @Volatile
    private var decryptError: Boolean = false

    @Volatile
    private var memoryOnly: Boolean = false

    fun hasStoredKey(): Boolean =
        !cachedKey.isNullOrBlank() ||
            !prefs.getString(KEY_API_ENCRYPTED, null).isNullOrBlank() ||
            !prefs.getString(KEY_API_LEGACY_FALLBACK, null).isNullOrBlank()

    fun hasDecryptError(): Boolean = decryptError

    fun isMemoryOnly(): Boolean = memoryOnly

    fun getApiKey(): String {
        cachedKey?.let { return it }

        // Eski sürümlerden kalan düz metin anahtarı varsa şifreleyip hemen sil
        val legacy = prefs.getString(KEY_API_LEGACY_FALLBACK, null)?.trim().orEmpty()
        if (legacy.isNotEmpty()) {
            setApiKey(legacy)
            return legacy
        }

        val raw = prefs.getString(KEY_API_ENCRYPTED, null)
        if (raw.isNullOrBlank()) {
            decryptError = false
            return ""
        }
        return runCatching { decrypt(raw).trim() }
            .onSuccess { decrypted ->
                cachedKey = decrypted
                decryptError = false
            }
            .getOrElse {
                decryptError = true
                ""
            }
    }

    /**
     * @return true if encrypted and persisted (or cleared); false if Keystore failed and key is kept memory-only.
     */
    fun setApiKey(apiKey: String): Boolean {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            cachedKey = ""
            decryptError = false
            memoryOnly = false
            prefs.edit()
                .remove(KEY_API_ENCRYPTED)
                .remove(KEY_API_LEGACY_FALLBACK)
                .apply()
            return true
        }
        cachedKey = clean
        decryptError = false
        val encrypted = runCatching { encrypt(clean) }.getOrNull()
        return if (encrypted != null) {
            memoryOnly = false
            prefs.edit()
                .putString(KEY_API_ENCRYPTED, encrypted)
                .remove(KEY_API_LEGACY_FALLBACK)
                .apply()
            true
        } else {
            // Düz metin olarak diske ASLA yazma: yalnızca bellekte tut ve UI'da uyar
            memoryOnly = true
            prefs.edit()
                .remove(KEY_API_LEGACY_FALLBACK)
                .remove(KEY_API_ENCRYPTED)
                .apply()
            false
        }
    }

    private fun getExistingKey(): SecretKey? {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return ks.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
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
        val key = getExistingKey() ?: error("Keystore key missing")
        val packed = Base64.decode(encoded, Base64.NO_WRAP)
        require(packed.size > 2) { "Encrypted payload too short" }
        val ivLen = packed[0].toInt() and 0xFF
        require(1 + ivLen < packed.size) { "Invalid IV length" }
        val iv = packed.copyOfRange(1, 1 + ivLen)
        val ciphertext = packed.copyOfRange(1 + ivLen, packed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    companion object {
        const val PREFS_NAME = "snapword_secrets"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "snapword_gemini_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_API_ENCRYPTED = "gemini_api_key_enc"
        private const val KEY_API_LEGACY_FALLBACK = "gemini_api_key_fb"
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
import kotlinx.coroutines.flow.update

data class AppSettings(
    val hasApiKey: Boolean = false,
    val apiKeyError: Boolean = false,
    val apiKeyMemoryOnly: Boolean = false,
    val model: String = PrefsStore.DEFAULT_MODEL,
    val onlineEnrichment: Boolean = true,
    val autoSave: Boolean = true,
    val autoSpeak: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val sortMode: SortMode = SortMode.RECENT,
    val flashReverse: Boolean = false,
    val speechRate: Float = 0.9f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dailyGoal: Int = 10,
    val freeBannerDismissed: Boolean = false,
    val sessionSize: Int = 12,
    val newPerDay: Int = 5,
    val typingQuestions: Boolean = true,
    val backupFolder: String = "",
    val lastBackupAt: Long = 0L,
    val backupError: String = ""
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
            hasApiKey = secretStore.hasStoredKey(),
            apiKeyError = secretStore.hasDecryptError(),
            apiKeyMemoryOnly = secretStore.isMemoryOnly(),
            model = model,
            onlineEnrichment = sp.getBoolean(KEY_ONLINE_ENRICHMENT, true),
            autoSave = sp.getBoolean(KEY_AUTO_SAVE, true),
            autoSpeak = sp.getBoolean(KEY_AUTO_SPEAK, false),
            reminderEnabled = sp.getBoolean(KEY_REMINDER_ENABLED, false),
            reminderHour = sp.getInt(KEY_REMINDER_HOUR, 20).coerceIn(0, 23),
            sortMode = sortMode,
            flashReverse = sp.getBoolean(KEY_FLASH_REVERSE, false),
            speechRate = sp.getFloat(KEY_SPEECH_RATE, 0.9f).coerceIn(0.6f, 1.4f),
            themeMode = themeMode,
            dailyGoal = sp.getInt(KEY_DAILY_GOAL, 10).coerceIn(5, 50),
            freeBannerDismissed = sp.getBoolean(KEY_FREE_BANNER_DISMISSED, false),
            sessionSize = sp.getInt(KEY_SESSION_SIZE, 12).coerceIn(6, 30),
            newPerDay = sp.getInt(KEY_NEW_PER_DAY, 5).coerceIn(0, 20),
            typingQuestions = sp.getBoolean(KEY_TYPING_QUESTIONS, true),
            backupFolder = sp.getString(KEY_BACKUP_FOLDER, "").orEmpty(),
            lastBackupAt = sp.getLong(KEY_LAST_BACKUP_AT, 0L),
            backupError = sp.getString(KEY_BACKUP_ERROR, "").orEmpty()
        )
    }

    fun getApiKey(): String {
        val key = secretStore.getApiKey()
        if (secretStore.hasDecryptError()) {
            _settings.update { it.copy(apiKeyError = true) }
        }
        return key
    }

    fun setApiKey(key: String): Boolean {
        val persisted = secretStore.setApiKey(key)
        _settings.update {
            it.copy(
                hasApiKey = key.isNotBlank(),
                apiKeyError = false,
                apiKeyMemoryOnly = secretStore.isMemoryOnly()
            )
        }
        return persisted
    }

    fun getModel(): String = _settings.value.model
    fun setModel(model: String) {
        val clean = model.trim().ifEmpty { DEFAULT_MODEL }
        sp.edit().putString(KEY_MODEL, clean).apply()
        _settings.update { it.copy(model = clean) }
    }

    fun setOnlineEnrichment(v: Boolean) {
        sp.edit().putBoolean(KEY_ONLINE_ENRICHMENT, v).apply()
        _settings.update { it.copy(onlineEnrichment = v) }
    }

    fun setAutoSave(v: Boolean) {
        sp.edit().putBoolean(KEY_AUTO_SAVE, v).apply()
        _settings.update { it.copy(autoSave = v) }
    }

    fun setAutoSpeak(v: Boolean) {
        sp.edit().putBoolean(KEY_AUTO_SPEAK, v).apply()
        _settings.update { it.copy(autoSpeak = v) }
    }

    fun setReminderEnabled(v: Boolean) {
        sp.edit().putBoolean(KEY_REMINDER_ENABLED, v).apply()
        _settings.update { it.copy(reminderEnabled = v) }
    }

    fun setReminderHour(hour: Int) {
        val clamped = hour.coerceIn(0, 23)
        sp.edit().putInt(KEY_REMINDER_HOUR, clamped).apply()
        _settings.update { it.copy(reminderHour = clamped) }
    }

    fun setSortMode(mode: SortMode) {
        sp.edit().putString(KEY_SORT, mode.name).apply()
        _settings.update { it.copy(sortMode = mode) }
    }

    fun setFlashReverse(v: Boolean) {
        sp.edit().putBoolean(KEY_FLASH_REVERSE, v).apply()
        _settings.update { it.copy(flashReverse = v) }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.4f)
        sp.edit().putFloat(KEY_SPEECH_RATE, clamped).apply()
        _settings.update { it.copy(speechRate = clamped) }
    }

    fun setThemeMode(mode: ThemeMode) {
        sp.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setDailyGoal(goal: Int) {
        val clamped = goal.coerceIn(5, 50)
        sp.edit().putInt(KEY_DAILY_GOAL, clamped).apply()
        _settings.update { it.copy(dailyGoal = clamped) }
    }

    fun setFreeBannerDismissed(v: Boolean) {
        sp.edit().putBoolean(KEY_FREE_BANNER_DISMISSED, v).apply()
        _settings.update { it.copy(freeBannerDismissed = v) }
    }

    fun setSessionSize(size: Int) {
        val clamped = size.coerceIn(6, 30)
        sp.edit().putInt(KEY_SESSION_SIZE, clamped).apply()
        _settings.update { it.copy(sessionSize = clamped) }
    }

    fun setNewPerDay(count: Int) {
        val clamped = count.coerceIn(0, 20)
        sp.edit().putInt(KEY_NEW_PER_DAY, clamped).apply()
        _settings.update { it.copy(newPerDay = clamped) }
    }

    fun setTypingQuestions(v: Boolean) {
        sp.edit().putBoolean(KEY_TYPING_QUESTIONS, v).apply()
        _settings.update { it.copy(typingQuestions = v) }
    }

    /** Boş metin otomatik yedeği kapatır. */
    fun setBackupFolder(uri: String) {
        sp.edit().putString(KEY_BACKUP_FOLDER, uri).remove(KEY_BACKUP_ERROR).apply()
        _settings.update { it.copy(backupFolder = uri, backupError = "") }
    }

    fun setBackupSuccess(at: Long) {
        sp.edit().putLong(KEY_LAST_BACKUP_AT, at).remove(KEY_BACKUP_ERROR).apply()
        _settings.update { it.copy(lastBackupAt = at, backupError = "") }
    }

    fun setBackupError(message: String) {
        sp.edit().putString(KEY_BACKUP_ERROR, message).apply()
        _settings.update { it.copy(backupError = message) }
    }

    companion object {
        const val PREF_NAME = "snapword_prefs"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_ONLINE_ENRICHMENT = "online_enrichment"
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
        private const val KEY_SESSION_SIZE = "session_size"
        private const val KEY_NEW_PER_DAY = "new_per_day"
        private const val KEY_TYPING_QUESTIONS = "typing_questions"
        private const val KEY_BACKUP_FOLDER = "backup_folder"
        private const val KEY_LAST_BACKUP_AT = "last_backup_at"
        private const val KEY_BACKUP_ERROR = "backup_error"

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

import com.snapword.app.data.local.DailyReviewStatRow
import com.snapword.app.data.local.ReviewLogEntity
import com.snapword.app.data.local.WordDao
import com.snapword.app.data.local.toEntity
import com.snapword.app.domain.BackupReview
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.DayActivity
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.ImportStats
import com.snapword.app.domain.ParsedBackup
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.Srs
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.domain.study.SessionPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

object DirectTransactionRunner : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = block()
}

private data class StatsCounts(
    val total: Int,
    val learned: Int,
    val due: Int
)

private data class StatsLists(
    val mostLooked: List<WordEntry>,
    val hardest: List<WordEntry>,
    val allTags: List<String>
)

private data class StatsReviews(
    val daily: List<DailyReviewStatRow>,
    val creationDays: List<String>
)

class WordRepository(
    private val dao: WordDao,
    private val txRunner: TransactionRunner = DirectTransactionRunner,
    private val onWidgetRefresh: () -> Unit = {}
) {
    fun observeAllWords(): Flow<List<WordEntry>> =
        dao.observeAllWords().map { list -> list.map { it.toDomain() } }

    fun observeById(id: Long): Flow<WordEntry?> =
        dao.observeById(id).map { it?.toDomain() }

    fun observeWords(
        query: String,
        filter: FilterMode,
        tag: String?,
        sort: SortMode
    ): Flow<List<WordEntry>> {
        val trimmed = query.trim()
        val ftsQuery = if (trimmed.isNotEmpty()) SearchFold.toFtsQuery(trimmed) else ""
        val useFts = ftsQuery.isNotEmpty()
        val sourceFlow = if (useFts) {
            dao.observeFtsSearch(ftsQuery).map { it.map { e -> e.toDomain() } }
        } else {
            dao.observeAllWords().map { it.map { e -> e.toDomain() } }
        }

        val foldQuery = if (!useFts) SearchFold.fold(trimmed) else ""
        val foldTag = tag?.takeIf { it.isNotBlank() }?.let { SearchFold.fold(it) }

        return sourceFlow.map { list ->
            val now = System.currentTimeMillis()
            val filtered = list.filter { w ->
                val matchesQuery = useFts || trimmed.isEmpty() ||
                    SearchFold.buildSearchNorm(w.word, w.turkish, w.note, w.tags, w.synonyms)
                        .contains(foldQuery)
                val matchesFilter = when (filter) {
                    FilterMode.ALL -> true
                    FilterMode.DUE -> !w.suspended && w.dueAt <= now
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
                    compareBy<WordEntry> { it.suspended }.thenBy { it.dueAt }
                )
                SortMode.HARDEST -> filtered.sortedWith(
                    compareByDescending<WordEntry> { it.wrongCount }.thenByDescending { it.lookupCount }
                )
            }
        }.flowOn(Dispatchers.Default)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeDashboardStats(dailyGoal: Int): Flow<DashboardStats> {
        val minuteTicker = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(60_000L)
            }
        }
        val countsFlow = combine(
            dao.observeTotalCount(),
            dao.observeLearnedCount(),
            minuteTicker.flatMapLatest { now -> dao.observeDueCount(now) }
        ) { total, learned, due ->
            StatsCounts(total = total, learned = learned, due = due)
        }

        val listsFlow = combine(
            dao.observeMostLooked(),
            dao.observeHardest(),
            dao.observeNonEmptyTags()
        ) { mostLooked, hardest, rawTags ->
            val tags = rawTags.flatMap { WordFormat.tagList(it) }
                .distinctBy { SearchFold.fold(it) }
                .sortedBy { SearchFold.fold(it) }
            StatsLists(
                mostLooked = mostLooked.map { it.toDomain() },
                hardest = hardest.map { it.toDomain() },
                allTags = tags
            )
        }

        val reviewsFlow = combine(
            dao.observeDailyReviewStats(),
            dao.observeWordCreationDays()
        ) { daily, creationDays ->
            StatsReviews(daily = daily, creationDays = creationDays)
        }

        return combine(countsFlow, listsFlow, reviewsFlow) { counts, lists, reviews ->
            val today = LocalDate.now(ZoneId.systemDefault())
            val countsByDay = HashMap<LocalDate, Int>(reviews.daily.size)
            val activeDays = HashSet<LocalDate>()
            var totalReviews = 0
            var correctReviews = 0

            for (row in reviews.daily) {
                totalReviews += row.total
                correctReviews += row.correct
                val day = runCatching { LocalDate.parse(row.day) }.getOrNull() ?: continue
                countsByDay[day] = row.total
                activeDays.add(day)
            }
            for (dayStr in reviews.creationDays) {
                runCatching { LocalDate.parse(dayStr) }.getOrNull()?.let { activeDays.add(it) }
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

            DashboardStats(
                total = counts.total,
                learned = counts.learned,
                due = counts.due,
                streak = streak,
                todayCount = countsByDay[today] ?: 0,
                dailyGoal = dailyGoal,
                totalReviews = totalReviews,
                correctReviews = correctReviews,
                last7Days = last7,
                mostLooked = lists.mostLooked,
                hardest = lists.hardest,
                allTags = lists.allTags
            )
        }.flowOn(Dispatchers.Default)
    }

    /** Bugün ilk kez çalışılan kelime sayısı; günlük yeni kelime sınırı buna göre işler. */
    suspend fun countIntroducedToday(now: Long = System.currentTimeMillis()): Int =
        dao.observeIntroducedSince(startOfDay(now)).first()

    /** Ana sayfa ve widget için oturum özeti. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSessionCounts(size: Int, newPerDay: Int): Flow<SessionCounts> {
        val ticker = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(60_000L)
            }
        }
        return ticker.flatMapLatest { now ->
            combine(
                dao.observeDueReviewCount(now),
                dao.observeUnseenCount(now),
                dao.observeIntroducedSince(startOfDay(now))
            ) { due, unseen, introduced ->
                SessionPlanner.counts(due, unseen, newPerDay - introduced, size)
            }
        }
    }

    private fun startOfDay(now: Long): Long {
        val zone = ZoneId.systemDefault()
        return Instant.ofEpochMilli(now).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
    }

    suspend fun findByWord(word: String): WordEntry? =
        dao.findByWordLower(SearchFold.normalizeKey(word))?.toDomain()

    suspend fun getById(id: Long): WordEntry? = dao.getById(id)?.toDomain()

    suspend fun getPendingWordIds(before: Long, limit: Int = 20): List<Long> =
        dao.getPendingWordIds(before, limit)

    suspend fun requeueFailed() = withContext(Dispatchers.IO) {
        txRunner.run { dao.requeueFailed() }
    }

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
        val result = txRunner.run {
            val now = System.currentTimeMillis()
            val existing = dao.findByWordLower(SearchFold.normalizeKey(entry.word))?.toDomain()
            if (existing != null) {
                val merged = if (overwriteContent) {
                    WordFormat.mergeWordFields(existing, entry, preferEnrichment = true).copy(
                        word = entry.word.trim().ifEmpty { existing.word },
                        note = entry.note.ifBlank { existing.note },
                        contextSentence = entry.contextSentence.ifBlank { existing.contextSentence },
                        enrichState = entry.enrichState,
                        updatedAt = now
                    )
                } else {
                    WordFormat.mergeWordFields(existing, entry, preferEnrichment = false).copy(
                        note = existing.note.ifBlank { entry.note },
                        contextSentence = existing.contextSentence.ifBlank { entry.contextSentence },
                        enrichState = if (existing.enrichState == WordEntry.ENRICH_DONE) existing.enrichState else entry.enrichState,
                        updatedAt = now
                    )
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
                    suspended = false,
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
        }
        requestWidgetRefresh()
        result
    }

    /**
     * ID-based enrichment write (P0-1):
     * - Returns null if the row was deleted/undone while enrichment was in-flight (never resurrects).
     * - Refuses to write if AI returned a different word than the row's word (never overwrites/deletes another entry).
     * - Only prefers AI enrichment if the row is brand-new and untouched since baseline save.
     */
    suspend fun applyEnrichment(
        baseId: Long,
        expectedUpdatedAt: Long,
        ai: WordEntry,
        isNewRow: Boolean,
        preferEnrichment: Boolean = true,
        targetEnrichState: String = WordEntry.ENRICH_DONE
    ): WordEntry? = withContext(Dispatchers.IO) {
        val updated = txRunner.run {
            val row = dao.getById(baseId)?.toDomain() ?: return@run null
            val nextState = if (row.enrichState == WordEntry.ENRICH_DONE) {
                WordEntry.ENRICH_DONE
            } else {
                targetEnrichState
            }
            if (SearchFold.normalizeKey(ai.word) != SearchFold.normalizeKey(row.word)) {
                if (row.enrichState != nextState) {
                    dao.updateWord(row.copy(enrichState = nextState).toEntity())
                }
                return@run row.copy(enrichState = nextState)
            }
            val untouched = isNewRow && row.updatedAt == expectedUpdatedAt
            val merged = WordFormat.mergeWordFields(
                base = row,
                enrichment = ai,
                preferEnrichment = preferEnrichment && untouched
            ).copy(
                id = row.id,
                word = row.word,
                note = row.note,
                contextSentence = row.contextSentence.ifBlank { ai.contextSentence },
                updatedAt = row.updatedAt,
                enrichState = nextState
            )
            dao.updateWord(merged.toEntity())
            merged
        }
        if (updated != null) requestWidgetRefresh()
        updated
    }

    /**
     * Explicit user refresh on a specific row ID (P0-2):
     * Merges non-blank fields without wiping CEFR/IPA/examples, incrementing lookupCount, or resetting SRS/learned.
     */
    suspend fun applyRefresh(
        wordId: Long,
        fresh: WordEntry,
        preferEnrichment: Boolean,
        targetEnrichState: String = WordEntry.ENRICH_DONE
    ): WordEntry? = withContext(Dispatchers.IO) {
        val updated = txRunner.run {
            val row = dao.getById(wordId)?.toDomain() ?: return@run null
            if (SearchFold.normalizeKey(fresh.word) != SearchFold.normalizeKey(row.word)) {
                return@run row
            }
            val nextState = if (row.enrichState == WordEntry.ENRICH_DONE) {
                WordEntry.ENRICH_DONE
            } else {
                targetEnrichState
            }
            val merged = WordFormat.mergeWordFields(row, fresh, preferEnrichment = preferEnrichment).copy(
                id = row.id,
                word = row.word,
                note = row.note,
                contextSentence = row.contextSentence.ifBlank { fresh.contextSentence },
                learned = row.learned,
                suspended = row.suspended,
                lookupCount = row.lookupCount,
                srsInterval = row.srsInterval,
                srsEase = row.srsEase,
                srsReps = row.srsReps,
                dueAt = row.dueAt,
                lastReviewedAt = row.lastReviewedAt,
                correctCount = row.correctCount,
                wrongCount = row.wrongCount,
                enrichState = nextState,
                updatedAt = System.currentTimeMillis()
            )
            dao.updateWord(merged.toEntity())
            merged
        }
        if (updated != null) requestWidgetRefresh()
        updated
    }

    suspend fun insertManualIfAbsent(entry: WordEntry): Boolean = withContext(Dispatchers.IO) {
        val inserted = txRunner.run {
            val key = SearchFold.normalizeKey(entry.word)
            if (dao.findByWordLower(key) != null) return@run false
            val now = System.currentTimeMillis()
            val fresh = entry.copy(
                id = 0L,
                word = entry.word.trim(),
                learned = false,
                suspended = false,
                lookupCount = 1,
                createdAt = now,
                updatedAt = now,
                dueAt = now,
                srsInterval = 0,
                srsEase = Srs.DEFAULT_EASE,
                srsReps = 0
            )
            dao.insertWord(fresh.toEntity())
            true
        }
        if (inserted) requestWidgetRefresh()
        inserted
    }

    suspend fun markEnrichState(id: Long, state: String) = withContext(Dispatchers.IO) {
        txRunner.run {
            val row = dao.getById(id)?.toDomain() ?: return@run
            if (row.enrichState != state) {
                dao.updateWord(row.copy(enrichState = state).toEntity())
            }
        }
    }

    suspend fun registerLookup(id: Long): UpsertResult? = withContext(Dispatchers.IO) {
        val result = txRunner.run {
            val existing = dao.getById(id)?.toDomain() ?: return@run null
            val updated = registerLookupOn(existing, System.currentTimeMillis())
            dao.updateWord(updated.toEntity())
            UpsertResult(id = id, lookupCount = updated.lookupCount, wasExisting = true, previous = existing)
        }
        if (result != null) requestWidgetRefresh()
        result
    }

    private fun registerLookupOn(e: WordEntry, now: Long): WordEntry {
        val penalize = e.srsInterval > 0 && e.dueAt > now
        return if (penalize) {
            val softened = maxOf(1, e.srsInterval / 2)
            e.copy(
                lookupCount = e.lookupCount + 1,
                updatedAt = now,
                srsInterval = softened,
                srsReps = maxOf(1, e.srsReps - 1),
                learned = softened >= Srs.LEARNED_THRESHOLD_DAYS,
                dueAt = now,
                srsEase = (e.srsEase - 0.1).coerceAtLeast(1.3)
            )
        } else {
            e.copy(
                lookupCount = e.lookupCount + 1,
                updatedAt = now,
                dueAt = minOf(e.dueAt, now)
            )
        }
    }

    suspend fun updateWordContent(entry: WordEntry): Boolean = withContext(Dispatchers.IO) {
        val ok = txRunner.run {
            val other = dao.findByWordLower(SearchFold.normalizeKey(entry.word))
            if (other != null && other.id != entry.id) return@run false
            val current = dao.getById(entry.id)?.toDomain() ?: return@run false
            val merged = current.copy(
                word = entry.word.trim(),
                phonetic = entry.phonetic.trim(),
                partOfSpeech = entry.partOfSpeech.trim(),
                turkish = entry.turkish.trim(),
                exampleEn = entry.exampleEn.trim(),
                exampleTr = entry.exampleTr.trim(),
                synonyms = entry.synonyms.trim(),
                antonyms = entry.antonyms.trim(),
                level = entry.level.trim(),
                note = entry.note.trim(),
                tags = entry.tags.trim(),
                contextSentence = entry.contextSentence.trim(),
                updatedAt = System.currentTimeMillis()
            )
            dao.updateWord(merged.toEntity())
            true
        }
        if (ok) requestWidgetRefresh()
        ok
    }

    suspend fun setLearned(id: Long, learned: Boolean) = withContext(Dispatchers.IO) {
        val changed = txRunner.run {
            val e = dao.getById(id)?.toDomain() ?: return@run false
            val now = System.currentTimeMillis()
            val updated = if (learned) {
                val interval = maxOf(e.srsInterval, Srs.LEARNED_THRESHOLD_DAYS)
                e.copy(
                    learned = true,
                    srsInterval = interval,
                    srsReps = maxOf(e.srsReps, 2),
                    dueAt = now + interval * Srs.DAY_MS,
                    updatedAt = now
                )
            } else {
                e.copy(learned = false, srsInterval = 0, srsReps = 0, dueAt = now, updatedAt = now)
            }
            dao.updateWord(updated.toEntity())
            true
        }
        if (changed) requestWidgetRefresh()
    }

    suspend fun setSuspended(id: Long, suspended: Boolean) = withContext(Dispatchers.IO) {
        val changed = txRunner.run {
            val e = dao.getById(id)?.toDomain() ?: return@run false
            dao.updateWord(e.copy(suspended = suspended, updatedAt = System.currentTimeMillis()).toEntity())
            true
        }
        if (changed) requestWidgetRefresh()
    }

    suspend fun applyReview(entry: WordEntry, grade: Srs.Grade): WordEntry = withContext(Dispatchers.IO) {
        val updated = txRunner.run {
            val now = System.currentTimeMillis()
            // Kelime bu arada silindiyse sahipsiz inceleme kaydı oluşturma
            val current = dao.getById(entry.id)?.toDomain() ?: return@run entry
            val r = Srs.schedule(current, grade, now)
            val correct = grade != Srs.Grade.AGAIN
            val next = current.copy(
                srsInterval = r.interval,
                srsEase = r.ease,
                srsReps = r.reps,
                dueAt = r.dueAt,
                learned = r.learned,
                lastReviewedAt = now,
                correctCount = current.correctCount + if (correct) 1 else 0,
                wrongCount = current.wrongCount + if (correct) 0 else 1
            )
            dao.updateWord(next.toEntity())
            dao.insertReview(
                ReviewLogEntity(
                    wordId = entry.id,
                    reviewedAt = now,
                    correct = correct,
                    kind = "review",
                    grade = grade.name,
                    prevInterval = current.srsInterval,
                    ease = current.srsEase
                )
            )
            next
        }
        requestWidgetRefresh()
        updated
    }

    suspend fun undoReview(previous: WordEntry) = withContext(Dispatchers.IO) {
        txRunner.run {
            // Yalnızca SRS alanlarını geri al; aradaki düzenleme ve AI içeriği korunur
            val row = dao.getById(previous.id)?.toDomain() ?: return@run
            dao.updateWord(
                row.copy(
                    learned = previous.learned,
                    srsInterval = previous.srsInterval,
                    srsEase = previous.srsEase,
                    srsReps = previous.srsReps,
                    dueAt = previous.dueAt,
                    lastReviewedAt = previous.lastReviewedAt,
                    correctCount = previous.correctCount,
                    wrongCount = previous.wrongCount
                ).toEntity()
            )
            dao.deleteLatestReviewForWord(previous.id)
        }
        requestWidgetRefresh()
    }

    suspend fun logAnswer(wordId: Long, correct: Boolean, kind: String) = withContext(Dispatchers.IO) {
        txRunner.run {
            if (dao.getById(wordId) == null) return@run
            if (correct) dao.incrementCorrect(wordId) else dao.incrementWrong(wordId)
            dao.insertReview(
                ReviewLogEntity(
                    wordId = wordId,
                    reviewedAt = System.currentTimeMillis(),
                    correct = correct,
                    kind = kind
                )
            )
        }
    }

    suspend fun undoPracticeAnswer(wordId: Long, wasCorrect: Boolean) = withContext(Dispatchers.IO) {
        txRunner.run {
            if (wasCorrect) dao.decrementCorrect(wordId) else dao.decrementWrong(wordId)
            dao.deleteLatestReviewForWord(wordId)
        }
    }

    suspend fun deleteWord(id: Long) = withContext(Dispatchers.IO) {
        txRunner.run {
            dao.deleteWordById(id)
        }
        requestWidgetRefresh()
    }

    suspend fun restoreWord(entry: WordEntry) = withContext(Dispatchers.IO) {
        txRunner.run {
            dao.upsertRestore(entry.toEntity())
        }
        requestWidgetRefresh()
    }

    suspend fun importWords(entries: List<WordEntry>): ImportStats = withContext(Dispatchers.IO) {
        var added = 0
        var updated = 0
        var skipped = 0
        val now = System.currentTimeMillis()
        val existingByKey = dao.getAllWordsOnce()
            .associateByTo(HashMap()) { it.wordLower }

        for (chunk in entries.chunked(200)) {
            txRunner.run {
                for (incoming in chunk) {
                    val cleanWord = incoming.word.trim()
                    val cleanTr = incoming.turkish.trim()
                    if (cleanWord.isEmpty() || cleanTr.isEmpty()) {
                        skipped++
                        continue
                    }
                    val key = SearchFold.normalizeKey(cleanWord)
                    val existingEntity = existingByKey[key]
                    if (existingEntity == null) {
                        val freshEntity = incoming.copy(
                            id = 0L,
                            word = cleanWord,
                            turkish = cleanTr,
                            createdAt = incoming.createdAt.takeIf { it > 0 } ?: now,
                            updatedAt = incoming.updatedAt.takeIf { it > 0 } ?: now,
                            dueAt = incoming.dueAt.takeIf { it > 0 } ?: now
                        ).toEntity()
                        val id = dao.insertWord(freshEntity)
                        existingByKey[key] = freshEntity.copy(id = id)
                        added++
                    } else {
                        val existing = existingEntity.toDomain()
                        val mergedEnrichState = if (
                            existing.enrichState == WordEntry.ENRICH_DONE ||
                            incoming.enrichState == WordEntry.ENRICH_DONE
                        ) {
                            WordEntry.ENRICH_DONE
                        } else {
                            existing.enrichState
                        }
                        val textMerged = WordFormat.mergeWordFields(existing, incoming, preferEnrichment = false).copy(
                            note = existing.note.ifBlank { incoming.note },
                            contextSentence = existing.contextSentence.ifBlank { incoming.contextSentence },
                            enrichState = mergedEnrichState,
                            updatedAt = maxOf(existing.updatedAt, incoming.updatedAt)
                        )
                        val takeProgress = incoming.lastReviewedAt > existing.lastReviewedAt ||
                            (incoming.lastReviewedAt == existing.lastReviewedAt && incoming.srsInterval > existing.srsInterval)
                        val merged = if (!takeProgress) {
                            textMerged
                        } else {
                            textMerged.copy(
                                learned = incoming.learned,
                                suspended = incoming.suspended,
                                srsInterval = incoming.srsInterval,
                                srsEase = incoming.srsEase,
                                srsReps = incoming.srsReps,
                                dueAt = incoming.dueAt,
                                lastReviewedAt = incoming.lastReviewedAt,
                                correctCount = maxOf(existing.correctCount, incoming.correctCount),
                                wrongCount = maxOf(existing.wrongCount, incoming.wrongCount),
                                lookupCount = maxOf(existing.lookupCount, incoming.lookupCount)
                            )
                        }
                        val mergedEntity = merged.toEntity()
                        dao.updateWord(mergedEntity)
                        existingByKey[key] = mergedEntity
                        updated++
                    }
                }
            }
        }
        requestWidgetRefresh()
        ImportStats(added = added, updated = updated, skipped = skipped)
    }

    suspend fun getBackupReviewsOnce(): List<BackupReview> = withContext(Dispatchers.IO) {
        val wordById = dao.getAllWordsOnce().associate { it.id to it.word }
        dao.getAllReviewsOnce().mapNotNull { r ->
            val word = wordById[r.wordId] ?: return@mapNotNull null
            BackupReview(
                word = word,
                reviewedAt = r.reviewedAt,
                correct = r.correct,
                kind = r.kind,
                grade = r.grade,
                prevInterval = r.prevInterval,
                ease = r.ease
            )
        }
    }

    suspend fun importBackup(backup: ParsedBackup): ImportStats = withContext(Dispatchers.IO) {
        val wordStats = importWords(backup.words)
        if (backup.reviews.isEmpty()) return@withContext wordStats

        val idByKey = dao.getAllWordsOnce().associate { it.wordLower to it.id }
        val seen = HashSet<Triple<Long, Long, String>>()
        var reviewsAdded = 0

        for (chunk in backup.reviews.chunked(200)) {
            txRunner.run {
                for (rev in chunk) {
                    val wordId = idByKey[SearchFold.normalizeKey(rev.word)] ?: continue
                    if (rev.reviewedAt <= 0L) continue
                    val kind = rev.kind.ifBlank { "review" }
                    if (!seen.add(Triple(wordId, rev.reviewedAt, kind))) continue
                    if (dao.countMatchingReview(wordId, rev.reviewedAt, kind) > 0) continue
                    val ease = rev.ease.takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE
                    dao.insertReview(
                        ReviewLogEntity(
                            wordId = wordId,
                            reviewedAt = rev.reviewedAt,
                            correct = rev.correct,
                            kind = kind,
                            grade = rev.grade,
                            prevInterval = rev.prevInterval.coerceAtLeast(0),
                            ease = ease
                        )
                    )
                    reviewsAdded++
                }
            }
        }
        wordStats.copy(reviewsAdded = reviewsAdded)
    }

    private fun requestWidgetRefresh() {
        runCatching { onWidgetRefresh() }
    }
}
```

## `app/src/main/java/com/snapword/app/data/repository/TranslationPipeline.kt`
```kotlin
package com.snapword.app.data.repository

import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.FreeTranslator
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.SentenceTranslation
import com.snapword.app.data.remote.suspendRunCatching
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeoutOrNull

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
        val enrichmentNote: String? = null,
        val isConfigWarning: Boolean = false,
        val enrichingWithAi: Boolean = false
    ) : LookupEvent

    /** Türkçe sözcüğün birden çok karşılığı var; kullanıcı seçene kadar hiçbir şey kaydedilmez. */
    data class Choices(val query: String, val candidates: List<DictHit>) : LookupEvent

    data class Error(
        val message: String,
        val isConfigError: Boolean = false,
        val isNetworkOffline: Boolean = false
    ) : LookupEvent
}

sealed interface SentenceLookupEvent {
    data class Loading(val sentence: String) : SentenceLookupEvent
    data class Ready(
        val result: SentenceTranslation,
        val source: LookupSource
    ) : SentenceLookupEvent
    data class Error(
        val message: String,
        val isConfigError: Boolean = false,
        val isNetworkOffline: Boolean = false
    ) : SentenceLookupEvent
}

private data class OnlineOutcome(
    val entry: WordEntry? = null,
    val usedAi: Boolean = false,
    val error: Throwable? = null,
    val timedOut: Boolean = false
)

/**
 * Hibrit çeviri hattı (v4.2):
 * 1) Defterimde zaten varsa <10 ms'de göster (enrichState == PENDING ise zenginleştirmeye devam et)
 * 2) Çevrimdışı Wiktionary+Tatoeba sözlüğünde varsa <30 ms'de anında göster
 * 3) Çevrimiçi olarak Gemini AI -> FreeTranslator sırasıyla ID tabanlı güvenle zenginleştir
 */
class TranslationPipeline(
    private val repository: WordRepository,
    private val offlineLookup: suspend (String) -> DictHit?,
    private val apiKeyProvider: () -> String,
    private val modelProvider: () -> String,
    private val onlineEnrichmentEnabled: () -> Boolean = { true },
    private val aiTranslate: suspend (word: String, context: String, apiKey: String, model: String, lockWord: Boolean) -> WordEntry =
        { w, ctx, key, model, lock -> GeminiTranslator.translate(w, key, model, contextSentence = ctx, lockWord = lock) },
    private val freeTranslate: suspend (word: String) -> WordEntry =
        { w -> FreeTranslator.translate(w) },
    private val aiEnrich: suspend (partial: WordEntry, apiKey: String, model: String) -> WordEntry =
        { p, key, model -> GeminiTranslator.enrichWord(p, key, model) },
    private val aiTranslateSentence: suspend (sentence: String, apiKey: String, model: String) -> SentenceTranslation =
        { s, key, model -> GeminiTranslator.translateSentence(s, key, model) },
    private val freeTranslateSentence: suspend (sentence: String) -> SentenceTranslation =
        { s -> FreeTranslator.translateSentence(s) },
    private val onScheduleDeferredEnrich: (Long) -> Unit = {},
    private val onScheduleDelayedSweep: () -> Unit = {},
    private val popupTimeoutMs: Long = 12_000L,
    private val turkishCandidates: suspend (String) -> List<DictHit> = { emptyList() }
) {
    constructor(
        repository: WordRepository,
        offlineDictionary: OfflineDictionary,
        prefs: PrefsStore,
        onScheduleDeferredEnrich: (Long) -> Unit = {},
        onScheduleDelayedSweep: () -> Unit = {}
    ) : this(
        repository = repository,
        offlineLookup = { offlineDictionary.lookup(it) },
        apiKeyProvider = { prefs.getApiKey() },
        modelProvider = { prefs.getModel() },
        onlineEnrichmentEnabled = { prefs.settings.value.onlineEnrichment },
        onScheduleDeferredEnrich = onScheduleDeferredEnrich,
        onScheduleDelayedSweep = onScheduleDelayedSweep,
        turkishCandidates = { offlineDictionary.turkishCandidates(it) }
    )

    fun lookupAndEnrich(
        rawText: String,
        forceRefresh: Boolean = false,
        autoSave: Boolean = true,
        initialTags: String = "",
        contextSentence: String = "",
        refreshWordId: Long? = null
    ): Flow<LookupEvent> = flow {
        val clean = GeminiTranslator.sanitizeInput(rawText)
        if (clean.isEmpty()) {
            emit(LookupEvent.Error("Geçerli bir kelime seçilmedi."))
            return@flow
        }

        val cleanContext = contextSentence.trim().take(260)
        val onlineAllowed = onlineEnrichmentEnabled()
        val apiKey = if (onlineAllowed) apiKeyProvider() else ""
        val useAi = onlineAllowed && apiKey.isNotBlank()

        // 1. Saved DB hit
        var baselineEntry: WordEntry? = null
        var initialUpsert: UpsertResult? = null
        var baselineSource: LookupSource = LookupSource.OFFLINE_DICT

        if (!forceRefresh) {
            val saved = repository.findByWord(clean)
            if (saved != null) {
                val withContext = saved.copy(
                    tags = if (initialTags.isNotBlank()) WordFormat.mergeTags(saved.tags, initialTags) else saved.tags,
                    contextSentence = saved.contextSentence.ifBlank { cleanContext }
                )
                val upsert = if (autoSave) {
                    if (initialTags.isNotBlank() || (saved.contextSentence.isBlank() && cleanContext.isNotBlank())) {
                        repository.upsertWord(withContext, overwriteContent = false, incrementLookup = true)
                    } else {
                        repository.registerLookup(saved.id)
                    }
                } else null
                val shown = if (upsert != null) repository.getById(upsert.id) ?: withContext else withContext
                val shouldResumeEnrich = onlineAllowed && shown.enrichState != WordEntry.ENRICH_DONE
                emit(
                    LookupEvent.Ready(
                        entry = shown,
                        source = LookupSource.SAVED,
                        isEnriching = shouldResumeEnrich,
                        upsertResult = upsert,
                        enrichingWithAi = useAi
                    )
                )
                if (!shouldResumeEnrich) return@flow
                baselineEntry = shown
                initialUpsert = upsert
                baselineSource = LookupSource.SAVED
            }
        }

        // 2. Instant offline dictionary hit (<30 ms)
        if (baselineEntry == null) {
            val offlineHit = if (!forceRefresh) offlineLookup(clean) else null
            if (offlineHit?.viaTurkish == true) {
                val candidates = turkishCandidates(clean)
                if (candidates.size > 1) {
                    emit(LookupEvent.Choices(clean, candidates))
                    return@flow
                }
            }
            if (offlineHit != null) {
                val hitEntry = offlineHit.toWordEntry().copy(
                    tags = initialTags.trim(),
                    contextSentence = cleanContext
                )
                val needsOnline = onlineAllowed && (useAi || hitNeedsFreeEnrichment(hitEntry))
                val toSave = hitEntry.copy(
                    enrichState = if (needsOnline) WordEntry.ENRICH_PENDING else WordEntry.ENRICH_DONE
                )
                val alreadyDone: Boolean
                if (autoSave) {
                    initialUpsert = repository.upsertWord(toSave, overwriteContent = false, incrementLookup = true)
                    baselineEntry = repository.getById(initialUpsert.id) ?: toSave.copy(id = initialUpsert.id)
                    // N7: If existing row (e.g. "run" matched from "running") is already ENRICH_DONE, skip online call.
                    alreadyDone = baselineEntry.enrichState == WordEntry.ENRICH_DONE
                } else {
                    baselineEntry = toSave
                    alreadyDone = false
                }
                val willEnrich = needsOnline && !alreadyDone
                emit(
                    LookupEvent.Ready(
                        entry = baselineEntry,
                        source = if (initialUpsert?.wasExisting == true) LookupSource.SAVED else LookupSource.OFFLINE_DICT,
                        isEnriching = willEnrich,
                        upsertResult = initialUpsert,
                        enrichingWithAi = useAi
                    )
                )
                if (!willEnrich) return@flow
            } else if (!onlineAllowed) {
                emit(
                    LookupEvent.Error(
                        message = "Çevrimdışı sözlükte bulunamadı. Ayarlar'dan çevrimiçi zenginleştirmeyi açabilirsin.",
                        isNetworkOffline = true
                    )
                )
                return@flow
            } else {
                emit(LookupEvent.Loading(clean))
            }
        }

        // 3. Background online enrichment with timeout & Gemini -> FreeTranslator fallback
        val target = baselineEntry?.word ?: clean
        val effectiveContext = baselineEntry?.contextSentence?.ifBlank { cleanContext } ?: cleanContext
        val lockWord = baselineEntry != null || refreshWordId != null || forceRefresh
        val outcome = fetchOnline(
            target = target,
            context = effectiveContext,
            apiKey = apiKey,
            model = modelProvider(),
            useAi = useAi,
            lockWord = lockWord
        )

        val enriched = outcome.entry
        if (enriched != null) {
            // P2-1: Keep ENRICH_PENDING when user has an API key but Gemini fell back to FreeTranslator.
            val targetEnrichState = if (outcome.usedAi || !useAi) WordEntry.ENRICH_DONE else WordEntry.ENRICH_PENDING
            val tagged = enriched.copy(
                tags = initialTags.trim(),
                contextSentence = effectiveContext,
                enrichState = targetEnrichState
            )
            val prefer = outcome.usedAi
            var refreshMismatchNote: String? = null

            val shown: WordEntry = when {
                autoSave && initialUpsert != null && baselineEntry != null -> {
                    // P0-1: Always update by ID, never re-lookup by AI-returned word.
                    // Never resurrect if user already undid the row.
                    val updated = repository.applyEnrichment(
                        baseId = baselineEntry.id,
                        expectedUpdatedAt = baselineEntry.updatedAt,
                        ai = tagged,
                        isNewRow = !initialUpsert.wasExisting,
                        preferEnrichment = prefer,
                        targetEnrichState = targetEnrichState
                    ) ?: return@flow
                    updated
                }
                // R1: Persist explicit refresh on a known saved row ID even when autoSave is false.
                refreshWordId != null -> {
                    val refreshed = repository.applyRefresh(
                        wordId = refreshWordId,
                        fresh = tagged,
                        preferEnrichment = prefer,
                        targetEnrichState = targetEnrichState
                    ) ?: tagged
                    if (SearchFold.normalizeKey(tagged.word) != SearchFold.normalizeKey(refreshed.word)) {
                        refreshMismatchNote = "Farklı kelime döndü, mevcut kayıt korundu"
                    }
                    refreshed
                }
                autoSave -> {
                    val merged = if (baselineEntry != null) {
                        WordFormat.mergeWordFields(baselineEntry, tagged, preferEnrichment = prefer)
                    } else tagged
                    val saved = repository.upsertWord(
                        entry = merged,
                        overwriteContent = forceRefresh,
                        incrementLookup = !forceRefresh
                    )
                    initialUpsert = saved
                    repository.getById(saved.id) ?: merged.copy(id = saved.id)
                }
                else -> {
                    // R2: Stamp actual targetEnrichState instead of inheriting baselineEntry.enrichState.
                    val merged = if (baselineEntry != null) {
                        WordFormat.mergeWordFields(baselineEntry, tagged, preferEnrichment = prefer)
                    } else tagged
                    merged.copy(enrichState = targetEnrichState)
                }
            }

            if (targetEnrichState == WordEntry.ENRICH_PENDING && (autoSave || refreshWordId != null)) {
                onScheduleDelayedSweep()
            }

            val note = when {
                refreshMismatchNote != null -> refreshMismatchNote
                useAi && !outcome.usedAi -> "Gemini yoğun — ücretsiz sözlük gösteriliyor"
                else -> null
            }

            emit(
                LookupEvent.Ready(
                    entry = shown,
                    source = if (refreshMismatchNote != null) LookupSource.SAVED
                    else if (outcome.usedAi) LookupSource.AI else LookupSource.FREE_ONLINE,
                    isEnriching = false,
                    upsertResult = initialUpsert,
                    enrichmentNote = note
                )
            )
        } else {
            val tx = outcome.error as? LookupException
            if (baselineEntry != null) {
                if (tx?.isConfigError == true) {
                    if (autoSave && initialUpsert != null) {
                        repository.markEnrichState(initialUpsert.id, WordEntry.ENRICH_FAILED)
                    }
                    emit(
                        LookupEvent.Ready(
                            entry = baselineEntry,
                            source = baselineSource,
                            isEnriching = false,
                            upsertResult = initialUpsert,
                            enrichmentNote = "API anahtarı geçersiz — Ayarlar'dan düzelt",
                            isConfigWarning = true
                        )
                    )
                } else {
                    if (autoSave && initialUpsert != null) {
                        onScheduleDeferredEnrich(initialUpsert.id)
                    }
                    val note = when {
                        outcome.timedOut -> "Bağlantı yavaş — çevrimdışı sözlük gösteriliyor"
                        tx?.isNetworkOffline == true -> "Çevrimdışı mod — Wiktionary"
                        else -> "Çevrimdışı sözlük gösteriliyor"
                    }
                    emit(
                        LookupEvent.Ready(
                            entry = baselineEntry,
                            source = baselineSource,
                            isEnriching = false,
                            upsertResult = initialUpsert,
                            enrichmentNote = note
                        )
                    )
                }
            } else {
                emit(
                    LookupEvent.Error(
                        message = when {
                            outcome.timedOut -> "İstek zaman aşımına uğradı. Tekrar dene."
                            else -> tx?.message ?: "Çeviri alınamadı. İnternet bağlantını kontrol et."
                        },
                        isConfigError = tx?.isConfigError == true,
                        isNetworkOffline = tx?.isNetworkOffline == true
                    )
                )
            }
        }
    }.catch { e ->
        if (e is CancellationException) throw e
        emit(LookupEvent.Error("Kayıt sırasında hata oluştu."))
    }.flowOn(Dispatchers.IO)

    fun translateSentence(rawText: String): Flow<SentenceLookupEvent> = flow {
        val clean = rawText.replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) {
            emit(SentenceLookupEvent.Error("Çevrilecek bir mesaj bulunamadı."))
            return@flow
        }
        if (!onlineEnrichmentEnabled()) {
            emit(
                SentenceLookupEvent.Error(
                    message = "Tam cümle çevirisi için Ayarlar'dan çevrimiçi zenginleştirmeyi aç.",
                    isNetworkOffline = true
                )
            )
            return@flow
        }
        emit(SentenceLookupEvent.Loading(clean))

        val apiKey = apiKeyProvider()
        val useAi = apiKey.isNotBlank()
        val outcome: Pair<SentenceTranslation, LookupSource>? = if (useAi) {
            // P2-2: Apply the same 8s/4s split timeout used in fetchOnline.
            val aiTimeoutMs = minOf(8_000L, (popupTimeoutMs * 2) / 3)
            val freeTimeoutMs = maxOf(3_000L, popupTimeoutMs - aiTimeoutMs)
            var aiErr: Throwable? = null
            val aiOutcome = withTimeoutOrNull(aiTimeoutMs) {
                val aiRes = suspendRunCatching { aiTranslateSentence(clean, apiKey, modelProvider()) }
                if (aiRes.isSuccess) {
                    aiRes.getOrThrow() to LookupSource.AI
                } else {
                    aiErr = aiRes.exceptionOrNull()
                    null
                }
            }
            if (aiOutcome != null) {
                aiOutcome
            } else {
                val err = aiErr as? LookupException
                if (err?.isConfigError == true || err?.isNetworkOffline == true) {
                    throw err
                }
                withTimeoutOrNull(freeTimeoutMs) {
                    freeTranslateSentence(clean) to LookupSource.FREE_ONLINE
                }
            }
        } else {
            withTimeoutOrNull(popupTimeoutMs) {
                freeTranslateSentence(clean) to LookupSource.FREE_ONLINE
            }
        }

        if (outcome == null) {
            emit(SentenceLookupEvent.Error("Cümle çevirisi zaman aşımına uğradı. Tekrar dene."))
        } else {
            emit(SentenceLookupEvent.Ready(outcome.first, outcome.second))
        }
    }.catch { e ->
        if (e is CancellationException) throw e
        val tx = e as? LookupException
        emit(
            SentenceLookupEvent.Error(
                message = tx?.message ?: "Cümle çevrilemedi. Bağlantını kontrol et.",
                isConfigError = tx?.isConfigError == true,
                isNetworkOffline = tx?.isNetworkOffline == true
            )
        )
    }.flowOn(Dispatchers.IO)

    private suspend fun fetchOnline(
        target: String,
        context: String,
        apiKey: String,
        model: String,
        useAi: Boolean,
        lockWord: Boolean
    ): OnlineOutcome {
        if (useAi) {
            val aiTimeoutMs = minOf(8_000L, (popupTimeoutMs * 2) / 3)
            val freeTimeoutMs = maxOf(3_000L, popupTimeoutMs - aiTimeoutMs)

            var aiErr: Throwable? = null
            var aiTimedOut = false
            val aiOutcome = withTimeoutOrNull(aiTimeoutMs) {
                val aiRes = suspendRunCatching { aiTranslate(target, context, apiKey, model, lockWord) }
                if (aiRes.isSuccess) {
                    OnlineOutcome(entry = aiRes.getOrThrow(), usedAi = true)
                } else {
                    aiErr = aiRes.exceptionOrNull()
                    null
                }
            }
            if (aiOutcome != null) return aiOutcome
            if (aiErr == null) aiTimedOut = true

            val tx = aiErr as? LookupException
            if (tx?.isConfigError == true || tx?.isNetworkOffline == true) {
                return OnlineOutcome(error = aiErr)
            }

            // Non-config Gemini error or timeout: fall back to FreeTranslator within remaining budget
            val freeOutcome = withTimeoutOrNull(freeTimeoutMs) {
                val freeRes = suspendRunCatching { freeTranslate(target) }
                if (freeRes.isSuccess) {
                    OnlineOutcome(entry = freeRes.getOrThrow(), usedAi = false)
                } else {
                    OnlineOutcome(error = aiErr ?: freeRes.exceptionOrNull(), timedOut = aiTimedOut && freeRes.exceptionOrNull() == null)
                }
            }
            return freeOutcome ?: OnlineOutcome(error = aiErr, timedOut = true)
        } else {
            val timed = withTimeoutOrNull(popupTimeoutMs) {
                val freeRes = suspendRunCatching { freeTranslate(target) }
                if (freeRes.isSuccess) {
                    OnlineOutcome(entry = freeRes.getOrThrow(), usedAi = false)
                } else {
                    OnlineOutcome(error = freeRes.exceptionOrNull())
                }
            }
            return timed ?: OnlineOutcome(timedOut = true)
        }
    }

    private fun hitNeedsFreeEnrichment(hit: WordEntry): Boolean =
        hit.turkish.isBlank() ||
            hit.exampleEn.isBlank() ||
            hit.exampleTr.isBlank() ||
            hit.phonetic.isBlank()

    /** Manuel Ekle için "Boş alanları doldur": kullanıcının yazdığı alanları ASLA ezmez. */
    suspend fun fillMissingFields(partial: WordEntry): WordEntry {
        val target = partial.word.trim().ifEmpty { partial.turkish.trim() }
        if (target.isEmpty()) {
            throw LookupException("Önce İngilizce kelime veya Türkçe anlam yaz.")
        }

        var working = partial
        // 1. Offline dictionary fills empty fields instantly
        offlineLookup(target)?.let { hit ->
            working = WordFormat.mergeWordFields(working, hit.toWordEntry(), preferEnrichment = false)
        }

        if (!onlineEnrichmentEnabled()) return working

        // 2. If key fields are still blank, enrich online without overwriting user text
        val needsOnline = working.turkish.isBlank() ||
            working.word.isBlank() ||
            working.exampleEn.isBlank() ||
            working.exampleTr.isBlank() ||
            working.phonetic.isBlank() ||
            working.level.isBlank()

        if (needsOnline) {
            val apiKey = apiKeyProvider()
            val online = if (apiKey.isNotBlank()) {
                val aiTimeoutMs = minOf(8_000L, (popupTimeoutMs * 2) / 3)
                val freeTimeoutMs = maxOf(3_000L, popupTimeoutMs - aiTimeoutMs)
                var aiErr: Throwable? = null
                val aiEntry = withTimeoutOrNull(aiTimeoutMs) {
                    val aiRes = suspendRunCatching { aiEnrich(working, apiKey, modelProvider()) }
                    if (aiRes.isSuccess) {
                        aiRes.getOrThrow()
                    } else {
                        aiErr = aiRes.exceptionOrNull()
                        null
                    }
                }
                if (aiEntry != null) {
                    aiEntry
                } else {
                    val tx = aiErr as? LookupException
                    if (tx?.isConfigError == true || tx?.isNetworkOffline == true) {
                        null
                    } else {
                        withTimeoutOrNull(freeTimeoutMs) {
                            suspendRunCatching {
                                WordFormat.mergeWordFields(working, freeTranslate(target), preferEnrichment = false)
                            }.getOrNull()
                        }
                    }
                }
            } else {
                withTimeoutOrNull(popupTimeoutMs) {
                    suspendRunCatching {
                        WordFormat.mergeWordFields(working, freeTranslate(target), preferEnrichment = false)
                    }.getOrNull()
                }
            }
            if (online != null) working = online
        }

        return working
    }
}
```

## `app/src/main/java/com/snapword/app/data/remote/HttpClientFactory.kt`
```kotlin
package com.snapword.app.data.remote

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object HttpClientFactory {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
```

## `app/src/main/java/com/snapword/app/data/remote/OkHttpExt.kt`
```kotlin
package com.snapword.app.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.resumeWithException

class LookupException(
    message: String,
    val isConfigError: Boolean = false,
    val isNetworkOffline: Boolean = false,
    val isRateLimit: Boolean = false,
    val isTransient: Boolean = false
) : Exception(message)

data class KeyWordHint(
    val word: String,
    val turkish: String
)

data class SentenceTranslation(
    val original: String,
    val translation: String,
    val keyWords: List<KeyWordHint> = emptyList(),
    val wasTruncated: Boolean = false
)

suspend fun <T> OkHttpClient.await(request: Request, read: (Response) -> T): T =
    suspendCancellableCoroutine { cont ->
        val call = newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isCancelled) return
                cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (cont.isCancelled) {
                    response.close()
                    return
                }
                val result = runCatching { response.use(read) }
                cont.resumeWith(result)
            }
        })
    }

inline fun <T> suspendRunCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

fun Throwable.isNetworkOfflineError(): Boolean = when (this) {
    is UnknownHostException,
    is ConnectException,
    is NoRouteToHostException,
    is SocketException -> true
    is SocketTimeoutException -> false
    is IOException -> true
    else -> false
}
```

## `app/src/main/java/com/snapword/app/data/remote/GeminiTranslator.kt`
```kotlin
package com.snapword.app.data.remote

import com.snapword.app.data.local.PrefsStore
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.domain.optString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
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
import java.util.concurrent.ConcurrentHashMap

typealias TranslationException = LookupException

object GeminiTranslator {

    data class StoryResult(
        val title: String,
        val storyEn: String,
        val storyTr: String,
        val usedModel: String
    )

    private data class ModelCaps(
        val thinkingLevel: String?,
        val includeJsonMime: Boolean
    )

    private const val MAX_INPUT_LENGTH = 120
    private const val MAX_SENTENCE_LENGTH = 500
    private const val MAX_CONTEXT_LENGTH = 260
    private const val RATE_LIMIT_COOLDOWN_MS = 60_000L

    private val jsonMediaType = "application/json; charset=UTF-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true }

    private val modelCapsCache = ConcurrentHashMap<String, ModelCaps>()
    private val rateLimitedUntil = ConcurrentHashMap<String, Long>()

    internal fun clearCaches() {
        modelCapsCache.clear()
        rateLimitedUntil.clear()
    }

    fun sanitizeInput(raw: String, maxLength: Int = MAX_INPUT_LENGTH): String {
        val cleaned = raw
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(
                '.', ',', '!', '?', ';', ':', '"', '\'', '(', ')', '[', ']', '{', '}',
                '“', '”', '‘', '’', '«', '»', '-', '–', '—', '*', '…'
            )
        if (cleaned.length <= maxLength) return cleaned
        val cut = cleaned.substring(0, maxLength)
        val lastSpace = cut.lastIndexOf(' ')
        return (if (lastSpace > maxLength / 3) cut.substring(0, lastSpace) else cut).trim()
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
        contextSentence: String = "",
        lockWord: Boolean = false,
        client: OkHttpClient = HttpClientFactory.client
    ): WordEntry = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw LookupException(
                "Gemini API anahtarı ayarlanmamış. Ayarlar'dan ücretsiz anahtarını gir.",
                isConfigError = true
            )
        }
        val cleanWord = sanitizeInput(word)
        if (cleanWord.isEmpty()) {
            throw LookupException("Geçerli bir kelime seçilmedi.")
        }
        val cleanContext = sanitizeInput(contextSentence, maxLength = MAX_CONTEXT_LENGTH)
        val (entry, _) = callWithFallback(
            prompt = buildPrompt(cleanWord, cleanContext, lockWord = lockWord),
            apiKey = apiKey.trim(),
            preferredModel = sanitizeModel(model),
            initialThinkingLevel = "MINIMAL",
            client = client,
            parse = { text -> parseResult(text, cleanWord) }
        )
        entry
    }

    suspend fun translateSentence(
        sentence: String,
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): SentenceTranslation = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw LookupException(
                "Gemini API anahtarı ayarlanmamış. Ayarlar'dan ücretsiz anahtarını gir.",
                isConfigError = true
            )
        }
        val normalized = sentence.replace(Regex("\\s+"), " ").trim()
        val wasTruncated = normalized.length > MAX_SENTENCE_LENGTH
        val cleanSentence = if (wasTruncated) {
            val cut = normalized.substring(0, MAX_SENTENCE_LENGTH)
            val lastSpace = cut.lastIndexOf(' ')
            (if (lastSpace > MAX_SENTENCE_LENGTH / 2) cut.substring(0, lastSpace) else cut).trim()
        } else {
            normalized
        }
        if (cleanSentence.isEmpty()) {
            throw LookupException("Çevrilecek geçerli bir metin bulunamadı.")
        }
        val (result, _) = callWithFallback(
            prompt = buildSentencePrompt(cleanSentence),
            apiKey = apiKey.trim(),
            preferredModel = sanitizeModel(model),
            initialThinkingLevel = "MINIMAL",
            client = client,
            parse = { text -> parseSentenceResult(text, cleanSentence, wasTruncated = wasTruncated) }
        )
        result
    }

    suspend fun enrichWord(
        partial: WordEntry,
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): WordEntry = withContext(Dispatchers.IO) {
        val target = partial.word.ifBlank { partial.turkish }
        val fresh = translate(
            word = target,
            apiKey = apiKey,
            model = model,
            contextSentence = partial.contextSentence,
            lockWord = partial.word.isNotBlank(),
            client = client
        )
        WordFormat.mergeWordFields(partial, fresh, preferEnrichment = false)
    }

    suspend fun generateStory(
        words: List<WordEntry>,
        level: String,
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): StoryResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw LookupException(
                "Hikâye üretmek için Ayarlar'dan ücretsiz Gemini API anahtarını gir.",
                isConfigError = true
            )
        }
        val cleanWords = words.map { it.word.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanWords.size < 2) {
            throw LookupException("Hikâye üretmek için en az 2 kelime gerekli.")
        }
        val safeLevel = level.uppercase().takeIf { it.matches(Regex("[ABC][12]")) } ?: "B1"

        val (story, usedModel) = callWithFallback(
            prompt = buildStoryPrompt(cleanWords, safeLevel),
            apiKey = apiKey.trim(),
            preferredModel = sanitizeModel(model),
            initialThinkingLevel = "LOW",
            client = client,
            parse = { text -> parseStoryResult(text) }
        )
        story.copy(usedModel = usedModel)
    }

    suspend fun testConnection(
        apiKey: String,
        model: String,
        client: OkHttpClient = HttpClientFactory.client
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            throw LookupException("Önce API anahtarını gir.", isConfigError = true)
        }
        val cleanModel = sanitizeModel(model)
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$cleanModel")
            .get()
            .addHeader("x-goog-api-key", cleanKey)
            .build()

        try {
            client.await(req) { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw LookupException(
                        friendlyHttpMessage(resp.code, cleanModel, body),
                        isConfigError = resp.code in listOf(400, 401, 403, 404)
                    )
                }
                val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
                root?.optString("displayName")?.ifBlank { cleanModel } ?: cleanModel
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: LookupException) {
            throw e
        } catch (_: SocketTimeoutException) {
            throw LookupException("Sunucu zamanında yanıt vermedi.", isTransient = true)
        } catch (e: Exception) {
            if (e.isNetworkOfflineError()) {
                throw LookupException("İnternet bağlantısı yok.", isNetworkOffline = true)
            }
            throw LookupException("Bağlantı hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private suspend fun <T> callWithFallback(
        prompt: String,
        apiKey: String,
        preferredModel: String,
        initialThinkingLevel: String,
        client: OkHttpClient,
        parse: (String) -> T
    ): Pair<T, String> {
        val allModels = (listOf(preferredModel) + PrefsStore.FALLBACK_MODELS).distinct()
        val now = System.currentTimeMillis()
        val activeModels = allModels.filter { (rateLimitedUntil[it] ?: 0L) <= now }
        val modelsToTry = activeModels.ifEmpty { allModels }
        var lastError: LookupException? = null
        var sawTransientOrRateLimit = false
        var sawRateLimit = false

        for (candidateModel in modelsToTry) {
            val cacheKey = "$candidateModel|$initialThinkingLevel"
            val cached = modelCapsCache[cacheKey]
            var thinkingLevel: String? = if (cached != null) cached.thinkingLevel else initialThinkingLevel
            var includeJsonMime = cached?.includeJsonMime ?: true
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
                    val parsed = parse(text)
                    modelCapsCache[cacheKey] = ModelCaps(thinkingLevel, includeJsonMime)
                    return parsed to candidateModel
                } catch (e: CancellationException) {
                    throw e
                } catch (e: HttpError) {
                    val bodyLower = e.body.lowercase()
                    when {
                        e.code == 401 || e.code == 403 -> {
                            throw LookupException(
                                friendlyHttpMessage(e.code, candidateModel, e.body),
                                isConfigError = true
                            )
                        }
                        e.code == 400 && bodyLower.contains("api key") -> {
                            throw LookupException(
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
                        e.code == 429 -> {
                            rateLimitedUntil[candidateModel] = System.currentTimeMillis() + RATE_LIMIT_COOLDOWN_MS
                            sawRateLimit = true
                            sawTransientOrRateLimit = true
                            lastError = LookupException(
                                friendlyHttpMessage(e.code, candidateModel, e.body),
                                isRateLimit = true
                            )
                            break@modelLoop
                        }
                        e.code in 500..599 && attempt < 2 -> {
                            sawTransientOrRateLimit = true
                            delay(800L * attempt)
                            continue@modelLoop
                        }
                        e.code == 404 -> {
                            lastError = LookupException(friendlyHttpMessage(e.code, candidateModel, e.body))
                            break@modelLoop
                        }
                        e.code in 500..599 -> {
                            sawTransientOrRateLimit = true
                            lastError = LookupException(
                                friendlyHttpMessage(e.code, candidateModel, e.body),
                                isTransient = true
                            )
                            break@modelLoop
                        }
                        else -> {
                            throw LookupException(
                                friendlyHttpMessage(e.code, candidateModel, e.body),
                                isConfigError = e.code == 400
                            )
                        }
                    }
                } catch (e: LookupException) {
                    if (e.isConfigError || e.isNetworkOffline) throw e
                    if (e.isRateLimit) {
                        sawRateLimit = true
                        sawTransientOrRateLimit = true
                    } else if (e.isTransient) {
                        sawTransientOrRateLimit = true
                    }
                    lastError = e
                    break@modelLoop
                } catch (_: SocketTimeoutException) {
                    if (attempt < 2) continue@modelLoop
                    sawTransientOrRateLimit = true
                    lastError = LookupException(
                        "Sunucu zamanında yanıt vermedi. Tekrar dene.",
                        isTransient = true
                    )
                    break@modelLoop
                } catch (e: Exception) {
                    if (e.isNetworkOfflineError()) {
                        throw LookupException(
                            "İnternet bağlantısı yok. Bağlantını kontrol edip tekrar dene.",
                            isNetworkOffline = true
                        )
                    }
                    lastError = LookupException("Bağlantı veya ayrıştırma hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
                    break@modelLoop
                }
            }
        }
        val finalErr = lastError ?: LookupException(
            "Ücretsiz Gemini modellerine şu an ulaşılamıyor.",
            isTransient = true
        )
        if (sawTransientOrRateLimit && !finalErr.isTransient && !finalErr.isRateLimit) {
            throw LookupException(
                message = finalErr.message ?: "Ücretsiz Gemini modellerine şu an ulaşılamıyor.",
                isRateLimit = sawRateLimit,
                isTransient = true
            )
        }
        throw finalErr
    }

    private class HttpError(val code: Int, val body: String) : Exception("HTTP $code")

    private suspend fun callApi(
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

        return client.await(req) { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw HttpError(resp.code, body)

            val root = json.parseToJsonElement(body).jsonObject
            val candidates = root["candidates"]?.jsonArray
            if (candidates.isNullOrEmpty()) {
                val blockReason = root["promptFeedback"]?.jsonObject?.optString("blockReason").orEmpty()
                throw LookupException(
                    if (blockReason.isNotEmpty()) "İçerik filtrelendi ($blockReason)."
                    else "Model boş yanıt döndü, tekrar dene."
                )
            }
            val candidate0 = candidates[0].jsonObject
            val finishReason = candidate0.optString("finishReason").uppercase()
            if (finishReason in BLOCKED_FINISH_REASONS) {
                throw LookupException("İçerik filtrelendi ($finishReason).")
            }
            val parts = candidate0["content"]?.jsonObject?.get("parts")?.jsonArray
                ?: throw LookupException("Model boş yanıt döndü, tekrar dene.")
            val text = buildString {
                for (partEl in parts) {
                    val p = partEl.jsonObject
                    val isThought = (p["thought"] as? JsonPrimitive)?.booleanOrNull == true
                    if (!isThought && p.containsKey("text")) {
                        append(p["text"]?.jsonPrimitive?.content.orEmpty())
                    }
                }
            }.trim()
            if (text.isBlank()) throw LookupException("Model boş yanıt döndü, tekrar dene.")
            text
        }
    }

    internal fun parseResult(rawText: String, cleanWord: String): WordEntry {
        val parsed = try {
            json.parseToJsonElement(extractJsonObject(stripThoughtTags(rawText))).jsonObject
        } catch (_: Exception) {
            throw LookupException("Yanıt anlaşılamadı, tekrar dene.")
        }

        val turkish = parsed.optString("turkish")
        if (turkish.isEmpty()) throw LookupException("Çeviri yanıtı boş döndü, tekrar dene.")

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

    internal fun parseSentenceResult(
        rawText: String,
        original: String,
        wasTruncated: Boolean = false
    ): SentenceTranslation {
        val parsed = try {
            json.parseToJsonElement(extractJsonObject(stripThoughtTags(rawText))).jsonObject
        } catch (_: Exception) {
            throw LookupException("Cümle çevirisi anlaşılamadı, tekrar dene.")
        }
        val translation = parsed.optString("translation")
        if (translation.isEmpty()) {
            throw LookupException("Cümle çevirisi boş döndü, tekrar dene.")
        }
        val keyWords = mutableListOf<KeyWordHint>()
        val arr = parsed["keyWords"]?.let { runCatching { it.jsonArray }.getOrNull() }
        if (arr != null) {
            for (el in arr) {
                val obj = runCatching { el.jsonObject }.getOrNull() ?: continue
                val w = obj.optString("word")
                val tr = obj.optString("turkish")
                if (w.isNotEmpty()) {
                    keyWords.add(KeyWordHint(word = w, turkish = tr))
                }
                if (keyWords.size >= 3) break
            }
        }
        return SentenceTranslation(
            original = original,
            translation = translation,
            keyWords = keyWords,
            wasTruncated = wasTruncated
        )
    }

    private fun parseStoryResult(rawText: String): StoryResult {
        val parsed = try {
            json.parseToJsonElement(extractJsonObject(stripThoughtTags(rawText))).jsonObject
        } catch (_: Exception) {
            throw LookupException("Hikâye yanıtı anlaşılamadı, tekrar dene.")
        }
        val storyEn = parsed.optString("storyEn")
        val storyTr = parsed.optString("storyTr")
        val title = parsed.optString("title").ifEmpty { "Mini Hikâye" }
        if (storyEn.isEmpty()) {
            throw LookupException("Hikâye boş döndü, tekrar dene.")
        }
        return StoryResult(title = title, storyEn = storyEn, storyTr = storyTr, usedModel = "")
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

    internal fun buildPrompt(cleanWord: String, contextSentence: String, lockWord: Boolean = false): String {
        val quoted = Json.encodeToString(cleanWord)
        val contextLine = if (contextSentence.isNotBlank() && !contextSentence.equals(cleanWord, ignoreCase = true)) {
            "\n            Original sentence where the user saw this word: ${Json.encodeToString(contextSentence)}\n            Choose the meaning that fits this sentence context."
        } else ""
        val rulesBlock = if (lockWord) {
            """
            Rules:
            - The text is an English dictionary entry. Analyze exactly this English word or phrase.
            - Return it unchanged in "word", even if it also looks Turkish or inflected.
            """.trimIndent()
        } else {
            """
            Rules:
            - If the text is English, analyze it as an English word or short expression.
            - If the text is Turkish, find the most common English equivalent and analyze THAT English word.
            - If the text is an inflected form (e.g. "running", "went", "mice"), use the base/dictionary form in "word"
              unless the inflected form is itself a common lexical item.
            - If it is a long sentence, pick the most important/difficult word or idiom in it.
            """.trimIndent()
        }
        return """
            You are a concise English-to-Turkish vocabulary tutor.
            The user selected this text: $quoted$contextLine

            $rulesBlock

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

    private fun buildSentencePrompt(cleanSentence: String): String {
        val quoted = Json.encodeToString(cleanSentence)
        return """
            You are a concise English-Turkish translator for Turkish vocabulary learners.
            Translate this text naturally: $quoted
            - If the text is mostly English, translate it into natural Turkish and pick up to 3 useful English words or idioms worth learning (with short Turkish meanings).
            - If the text is mostly Turkish, translate it into natural English and pick up to 3 useful English words from your translation (with short Turkish meanings).

            Return ONLY a valid JSON object (no markdown, no explanation):
            {
              "translation": "natural full translation",
              "keyWords": [
                { "word": "English word or phrase", "turkish": "short Turkish meaning" }
              ]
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

    private val BLOCKED_FINISH_REASONS = setOf("SAFETY", "RECITATION", "BLOCKLIST", "PROHIBITED_CONTENT")
}
```

## `app/src/main/java/com/snapword/app/data/remote/FreeTranslator.kt`
```kotlin
package com.snapword.app.data.remote

import com.snapword.app.domain.TextTokenizer
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.optString
import kotlinx.coroutines.CancellationException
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
            throw LookupException("Geçerli bir kelime seçilmedi.")
        }

        try {
            if (looksTurkish(cleanWord)) {
                return@withContext translateFromTurkish(cleanWord, client)
            }

            val (dict, trMeaning) = coroutineScope {
                val dictDeferred = async { suspendRunCatching { fetchDictionary(cleanWord, client) }.getOrNull() }
                val trDeferred = async { fetchMyMemory(cleanWord, "en|tr", client) }
                dictDeferred.await() to trDeferred.await()
            }

            val enWord = dict?.word?.ifBlank { cleanWord } ?: cleanWord

            // Türkçe diakritiksiz yazılmış kelime (ör. "kalem") ise ters yönü dene
            if (dict == null && (trMeaning.isBlank() || trMeaning.equals(cleanWord, ignoreCase = true))) {
                val reverseEn = fetchMyMemory(cleanWord, "tr|en", client)
                if (reverseEn.isNotBlank() && !reverseEn.equals(cleanWord, ignoreCase = true)) {
                    val primaryEn = reverseEn.substringBefore(',').trim()
                    val reverseDict = suspendRunCatching { fetchDictionary(primaryEn, client) }.getOrNull()
                    val exampleTr = reverseDict?.exampleEn?.takeIf { it.isNotBlank() }
                        ?.let { suspendRunCatching { fetchMyMemory(it, "en|tr", client) }.getOrDefault("") }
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
                throw LookupException("Ücretsiz sözlükten çeviri alınamadı, tekrar dene.")
            }

            val exampleEn = dict?.exampleEn.orEmpty()
            val exampleTr = if (exampleEn.isNotBlank()) {
                suspendRunCatching { fetchMyMemory(exampleEn, "en|tr", client) }.getOrDefault("")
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: LookupException) {
            throw e
        } catch (_: SocketTimeoutException) {
            throw LookupException("Sözlük sunucusu zamanında yanıt vermedi. Tekrar dene.", isTransient = true)
        } catch (e: Exception) {
            if (e.isNetworkOfflineError()) {
                throw LookupException(
                    "İnternet bağlantısı yok. Bağlantını kontrol edip tekrar dene.",
                    isNetworkOffline = true
                )
            }
            throw LookupException("Ücretsiz çeviri hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private const val MAX_SENTENCE_LENGTH = 450

    suspend fun translateSentence(
        rawSentence: String,
        client: OkHttpClient = HttpClientFactory.client
    ): SentenceTranslation = withContext(Dispatchers.IO) {
        val normalized = rawSentence.replace(Regex("\\s+"), " ").trim()
        val wasTruncated = normalized.length > MAX_SENTENCE_LENGTH
        val clean = if (wasTruncated) {
            val cut = normalized.substring(0, MAX_SENTENCE_LENGTH)
            val lastSpace = cut.lastIndexOf(' ')
            (if (lastSpace > MAX_SENTENCE_LENGTH / 2) cut.substring(0, lastSpace) else cut).trim()
        } else {
            normalized
        }
        if (clean.isEmpty()) {
            throw LookupException("Çevrilecek geçerli bir metin bulunamadı.")
        }
        try {
            val isTurkish = looksTurkish(clean)
            val pair = if (isTurkish) "tr|en" else "en|tr"
            val translated = fetchMyMemory(clean, pair, client)
            if (translated.isBlank()) {
                throw LookupException("Ücretsiz çeviri alınamadı, tekrar dene.")
            }
            val englishSource = if (isTurkish) translated else clean
            val keywords = TextTokenizer.extractPickableWords(englishSource, maxCount = 12)
                .filter { it.length >= 4 }
                .distinctBy { it.lowercase(Locale.ROOT) }
                .take(3)
                .map { KeyWordHint(word = it, turkish = "") }
            SentenceTranslation(
                original = clean,
                translation = translated,
                keyWords = keywords,
                wasTruncated = wasTruncated
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: LookupException) {
            throw e
        } catch (_: SocketTimeoutException) {
            throw LookupException("Çeviri sunucusu zamanında yanıt vermedi. Tekrar dene.", isTransient = true)
        } catch (e: Exception) {
            if (e.isNetworkOfflineError()) {
                throw LookupException(
                    "İnternet bağlantısı yok. Bağlantını kontrol edip tekrar dene.",
                    isNetworkOffline = true
                )
            }
            throw LookupException("Ücretsiz çeviri hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private suspend fun translateFromTurkish(cleanTr: String, client: OkHttpClient): WordEntry {
        val enCandidate = fetchMyMemory(cleanTr, "tr|en", client).substringBefore(',').trim()
        if (enCandidate.isEmpty()) {
            throw LookupException("Türkçe kelimenin İngilizce karşılığı bulunamadı.")
        }
        val dict = suspendRunCatching { fetchDictionary(enCandidate, client) }.getOrNull()
        val finalEn = dict?.word?.ifBlank { enCandidate } ?: enCandidate
        val exampleEn = dict?.exampleEn.orEmpty()
        val exampleTr = if (exampleEn.isNotBlank()) {
            suspendRunCatching { fetchMyMemory(exampleEn, "en|tr", client) }.getOrDefault("")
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

    private suspend fun fetchMyMemory(text: String, langPair: String, client: OkHttpClient): String {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val encodedPair = URLEncoder.encode(langPair, "UTF-8")
        val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=$encodedPair"
        val body = httpGet(url, client) ?: return ""
        return parseMyMemoryJson(body, text)
    }

    private suspend fun fetchDictionary(word: String, client: OkHttpClient): DictInfo? {
        val trimmed = word.trim()
        if (trimmed.isEmpty() || trimmed.split(' ').size > 2) return null
        val encoded = URLEncoder.encode(trimmed.lowercase(Locale.ROOT), "UTF-8").replace("+", "%20")
        val url = "https://api.dictionaryapi.dev/api/v2/entries/en/$encoded"
        val body = httpGet(url, client, ignore404 = true) ?: return null
        return runCatching { parseDictionaryJson(body, trimmed) }.getOrNull()
    }

    private suspend fun httpGet(url: String, client: OkHttpClient, ignore404: Boolean = false): String? {
        val req = Request.Builder()
            .url(url)
            .get()
            .addHeader("Accept", "application/json")
            .build()
        return client.await(req) { resp ->
            if (resp.code == 404 && ignore404) return@await null
            if (!resp.isSuccessful) {
                if (ignore404) return@await null
                throw LookupException(
                    "Ücretsiz çeviri sunucusu hata döndü (HTTP ${resp.code}).",
                    isRateLimit = resp.code == 429,
                    isTransient = resp.code >= 500
                )
            }
            resp.body?.string()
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
        val isShortPhrase = sourceTrimmed.split(' ').size <= 3
        val sourceIsSingleLower = !sourceTrimmed.contains(' ') && sourceTrimmed.firstOrNull()?.isLowerCase() == true
        val maxCandidateLen = if (isShortPhrase) 140 else 600

        fun addCandidate(raw: String) {
            var clean = raw.trim().trim('"', '\'')
            if (isShortPhrase) clean = clean.trimEnd('.')
            if (clean.isEmpty()) return
            if (clean.contains("MYMEMORY WARNING", ignoreCase = true)) return
            if (isShortPhrase && clean.equals(sourceTrimmed, ignoreCase = true)) return
            if (clean.length > maxCandidateLen) return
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
        if (matches != null && isShortPhrase) {
            for (el in matches) {
                val m = el as? JsonObject ?: continue
                val seg = m.optString("segment")
                val trans = m.optString("translation")
                val quality = (m["quality"] as? JsonPrimitive)?.doubleOrNull ?: 0.0
                if (seg.equals(sourceTrimmed, ignoreCase = true) && quality >= 50.0 && !trans.equals(sourceTrimmed, ignoreCase = true)) {
                    addCandidate(trans)
                }
                if (candidates.size >= 3) break
            }
        }

        return if (isShortPhrase) candidates.take(3).joinToString(", ") else candidates.firstOrNull().orEmpty()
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
}
```

## `app/src/main/java/com/snapword/app/worker/EnrichWordWorker.kt`
```kotlin
package com.snapword.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.snapword.app.SnapWordApp
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.FreeTranslator
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.suspendRunCatching
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.withTimeoutOrNull

internal enum class EnrichStepOutcome {
    DONE,
    PARTIAL_PENDING_RETRY,
    RETRYABLE_ERROR,
    CONFIG_ERROR,
    WORD_ERROR
}

internal enum class SweepOutcome {
    DONE,
    RETRY,
    STOP
}

internal object EnrichExecutor {
    private const val AI_TIMEOUT_MS = 8_000L
    private const val FREE_FALLBACK_TIMEOUT_MS = 4_000L
    private const val FREE_ONLY_TIMEOUT_MS = 10_000L

    suspend fun enrichRow(
        row: WordEntry,
        repo: WordRepository,
        prefs: PrefsStore
    ): EnrichStepOutcome = enrichRow(
        row = row,
        repo = repo,
        apiKey = prefs.getApiKey(),
        model = prefs.getModel()
    )

    suspend fun enrichRow(
        row: WordEntry,
        repo: WordRepository,
        apiKey: String,
        model: String,
        aiTranslate: suspend (word: String, context: String, apiKey: String, model: String, lockWord: Boolean) -> WordEntry =
            { w, ctx, key, m, lock -> GeminiTranslator.translate(w, key, m, contextSentence = ctx, lockWord = lock) },
        freeTranslate: suspend (word: String) -> WordEntry =
            { w -> FreeTranslator.translate(w) },
        aiTimeoutMs: Long = AI_TIMEOUT_MS,
        freeFallbackTimeoutMs: Long = FREE_FALLBACK_TIMEOUT_MS,
        freeOnlyTimeoutMs: Long = FREE_ONLY_TIMEOUT_MS
    ): EnrichStepOutcome {
        val useAi = apiKey.isNotBlank()

        if (useAi) {
            var aiErr: Throwable? = null
            val aiEntry = withTimeoutOrNull(aiTimeoutMs) {
                val aiRes = suspendRunCatching {
                    aiTranslate(row.word, row.contextSentence, apiKey, model, true)
                }
                if (aiRes.isSuccess) {
                    aiRes.getOrThrow()
                } else {
                    aiErr = aiRes.exceptionOrNull()
                    null
                }
            }
            if (aiEntry != null) {
                // N4: Untouched offline rows (createdAt == updatedAt) get full AI enrichment; edited rows are preserved.
                repo.applyEnrichment(
                    baseId = row.id,
                    expectedUpdatedAt = row.updatedAt,
                    ai = aiEntry.copy(enrichState = WordEntry.ENRICH_DONE),
                    isNewRow = row.createdAt == row.updatedAt,
                    preferEnrichment = true,
                    targetEnrichState = WordEntry.ENRICH_DONE
                )
                return EnrichStepOutcome.DONE
            }

            val tx = aiErr as? LookupException
            if (tx?.isConfigError == true) {
                repo.markEnrichState(row.id, WordEntry.ENRICH_FAILED)
                return EnrichStepOutcome.CONFIG_ERROR
            }
            if (tx?.isNetworkOffline == true) {
                return EnrichStepOutcome.RETRYABLE_ERROR
            }

            // S5: Distinguish transient/rate-limit/timeout service errors from per-word failures (filter/bad parse).
            val serviceIssue = aiErr == null || tx?.isRateLimit == true || tx?.isTransient == true

            var freeErr: Throwable? = null
            val freeEntry = withTimeoutOrNull(freeFallbackTimeoutMs) {
                val freeRes = suspendRunCatching { freeTranslate(row.word) }
                if (freeRes.isSuccess) {
                    freeRes.getOrThrow()
                } else {
                    freeErr = freeRes.exceptionOrNull()
                    null
                }
            }
            if (freeEntry != null) {
                return if (!serviceIssue) {
                    // Word rejected/filtered by Gemini, enriched via FreeTranslator -> finalize as DONE.
                    repo.applyEnrichment(
                        baseId = row.id,
                        expectedUpdatedAt = row.updatedAt,
                        ai = freeEntry.copy(enrichState = WordEntry.ENRICH_DONE),
                        isNewRow = row.createdAt == row.updatedAt,
                        preferEnrichment = false,
                        targetEnrichState = WordEntry.ENRICH_DONE
                    )
                    EnrichStepOutcome.DONE
                } else {
                    // Service issue (429/5xx/timeout): save FreeTranslator fallback but keep PENDING for later AI pass.
                    repo.applyEnrichment(
                        baseId = row.id,
                        expectedUpdatedAt = row.updatedAt,
                        ai = freeEntry.copy(enrichState = WordEntry.ENRICH_PENDING),
                        isNewRow = row.createdAt == row.updatedAt,
                        preferEnrichment = false,
                        targetEnrichState = WordEntry.ENRICH_PENDING
                    )
                    EnrichStepOutcome.PARTIAL_PENDING_RETRY
                }
            }

            val freeTx = freeErr as? LookupException
            val freeServiceIssue = freeErr == null ||
                freeTx?.isNetworkOffline == true ||
                freeTx?.isRateLimit == true ||
                freeTx?.isTransient == true

            return if (!serviceIssue && !freeServiceIssue) {
                repo.markEnrichState(row.id, WordEntry.ENRICH_FAILED)
                EnrichStepOutcome.WORD_ERROR
            } else {
                EnrichStepOutcome.RETRYABLE_ERROR
            }
        } else {
            var freeErr: Throwable? = null
            val freeEntry = withTimeoutOrNull(freeOnlyTimeoutMs) {
                val freeRes = suspendRunCatching { freeTranslate(row.word) }
                if (freeRes.isSuccess) {
                    freeRes.getOrThrow()
                } else {
                    freeErr = freeRes.exceptionOrNull()
                    null
                }
            }
            if (freeEntry != null) {
                repo.applyEnrichment(
                    baseId = row.id,
                    expectedUpdatedAt = row.updatedAt,
                    ai = freeEntry.copy(enrichState = WordEntry.ENRICH_DONE),
                    isNewRow = row.createdAt == row.updatedAt,
                    preferEnrichment = false,
                    targetEnrichState = WordEntry.ENRICH_DONE
                )
                return EnrichStepOutcome.DONE
            }

            val freeTx = freeErr as? LookupException
            val serviceIssue = freeErr == null ||
                freeTx?.isNetworkOffline == true ||
                freeTx?.isRateLimit == true ||
                freeTx?.isTransient == true
            return if (serviceIssue) {
                EnrichStepOutcome.RETRYABLE_ERROR
            } else {
                repo.markEnrichState(row.id, WordEntry.ENRICH_FAILED)
                EnrichStepOutcome.WORD_ERROR
            }
        }
    }

    /**
     * Runs sequential enrichment sweep over [ids].
     * Returns `true` if caller should retry due to a service/network/quota error, `false` otherwise.
     * S5: WORD_ERROR advances to the next word so one problematic entry never blocks the queue.
     */
    suspend fun runSweep(
        ids: List<Long>,
        repo: WordRepository,
        delayBetweenMs: Long = 350L,
        enrichOne: suspend (WordEntry) -> EnrichStepOutcome
    ): SweepOutcome {
        ids.forEachIndexed { index, id ->
            val row = repo.getById(id) ?: return@forEachIndexed
            if (row.enrichState != WordEntry.ENRICH_PENDING) return@forEachIndexed

            when (enrichOne(row)) {
                EnrichStepOutcome.DONE -> {
                    if (index < ids.lastIndex && delayBetweenMs > 0L) {
                        kotlinx.coroutines.delay(delayBetweenMs)
                    }
                }
                EnrichStepOutcome.WORD_ERROR -> {
                    // Continue past this word so remaining queue items are still processed.
                }
                EnrichStepOutcome.CONFIG_ERROR -> return SweepOutcome.STOP
                EnrichStepOutcome.PARTIAL_PENDING_RETRY,
                EnrichStepOutcome.RETRYABLE_ERROR -> return SweepOutcome.RETRY
            }
        }
        return SweepOutcome.DONE
    }
}

/**
 * Popup kapandığında veya ağ hatasında yarım kalan tek bir kelimenin zenginleştirmesini tamamlar.
 */
class EnrichWordWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val wordId = inputData.getLong(KEY_WORD_ID, -1L)
        if (wordId <= 0L) return Result.success()

        val container = (applicationContext as SnapWordApp).container
        val prefs = container.prefs
        val repo = container.repository
        if (!prefs.settings.value.onlineEnrichment) return Result.success()

        val row = repo.getById(wordId) ?: return Result.success()
        if (row.enrichState == WordEntry.ENRICH_DONE) return Result.success()

        return when (EnrichExecutor.enrichRow(row, repo, prefs)) {
            EnrichStepOutcome.DONE,
            EnrichStepOutcome.CONFIG_ERROR,
            EnrichStepOutcome.WORD_ERROR -> Result.success()
            // S5: On transient outage keep row ENRICH_PENDING so future sweeps can pick it up.
            EnrichStepOutcome.PARTIAL_PENDING_RETRY,
            EnrichStepOutcome.RETRYABLE_ERROR ->
                if (runAttemptCount < 2) Result.retry() else Result.success()
        }
    }

    companion object {
        private const val KEY_WORD_ID = "word_id"

        fun enqueue(context: Context, wordId: Long) {
            if (wordId <= 0L) return
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<EnrichWordWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_WORD_ID to wordId))
                .build()
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork("enrich-$wordId", ExistingWorkPolicy.KEEP, req)
            }
        }
    }
}
```

## `app/src/main/java/com/snapword/app/worker/EnrichSweepWorker.kt`
```kotlin
package com.snapword.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.snapword.app.SnapWordApp
import java.util.concurrent.TimeUnit

/**
 * R3 & S5: Bekleyen (PENDING) kelimeleri paralel 429 patlaması yaratmadan sırayla zenginleştirir.
 * Açılış taraması 2 dakikalık bekleme penceresiyle aktif popup aramalarıyla çakışmaz ve
 * kalıcı FAILED satırlara dokunmaz (bunlar yalnızca API anahtarı/model değişince yeniden kuyruğa alınır).
 */
class EnrichSweepWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as SnapWordApp).container
        val prefs = container.prefs
        val repo = container.repository
        if (!prefs.settings.value.onlineEnrichment) return Result.success()

        val includeRecent = inputData.getBoolean(KEY_INCLUDE_RECENT, false)
        val before = if (includeRecent) Long.MAX_VALUE else System.currentTimeMillis() - GRACE_PERIOD_MS
        val ids = repo.getPendingWordIds(before = before, limit = BATCH_LIMIT)

        return when (
            EnrichExecutor.runSweep(ids = ids, repo = repo) { row ->
                EnrichExecutor.enrichRow(row, repo, prefs)
            }
        ) {
            SweepOutcome.STOP -> Result.success()
            SweepOutcome.RETRY -> if (runAttemptCount < 3) Result.retry() else Result.success()
            SweepOutcome.DONE -> {
                if (ids.size == BATCH_LIMIT) {
                    enqueueNextBatch(applicationContext, includeRecent)
                }
                Result.success()
            }
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "enrich-sweep"
        const val GRACE_PERIOD_MS = 2 * 60_000L
        const val BATCH_LIMIT = 10
        private const val KEY_INCLUDE_RECENT = "include_recent"

        fun enqueue(context: Context, includeRecent: Boolean = false) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<EnrichSweepWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_INCLUDE_RECENT to includeRecent))
                .build()
            val policy = if (includeRecent) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(UNIQUE_WORK_NAME, policy, req)
            }
        }

        fun enqueueNextBatch(context: Context, includeRecent: Boolean) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<EnrichSweepWorker>()
                .setConstraints(constraints)
                .setInitialDelay(1, TimeUnit.MINUTES)
                .setInputData(workDataOf(KEY_INCLUDE_RECENT to includeRecent))
                .build()
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, req)
            }
        }

        fun enqueueDelayed(context: Context, delayMinutes: Long = 2L) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<EnrichSweepWorker>()
                .setConstraints(constraints)
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
                .setInputData(workDataOf(KEY_INCLUDE_RECENT to false))
                .build()
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.KEEP, req)
            }
        }
    }
}
```

## `app/src/main/java/com/snapword/app/worker/DailyReminderWorker.kt`
```kotlin
package com.snapword.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.snapword.app.R
import com.snapword.app.SnapWordApp
import com.snapword.app.ui.MainActivity
import com.snapword.app.widget.WordWidgetProvider
import kotlinx.coroutines.flow.first

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as SnapWordApp).container
        val settings = container.prefs.settings.value
        if (!settings.reminderEnabled) return Result.success()

        // Bir sonraki gün için tekrar planla
        ReminderScheduler.scheduleNext(applicationContext, settings.reminderHour)
        runCatching { WordWidgetProvider.requestUpdate(applicationContext) }

        val session = container.repository
            .observeSessionCounts(settings.sessionSize, settings.newPerDay)
            .first()
        if (session.total <= 0) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        ensureChannel(applicationContext)
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_ROUTE, MainActivity.ROUTE_SESSION)
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_snapword)
            .setContentTitle("Tekrar zamanı!")
            .setContentText("Bugünkü 5 dakikan hazır: ${session.total} kelime")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        }
        return Result.success()
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Günlük Hatırlatma",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Tekrar bekleyen kelimeler için günlük hatırlatma"
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "snapword_daily_reminder"
        private const val NOTIFICATION_ID = 4201
    }
}
```

## `app/src/main/java/com/snapword/app/worker/AutoBackupWorker.kt`
```kotlin
package com.snapword.app.worker

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.snapword.app.SnapWordApp
import com.snapword.app.domain.BackupManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Seçilen klasöre haftalık tam yedek alır. Eski yedekleri ancak yenisi okunup doğrulandıktan sonra siler. */
class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val container = (applicationContext as SnapWordApp).container
        val prefs = container.prefs
        val folder = prefs.settings.value.backupFolder
        if (folder.isBlank()) return@withContext Result.success()
        try {
            val words = container.repository.getAllWordsOnce()
            // Boş defter eski, dolu yedeklerin yerini almasın.
            if (words.isEmpty()) return@withContext Result.success()
            val json = BackupManager.exportJson(words, container.repository.getBackupReviewsOnce())
            writeVerified(applicationContext.contentResolver, Uri.parse(folder), json, words.size)
            prefs.setBackupSuccess(System.currentTimeMillis())
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            prefs.setBackupError("Yedek klasörüne erişim kalkmış. Klasörü yeniden seç.")
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < 2) {
                Result.retry()
            } else {
                prefs.setBackupError("Son yedek alınamadı. Klasörü ve boş alanı kontrol et.")
                Result.success()
            }
        }
    }

    private fun writeVerified(resolver: ContentResolver, tree: Uri, json: String, expectedWords: Int) {
        val treeId = DocumentsContract.getTreeDocumentId(tree)
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, treeId)
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", Locale.US))
        val target = DocumentsContract.createDocument(resolver, parent, "application/json", "$PREFIX$stamp.json")
            ?: throw IOException("Yedek dosyası oluşturulamadı.")
        try {
            val out = resolver.openOutputStream(target, "wt") ?: throw IOException("Yedek dosyası açılamadı.")
            out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            val input = resolver.openInputStream(target) ?: throw IOException("Yedek dosyası okunamadı.")
            val written = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (BackupManager.parseBackup(written).words.size != expectedWords) {
                throw IOException("Yedek doğrulanamadı.")
            }
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, target) }
            throw e
        }
        runCatching { deleteOld(resolver, tree, treeId) }
    }

    /** Yalnızca bu uygulamanın adlandırdığı dosyalara dokunur. */
    private fun deleteOld(resolver: ContentResolver, tree: Uri, treeId: String) {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, treeId)
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        val found = mutableListOf<Pair<String, String>>()
        resolver.query(children, columns, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1).orEmpty()
                if (NAME.matches(name)) found += c.getString(0) to name
            }
        }
        found.sortedByDescending { it.second }.drop(KEEP).forEach { (id, _) ->
            DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id))
        }
    }

    companion object {
        private const val PREFIX = "snapword-otomatik-"
        private const val KEEP = 4
        private const val PERIODIC = "auto-backup"
        private const val ONCE = "auto-backup-now"
        private val NAME = Regex("snapword-otomatik-\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.json")

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(7, TimeUnit.DAYS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun runNow(context: Context) {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                ONCE,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<AutoBackupWorker>().build()
            )
        }

        fun cancel(context: Context) {
            val manager = WorkManager.getInstance(context.applicationContext)
            manager.cancelUniqueWork(PERIODIC)
            manager.cancelUniqueWork(ONCE)
        }
    }
}
```

## `app/src/main/java/com/snapword/app/widget/WordWidgetProvider.kt`
```kotlin
package com.snapword.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.snapword.app.R
import com.snapword.app.SnapWordApp
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.MainActivity
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class WordWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                withTimeoutOrNull(WIDGET_TIMEOUT_MS) {
                    updateWidgets(context.applicationContext, manager, appWidgetIds, pickNew = false)
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_NEXT) {
            val pending = goAsync()
            val appCtx = context.applicationContext
            scope.launch {
                try {
                    withTimeoutOrNull(WIDGET_TIMEOUT_MS) {
                        val manager = AppWidgetManager.getInstance(appCtx)
                        val ids = manager.getAppWidgetIds(ComponentName(appCtx, WordWidgetProvider::class.java))
                        if (ids.isNotEmpty()) updateWidgets(appCtx, manager, ids, pickNew = true)
                    }
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_NEXT = "com.snapword.app.ACTION_WIDGET_NEXT"
        private const val WIDGET_PREFS = "snapword_widget"
        private const val KEY_LAST_WORD_ID = "last_word_id"
        private const val WIDGET_TIMEOUT_MS = 8_000L
        private const val DEBOUNCE_MS = 500L
        private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
            Log.w("WordWidgetProvider", "Widget update failed", throwable)
        }
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

        @Volatile
        private var debounceJob: Job? = null

        fun requestUpdate(context: Context) {
            val appCtx = context.applicationContext
            debounceJob?.cancel()
            debounceJob = scope.launch {
                delay(DEBOUNCE_MS)
                withTimeoutOrNull(WIDGET_TIMEOUT_MS) {
                    val manager = AppWidgetManager.getInstance(appCtx)
                    val ids = manager.getAppWidgetIds(ComponentName(appCtx, WordWidgetProvider::class.java))
                    if (ids.isNotEmpty()) {
                        updateWidgets(appCtx, manager, ids, pickNew = false)
                    }
                }
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
            pickNew: Boolean
        ) {
            val dao = SnapWordDatabase.getInstance(context).wordDao()
            val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            val lastId = prefs.getLong(KEY_LAST_WORD_ID, -1L)

            val entry = (if (!pickNew && lastId > 0L) dao.getById(lastId) else null)
                ?: (if (lastId > 0L) dao.getRandomWordExcluding(lastId) else null)
                ?: dao.getAnyRandomWord()

            val domain = entry?.toDomain()
            if (domain != null) {
                prefs.edit().putLong(KEY_LAST_WORD_ID, domain.id).apply()
            }

            // Ana sayfadaki "Bugünkü 5 dakikan" kartıyla aynı hesap
            val container = (context.applicationContext as SnapWordApp).container
            val settings = container.prefs.settings.value
            val session = container.repository.observeSessionCounts(settings.sessionSize, settings.newPerDay).first()

            val openAppIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val openFlashcardsIntent = PendingIntent.getActivity(
                context,
                2,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_START_ROUTE, MainActivity.ROUTE_SESSION)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val nextIntent = PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, WordWidgetProvider::class.java).apply { action = ACTION_WIDGET_NEXT },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_word)
                views.setOnClickPendingIntent(R.id.widgetRoot, openAppIntent)
                views.setOnClickPendingIntent(R.id.btnWidgetNext, nextIntent)
                views.setOnClickPendingIntent(R.id.tvWidgetDue, openFlashcardsIntent)

                if (domain == null) {
                    views.setTextViewText(R.id.tvWidgetWord, "SnapWord")
                    views.setViewVisibility(R.id.tvWidgetMeta, View.GONE)
                    views.setTextViewText(R.id.tvWidgetTurkish, "Henüz kelime yok")
                    views.setTextViewText(R.id.tvWidgetExample, "Uygulamayı açıp ilk kelimeni ekle.")
                    views.setViewVisibility(R.id.tvWidgetExample, View.VISIBLE)
                    views.setViewVisibility(R.id.tvWidgetDue, View.GONE)
                } else {
                    views.setTextViewText(R.id.tvWidgetWord, domain.word)
                    val meta = WordFormat.meta(domain)
                    if (meta.isNotEmpty()) {
                        views.setTextViewText(R.id.tvWidgetMeta, meta)
                        views.setViewVisibility(R.id.tvWidgetMeta, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.tvWidgetMeta, View.GONE)
                    }
                    views.setTextViewText(R.id.tvWidgetTurkish, domain.turkish)
                    if (domain.exampleEn.isNotBlank()) {
                        views.setTextViewText(R.id.tvWidgetExample, domain.exampleEn)
                        views.setViewVisibility(R.id.tvWidgetExample, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.tvWidgetExample, View.GONE)
                    }
                    val dueText = if (session.total > 0) "Bugünkü oturum: ${session.total} kelime →" else "Bugünlük tamam ✓"
                    views.setTextViewText(R.id.tvWidgetDue, dueText)
                    views.setViewVisibility(R.id.tvWidgetDue, View.VISIBLE)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.snapword.app.domain.Speaker
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.components.AddEditWordSheet
import com.snapword.app.ui.components.DailySessionCard
import com.snapword.app.ui.popup.ClipboardReader
import com.snapword.app.ui.popup.ProcessTextActivity
import com.snapword.app.ui.screens.DailySessionScreen
import com.snapword.app.ui.screens.DailySessionViewModel
import com.snapword.app.ui.screens.FlashcardScreen
import com.snapword.app.ui.screens.FlashcardViewModel
import com.snapword.app.ui.screens.LibraryScreen
import com.snapword.app.ui.screens.LibraryViewModel
import com.snapword.app.ui.screens.QuizScreen
import com.snapword.app.ui.screens.QuizViewModel
import com.snapword.app.ui.screens.SettingsScreen
import com.snapword.app.ui.screens.StatsScreen
import com.snapword.app.ui.screens.StatsViewModel
import com.snapword.app.ui.screens.StoryScreen
import com.snapword.app.ui.screens.StoryViewModel
import com.snapword.app.ui.screens.StudyHomeScreen
import com.snapword.app.ui.theme.SnapWordTheme
import com.snapword.app.worker.EnrichWordWorker
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    private var clipboardReady by mutableStateOf(false)
    private var lastClipTimestamp by mutableStateOf(0L)
    private var dismissedClipTimestamp by mutableStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as SnapWordApp).container
        speaker = Speaker(this) { container.prefs.settings.value.speechRate }
        // P0-4 & P0-5: Only honor start_route on fresh launch and whitelist allowed routes
        if (savedInstanceState == null) {
            pendingStartRoute = sanitizeStartRoute(intent?.getStringExtra(EXTRA_START_ROUTE))
        }

        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle()
            SnapWordTheme(themeMode = settings.themeMode) {
                SnapWordRoot(
                    app = application as SnapWordApp,
                    speaker = speaker,
                    hasClipboardReady = clipboardReady,
                    onUseClipboard = {
                        // P1-9: Read actual clipboard text ONLY on explicit user tap
                        dismissedClipTimestamp = lastClipTimestamp
                        clipboardReady = false
                        val text = ClipboardReader.readText(this)
                        startActivity(
                            Intent(this, ProcessTextActivity::class.java).apply {
                                if (text.isNotBlank()) {
                                    putExtra(ProcessTextActivity.EXTRA_INITIAL_TEXT, text)
                                } else {
                                    action = ProcessTextActivity.ACTION_CLIPBOARD_POPUP
                                }
                            }
                        )
                    },
                    onDismissClipboard = {
                        dismissedClipTimestamp = lastClipTimestamp
                        clipboardReady = false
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
        // P1-9: Inspect metadata ONLY — never read clipboard contents unprompted
        val meta = ClipboardReader.peekMeta(this)
        if (meta.hasSafeText && meta.timestamp != dismissedClipTimestamp) {
            lastClipTimestamp = meta.timestamp
            clipboardReady = true
        } else if (!meta.hasSafeText) {
            clipboardReady = false
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sanitizeStartRoute(intent.getStringExtra(EXTRA_START_ROUTE))?.let { pendingStartRoute = it }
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
        const val ROUTE_SESSION = "session"

        private val VALID_START_ROUTES = setOf(
            ROUTE_STUDY,
            ROUTE_LIBRARY,
            ROUTE_STATS,
            ROUTE_SETTINGS,
            ROUTE_FLASHCARDS,
            ROUTE_QUIZ,
            ROUTE_STORY,
            ROUTE_SESSION
        )

        private fun sanitizeStartRoute(raw: String?): String? =
            raw?.takeIf { it in VALID_START_ROUTES }
    }
}

@Composable
private fun SnapWordRoot(
    app: SnapWordApp,
    speaker: Speaker,
    hasClipboardReady: Boolean,
    onUseClipboard: () -> Unit,
    onDismissClipboard: () -> Unit,
    startRouteExtra: String?,
    onConsumeStartRoute: () -> Unit
) {
    val container = app.container
    val prefs = container.prefs
    val repo = container.repository
    val settings by prefs.settings.collectAsStateWithLifecycle()

    val statsVm: StatsViewModel = viewModel(factory = StatsViewModel.factory(repo, prefs))
    val libraryVm: LibraryViewModel = viewModel(factory = LibraryViewModel.factory(repo, prefs))
    val stats by statsVm.stats.collectAsStateWithLifecycle()
    val sessionCounts by statsVm.sessionCounts.collectAsStateWithLifecycle()
    val libraryWords by libraryVm.words.collectAsStateWithLifecycle()
    val searchQuery by libraryVm.query.collectAsStateWithLifecycle()
    val filterMode by libraryVm.filter.collectAsStateWithLifecycle()
    val selectedTag by libraryVm.selectedTag.collectAsStateWithLifecycle()
    val isSpeaking by speaker.isSpeaking.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showBottomBar = currentRoute in BOTTOM_TABS.map { it.route }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var addInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var editingWordId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingWord by libraryVm.editingWord.collectAsStateWithLifecycle()

    LaunchedEffect(showAddSheet, editingWordId) {
        val id = editingWordId
        if (showAddSheet && id != null && editingWord?.id != id) {
            libraryVm.setEditingWord(repo.getById(id))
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
                        dailySession = {
                            DailySessionCard(
                                counts = sessionCounts,
                                onStart = { navController.navigate(MainActivity.ROUTE_SESSION) }
                            )
                        },
                        stats = stats,
                        settings = settings,
                        hasClipboardReady = hasClipboardReady,
                        onUseClipboard = onUseClipboard,
                        onDismissClipboard = onDismissClipboard,
                        onOpenFlashcards = { navController.navigate(MainActivity.ROUTE_FLASHCARDS) },
                        onOpenQuiz = { navController.navigate(MainActivity.ROUTE_QUIZ) },
                        onOpenStory = { navController.navigate(MainActivity.ROUTE_STORY) },
                        onOpenAdd = { tab ->
                            libraryVm.setEditingWord(null)
                            editingWordId = null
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
                        onQueryChange = libraryVm::setQuery,
                        onFilterChange = libraryVm::setFilter,
                        onTagChange = libraryVm::setSelectedTag,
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
                            libraryVm.setEditingWord(item)
                            editingWordId = item.id
                            showAddSheet = true
                        },
                        onOpenAdd = {
                            libraryVm.setEditingWord(null)
                            editingWordId = null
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

                composable(MainActivity.ROUTE_SESSION) {
                    val vm: DailySessionViewModel = viewModel(factory = DailySessionViewModel.factory(repo, prefs))
                    DailySessionScreen(
                        viewModel = vm,
                        autoSpeak = settings.autoSpeak,
                        onSpeak = { speaker.speak(it) },
                        onBack = { navController.popBackStack() }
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

    // P0-5: Run AFTER NavHost is composed so navigation graph is guaranteed ready
    LaunchedEffect(startRouteExtra) {
        if (!startRouteExtra.isNullOrBlank()) {
            if (startRouteExtra in BOTTOM_TABS.map { it.route }) {
                navigateTab(startRouteExtra)
            } else {
                navController.navigate(startRouteExtra) { launchSingleTop = true }
            }
            onConsumeStartRoute()
        }
    }

    if (showAddSheet && (editingWordId == null || editingWord != null)) {
        AddEditWordSheet(
            editingWord = editingWord,
            initialTab = addInitialTab,
            offlineDictionary = container.offlineDictionary,
            pipeline = container.translationPipeline,
            onSpeak = { speaker.speak(it) },
            onUndoQuickSave = { upsert ->
                withContext(NonCancellable) {
                    if (upsert.previous != null) repo.restoreWord(upsert.previous)
                    else repo.deleteWord(upsert.id)
                }
            },
            onReSaveQuickWord = { entry ->
                repo.upsertWord(entry, overwriteContent = false, incrementLookup = true)
            },
            onSaveManual = { entry ->
                if (editingWord != null) {
                    repo.updateWordContent(entry)
                } else {
                    val inserted = repo.insertManualIfAbsent(entry)
                    if (inserted) {
                        showToastMessage("\"${entry.word}\" eklendi.")
                    }
                    inserted
                }
            },
            onDelete = if (editingWord != null) {
                { item ->
                    withContext(NonCancellable) {
                        repo.deleteWord(item.id)
                    }
                    showToastMessage("\"${item.word}\" silindi.")
                }
            } else null,
            onScheduleDeferredEnrich = { id -> EnrichWordWorker.enqueue(app, id) },
            onDismiss = {
                showAddSheet = false
                libraryVm.setEditingWord(null)
                editingWordId = null
            }
        )
    }
}
```

## `app/src/main/java/com/snapword/app/ui/components/AddEditWordSheet.kt`
```kotlin
package com.snapword.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.domain.Srs
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val CEFR_LEVELS = listOf("A1", "A2", "B1", "B2", "C1", "C2")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditWordSheet(
    editingWord: WordEntry? = null,
    initialTab: Int = 0,
    offlineDictionary: OfflineDictionary,
    pipeline: TranslationPipeline,
    onSpeak: (String) -> Unit,
    onUndoQuickSave: suspend (UpsertResult) -> Unit,
    onReSaveQuickWord: suspend (WordEntry) -> UpsertResult,
    onSaveManual: suspend (WordEntry) -> Boolean,
    onDelete: (suspend (WordEntry) -> Unit)? = null,
    onScheduleDeferredEnrich: (Long) -> Unit = {},
    onDismiss: () -> Unit
) {
    val isExisting = editingWord != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = SnapTheme.colors

    // Existing word opens in Detail View first; tapping "Düzenle" flips to edit form
    var showDetailMode by rememberSaveable(editingWord?.id) { mutableStateOf(isExisting) }
    var selectedTab by rememberSaveable(editingWord?.id) { mutableIntStateOf(if (isExisting) 1 else initialTab.coerceIn(0, 1)) }

    // Quick Add & inline Preview state
    var quickQuery by rememberSaveable(editingWord?.id) { mutableStateOf("") }
    var quickTags by rememberSaveable(editingWord?.id) { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<DictHit>>(emptyList()) }
    var quickBusy by remember { mutableStateOf(false) }
    var quickError by remember { mutableStateOf<String?>(null) }
    var previewEntry by remember { mutableStateOf<WordEntry?>(null) }
    var choices by remember { mutableStateOf<LookupEvent.Choices?>(null) }
    var previewSource by remember { mutableStateOf<LookupSource?>(null) }
    var previewEnriching by remember { mutableStateOf(false) }
    var previewEnrichingWithAi by remember { mutableStateOf(false) }
    var previewNote by remember { mutableStateOf<String?>(null) }
    var previewIsConfigWarning by remember { mutableStateOf(false) }
    var previewUpsert by remember { mutableStateOf<UpsertResult?>(null) }
    var previewUndone by remember { mutableStateOf(false) }
    var quickLookupJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    // Manual / Edit state (preserved across configuration changes via rememberSaveable)
    var word by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.word.orEmpty()) }
    var turkish by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.turkish.orEmpty()) }
    var partOfSpeech by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.partOfSpeech.orEmpty()) }
    var phonetic by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.phonetic.orEmpty()) }
    var level by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.level.orEmpty()) }
    var exampleEn by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.exampleEn.orEmpty()) }
    var exampleTr by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.exampleTr.orEmpty()) }
    var synonyms by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.synonyms.orEmpty()) }
    var antonyms by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.antonyms.orEmpty()) }
    var tags by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.tags.orEmpty()) }
    var note by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.note.orEmpty()) }
    var contextSentence by rememberSaveable(editingWord?.id) { mutableStateOf(editingWord?.contextSentence.orEmpty()) }
    var manualBusy by remember { mutableStateOf(false) }
    var fillBusy by remember { mutableStateOf(false) }
    var manualError by remember { mutableStateOf<String?>(null) }

    fun deferUnfinished() {
        val id = previewUpsert?.id ?: return
        if (previewEnriching && !previewUndone) {
            onScheduleDeferredEnrich(id)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            deferUnfinished()
            quickLookupJob?.cancel()
        }
    }

    fun runQuickLookup(target: String) {
        val clean = target.trim()
        if (clean.isEmpty()) {
            quickError = "Bir kelime yaz."
            return
        }
        deferUnfinished()
        quickLookupJob?.cancel()
        quickBusy = true
        quickError = null
        previewUndone = false
        previewNote = null
        previewIsConfigWarning = false
        previewUpsert = null
        choices = null
        quickLookupJob = scope.launch {
            pipeline.lookupAndEnrich(
                rawText = clean,
                forceRefresh = false,
                autoSave = true,
                initialTags = quickTags.trim()
            ).collect { event ->
                if (previewUndone && event is LookupEvent.Ready) return@collect
                when (event) {
                    is LookupEvent.Loading -> {
                        previewEnriching = true
                    }
                    is LookupEvent.Ready -> {
                        previewEntry = event.entry
                        previewSource = event.source
                        previewEnriching = event.isEnriching
                        previewEnrichingWithAi = event.enrichingWithAi
                        previewNote = event.enrichmentNote
                        previewIsConfigWarning = event.isConfigWarning
                        event.upsertResult?.let { previewUpsert = it }
                    }
                    is LookupEvent.Choices -> {
                        choices = event
                        previewEnriching = false
                    }
                    is LookupEvent.Error -> {
                        quickError = event.message
                        previewEnriching = false
                        previewIsConfigWarning = event.isConfigError
                    }
                }
            }
            quickBusy = false
        }
    }

    LaunchedEffect(quickQuery, selectedTab, previewEntry) {
        if (selectedTab != 0 || previewEntry != null || quickQuery.trim().length < 2) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(80)
        suggestions = offlineDictionary.autocomplete(quickQuery, limit = 5)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        showDetailMode -> "Kelime Detayı"
                        isExisting -> "Kelimeyi Düzenle"
                        else -> "Yeni Kelime Ekle"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            if (showDetailMode && editingWord != null) {
                WordPreviewCard(
                    entry = editingWord,
                    sourceLabel = Srs.dueLabel(editingWord),
                    isAiSource = false,
                    isEnriching = false,
                    enrichingWithAi = false,
                    noteText = if (editingWord.correctCount + editingWord.wrongCount > 0) {
                        "${editingWord.correctCount} doğru • ${editingWord.wrongCount} yanlış"
                    } else null,
                    onSpeak = onSpeak
                )
                if (editingWord.tags.isNotBlank()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        editingWord.tagList().forEach { t ->
                            PillBadge(
                                text = "#$t",
                                backgroundColor = colors.softAccentBg,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (editingWord.note.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Not: ${editingWord.note}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TactileSecondaryButton(
                        onClick = { showDetailMode = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Düzenle")
                    }
                    TactileButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Tamam")
                    }
                }
                if (onDelete != null) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                onDelete(editingWord)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.dangerRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Kelimeyi Sil", color = colors.dangerRed)
                    }
                }
            } else {
                // 2-Tab switcher for Add mode
                if (!isExisting) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text("Hızlı Ekle") }
                        )
                        SegmentedButton(
                            selected = selectedTab == 1,
                            onClick = {
                                if (selectedTab != 1) {
                                    deferUnfinished()
                                    quickLookupJob?.cancel()
                                    quickLookupJob = null
                                    previewEnriching = false
                                    quickBusy = false
                                    selectedTab = 1
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text("Manuel Ekle") }
                        )
                    }
                }

                if (selectedTab == 0 && !isExisting) {
                    val activePreview = previewEntry
                    if (activePreview != null) {
                        // In-app popup-style preview right inside the sheet!
                        WordPreviewCard(
                            entry = activePreview,
                            sourceLabel = previewSource?.badge ?: "Kaydedildi",
                            isAiSource = previewSource == LookupSource.AI,
                            isEnriching = previewEnriching,
                            enrichingWithAi = previewEnrichingWithAi,
                            noteText = previewNote,
                            isConfigWarning = previewIsConfigWarning,
                            onSpeak = onSpeak
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!previewUndone && previewUpsert != null) {
                                TactileSecondaryButton(
                                    onClick = {
                                        val u = previewUpsert ?: return@TactileSecondaryButton
                                        quickLookupJob?.cancel()
                                        quickLookupJob = null
                                        quickBusy = false
                                        previewEnriching = false
                                        previewUndone = true
                                        scope.launch {
                                            onUndoQuickSave(u)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Geri Al")
                                }
                            } else if (previewUndone) {
                                TactileSecondaryButton(
                                    onClick = {
                                        scope.launch {
                                            val res = onReSaveQuickWord(activePreview)
                                            previewUpsert = res
                                            previewUndone = false
                                            if (activePreview.enrichState != WordEntry.ENRICH_DONE) {
                                                onScheduleDeferredEnrich(res.id)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Tekrar Kaydet")
                                }
                            }
                            TactileButton(
                                onClick = {
                                    deferUnfinished()
                                    quickLookupJob?.cancel()
                                    quickLookupJob = null
                                    quickBusy = false
                                    previewEntry = null
                                    previewSource = null
                                    previewEnriching = false
                                    previewNote = null
                                    previewIsConfigWarning = false
                                    previewUpsert = null
                                    previewUndone = false
                                    quickQuery = ""
                                    quickError = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Yeni Kelime")
                            }
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(if (previewUndone) "Kapat" else "Tamam — Defterimde Gör")
                        }
                    } else {
                        OutlinedTextField(
                            value = quickQuery,
                            onValueChange = {
                                quickQuery = it
                                quickError = null
                                choices = null
                            },
                            label = { Text("İngilizce veya Türkçe kelime") },
                            placeholder = { Text("Örn: resilient, give up, kitap...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (quickQuery.isNotEmpty()) {
                                    IconButton(onClick = { quickQuery = ""; choices = null }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        choices?.let { c ->
                            TurkishChoices(query = c.query, candidates = c.candidates, onPick = { runQuickLookup(it) })
                        }

                        if (suggestions.isNotEmpty() && choices == null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    suggestions.forEachIndexed { idx, hit ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { runQuickLookup(hit.word) }
                                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = hit.word,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    if (hit.pos.isNotBlank()) {
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = hit.pos,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = hit.turkish,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    word = hit.word
                                                    turkish = hit.turkish
                                                    partOfSpeech = hit.pos
                                                    phonetic = hit.ipa
                                                    exampleEn = hit.exampleEn
                                                    exampleTr = hit.exampleTr
                                                    synonyms = hit.synonyms
                                                    antonyms = hit.antonyms
                                                    tags = quickTags
                                                    selectedTab = 1
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = "Düzenleyerek ekle",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        if (idx < suggestions.lastIndex) {
                                            HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.6f))
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = quickTags,
                            onValueChange = { quickTags = it },
                            label = { Text("Etiketler (opsiyonel)") },
                            placeholder = { Text("Örn: YDS, iş, dizi") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        quickError?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.dangerRed
                            )
                        }

                        TactileButton(
                            onClick = { runQuickLookup(quickQuery) },
                            enabled = !quickBusy && quickQuery.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (quickBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Text(if (quickBusy) "Çevriliyor..." else "Çevir & Kaydet")
                        }

                        Text(
                            text = "Öneriye dokunduğunda çeviri ve örnek cümleler burada anında açılır. Kalem simgesiyle Manuel Ekle formuna geçebilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    // Manual / Edit Form
                    TactileSecondaryButton(
                        onClick = {
                            fillBusy = true
                            manualError = null
                            scope.launch {
                                runCatching {
                                    pipeline.fillMissingFields(
                                        WordEntry(
                                            word = word,
                                            turkish = turkish,
                                            partOfSpeech = partOfSpeech,
                                            phonetic = phonetic,
                                            level = level,
                                            exampleEn = exampleEn,
                                            exampleTr = exampleTr,
                                            synonyms = synonyms,
                                            antonyms = antonyms,
                                            tags = tags,
                                            note = note,
                                            contextSentence = contextSentence
                                        )
                                    )
                                }.onSuccess { filled ->
                                    // S6: Preserve edits made while fillMissingFields was in-flight; keep examples paired.
                                    if (word.isBlank()) word = filled.word
                                    if (turkish.isBlank()) turkish = filled.turkish
                                    if (partOfSpeech.isBlank()) partOfSpeech = filled.partOfSpeech
                                    if (phonetic.isBlank()) phonetic = filled.phonetic
                                    if (level.isBlank()) level = filled.level
                                    if (exampleEn.isBlank() && exampleTr.isBlank()) {
                                        exampleEn = filled.exampleEn
                                        exampleTr = filled.exampleTr
                                    }
                                    if (synonyms.isBlank()) synonyms = filled.synonyms
                                    if (antonyms.isBlank()) antonyms = filled.antonyms
                                }.onFailure {
                                    manualError = it.message ?: "Boş alanlar doldurulamadı."
                                }
                                fillBusy = false
                            }
                        },
                        enabled = !fillBusy && (word.isNotBlank() || turkish.isNotBlank()),
                        modifier = Modifier.fillMaxWidth(),
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        if (fillBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Text(if (fillBusy) "Dolduruluyor..." else "Boş alanları doldur")
                    }

                    OutlinedTextField(
                        value = word,
                        onValueChange = { word = it; manualError = null },
                        label = { Text("İngilizce kelime *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = turkish,
                        onValueChange = { turkish = it; manualError = null },
                        label = { Text("Türkçe anlam *") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = partOfSpeech,
                            onValueChange = { partOfSpeech = it },
                            label = { Text("Tür") },
                            placeholder = { Text("fiil, isim...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = phonetic,
                            onValueChange = { phonetic = it },
                            label = { Text("Okunuş (IPA)") },
                            placeholder = { Text("/ˈwɜːrd/") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "CEFR Seviye",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CEFR_LEVELS.forEach { lv ->
                                FilterChip(
                                    selected = level.equals(lv, ignoreCase = true),
                                    onClick = { level = if (level.equals(lv, ignoreCase = true)) "" else lv },
                                    label = { Text(lv) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = exampleEn,
                        onValueChange = { exampleEn = it },
                        label = { Text("Örnek cümle (EN, satır başına 1)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = exampleTr,
                        onValueChange = { exampleTr = it },
                        label = { Text("Örnek çevirisi (TR, satır başına 1)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = synonyms,
                            onValueChange = { synonyms = it },
                            label = { Text("Eş anlam") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = antonyms,
                            onValueChange = { antonyms = it },
                            label = { Text("Zıt anlam") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Etiketler (virgülle)") },
                        placeholder = { Text("YDS, iş, film") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Kişisel not") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contextSentence,
                        onValueChange = { contextSentence = it },
                        label = { Text("Görüldüğü bağlam cümlesi (opsiyonel)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    manualError?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.dangerRed
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    TactileButton(
                        onClick = {
                            if (word.isBlank() || turkish.isBlank()) {
                                manualError = "İngilizce kelime ve Türkçe anlam zorunludur."
                                return@TactileButton
                            }
                            manualBusy = true
                            manualError = null
                            val entry = (editingWord ?: WordEntry(word = word, turkish = turkish)).copy(
                                word = word.trim(),
                                turkish = turkish.trim(),
                                partOfSpeech = partOfSpeech.trim(),
                                phonetic = phonetic.trim(),
                                level = level.trim().uppercase(),
                                exampleEn = exampleEn.trim(),
                                exampleTr = exampleTr.trim(),
                                synonyms = synonyms.trim(),
                                antonyms = antonyms.trim(),
                                tags = tags.trim(),
                                note = note.trim(),
                                contextSentence = contextSentence.trim()
                            )
                            scope.launch {
                                val ok = onSaveManual(entry)
                                manualBusy = false
                                if (ok) onDismiss() else manualError = "Bu kelime zaten defterinde mevcut."
                            }
                        },
                        enabled = !manualBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (isExisting) "Değişiklikleri Kaydet" else "Defterime Kaydet")
                    }

                    if (editingWord != null && onDelete != null) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    onDelete(editingWord)
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = colors.dangerRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Kelimeyi Sil", color = colors.dangerRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordPreviewCard(
    entry: WordEntry,
    sourceLabel: String,
    isAiSource: Boolean,
    isEnriching: Boolean,
    enrichingWithAi: Boolean,
    noteText: String?,
    isConfigWarning: Boolean = false,
    onSpeak: (String) -> Unit
) {
    val colors = SnapTheme.colors
    val examples = remember(entry.exampleEn, entry.exampleTr) { WordFormat.examples(entry) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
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
                Icon(
                    Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Seslendir",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillBadge(
                text = sourceLabel,
                backgroundColor = if (isAiSource) colors.violetSoftBg else colors.softAccentBg,
                contentColor = if (isAiSource) colors.violetAccent else MaterialTheme.colorScheme.primary
            )
            if (isEnriching) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                    Text(
                        text = if (enrichingWithAi) "AI ile zenginleştiriliyor..." else "Örnekler zenginleştiriliyor...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (!noteText.isNullOrBlank()) {
                Text(
                    text = noteText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isConfigWarning) colors.dangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = entry.turkish,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        if (entry.contextSentence.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.softAccentBg.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Bağlam: \"${entry.contextSentence}\"",
                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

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
    }
}
```

## `app/src/main/java/com/snapword/app/ui/components/V5Cards.kt`
```kotlin
package com.snapword.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.data.local.AppSettings
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.util.CrashLog
import com.snapword.app.worker.AutoBackupWorker
import java.text.DateFormat
import java.util.Date

/** Ana sayfanın tek ana eylemi. */
@Composable
fun DailySessionCard(counts: SessionCounts, onStart: () -> Unit, modifier: Modifier = Modifier) {
    SnapCard(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Bugünkü 5 dakikan", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = when {
                    counts.total == 0 -> "Bugünlük tamam. Yeni kelimeler çevirdikçe burada birikir."
                    counts.fresh == 0 -> "${counts.reviews} tekrar hazır"
                    counts.reviews == 0 -> "${counts.fresh} yeni kelime hazır"
                    else -> "${counts.reviews} tekrar ve ${counts.fresh} yeni kelime hazır"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (counts.total > 0) {
                TactileButton(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("Başla") }
            }
        }
    }
}

/** Türkçe aramada "hangi İngilizce kelime?" listesi. Popup ve Hızlı Ekle ortak kullanır. */
@Composable
fun TurkishChoices(query: String, candidates: List<DictHit>, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("\"$query\" için hangisini arıyorsun?", style = MaterialTheme.typography.titleMedium)
        candidates.forEach { hit ->
            Surface(
                onClick = { onPick(hit.word) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = if (hit.pos.isBlank()) hit.word else "${hit.word} (${hit.pos})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(hit.turkish, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionSettingsCard(settings: AppSettings, prefs: PrefsStore) {
    SnapCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Günlük Oturum", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text("Oturumdaki kelime sayısı", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(8, 12, 20, 30).forEach { n ->
                    FilterChip(
                        selected = settings.sessionSize == n,
                        onClick = { prefs.setSessionSize(n) },
                        label = { Text("$n") }
                    )
                }
            }
            Text("Günde en fazla yeni kelime", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 3, 5, 10, 20).forEach { n ->
                    FilterChip(
                        selected = settings.newPerDay == n,
                        onClick = { prefs.setNewPerDay(n) },
                        label = { Text("$n") }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Yazma soruları")
                    Text(
                        "Kapalıyken bütün sorular seçmeli olur",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = settings.typingQuestions, onCheckedChange = prefs::setTypingQuestions)
            }
        }
    }
}

@Composable
fun AutoBackupCard(settings: AppSettings, prefs: PrefsStore, onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            .onSuccess {
                prefs.setBackupFolder(uri.toString())
                AutoBackupWorker.schedule(context)
                AutoBackupWorker.runNow(context)
                onShowMessage("Otomatik yedek açıldı, ilk yedek alınıyor.")
            }
            .onFailure { onShowMessage("Bu klasöre kalıcı erişim alınamadı, başka bir klasör seç.") }
    }
    SnapCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Otomatik Yedek", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(
                text = when {
                    settings.backupFolder.isBlank() -> "Seçtiğin klasöre haftada bir tam yedek alınır, son 4 yedek saklanır."
                    settings.lastBackupAt == 0L -> "Açık. Henüz yedek alınmadı."
                    else -> "Son yedek: " +
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(settings.lastBackupAt))
                },
                style = MaterialTheme.typography.bodySmall
            )
            if (settings.backupError.isNotBlank()) {
                Text(settings.backupError, style = MaterialTheme.typography.bodySmall, color = SnapTheme.colors.dangerRed)
            }
            TactileSecondaryButton(onClick = { picker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (settings.backupFolder.isBlank()) "Klasör Seç" else "Klasörü Değiştir")
            }
            if (settings.backupFolder.isNotBlank()) {
                Row {
                    TextButton(onClick = { AutoBackupWorker.runNow(context) }) { Text("Şimdi yedekle") }
                    TextButton(
                        onClick = {
                            AutoBackupWorker.cancel(context)
                            prefs.setBackupFolder("")
                        }
                    ) { Text("Kapat") }
                }
            }
        }
    }
}

/** Yalnızca önceki bir çökme varsa görünür. Kayıt cihazda kalır, kullanıcı isterse paylaşır. */
@Composable
fun CrashLogCard() {
    val context = LocalContext.current
    var log by remember { mutableStateOf(CrashLog.read(context)) }
    val text = log ?: return
    SnapCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Uygulama en son beklenmedik şekilde kapandı", style = MaterialTheme.typography.titleSmall)
            Text(
                "Teknik kayıt yalnızca telefonunda duruyor. Paylaşmadan önce içeriğini görebilirsin.",
                style = MaterialTheme.typography.bodySmall
            )
            Row {
                TextButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                        context.startActivity(Intent.createChooser(send, "Hata kaydını paylaş"))
                    }
                ) { Text("Paylaş") }
                TextButton(
                    onClick = {
                        CrashLog.clear(context)
                        log = null
                    }
                ) { Text("Sil") }
            }
        }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/screens/MainViewModels.kt`
```kotlin
package com.snapword.app.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.SessionCounts
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class StatsViewModel(
    private val repository: WordRepository,
    prefs: PrefsStore
) : ViewModel() {
    val stats: StateFlow<DashboardStats> = prefs.settings
        .map { it.dailyGoal }
        .distinctUntilChanged()
        .let { goalFlow ->
            @OptIn(ExperimentalCoroutinesApi::class)
            goalFlow.flatMapLatest { goal -> repository.observeDashboardStats(goal) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardStats(dailyGoal = prefs.settings.value.dailyGoal)
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val sessionCounts: StateFlow<SessionCounts> = prefs.settings
        .map { it.sessionSize to it.newPerDay }
        .distinctUntilChanged()
        .flatMapLatest { (size, newPerDay) -> repository.observeSessionCounts(size, newPerDay) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SessionCounts(0, 0)
        )

    companion object {
        fun factory(repository: WordRepository, prefs: PrefsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    StatsViewModel(repository, prefs) as T
            }
    }
}

class LibraryViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: WordRepository,
    prefs: PrefsStore
) : ViewModel() {
    val query: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")

    private val _filter = MutableStateFlow(FilterMode.ALL)
    val filter: StateFlow<FilterMode> = _filter

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag

    private val _editingWord = MutableStateFlow<WordEntry?>(null)
    val editingWord: StateFlow<WordEntry?> = _editingWord

    @OptIn(ExperimentalCoroutinesApi::class)
    val words: StateFlow<List<WordEntry>> = combine(
        query,
        _filter,
        _selectedTag,
        prefs.settings.map { it.sortMode }.distinctUntilChanged()
    ) { q, f, tag, sort ->
        LibraryParams(q, f, tag, sort)
    }.flatMapLatest { p ->
        repository.observeWords(p.query, p.filter, p.tag, p.sort)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun setQuery(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun setFilter(mode: FilterMode) {
        _filter.value = mode
    }

    fun setSelectedTag(tag: String?) {
        _selectedTag.value = tag
    }

    fun setEditingWord(word: WordEntry?) {
        _editingWord.value = word
    }

    private data class LibraryParams(
        val query: String,
        val filter: FilterMode,
        val tag: String?,
        val sort: com.snapword.app.domain.SortMode
    )

    companion object {
        private const val KEY_QUERY = "library_query"

        fun factory(repository: WordRepository, prefs: PrefsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    val handle = extras.createSavedStateHandle()
                    return LibraryViewModel(handle, repository, prefs) as T
                }
            }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/screens/StudyHomeScreen.kt`
```kotlin
package com.snapword.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.data.local.AppSettings
import com.snapword.app.domain.DashboardStats
import com.snapword.app.ui.components.DailyGoalRing
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.theme.Indigo500
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.ui.theme.Violet500

@Composable
fun StudyHomeScreen(
    dailySession: @Composable () -> Unit,
    stats: DashboardStats,
    settings: AppSettings,
    hasClipboardReady: Boolean = false,
    onUseClipboard: () -> Unit = {},
    onDismissClipboard: () -> Unit = {},
    onOpenFlashcards: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenAdd: (initialTab: Int) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val colors = SnapTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with brand logo + streak chip + quick add
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        Brush.linearGradient(listOf(Indigo500, Violet500)),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SnapWord",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = "${stats.total} kelime • ${stats.learned} öğrenildi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.streakSoftBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.streakOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${stats.streak}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.streakOrange
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                onClick = { onOpenAdd(0) },
                shape = CircleShape,
                color = colors.softAccentBg
            ) {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Kelime Ekle",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Privacy-safe in-app clipboard button (reads clipboard ONLY on user tap)
        if (hasClipboardReady) {
            SnapCard(
                containerColor = colors.softAccentBg.copy(alpha = 0.8f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                onClick = onUseClipboard,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Panodaki metni çevir",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Gizliliğin için içerik yalnızca dokununca okunur",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismissClipboard, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Gizle",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Single primary action: "Bugünkü 5 dakikan"
        dailySession()

        // Compact Daily Goal Progress Card (no competing primary CTA button)
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DailyGoalRing(
                    current = stats.todayCount,
                    goal = stats.dailyGoal
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val goalDone = stats.todayCount >= stats.dailyGoal
                    Text(
                        text = if (goalDone) "Günlük hedef tamam!" else "Günlük hedef",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (goalDone) colors.successGreen else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            stats.total == 0 -> "İlk kelimeni ekleyerek öğrenmeye başla."
                            stats.due > 0 -> "${stats.due} kelime tekrar bekliyor."
                            else -> "Harika! Bekleyen tekrar yok."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Free Study Modes
        Text(
            text = "Serbest çalışma",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactActionTile(
                title = "Kartlar",
                subtitle = if (stats.due > 0) "${stats.due} tekrar bekliyor" else "Serbest pratik",
                icon = Icons.Rounded.Style,
                iconBg = colors.softAccentBg,
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onOpenFlashcards,
                modifier = Modifier.weight(1f)
            )
            CompactActionTile(
                title = "Quiz",
                subtitle = "Seçmeli & yazma",
                icon = Icons.Rounded.Quiz,
                iconBg = colors.infoSoftBg,
                iconTint = colors.infoSky,
                onClick = onOpenQuiz,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactActionTile(
                title = "AI Hikâye",
                subtitle = "Kelimelerinle okuma",
                icon = Icons.Rounded.AutoStories,
                iconBg = colors.violetSoftBg,
                iconTint = colors.violetAccent,
                onClick = onOpenStory,
                modifier = Modifier.weight(1f)
            )
            CompactActionTile(
                title = "Manuel Ekle",
                subtitle = "Otomatik tamamlamalı",
                icon = Icons.Rounded.Add,
                iconBg = colors.successSoftBg,
                iconTint = colors.successGreen,
                onClick = { onOpenAdd(1) },
                modifier = Modifier.weight(1f)
            )
        }
        CompactActionTile(
            title = "Defterim",
            subtitle = "${stats.total} kayıtlı kelime • Ara, düzenle, etiketle",
            icon = Icons.Rounded.Book,
            iconBg = colors.streakSoftBg,
            iconTint = colors.streakOrange,
            onClick = onOpenLibrary,
            modifier = Modifier.fillMaxWidth()
        )

        // Free-mode / Offline dictionary banner (shown only when no Gemini key is set)
        if (!settings.hasApiKey && !settings.freeBannerDismissed) {
            SnapCard(
                containerColor = colors.softAccentBg.copy(alpha = 0.7f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                onClick = onOpenSettings
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Çevrimdışı sözlük + ücretsiz mod aktif",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "API anahtarı gerekmeden anında çeviri çalışıyor. Ayarlar'dan ücretsiz Gemini anahtarı eklersen AI örnek cümleler ve Mini Hikâyeler de açılır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismissBanner, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Gizle",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SnapCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(iconBg, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/screens/DailySessionViewModel.kt`
```kotlin
package com.snapword.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.AnswerChecker
import com.snapword.app.domain.study.Question
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.SessionItem
import com.snapword.app.domain.study.SessionPlanner
import com.snapword.app.domain.study.Verdict
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class SessionConfig(
    val size: Int = 12,
    val newPerDay: Int = 5,
    val typingEnabled: Boolean = true
)

data class DailySessionUiState(
    val loading: Boolean = true,
    val finished: Boolean = false,
    val error: String? = null,
    val question: Question? = null,
    val isNew: Boolean = false,
    /** Her soruda artar; aynı kelime tekrar gelse de arayüzün alanlarını sıfırlar. */
    val questionSeq: Int = 0,
    val completed: Int = 0,
    val planned: Int = 0,
    /** null iken cevap bekleniyor, doluyken sonuç gösteriliyor. */
    val verdict: Verdict? = null,
    val answer: String = "",
    val hintShown: Boolean = false,
    val revealed: Boolean = false,
    val firstTryCorrect: Int = 0,
    val newWords: Int = 0,
    val struggled: List<WordEntry> = emptyList()
)

/**
 * "Bugünkü 5 dakikan". Cevap, kullanıcı sonucu görüp devam edince kaydedilir;
 * böylece "Doğru saymalıydı" düzeltmesi geri alma gerektirmez.
 */
class DailySessionViewModel(
    private val repository: WordRepository,
    private val config: () -> SessionConfig,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default
) : ViewModel() {

    private val _state = MutableStateFlow(DailySessionUiState())
    val state: StateFlow<DailySessionUiState> = _state.asStateFlow()

    private val queue = ArrayDeque<SessionItem>()
    private var factory = QuestionFactory(emptyList())
    private var current: SessionItem? = null
    private var alreadyKnown = false
    private var job: Job? = null

    init {
        start()
    }

    fun start() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = DailySessionUiState(questionSeq = _state.value.questionSeq)
            guarded {
                val cfg = config()
                val words = repository.getAllWordsOnce()
                val newLeft = cfg.newPerDay - repository.countIntroducedToday(clock())
                factory = QuestionFactory(words, cfg.typingEnabled, random)
                queue.clear()
                queue.addAll(SessionPlanner.plan(words, clock(), newLeft, cfg.size))
                _state.update { it.copy(planned = queue.size) }
                showNext()
            }
        }
    }

    fun choose(option: String) {
        val q = askable() ?: return
        if (!q.kind.isChoice) return
        settle(if (option == q.correctOption) Verdict.CORRECT else Verdict.WRONG, option)
    }

    fun submitTyped(text: String) {
        val q = askable() ?: return
        if (!q.kind.isTyped || text.isBlank()) return
        settle(AnswerChecker.check(text, q.accepted, factory.knownWords), text.trim())
    }

    fun showHint() {
        if (askable()?.kind?.isTyped == true) _state.update { it.copy(hintShown = true) }
    }

    fun reveal() {
        if (askable()?.kind == QuestionKind.SELF) _state.update { it.copy(revealed = true) }
    }

    fun selfGrade(knew: Boolean) {
        val q = askable() ?: return
        if (q.kind != QuestionKind.SELF || !_state.value.revealed) return
        settle(if (knew) Verdict.CORRECT else Verdict.WRONG, "")
        next()
    }

    fun dontKnow() {
        if (askable() != null) settle(Verdict.WRONG, "")
    }

    /** Yeni kelimeyi zaten bilen kullanıcı onu 4 gün ileri atar. */
    fun alreadyKnowIt() {
        if (askable() == null || current?.isNew != true) return
        alreadyKnown = true
        settle(Verdict.CORRECT, "")
        next()
    }

    /** Yazılan cevap geçerli bir eş anlamlıysa kullanıcı kararı düzeltir. */
    fun acceptAnyway() {
        val s = _state.value
        if (s.verdict == Verdict.WRONG && s.question?.kind?.isTyped == true && s.answer.isNotBlank()) {
            _state.update { it.copy(verdict = Verdict.CORRECT) }
        }
    }

    fun next() {
        if (job?.isActive == true) return
        val s = _state.value
        val verdict = s.verdict ?: return
        val item = current ?: return
        val grade = SessionPlanner.gradeFor(verdict, s.hintShown, alreadyKnown)
        job = viewModelScope.launch {
            guarded {
                // Kullanıcı sonuç ekranından çıksa bile verilen cevap kaydedilsin
                val updated = withContext(NonCancellable) { repository.applyReview(item.entry, grade) }
                record(item, updated, grade)
                showNext()
            }
        }
    }

    private fun record(item: SessionItem, updated: WordEntry, grade: Srs.Grade) {
        val failed = grade == Srs.Grade.AGAIN
        val failures = item.failures + if (failed) 1 else 0
        val askAgain = failed && failures < MAX_FAILURES
        if (askAgain) {
            queue.add(minOf(REQUEUE_GAP, queue.size), item.copy(entry = updated, failures = failures))
        }
        _state.update { s ->
            s.copy(
                completed = s.completed + if (askAgain) 0 else 1,
                firstTryCorrect = s.firstTryCorrect + if (!failed && item.failures == 0) 1 else 0,
                newWords = s.newWords + if (item.isNew && item.failures == 0) 1 else 0,
                struggled = if (failed && item.failures == 0) s.struggled + updated else s.struggled
            )
        }
    }

    private suspend fun showNext() {
        alreadyKnown = false
        while (true) {
            val item = queue.removeFirstOrNull()
            if (item == null) {
                current = null
                _state.update { it.copy(loading = false, finished = true, question = null, verdict = null) }
                return
            }
            // Oturum sırasında silinen kelimeyi atla, AI ile zenginleşeni güncel hâliyle sor.
            val row = repository.getById(item.entry.id)
            if (row == null || row.suspended) {
                _state.update { it.copy(planned = (it.planned - 1).coerceAtLeast(0)) }
                continue
            }
            current = item.copy(entry = row)
            _state.update {
                it.copy(
                    loading = false,
                    error = null,
                    question = factory.create(row),
                    isNew = item.isNew && item.failures == 0,
                    questionSeq = it.questionSeq + 1,
                    verdict = null,
                    answer = "",
                    hintShown = false,
                    revealed = false
                )
            }
            return
        }
    }

    private fun askable(): Question? {
        val s = _state.value
        return s.question?.takeIf { s.verdict == null && job?.isActive != true }
    }

    private fun settle(verdict: Verdict, answer: String) {
        _state.update { it.copy(verdict = verdict, answer = answer) }
    }

    private suspend fun guarded(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _state.update { it.copy(loading = false, error = "Oturum kaydedilemedi. Tekrar dene.") }
        }
    }

    companion object {
        /** Aynı kelime bir oturumda en fazla 3 kez sorulur; fazlası yorar, öğretmez. */
        private const val MAX_FAILURES = 3
        private const val REQUEUE_GAP = 3

        fun factory(repository: WordRepository, prefs: PrefsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DailySessionViewModel(
                        repository = repository,
                        config = {
                            val s = prefs.settings.value
                            SessionConfig(s.sessionSize, s.newPerDay, s.typingQuestions)
                        }
                    ) as T
            }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/screens/DailySessionScreen.kt`
```kotlin
package com.snapword.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.snapword.app.domain.study.Question
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.Verdict
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme

@Composable
fun DailySessionScreen(
    viewModel: DailySessionViewModel,
    autoSpeak: Boolean,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val question = state.question
    val haptic = LocalHapticFeedback.current

    // Kelime cevabın kendisiyse sonuç görünene kadar seslendirilmez.
    val mayHearWord = question?.kind == QuestionKind.MEANING_CHOICE || state.verdict != null
    LaunchedEffect(state.questionSeq, mayHearWord) {
        if (autoSpeak && question != null && mayHearWord) onSpeak(question.entry.word)
    }
    LaunchedEffect(state.questionSeq, state.verdict) {
        if (state.verdict == Verdict.WRONG) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun leave() {
        viewModel.next() // Sonuç ekranındaysa cevabı kaydeder, değilse etkisizdir
        onBack()
    }
    BackHandler { leave() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { leave() }) {
                Icon(Icons.Rounded.Close, contentDescription = "Oturumu kapat")
            }
            val progress = if (state.planned == 0) 0f else state.completed.toFloat() / state.planned
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.weight(1f).height(10.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text("${state.completed}/${state.planned}", style = MaterialTheme.typography.labelMedium)
        }

        when {
            state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.finished -> SessionSummary(state, onAgain = viewModel::start, onBack = onBack)
            question != null -> QuestionBody(state, question, viewModel, onSpeak)
            else -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                TactileButton(onClick = viewModel::start) { Text("Tekrar Dene") }
            }
        }
        state.error?.let {
            Text(it, color = SnapTheme.colors.dangerRed, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ColumnScope.QuestionBody(
    state: DailySessionUiState,
    question: Question,
    viewModel: DailySessionViewModel,
    onSpeak: (String) -> Unit
) {
    val entry = question.entry
    val answered = state.verdict != null
    var typed by rememberSaveable(state.questionSeq) { mutableStateOf("") }

    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = when (question.kind) {
                QuestionKind.MEANING_CHOICE -> if (state.isNew) "Yeni kelime: anlamı hangisi?" else "Anlamı hangisi?"
                QuestionKind.WORD_CHOICE -> "Hangi kelime?"
                QuestionKind.CLOZE_CHOICE -> "Boşluğa hangisi gelir?"
                QuestionKind.TYPE_CLOZE -> "Boşluğu doldur"
                QuestionKind.TYPE_WORD -> "İngilizcesini yaz"
                QuestionKind.SELF -> "Hatırlıyor musun?"
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val cloze = question.cloze.takeIf {
            question.kind == QuestionKind.CLOZE_CHOICE || question.kind == QuestionKind.TYPE_CLOZE
        }
        val meaning = QuestionFactory.shortMeaning(entry.turkish)
        val showsWord = question.kind == QuestionKind.MEANING_CHOICE || question.kind == QuestionKind.SELF
        if (cloze != null) {
            if (cloze.fromUser) {
                Text(
                    text = "Senin karşılaştığın cümle",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(cloze.masked, style = MaterialTheme.typography.headlineSmall)
            Text(meaning, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (showsWord) entry.word else meaning,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                if (showsWord) {
                    IconButton(onClick = { onSpeak(entry.word) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir")
                    }
                }
            }
        }
        if (state.hintShown && !answered) {
            Text("İpucu: ${entry.word.take(1)}… (${entry.word.length} harf)", style = MaterialTheme.typography.bodyMedium)
        }

        when {
            question.kind.isChoice -> question.options.forEach { option ->
                ChoiceRow(
                    text = option,
                    answered = answered,
                    isCorrect = option == question.correctOption,
                    isPicked = option == state.answer,
                    onClick = { viewModel.choose(option) }
                )
            }
            question.kind.isTyped && !answered -> {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    label = { Text("Cevabın") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { viewModel.submitTyped(typed) }),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            question.kind == QuestionKind.SELF && state.revealed -> {
                Text(
                    entry.turkish,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (answered) Feedback(state, question, onSpeak)
    }

    QuestionActions(state, question, typed, viewModel)
}

@Composable
private fun ChoiceRow(
    text: String,
    answered: Boolean,
    isCorrect: Boolean,
    isPicked: Boolean,
    onClick: () -> Unit
) {
    val colors = SnapTheme.colors
    val (bg, mark) = when {
        answered && isCorrect -> colors.successSoftBg to " ✓"
        answered && isPicked -> colors.dangerSoftBg to " ✗"
        else -> MaterialTheme.colorScheme.surfaceVariant to ""
    }
    Surface(
        onClick = onClick,
        enabled = !answered,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text + mark,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
        )
    }
}

@Composable
private fun Feedback(state: DailySessionUiState, question: Question, onSpeak: (String) -> Unit) {
    val colors = SnapTheme.colors
    val entry = question.entry
    val (title, tint) = when (state.verdict) {
        Verdict.CORRECT -> "Doğru" to colors.successGreen
        Verdict.TYPO -> "Çok yakın, yazımına dikkat et" to colors.streakOrange
        else -> "Doğrusu bu" to colors.dangerRed
    }
    Column(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = tint, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        if (question.kind.isTyped && state.verdict != Verdict.CORRECT && state.answer.isNotBlank()) {
            Text("Yazdığın: ${state.answer}", style = MaterialTheme.typography.bodyMedium)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${entry.word}: ${entry.turkish}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onSpeak(entry.word) }) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir")
            }
        }
        val cloze = question.cloze
        if (cloze != null && cloze.surface.lowercase() != entry.word.lowercase()) {
            Text("Cümledeki biçimi: ${cloze.surface}", style = MaterialTheme.typography.bodyMedium)
        }
        if (cloze != null && cloze.translation.isNotBlank()) {
            Text(cloze.translation, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun QuestionActions(
    state: DailySessionUiState,
    question: Question,
    typed: String,
    viewModel: DailySessionViewModel
) {
    val wide = Modifier.fillMaxWidth()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            state.verdict != null -> {
                if (state.verdict == Verdict.WRONG && question.kind.isTyped && state.answer.isNotBlank()) {
                    TextButton(onClick = viewModel::acceptAnyway, modifier = wide) {
                        Text("Cevabım da doğruydu")
                    }
                }
                TactileButton(onClick = viewModel::next, modifier = wide) { Text("Devam") }
            }
            question.kind == QuestionKind.SELF && !state.revealed ->
                TactileButton(onClick = viewModel::reveal, modifier = wide) { Text("Cevabı Göster") }
            question.kind == QuestionKind.SELF -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileSecondaryButton(onClick = { viewModel.selfGrade(false) }, modifier = Modifier.weight(1f)) {
                    Text("Bilemedim")
                }
                TactileButton(onClick = { viewModel.selfGrade(true) }, modifier = Modifier.weight(1f)) {
                    Text("Bildim")
                }
            }
            else -> {
                if (question.kind.isTyped) {
                    TactileButton(
                        onClick = { viewModel.submitTyped(typed) },
                        enabled = typed.isNotBlank(),
                        modifier = wide
                    ) { Text("Kontrol Et") }
                }
                Row(modifier = wide, horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = viewModel::dontKnow) { Text("Bilmiyorum") }
                    if (question.kind.isTyped && !state.hintShown) {
                        TextButton(onClick = viewModel::showHint) { Text("İpucu") }
                    }
                    if (state.isNew) {
                        TextButton(onClick = viewModel::alreadyKnowIt) { Text("Zaten biliyorum") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.SessionSummary(
    state: DailySessionUiState,
    onAgain: () -> Unit,
    onBack: () -> Unit
) {
    val empty = state.completed == 0
    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = if (empty) "Bugün için hazır kelime yok" else "Bugünlük tamam",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        if (empty) {
            Text(
                "Okurken karşılaştığın kelimeleri SnapWord ile çevir, bir sonraki oturumunda karşına çıksınlar.",
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = "${state.completed} kelime çalıştın, ${state.firstTryCorrect} tanesini ilk seferde bildin." +
                    if (state.newWords > 0) " ${state.newWords} yeni kelimeye başladın." else "",
                textAlign = TextAlign.Center
            )
            if (state.struggled.isNotEmpty()) {
                Text("Zorlayanlar", style = MaterialTheme.typography.titleMedium)
                state.struggled.forEach {
                    Text("${it.word}: ${QuestionFactory.shortMeaning(it.turkish)}", textAlign = TextAlign.Center)
                }
            }
        }
    }
    if (!empty) {
        TactileSecondaryButton(onClick = onAgain, modifier = Modifier.fillMaxWidth()) { Text("Bir Tur Daha") }
    }
    TactileButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Ana Sayfa") }
}
```

## `app/src/main/java/com/snapword/app/ui/screens/SettingsScreen.kt`
```kotlin
package com.snapword.app.ui.screens

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon as AndroidIcon
import android.net.Uri
import android.os.Build
import java.io.IOException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.snapword.app.data.local.AppSettings
import com.snapword.app.data.local.DictMeta
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.ThemeMode
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.components.AutoBackupCard
import com.snapword.app.ui.components.CrashLogCard
import com.snapword.app.ui.components.SessionSettingsCard
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.worker.EnrichSweepWorker
import com.snapword.app.worker.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val DAILY_GOAL_OPTIONS = listOf(5, 10, 15, 20, 30)
private val REMINDER_HOURS = listOf(8, 12, 18, 20, 21, 22)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    prefs: PrefsStore,
    repository: WordRepository,
    offlineDictionary: OfflineDictionary,
    onSpeakSample: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = SnapTheme.colors

    var apiKeyText by remember { mutableStateOf("") }
    var keyTouched by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    var modelText by remember { mutableStateOf(settings.model) }
    var testing by remember { mutableStateOf(false) }
    var testMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var dictMeta by remember { mutableStateOf<DictMeta?>(null) }
    var showPlainImport by remember { mutableStateOf(false) }
    var plainInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        // S3: Load stored key immediately (independent of dictionary meta) and never overwrite user typing.
        val storedKey = withContext(Dispatchers.IO) { prefs.getApiKey() }
        if (!keyTouched && storedKey.isNotEmpty()) {
            apiKeyText = storedKey
        }
        dictMeta = offlineDictionary.getMeta()
    }

    // Android 13+ notification permission launcher
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            prefs.setReminderEnabled(true)
            ReminderScheduler.scheduleNext(context, prefs.settings.value.reminderHour)
            onShowMessage("Günlük hatırlatma açıldı.")
        } else {
            prefs.setReminderEnabled(false)
            onShowMessage("Bildirim izni verilmediği için hatırlatma açılamadı.")
        }
    }

    // Export JSON (S4: "wt" truncate + null-stream error + off-main serialization; T4: includes reviews)
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val words = repository.getAllWordsOnce()
                val reviews = repository.getBackupReviewsOnce()
                writeTextToUri(context, uri) { BackupManager.exportJson(words, reviews) }
                words.size to reviews.size
            }.onSuccess { (wordCount, reviewCount) ->
                val msg = if (reviewCount > 0) {
                    "$wordCount kelime ve $reviewCount tekrar kaydı JSON olarak yedeklendi."
                } else {
                    "$wordCount kelime JSON olarak yedeklendi."
                }
                onShowMessage(msg)
            }.onFailure { onShowMessage("Yedekleme hatası: ${it.localizedMessage}") }
        }
    }

    // Import JSON (S4: read & parse on Dispatchers.IO; T4: restores reviews; P2: triggers sweep for PENDING)
    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val parsed = withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: throw IOException("Dosya okuma akışı açılamadı.")
                    val raw = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    BackupManager.parseBackup(raw)
                }
                val stats = repository.importBackup(parsed)
                if (parsed.words.any { it.enrichState == WordEntry.ENRICH_PENDING } &&
                    prefs.settings.value.onlineEnrichment
                ) {
                    EnrichSweepWorker.enqueue(context, includeRecent = true)
                }
                stats
            }.onSuccess { stats ->
                val revSuffix = if (stats.reviewsAdded > 0) ", ${stats.reviewsAdded} tekrar geçmişi" else ""
                onShowMessage("İçe aktarıldı: ${stats.added} yeni, ${stats.updated} güncel$revSuffix.")
            }.onFailure {
                onShowMessage("JSON okunamadı: ${it.localizedMessage}")
            }
        }
    }

    // Export CSV
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val words = repository.getAllWordsOnce()
                writeTextToUri(context, uri) { BackupManager.exportCsv(words) }
                words.size
            }.onSuccess { onShowMessage("$it kelime CSV olarak dışa aktarıldı.") }
                .onFailure { onShowMessage("CSV hatası: ${it.localizedMessage}") }
        }
    }

    // Export Anki TSV
    val exportAnkiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/tab-separated-values")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val words = repository.getAllWordsOnce()
                writeTextToUri(context, uri) { BackupManager.exportAnkiTsv(words) }
                words.size
            }.onSuccess { onShowMessage("$it kelime Anki destesi olarak aktarıldı.") }
                .onFailure { onShowMessage("Anki aktarma hatası: ${it.localizedMessage}") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Ayarlar",
            style = MaterialTheme.typography.headlineMedium
        )

        CrashLogCard()
        SessionSettingsCard(settings = settings, prefs = prefs)

        // Theme Picker
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = Icons.Rounded.Palette, title = "Tema Görünümü")
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { prefs.setThemeMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
        }

        // Gemini AI Settings (Encrypted Keystore)
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = Icons.Rounded.Key, title = "Gemini AI (Ücretsiz)")
            Spacer(Modifier.height(6.dp))
            Text(
                text = "API anahtarı olmadan da çevrimdışı sözlük + ücretsiz mod çalışır. Anahtarın cihazında Android Keystore ile şifrelenerek saklanır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (settings.apiKeyError) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Kayıtlı API anahtarı okunamadı. Güvenlik için anahtarını yeniden girip kaydet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.dangerRed
                )
            } else if (settings.apiKeyMemoryOnly) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Bu cihazda Keystore kullanılamadı; anahtar yalnızca uygulama açıkken bellekte tutuluyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.streakOrange
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = apiKeyText,
                onValueChange = {
                    apiKeyText = it
                    keyTouched = true
                    testMessage = null
                },
                label = { Text("Gemini API Anahtarı") },
                placeholder = { Text("AIza...") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showKey) "Gizle" else "Göster"
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Ücretsiz Tier Modelleri (0 TL)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrefsStore.SUGGESTED_MODELS.forEach { m ->
                    FilterChip(
                        selected = modelText == m,
                        onClick = {
                            modelText = m
                            prefs.setModel(m)
                            testMessage = null
                            if (settings.onlineEnrichment) {
                                scope.launch {
                                    repository.requeueFailed()
                                    EnrichSweepWorker.enqueue(context, includeRecent = true)
                                }
                            }
                        },
                        label = { Text(m, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = modelText,
                onValueChange = { modelText = it; testMessage = null },
                label = { Text("Model adı") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileButton(
                    onClick = {
                        // S3: Only persist the API key if user actually touched the field and entered text.
                        val updatingKey = keyTouched && apiKeyText.isNotBlank()
                        val persisted = if (updatingKey) {
                            keyTouched = false
                            prefs.setApiKey(apiKeyText)
                        } else {
                            true
                        }
                        prefs.setModel(modelText)
                        if (settings.onlineEnrichment) {
                            scope.launch {
                                repository.requeueFailed()
                                EnrichSweepWorker.enqueue(context, includeRecent = true)
                            }
                        }
                        onShowMessage(
                            when {
                                !updatingKey -> "Model ayarı kaydedildi."
                                persisted -> "API ayarları şifrelenerek kaydedildi."
                                else -> "Keystore hatası: anahtar yalnızca bellekte tutuldu."
                            }
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Kaydet")
                }
                TactileSecondaryButton(
                    onClick = {
                        testing = true
                        testMessage = null
                        scope.launch {
                            runCatching {
                                GeminiTranslator.testConnection(apiKeyText, modelText)
                            }.onSuccess { displayName ->
                                prefs.setApiKey(apiKeyText)
                                keyTouched = false
                                prefs.setModel(modelText)
                                if (settings.onlineEnrichment) {
                                    repository.requeueFailed()
                                    EnrichSweepWorker.enqueue(context, includeRecent = true)
                                }
                                testMessage = true to "Bağlantı başarılı: $displayName"
                            }.onFailure { err ->
                                testMessage = false to (err.message ?: "Bağlantı başarısız.")
                            }
                            testing = false
                        }
                    },
                    enabled = !testing && apiKeyText.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    if (testing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Bağlantıyı Test Et")
                    }
                }
            }
            if (settings.hasApiKey || settings.apiKeyError || settings.apiKeyMemoryOnly) {
                TextButton(
                    onClick = {
                        prefs.setApiKey("")
                        apiKeyText = ""
                        keyTouched = false
                        testMessage = null
                        if (settings.onlineEnrichment) {
                            scope.launch {
                                repository.requeueFailed()
                                EnrichSweepWorker.enqueue(context, includeRecent = true)
                            }
                        }
                        onShowMessage("API anahtarı kaldırıldı.")
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Kayıtlı anahtarı kaldır", color = colors.dangerRed)
                }
            }
            testMessage?.let { (ok, msg) ->
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (ok) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colors.successGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) colors.successGreen else colors.dangerRed
                    )
                }
            }
        }

        // Offline Dictionary Info
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = Icons.Rounded.Book, title = "Çevrimdışı Sözlük")
            Spacer(Modifier.height(8.dp))
            val meta = dictMeta
            val statusText = when {
                meta == null -> "Çevrimdışı sözlük yükleniyor..."
                meta.error != null -> "Sözlük hatası: ${meta.error}"
                meta.entryCount > 0 -> buildString {
                    append("Sürüm: ${meta.version} • ${meta.entryCount} İngilizce kelime")
                    if (meta.lemmaCount > 0) append(" • ${meta.lemmaCount} kök")
                    if (meta.bilingualExampleCount > 0) append("\n${meta.bilingualExampleCount} kelimede EN+TR örnek cümle")
                    else if (meta.exampleCount > 0) append("\n${meta.exampleCount} kelimede örnek cümle")
                }
                else -> "Çevrimdışı sözlük boş görünüyor."
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (meta?.error != null) colors.dangerRed else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Kaynak: ${meta?.source ?: "Wiktionary (CC-BY-SA 4.0) & Tatoeba (CC-BY 2.0)"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // WhatsApp & Instagram Quick Settings Tile guide
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = Icons.Rounded.Bolt, title = "WhatsApp & Instagram İpucu")
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Metin seçilemeyen uygulamalarda mesajı kopyala, bildirim panelini indir ve \"SnapWord Çevir\" karesine dokun. Tüm mesaj kelimeleri dokunulabilir chip olarak açılır; sinir bozucu arka plan bildirimi gelmez.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Spacer(Modifier.height(10.dp))
                TactileSecondaryButton(
                    onClick = {
                        val sbm = context.getSystemService(StatusBarManager::class.java)
                        if (sbm == null) {
                            onShowMessage("Bildirim paneli yöneticisine ulaşılamadı.")
                            return@TactileSecondaryButton
                        }
                        sbm.requestAddTileService(
                            ComponentName(context, com.snapword.app.ui.popup.SnapWordTileService::class.java),
                            "SnapWord Çevir",
                            AndroidIcon.createWithResource(context, com.snapword.app.R.drawable.ic_stat_snapword),
                            context.mainExecutor
                        ) { result ->
                            val msg = when (result) {
                                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "\"SnapWord Çevir\" bildirim paneline eklendi!"
                                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "\"SnapWord Çevir\" zaten panelde ekli."
                                else -> "Bildirim panelini düzenle menüsünden elle ekleyebilirsin."
                            }
                            onShowMessage(msg)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Bildirim Paneline Ekle")
                }
            }
        }

        // Study & Audio Settings
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = Icons.Rounded.RecordVoiceOver, title = "Çalışma ve Ses")
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Günlük hedef (kelime/tekrar)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DAILY_GOAL_OPTIONS.forEach { goal ->
                    FilterChip(
                        selected = settings.dailyGoal == goal,
                        onClick = { prefs.setDailyGoal(goal) },
                        label = { Text("$goal") }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            SwitchRow(
                title = "Çevrimiçi zenginleştirme",
                subtitle = "Açıkken seçili kelime ile geçtiği tek cümle (link, e-posta ve uzun sayılar maskelenerek) — \"Tümünü çevir\" seçilirse mesajın ilk bölümü — Gemini AI veya MyMemory/FreeDictionary servislerine gönderilir",
                checked = settings.onlineEnrichment,
                onCheckedChange = { enabled ->
                    prefs.setOnlineEnrichment(enabled)
                    if (enabled) {
                        EnrichSweepWorker.enqueue(context, includeRecent = false)
                    }
                }
            )
            SwitchRow(
                title = "Popup'ta otomatik kaydet",
                subtitle = "Kapalıysa çeviri sonrası Kaydet butonuna basarsın",
                checked = settings.autoSave,
                onCheckedChange = { prefs.setAutoSave(it) }
            )
            SwitchRow(
                title = "Otomatik seslendir",
                subtitle = "Kart ve popup açıldığında İngilizce kelimeyi oku",
                checked = settings.autoSpeak,
                onCheckedChange = { prefs.setAutoSpeak(it) }
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Konuşma hızı: ${String.format(Locale.US, "%.1fx", settings.speechRate)}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onSpeakSample("resilient") }) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Sesi dene")
                }
            }
            Slider(
                value = settings.speechRate,
                onValueChange = { prefs.setSpeechRate(it) },
                valueRange = 0.6f..1.4f,
                steps = 7
            )
        }

        // Daily Reminder (WorkManager)
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = Icons.Rounded.NotificationsActive, title = "Günlük Hatırlatma")
            Spacer(Modifier.height(6.dp))
            SwitchRow(
                title = "Hatırlatma bildirimi",
                subtitle = "Tekrar bekleyen kelime varsa günde 1 kez bildir",
                checked = settings.reminderEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            prefs.setReminderEnabled(true)
                            ReminderScheduler.scheduleNext(context, settings.reminderHour)
                            onShowMessage("Günlük hatırlatma ${settings.reminderHour}:00 olarak ayarlandı.")
                        }
                    } else {
                        prefs.setReminderEnabled(false)
                        ReminderScheduler.cancel(context)
                        onShowMessage("Günlük hatırlatma kapatıldı.")
                    }
                }
            )
            if (settings.reminderEnabled) {
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    REMINDER_HOURS.forEach { h ->
                        FilterChip(
                            selected = settings.reminderHour == h,
                            onClick = {
                                prefs.setReminderHour(h)
                                ReminderScheduler.scheduleNext(context, h)
                            },
                            label = { Text(String.format(Locale.US, "%02d:00", h)) }
                        )
                    }
                }
            }
        }

        AutoBackupCard(settings = settings, prefs = prefs, onShowMessage = onShowMessage)

        // Backup & Import
        SnapCard(contentPadding = PaddingValues(16.dp)) {
            SectionHeader(icon = Icons.Rounded.Backup, title = "Yedekle ve İçe Aktar")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileSecondaryButton(
                    onClick = { exportJsonLauncher.launch("snapword_backup.json") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("JSON Yedek")
                }
                TactileSecondaryButton(
                    onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("JSON Yükle")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileSecondaryButton(
                    onClick = { exportAnkiLauncher.launch("snapword_anki.tsv") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Anki TSV")
                }
                TactileSecondaryButton(
                    onClick = { exportCsvLauncher.launch("snapword_export.csv") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("CSV")
                }
            }
            Spacer(Modifier.height(8.dp))
            TactileSecondaryButton(
                onClick = { showPlainImport = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Düz Metin / Pano İçe Aktar")
            }
        }
    }

    if (showPlainImport) {
        AlertDialog(
            onDismissRequest = { showPlainImport = false },
            title = { Text("Düz Metin İçe Aktar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Her satıra bir kelime yaz:\nresilient = dayanıklı\nubiquitous: her yerde bulunan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = plainInput,
                        onValueChange = { plainInput = it },
                        minLines = 5,
                        maxLines = 8,
                        placeholder = { Text("Metni buraya yapıştır...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val raw = plainInput
                        showPlainImport = false
                        plainInput = ""
                        scope.launch {
                            val entries = BackupManager.parsePlainText(raw)
                            if (entries.isEmpty()) {
                                onShowMessage("Geçerli satır bulunamadı.")
                            } else {
                                val res = repository.importWords(entries)
                                if (res.added > 0 && settings.onlineEnrichment) {
                                    EnrichSweepWorker.enqueue(context, includeRecent = true)
                                }
                                onShowMessage("Aktarıldı: ${res.added} yeni, ${res.updated} güncel.")
                            }
                        }
                    }
                ) { Text("İçe Aktar") }
            },
            dismissButton = {
                TextButton(onClick = { showPlainImport = false }) { Text("Vazgeç") }
            }
        )
    }
}

private suspend fun writeTextToUri(
    context: Context,
    uri: Uri,
    build: () -> String
) = withContext(Dispatchers.IO) {
    val content = build()
    val out = context.contentResolver.openOutputStream(uri, "wt")
        ?: throw IOException("Dosya yazma akışı açılamadı.")
    out.use { it.write(content.toByteArray(Charsets.UTF_8)) }
}

@Composable
private fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
```

## `app/src/main/java/com/snapword/app/ui/screens/FlashcardScreen.kt`
```kotlin
package com.snapword.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.components.CefrBadge
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FlashcardUndo(
    val previousEntry: WordEntry,
    val wasPractice: Boolean,
    val wasCorrect: Boolean,
    val reInsertedIndex: Int
)

data class FlashcardUiState(
    val loading: Boolean = true,
    val deck: List<WordEntry> = emptyList(),
    val index: Int = 0,
    val totalInitial: Int = 0,
    val flipped: Boolean = false,
    val reverse: Boolean = false,
    val requestedPractice: Boolean = false,
    val practiceMode: Boolean = false,
    val selectedTag: String? = null,
    val allTags: List<String> = emptyList(),
    val reviewedCount: Int = 0,
    val correctCount: Int = 0,
    val undoStack: List<FlashcardUndo> = emptyList()
) {
    val current: WordEntry? get() = deck.getOrNull(index)
    val done: Boolean get() = !loading && (deck.isEmpty() || index >= deck.size)
}

class FlashcardViewModel(
    private val repository: WordRepository,
    initialReverse: Boolean = false,
    private val onReverseChanged: (Boolean) -> Unit = {}
) : ViewModel() {

    constructor(repository: WordRepository, prefs: PrefsStore) : this(
        repository = repository,
        initialReverse = prefs.settings.value.flashReverse,
        onReverseChanged = { prefs.setFlashReverse(it) }
    )

    private val _state = MutableStateFlow(FlashcardUiState(reverse = initialReverse))
    val state: StateFlow<FlashcardUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var actionJob: Job? = null
    @Volatile
    private var actionBusy = false

    init {
        loadDeck(practice = false, tag = null)
    }

    fun loadDeck(practice: Boolean, tag: String?) {
        loadJob?.cancel()
        actionJob?.cancel()
        actionBusy = false
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, flipped = false) }
            val all = repository.getAllWordsOnce()
            val tags = all.flatMap { it.tagList() }
                .distinctBy { SearchFold.fold(it) }
                .sortedBy { SearchFold.fold(it) }
            val tagFold = tag?.let { SearchFold.fold(it) }
            val byTag = if (tagFold == null) all else all.filter { w ->
                w.tagList().any { SearchFold.fold(it) == tagFold }
            }
            val activeByTag = byTag.filter { !it.suspended }
            val now = System.currentTimeMillis()
            val due = activeByTag.filter { it.dueAt <= now }.sortedBy { it.dueAt }
            val finalPractice = practice || (due.isEmpty() && activeByTag.isNotEmpty())
            val deck = if (finalPractice) activeByTag.shuffled() else due

            _state.update {
                it.copy(
                    loading = false,
                    deck = deck,
                    index = 0,
                    totalInitial = deck.size,
                    flipped = false,
                    requestedPractice = practice,
                    practiceMode = finalPractice,
                    selectedTag = tag,
                    allTags = tags,
                    reviewedCount = 0,
                    correctCount = 0,
                    undoStack = emptyList()
                )
            }
        }
    }

    fun flip() {
        _state.update { it.copy(flipped = !it.flipped) }
    }

    fun toggleReverse() {
        val next = !_state.value.reverse
        onReverseChanged(next)
        _state.update { it.copy(reverse = next, flipped = false) }
    }

    fun togglePractice() {
        loadDeck(practice = !_state.value.practiceMode, tag = _state.value.selectedTag)
    }

    fun selectTag(tag: String?) {
        loadDeck(practice = _state.value.requestedPractice, tag = tag)
    }

    fun grade(grade: Srs.Grade) {
        if (actionBusy) return
        val s = _state.value
        val card = s.current ?: return
        val isCorrect = grade != Srs.Grade.AGAIN
        actionBusy = true
        actionJob = viewModelScope.launch {
            try {
                val updated = if (s.practiceMode) {
                    repository.logAnswer(card.id, isCorrect, "practice")
                    card.copy(
                        correctCount = card.correctCount + if (isCorrect) 1 else 0,
                        wrongCount = card.wrongCount + if (isCorrect) 0 else 1
                    )
                } else {
                    repository.applyReview(card, grade)
                }
                val newDeck = s.deck.toMutableList()
                var reInsertedAt = -1
                if (grade == Srs.Grade.AGAIN && newDeck.size - s.index > 1) {
                    val insertIdx = minOf(newDeck.size, s.index + 3)
                    newDeck.add(insertIdx, updated)
                    reInsertedAt = insertIdx
                }
                actionBusy = false
                _state.update {
                    it.copy(
                        deck = newDeck,
                        index = s.index + 1,
                        flipped = false,
                        reviewedCount = s.reviewedCount + 1,
                        correctCount = s.correctCount + if (isCorrect) 1 else 0,
                        undoStack = s.undoStack + FlashcardUndo(card, s.practiceMode, isCorrect, reInsertedAt)
                    )
                }
            } finally {
                actionBusy = false
            }
        }
    }

    fun undo() {
        if (actionBusy) return
        val s = _state.value
        val last = s.undoStack.lastOrNull() ?: return
        actionBusy = true
        actionJob = viewModelScope.launch {
            try {
                if (last.wasPractice) {
                    repository.undoPracticeAnswer(last.previousEntry.id, last.wasCorrect)
                } else {
                    repository.undoReview(last.previousEntry)
                }
                val restoredDeck = s.deck.toMutableList()
                if (last.reInsertedIndex in restoredDeck.indices) {
                    restoredDeck.removeAt(last.reInsertedIndex)
                }
                actionBusy = false
                _state.update {
                    it.copy(
                        deck = restoredDeck,
                        index = (s.index - 1).coerceAtLeast(0),
                        flipped = true,
                        reviewedCount = (s.reviewedCount - 1).coerceAtLeast(0),
                        correctCount = (s.correctCount - if (last.wasCorrect) 1 else 0).coerceAtLeast(0),
                        undoStack = s.undoStack.dropLast(1)
                    )
                }
            } finally {
                actionBusy = false
            }
        }
    }

    companion object {
        fun factory(repository: WordRepository, prefs: PrefsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    FlashcardViewModel(repository, prefs) as T
            }
    }
}

@Composable
fun FlashcardScreen(
    viewModel: FlashcardViewModel,
    autoSpeak: Boolean,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = SnapTheme.colors
    val card = state.current

    LaunchedEffect(state.index, card?.id, state.reverse) {
        if (autoSpeak && !state.reverse && card != null && !state.done) {
            onSpeak(card.word)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
            }
            val progress = if (state.deck.isEmpty()) 1f
            else (state.index.toFloat() / state.deck.size.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "${minOf(state.index, state.deck.size)}/${state.deck.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(
                onClick = viewModel::undo,
                enabled = state.undoStack.isNotEmpty()
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Son kartı geri al")
            }
        }

        // Control chips (Reverse / Practice / Tags)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.reverse,
                onClick = viewModel::toggleReverse,
                leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(if (state.reverse) "TR → EN" else "EN → TR") }
            )
            FilterChip(
                selected = state.practiceMode,
                onClick = viewModel::togglePractice,
                label = { Text(if (state.practiceMode) "Pratik Modu" else "SRS Modu") }
            )
            state.allTags.forEach { tag ->
                FilterChip(
                    selected = state.selectedTag == tag,
                    onClick = { viewModel.selectTag(if (state.selectedTag == tag) null else tag) },
                    label = { Text("#$tag") }
                )
            }
        }

        if (state.loading) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Kartlar hazırlanıyor...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (state.done || card == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                SnapCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Text(
                        text = if (state.totalInitial == 0) "Henüz kelime yok" else "Oturum tamamlandı!",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val acc = if (state.reviewedCount > 0) (state.correctCount * 100 / state.reviewedCount) else 0
                    Text(
                        text = if (state.reviewedCount > 0) {
                            "${state.reviewedCount} kart çalıştın • %$acc doğruluk"
                        } else {
                            "Tekrar bekleyen kelime kalmadı. İstersen serbest pratik modunda devam edebilirsin."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(18.dp))
                    TactileButton(
                        onClick = { viewModel.loadDeck(practice = true, tag = state.selectedTag) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Pratik Modunda Devam Et")
                    }
                    Spacer(Modifier.height(8.dp))
                    TactileSecondaryButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                        Text("Ana Sayfaya Dön")
                    }
                }
            }
        } else {
            // 3D Flip Card (S7: reset rotation animation cleanly per card)
            key(state.index, card.id) {
                val rotation by animateFloatAsState(
                    targetValue = if (state.flipped) 180f else 0f,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                    label = "cardFlip"
                )
                val density = LocalDensity.current.density

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationY = rotation
                            cameraDistance = 12f * density
                        }
                        .clickable { viewModel.flip() },
                    contentAlignment = Alignment.Center
                ) {
                    if (rotation <= 90f) {
                        // Front face
                        SnapCard(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (card.level.isNotBlank()) CefrBadge(card.level) else Spacer(Modifier.width(1.dp))
                                if (!state.reverse) {
                                    IconButton(onClick = { onSpeak(card.word) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (state.reverse) card.turkish else card.word,
                                    style = MaterialTheme.typography.displaySmall,
                                    textAlign = TextAlign.Center
                                )
                                if (!state.reverse) {
                                    val meta = WordFormat.meta(card)
                                    if (meta.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Çevirmek için karta dokun",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        // Back face (counter-rotated so text never mirrors)
                        SnapCard(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationY = 180f },
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (card.level.isNotBlank()) CefrBadge(card.level) else Spacer(Modifier.width(1.dp))
                                IconButton(onClick = { onSpeak(card.word) }) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = card.word,
                                    style = MaterialTheme.typography.headlineMedium,
                                    textAlign = TextAlign.Center
                                )
                                val meta = WordFormat.meta(card)
                                if (meta.isNotEmpty()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = card.turkish,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                                if (card.contextSentence.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Bağlam: \"${card.contextSentence}\"",
                                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                val examples = WordFormat.examples(card)
                                if (examples.isNotEmpty()) {
                                    Spacer(Modifier.height(14.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        examples.forEach { ex ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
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
                                            }
                                        }
                                    }
                                }
                                val extra = WordFormat.extra(card)
                                if (extra.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = extra,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Actions
            if (!state.flipped) {
                TactileButton(
                    onClick = viewModel::flip,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cevabı Göster")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GradeButton(
                        label = "Bilemedim",
                        preview = if (state.practiceMode) "Tekrar" else Srs.preview(card, Srs.Grade.AGAIN),
                        bg = colors.dangerRed,
                        shadow = colors.dangerShadow,
                        onClick = { viewModel.grade(Srs.Grade.AGAIN) },
                        modifier = Modifier.weight(1f)
                    )
                    GradeButton(
                        label = "Zor",
                        preview = if (state.practiceMode) "Geç" else Srs.preview(card, Srs.Grade.HARD),
                        bg = colors.streakOrange,
                        shadow = Color(0xFFB45309),
                        onClick = { viewModel.grade(Srs.Grade.HARD) },
                        modifier = Modifier.weight(1f)
                    )
                    GradeButton(
                        label = "İyi",
                        preview = if (state.practiceMode) "Biliyorum" else Srs.preview(card, Srs.Grade.GOOD),
                        bg = MaterialTheme.colorScheme.primary,
                        shadow = if (colors.isDark) Color(0xFF3E359E) else Color(0xFF4536E0),
                        onClick = { viewModel.grade(Srs.Grade.GOOD) },
                        modifier = Modifier.weight(1f)
                    )
                    GradeButton(
                        label = "Kolay",
                        preview = if (state.practiceMode) "Çok iyi" else Srs.preview(card, Srs.Grade.EASY),
                        bg = colors.successGreen,
                        shadow = colors.successShadow,
                        onClick = { viewModel.grade(Srs.Grade.EASY) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GradeButton(
    label: String,
    preview: String,
    bg: Color,
    shadow: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TactileButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = bg,
        shadowColor = shadow,
        contentColor = Color.White,
        cornerRadius = 14.dp,
        depth = 4.dp,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1)
            Text(text = preview, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
        }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/popup/ClipboardReader.kt`
```kotlin
package com.snapword.app.ui.popup

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build

data class ClipboardMeta(
    val hasSafeText: Boolean,
    val timestamp: Long = 0L
)

/**
 * Gizlilik dostu pano okuyucu (P1-9, P1-12):
 * - peekMeta() yalnızca primaryClipDescription inceler; Android 12+ panodan yapıştırma uyarısını tetiklemez.
 * - readText() yalnızca kullanıcı dokunduğunda veya Quick Settings Tile açıldığında çalışır.
 */
object ClipboardReader {
    fun peekMeta(context: Context): ClipboardMeta = runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return@runCatching ClipboardMeta(false)
        val desc = cm.primaryClipDescription ?: return@runCatching ClipboardMeta(false)
        val hasTextMime = desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) ||
            desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
        if (!hasTextMime) return@runCatching ClipboardMeta(false)
        val isSensitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            desc.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
        } else {
            false
        }
        val ts = desc.timestamp
        ClipboardMeta(hasSafeText = !isSensitive, timestamp = ts)
    }.getOrDefault(ClipboardMeta(false))

    fun readText(context: Context): String = runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return@runCatching ""
        val clip = cm.primaryClip ?: return@runCatching ""
        if (clip.itemCount <= 0) return@runCatching ""
        val item = clip.getItemAt(0)
        // Avoid blocking main thread on remote content:// URIs
        val direct = item.text?.toString()?.trim()
        if (!direct.isNullOrEmpty()) return@runCatching direct
        if (item.uri != null) return@runCatching ""
        item.coerceToText(context)?.toString()?.trim().orEmpty()
    }.getOrDefault("")
}
```

## `app/src/main/java/com/snapword/app/ui/popup/LookupViewModel.kt`
```kotlin
package com.snapword.app.ui.popup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.TextTokenizer
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LookupUiState(
    val rawInput: String = "",
    val pickableWords: List<String> = emptyList(),
    val activeQuery: String = "",
    val sentenceMode: Boolean = false,
    val waitingForClipboard: Boolean = false,
    val event: LookupEvent? = null,
    val sentenceEvent: SentenceLookupEvent? = null,
    val lastUpsert: UpsertResult? = null,
    val savedManually: Boolean = false,
    val undone: Boolean = false,
    val requestSeq: Int = 0
)

class LookupViewModel(
    private val repository: WordRepository,
    private val pipeline: TranslationPipeline,
    private val autoSaveProvider: () -> Boolean,
    private val onScheduleDeferredEnrich: (Long) -> Unit = {},
    private val onScheduleDelayedSweep: () -> Unit = {}
) : ViewModel() {

    private val _state = MutableStateFlow(LookupUiState())
    val state: StateFlow<LookupUiState> = _state.asStateFlow()

    var hasRequest: Boolean = false
        private set

    private var lookupJob: Job? = null
    private var sentenceJob: Job? = null
    private var manualSavedMeta: Triple<Long, Long, Boolean>? = null // (id, updatedAt, wasNew)
    private var refreshedUnsaved: Boolean = false

    fun startWithText(rawText: String) {
        // N4: Defer any in-flight enrichment on the previous word BEFORE resetting state.
        deferUnfinished()
        hasRequest = true
        val trimmed = rawText.trim()
        val pickable = if (TextTokenizer.shouldOfferWordPicker(trimmed)) {
            TextTokenizer.extractPickableWords(trimmed)
        } else {
            emptyList()
        }
        cancelJobs()
        manualSavedMeta = null
        refreshedUnsaved = false
        _state.update {
            LookupUiState(
                rawInput = trimmed,
                pickableWords = pickable,
                activeQuery = if (pickable.isEmpty()) trimmed else "",
                waitingForClipboard = false,
                requestSeq = it.requestSeq + 1
            )
        }
        if (pickable.isEmpty() && trimmed.isNotEmpty()) {
            launchLookup(
                query = trimmed,
                contextSentence = "",
                forceRefresh = false,
                refreshWordId = null
            )
        }
    }

    fun startWaitingForClipboard() {
        deferUnfinished()
        hasRequest = true
        cancelJobs()
        manualSavedMeta = null
        refreshedUnsaved = false
        _state.update {
            LookupUiState(
                waitingForClipboard = true,
                requestSeq = it.requestSeq + 1
            )
        }
    }

    fun onClipboardResolved(text: String) {
        if (text.isNotBlank()) {
            startWithText(text)
        } else {
            _state.update { it.copy(waitingForClipboard = false) }
        }
    }

    fun selectWordFromMessage(token: String) {
        val raw = _state.value.rawInput
        // N5: Send ONLY the single sentence containing the token (URLs/emails/numbers masked).
        val ctx = TextTokenizer.sentenceContaining(raw, token)
        sentenceJob?.cancel()
        _state.update {
            it.copy(
                activeQuery = token,
                sentenceMode = false,
                sentenceEvent = null
            )
        }
        launchLookup(
            query = token,
            contextSentence = ctx,
            forceRefresh = false,
            refreshWordId = null
        )
    }

    /** Türkçe aramada gösterilen adaylardan biri seçildi. */
    fun selectCandidate(word: String) {
        if (_state.value.event !is LookupEvent.Choices) return
        launchLookup(
            query = word,
            contextSentence = "",
            forceRefresh = false,
            refreshWordId = null
        )
    }

    fun submitManualQuery(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        startWithText(clean)
    }

    fun translateWholeMessage() {
        val raw = _state.value.rawInput.trim()
        if (raw.isEmpty()) return
        deferUnfinished()
        lookupJob?.cancel()
        sentenceJob?.cancel()
        manualSavedMeta = null
        refreshedUnsaved = false
        _state.update {
            it.copy(
                activeQuery = raw,
                sentenceMode = true,
                event = null,
                lastUpsert = null,
                savedManually = false,
                undone = false,
                sentenceEvent = SentenceLookupEvent.Loading(raw)
            )
        }
        sentenceJob = viewModelScope.launch {
            pipeline.translateSentence(raw).collect { ev ->
                _state.update { it.copy(sentenceEvent = ev) }
            }
        }
    }

    fun refreshCurrent() {
        val s = _state.value
        // N1: Never refresh after Undo.
        if (s.undone) return
        if (s.sentenceMode) {
            translateWholeMessage()
            return
        }
        val ready = s.event as? LookupEvent.Ready
        val targetWord = ready?.entry?.word?.takeIf { it.isNotBlank() } ?: s.activeQuery
        val candidateId = s.lastUpsert?.id?.takeIf { it > 0L } ?: ready?.entry?.id?.takeIf { it > 0L }
        // R1: Only persist refresh on a known row when autoSave is on or user manually saved in this session.
        val refreshWordId = candidateId?.takeIf { autoSaveProvider() || s.savedManually }
        if (targetWord.isBlank()) return
        launchLookup(
            query = targetWord,
            contextSentence = ready?.entry?.contextSentence.orEmpty(),
            forceRefresh = true,
            refreshWordId = refreshWordId
        )
    }

    fun retryCurrent() {
        val s = _state.value
        if (s.sentenceMode) {
            translateWholeMessage()
            return
        }
        val q = s.activeQuery.trim()
        if (q.isEmpty()) return
        val ctx = if (s.pickableWords.isNotEmpty()) TextTokenizer.sentenceContaining(s.rawInput, q) else ""
        launchLookup(
            query = q,
            contextSentence = ctx,
            forceRefresh = false,
            refreshWordId = null
        )
    }

    fun saveManual() {
        val ready = _state.value.event as? LookupEvent.Ready ?: return
        val entry = ready.entry
        val overwrite = refreshedUnsaved
        refreshedUnsaved = false
        viewModelScope.launch {
            // S8: Overwrite DB content when user explicitly refreshed an unsaved lookup before saving.
            val res = repository.upsertWord(
                entry = entry,
                overwriteContent = overwrite,
                incrementLookup = !overwrite
            )
            val savedRow = repository.getById(res.id)
            if (savedRow != null) {
                manualSavedMeta = Triple(savedRow.id, savedRow.updatedAt, !res.wasExisting)
                if (savedRow.enrichState != WordEntry.ENRICH_DONE && lookupJob?.isActive != true) {
                    onScheduleDeferredEnrich(savedRow.id)
                }
            }
            _state.update {
                it.copy(
                    lastUpsert = res,
                    savedManually = true,
                    undone = false,
                    event = (it.event as? LookupEvent.Ready)?.copy(entry = savedRow ?: entry) ?: it.event
                )
            }
        }
    }

    fun undo() {
        val upsert = _state.value.lastUpsert ?: return
        // P0-1: Cancel active lookup job BEFORE deleting/restoring so in-flight AI never resurrects it.
        lookupJob?.cancel()
        lookupJob = null
        manualSavedMeta = null
        refreshedUnsaved = false
        _state.update {
            it.copy(
                undone = true,
                savedManually = false,
                event = (it.event as? LookupEvent.Ready)?.copy(isEnriching = false) ?: it.event
            )
        }
        viewModelScope.launch {
            if (upsert.previous != null) {
                repository.restoreWord(upsert.previous)
            } else {
                repository.deleteWord(upsert.id)
            }
        }
    }

    private fun deferUnfinished() {
        val s = _state.value
        val ready = s.event as? LookupEvent.Ready ?: return
        val id = s.lastUpsert?.id ?: return
        if (ready.isEnriching && !s.undone) {
            onScheduleDeferredEnrich(id)
        }
    }

    private fun launchLookup(
        query: String,
        contextSentence: String,
        forceRefresh: Boolean,
        refreshWordId: Long?
    ) {
        if (!forceRefresh) {
            deferUnfinished()
        }
        val before = (_state.value.event as? LookupEvent.Ready)?.takeIf { forceRefresh }
        lookupJob?.cancel()
        manualSavedMeta = null
        refreshedUnsaved = false
        val autoSave = autoSaveProvider()
        _state.update {
            if (before != null) {
                it.copy(
                    event = before.copy(
                        isEnriching = true,
                        enrichmentNote = null,
                        isConfigWarning = false
                    )
                )
            } else {
                it.copy(
                    savedManually = false,
                    undone = false,
                    lastUpsert = null,
                    event = LookupEvent.Loading(query)
                )
            }
        }
        lookupJob = viewModelScope.launch {
            pipeline.lookupAndEnrich(
                rawText = query,
                forceRefresh = forceRefresh,
                autoSave = autoSave,
                contextSentence = contextSentence,
                refreshWordId = refreshWordId
            ).collect { incoming ->
                if (_state.value.undone && incoming is LookupEvent.Ready) return@collect
                if (before != null && incoming is LookupEvent.Loading) return@collect
                if (before != null && incoming is LookupEvent.Error) {
                    _state.update {
                        it.copy(
                            event = before.copy(
                                isEnriching = false,
                                enrichmentNote = incoming.message,
                                isConfigWarning = incoming.isConfigError
                            )
                        )
                    }
                    return@collect
                }
                if (forceRefresh && refreshWordId == null && incoming is LookupEvent.Ready && !incoming.isEnriching) {
                    refreshedUnsaved = true
                }
                if (!forceRefresh && incoming is LookupEvent.Ready && !autoSave && !incoming.isEnriching) {
                    val savedMeta = manualSavedMeta
                    if (savedMeta != null && !_state.value.undone) {
                        val (rowId, expectedUpdatedAt, wasNew) = savedMeta
                        val online = incoming.source == LookupSource.AI || incoming.source == LookupSource.FREE_ONLINE
                        if (online) {
                            repository.applyEnrichment(
                                baseId = rowId,
                                expectedUpdatedAt = expectedUpdatedAt,
                                ai = incoming.entry,
                                isNewRow = wasNew,
                                preferEnrichment = incoming.source == LookupSource.AI,
                                targetEnrichState = incoming.entry.enrichState
                            )
                            if (incoming.entry.enrichState != WordEntry.ENRICH_DONE) {
                                onScheduleDelayedSweep()
                            }
                        } else if (incoming.isConfigWarning) {
                            repository.markEnrichState(rowId, WordEntry.ENRICH_FAILED)
                        } else {
                            onScheduleDeferredEnrich(rowId)
                        }
                    }
                }
                _state.update { curr ->
                    val nextUpsert = when {
                        forceRefresh -> curr.lastUpsert
                        incoming is LookupEvent.Ready && incoming.upsertResult != null -> incoming.upsertResult
                        else -> curr.lastUpsert
                    }
                    curr.copy(event = incoming, lastUpsert = nextUpsert)
                }
            }
        }
    }

    private fun cancelJobs() {
        lookupJob?.cancel()
        lookupJob = null
        sentenceJob?.cancel()
        sentenceJob = null
    }

    override fun onCleared() {
        deferUnfinished()
        cancelJobs()
        super.onCleared()
    }

    companion object {
        fun factory(
            repository: WordRepository,
            pipeline: TranslationPipeline,
            autoSaveProvider: () -> Boolean,
            onScheduleDeferredEnrich: (Long) -> Unit,
            onScheduleDelayedSweep: () -> Unit = {}
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                LookupViewModel(
                    repository,
                    pipeline,
                    autoSaveProvider,
                    onScheduleDeferredEnrich,
                    onScheduleDelayedSweep
                ) as T
        }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/popup/ProcessTextActivity.kt`
```kotlin
package com.snapword.app.ui.popup

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.domain.Speaker
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.MainActivity
import com.snapword.app.ui.components.CefrBadge
import com.snapword.app.ui.components.PillBadge
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.components.TurkishChoices
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.ui.theme.SnapWordTheme
import com.snapword.app.worker.EnrichSweepWorker
import com.snapword.app.worker.EnrichWordWorker

/**
 * Herhangi bir uygulamada kelime seçilince, paylaşıldığında veya Quick Settings Tile'a dokunulduğunda
 * açılan transparan Compose Bottom Sheet popup (v4.2).
 * - LookupViewModel ile ekran döndürme/tema değişiminde state korunur.
 * - Pano odak kontrolü onNewIntent dahil her durumda takılmadan çalışır.
 * - Uzun mesajlarda "Tümünü çevir" gerçek cümle çevirisi + öğrenmeye değer 3 kelime üretir.
 * - Alt eylem çubuğu sabit (sticky) durur; "Geri Al" asla ekran dışına kaymaz.
 */
class ProcessTextActivity : ComponentActivity() {

    private lateinit var speaker: Speaker

    private val vm: LookupViewModel by viewModels {
        val app = application as SnapWordApp
        val c = app.container
        LookupViewModel.factory(
            repository = c.repository,
            pipeline = c.translationPipeline,
            autoSaveProvider = { c.prefs.settings.value.autoSave },
            onScheduleDeferredEnrich = { id -> EnrichWordWorker.enqueue(app, id) },
            onScheduleDelayedSweep = { EnrichSweepWorker.enqueueDelayed(app) }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as SnapWordApp).container
        speaker = Speaker(this) { container.prefs.settings.value.speechRate }
        if (savedInstanceState == null || !vm.hasRequest) {
            handleIncomingIntent(intent)
        } else if (hasWindowFocus()) {
            // N6: Handle configuration change while waitingForClipboard is still true in ViewModel.
            consumeClipboard()
        }

        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle()
            val uiState by vm.state.collectAsStateWithLifecycle()
            var spokenKey by rememberSaveable { mutableStateOf("") }

            LaunchedEffect(uiState.event, settings.autoSpeak, uiState.requestSeq) {
                val ready = uiState.event as? LookupEvent.Ready ?: return@LaunchedEffect
                val key = "${uiState.requestSeq}:${uiState.activeQuery}"
                if (settings.autoSpeak && spokenKey != key) {
                    spokenKey = key
                    speaker.speak(ready.entry.word)
                }
            }

            SnapWordTheme(themeMode = settings.themeMode, updateSystemBars = false) {
                PopupSheetContent(
                    uiState = uiState,
                    autoSave = settings.autoSave,
                    onSpeak = { speaker.speak(it) },
                    onSelectWord = vm::selectWordFromMessage,
                    onSelectCandidate = vm::selectCandidate,
                    onTranslateSentence = vm::translateWholeMessage,
                    onSubmitManual = vm::submitManualQuery,
                    onRefresh = vm::refreshCurrent,
                    onRetry = vm::retryCurrent,
                    onSaveManual = vm::saveManual,
                    onUndo = vm::undo,
                    onOpenSettings = {
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(MainActivity.EXTRA_START_ROUTE, MainActivity.ROUTE_SETTINGS)
                            }
                        )
                        finish()
                    },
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
        if (hasFocus) consumeClipboard()
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == ACTION_CLIPBOARD_POPUP) {
            vm.startWaitingForClipboard()
            // P0-7 & N6: Popup already focused onNewIntent won't emit onWindowFocusChanged again
            if (hasWindowFocus()) consumeClipboard()
            return
        }
        val text = when (intent.action) {
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            else -> intent.getStringExtra(EXTRA_INITIAL_TEXT)
                ?: intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        }.trim()
        vm.startWithText(text)
    }

    private fun consumeClipboard() {
        if (!vm.state.value.waitingForClipboard) return
        vm.onClipboardResolved(ClipboardReader.readText(this))
    }

    companion object {
        const val ACTION_CLIPBOARD_POPUP = "com.snapword.app.ACTION_CLIPBOARD_POPUP"
        const val EXTRA_INITIAL_TEXT = "extra_initial_text"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopupSheetContent(
    uiState: LookupUiState,
    autoSave: Boolean,
    onSpeak: (String) -> Unit,
    onSelectWord: (String) -> Unit,
    onSelectCandidate: (String) -> Unit,
    onTranslateSentence: () -> Unit,
    onSubmitManual: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SnapTheme.colors
    var manualBoxText by remember(uiState.requestSeq) { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    val readyEvent = uiState.event as? LookupEvent.Ready
    val showStickyWordFooter = readyEvent != null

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
                    .heightIn(max = 640.dp)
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
                ) {
                    // Scrollable main content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Drag handle indicator
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(4.dp)
                                .background(colors.cardBorder, RoundedCornerShape(999.dp))
                                .align(Alignment.CenterHorizontally)
                        )

                        // Multi-word picker strip for copied WhatsApp / Instagram messages
                        if (uiState.pickableWords.isNotEmpty()) {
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
                                uiState.pickableWords.forEach { token ->
                                    FilterChip(
                                        selected = !uiState.sentenceMode && uiState.activeQuery.equals(token, ignoreCase = true),
                                        onClick = { onSelectWord(token) },
                                        label = { Text(token) }
                                    )
                                }
                                FilterChip(
                                    selected = uiState.sentenceMode,
                                    onClick = onTranslateSentence,
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Translate,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("Tümünü çevir") }
                                )
                            }
                        }

                        // Empty clipboard / inline manual quick input
                        if (uiState.waitingForClipboard) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Text("Pano kontrol ediliyor...", style = MaterialTheme.typography.bodyMedium)
                            }
                        } else if (uiState.pickableWords.isEmpty() && uiState.activeQuery.isBlank() && !uiState.sentenceMode) {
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
                                onClick = { onSubmitManual(manualBoxText) },
                                enabled = manualBoxText.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Çevir & Kaydet")
                            }
                        }

                        // Sentence translation mode (P2-2)
                        if (uiState.sentenceMode) {
                            when (val sev = uiState.sentenceEvent) {
                                null, is SentenceLookupEvent.Loading -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                                        Text("Cümle çevriliyor...", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                is SentenceLookupEvent.Error -> {
                                    Text(
                                        text = sev.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.dangerRed
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (sev.isConfigError) {
                                            TactileSecondaryButton(
                                                onClick = onOpenSettings,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text("Ayarlar")
                                            }
                                        }
                                        TactileButton(onClick = onRetry, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text("Tekrar Dene")
                                        }
                                    }
                                }
                                is SentenceLookupEvent.Ready -> {
                                    val res = sev.result
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PillBadge(
                                            text = sev.source.badge,
                                            backgroundColor = if (sev.source == LookupSource.AI) colors.violetSoftBg else colors.softAccentBg,
                                            contentColor = if (sev.source == LookupSource.AI) colors.violetAccent else MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Deftere otomatik kaydedilmez",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = res.translation,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = res.original,
                                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (res.wasTruncated) {
                                                Text(
                                                    text = "Metin uzun olduğu için ilk bölümü çevrildi.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.streakOrange
                                                )
                                            }
                                        }
                                    }
                                    if (res.keyWords.isNotEmpty()) {
                                        Text(
                                            text = "Öğrenmeye değer kelimeler (kaydetmek için dokun)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            res.keyWords.forEach { kw ->
                                                AssistChip(
                                                    onClick = { onSelectWord(kw.word) },
                                                    label = {
                                                        Text(
                                                            if (kw.turkish.isNotBlank()) "${kw.word} · ${kw.turkish}" else kw.word
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Single-word lookup state
                            when (val state = uiState.event) {
                                null -> Unit
                                is LookupEvent.Loading -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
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

                                is LookupEvent.Choices -> TurkishChoices(
                                    query = state.query,
                                    candidates = state.candidates,
                                    onPick = onSelectCandidate
                                )

                                is LookupEvent.Error -> {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.dangerRed
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (state.isConfigError) {
                                            TactileSecondaryButton(
                                                onClick = onOpenSettings,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text("Ayarlar")
                                            }
                                        }
                                        TactileButton(onClick = onRetry, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text("Tekrar Dene")
                                        }
                                    }
                                }

                                is LookupEvent.Ready -> {
                                    PopupWordDetails(
                                        entry = state.entry,
                                        source = state.source,
                                        isEnriching = state.isEnriching,
                                        enrichingWithAi = state.enrichingWithAi,
                                        enrichmentNote = state.enrichmentNote,
                                        isConfigWarning = state.isConfigWarning,
                                        showCloseIcon = uiState.pickableWords.isEmpty(),
                                        canRefresh = !uiState.undone,
                                        onSpeak = onSpeak,
                                        onRefresh = onRefresh,
                                        onOpenSettings = onOpenSettings,
                                        onDismiss = onDismiss
                                    )
                                }
                            }
                        }
                    }

                    // Sticky bottom action bar (P2-4)
                    if (showStickyWordFooter) {
                        HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.7f))
                        PopupStickyFooter(
                            autoSave = autoSave,
                            savedManually = uiState.savedManually,
                            undone = uiState.undone,
                            onSaveManual = onSaveManual,
                            onUndo = onUndo,
                            onDismiss = onDismiss
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupWordDetails(
    entry: WordEntry,
    source: LookupSource,
    isEnriching: Boolean,
    enrichingWithAi: Boolean,
    enrichmentNote: String?,
    isConfigWarning: Boolean,
    showCloseIcon: Boolean,
    canRefresh: Boolean,
    onSpeak: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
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
        if (canRefresh) {
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Yenile")
            }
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
                    text = if (enrichingWithAi) "AI ile zenginleştiriliyor..." else "Örnekler zenginleştiriliyor...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (!enrichmentNote.isNullOrBlank()) {
            Text(
                text = enrichmentNote,
                style = MaterialTheme.typography.labelSmall,
                color = if (isConfigWarning) colors.dangerRed else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isConfigWarning) {
                TextButton(onClick = onOpenSettings) {
                    Text("Ayarlar", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    Text(
        text = entry.turkish,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary
    )

    if (entry.contextSentence.isNotBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.softAccentBg.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Bağlam: \"${entry.contextSentence}\"",
                style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }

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
}

@Composable
private fun PopupStickyFooter(
    autoSave: Boolean,
    savedManually: Boolean,
    undone: Boolean,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SnapTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (autoSave || savedManually) {
            if (!undone) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.successGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Defterine kaydedildi",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.successGreen
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                    Text(if (undone) "Kapat" else "Tamam")
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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

## `app/src/test/java/com/snapword/app/SnapWordDatabaseMigrationTest.kt`
```kotlin
package com.snapword.app

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.ReviewLogEntity
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.data.local.toEntity
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SnapWordDatabaseMigrationTest {

    private val schemaDir = File("schemas/com.snapword.app.data.local.SnapWordDatabase")

    /**
     * Builds a real SQLite file from Room's exported `<version>.json` schema (`createSql`, indices,
     * FTS sync triggers, and `room_master_table` setupQueries), runs the given seed block, then
     * closes the handle so Room can migrate & validate it via generated `onValidateSchema()`.
     */
    private fun createDatabaseFromExportedSchema(
        dbName: String,
        version: Int,
        seed: (SupportSQLiteDatabase) -> Unit
    ) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val schemaFile = File(schemaDir, "$version.json")
        assertTrue("Missing exported schema file: ${schemaFile.absolutePath}", schemaFile.exists())
        val dbJson = Json.parseToJsonElement(schemaFile.readText()).jsonObject["database"]!!.jsonObject
        val entities = dbJson["entities"]!!.jsonArray
        val setupQueries = dbJson["setupQueries"]!!.jsonArray

        val config = SupportSQLiteOpenHelper.Configuration.builder(ctx)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    for (el in entities) {
                        val ent = el.jsonObject
                        val tableName = ent["tableName"]!!.jsonPrimitive.content
                        val createSql = ent["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", tableName)
                        db.execSQL(createSql)
                        ent["indices"]?.jsonArray?.forEach { idxEl ->
                            val idxSql = idxEl.jsonObject["createSql"]!!.jsonPrimitive.content
                                .replace("\${TABLE_NAME}", tableName)
                            db.execSQL(idxSql)
                        }
                        ent["contentSyncTriggers"]?.jsonArray?.forEach { trigEl ->
                            db.execSQL(trigEl.jsonPrimitive.content)
                        }
                    }
                    for (q in setupQueries) {
                        db.execSQL(q.jsonPrimitive.content)
                    }
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(config).use { helper ->
            val db = helper.writableDatabase
            seed(db)
        }
    }

    @Test
    fun migrate1To2To3PreservesDataAndFixesLearnedSrs() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration-1-to-3-${UUID.randomUUID()}.db"
        val now = System.currentTimeMillis()
        val pastDue = now - 30 * Srs.DAY_MS

        createDatabaseFromExportedSchema(dbName, 1) { db ->
            db.insert(
                "words",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("id", 1L)
                    put("word", "resilient")
                    put("word_lower", "resilient")
                    put("phonetic", "/rɪˈzɪl.jənt/")
                    put("part_of_speech", "sıfat")
                    put("turkish", "dayanıklı")
                    put("example_en", "Children are resilient.")
                    put("example_tr", "Çocuklar dayanıklıdır.")
                    put("synonyms", "")
                    put("antonyms", "")
                    put("level", "B2")
                    put("note", "benim notum")
                    put("tags", "genel")
                    put("search_norm", "resilient dayanikli benim notum genel")
                    put("learned", 1)
                    put("lookup_count", 2)
                    put("created_at", pastDue)
                    put("updated_at", pastDue)
                    put("srs_interval", 21)
                    put("srs_ease", 2.5)
                    put("srs_reps", 0)
                    put("due_at", pastDue)
                    put("last_reviewed_at", pastDue)
                    put("correct_count", 1)
                    put("wrong_count", 0)
                }
            )
            db.insert(
                "words",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("id", 2L)
                    put("word", "vivid")
                    put("word_lower", "vivid")
                    put("phonetic", "")
                    put("part_of_speech", "sıfat")
                    put("turkish", "canlı")
                    put("example_en", "")
                    put("example_tr", "")
                    put("synonyms", "")
                    put("antonyms", "")
                    put("level", "B2")
                    put("note", "")
                    put("tags", "")
                    put("search_norm", "vivid canli")
                    put("learned", 0)
                    put("lookup_count", 1)
                    put("created_at", now)
                    put("updated_at", now)
                    put("srs_interval", 0)
                    put("srs_ease", 2.5)
                    put("srs_reps", 0)
                    put("due_at", now)
                    put("last_reviewed_at", 0L)
                    put("correct_count", 0)
                    put("wrong_count", 0)
                }
            )
            db.insert(
                "reviews",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("word_id", 1L)
                    put("reviewed_at", pastDue)
                    put("correct", 1)
                    put("kind", "review")
                }
            )
        }

        // Opening via Room executes MIGRATION_1_2 -> MIGRATION_2_3 AND Room's strict onValidateSchema()!
        val migratedDb = Room.databaseBuilder(ctx, SnapWordDatabase::class.java, dbName)
            .addMigrations(SnapWordDatabase.MIGRATION_1_2, SnapWordDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val sqlDb = migratedDb.openHelper.writableDatabase
            sqlDb.query("SELECT word, srs_reps, due_at, enrich_state, suspended, context_sentence, note FROM words WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("resilient", c.getString(0))
                assertEquals(2, c.getInt(1))
                assertTrue("Overdue learned word must be pushed forward by MIGRATION_2_3", c.getLong(2) >= now)
                assertEquals("DONE", c.getString(3))
                assertEquals(0, c.getInt(4))
                assertEquals("", c.getString(5))
                assertEquals("benim notum", c.getString(6))
            }

            sqlDb.query("SELECT word_id, kind, grade, prev_interval, ease FROM reviews").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1L, c.getLong(0))
                assertEquals("review", c.getString(1))
                assertEquals("", c.getString(2))
                assertEquals(0, c.getInt(3))
                assertEquals(2.5, c.getDouble(4), 0.001)
            }
        } finally {
            migratedDb.close()
            ctx.deleteDatabase(dbName)
        }
    }

    @Test
    fun migrate2To3SpreadsOverdueLearnedWords() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration-2-to-3-${UUID.randomUUID()}.db"
        val now = System.currentTimeMillis()
        val pastDue = now - 10 * Srs.DAY_MS

        createDatabaseFromExportedSchema(dbName, 2) { db ->
            for (id in listOf(1L, 5L, 10L)) {
                db.insert(
                    "words",
                    SQLiteDatabase.CONFLICT_ABORT,
                    ContentValues().apply {
                        put("id", id)
                        put("word", "word$id")
                        put("word_lower", "word$id")
                        put("phonetic", "")
                        put("part_of_speech", "")
                        put("turkish", "anlam$id")
                        put("example_en", "")
                        put("example_tr", "")
                        put("synonyms", "")
                        put("antonyms", "")
                        put("level", "")
                        put("note", "")
                        put("tags", "")
                        put("search_norm", "word$id anlam$id")
                        put("learned", 1)
                        put("lookup_count", 1)
                        put("created_at", pastDue)
                        put("updated_at", pastDue)
                        put("srs_interval", 21)
                        put("srs_ease", 2.5)
                        put("srs_reps", 0)
                        put("due_at", pastDue)
                        put("last_reviewed_at", pastDue)
                        put("correct_count", 1)
                        put("wrong_count", 0)
                        put("enrich_state", "DONE")
                        put("suspended", 0)
                        put("context_sentence", "")
                    }
                )
            }
        }

        val migratedDb = Room.databaseBuilder(ctx, SnapWordDatabase::class.java, dbName)
            .addMigrations(SnapWordDatabase.MIGRATION_1_2, SnapWordDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val sqlDb = migratedDb.openHelper.writableDatabase
            val dues = mutableListOf<Long>()
            sqlDb.query("SELECT id, srs_reps, due_at FROM words ORDER BY id ASC").use { c ->
                while (c.moveToNext()) {
                    assertEquals(2, c.getInt(1))
                    val due = c.getLong(2)
                    assertTrue(due >= now)
                    dues.add(due)
                }
            }
            assertEquals(3, dues.size)
            assertEquals("Distinct ids modulo 14 must produce staggered due dates", 3, dues.toSet().size)
        } finally {
            migratedDb.close()
            ctx.deleteDatabase(dbName)
        }
    }

    @Test
    fun realRoomFtsUpsertRestoreAndDailyStatsSqlWork() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SnapWordDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.wordDao()
            val now = System.currentTimeMillis()
            val id = dao.insertWord(
                WordEntry(
                    word = "resilient",
                    turkish = "dayanıklı",
                    enrichState = WordEntry.ENRICH_FAILED,
                    createdAt = now - 300_000L,
                    updatedAt = now - 300_000L,
                    dueAt = now
                ).toEntity()
            )
            val recentPendingId = dao.insertWord(
                WordEntry(
                    word = "vivid",
                    turkish = "canlı",
                    enrichState = WordEntry.ENRICH_PENDING,
                    createdAt = now,
                    updatedAt = now,
                    dueAt = now
                ).toEntity()
            )
            val oldPendingId = dao.insertWord(
                WordEntry(
                    word = "anchor",
                    turkish = "çapa",
                    enrichState = WordEntry.ENRICH_PENDING,
                    createdAt = now - 240_000L,
                    updatedAt = now - 240_000L,
                    dueAt = now
                ).toEntity()
            )
            val hits = dao.observeFtsSearch("resilien*").first()
            assertEquals(1, hits.size)
            assertEquals("resilient", hits[0].word)

            val graceCutoff = now - 120_000L
            // Must skip recent PENDING ("vivid") and FAILED ("resilient")
            assertEquals(listOf(oldPendingId), dao.getPendingWordIds(graceCutoff, 10))
            // After requeueFailed(), FAILED becomes PENDING and returns oldest-first
            dao.requeueFailed()
            assertEquals(listOf(id, oldPendingId), dao.getPendingWordIds(graceCutoff, 10))
            assertTrue(dao.getPendingWordIds(Long.MAX_VALUE, 10).contains(recentPendingId))

            dao.insertReview(
                ReviewLogEntity(
                    wordId = id,
                    reviewedAt = now,
                    correct = true,
                    kind = "review",
                    grade = "GOOD",
                    prevInterval = 1,
                    ease = 2.5
                )
            )
            dao.upsertRestore(hits[0].copy(turkish = "dirençli"))
            assertEquals("dirençli", dao.getById(id)?.turkish)

            val daily = dao.observeDailyReviewStats().first()
            assertEquals(1, daily.size)
            assertEquals(1, daily[0].total)
            assertEquals(1, daily[0].correct)

            val allReviews = dao.getAllReviewsOnce()
            assertEquals(1, allReviews.size)
            assertEquals("GOOD", allReviews[0].grade)
            assertEquals(1, dao.countMatchingReview(id, now, "review"))
            assertEquals(0, dao.countMatchingReview(id, now + 1, "review"))

            // v5 session count SQL queries on real SQLite:
            // id (FAILED, has review? wait: lastReviewedAt=0, srsReps=0, learned=false -> unseen!)
            // recentPendingId (unseen), oldPendingId (unseen) -> 3 unseen, 0 seen reviews due
            assertEquals(0, dao.observeDueReviewCount(now).first())
            assertEquals(3, dao.observeUnseenCount(now).first())
            assertEquals(1, dao.observeIntroducedSince(now - 60_000L).first())
            assertEquals(0, dao.observeIntroducedSince(now + 60_000L).first())
        } finally {
            db.close()
        }
    }

    /** Stage 3: Verify turkishCandidates against the real bundled snapword_dict.db.bin asset. */
    @Test
    fun realBundledDictionaryTurkishCandidatesRankCommonWordsFirst() = runBlocking {
        val dict = OfflineDictionary(ApplicationProvider.getApplicationContext())
        dict.warmUp()

        val kalem = dict.turkishCandidates("kalem")
        assertTrue("Expected multiple candidates for 'kalem', got ${kalem.map { it.word }}", kalem.size >= 2)
        assertEquals("pen", kalem.first().word)
        assertTrue(kalem.any { it.word == "pencil" })

        val yuz = dict.turkishCandidates("yüz")
        assertTrue("Expected multiple candidates for 'yüz', got ${yuz.map { it.word }}", yuz.size >= 2)
        assertEquals("face", yuz.first().word)
        assertTrue(yuz.any { it.word == "hundred" })

        val cay = dict.turkishCandidates("çay")
        assertTrue("Expected multiple candidates for 'çay', got ${cay.map { it.word }}", cay.size >= 2)
        assertEquals("tea", cay.first().word)
        assertTrue(cay.any { it.word == "creek" })

        val cayAscii = dict.turkishCandidates("cay")
        assertTrue("Expected multiple candidates for 'cay', got ${cayAscii.map { it.word }}", cayAscii.size >= 2)
        assertEquals("tea", cayAscii.first().word)
        assertTrue(cayAscii.any { it.word == "creek" })

        val ev = dict.turkishCandidates("ev")
        assertTrue("Expected multiple candidates for 'ev', got ${ev.map { it.word }}", ev.size >= 2)
        assertEquals("home", ev.first().word)
        assertTrue(ev.any { it.word == "house" })
        assertTrue(ev.any { it.word == "dwelling" })

        val kosmak = dict.turkishCandidates("koşmak")
        assertTrue("Expected multiple candidates for 'koşmak', got ${kosmak.map { it.word }}", kosmak.size >= 2)
        assertEquals("run", kosmak.first().word)

        val guzel = dict.turkishCandidates("güzel")
        assertTrue("Expected multiple candidates for 'güzel', got ${guzel.map { it.word }}", guzel.size >= 2)
        val guzelWords = guzel.map { it.word }.toSet()
        assertTrue("Expected pretty/beautiful/nice in $guzelWords", guzelWords.containsAll(listOf("pretty", "beautiful", "nice")))

        // English lookup must NOT mark viaTurkish and stays untouched.
        val penHit = dict.lookup("pen")
        assertEquals("pen", penHit?.word)
        assertFalse(penHit!!.viaTurkish)
    }
}
```
