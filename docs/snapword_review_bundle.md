# VocaBolt (Android v5.1 & Windows PC v1.0) — Architecture & Core Source Bundle

> Bu dosya yalnızca mimari inceleme için çekirdek kaynak kodlarını içerir.
> `app/debug.keystore`, `local.properties` ve ikili sözlük verisi (`snapword_dict.db.bin`) hariç tutulmuştur.

## Included Files
- `settings.gradle.kts`
- `build.gradle.kts`
- `core/build.gradle.kts`
- `app/build.gradle.kts`
- `desktop/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/xml/backup_rules.xml`
- `app/src/main/res/xml/data_extraction_rules.xml`
- `app/proguard-rules.pro`
- `core/src/main/kotlin/com/snapword/app/design/DesignTokens.kt`
- `core/src/main/kotlin/com/snapword/app/domain/WordEntry.kt`
- `core/src/main/kotlin/com/snapword/app/domain/WordStatus.kt`
- `core/src/main/kotlin/com/snapword/app/domain/FunctionWords.kt`
- `core/src/main/kotlin/com/snapword/app/domain/Srs.kt`
- `core/src/main/kotlin/com/snapword/app/domain/SearchFold.kt`
- `core/src/main/kotlin/com/snapword/app/domain/TurkishRanker.kt`
- `core/src/main/kotlin/com/snapword/app/domain/WordFormat.kt`
- `core/src/main/kotlin/com/snapword/app/domain/JsonExt.kt`
- `core/src/main/kotlin/com/snapword/app/domain/TextTokenizer.kt`
- `core/src/main/kotlin/com/snapword/app/domain/CopiedText.kt`
- `core/src/main/kotlin/com/snapword/app/domain/SpellSuggester.kt`
- `core/src/main/kotlin/com/snapword/app/domain/BackupManager.kt`
- `core/src/main/kotlin/com/snapword/app/domain/study/StudyModels.kt`
- `core/src/main/kotlin/com/snapword/app/domain/study/SessionPlanner.kt`
- `core/src/main/kotlin/com/snapword/app/domain/study/ClozeBuilder.kt`
- `core/src/main/kotlin/com/snapword/app/domain/study/AnswerChecker.kt`
- `core/src/main/kotlin/com/snapword/app/domain/study/QuestionFactory.kt`
- `core/src/main/kotlin/com/snapword/app/data/local/DictModels.kt`
- `core/src/main/kotlin/com/snapword/app/data/local/DictionaryQueries.kt`
- `core/src/main/kotlin/com/snapword/app/data/local/WordStore.kt`
- `core/src/main/kotlin/com/snapword/app/data/repository/WordRepository.kt`
- `core/src/main/kotlin/com/snapword/app/data/repository/TranslationPipeline.kt`
- `core/src/main/kotlin/com/snapword/app/data/remote/ModelCatalog.kt`
- `core/src/main/kotlin/com/snapword/app/data/remote/HttpClientFactory.kt`
- `core/src/main/kotlin/com/snapword/app/data/remote/OkHttpExt.kt`
- `core/src/main/kotlin/com/snapword/app/data/remote/GeminiTranslator.kt`
- `core/src/main/kotlin/com/snapword/app/data/remote/FreeTranslator.kt`
- `core/src/main/kotlin/com/snapword/app/worker/EnrichExecutor.kt`
- `core/src/main/kotlin/com/snapword/app/ui/screens/DailySessionController.kt`
- `core/src/main/kotlin/com/snapword/app/ui/popup/LookupController.kt`
- `core/src/testFixtures/kotlin/com/snapword/app/data/local/WordStoreContractTest.kt`
- `core/src/test/kotlin/com/snapword/app/CopiedTextTest.kt`
- `core/src/test/kotlin/com/snapword/app/SpellSuggesterTest.kt`
- `core/src/test/kotlin/com/snapword/app/WordStatusTest.kt`
- `core/src/test/kotlin/com/snapword/app/FunctionWordsAndBulkTest.kt`
- `core/src/test/kotlin/com/snapword/app/DesignTokensTest.kt`
- `app/src/main/java/com/snapword/app/SnapWordApp.kt`
- `app/src/main/java/com/snapword/app/di/AppContainer.kt`
- `app/src/main/java/com/snapword/app/util/CrashLog.kt`
- `app/src/main/java/com/snapword/app/data/local/WordEntity.kt`
- `app/src/main/java/com/snapword/app/data/local/WordFtsEntity.kt`
- `app/src/main/java/com/snapword/app/data/local/ReviewLogEntity.kt`
- `app/src/main/java/com/snapword/app/data/local/SnapWordDatabase.kt`
- `app/src/main/java/com/snapword/app/data/local/WordDao.kt`
- `app/src/main/java/com/snapword/app/data/local/RoomWordStore.kt`
- `app/src/main/java/com/snapword/app/data/local/OfflineDictionary.kt`
- `app/src/main/java/com/snapword/app/data/local/SecretStore.kt`
- `app/src/main/java/com/snapword/app/data/local/PrefsStore.kt`
- `app/src/main/java/com/snapword/app/data/repository/AndroidTranslationPipeline.kt`
- `app/src/main/java/com/snapword/app/worker/EnrichWordWorker.kt`
- `app/src/main/java/com/snapword/app/worker/EnrichSweepWorker.kt`
- `app/src/main/java/com/snapword/app/worker/DailyReminderWorker.kt`
- `app/src/main/java/com/snapword/app/worker/AutoBackupWorker.kt`
- `app/src/main/java/com/snapword/app/widget/WordWidgetProvider.kt`
- `app/src/main/java/com/snapword/app/ui/theme/Color.kt`
- `app/src/main/java/com/snapword/app/ui/theme/Type.kt`
- `app/src/main/java/com/snapword/app/ui/theme/Theme.kt`
- `app/src/main/java/com/snapword/app/ui/components/VbComponents.kt`
- `app/src/main/java/com/snapword/app/ui/MainActivity.kt`
- `app/src/main/java/com/snapword/app/ui/screens/DailySessionViewModel.kt`
- `app/src/main/java/com/snapword/app/ui/screens/MainViewModels.kt`
- `app/src/main/java/com/snapword/app/ui/screens/StudyHomeScreen.kt`
- `app/src/main/java/com/snapword/app/ui/screens/LibraryScreen.kt`
- `app/src/main/java/com/snapword/app/ui/screens/DailySessionScreen.kt`
- `app/src/main/java/com/snapword/app/ui/screens/StatsScreen.kt`
- `app/src/main/java/com/snapword/app/ui/screens/SettingsScreen.kt`
- `app/src/main/java/com/snapword/app/ui/screens/FlashcardScreen.kt`
- `app/src/main/java/com/snapword/app/ui/screens/QuizScreen.kt`
- `app/src/main/java/com/snapword/app/ui/screens/StoryScreen.kt`
- `app/src/main/java/com/snapword/app/ui/popup/LookupViewModel.kt`
- `app/src/main/java/com/snapword/app/ui/popup/ProcessTextActivity.kt`
- `app/src/main/java/com/snapword/app/ui/popup/SnapWordTileService.kt`
- `app/src/test/java/com/snapword/app/SnapWordDatabaseMigrationTest.kt`
- `app/src/test/java/com/snapword/app/RoomWordStoreContractTest.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/Main.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/util/DesktopCrashLog.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopPaths.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/data/SqliteWordStore.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopOfflineDictionary.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopSecretStore.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopPrefsStore.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/platform/HotkeySpec.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/platform/FrameHitTest.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsFrameStyler.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsHotkeyManager.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsSelectionCapturer.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/platform/PopupPositioner.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/platform/DesktopSpeaker.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsAutostart.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/platform/SingleInstanceGuard.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/service/DesktopEnrichScheduler.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/service/DesktopBackupService.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/ui/theme/DesktopTheme.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/ui/components/VbComponents.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/ui/DesktopAppState.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/ui/MainWindow.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/ui/popup/LookupPopupWindow.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/TodayDesktopScreen.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/LibraryDesktopScreen.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/StatsDesktopScreen.kt`
- `desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/SettingsDesktopScreen.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/SqliteWordStoreContractTest.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/SqliteWordStoreTest.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/WindowsSelectionCapturerTest.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/PopupPositionerTest.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/DesktopBackupServiceTest.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/DesktopOfflineDictionaryTest.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/DesktopPrefsAndSecretStoreTest.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/DesktopEnrichSchedulerTest.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/HotkeySpecTest.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/SingleInstanceGuardTest.kt`
- `desktop/src/test/kotlin/com/vocabolt/desktop/platform/FrameHitTestTest.kt`
- `.github/workflows/desktop-windows.yml`
- `.github/workflows/main.yml`

## `settings.gradle.kts`
```gradle
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "VocaBolt"
include(":core", ":app", ":desktop")
```

## `build.gradle.kts`
```gradle
plugins {
    id("com.android.application") version "8.6.1" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.jvm") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21" apply false
    id("org.jetbrains.compose") version "1.7.3" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.27" apply false
}
```

## `core/build.gradle.kts`
```gradle
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("java-test-fixtures")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")

    testFixturesImplementation("junit:junit:4.13.2")
    testFixturesImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    testFixturesImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
```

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
        applicationId = "com.vocabolt.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 800 + runNumber
        versionName = if (runNumber > 0) "5.1.$runNumber" else "5.1"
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
    implementation(project(":core"))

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
    testImplementation(testFixtures(project(":core")))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("androidx.room:room-testing:2.6.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
```

## `desktop/build.gradle.kts`
```gradle
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.compose")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

val generatedResourcesDir = layout.buildDirectory.dir("generated-resources")

val copyBundledDictionary = tasks.register<Sync>("copyBundledDictionary") {
    from(rootProject.file("app/src/main/assets/snapword_dict.db.bin"))
    into(generatedResourcesDir.map { it.dir("dict") })
}

sourceSets {
    main {
        resources.srcDir(generatedResourcesDir)
    }
}

tasks.named("processResources") {
    dependsOn(copyBundledDictionary)
}

dependencies {
    implementation(project(":core"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.xerial:sqlite-jdbc:3.54.1.0")
    implementation("net.java.dev.jna:jna:5.19.1")
    implementation("net.java.dev.jna:jna-platform:5.19.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation(testFixtures(project(":core")))
}

compose.desktop {
    application {
        mainClass = "com.vocabolt.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "VocaBolt"
            packageVersion = project.findProperty("desktopVersion")?.toString() ?: "1.0.0"
            description = "VocaBolt - Instant Translation and Vocabulary Notebook"
            vendor = "VocaBolt"
            modules("java.sql", "java.desktop", "java.naming", "java.logging", "jdk.unsupported", "jdk.crypto.ec")

            windows {
                perUserInstall = true
                menu = true
                menuGroup = "VocaBolt"
                shortcut = true
                upgradeUuid = "c7d4e9b2-6f1a-4b83-9c52-8e4f1a2d3b70"
                iconFile.set(project.file("src/main/resources/icons/vocabolt.ico"))
            }
        }
    }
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

## `app/src/main/res/values/strings.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">VocaBolt</string>
    <string name="process_text_label">VocaBolt\'de Çevir</string>
    <string name="tile_label">VocaBolt Çevir</string>
    <string name="widget_description">Günün kelimesi ve tekrar sayısını ana ekranda gösterir.</string>
</resources>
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

## `core/src/main/kotlin/com/snapword/app/design/DesignTokens.kt`
```kotlin
package com.snapword.app.design

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Platform-bağımsız VocaBolt tasarım sabitleri (Android ve Windows Desktop ortak kaynağı).
 * Nötr kömür (koyu) / sıcak açık (açık) yüzeyler + tek vurgu rengi olarak #FFC531 sarısı kullanılır.
 */
object DesignTokens {

    data class Palette(
        val bg: Long,
        val panel: Long,
        val raised: Long,
        val line: Long,
        val text: Long,
        val dim: Long,
        val accent: Long,
        val accentHover: Long,
        val accentText: Long,
        val onAccent: Long,
        val ok: Long,
        val okSoft: Long,
        val bad: Long,
        val badSoft: Long
    )

    val Dark = Palette(
        bg = 0xFF141414L,
        panel = 0xFF1D1D1DL,
        raised = 0xFF292929L,
        line = 0xFF333333L,
        text = 0xFFF5F5F3L,
        dim = 0xFFA3A3A0L,
        accent = 0xFFFFC531L,
        accentHover = 0xFFFFD054L,
        accentText = 0xFFFFC531L,
        onAccent = 0xFF1A1400L,
        ok = 0xFF5CCB7FL,
        okSoft = 0x265CCB7FL,
        bad = 0xFFFF6B5EL,
        badSoft = 0x26FF6B5EL
    )

    val Amoled = Palette(
        bg = 0xFF000000L,
        panel = 0xFF121212L,
        raised = 0xFF1E1E1EL,
        line = 0xFF2A2A2AL,
        text = 0xFFF5F5F3L,
        dim = 0xFFA3A3A0L,
        accent = 0xFFFFC531L,
        accentHover = 0xFFFFD054L,
        accentText = 0xFFFFC531L,
        onAccent = 0xFF1A1400L,
        ok = 0xFF5CCB7FL,
        okSoft = 0x265CCB7FL,
        bad = 0xFFFF6B5EL,
        badSoft = 0x26FF6B5EL
    )

    val Light = Palette(
        bg = 0xFFFAFAF8L,
        panel = 0xFFFFFFFFL,
        raised = 0xFFEFEFECL,
        line = 0xFFDEDEDAL,
        text = 0xFF171717L,
        dim = 0xFF5F5F5BL,
        accent = 0xFFFFC531L,
        accentHover = 0xFFF0B41FL,
        accentText = 0xFF7A5600L,
        onAccent = 0xFF1A1400L,
        ok = 0xFF1E7A3EL,
        okSoft = 0x1A1E7A3EL,
        bad = 0xFFC0362CL,
        badSoft = 0x1AC0362CL
    )

    const val CONTROL_RADIUS_DP = 6
    const val PANEL_RADIUS_DP = 8
    const val DIALOG_RADIUS_DP = 10

    const val MOTION_FAST_MS = 120
    const val MOTION_NORMAL_MS = 160

    /** WCAG 2.1 göreli parlaklık ve kontrast oranı (opak ARGB renkler için). */
    fun contrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(argb: Long): Double {
        val r = channelToLinear(((argb shr 16) and 0xFFL) / 255.0)
        val g = channelToLinear(((argb shr 8) and 0xFFL) / 255.0)
        val b = channelToLinear((argb and 0xFFL) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun channelToLinear(v: Double): Double =
        if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
}
```

## `core/src/main/kotlin/com/snapword/app/domain/WordEntry.kt`
```kotlin
package com.snapword.app.domain

import java.time.LocalDate

enum class FilterMode(val label: String) {
    ALL("Tümü"),
    QUEUED("Sırada"),
    LEARNING("Öğreniliyor"),
    LEARNED("Öğrenildi"),
    PAUSED("Tekrarda yok")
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

## `core/src/main/kotlin/com/snapword/app/domain/WordStatus.kt`
```kotlin
package com.snapword.app.domain

/**
 * Kelimenin tek doğru durum kaynağı. Filtreler, sayaçlar, Bugün ekranı,
 * liste satırları ve widget aynı [WordEntry.status] kuralını kullanır.
 */
enum class WordStatus(val label: String) {
    QUEUED("Sırada"),
    LEARNING("Öğreniliyor"),
    LEARNED("Öğrenildi"),
    PAUSED("Tekrarda yok")
}

data class WordStatusCounts(
    val total: Int = 0,
    val queued: Int = 0,
    val learning: Int = 0,
    val learned: Int = 0,
    val paused: Int = 0
)

fun WordEntry.status(now: Long = System.currentTimeMillis()): WordStatus = when {
    suspended -> WordStatus.PAUSED
    learned && dueAt > now -> WordStatus.LEARNED
    dueAt <= now -> WordStatus.QUEUED
    else -> WordStatus.LEARNING
}

fun WordEntry.requeued(now: Long = System.currentTimeMillis()): WordEntry {
    if (status(now) == WordStatus.QUEUED) return this
    val fresh = lastReviewedAt == 0L
    return copy(
        suspended = false,
        learned = false,
        dueAt = now,
        srsInterval = if (fresh) 0 else (srsInterval / 2).coerceIn(1, Srs.LEARNED_THRESHOLD_DAYS / 3),
        srsReps = if (fresh) 0 else (srsReps - 1).coerceAtLeast(1),
        updatedAt = now
    )
}

fun WordEntry.markedLearned(now: Long = System.currentTimeMillis()): WordEntry {
    val interval = maxOf(srsInterval, Srs.LEARNED_THRESHOLD_DAYS)
    return copy(
        suspended = false,
        learned = true,
        srsInterval = interval,
        srsReps = maxOf(srsReps, 2),
        dueAt = now + interval * Srs.DAY_MS,
        updatedAt = now
    )
}

fun List<WordEntry>.statusCounts(now: Long = System.currentTimeMillis()): WordStatusCounts {
    var queued = 0
    var learning = 0
    var learned = 0
    var paused = 0
    for (word in this) {
        when (word.status(now)) {
            WordStatus.QUEUED -> queued++
            WordStatus.LEARNING -> learning++
            WordStatus.LEARNED -> learned++
            WordStatus.PAUSED -> paused++
        }
    }
    return WordStatusCounts(
        total = size,
        queued = queued,
        learning = learning,
        learned = learned,
        paused = paused
    )
}
```

## `core/src/main/kotlin/com/snapword/app/domain/FunctionWords.kt`
```kotlin
package com.snapword.app.domain

import java.util.Locale

/**
 * Sık geçen İngilizce işlev sözcükleri (artikeller, zamirler, edatlar, bağlaçlar, yardımcı fiiller).
 * Popup'ta çevrilir fakat defteri kirletmemek için otomatik kaydedilmez; kullanıcı isterse "Kaydet"e basar.
 */
object FunctionWords {

    private val WORDS: Set<String> = setOf(
        // Articles & determiners
        "the", "a", "an", "this", "that", "these", "those",
        "all", "any", "both", "each", "either", "neither", "every",
        "few", "many", "more", "most", "much", "other", "another",
        "some", "such", "only", "own", "same", "no", "none",
        // Pronouns
        "i", "you", "he", "she", "it", "we", "they",
        "me", "him", "her", "us", "them",
        "my", "your", "his", "its", "our", "their",
        "mine", "yours", "hers", "ours", "theirs",
        "myself", "yourself", "himself", "herself", "itself", "ourselves", "themselves",
        "who", "whom", "whose", "which", "what",
        // Auxiliaries & copula
        "be", "am", "is", "are", "was", "were", "been", "being",
        "have", "has", "had", "do", "does", "did",
        "will", "would", "shall", "should", "can", "could", "may", "might", "must",
        // Conjunctions & polarity
        "and", "or", "but", "nor", "yet", "so", "for",
        "if", "then", "else", "than", "not", "yes",
        "because", "although", "though", "since", "unless", "until", "while", "whether",
        // Prepositions & particles
        "in", "on", "at", "to", "of", "with", "by", "from", "as",
        "into", "onto", "out", "up", "down", "off", "over", "under",
        "about", "above", "after", "before", "between", "during", "through",
        "against", "around", "near", "per", "via", "within", "without",
        // Common adverbs & short function words
        "where", "when", "why", "how", "here", "there",
        "again", "further", "once", "too", "very", "just", "also", "now", "still", "even", "etc"
    )

    fun contains(word: String): Boolean = word.trim().lowercase(Locale.ROOT) in WORDS

    fun shouldSkipAutoSave(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty() || clean.contains(' ')) return false
        return clean.lowercase(Locale.ROOT) in WORDS
    }

    val count: Int get() = WORDS.size
}
```

## `core/src/main/kotlin/com/snapword/app/domain/Srs.kt`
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
        if (entry.suspended) return "Tekrarda yok"
        val diff = entry.dueAt - now
        if (diff <= 0) return "Sırada"
        if (entry.learned) return "Öğrenildi"
        val days = (diff / DAY_MS).toInt()
        return when {
            days == 0 -> "Bugün"
            days == 1 -> "Yarın"
            else -> "$days gün sonra"
        }
    }
}
```

## `core/src/main/kotlin/com/snapword/app/domain/SearchFold.kt`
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

## `core/src/main/kotlin/com/snapword/app/domain/TurkishRanker.kt`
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

## `core/src/main/kotlin/com/snapword/app/domain/WordFormat.kt`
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

## `core/src/main/kotlin/com/snapword/app/domain/JsonExt.kt`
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

## `core/src/main/kotlin/com/snapword/app/domain/TextTokenizer.kt`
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

## `core/src/main/kotlin/com/snapword/app/domain/CopiedText.kt`
```kotlin
package com.snapword.app.domain

import java.text.Normalizer
import java.util.Locale

object CopiedText {
    private val SOFT_HYPHEN = Regex("\u00AD\\s*")
    private val BROKEN_WORD = Regex("(\\p{L})[-\u2010]\\s*\\r?\\n\\s*(\\p{Ll})")
    private val BROKEN_FULL = Regex("([\\p{L}-]*\\p{L})[-\u2010]\\s*\\r?\\n\\s*(\\p{Ll}[\\p{L}-]*)")
    private val SOFT_LINE = Regex("(?<=[^\\s.!?…])[ \\t]*\\r?\\n[ \\t]*(?=[^\\s])")

    private fun normalize(raw: String): String =
        Normalizer.normalize(raw, Normalizer.Form.NFKC).replace(SOFT_HYPHEN, "")

    /** PDF'ten kopyalanan metindeki satır sonu tirelerini, yumuşak satır sonlarını ve bitişik harfleri (ﬁ, ﬂ) düzeltir. */
    fun clean(raw: String): String = normalize(raw)
        .replace(BROKEN_WORD, "$1$2")
        .replace(SOFT_LINE, " ")

    /** "wellknown" -> "well-known": yalnızca bu seçimde satır sonunda bölünen kelimeler. */
    fun hyphenAlternatives(raw: String): Map<String, String> =
        BROKEN_FULL.findAll(normalize(raw)).associate { m ->
            val (a, b) = m.destructured
            (a + b).lowercase(Locale.ROOT) to "$a-$b"
        }
}
```

## `core/src/main/kotlin/com/snapword/app/domain/SpellSuggester.kt`
```kotlin
package com.snapword.app.domain

import java.util.Locale

object SpellSuggester {
    /** Yer değiştirme, eksik, fazla veya yanlış tek harf 1 hata sayılır (Damerau-Levenshtein / OSA). */
    fun distance(a: String, b: String): Int {
        val d = Array(a.length + 1) { i ->
            IntArray(b.length + 1) { j -> if (i == 0) j else if (j == 0) i else 0 }
        }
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

    fun suggest(query: String, candidates: List<String>, limit: Int = 3): List<String> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.length < 3 || limit <= 0) return emptyList()
        val max = if (q.length >= 8) 2 else 1
        return candidates
            .asSequence()
            .map { it.lowercase(Locale.ROOT) }
            .distinct()
            .map { it to distance(q, it) }
            .filter { it.second in 1..max }
            .sortedWith(compareBy<Pair<String, Int>>({ it.second }, { it.first.length }, { it.first }))
            .take(limit)
            .map { it.first }
            .toList()
    }
}
```

## `core/src/main/kotlin/com/snapword/app/domain/BackupManager.kt`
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

## `core/src/main/kotlin/com/snapword/app/domain/study/StudyModels.kt`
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

data class SessionCounts(
    val reviews: Int = 0,
    val fresh: Int = 0,
    val totalQueued: Int = reviews + fresh
) {
    val total: Int get() = reviews + fresh
    val minutes: Int get() = maxOf(1, (total * 25 + 59) / 60)
    val remainingAfterRound: Int get() = (totalQueued - total).coerceAtLeast(0)
}

val WordEntry.isUnseen: Boolean
    get() = lastReviewedAt == 0L && srsReps == 0 && !learned
```

## `core/src/main/kotlin/com/snapword/app/domain/study/SessionPlanner.kt`
```kotlin
package com.snapword.app.domain.study

import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry

/** Günlük oturumu kurar: önce unutulmak üzere olanlar, araya az sayıda yeni kelime. */
object SessionPlanner {

    /** Günlük yeni kelime sınırı: 0 sınırsız demektir. */
    fun newLeftToday(dailyNewLimit: Int, introducedToday: Int): Int =
        if (dailyNewLimit <= 0) Int.MAX_VALUE else (dailyNewLimit - introducedToday).coerceAtLeast(0)

    /** Ana sayfa ve widget aynı sayıyı göstersin diye tek hesap burada yapılır. */
    fun counts(dueReviews: Int, unseen: Int, newLeftToday: Int, size: Int): SessionCounts {
        val newBudget = minOf(unseen, newLeftToday.coerceAtLeast(0)).coerceAtLeast(0)
        val totalQueued = dueReviews + newBudget
        val fresh = when {
            dueReviews >= size * 2 -> 0 // Birikme varken yeni kelime ekleme
            else -> minOf(newBudget, maxOf(size / 3, size - dueReviews))
        }
        return SessionCounts(
            reviews = minOf(dueReviews, size - fresh),
            fresh = fresh,
            totalQueued = totalQueued
        )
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

    /** Kullanıcının seçtiği kelimelerle özel oturum planı oluşturur. */
    fun planForSelected(words: List<WordEntry>, selectedIds: Set<Long>): List<SessionItem> {
        if (selectedIds.isEmpty()) return emptyList()
        return words
            .asSequence()
            .filter { it.id in selectedIds }
            .sortedBy { it.dueAt }
            .map { SessionItem(it, isNew = it.isUnseen) }
            .toList()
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

## `core/src/main/kotlin/com/snapword/app/domain/study/ClozeBuilder.kt`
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

## `core/src/main/kotlin/com/snapword/app/domain/study/AnswerChecker.kt`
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

## `core/src/main/kotlin/com/snapword/app/domain/study/QuestionFactory.kt`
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

## `core/src/main/kotlin/com/snapword/app/data/local/DictModels.kt`
```kotlin
package com.snapword.app.data.local

import com.snapword.app.domain.WordEntry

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
```

## `core/src/main/kotlin/com/snapword/app/data/local/DictionaryQueries.kt`
```kotlin
package com.snapword.app.data.local

import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.TurkishRanker
import java.util.Locale

interface DictionaryRow {
    fun getString(index: Int): String
}

interface DictionarySqlExecutor {
    fun <T> query(sql: String, args: Array<String> = emptyArray(), mapper: (DictionaryRow) -> T): List<T>
}

class DictionaryQueries(private val executor: DictionarySqlExecutor) {

    fun getMeta(): DictMeta {
        val map = mutableMapOf<String, String>()
        runCatching {
            executor.query("SELECT k, v FROM meta") { row ->
                row.getString(0) to row.getString(1)
            }.forEach { (k, v) -> map[k] = v }
        }
        return DictMeta(
            version = map["version"] ?: "2026.10.2",
            entryCount = map["entry_count"]?.toIntOrNull() ?: 0,
            lemmaCount = map["lemma_count"]?.toIntOrNull() ?: 0,
            trIndexCount = map["tr_index_count"]?.toIntOrNull() ?: 0,
            exampleCount = map["example_count"]?.toIntOrNull() ?: 0,
            bilingualExampleCount = map["bilingual_example_count"]?.toIntOrNull() ?: 0,
            source = map["source"] ?: "Wiktionary (Kaikki.org, CC-BY-SA 4.0) & Tatoeba (CC-BY 2.0)"
        )
    }

    fun lookup(rawQuery: String): DictHit? {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) return null
        val lower = clean.lowercase(Locale.ROOT)

        queryEntry(lower)?.let { return it }

        queryLemma(lower)?.let { base ->
            queryEntry(base)?.let { return it.copy(matchedFromLemma = lower) }
        }

        for (stem in candidateStems(lower)) {
            queryEntry(stem)?.let { return it.copy(matchedFromLemma = lower) }
        }

        val trFold = SearchFold.fold(clean)
        queryTrIndex(trFold)?.let { enKey ->
            queryEntry(enKey)?.let { return it.copy(viaTurkish = true) }
        }

        return null
    }

    /** Türkçe bir sözcüğün İngilizce karşılıkları, en olası başta.
     *  `tr_index` tablosunda `tr_fold` PRIMARY KEY olduğu için tek satır döner; bu yüzden
     *  diakritik işaretlerini `tr_index` + ham girdiden toplayıp `entries.turkish` üzerinde
     *  virgül/noktalı virgül sınırlarıyla tüm eşleşenleri tararız. */
    fun turkishCandidates(rawQuery: String, limit: Int = 6): List<DictHit> {
        val key = SearchFold.fold(rawQuery).trim()
        if (key.isEmpty()) return emptyList()
        val trHits = runCatching {
            executor.query(
                """
                SELECT e.word, e.ipa, e.pos, e.turkish, e.example_en, e.example_tr, e.synonyms, e.antonyms
                FROM tr_index t
                JOIN entries e ON t.word_lower = e.word_lower
                WHERE t.tr_fold = ?
                LIMIT 40
                """.trimIndent(),
                arrayOf(key)
            ) { row -> row.toDictHit(0) }
        }.getOrDefault(emptyList())

        val trLocale = Locale.forLanguageTag("tr-TR")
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
                executor.query(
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
                ) { row -> row.toDictHit(0) }
            }.getOrDefault(emptyList())
            entryHits.addAll(rows)
        }

        return TurkishRanker.rank(
            query = rawQuery,
            hits = trHits + entryHits,
            limit = limit,
            word = { it.word },
            turkish = { it.turkish },
            hasExample = { it.exampleEn.isNotBlank() }
        )
    }

    fun autocomplete(rawPrefix: String, limit: Int = 6): List<DictHit> {
        val clean = rawPrefix.trim()
        if (clean.length < 2) return emptyList()
        val lower = clean.lowercase(Locale.ROOT)
        val out = LinkedHashMap<String, DictHit>()

        val upper = nextPrefixBound(lower)
        if (upper != null) {
            runCatching {
                executor.query(
                    """
                    SELECT word_lower, word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms
                    FROM entries
                    WHERE word_lower >= ? AND word_lower < ?
                    ORDER BY LENGTH(word_lower) ASC, word_lower ASC
                    LIMIT ?
                    """.trimIndent(),
                    arrayOf(lower, upper, limit.toString())
                ) { row -> row.getString(0) to row.toDictHit(1) }
                    .forEach { (k, hit) -> out[k] = hit }
            }
        }

        if (out.size < 2 || clean.any { it in "çğıöşüÇĞİÖŞÜ" }) {
            val trFold = SearchFold.fold(clean)
            val trUpper = nextPrefixBound(trFold)
            if (trUpper != null) {
                runCatching {
                    executor.query(
                        """
                        SELECT e.word_lower, e.word, e.ipa, e.pos, e.turkish, e.example_en, e.example_tr, e.synonyms, e.antonyms
                        FROM tr_index t
                        JOIN entries e ON t.word_lower = e.word_lower
                        WHERE t.tr_fold >= ? AND t.tr_fold < ?
                        ORDER BY LENGTH(t.tr_fold) ASC
                        LIMIT ?
                        """.trimIndent(),
                        arrayOf(trFold, trUpper, limit.toString())
                    ) { row -> row.getString(0) to row.toDictHit(1) }
                        .forEach { (key, hit) ->
                            if (out.size < limit && !out.containsKey(key)) out[key] = hit
                        }
                }
            }
        }

        return out.values.toList()
    }

    fun spellSuggestions(rawQuery: String, limit: Int = 3): List<DictHit> {
        val clean = rawQuery.trim().lowercase(Locale.ROOT)
        if (clean.length < 3 || clean.any { it.isWhitespace() }) return emptyList()
        val first = clean.substring(0, 1)
        val upper = nextPrefixBound(first) ?: return emptyList()
        val minLen = (clean.length - 2).coerceAtLeast(2)
        val maxLen = clean.length + 2
        val candidates = runCatching {
            executor.query(
                """
                SELECT word_lower FROM entries
                WHERE word_lower >= ? AND word_lower < ?
                  AND LENGTH(word_lower) BETWEEN CAST(? AS INTEGER) AND CAST(? AS INTEGER)
                  AND INSTR(word_lower, ' ') = 0
                """.trimIndent(),
                arrayOf(first, upper, minLen.toString(), maxLen.toString())
            ) { row -> row.getString(0) }
        }.getOrDefault(emptyList())
        return com.snapword.app.domain.SpellSuggester
            .suggest(clean, candidates, limit)
            .mapNotNull { queryEntry(it) }
    }

    private fun queryEntry(wordLower: String): DictHit? =
        runCatching {
            executor.query(
                """
                SELECT word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms
                FROM entries WHERE word_lower = ? LIMIT 1
                """.trimIndent(),
                arrayOf(wordLower)
            ) { row -> row.toDictHit(0) }.firstOrNull()
        }.getOrNull()

    private fun queryLemma(formLower: String): String? =
        runCatching {
            executor.query(
                "SELECT lemma_lower FROM lemmas WHERE form_lower = ? LIMIT 1",
                arrayOf(formLower)
            ) { row -> row.getString(0) }.firstOrNull()
        }.getOrNull()

    private fun queryTrIndex(trFold: String): String? =
        runCatching {
            executor.query(
                "SELECT word_lower FROM tr_index WHERE tr_fold = ? LIMIT 1",
                arrayOf(trFold)
            ) { row -> row.getString(0) }.firstOrNull()
        }.getOrNull()

    private fun DictionaryRow.toDictHit(offset: Int): DictHit = DictHit(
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
}
```

## `core/src/main/kotlin/com/snapword/app/data/local/WordStore.kt`
```kotlin
package com.snapword.app.data.local

import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.Flow

data class ReviewRecord(
    val id: Long = 0L,
    val wordId: Long,
    val reviewedAt: Long,
    val correct: Boolean,
    val kind: String = "review",
    val grade: String = "",
    val prevInterval: Int = 0,
    val ease: Double = Srs.DEFAULT_EASE
)

data class DailyReviewStat(
    val day: String,
    val total: Int,
    val correct: Int
)

interface WordStore {
    fun observeAllWords(): Flow<List<WordEntry>>
    fun observeById(id: Long): Flow<WordEntry?>
    fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>>
    fun observeTotalCount(): Flow<Int>
    fun observeLearnedCount(): Flow<Int>
    fun observeDueCount(now: Long): Flow<Int>
    fun observeDueReviewCount(now: Long): Flow<Int>
    fun observeUnseenCount(now: Long): Flow<Int>
    fun observeIntroducedSince(since: Long): Flow<Int>
    fun observeMostLooked(): Flow<List<WordEntry>>
    fun observeHardest(): Flow<List<WordEntry>>
    fun observeNonEmptyTags(): Flow<List<String>>
    fun observeDailyReviewStats(): Flow<List<DailyReviewStat>>
    fun observeWordCreationDays(): Flow<List<String>>

    suspend fun findByWordLower(wordLower: String): WordEntry?
    suspend fun getById(id: Long): WordEntry?
    suspend fun getPendingWordIds(before: Long, limit: Int = 20): List<Long>
    suspend fun requeueFailed()
    suspend fun getAllWordsOnce(): List<WordEntry>
    suspend fun getDueWordsOnce(now: Long): List<WordEntry>
    suspend fun getDueCountOnce(now: Long): Int
    suspend fun getRandomWordExcluding(excludeId: Long): WordEntry?
    suspend fun getAnyRandomWord(): WordEntry?

    suspend fun insertWord(entry: WordEntry): Long
    suspend fun upsertRestore(entry: WordEntry): Long
    suspend fun updateWord(entry: WordEntry)
    suspend fun deleteWordById(id: Long)

    suspend fun getAllReviewsOnce(): List<ReviewRecord>
    suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int
    suspend fun insertReview(review: ReviewRecord): Long
    suspend fun deleteLatestReviewForWord(wordId: Long)

    suspend fun incrementCorrect(wordId: Long)
    suspend fun incrementWrong(wordId: Long)
    suspend fun decrementCorrect(wordId: Long)
    suspend fun decrementWrong(wordId: Long)
}
```

## `core/src/main/kotlin/com/snapword/app/data/repository/WordRepository.kt`
```kotlin
package com.snapword.app.data.repository

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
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
import com.snapword.app.domain.WordStatus
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.markedLearned
import com.snapword.app.domain.requeued
import com.snapword.app.domain.status
import com.snapword.app.domain.statusCounts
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

private data class StatsLists(
    val mostLooked: List<WordEntry>,
    val hardest: List<WordEntry>,
    val allTags: List<String>
)

private data class StatsReviews(
    val daily: List<DailyReviewStat>,
    val creationDays: List<String>
)

class WordRepository(
    private val store: WordStore,
    private val txRunner: TransactionRunner = DirectTransactionRunner,
    private val onWidgetRefresh: () -> Unit = {}
) {
    fun observeAllWords(): Flow<List<WordEntry>> = store.observeAllWords()

    fun observeById(id: Long): Flow<WordEntry?> = store.observeById(id)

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
            store.observeFtsSearch(ftsQuery)
        } else {
            store.observeAllWords()
        }

        val foldQuery = if (!useFts) SearchFold.fold(trimmed) else ""
        val foldTag = tag?.takeIf { it.isNotBlank() }?.let { SearchFold.fold(it) }

        return sourceFlow.map { list ->
            val now = System.currentTimeMillis()
            val filtered = list.filter { w ->
                val matchesQuery = useFts || trimmed.isEmpty() ||
                    SearchFold.buildSearchNorm(w.word, w.turkish, w.note, w.tags, w.synonyms)
                        .contains(foldQuery)
                val status = w.status(now)
                val matchesFilter = when (filter) {
                    FilterMode.ALL -> true
                    FilterMode.QUEUED -> status == WordStatus.QUEUED
                    FilterMode.LEARNING -> status == WordStatus.LEARNING
                    FilterMode.LEARNED -> status == WordStatus.LEARNED
                    FilterMode.PAUSED -> status == WordStatus.PAUSED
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
    fun observeStatusCounts(): Flow<WordStatusCounts> = minuteTicker()
        .flatMapLatest { now ->
            store.observeAllWords().map { words -> words.statusCounts(now) }
        }
        .flowOn(Dispatchers.Default)

    fun observePausedUnseenCount(): Flow<Int> =
        store.observeAllWords()
            .map { words -> words.count { it.suspended && it.lastReviewedAt == 0L } }
            .flowOn(Dispatchers.Default)

    fun observeDashboardStats(dailyGoal: Int): Flow<DashboardStats> {
        val countsFlow = observeStatusCounts()

        val listsFlow = combine(
            store.observeMostLooked(),
            store.observeHardest(),
            store.observeNonEmptyTags()
        ) { mostLooked, hardest, rawTags ->
            val tags = rawTags.flatMap { WordFormat.tagList(it) }
                .distinctBy { SearchFold.fold(it) }
                .sortedBy { SearchFold.fold(it) }
            StatsLists(
                mostLooked = mostLooked,
                hardest = hardest,
                allTags = tags
            )
        }

        val reviewsFlow = combine(
            store.observeDailyReviewStats(),
            store.observeWordCreationDays()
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
                due = counts.queued,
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
        store.observeIntroducedSince(startOfDay(now)).first()

    /** Ana sayfa ve widget için oturum özeti (`dailyNewLimit == 0` sınırsız). */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSessionCounts(size: Int, dailyNewLimit: Int): Flow<SessionCounts> =
        minuteTicker().flatMapLatest { now ->
            combine(
                store.observeDueReviewCount(now),
                store.observeUnseenCount(now),
                store.observeIntroducedSince(startOfDay(now))
            ) { due, unseen, introduced ->
                val newLeft = SessionPlanner.newLeftToday(dailyNewLimit, introduced)
                SessionPlanner.counts(due, unseen, newLeft, size)
            }
        }

    private fun minuteTicker(): Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000L)
        }
    }

    private fun startOfDay(now: Long): Long {
        val zone = ZoneId.systemDefault()
        return Instant.ofEpochMilli(now).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
    }

    suspend fun findByWord(word: String): WordEntry? =
        store.findByWordLower(SearchFold.normalizeKey(word))

    suspend fun getById(id: Long): WordEntry? = store.getById(id)

    suspend fun getPendingWordIds(before: Long, limit: Int = 20): List<Long> =
        store.getPendingWordIds(before, limit)

    suspend fun requeueFailed() = withContext(Dispatchers.IO) {
        txRunner.run { store.requeueFailed() }
    }

    suspend fun getAllWordsOnce(): List<WordEntry> =
        store.getAllWordsOnce()

    suspend fun getDueWordsOnce(now: Long = System.currentTimeMillis()): List<WordEntry> =
        store.getDueWordsOnce(now)

    suspend fun getRandomWord(excludeId: Long = -1L): WordEntry? =
        (if (excludeId > 0) store.getRandomWordExcluding(excludeId) else null)
            ?: store.getAnyRandomWord()

    suspend fun upsertWord(
        entry: WordEntry,
        overwriteContent: Boolean = false,
        incrementLookup: Boolean = true
    ): UpsertResult = withContext(Dispatchers.IO) {
        val result = txRunner.run {
            val now = System.currentTimeMillis()
            val existing = store.findByWordLower(SearchFold.normalizeKey(entry.word))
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
                store.updateWord(finalEntry)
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
                val id = store.insertWord(fresh)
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
            val row = store.getById(baseId) ?: return@run null
            val nextState = if (row.enrichState == WordEntry.ENRICH_DONE) {
                WordEntry.ENRICH_DONE
            } else {
                targetEnrichState
            }
            if (SearchFold.normalizeKey(ai.word) != SearchFold.normalizeKey(row.word)) {
                if (row.enrichState != nextState) {
                    store.updateWord(row.copy(enrichState = nextState))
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
            store.updateWord(merged)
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
            val row = store.getById(wordId) ?: return@run null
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
            store.updateWord(merged)
            merged
        }
        if (updated != null) requestWidgetRefresh()
        updated
    }

    suspend fun insertManualIfAbsent(entry: WordEntry): Boolean = withContext(Dispatchers.IO) {
        val inserted = txRunner.run {
            val key = SearchFold.normalizeKey(entry.word)
            if (store.findByWordLower(key) != null) return@run false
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
            store.insertWord(fresh)
            true
        }
        if (inserted) requestWidgetRefresh()
        inserted
    }

    suspend fun markEnrichState(id: Long, state: String) = withContext(Dispatchers.IO) {
        txRunner.run {
            val row = store.getById(id) ?: return@run
            if (row.enrichState != state) {
                store.updateWord(row.copy(enrichState = state))
            }
        }
    }

    suspend fun registerLookup(id: Long): UpsertResult? = withContext(Dispatchers.IO) {
        val result = txRunner.run {
            val existing = store.getById(id) ?: return@run null
            val updated = registerLookupOn(existing, System.currentTimeMillis())
            store.updateWord(updated)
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
            val other = store.findByWordLower(SearchFold.normalizeKey(entry.word))
            if (other != null && other.id != entry.id) return@run false
            val current = store.getById(entry.id) ?: return@run false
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
            store.updateWord(merged)
            true
        }
        if (ok) requestWidgetRefresh()
        ok
    }

    suspend fun setLearned(id: Long, learned: Boolean) = withContext(Dispatchers.IO) {
        val changed = txRunner.run {
            val e = store.getById(id) ?: return@run false
            val now = System.currentTimeMillis()
            val updated = if (learned) e.markedLearned(now) else e.requeued(now)
            store.updateWord(updated)
            true
        }
        if (changed) requestWidgetRefresh()
    }

    suspend fun setSuspended(id: Long, suspended: Boolean) = withContext(Dispatchers.IO) {
        val changed = txRunner.run {
            val e = store.getById(id) ?: return@run false
            store.updateWord(e.copy(suspended = suspended, updatedAt = System.currentTimeMillis()))
            true
        }
        if (changed) requestWidgetRefresh()
    }

    suspend fun requeueWords(ids: Collection<Long>): List<WordEntry> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val snapshots = txRunner.run {
            val now = System.currentTimeMillis()
            val prev = ArrayList<WordEntry>(ids.size)
            for (id in ids.distinct()) {
                val e = store.getById(id) ?: continue
                prev.add(e)
                store.updateWord(e.requeued(now))
            }
            prev
        }
        if (snapshots.isNotEmpty()) requestWidgetRefresh()
        snapshots
    }

    suspend fun markWordsLearned(ids: Collection<Long>): List<WordEntry> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val snapshots = txRunner.run {
            val now = System.currentTimeMillis()
            val prev = ArrayList<WordEntry>(ids.size)
            for (id in ids.distinct()) {
                val e = store.getById(id) ?: continue
                prev.add(e)
                store.updateWord(e.markedLearned(now))
            }
            prev
        }
        if (snapshots.isNotEmpty()) requestWidgetRefresh()
        snapshots
    }

    suspend fun pauseWords(ids: Collection<Long>): List<WordEntry> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val snapshots = txRunner.run {
            val now = System.currentTimeMillis()
            val prev = ArrayList<WordEntry>(ids.size)
            for (id in ids.distinct()) {
                val e = store.getById(id) ?: continue
                prev.add(e)
                store.updateWord(e.copy(suspended = true, updatedAt = now))
            }
            prev
        }
        if (snapshots.isNotEmpty()) requestWidgetRefresh()
        snapshots
    }

    suspend fun requeuePausedUnseen(): List<WordEntry> = withContext(Dispatchers.IO) {
        val snapshots = txRunner.run {
            val now = System.currentTimeMillis()
            val targets = store.getAllWordsOnce().filter { it.suspended && it.lastReviewedAt == 0L }
            for (e in targets) {
                store.updateWord(e.requeued(now))
            }
            targets
        }
        if (snapshots.isNotEmpty()) requestWidgetRefresh()
        snapshots
    }

    suspend fun addTagToWords(ids: Collection<Long>, tag: String): List<Pair<Long, String>> = withContext(Dispatchers.IO) {
        val cleanTag = tag.trim()
        if (ids.isEmpty() || cleanTag.isEmpty()) return@withContext emptyList()
        val snapshots = txRunner.run {
            val now = System.currentTimeMillis()
            val prev = ArrayList<Pair<Long, String>>(ids.size)
            for (id in ids.distinct()) {
                val e = store.getById(id) ?: continue
                val mergedTags = WordFormat.mergeTags(e.tags, cleanTag)
                if (mergedTags != e.tags) {
                    prev.add(e.id to e.tags)
                    store.updateWord(e.copy(tags = mergedTags, updatedAt = now))
                }
            }
            prev
        }
        if (snapshots.isNotEmpty()) requestWidgetRefresh()
        snapshots
    }

    suspend fun deleteWords(ids: Collection<Long>): List<WordEntry> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val deleted = txRunner.run {
            val prev = ArrayList<WordEntry>(ids.size)
            for (id in ids.distinct()) {
                val e = store.getById(id) ?: continue
                prev.add(e)
                store.deleteWordById(id)
            }
            prev
        }
        if (deleted.isNotEmpty()) requestWidgetRefresh()
        deleted
    }

    /** Yalnızca SRS/tekrar/durum alanlarını geri yükler; aradaki metin/not/zenginleştirme ve yeni tekrarları ezmez. */
    suspend fun restoreReviewStates(snapshots: List<WordEntry>): Int = withContext(Dispatchers.IO) {
        if (snapshots.isEmpty()) return@withContext 0
        val restored = txRunner.run {
            var count = 0
            for (prev in snapshots) {
                val row = store.getById(prev.id) ?: continue
                if (row.lastReviewedAt != prev.lastReviewedAt) continue
                store.updateWord(
                    row.copy(
                        suspended = prev.suspended,
                        learned = prev.learned,
                        srsInterval = prev.srsInterval,
                        srsEase = prev.srsEase,
                        srsReps = prev.srsReps,
                        dueAt = prev.dueAt,
                        lastReviewedAt = prev.lastReviewedAt,
                        updatedAt = prev.updatedAt
                    )
                )
                count++
            }
            count
        }
        if (restored > 0) requestWidgetRefresh()
        restored
    }

    suspend fun restoreTags(snapshots: List<Pair<Long, String>>): Int = withContext(Dispatchers.IO) {
        if (snapshots.isEmpty()) return@withContext 0
        val restored = txRunner.run {
            var count = 0
            for ((id, prevTags) in snapshots) {
                val row = store.getById(id) ?: continue
                store.updateWord(row.copy(tags = prevTags))
                count++
            }
            count
        }
        if (restored > 0) requestWidgetRefresh()
        restored
    }

    suspend fun restoreDeletedWords(snapshots: List<WordEntry>): Int = withContext(Dispatchers.IO) {
        if (snapshots.isEmpty()) return@withContext 0
        val restored = txRunner.run {
            var count = 0
            for (prev in snapshots) {
                if (store.findByWordLower(SearchFold.normalizeKey(prev.word)) != null) continue
                store.upsertRestore(prev)
                count++
            }
            count
        }
        if (restored > 0) requestWidgetRefresh()
        restored
    }

    fun observeAllWordIds(): Flow<Set<Long>> =
        store.observeAllWords().map { list -> list.mapTo(HashSet()) { it.id } }

    suspend fun applyReview(entry: WordEntry, grade: Srs.Grade): WordEntry = withContext(Dispatchers.IO) {
        val updated = txRunner.run {
            val now = System.currentTimeMillis()
            // Kelime bu arada silindiyse sahipsiz inceleme kaydı oluşturma
            val current = store.getById(entry.id) ?: return@run entry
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
            store.updateWord(next)
            store.insertReview(
                ReviewRecord(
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
            val row = store.getById(previous.id) ?: return@run
            store.updateWord(
                row.copy(
                    learned = previous.learned,
                    srsInterval = previous.srsInterval,
                    srsEase = previous.srsEase,
                    srsReps = previous.srsReps,
                    dueAt = previous.dueAt,
                    lastReviewedAt = previous.lastReviewedAt,
                    correctCount = previous.correctCount,
                    wrongCount = previous.wrongCount
                )
            )
            store.deleteLatestReviewForWord(previous.id)
        }
        requestWidgetRefresh()
    }

    suspend fun logAnswer(wordId: Long, correct: Boolean, kind: String) = withContext(Dispatchers.IO) {
        txRunner.run {
            if (store.getById(wordId) == null) return@run
            if (correct) store.incrementCorrect(wordId) else store.incrementWrong(wordId)
            store.insertReview(
                ReviewRecord(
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
            if (wasCorrect) store.decrementCorrect(wordId) else store.decrementWrong(wordId)
            store.deleteLatestReviewForWord(wordId)
        }
    }

    suspend fun deleteWord(id: Long) = withContext(Dispatchers.IO) {
        txRunner.run {
            store.deleteWordById(id)
        }
        requestWidgetRefresh()
    }

    suspend fun restoreWord(entry: WordEntry) = withContext(Dispatchers.IO) {
        txRunner.run {
            store.upsertRestore(entry)
        }
        requestWidgetRefresh()
    }

    suspend fun importWords(entries: List<WordEntry>): ImportStats = withContext(Dispatchers.IO) {
        var added = 0
        var updated = 0
        var skipped = 0
        val now = System.currentTimeMillis()
        val existingByKey = store.getAllWordsOnce()
            .associateByTo(HashMap()) { SearchFold.normalizeKey(it.word) }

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
                        )
                        val id = store.insertWord(freshEntity)
                        existingByKey[key] = freshEntity.copy(id = id)
                        added++
                    } else {
                        val existing = existingEntity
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
                        val mergedEntity = merged
                        store.updateWord(mergedEntity)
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
        val wordById = store.getAllWordsOnce().associate { it.id to it.word }
        store.getAllReviewsOnce().mapNotNull { r ->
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

        val idByKey = store.getAllWordsOnce().associate { SearchFold.normalizeKey(it.word) to it.id }
        val seen = HashSet<Triple<Long, Long, String>>()
        var reviewsAdded = 0

        for (chunk in backup.reviews.chunked(200)) {
            txRunner.run {
                for (rev in chunk) {
                    val wordId = idByKey[SearchFold.normalizeKey(rev.word)] ?: continue
                    if (rev.reviewedAt <= 0L) continue
                    val kind = rev.kind.ifBlank { "review" }
                    if (!seen.add(Triple(wordId, rev.reviewedAt, kind))) continue
                    if (store.countMatchingReview(wordId, rev.reviewedAt, kind) > 0) continue
                    val ease = rev.ease.takeIf { !it.isNaN() && it >= 1.3 } ?: Srs.DEFAULT_EASE
                    store.insertReview(
                        ReviewRecord(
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

## `core/src/main/kotlin/com/snapword/app/data/repository/TranslationPipeline.kt`
```kotlin
package com.snapword.app.data.repository

import com.snapword.app.data.local.DictHit
import com.snapword.app.data.remote.FreeTranslator
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.SentenceTranslation
import com.snapword.app.data.remote.suspendRunCatching
import com.snapword.app.domain.FunctionWords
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
        val enrichingWithAi: Boolean = false,
        val skippedAutoSave: Boolean = false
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
    private val turkishCandidates: suspend (String) -> List<DictHit> = { emptyList() },
    private val spellSuggestions: suspend (String) -> List<DictHit> = { emptyList() },
    private val onRateLimited: () -> Unit = {}
) {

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
        val skipAutoSave = autoSave && baselineEntry == null && FunctionWords.shouldSkipAutoSave(clean)
        val effectiveAutoSave = autoSave && !skipAutoSave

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
                if (effectiveAutoSave) {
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
                        enrichingWithAi = useAi,
                        skippedAutoSave = skipAutoSave
                    )
                )
                if (!willEnrich) return@flow
            } else if (!onlineAllowed) {
                if (!clean.contains(' ')) {
                    val suggestions = spellSuggestions(clean)
                    if (suggestions.isNotEmpty()) {
                        emit(LookupEvent.Choices(clean, suggestions))
                        return@flow
                    }
                }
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
                effectiveAutoSave && initialUpsert != null && baselineEntry != null -> {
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
                effectiveAutoSave -> {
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

            if (targetEnrichState == WordEntry.ENRICH_PENDING && (effectiveAutoSave || refreshWordId != null)) {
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
                    enrichmentNote = note,
                    skippedAutoSave = skipAutoSave
                )
            )
        } else {
            val tx = outcome.error as? LookupException
            if (tx?.isRateLimit == true) {
                onRateLimited()
            }
            if (baselineEntry != null) {
                if (tx?.isConfigError == true) {
                    if (effectiveAutoSave && initialUpsert != null) {
                        repository.markEnrichState(initialUpsert.id, WordEntry.ENRICH_FAILED)
                    }
                    emit(
                        LookupEvent.Ready(
                            entry = baselineEntry,
                            source = baselineSource,
                            isEnriching = false,
                            upsertResult = initialUpsert,
                            enrichmentNote = "API anahtarı geçersiz — Ayarlar'dan düzelt",
                            isConfigWarning = true,
                            skippedAutoSave = skipAutoSave
                        )
                    )
                } else {
                    if (effectiveAutoSave && initialUpsert != null) {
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
                            enrichmentNote = note,
                            skippedAutoSave = skipAutoSave
                        )
                    )
                }
            } else {
                if (!clean.contains(' ') && tx?.isConfigError != true) {
                    val suggestions = spellSuggestions(clean)
                    if (suggestions.isNotEmpty()) {
                        emit(LookupEvent.Choices(clean, suggestions))
                        return@flow
                    }
                }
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
        if (tx?.isRateLimit == true) {
            onRateLimited()
        }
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

## `core/src/main/kotlin/com/snapword/app/data/remote/ModelCatalog.kt`
```kotlin
package com.snapword.app.data.remote

object ModelCatalog {
    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
    val SUGGESTED_MODELS = listOf("gemini-3.5-flash-lite", "gemini-3.6-flash", "gemma-4-31b-it")
    val FALLBACK_MODELS = listOf("gemini-3.5-flash-lite", "gemma-4-31b-it", "gemini-3.6-flash")

    val DEPRECATED_MODELS = setOf(
        "gemini-2.5-flash",
        "gemini-2.5-pro",
        "gemini-2.5-flash-lite",
        "gemini-2.0-flash",
        "gemini-2.0-flash-lite",
        "gemini-3.5-flash"
    )
}
```

## `core/src/main/kotlin/com/snapword/app/data/remote/HttpClientFactory.kt`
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

## `core/src/main/kotlin/com/snapword/app/data/remote/OkHttpExt.kt`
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

## `core/src/main/kotlin/com/snapword/app/data/remote/GeminiTranslator.kt`
```kotlin
package com.snapword.app.data.remote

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
            .ifEmpty { ModelCatalog.DEFAULT_MODEL }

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
        val allModels = (listOf(preferredModel) + ModelCatalog.FALLBACK_MODELS).distinct()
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

## `core/src/main/kotlin/com/snapword/app/data/remote/FreeTranslator.kt`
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
                val message = if (resp.code == 429) {
                    "Ücretsiz çeviri şu an yoğun. Biraz sonra tekrar dene veya Ayarlar'dan Gemini anahtarı ekle."
                } else {
                    "Ücretsiz çeviri sunucusu hata döndü (HTTP ${resp.code})."
                }
                throw LookupException(
                    message,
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

## `core/src/main/kotlin/com/snapword/app/worker/EnrichExecutor.kt`
```kotlin
package com.snapword.app.worker

import com.snapword.app.data.remote.FreeTranslator
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.suspendRunCatching
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

enum class EnrichStepOutcome {
    DONE,
    PARTIAL_PENDING_RETRY,
    RETRYABLE_ERROR,
    RATE_LIMITED,
    CONFIG_ERROR,
    WORD_ERROR
}

enum class SweepOutcome {
    DONE,
    RETRY,
    RATE_LIMITED,
    STOP
}

object EnrichExecutor {
    private const val AI_TIMEOUT_MS = 8_000L
    private const val FREE_FALLBACK_TIMEOUT_MS = 4_000L
    private const val FREE_ONLY_TIMEOUT_MS = 10_000L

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
            if (tx?.isRateLimit == true || freeTx?.isRateLimit == true) {
                return EnrichStepOutcome.RATE_LIMITED
            }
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
            if (freeTx?.isRateLimit == true) {
                return EnrichStepOutcome.RATE_LIMITED
            }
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
                        delay(delayBetweenMs)
                    }
                }
                EnrichStepOutcome.WORD_ERROR -> Unit
                EnrichStepOutcome.CONFIG_ERROR -> return SweepOutcome.STOP
                EnrichStepOutcome.RATE_LIMITED -> return SweepOutcome.RATE_LIMITED
                EnrichStepOutcome.PARTIAL_PENDING_RETRY,
                EnrichStepOutcome.RETRYABLE_ERROR -> return SweepOutcome.RETRY
            }
        }
        return SweepOutcome.DONE
    }
}
```

## `core/src/main/kotlin/com/snapword/app/ui/screens/DailySessionController.kt`
```kotlin
package com.snapword.app.ui.screens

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
import kotlinx.coroutines.CoroutineScope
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
    val dailyNewLimit: Int = 0,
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
    val struggled: List<WordEntry> = emptyList(),
    val customSelection: Boolean = false
)

class DailySessionController(
    private val scope: CoroutineScope,
    private val repository: WordRepository,
    private val config: () -> SessionConfig,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
    autoStart: Boolean = true
) {

    private val _state = MutableStateFlow(DailySessionUiState())
    val state: StateFlow<DailySessionUiState> = _state.asStateFlow()

    private val queue = ArrayDeque<SessionItem>()
    private var factory = QuestionFactory(emptyList())
    private var current: SessionItem? = null
    private var alreadyKnown = false
    private var job: Job? = null

    init {
        if (autoStart) start()
    }

    fun start() = begin(customSelection = false) { words, cfg ->
        val now = clock()
        val newLeft = SessionPlanner.newLeftToday(cfg.dailyNewLimit, repository.countIntroducedToday(now))
        SessionPlanner.plan(words, now, newLeft, cfg.size)
    }

    fun startSelected(ids: Set<Long>) {
        if (ids.isEmpty()) return
        begin(customSelection = true) { _, _ ->
            repository.requeueWords(ids)
            val refreshed = repository.getAllWordsOnce()
            SessionPlanner.planForSelected(refreshed, ids)
        }
    }

    private fun begin(
        customSelection: Boolean,
        buildPlan: suspend (List<WordEntry>, SessionConfig) -> List<SessionItem>
    ) {
        job?.cancel()
        job = scope.launch {
            _state.value = DailySessionUiState(
                questionSeq = _state.value.questionSeq,
                customSelection = customSelection
            )
            guarded {
                val cfg = config()
                val words = repository.getAllWordsOnce()
                val items = buildPlan(words, cfg)
                val latestWords = if (customSelection) repository.getAllWordsOnce() else words
                factory = QuestionFactory(latestWords, cfg.typingEnabled, random)
                queue.clear()
                queue.addAll(items)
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
        job = scope.launch {
            guarded {
                val updated = withContext(NonCancellable) { repository.applyReview(item.entry, grade) }
                record(item, updated, grade)
                showNext()
            }
        }
    }

    suspend fun flushPendingReview() {
        if (_state.value.verdict != null && job?.isActive != true) {
            next()
        }
        job?.join()
    }

    suspend fun flushPendingReviewDirect() {
        val activeJob = job
        if (activeJob?.isActive == true) {
            activeJob.join()
            return
        }
        val s = _state.value
        val verdict = s.verdict ?: return
        val item = current ?: return
        val grade = SessionPlanner.gradeFor(verdict, s.hintShown, alreadyKnown)
        guarded {
            val updated = withContext(NonCancellable) { repository.applyReview(item.entry, grade) }
            record(item, updated, grade)
            showNext()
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
        private const val MAX_FAILURES = 3
        private const val REQUEUE_GAP = 3
    }
}
```

## `core/src/main/kotlin/com/snapword/app/ui/popup/LookupController.kt`
```kotlin
package com.snapword.app.ui.popup

import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.TextTokenizer
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.CoroutineScope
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
    val clipboardNote: String? = null,
    val event: LookupEvent? = null,
    val sentenceEvent: SentenceLookupEvent? = null,
    val lastUpsert: UpsertResult? = null,
    val savedManually: Boolean = false,
    val undone: Boolean = false,
    val requestSeq: Int = 0
)

class LookupController(
    private val scope: CoroutineScope,
    private val repository: WordRepository,
    private val pipeline: TranslationPipeline,
    private val autoSaveProvider: () -> Boolean,
    private val onScheduleDeferredEnrich: (Long) -> Unit = {},
    private val onScheduleDelayedSweep: () -> Unit = {}
) {

    private val _state = MutableStateFlow(LookupUiState())
    val state: StateFlow<LookupUiState> = _state.asStateFlow()

    var hasRequest: Boolean = false
        private set

    private var lookupJob: Job? = null
    private var sentenceJob: Job? = null
    private var manualSavedMeta: Triple<Long, Long, Boolean>? = null
    private var refreshedUnsaved: Boolean = false

    fun openManualSearch(note: String? = null) {
        deferUnfinished()
        hasRequest = true
        cancelJobs()
        manualSavedMeta = null
        refreshedUnsaved = false
        _state.update {
            LookupUiState(
                clipboardNote = note,
                requestSeq = it.requestSeq + 1
            )
        }
    }

    fun startWithText(rawText: String) {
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
                clipboardNote = null,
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
        _state.update { it.copy(activeQuery = word) }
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
        sentenceJob = scope.launch {
            pipeline.translateSentence(raw).collect { ev ->
                _state.update { it.copy(sentenceEvent = ev) }
            }
        }
    }

    fun refreshCurrent() {
        val s = _state.value
        if (s.undone) return
        if (s.sentenceMode) {
            translateWholeMessage()
            return
        }
        val ready = s.event as? LookupEvent.Ready
        val targetWord = ready?.entry?.word?.takeIf { it.isNotBlank() } ?: s.activeQuery
        val candidateId = s.lastUpsert?.id?.takeIf { it > 0L } ?: ready?.entry?.id?.takeIf { it > 0L }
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
        scope.launch {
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
        scope.launch {
            if (upsert.previous != null) {
                repository.restoreWord(upsert.previous)
            } else {
                repository.deleteWord(upsert.id)
            }
        }
    }

    fun dispose() {
        deferUnfinished()
        cancelJobs()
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
        lookupJob = scope.launch {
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
                if (!forceRefresh && incoming is LookupEvent.Ready && (!autoSave || incoming.skippedAutoSave) && !incoming.isEnriching) {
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
}
```

## `core/src/testFixtures/kotlin/com/snapword/app/data/local/WordStoreContractTest.kt`
```kotlin
package com.snapword.app.data.local

import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

abstract class WordStoreContractTest {

    protected lateinit var store: WordStore

    protected abstract fun createStore(): WordStore
    protected open fun closeStore(store: WordStore) = Unit

    @Before
    fun setUpContract() {
        store = createStore()
    }

    @After
    fun tearDownContract() {
        closeStore(store)
    }

    @Test
    fun crudAndWordLowerNormalizationMatch() = runBlocking {
        val now = 1_700_000_000_000L
        val id = store.insertWord(
            WordEntry(
                word = "  Resilient  ",
                turkish = "  dayanıklı, esnek  ",
                phonetic = "/rɪˈzɪl.jənt/",
                partOfSpeech = "sıfat",
                level = "B2",
                tags = "Kitap, B2",
                note = "Önemli kelime",
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        assertTrue(id > 0L)

        val byId = store.getById(id)
        assertNotNull(byId)
        assertEquals("Resilient", byId!!.word)
        assertEquals("dayanıklı, esnek", byId.turkish)

        val byLower = store.findByWordLower(SearchFold.normalizeKey("resilient"))
        assertNotNull(byLower)
        assertEquals(id, byLower!!.id)

        store.updateWord(byId.copy(turkish = "dirençli", learned = true, srsInterval = 21, srsReps = 2))
        val updated = store.getById(id)!!
        assertEquals("dirençli", updated.turkish)
        assertTrue(updated.learned)
        assertEquals(1, store.observeLearnedCount().first())
        assertEquals(1, store.observeTotalCount().first())

        store.deleteWordById(id)
        assertNull(store.getById(id))
        assertEquals(0, store.observeTotalCount().first())
    }

    @Test
    fun fts4SearchAndTriggersStayInSyncOnInsertUpdateDelete() = runBlocking {
        val now = 1_700_000_000_000L
        val id = store.insertWord(
            WordEntry(
                word = "ephemeral",
                turkish = "geçici, kısa ömürlü",
                note = "Şiirsel kullanım",
                tags = "Edebiyat",
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        // Prefix English match
        assertEquals(listOf(id), store.observeFtsSearch("ephem*").first().map { it.id })
        // Turkish folded match
        assertEquals(listOf(id), store.observeFtsSearch("gecici*").first().map { it.id })
        // Update replaces FTS index entry
        val cur = store.getById(id)!!
        store.updateWord(cur.copy(turkish = "kalıcı olmayan"))
        assertTrue(store.observeFtsSearch("gecici*").first().isEmpty())
        assertEquals(listOf(id), store.observeFtsSearch("kalici*").first().map { it.id })
        // Delete clears FTS index entry
        store.deleteWordById(id)
        assertTrue(store.observeFtsSearch("ephem*").first().isEmpty())
        assertTrue(store.observeFtsSearch("kalici*").first().isEmpty())
    }

    @Test
    fun dueUnseenIntroducedPendingAndRequeueWorkIdentically() = runBlocking {
        val now = 1_700_000_000_000L
        val failedId = store.insertWord(
            WordEntry(
                word = "resilient",
                turkish = "dayanıklı",
                enrichState = WordEntry.ENRICH_FAILED,
                createdAt = now - 300_000L,
                updatedAt = now - 300_000L,
                dueAt = now
            )
        )
        val recentPendingId = store.insertWord(
            WordEntry(
                word = "vivid",
                turkish = "canlı",
                enrichState = WordEntry.ENRICH_PENDING,
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        val oldPendingId = store.insertWord(
            WordEntry(
                word = "anchor",
                turkish = "çapa",
                enrichState = WordEntry.ENRICH_PENDING,
                createdAt = now - 240_000L,
                updatedAt = now - 240_000L,
                dueAt = now
            )
        )
        val reviewedDueId = store.insertWord(
            WordEntry(
                word = "calm",
                turkish = "sakin",
                srsReps = 1,
                srsInterval = 1,
                lastReviewedAt = now - Srs.DAY_MS,
                createdAt = now - Srs.DAY_MS,
                updatedAt = now - Srs.DAY_MS,
                dueAt = now - 1_000L
            )
        )
        store.insertWord(
            WordEntry(
                word = "suspendedword",
                turkish = "askıda",
                suspended = true,
                createdAt = now,
                updatedAt = now,
                dueAt = now - 1_000L
            )
        )

        val graceCutoff = now - 120_000L
        assertEquals(listOf(oldPendingId), store.getPendingWordIds(graceCutoff, 10))
        store.requeueFailed()
        assertEquals(listOf(failedId, oldPendingId), store.getPendingWordIds(graceCutoff, 10))
        assertTrue(store.getPendingWordIds(Long.MAX_VALUE, 10).contains(recentPendingId))

        assertEquals(4, store.observeDueCount(now).first())
        assertEquals(4, store.getDueCountOnce(now))
        assertEquals(4, store.getDueWordsOnce(now).size)
        assertEquals(1, store.observeDueReviewCount(now).first())
        assertEquals(3, store.observeUnseenCount(now).first())

        store.insertReview(
            ReviewRecord(
                wordId = reviewedDueId,
                reviewedAt = now,
                correct = true,
                kind = "review",
                grade = "GOOD",
                prevInterval = 1,
                ease = 2.5
            )
        )
        assertEquals(1, store.observeIntroducedSince(now - 60_000L).first())
        assertEquals(0, store.observeIntroducedSince(now + 60_000L).first())
        assertEquals(1, store.countMatchingReview(reviewedDueId, now, "review"))
        assertEquals(0, store.countMatchingReview(reviewedDueId, now + 1, "review"))

        val daily = store.observeDailyReviewStats().first()
        assertEquals(1, daily.size)
        assertEquals(1, daily[0].total)
        assertEquals(1, daily[0].correct)
    }

    @Test
    fun upsertRestoreCountersAndLatestReviewDeleteWork() = runBlocking {
        val now = 1_700_000_000_000L
        val id = store.insertWord(
            WordEntry(
                word = "vivid",
                turkish = "canlı",
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        store.upsertRestore(
            WordEntry(
                id = id,
                word = "vivid",
                turkish = "çok canlı",
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        assertEquals("çok canlı", store.getById(id)?.turkish)

        // Delete then restore with explicit id
        val snapshot = store.getById(id)!!
        store.deleteWordById(id)
        assertNull(store.getById(id))
        store.upsertRestore(snapshot)
        assertEquals("çok canlı", store.getById(id)?.turkish)

        // Correct / wrong counters clamp at 0
        store.incrementCorrect(id)
        store.incrementCorrect(id)
        store.decrementCorrect(id)
        assertEquals(1, store.getById(id)?.correctCount)
        store.decrementCorrect(id)
        store.decrementCorrect(id)
        assertEquals(0, store.getById(id)?.correctCount)

        store.incrementWrong(id)
        assertEquals(1, store.getById(id)?.wrongCount)
        store.decrementWrong(id)
        store.decrementWrong(id)
        assertEquals(0, store.getById(id)?.wrongCount)

        // Delete latest review
        store.insertReview(ReviewRecord(wordId = id, reviewedAt = now, correct = true, grade = "GOOD"))
        store.insertReview(ReviewRecord(wordId = id, reviewedAt = now + 1000, correct = false, grade = "AGAIN"))
        assertEquals(2, store.getAllReviewsOnce().size)
        store.deleteLatestReviewForWord(id)
        val remaining = store.getAllReviewsOnce()
        assertEquals(1, remaining.size)
        assertEquals("GOOD", remaining.single().grade)
    }

    @Test
    fun listsTagsRandomAndBackupRoundTripAreIdempotent() = runBlocking {
        val now = 1_700_000_000_000L
        val repo = WordRepository(store)
        val w1 = store.insertWord(
            WordEntry(
                word = "anchor",
                turkish = "çapa",
                tags = "work, daily",
                lookupCount = 5,
                wrongCount = 3,
                createdAt = now,
                updatedAt = now,
                dueAt = now
            )
        )
        val w2 = store.insertWord(
            WordEntry(
                word = "beacon",
                turkish = "fener",
                tags = "travel",
                lookupCount = 2,
                wrongCount = 1,
                createdAt = now,
                updatedAt = now + 1,
                dueAt = now
            )
        )
        store.insertReview(ReviewRecord(wordId = w1, reviewedAt = now - 10_000, correct = true, grade = "GOOD"))
        store.insertReview(ReviewRecord(wordId = w2, reviewedAt = now, correct = false, grade = "AGAIN"))

        assertEquals(w1, store.observeMostLooked().first().first().id)
        assertEquals(w1, store.observeHardest().first().first().id)
        assertEquals(2, store.observeNonEmptyTags().first().size)
        assertEquals(w2, store.getRandomWordExcluding(w1)?.id)
        assertNotNull(store.getAnyRandomWord())
        assertTrue(store.observeWordCreationDays().first().isNotEmpty())

        val json = BackupManager.exportJson(repo.getAllWordsOnce(), repo.getBackupReviewsOnce(), now)
        val parsed = BackupManager.parseBackup(json, now)
        val firstImport = repo.importBackup(parsed)
        assertEquals(0, firstImport.added)
        assertEquals(0, firstImport.reviewsAdded)
        assertEquals(2, store.getAllWordsOnce().size)
        assertEquals(2, store.getAllReviewsOnce().size)

        // Importing into a fresh store restores words & reviews cleanly, repeating doesn't duplicate
        val secondStore = createStore()
        try {
            val secondRepo = WordRepository(secondStore)
            val imported = secondRepo.importBackup(parsed)
            assertEquals(2, imported.added)
            assertEquals(2, imported.reviewsAdded)
            val reimport = secondRepo.importBackup(parsed)
            assertEquals(0, reimport.added)
            assertEquals(0, reimport.reviewsAdded)
            assertEquals(2, secondStore.getAllWordsOnce().size)
            assertEquals(2, secondStore.getAllReviewsOnce().size)
        } finally {
            closeStore(secondStore)
        }
    }
}
```

## `core/src/test/kotlin/com/snapword/app/CopiedTextTest.kt`
```kotlin
package com.snapword.app

import com.snapword.app.domain.CopiedText
import com.snapword.app.domain.TextTokenizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CopiedTextTest {

    @Test
    fun cleanFixesPdfLineBreakHyphensSoftLinesAndLigatures() {
        assertEquals("resilient", CopiedText.clean("resil-\nient"))
        assertEquals("resilient", CopiedText.clean("resil-\r\nient"))
        assertEquals("resilient", CopiedText.clean("resil\u2010\nient"))
        assertEquals("efficient", CopiedText.clean("e\uFB03cient"))
        assertEquals("fluent", CopiedText.clean("\uFB02uent"))
        assertEquals("softword", CopiedText.clean("soft\u00AD word"))
        assertEquals("well-known", CopiedText.clean("well-known"))
        assertEquals("Pages 10- 12", CopiedText.clean("Pages 10-\n12"))
        assertEquals("Smith- Jones", CopiedText.clean("Smith-\nJones"))
    }

    @Test
    fun hyphenAlternativesMapsOnlyBrokenWordsInSelection() {
        assertEquals("wellknown", CopiedText.clean("well-\nknown"))
        val alts = CopiedText.hyphenAlternatives("This is a well-\nknown fact.")
        assertEquals(mapOf("wellknown" to "well-known"), alts)
        assertNull(alts["otherword"])
        assertTrue(CopiedText.hyphenAlternatives("well-known").isEmpty())
        assertTrue(CopiedText.hyphenAlternatives("Pages 10-\n12").isEmpty())
    }

    @Test
    fun softLineJoinPreservesFullPdfSentenceAndParagraphBreaks() {
        val pdfText = """
            Although the experiment was carefully designed, the results were
            inconclusive because the sample
            size was small.

            Next paragraph starts here.
        """.trimIndent()
        val cleaned = CopiedText.clean(pdfText)
        assertTrue(cleaned.contains("\n\nNext paragraph starts here."))
        assertEquals(
            "Although the experiment was carefully designed, the results were inconclusive because the sample size was small.",
            TextTokenizer.sentenceContaining(cleaned, "inconclusive")
        )
    }
}
```

## `core/src/test/kotlin/com/snapword/app/SpellSuggesterTest.kt`
```kotlin
package com.snapword.app

import com.snapword.app.domain.SpellSuggester
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellSuggesterTest {

    @Test
    fun suggestsCloseMatchesForTyposAndRespectsDistanceBounds() {
        assertEquals(1, SpellSuggester.distance("quailty", "quality"))
        assertEquals(1, SpellSuggester.distance("recieve", "receive"))
        assertEquals(
            listOf("quality"),
            SpellSuggester.suggest("quailty", listOf("quality", "quantity", "quick", "quailty"))
        )
        assertEquals(
            listOf("receive", "relieve"),
            SpellSuggester.suggest("recieve", listOf("receive", "recipe", "relieve"))
        )
        assertEquals(
            listOf("environment"),
            SpellSuggester.suggest("enviroment", listOf("environment", "environmental", "enjoyment"))
        )
        // Words under 8 chars allow only distance 1
        assertTrue(SpellSuggester.suggest("qulaty", listOf("quality")).isEmpty())
        // Short queries (<3) return no suggestions
        assertTrue(SpellSuggester.suggest("ab", listOf("ac", "ad")).isEmpty())
    }
}
```

## `core/src/test/kotlin/com/snapword/app/WordStatusTest.kt`
```kotlin
package com.snapword.app

import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatus
import com.snapword.app.domain.markedLearned
import com.snapword.app.domain.requeued
import com.snapword.app.domain.status
import com.snapword.app.domain.statusCounts
import com.snapword.app.domain.study.SessionPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordStatusTest {
    private val now = 1_800_000_000_000L

    @Test fun statusFollowsSingleSourceOfTruthRule() {
        val paused = WordEntry(id = 1, word = "a", turkish = "a", suspended = true, learned = true, dueAt = now - 10)
        val learned = WordEntry(id = 2, word = "b", turkish = "b", learned = true, dueAt = now + Srs.DAY_MS)
        val learnedButDue = WordEntry(id = 3, word = "c", turkish = "c", learned = true, dueAt = now - 1)
        val queued = WordEntry(id = 4, word = "d", turkish = "d", dueAt = now)
        val learning = WordEntry(id = 5, word = "e", turkish = "e", learned = false, dueAt = now + Srs.DAY_MS)

        assertEquals(WordStatus.PAUSED, paused.status(now))
        assertEquals(WordStatus.LEARNED, learned.status(now))
        assertEquals(WordStatus.QUEUED, learnedButDue.status(now))
        assertEquals(WordStatus.QUEUED, queued.status(now))
        assertEquals(WordStatus.LEARNING, learning.status(now))

        val counts = listOf(paused, learned, learnedButDue, queued, learning).statusCounts(now)
        assertEquals(5, counts.total)
        assertEquals(2, counts.queued)
        assertEquals(1, counts.learning)
        assertEquals(1, counts.learned)
        assertEquals(1, counts.paused)
        assertEquals(counts.total, counts.queued + counts.learning + counts.learned + counts.paused)
    }

    @Test fun requeuedAndMarkedLearnedTransitionsWork() {
        val paused = WordEntry(id = 1, word = "resilient", turkish = "dayanıklı", suspended = true, learned = true, dueAt = now + 10_000L)
        val rq = paused.requeued(now)
        assertFalse(rq.suspended)
        assertFalse(rq.learned)
        assertEquals(now, rq.dueAt)
        assertEquals(WordStatus.QUEUED, rq.status(now))

        val ml = rq.markedLearned(now)
        assertFalse(ml.suspended)
        assertTrue(ml.learned)
        assertTrue(ml.srsInterval >= Srs.LEARNED_THRESHOLD_DAYS)
        assertEquals(WordStatus.LEARNED, ml.status(now))
    }

    @Test fun requeuedPreventsInstantReturnToLearnedAndIsIdempotent() {
        // 1. Hiç çalışılmamış, elle "Öğrendim" denmiş kelime -> 1 gün
        val manualLearned = WordEntry(
            id = 1,
            word = "vivid",
            turkish = "canlı",
            lastReviewedAt = 0L,
            dueAt = now
        ).markedLearned(now)
        val rqManual = manualLearned.requeued(now)
        val goodManual = Srs.schedule(rqManual, Srs.Grade.GOOD, now)
        assertEquals(1, goodManual.interval)
        assertFalse(goodManual.learned)

        // 2. Aralığı 40 gün olan çalışılmış kelime -> 7 gün -> bir GOOD sonrası 18 gün
        val interval40 = WordEntry(
            id = 2,
            word = "anchor",
            turkish = "çapa",
            learned = true,
            srsInterval = 40,
            srsReps = 4,
            srsEase = 2.5,
            lastReviewedAt = now - 40 * Srs.DAY_MS,
            dueAt = now + 5 * Srs.DAY_MS
        )
        val rq40 = interval40.requeued(now)
        assertEquals(7, rq40.srsInterval)
        assertEquals(3, rq40.srsReps)
        val good40 = Srs.schedule(rq40, Srs.Grade.GOOD, now)
        assertEquals(18, good40.interval)
        assertFalse(good40.learned)

        // 3. Aralığı 6 gün olan çalışılmış kelime -> 3 gün -> bir GOOD sonrası 4 gün
        val interval6 = WordEntry(
            id = 3,
            word = "subtle",
            turkish = "ince",
            learned = false,
            srsInterval = 6,
            srsReps = 2,
            srsEase = 2.5,
            lastReviewedAt = now - 6 * Srs.DAY_MS,
            dueAt = now + 2 * Srs.DAY_MS
        )
        val rq6 = interval6.requeued(now)
        assertEquals(3, rq6.srsInterval)
        assertEquals(1, rq6.srsReps)
        val good6 = Srs.schedule(rq6, Srs.Grade.GOOD, now)
        assertEquals(4, good6.interval)
        assertFalse(good6.learned)

        // İki kez "Sıraya al" ilerlemeyi ikinci kez azaltmaz
        assertEquals(rq40, rq40.requeued(now))
        assertEquals(rq6, rq6.requeued(now))
    }

    @Test fun dailyNewLimitZeroMeansUnlimitedAndTotalQueuedReported() {
        assertEquals(Int.MAX_VALUE, SessionPlanner.newLeftToday(dailyNewLimit = 0, introducedToday = 99))
        assertEquals(2, SessionPlanner.newLeftToday(dailyNewLimit = 5, introducedToday = 3))
        assertEquals(0, SessionPlanner.newLeftToday(dailyNewLimit = 5, introducedToday = 8))

        val unlimited = SessionPlanner.counts(dueReviews = 4, unseen = 10, newLeftToday = SessionPlanner.newLeftToday(0, 5), size = 12)
        assertEquals(14, unlimited.totalQueued)
        assertEquals(12, unlimited.total)
        assertEquals(2, unlimited.remainingAfterRound)
        assertTrue(unlimited.minutes >= 1)
    }

    @Test fun dueLabelMatchesStatusTerminology() {
        val paused = WordEntry(word = "a", turkish = "a", suspended = true, dueAt = now)
        val queued = WordEntry(word = "b", turkish = "b", dueAt = now - 5)
        val learned = WordEntry(word = "c", turkish = "c", learned = true, dueAt = now + Srs.DAY_MS * 10)
        assertEquals("Tekrarda yok", Srs.dueLabel(paused, now))
        assertEquals("Sırada", Srs.dueLabel(queued, now))
        assertEquals("Öğrenildi", Srs.dueLabel(learned, now))
    }
}
```

## `core/src/test/kotlin/com/snapword/app/FunctionWordsAndBulkTest.kt`
```kotlin
package com.snapword.app

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.FunctionWords
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.screens.DailySessionController
import com.snapword.app.ui.screens.SessionConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FunctionWordsAndBulkTest {

    @Test fun functionWordsDetectedCorrectly() {
        assertTrue(FunctionWords.count >= 100)
        listOf("the", "THE", "of", "or", "and", "in", "to", "with", "is", "that").forEach {
            assertTrue("Expected function word: $it", FunctionWords.shouldSkipAutoSave(it))
        }
        listOf("resilient", "run", "give up", "quality", "in order to").forEach {
            assertFalse("Expected non-function query: $it", FunctionWords.shouldSkipAutoSave(it))
        }
    }

    @Test fun unseenFunctionWordSkipsAutoSaveButSavedOneStaysSaved() = runBlocking {
        val store = FakeWordStore()
        val repo = WordRepository(store)
        val pipeline = TranslationPipeline(
            repository = repo,
            offlineLookup = { q -> DictHit(word = q, turkish = "tanımlık", pos = "art") },
            apiKeyProvider = { "" },
            modelProvider = { "gemini-2.5-flash" },
            onlineEnrichmentEnabled = { false }
        )

        val events1 = pipeline.lookupAndEnrich("the", autoSave = true).toList()
        val ready1 = events1.filterIsInstance<LookupEvent.Ready>().last()
        assertTrue(ready1.skippedAutoSave)
        assertNull(ready1.upsertResult)
        assertNull(repo.findByWord("the"))

        // If user manually saves it later, subsequent lookups return SAVED normally.
        repo.upsertWord(ready1.entry)
        val events2 = pipeline.lookupAndEnrich("the", autoSave = true).toList()
        val ready2 = events2.filterIsInstance<LookupEvent.Ready>().last()
        assertEquals(LookupSource.SAVED, ready2.source)
        assertFalse(ready2.skippedAutoSave)
    }

    @Test fun bulkOperationsAndUndoPreserveConcurrentTextEdits() = runBlocking {
        val store = FakeWordStore()
        val repo = WordRepository(store)
        val id1 = store.insertWord(WordEntry(word = "vivid", turkish = "canlı", note = "eski not", dueAt = 100L))
        val id2 = store.insertWord(WordEntry(word = "sturdy", turkish = "sağlam", suspended = true, lastReviewedAt = 0L))

        val prevLearned = repo.markWordsLearned(listOf(id1))
        assertTrue(repo.getById(id1)!!.learned)

        // Simulate concurrent text edit before undo
        val edited = repo.getById(id1)!!.copy(note = "yeni not", turkish = "çok canlı")
        repo.updateWordContent(edited)

        repo.restoreReviewStates(prevLearned)
        val restored = repo.getById(id1)!!
        assertFalse(restored.learned)
        assertEquals("yeni not", restored.note)
        assertEquals("çok canlı", restored.turkish)

        val prevPaused = repo.requeuePausedUnseen()
        assertEquals(listOf(id2), prevPaused.map { it.id })
        assertFalse(repo.getById(id2)!!.suspended)

        val prevTags = repo.addTagToWords(listOf(id1, id2), "B2")
        assertEquals(2, prevTags.size)
        repo.restoreTags(prevTags)
        assertEquals("", repo.getById(id1)!!.tags)

        val deleted = repo.deleteWords(listOf(id2))
        assertEquals(1, deleted.size)
        assertNull(repo.getById(id2))
        assertEquals(1, repo.restoreDeletedWords(deleted))
        assertNotNull(repo.getById(id2))

        // Restore review state skips a word reviewed in the meantime
        val prevReviewed = repo.requeueWords(listOf(id1))
        val afterReq = repo.getById(id1)!!
        store.updateWord(afterReq.copy(lastReviewedAt = afterReq.lastReviewedAt + 5_000L, srsInterval = 3, learned = false))
        assertEquals(0, repo.restoreReviewStates(prevReviewed))
        assertEquals(3, repo.getById(id1)!!.srsInterval)

        // Restore deleted skips a word that was re-added in the meantime without throwing
        val id3 = store.insertWord(WordEntry(word = "candid", turkish = "açık sözlü", dueAt = 100L))
        val deletedTwo = repo.deleteWords(listOf(id2, id3))
        store.insertWord(WordEntry(word = "sturdy", turkish = "yeniden eklendi", dueAt = 200L))
        assertEquals(1, repo.restoreDeletedWords(deletedTwo))
        assertNotNull(repo.getById(id3))
        assertEquals("yeniden eklendi", repo.findByWord("sturdy")?.turkish)
    }

    @Test fun dailySessionControllerStartSelectedRequeuesAndRunsOnlySelected() = runBlocking {
        val store = FakeWordStore()
        val repo = WordRepository(store)
        val id1 = store.insertWord(WordEntry(word = "alpha", turkish = "alfa", suspended = true, dueAt = Long.MAX_VALUE))
        store.insertWord(WordEntry(word = "beta", turkish = "beta", dueAt = 100L))
        store.insertWord(WordEntry(word = "gamma", turkish = "gama", dueAt = 100L))
        store.insertWord(WordEntry(word = "delta", turkish = "delta", dueAt = 100L))

        val controller = DailySessionController(
            scope = this,
            repository = repo,
            config = { SessionConfig(size = 12, dailyNewLimit = 0, typingEnabled = false) },
            autoStart = false
        )
        controller.startSelected(setOf(id1))
        val settled = kotlinx.coroutines.withTimeout(5_000L) {
            controller.state.first { !it.loading }
        }

        assertTrue(settled.customSelection)
        assertEquals(1, settled.planned)
        assertEquals("alpha", settled.question?.entry?.word)
        assertFalse(repo.getById(id1)!!.suspended)
    }

    private class FakeWordStore : WordStore {
        private val items = MutableStateFlow<List<WordEntry>>(emptyList())
        private val reviews = mutableListOf<ReviewRecord>()
        private var nextId = 1L

        override fun observeAllWords(): Flow<List<WordEntry>> = items
        override fun observeById(id: Long): Flow<WordEntry?> = items.map { list -> list.firstOrNull { it.id == id } }
        override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = items
        override fun observeTotalCount(): Flow<Int> = items.map { it.size }
        override fun observeLearnedCount(): Flow<Int> = items.map { list -> list.count { it.learned } }
        override fun observeDueCount(now: Long): Flow<Int> = items.map { list -> list.count { !it.suspended && it.dueAt <= now } }
        override fun observeDueReviewCount(now: Long): Flow<Int> = items.map { list -> list.count { !it.suspended && it.dueAt <= now && it.lastReviewedAt > 0L } }
        override fun observeUnseenCount(now: Long): Flow<Int> = items.map { list -> list.count { !it.suspended && it.dueAt <= now && it.lastReviewedAt == 0L } }
        override fun observeIntroducedSince(since: Long): Flow<Int> = MutableStateFlow(0)
        override fun observeMostLooked(): Flow<List<WordEntry>> = items
        override fun observeHardest(): Flow<List<WordEntry>> = items
        override fun observeNonEmptyTags(): Flow<List<String>> = items.map { list -> list.map { it.tags }.filter { it.isNotBlank() } }
        override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> = MutableStateFlow(emptyList())
        override fun observeWordCreationDays(): Flow<List<String>> = MutableStateFlow(emptyList())
        override suspend fun findByWordLower(wordLower: String): WordEntry? = items.value.firstOrNull { it.word.lowercase() == wordLower }
        override suspend fun getById(id: Long): WordEntry? = items.value.firstOrNull { it.id == id }
        override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = emptyList()
        override suspend fun requeueFailed() = Unit
        override suspend fun getAllWordsOnce(): List<WordEntry> = items.value
        override suspend fun getDueWordsOnce(now: Long): List<WordEntry> = items.value.filter { !it.suspended && it.dueAt <= now }
        override suspend fun getDueCountOnce(now: Long): Int = items.value.count { !it.suspended && it.dueAt <= now }
        override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = items.value.firstOrNull { it.id != excludeId }
        override suspend fun getAnyRandomWord(): WordEntry? = items.value.firstOrNull()
        override suspend fun insertWord(entry: WordEntry): Long {
            val id = nextId++
            items.value = items.value + entry.copy(id = id)
            return id
        }
        override suspend fun upsertRestore(entry: WordEntry): Long {
            val id = if (entry.id > 0L) entry.id else nextId++
            items.value = items.value.filterNot { it.id == id } + entry.copy(id = id)
            return id
        }
        override suspend fun updateWord(entry: WordEntry) {
            items.value = items.value.map { if (it.id == entry.id) entry else it }
        }
        override suspend fun deleteWordById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }
        override suspend fun getAllReviewsOnce(): List<ReviewRecord> = reviews.toList()
        override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = 0
        override suspend fun insertReview(review: ReviewRecord): Long {
            reviews.add(review)
            return reviews.size.toLong()
        }
        override suspend fun deleteLatestReviewForWord(wordId: Long) = Unit
        override suspend fun incrementCorrect(wordId: Long) = Unit
        override suspend fun incrementWrong(wordId: Long) = Unit
        override suspend fun decrementCorrect(wordId: Long) = Unit
        override suspend fun decrementWrong(wordId: Long) = Unit
    }
}
```

## `core/src/test/kotlin/com/snapword/app/DesignTokensTest.kt`
```kotlin
package com.snapword.app

import com.snapword.app.design.DesignTokens
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignTokensTest {

    private fun checkPalette(name: String, p: DesignTokens.Palette) {
        val pairs = listOf(
            "text/bg" to (p.text to p.bg),
            "text/panel" to (p.text to p.panel),
            "dim/bg" to (p.dim to p.bg),
            "dim/panel" to (p.dim to p.panel),
            "onAccent/accent" to (p.onAccent to p.accent),
            "accentText/bg" to (p.accentText to p.bg),
            "accentText/panel" to (p.accentText to p.panel),
            "ok/bg" to (p.ok to p.bg),
            "bad/bg" to (p.bad to p.bg)
        )
        for ((label, pair) in pairs) {
            val ratio = DesignTokens.contrastRatio(pair.first, pair.second)
            assertTrue("$name $label contrast ratio $ratio < 4.5", ratio >= 4.5)
        }
    }

    @Test fun darkPaletteMeetsWcagAa() = checkPalette("Dark", DesignTokens.Dark)
    @Test fun amoledPaletteMeetsWcagAa() = checkPalette("Amoled", DesignTokens.Amoled)
    @Test fun lightPaletteMeetsWcagAa() = checkPalette("Light", DesignTokens.Light)
}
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
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.local.SecretStore
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.data.repository.TransactionRunner
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.data.repository.createTranslationPipeline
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
            store = RoomWordStore(database.wordDao()),
            txRunner = object : TransactionRunner {
                override suspend fun <T> run(block: suspend () -> T): T =
                    database.withTransaction { block() }
            },
            onWidgetRefresh = { WordWidgetProvider.requestUpdate(appContext) }
        )
    }
    val translationPipeline: TranslationPipeline by lazy {
        createTranslationPipeline(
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
                val header = "VocaBolt ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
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

## `app/src/main/java/com/snapword/app/data/local/RoomWordStore.kt`
```kotlin
package com.snapword.app.data.local

import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomWordStore(private val dao: WordDao) : WordStore {

    override fun observeAllWords(): Flow<List<WordEntry>> =
        dao.observeAllWords().map { list -> list.map { it.toDomain() } }

    override fun observeById(id: Long): Flow<WordEntry?> =
        dao.observeById(id).map { it?.toDomain() }

    override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> =
        dao.observeFtsSearch(ftsQuery).map { list -> list.map { it.toDomain() } }

    override fun observeTotalCount(): Flow<Int> = dao.observeTotalCount()

    override fun observeLearnedCount(): Flow<Int> = dao.observeLearnedCount()

    override fun observeDueCount(now: Long): Flow<Int> = dao.observeDueCount(now)

    override fun observeDueReviewCount(now: Long): Flow<Int> = dao.observeDueReviewCount(now)

    override fun observeUnseenCount(now: Long): Flow<Int> = dao.observeUnseenCount(now)

    override fun observeIntroducedSince(since: Long): Flow<Int> = dao.observeIntroducedSince(since)

    override fun observeMostLooked(): Flow<List<WordEntry>> =
        dao.observeMostLooked().map { list -> list.map { it.toDomain() } }

    override fun observeHardest(): Flow<List<WordEntry>> =
        dao.observeHardest().map { list -> list.map { it.toDomain() } }

    override fun observeNonEmptyTags(): Flow<List<String>> = dao.observeNonEmptyTags()

    override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> =
        dao.observeDailyReviewStats().map { list ->
            list.map { DailyReviewStat(day = it.day, total = it.total, correct = it.correct) }
        }

    override fun observeWordCreationDays(): Flow<List<String>> = dao.observeWordCreationDays()

    override suspend fun findByWordLower(wordLower: String): WordEntry? =
        dao.findByWordLower(wordLower)?.toDomain()

    override suspend fun getById(id: Long): WordEntry? = dao.getById(id)?.toDomain()

    override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> =
        dao.getPendingWordIds(before, limit)

    override suspend fun requeueFailed() = dao.requeueFailed()

    override suspend fun getAllWordsOnce(): List<WordEntry> =
        dao.getAllWordsOnce().map { it.toDomain() }

    override suspend fun getDueWordsOnce(now: Long): List<WordEntry> =
        dao.getDueWordsOnce(now).map { it.toDomain() }

    override suspend fun getDueCountOnce(now: Long): Int = dao.getDueCountOnce(now)

    override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? =
        dao.getRandomWordExcluding(excludeId)?.toDomain()

    override suspend fun getAnyRandomWord(): WordEntry? = dao.getAnyRandomWord()?.toDomain()

    override suspend fun insertWord(entry: WordEntry): Long = dao.insertWord(entry.toEntity())

    override suspend fun upsertRestore(entry: WordEntry): Long = dao.upsertRestore(entry.toEntity())

    override suspend fun updateWord(entry: WordEntry) = dao.updateWord(entry.toEntity())

    override suspend fun deleteWordById(id: Long) = dao.deleteWordById(id)

    override suspend fun getAllReviewsOnce(): List<ReviewRecord> =
        dao.getAllReviewsOnce().map { r ->
            ReviewRecord(
                id = r.id,
                wordId = r.wordId,
                reviewedAt = r.reviewedAt,
                correct = r.correct,
                kind = r.kind,
                grade = r.grade,
                prevInterval = r.prevInterval,
                ease = r.ease
            )
        }

    override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int =
        dao.countMatchingReview(wordId, reviewedAt, kind)

    override suspend fun insertReview(review: ReviewRecord): Long =
        dao.insertReview(
            ReviewLogEntity(
                id = review.id,
                wordId = review.wordId,
                reviewedAt = review.reviewedAt,
                correct = review.correct,
                kind = review.kind,
                grade = review.grade,
                prevInterval = review.prevInterval,
                ease = review.ease
            )
        )

    override suspend fun deleteLatestReviewForWord(wordId: Long) = dao.deleteLatestReviewForWord(wordId)

    override suspend fun incrementCorrect(wordId: Long) = dao.incrementCorrect(wordId)

    override suspend fun incrementWrong(wordId: Long) = dao.incrementWrong(wordId)

    override suspend fun decrementCorrect(wordId: Long) = dao.decrementCorrect(wordId)

    override suspend fun decrementWrong(wordId: Long) = dao.decrementWrong(wordId)
}
```

## `app/src/main/java/com/snapword/app/data/local/OfflineDictionary.kt`
```kotlin
package com.snapword.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.util.zip.GZIPInputStream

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
    private var queries: DictionaryQueries? = null

    @Volatile
    private var lastError: String? = null

    suspend fun warmUp() {
        withContext(Dispatchers.IO) { ensureQueries() }
    }

    suspend fun getMeta(): DictMeta = withContext(Dispatchers.IO) {
        val q = ensureQueries()
            ?: return@withContext DictMeta(error = lastError ?: "Sözlük dosyası açılamadı.")
        q.getMeta()
    }

    suspend fun lookup(rawQuery: String): DictHit? = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext null
        q.lookup(rawQuery)
    }

    suspend fun turkishCandidates(rawQuery: String, limit: Int = 6): List<DictHit> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.turkishCandidates(rawQuery, limit)
    }

    suspend fun autocomplete(rawPrefix: String, limit: Int = 6): List<DictHit> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.autocomplete(rawPrefix, limit)
    }

    suspend fun spellSuggestions(rawQuery: String, limit: Int = 3): List<DictHit> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.spellSuggestions(rawQuery, limit)
    }

    private suspend fun ensureQueries(): DictionaryQueries? {
        val existingDb = db
        val existingQueries = queries
        if (existingDb != null && existingDb.isOpen && existingQueries != null) return existingQueries

        return openMutex.withLock {
            val lockedDb = db
            val lockedQueries = queries
            if (lockedDb != null && lockedDb.isOpen && lockedQueries != null) return@withLock lockedQueries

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
                val opened = SQLiteDatabase.openDatabase(
                    targetFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
                )
                val executor = object : DictionarySqlExecutor {
                    override fun <T> query(
                        sql: String,
                        args: Array<String>,
                        mapper: (DictionaryRow) -> T
                    ): List<T> = opened.rawQuery(sql, if (args.isEmpty()) null else args).use { c ->
                        val row = object : DictionaryRow {
                            override fun getString(index: Int): String = c.getString(index).orEmpty()
                        }
                        buildList {
                            while (c.moveToNext()) add(mapper(row))
                        }
                    }
                }
                DictionaryQueries(executor).also {
                    db = opened
                    queries = it
                    lastError = null
                }
            }.onFailure { err ->
                lastError = err.localizedMessage ?: "Sözlük yüklenemedi."
            }.getOrNull()
        }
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
    val dailyNewLimit: Int = 0,
    val pausedPromptHandled: Boolean = false,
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
            dailyNewLimit = sp.getInt(KEY_DAILY_NEW_LIMIT, 0).coerceIn(0, 50),
            pausedPromptHandled = sp.getBoolean(KEY_PAUSED_PROMPT_HANDLED, false),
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

    fun setDailyNewLimit(count: Int) {
        val clamped = count.coerceIn(0, 50)
        sp.edit().putInt(KEY_DAILY_NEW_LIMIT, clamped).apply()
        _settings.update { it.copy(dailyNewLimit = clamped) }
    }

    fun setPausedPromptHandled(handled: Boolean) {
        sp.edit().putBoolean(KEY_PAUSED_PROMPT_HANDLED, handled).apply()
        _settings.update { it.copy(pausedPromptHandled = handled) }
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
        private const val KEY_DAILY_NEW_LIMIT = "daily_new_limit"
        private const val KEY_PAUSED_PROMPT_HANDLED = "paused_prompt_handled"
        private const val KEY_TYPING_QUESTIONS = "typing_questions"
        private const val KEY_BACKUP_FOLDER = "backup_folder"
        private const val KEY_LAST_BACKUP_AT = "last_backup_at"
        private const val KEY_BACKUP_ERROR = "backup_error"

        const val DEFAULT_MODEL = com.snapword.app.data.remote.ModelCatalog.DEFAULT_MODEL
        val SUGGESTED_MODELS = com.snapword.app.data.remote.ModelCatalog.SUGGESTED_MODELS
        val FALLBACK_MODELS = com.snapword.app.data.remote.ModelCatalog.FALLBACK_MODELS

        private val DEPRECATED_MODELS = com.snapword.app.data.remote.ModelCatalog.DEPRECATED_MODELS
    }
}
```

## `app/src/main/java/com/snapword/app/data/repository/AndroidTranslationPipeline.kt`
```kotlin
package com.snapword.app.data.repository

import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore

fun createTranslationPipeline(
    repository: WordRepository,
    offlineDictionary: OfflineDictionary,
    prefs: PrefsStore,
    onScheduleDeferredEnrich: (Long) -> Unit = {},
    onScheduleDelayedSweep: () -> Unit = {}
): TranslationPipeline = TranslationPipeline(
    repository = repository,
    offlineLookup = { offlineDictionary.lookup(it) },
    apiKeyProvider = { prefs.getApiKey() },
    modelProvider = { prefs.getModel() },
    onlineEnrichmentEnabled = { prefs.settings.value.onlineEnrichment },
    onScheduleDeferredEnrich = onScheduleDeferredEnrich,
    onScheduleDelayedSweep = onScheduleDelayedSweep,
    turkishCandidates = { offlineDictionary.turkishCandidates(it) },
    spellSuggestions = { offlineDictionary.spellSuggestions(it) }
)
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
import com.snapword.app.domain.WordEntry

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

        return when (EnrichExecutor.enrichRow(row, repo, prefs.getApiKey(), prefs.getModel())) {
            EnrichStepOutcome.DONE,
            EnrichStepOutcome.CONFIG_ERROR,
            EnrichStepOutcome.WORD_ERROR -> Result.success()
            EnrichStepOutcome.PARTIAL_PENDING_RETRY,
            EnrichStepOutcome.RETRYABLE_ERROR,
            EnrichStepOutcome.RATE_LIMITED ->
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
                EnrichExecutor.enrichRow(row, repo, prefs.getApiKey(), prefs.getModel())
            }
        ) {
            SweepOutcome.STOP -> Result.success()
            SweepOutcome.RETRY,
            SweepOutcome.RATE_LIMITED -> if (runAttemptCount < 3) Result.retry() else Result.success()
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
            .observeSessionCounts(settings.sessionSize, settings.dailyNewLimit)
            .first()
        if (session.totalQueued <= 0) return Result.success()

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
        private const val PREFIX = "vocabolt-otomatik-"
        private const val KEEP = 4
        private const val PERIODIC = "auto-backup"
        private const val ONCE = "auto-backup-now"
        private val NAME = Regex("(?:vocabolt|snapword)-otomatik-\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.json")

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
        const val ACTION_WIDGET_NEXT = "com.vocabolt.app.ACTION_WIDGET_NEXT"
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
            val session = container.repository.observeSessionCounts(settings.sessionSize, settings.dailyNewLimit).first()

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
                    views.setTextViewText(R.id.tvWidgetWord, "VocaBolt")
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
                    val dueText = if (session.totalQueued > 0) "${session.totalQueued} kelime sırada →" else "Sırada kelime yok ✓"
                    views.setTextViewText(R.id.tvWidgetDue, dueText)
                    views.setViewVisibility(R.id.tvWidgetDue, View.VISIBLE)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/theme/Color.kt`
```kotlin
package com.snapword.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.snapword.app.design.DesignTokens

// Single neutral charcoal + #FFC531 yellow brand tokens (sourced from :core DesignTokens)
val AccentYellow = Color(DesignTokens.Dark.accent)
val AccentYellowHover = Color(DesignTokens.Dark.accentHover)
val AccentTextLight = Color(DesignTokens.Light.accentText)
val OnAccentDark = Color(DesignTokens.Dark.onAccent)

val OkLight = Color(DesignTokens.Light.ok)
val OkLightSoft = Color(DesignTokens.Light.okSoft)
val OkDark = Color(DesignTokens.Dark.ok)
val OkDarkSoft = Color(DesignTokens.Dark.okSoft)

val BadLight = Color(DesignTokens.Light.bad)
val BadLightSoft = Color(DesignTokens.Light.badSoft)
val BadDark = Color(DesignTokens.Dark.bad)
val BadDarkSoft = Color(DesignTokens.Dark.badSoft)

// Warm light neutrals
val LightBg = Color(DesignTokens.Light.bg)
val LightSurface = Color(DesignTokens.Light.panel)
val LightSurfaceVariant = Color(DesignTokens.Light.raised)
val LightBorder = Color(DesignTokens.Light.line)
val LightTextPrimary = Color(DesignTokens.Light.text)
val LightTextSecondary = Color(DesignTokens.Light.dim)

// Neutral charcoal dark neutrals
val DarkBg = Color(DesignTokens.Dark.bg)
val DarkSurface = Color(DesignTokens.Dark.panel)
val DarkSurfaceVariant = Color(DesignTokens.Dark.raised)
val DarkBorder = Color(DesignTokens.Dark.line)
val DarkTextPrimary = Color(DesignTokens.Dark.text)
val DarkTextSecondary = Color(DesignTokens.Dark.dim)

// AMOLED true black neutrals
val AmoledBg = Color(DesignTokens.Amoled.bg)
val AmoledSurface = Color(DesignTokens.Amoled.panel)
val AmoledSurfaceVariant = Color(DesignTokens.Amoled.raised)
val AmoledBorder = Color(DesignTokens.Amoled.line)
```

## `app/src/main/java/com/snapword/app/ui/theme/Type.kt`
```kotlin
package com.snapword.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.snapword.app.R

val FigtreeFontFamily = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold),
    Font(R.font.figtree_extrabold, FontWeight.ExtraBold)
)

/** Fonetik/IPA satırı tüm glifleri doğru çizmek için sistem fontunu kullanır. */
val IpaFontFamily = FontFamily.SansSerif

val SnapTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 64.sp,
        lineHeight = 66.sp,
        letterSpacing = (-2.2).sp
    ),
    displaySmall = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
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
    val bg: Color,
    val panel: Color,
    val raised: Color,
    val line: Color,
    val text: Color,
    val dim: Color,
    val accent: Color,
    val accentText: Color,
    val onAccent: Color,
    val ok: Color,
    val okSoft: Color,
    val bad: Color,
    val badSoft: Color,
    // Semantic compatibility aliases pointing strictly to the new neutral + yellow palette
    val cardBorder: Color = line,
    val buttonShadow: Color = line,
    val streakOrange: Color = accentText,
    val streakSoftBg: Color = raised,
    val successGreen: Color = ok,
    val successShadow: Color = ok,
    val successSoftBg: Color = okSoft,
    val dangerRed: Color = bad,
    val dangerShadow: Color = bad,
    val dangerSoftBg: Color = badSoft,
    val infoSky: Color = accentText,
    val infoShadow: Color = line,
    val infoSoftBg: Color = raised,
    val violetAccent: Color = accentText,
    val violetSoftBg: Color = raised,
    val softAccentBg: Color = raised,
    val subtleText: Color = dim
)

private val LightSnapColors = SnapColors(
    isDark = false,
    bg = LightBg,
    panel = LightSurface,
    raised = LightSurfaceVariant,
    line = LightBorder,
    text = LightTextPrimary,
    dim = LightTextSecondary,
    accent = AccentYellow,
    accentText = AccentTextLight,
    onAccent = OnAccentDark,
    ok = OkLight,
    okSoft = OkLightSoft,
    bad = BadLight,
    badSoft = BadLightSoft
)

private val DarkSnapColors = SnapColors(
    isDark = true,
    bg = DarkBg,
    panel = DarkSurface,
    raised = DarkSurfaceVariant,
    line = DarkBorder,
    text = DarkTextPrimary,
    dim = DarkTextSecondary,
    accent = AccentYellow,
    accentText = AccentYellow,
    onAccent = OnAccentDark,
    ok = OkDark,
    okSoft = OkDarkSoft,
    bad = BadDark,
    badSoft = BadDarkSoft
)

private val AmoledSnapColors = DarkSnapColors.copy(
    bg = AmoledBg,
    panel = AmoledSurface,
    raised = AmoledSurfaceVariant,
    line = AmoledBorder,
    cardBorder = AmoledBorder,
    buttonShadow = AmoledBorder,
    streakSoftBg = AmoledSurfaceVariant,
    infoSoftBg = AmoledSurfaceVariant,
    violetSoftBg = AmoledSurfaceVariant,
    softAccentBg = AmoledSurfaceVariant
)

private val LightScheme = lightColorScheme(
    primary = AccentYellow,
    onPrimary = OnAccentDark,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = AccentTextLight,
    secondary = LightTextPrimary,
    onSecondary = LightSurface,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightTextPrimary,
    tertiary = OkLight,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = BadLight,
    onError = Color.White
)

private val DarkScheme = darkColorScheme(
    primary = AccentYellow,
    onPrimary = OnAccentDark,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = AccentYellow,
    secondary = DarkTextPrimary,
    onSecondary = DarkBg,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = OkDark,
    onTertiary = Color(0xFF0A1F10),
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = BadDark,
    onError = Color.White
)

private val AmoledScheme = DarkScheme.copy(
    background = AmoledBg,
    surface = AmoledSurface,
    surfaceVariant = AmoledSurfaceVariant,
    outline = AmoledBorder,
    outlineVariant = AmoledBorder
)

val LocalSnapColors = staticCompositionLocalOf { DarkSnapColors }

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

## `app/src/main/java/com/snapword/app/ui/components/VbComponents.kt`
```kotlin
package com.snapword.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.WordStatus
import com.snapword.app.ui.theme.SnapTheme

@Immutable
data class VbTabItem(val label: String, val count: Int? = null)

@Composable
fun VbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    destructive: Boolean = false,
    enabled: Boolean = true
) {
    val c = SnapTheme.colors
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val targetBg = when {
        !enabled -> c.raised.copy(alpha = 0.55f)
        destructive -> c.bad
        primary -> c.accent
        else -> c.panel
    }
    val bg by animateColorAsState(targetBg, tween(DesignTokens.MOTION_FAST_MS), label = "vbBtnBg")
    val fg = when {
        !enabled -> c.dim
        destructive -> Color.White
        primary -> c.onAccent
        else -> c.text
    }
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
    val border = when {
        focused && enabled -> BorderStroke(2.dp, if (primary) c.text else c.accent)
        !primary && !destructive -> BorderStroke(1.dp, c.line)
        else -> null
    }

    Surface(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        shape = shape,
        color = bg,
        border = border
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (primary) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.sp
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VbTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true
) {
    val c = SnapTheme.colors
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val color = when {
        !enabled -> c.dim.copy(alpha = 0.5f)
        destructive -> c.bad
        accent -> c.accentText
        else -> c.dim
    }
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .then(if (focused && enabled) Modifier.border(2.dp, c.accent, shape) else Modifier)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VbStatus(status: WordStatus, modifier: Modifier = Modifier) {
    val c = SnapTheme.colors
    val dotColor = when (status) {
        WordStatus.QUEUED -> c.accent
        WordStatus.LEARNING -> c.dim
        WordStatus.LEARNED -> c.ok
        WordStatus.PAUSED -> c.dim.copy(alpha = 0.45f)
    }
    val labelColor = when (status) {
        WordStatus.QUEUED -> c.accentText
        WordStatus.LEARNING -> c.dim
        WordStatus.LEARNED -> c.ok
        WordStatus.PAUSED -> c.dim.copy(alpha = 0.65f)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = labelColor,
            maxLines = 1
        )
    }
}

@Composable
fun VbTabs(
    items: List<VbTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SnapTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            items.forEachIndexed { idx, item ->
                val selected = idx == selectedIndex
                Column(
                    modifier = Modifier.clickable { onSelect(idx) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) c.text else c.dim,
                            maxLines = 1
                        )
                        if (item.count != null) {
                            Text(
                                text = item.count.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = if (selected) c.accentText else c.dim.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(if (selected) 36.dp else 0.dp)
                            .height(2.dp)
                            .background(if (selected) c.accent else Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(color = c.line, thickness = 1.dp)
    }
}

@Composable
fun VbSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null
) {
    val c = SnapTheme.colors
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(if (focused) c.accent else c.line, tween(DesignTokens.MOTION_FAST_MS), label = "vbSearchBorder")
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)

    Row(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(c.panel)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.Rounded.Search,
            contentDescription = null,
            tint = if (focused) c.accentText else c.dim,
            modifier = Modifier.size(18.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = c.dim, maxLines = 1)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = if (onSubmit != null) ImeAction.Search else ImeAction.Default),
                keyboardActions = KeyboardActions(onSearch = { onSubmit?.invoke() }, onDone = { onSubmit?.invoke() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Temizle", tint = c.dim, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun VbChoicePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SnapTheme.colors
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
    val bg by animateColorAsState(if (selected) c.accent else c.panel, tween(DesignTokens.MOTION_FAST_MS), label = "vbPillBg")
    val border = if (selected) null else BorderStroke(1.dp, c.line)
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bg,
        border = border
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp
                ),
                color = if (selected) c.onAccent else c.text,
                maxLines = 1
            )
        }
    }
}

@Composable
fun VbBanner(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    actions: @Composable RowScope.() -> Unit
) {
    val c = SnapTheme.colors
    val shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = c.panel,
        border = BorderStroke(1.dp, c.line)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (dotColor != null) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            actions()
        }
    }
}

@Composable
fun VbDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissText: String = "İptal",
    destructive: Boolean = false,
    content: @Composable () -> Unit
) {
    val c = SnapTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(DesignTokens.DIALOG_RADIUS_DP.dp),
            color = c.panel,
            border = BorderStroke(1.dp, c.line)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = c.text)
                content()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VbTextButton(text = dismissText, onClick = onDismiss)
                    if (confirmText != null && onConfirm != null) {
                        Spacer(Modifier.width(8.dp))
                        VbButton(
                            text = confirmText,
                            onClick = onConfirm,
                            primary = !destructive,
                            destructive = destructive
                        )
                    }
                }
            }
        }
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.snapword.app.SnapWordApp
import com.snapword.app.domain.Speaker
import com.snapword.app.ui.components.AddEditWordSheet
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
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.ui.theme.SnapWordTheme
import com.snapword.app.worker.EnrichWordWorker
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class BottomTab(val route: String, val label: String)

private val BOTTOM_TABS = listOf(
    BottomTab(MainActivity.ROUTE_STUDY, "Bugün"),
    BottomTab(MainActivity.ROUTE_LIBRARY, "Defter"),
    BottomTab(MainActivity.ROUTE_STATS, "İstatistik"),
    BottomTab(MainActivity.ROUTE_SETTINGS, "Ayarlar")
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
    val statusCounts by statsVm.statusCounts.collectAsStateWithLifecycle()
    val pausedUnseenCount by statsVm.pausedUnseenCount.collectAsStateWithLifecycle()
    val sessionCounts by statsVm.sessionCounts.collectAsStateWithLifecycle()
    val libraryWords by libraryVm.words.collectAsStateWithLifecycle()
    val allWordIds by libraryVm.allWordIds.collectAsStateWithLifecycle()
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
    var undoTimerJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var addInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var editingWordId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingWord by libraryVm.editingWord.collectAsStateWithLifecycle()
    var pendingSessionIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var librarySelectionPrompt by remember { mutableStateOf(false) }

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

    fun showUndoSnackbar(message: String, onUndo: suspend () -> Int) {
        undoTimerJob?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
        undoTimerJob = scope.launch {
            val timer = launch {
                kotlinx.coroutines.delay(15_000L)
                snackbarHostState.currentSnackbarData?.dismiss()
            }
            val res = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Geri al",
                duration = SnackbarDuration.Indefinite
            )
            timer.cancel()
            if (res == SnackbarResult.ActionPerformed) {
                val restored = onUndo()
                val info = if (restored > 0) "$restored kelime geri alındı." else "Geri alınacak değişiklik kalmadı."
                snackbarHostState.showSnackbar(message = info, duration = SnackbarDuration.Short)
            }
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
                CleanTextBottomBar(
                    currentRoute = currentRoute,
                    onSelect = ::navigateTab
                )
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
                        statusCounts = statusCounts,
                        sessionCounts = sessionCounts,
                        settings = settings,
                        pausedUnseenCount = pausedUnseenCount,
                        hasClipboardReady = hasClipboardReady,
                        onUseClipboard = onUseClipboard,
                        onDismissClipboard = onDismissClipboard,
                        onStartSession = {
                            undoTimerJob?.cancel()
                            snackbarHostState.currentSnackbarData?.dismiss()
                            pendingSessionIds = emptySet()
                            navController.navigate(MainActivity.ROUTE_SESSION)
                        },
                        onPickWords = {
                            librarySelectionPrompt = true
                            navigateTab(MainActivity.ROUTE_LIBRARY)
                        },
                        onRequeuePausedUnseen = {
                            prefs.setPausedPromptHandled(true)
                            scope.launch {
                                val prev = repo.requeuePausedUnseen()
                                if (prev.isNotEmpty()) {
                                    showUndoSnackbar("${prev.size} kelime sıraya alındı") {
                                        repo.restoreReviewStates(prev)
                                    }
                                }
                            }
                        },
                        onDismissPausedPrompt = { prefs.setPausedPromptHandled(true) },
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
                        allWordIds = allWordIds,
                        statusCounts = statusCounts,
                        allTags = stats.allTags,
                        query = searchQuery,
                        filter = filterMode,
                        selectedTag = selectedTag,
                        sortMode = settings.sortMode,
                        startSelectionMode = librarySelectionPrompt,
                        onConsumeStartSelection = { librarySelectionPrompt = false },
                        onQueryChange = libraryVm::setQuery,
                        onFilterChange = libraryVm::setFilter,
                        onTagChange = libraryVm::setSelectedTag,
                        onSortChange = { prefs.setSortMode(it) },
                        onSpeak = { speaker.speak(it) },
                        onRequeueWords = { ids ->
                            scope.launch {
                                val prev = repo.requeueWords(ids)
                                if (prev.isNotEmpty()) {
                                    showUndoSnackbar("${prev.size} kelime sıraya alındı") {
                                        repo.restoreReviewStates(prev)
                                    }
                                }
                            }
                        },
                        onMarkLearnedWords = { ids ->
                            scope.launch {
                                val prev = repo.markWordsLearned(ids)
                                if (prev.isNotEmpty()) {
                                    showUndoSnackbar("${prev.size} kelime öğrenildi sayıldı") {
                                        repo.restoreReviewStates(prev)
                                    }
                                }
                            }
                        },
                        onPauseWords = { ids ->
                            scope.launch {
                                val prev = repo.pauseWords(ids)
                                if (prev.isNotEmpty()) {
                                    showUndoSnackbar("${prev.size} kelime tekrardan çıkarıldı") {
                                        repo.restoreReviewStates(prev)
                                    }
                                }
                            }
                        },
                        onAddTagToWords = { ids, tag ->
                            scope.launch {
                                val prev = repo.addTagToWords(ids, tag)
                                if (prev.isNotEmpty()) {
                                    showUndoSnackbar("${prev.size} kelimeye '$tag' eklendi") {
                                        repo.restoreTags(prev)
                                    }
                                }
                            }
                        },
                        onStudySelected = { ids ->
                            if (ids.isNotEmpty()) {
                                undoTimerJob?.cancel()
                                snackbarHostState.currentSnackbarData?.dismiss()
                                pendingSessionIds = ids
                                navController.navigate(MainActivity.ROUTE_SESSION)
                            }
                        },
                        onDeleteWordsWithUndo = { ids ->
                            scope.launch {
                                val deleted = repo.deleteWords(ids)
                                if (deleted.isNotEmpty()) {
                                    showUndoSnackbar("${deleted.size} kelime silindi") {
                                        repo.restoreDeletedWords(deleted)
                                    }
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
                    val selectedForRun = remember { pendingSessionIds }
                    val vm: DailySessionViewModel = viewModel(
                        factory = DailySessionViewModel.factory(repo, prefs, selectedForRun)
                    )
                    DailySessionScreen(
                        viewModel = vm,
                        remainingQueued = sessionCounts.totalQueued,
                        autoSpeak = settings.autoSpeak,
                        onSpeak = { speaker.speak(it) },
                        onBack = {
                            pendingSessionIds = emptySet()
                            navController.popBackStack()
                        }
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

    LaunchedEffect(startRouteExtra) {
        if (!startRouteExtra.isNullOrBlank()) {
            if (startRouteExtra in BOTTOM_TABS.map { it.route }) {
                navigateTab(startRouteExtra)
            } else {
                pendingSessionIds = emptySet()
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
                    val prev = upsert.previous
                    if (prev != null) repo.restoreWord(prev)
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

@Composable
private fun CleanTextBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit
) {
    val c = SnapTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.bg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = c.line, thickness = 1.dp)
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BOTTOM_TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clickable { onSelect(tab.route) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) c.text else c.dim
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .width(if (selected) 24.dp else 0.dp)
                            .height(2.dp)
                            .background(if (selected) c.accent else Color.Transparent)
                    )
                }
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
import kotlinx.coroutines.flow.StateFlow
import kotlin.random.Random

/**
 * Günlük tekrar oturumu ve seçili kelimelerle oturum.
 * Asıl mantık `:core` içindeki [DailySessionController]'da.
 */
class DailySessionViewModel(
    repository: WordRepository,
    config: () -> SessionConfig,
    initialSelectedIds: Set<Long> = emptySet(),
    clock: () -> Long = System::currentTimeMillis,
    random: Random = Random.Default
) : ViewModel() {

    private val controller = DailySessionController(
        scope = viewModelScope,
        repository = repository,
        config = config,
        clock = clock,
        random = random,
        autoStart = initialSelectedIds.isEmpty()
    )

    init {
        if (initialSelectedIds.isNotEmpty()) {
            controller.startSelected(initialSelectedIds)
        }
    }

    val state: StateFlow<DailySessionUiState> = controller.state

    fun start() = controller.start()
    fun startSelected(ids: Set<Long>) = controller.startSelected(ids)
    fun choose(option: String) = controller.choose(option)
    fun submitTyped(text: String) = controller.submitTyped(text)
    fun showHint() = controller.showHint()
    fun reveal() = controller.reveal()
    fun selfGrade(knew: Boolean) = controller.selfGrade(knew)
    fun dontKnow() = controller.dontKnow()
    fun alreadyKnowIt() = controller.alreadyKnowIt()
    fun acceptAnyway() = controller.acceptAnyway()
    fun next() = controller.next()

    companion object {
        fun factory(
            repository: WordRepository,
            prefs: PrefsStore,
            initialSelectedIds: Set<Long> = emptySet()
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DailySessionViewModel(
                        repository = repository,
                        config = {
                            val s = prefs.settings.value
                            SessionConfig(s.sessionSize, s.dailyNewLimit, s.typingQuestions)
                        },
                        initialSelectedIds = initialSelectedIds
                    ) as T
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
import com.snapword.app.domain.WordStatusCounts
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

    val statusCounts: StateFlow<WordStatusCounts> = repository.observeStatusCounts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WordStatusCounts()
        )

    val pausedUnseenCount: StateFlow<Int> = repository.observePausedUnseenCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val sessionCounts: StateFlow<SessionCounts> = prefs.settings
        .map { it.sessionSize to it.dailyNewLimit }
        .distinctUntilChanged()
        .flatMapLatest { (size, dailyNewLimit) -> repository.observeSessionCounts(size, dailyNewLimit) }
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

    val allWordIds: StateFlow<Set<Long>> = repository.observeAllWordIds()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.data.local.AppSettings
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.ui.components.VbBanner
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.theme.SnapTheme

@Composable
fun StudyHomeScreen(
    stats: DashboardStats,
    statusCounts: WordStatusCounts,
    sessionCounts: SessionCounts,
    settings: AppSettings,
    pausedUnseenCount: Int,
    hasClipboardReady: Boolean = false,
    onUseClipboard: () -> Unit = {},
    onDismissClipboard: () -> Unit = {},
    onStartSession: () -> Unit,
    onPickWords: () -> Unit,
    onRequeuePausedUnseen: () -> Unit,
    onDismissPausedPrompt: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenAdd: (initialTab: Int) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val c = SnapTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Minimal brand header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "VocaBolt",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            VbTextButton("+ Ekle", onClick = { onOpenAdd(0) }, accent = true)
        }

        if (hasClipboardReady) {
            VbBanner("Panodaki metni çevirmek için dokun", dotColor = c.accent) {
                VbTextButton("Çevir", onClick = onUseClipboard, accent = true)
                IconButton(onClick = onDismissClipboard, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Gizle", tint = c.dim, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (!settings.pausedPromptHandled && pausedUnseenCount > 0) {
            VbBanner(
                text = "$pausedUnseenCount kelime tekrarda sorulmuyor. Hepsi sıraya alınsın mı?",
                dotColor = c.accent
            ) {
                VbTextButton("Hayır", onClick = onDismissPausedPrompt)
                VbTextButton("Sıraya al", onClick = onRequeuePausedUnseen, accent = true)
            }
        }

        Spacer(Modifier.height(4.dp))

        // Hero queued count
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${sessionCounts.totalQueued}",
                style = MaterialTheme.typography.displayLarge,
                color = c.text
            )
            Text(
                text = "kelime sırada",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = c.dim
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    sessionCounts.totalQueued == 0 && statusCounts.total == 0 ->
                        "Henüz kelime yok. Metin seçip çevirdikçe burada birikir."
                    sessionCounts.totalQueued == 0 ->
                        "Sırada kelime yok. Tüm tekrarlar tamamlandı."
                    sessionCounts.total < sessionCounts.totalQueued ->
                        "İlk tur ${sessionCounts.total} kelime · yaklaşık ${sessionCounts.minutes} dakika"
                    else ->
                        "Yaklaşık ${sessionCounts.minutes} dakika sürer"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = c.dim
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (sessionCounts.totalQueued > 0) {
                VbButton("Çalışmaya başla", onClick = onStartSession, modifier = Modifier.fillMaxWidth())
                VbTextButton("Kelime seçerek çalış", onClick = onPickWords, modifier = Modifier.align(Alignment.CenterHorizontally))
            } else if (statusCounts.total > 0) {
                VbButton("Kelime seçerek çalış", onClick = onPickWords, modifier = Modifier.fillMaxWidth())
            } else {
                VbButton("İlk kelimeni ekle", onClick = { onOpenAdd(0) }, modifier = Modifier.fillMaxWidth())
            }
        }

        // 3-column hairline summary
        HorizontalDivider(color = c.line, thickness = 1.dp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HomeMetric("${statusCounts.total}", "kelime", Modifier.weight(1f))
            HomeMetric("${statusCounts.learned}", "öğrenildi", Modifier.weight(1f))
            HomeMetric("${stats.streak}", "gün seri", Modifier.weight(1f))
        }
        HorizontalDivider(color = c.line, thickness = 1.dp)

        // Simple hairline-separated rows for secondary practice modes
        Column(modifier = Modifier.fillMaxWidth()) {
            HomeLinkRow("Kartlar", if (statusCounts.queued > 0) "${statusCounts.queued} sırada" else "Serbest pratik", onOpenFlashcards)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow("Quiz", "Seçmeli ve yazma", onOpenQuiz)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow("Okuma hikâyesi", "Kelimelerinle kısa metin", onOpenStory)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow("Manuel ekle", "Otomatik tamamlamalı", { onOpenAdd(1) })
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow("Defter", "${statusCounts.total} kayıtlı kelime", onOpenLibrary)
        }

        if (!settings.hasApiKey && !settings.freeBannerDismissed) {
            VbBanner("Çevrimdışı sözlük aktif. Gemini anahtarı isteğe bağlıdır.") {
                VbTextButton("Ayarlar", onClick = onOpenSettings, accent = true)
                IconButton(onClick = onDismissBanner, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Gizle", tint = c.dim, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeMetric(value: String, label: String, modifier: Modifier = Modifier) {
    val c = SnapTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.text)
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.dim)
    }
}

@Composable
private fun HomeLinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    val c = SnapTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
            color = c.text,
            modifier = Modifier.weight(1f)
        )
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.dim)
    }
}
```

## `app/src/main/java/com/snapword/app/ui/screens/LibraryScreen.kt`
```kotlin
package com.snapword.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.domain.WordStatus
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.status
import com.snapword.app.ui.components.VbBanner
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.components.VbDialog
import com.snapword.app.ui.components.VbSearchField
import com.snapword.app.ui.components.VbStatus
import com.snapword.app.ui.components.VbTabItem
import com.snapword.app.ui.components.VbTabs
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.theme.IpaFontFamily
import com.snapword.app.ui.theme.SnapTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    words: List<WordEntry>,
    allWordIds: Set<Long>,
    statusCounts: WordStatusCounts,
    allTags: List<String>,
    query: String,
    filter: FilterMode,
    selectedTag: String?,
    sortMode: SortMode,
    startSelectionMode: Boolean = false,
    onConsumeStartSelection: () -> Unit = {},
    onQueryChange: (String) -> Unit,
    onFilterChange: (FilterMode) -> Unit,
    onTagChange: (String?) -> Unit,
    onSortChange: (SortMode) -> Unit,
    onSpeak: (String) -> Unit,
    onRequeueWords: (Set<Long>) -> Unit,
    onMarkLearnedWords: (Set<Long>) -> Unit,
    onPauseWords: (Set<Long>) -> Unit,
    onAddTagToWords: (Set<Long>, String) -> Unit,
    onStudySelected: (Set<Long>) -> Unit,
    onDeleteWordsWithUndo: (Set<Long>) -> Unit,
    onEditWord: (WordEntry) -> Unit,
    onOpenAdd: () -> Unit
) {
    val c = SnapTheme.colors
    var showSortSheet by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var detailWord by remember { mutableStateOf<WordEntry?>(null) }
    var bulkMenuOpen by remember { mutableStateOf(false) }
    var tagDialogOpen by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }
    var deleteConfirmIds by remember { mutableStateOf<Set<Long>?>(null) }

    LaunchedEffect(startSelectionMode) {
        if (startSelectionMode) {
            selectionMode = true
            onConsumeStartSelection()
        }
    }

    val visibleFilters = remember(statusCounts.paused, filter) {
        buildList {
            add(FilterMode.ALL)
            add(FilterMode.QUEUED)
            add(FilterMode.LEARNING)
            add(FilterMode.LEARNED)
            if (statusCounts.paused > 0 || filter == FilterMode.PAUSED) add(FilterMode.PAUSED)
        }
    }
    LaunchedEffect(visibleFilters) {
        if (filter !in visibleFilters) onFilterChange(FilterMode.ALL)
    }
    LaunchedEffect(allWordIds, statusCounts.total) {
        if (allWordIds.isEmpty() && statusCounts.total > 0) return@LaunchedEffect
        if (selectedIds.any { it !in allWordIds }) selectedIds = selectedIds.intersect(allWordIds)
    }
    LaunchedEffect(words) {
        detailWord = detailWord?.let { d -> words.firstOrNull { it.id == d.id } }
    }

    val now = remember(words, statusCounts) { System.currentTimeMillis() }
    val visibleSelectedCount = remember(words, selectedIds) { words.count { it.id in selectedIds } }
    val allVisibleSelected = words.isNotEmpty() && visibleSelectedCount == words.size

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectionMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val headerText = if (visibleSelectedCount == selectedIds.size) {
                            "${selectedIds.size} seçildi"
                        } else {
                            "${selectedIds.size} seçildi, ${formatTrPossessiveCount(visibleSelectedCount)} listede"
                        }
                        Text(
                            headerText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.text,
                            modifier = Modifier.weight(1f)
                        )
                        VbTextButton(
                            text = if (allVisibleSelected) "Listeyi çıkar" else "Tümünü seç",
                            accent = true,
                            onClick = {
                                val visibleIds = words.map { it.id }.toSet()
                                selectedIds = if (allVisibleSelected) selectedIds - visibleIds else selectedIds + visibleIds
                            }
                        )
                        VbTextButton("İptal", onClick = {
                            selectionMode = false
                            selectedIds = emptySet()
                        })
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Defter",
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.text,
                            modifier = Modifier.weight(1f)
                        )
                        VbTextButton("+ Ekle", onClick = onOpenAdd, accent = true)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbSearchField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = "Kelime, anlam veya etiket ara",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showSortSheet = true },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp))
                            .background(c.panel)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sırala", tint = c.dim)
                    }
                }

                val tabItems = visibleFilters.map { mode ->
                    val count = when (mode) {
                        FilterMode.ALL -> statusCounts.total
                        FilterMode.QUEUED -> statusCounts.queued
                        FilterMode.LEARNING -> statusCounts.learning
                        FilterMode.LEARNED -> statusCounts.learned
                        FilterMode.PAUSED -> statusCounts.paused
                    }
                    VbTabItem(mode.label, count)
                }
                VbTabs(
                    items = tabItems,
                    selectedIndex = visibleFilters.indexOf(filter).coerceAtLeast(0),
                    onSelect = { onFilterChange(visibleFilters[it]) }
                )

                if (allTags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VbChoicePill("Tüm etiketler", selected = selectedTag == null, onClick = { onTagChange(null) })
                        allTags.forEach { tag ->
                            VbChoicePill(
                                "#$tag",
                                selected = selectedTag == tag,
                                onClick = { onTagChange(if (selectedTag == tag) null else tag) }
                            )
                        }
                    }
                }
                if (selectionMode && selectedIds.isEmpty()) {
                    VbBanner("Çalışmak veya düzenlemek istediğin kelimelere dokun") { }
                }
            }

            if (words.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (query.isNotBlank()) "Eşleşen kelime bulunamadı." else "Bu görünümde kelime yok.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = if (selectedIds.isNotEmpty()) 92.dp else 28.dp)
                ) {
                    items(words, key = { it.id }) { item ->
                        val isChecked = item.id in selectedIds
                        val st = item.status(now)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isChecked) c.raised.copy(alpha = 0.7f) else Color.Transparent)
                                .combinedClickable(
                                    onClick = {
                                        if (selectionMode) {
                                            selectedIds = if (isChecked) selectedIds - item.id else selectedIds + item.id
                                        } else {
                                            detailWord = item
                                        }
                                    },
                                    onLongClick = {
                                        selectionMode = true
                                        selectedIds = selectedIds + item.id
                                    }
                                )
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (selectionMode) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = {
                                        selectedIds = if (isChecked) selectedIds - item.id else selectedIds + item.id
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = c.accent,
                                        checkmarkColor = c.onAccent,
                                        uncheckedColor = c.dim
                                    ),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    item.word,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                                    color = c.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    item.turkish,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = c.dim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            VbStatus(status = st)
                        }
                        HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
                    }
                }
            }
        }

        // Bottom bulk action bar when items selected
        if (selectedIds.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp),
                color = c.panel,
                border = BorderStroke(1.dp, c.line),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VbTextButton("Öğrendim", onClick = {
                        onMarkLearnedWords(selectedIds)
                        selectedIds = emptySet()
                        selectionMode = false
                    })
                    VbTextButton("Sıraya al", onClick = {
                        onRequeueWords(selectedIds)
                        selectedIds = emptySet()
                        selectionMode = false
                    })
                    Spacer(Modifier.weight(1f))
                    VbButton("Şimdi çalış", primary = true, onClick = {
                        val ids = selectedIds
                        selectedIds = emptySet()
                        selectionMode = false
                        onStudySelected(ids)
                    })
                    Box {
                        IconButton(onClick = { bulkMenuOpen = true }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Diğer", tint = c.text)
                        }
                        DropdownMenu(expanded = bulkMenuOpen, onDismissRequest = { bulkMenuOpen = false }) {
                            DropdownMenuItem(text = { Text("Etiket ekle") }, onClick = {
                                bulkMenuOpen = false
                                tagInput = ""
                                tagDialogOpen = true
                            })
                            DropdownMenuItem(text = { Text("Tekrarda sorma") }, onClick = {
                                bulkMenuOpen = false
                                onPauseWords(selectedIds)
                                selectedIds = emptySet()
                                selectionMode = false
                            })
                            DropdownMenuItem(text = { Text("Sil", color = c.bad) }, onClick = {
                                bulkMenuOpen = false
                                deleteConfirmIds = selectedIds
                            })
                        }
                    }
                }
            }
        }
    }

    // Single word detail bottom sheet
    detailWord?.let { entry ->
        val st = entry.status(now)
        var detailMenuOpen by remember(entry.id) { mutableStateOf(false) }
        ModalBottomSheet(
            onDismissRequest = { detailWord = null },
            containerColor = c.panel,
            contentColor = c.text
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        VbStatus(st)
                        Text(entry.word, style = MaterialTheme.typography.headlineMedium, color = c.text)
                        if (entry.phonetic.isNotBlank()) {
                            Text(entry.phonetic, fontFamily = IpaFontFamily, fontSize = 14.sp, color = c.dim)
                        }
                    }
                    IconButton(onClick = { onSpeak(entry.word) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = c.dim)
                    }
                    Box {
                        IconButton(onClick = { detailMenuOpen = true }) {
                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Diğer", tint = c.dim)
                        }
                        DropdownMenu(expanded = detailMenuOpen, onDismissRequest = { detailMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(if (st == WordStatus.PAUSED) "Sıraya al" else "Tekrarda sorma") },
                                onClick = {
                                    detailMenuOpen = false
                                    detailWord = null
                                    if (st == WordStatus.PAUSED) onRequeueWords(setOf(entry.id))
                                    else onPauseWords(setOf(entry.id))
                                }
                            )
                            DropdownMenuItem(text = { Text("Düzenle") }, onClick = {
                                detailMenuOpen = false
                                detailWord = null
                                onEditWord(entry)
                            })
                            DropdownMenuItem(text = { Text("Sil", color = c.bad) }, onClick = {
                                detailMenuOpen = false
                                detailWord = null
                                onDeleteWordsWithUndo(setOf(entry.id))
                            })
                        }
                    }
                }

                Text(entry.turkish, style = MaterialTheme.typography.titleLarge, color = c.text)

                val examples = WordFormat.examples(entry)
                if (examples.isNotEmpty()) {
                    HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)
                    examples.take(2).forEach { ex ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(ex.en, style = MaterialTheme.typography.bodyMedium, color = c.text)
                            if (ex.tr.isNotBlank()) {
                                Text(ex.tr, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = c.dim)
                            }
                        }
                    }
                }

                if (entry.note.isNotBlank()) {
                    Text("Not: ${entry.note}", style = MaterialTheme.typography.bodySmall, color = c.dim)
                }

                HorizontalDivider(color = c.line, thickness = 1.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (st != WordStatus.QUEUED) {
                        VbButton("Sıraya al", primary = false, onClick = {
                            detailWord = null
                            onRequeueWords(setOf(entry.id))
                        })
                    } else {
                        Text("Sırada", style = MaterialTheme.typography.labelLarge, color = c.dim)
                    }
                    if (st != WordStatus.LEARNED) {
                        VbButton("Öğrendim", primary = false, onClick = {
                            detailWord = null
                            onMarkLearnedWords(setOf(entry.id))
                        })
                    }
                    Spacer(Modifier.weight(1f))
                    Text(Srs.dueLabel(entry), style = MaterialTheme.typography.bodySmall, color = c.dim)
                }
            }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(onDismissRequest = { showSortSheet = false }, containerColor = c.panel, contentColor = c.text) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)
            ) {
                Text("Sıralama", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
                SortMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                onSortChange(mode)
                                showSortSheet = false
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = sortMode == mode, onClick = null)
                        Spacer(Modifier.width(10.dp))
                        Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }

    if (tagDialogOpen) {
        VbDialog(
            title = "Etiket ekle (${selectedIds.size} kelime)",
            onDismiss = { tagDialogOpen = false },
            confirmText = "Ekle",
            onConfirm = {
                val clean = tagInput.trim()
                val ids = selectedIds
                tagDialogOpen = false
                if (clean.isNotEmpty() && ids.isNotEmpty()) {
                    onAddTagToWords(ids, clean)
                    selectedIds = emptySet()
                    selectionMode = false
                }
            }
        ) {
            OutlinedTextField(
                value = tagInput,
                onValueChange = { tagInput = it },
                label = { Text("Etiket") },
                singleLine = true,
                shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = c.line,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    deleteConfirmIds?.let { ids ->
        VbDialog(
            title = "${ids.size} kelime silinsin mi?",
            onDismiss = { deleteConfirmIds = null },
            confirmText = "Sil",
            destructive = true,
            onConfirm = {
                deleteConfirmIds = null
                onDeleteWordsWithUndo(ids)
                selectedIds = emptySet()
                selectionMode = false
            }
        ) {
            Text("Silme işlemi sonrasında Geri al ile geri yükleyebilirsin.", style = MaterialTheme.typography.bodyMedium, color = c.dim)
        }
    }
}

private fun formatTrPossessiveCount(n: Int): String {
    val suffix = when {
        n == 0 -> "'ı"
        n % 10 == 1 || n % 10 == 5 || n % 10 == 8 -> "'i"
        n % 10 == 2 || n % 10 == 7 -> "'si"
        n % 10 == 3 || n % 10 == 4 -> "'ü"
        n % 10 == 6 -> "'sı"
        n % 10 == 9 -> "'u"
        n % 100 == 10 || n % 100 == 30 -> "'u"
        n % 100 == 20 || n % 100 == 50 -> "'si"
        n % 100 == 40 || n % 100 == 60 || n % 100 == 90 -> "'ı"
        n % 100 == 0 && n > 0 -> "'ü"
        else -> "'i"
    }
    return "$n$suffix"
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
    remainingQueued: Int = 0,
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
                modifier = Modifier.weight(1f).height(4.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text("${state.completed}/${state.planned}", style = MaterialTheme.typography.labelMedium)
        }

        when {
            state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.finished -> SessionSummary(state, remainingQueued = remainingQueued, onAgain = viewModel::start, onBack = onBack)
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
    remainingQueued: Int,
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
            text = if (empty) "Sırada çalışılacak kelime yok" else "Tur tamamlandı",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        if (empty) {
            Text(
                "Okurken karşılaştığın kelimeleri VocaBolt ile çevir, bir sonraki oturumunda karşına çıksınlar.",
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
    if (remainingQueued > 0) {
        TactileButton(onClick = onAgain, modifier = Modifier.fillMaxWidth()) {
            Text("Devam et ($remainingQueued kelime)")
        }
        TactileSecondaryButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Bugün'e dön") }
    } else {
        TactileButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Bugün'e dön") }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/screens/StatsScreen.kt`
```kotlin
package com.snapword.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.theme.SnapTheme
import java.time.DayOfWeek

@Composable
fun StatsScreen(
    stats: DashboardStats,
    onSpeak: (String) -> Unit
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
        Text(
            text = "İstatistikler",
            style = MaterialTheme.typography.headlineMedium
        )

        // 2x2 KPI Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiCard(
                label = "Günlük Seri",
                value = "${stats.streak} gün",
                icon = Icons.Rounded.LocalFireDepartment,
                tint = colors.streakOrange,
                bg = colors.streakSoftBg,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "Öğrenilen",
                value = "${stats.learned} / ${stats.total}",
                icon = Icons.Rounded.CheckCircle,
                tint = colors.successGreen,
                bg = colors.successSoftBg,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiCard(
                label = "Doğruluk",
                value = if (stats.totalReviews > 0) "%${stats.accuracyPct}" else "—",
                icon = Icons.Rounded.Psychology,
                tint = colors.accentText,
                bg = colors.softAccentBg,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "Toplam Tekrar",
                value = "${stats.totalReviews}",
                icon = Icons.Rounded.Timeline,
                tint = colors.infoSky,
                bg = colors.infoSoftBg,
                modifier = Modifier.weight(1f)
            )
        }

        // 7-day bar chart
        SnapCard(contentPadding = PaddingValues(18.dp)) {
            Text(
                text = "Son 7 Gün",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(14.dp))
            val maxCount = (stats.last7Days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                stats.last7Days.forEach { day ->
                    val ratio by animateFloatAsState(
                        targetValue = (day.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f),
                        animationSpec = tween(550),
                        label = "bar"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (day.count > 0) "${day.count}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height((ratio * 84f).coerceAtLeast(if (day.count > 0) 10f else 4f).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(
                                    if (day.count > 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = turkishDayShort(day.date.dayOfWeek),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Most Looked Up
        RankWordCard(
            title = "En Çok Bakılan Kelimeler",
            emptyText = "Henüz kelime eklenmedi.",
            entries = stats.mostLooked,
            metricLabel = { "${it.lookupCount}×" },
            metricColor = MaterialTheme.colorScheme.primary,
            onSpeak = onSpeak
        )

        // Hardest Words
        RankWordCard(
            title = "En Çok Zorlanılan Kelimeler",
            emptyText = "Harika! Henüz yanlış cevaplanan kelime yok.",
            entries = stats.hardest,
            metricLabel = { "${it.wrongCount} hata" },
            metricColor = colors.dangerRed,
            onSpeak = onSpeak
        )
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    SnapCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(bg, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RankWordCard(
    title: String,
    emptyText: String,
    entries: List<WordEntry>,
    metricLabel: (WordEntry) -> String,
    metricColor: Color,
    onSpeak: (String) -> Unit
) {
    SnapCard(contentPadding = PaddingValues(16.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(10.dp))
        if (entries.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            entries.forEachIndexed { idx, w ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSpeak(w.word) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = w.word,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = w.turkish,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = metricLabel(w),
                        style = MaterialTheme.typography.labelMedium,
                        color = metricColor
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Seslendir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (idx < entries.lastIndex) {
                    HorizontalDivider(color = SnapTheme.colors.cardBorder.copy(alpha = 0.6f))
                }
            }
        }
    }
}

private fun turkishDayShort(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "Pzt"
    DayOfWeek.TUESDAY -> "Sal"
    DayOfWeek.WEDNESDAY -> "Çar"
    DayOfWeek.THURSDAY -> "Per"
    DayOfWeek.FRIDAY -> "Cum"
    DayOfWeek.SATURDAY -> "Cmt"
    DayOfWeek.SUNDAY -> "Paz"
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
import androidx.compose.material3.Icon
import com.snapword.app.ui.components.VbChoicePill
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    VbChoicePill(
                        text = mode.label,
                        selected = settings.themeMode == mode,
                        onClick = { prefs.setThemeMode(mode) }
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrefsStore.SUGGESTED_MODELS.forEach { m ->
                    VbChoicePill(
                        text = m,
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
                        }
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
                text = "Metin seçilemeyen uygulamalarda mesajı kopyala, bildirim panelini indir ve \"VocaBolt Çevir\" karesine dokun. Tüm mesaj kelimeleri dokunulabilir chip olarak açılır; sinir bozucu arka plan bildirimi gelmez.",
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
                            "VocaBolt Çevir",
                            AndroidIcon.createWithResource(context, com.snapword.app.R.drawable.ic_stat_snapword),
                            context.mainExecutor
                        ) { result ->
                            val msg = when (result) {
                                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "\"VocaBolt Çevir\" bildirim paneline eklendi!"
                                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "\"VocaBolt Çevir\" zaten panelde ekli."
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DAILY_GOAL_OPTIONS.forEach { goal ->
                    VbChoicePill(
                        text = "$goal",
                        selected = settings.dailyGoal == goal,
                        onClick = { prefs.setDailyGoal(goal) }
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    REMINDER_HOURS.forEach { h ->
                        VbChoicePill(
                            text = String.format(Locale.US, "%02d:00", h),
                            selected = settings.reminderHour == h,
                            onClick = {
                                prefs.setReminderHour(h)
                                ReminderScheduler.scheduleNext(context, h)
                            }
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
                    onClick = { exportJsonLauncher.launch("vocabolt_backup.json") },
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
                    onClick = { exportAnkiLauncher.launch("vocabolt_anki.tsv") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Anki TSV")
                }
                TactileSecondaryButton(
                    onClick = { exportCsvLauncher.launch("vocabolt_export.csv") },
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.snapword.app.ui.components.VbChoicePill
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
            VbChoicePill(
                text = if (state.reverse) "TR → EN" else "EN → TR",
                selected = state.reverse,
                onClick = viewModel::toggleReverse
            )
            VbChoicePill(
                text = if (state.practiceMode) "Pratik modu" else "SRS modu",
                selected = state.practiceMode,
                onClick = viewModel::togglePractice
            )
            state.allTags.forEach { tag ->
                VbChoicePill(
                    text = "#$tag",
                    selected = state.selectedTag == tag,
                    onClick = { viewModel.selectTag(if (state.selectedTag == tag) null else tag) }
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

## `app/src/main/java/com/snapword/app/ui/screens/QuizScreen.kt`
```kotlin
package com.snapword.app.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import com.snapword.app.ui.components.VbChoicePill
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QuizMode(val label: String) {
    EN_TO_TR("EN → TR"),
    TR_TO_EN("TR → EN"),
    TYPING("Yazma")
}

data class QuizQuestion(
    val target: WordEntry,
    val options: List<WordEntry>
)

data class QuizUiState(
    val loading: Boolean = true,
    val mode: QuizMode = QuizMode.EN_TO_TR,
    val allTags: List<String> = emptyList(),
    val selectedTag: String? = null,
    val questions: List<QuizQuestion> = emptyList(),
    val index: Int = 0,
    val score: Int = 0,
    val selectedOptionId: Long? = null,
    val typingInput: String = "",
    val revealedHints: Int = 0,
    val answered: Boolean = false,
    val lastCorrect: Boolean = false,
    val notEnoughWords: Boolean = false
) {
    val current: QuizQuestion? get() = questions.getOrNull(index)
    val done: Boolean get() = !loading && !notEnoughWords && (questions.isEmpty() || index >= questions.size)
}

class QuizViewModel(
    private val repository: WordRepository
) : ViewModel() {
    private val _state = MutableStateFlow(QuizUiState())
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    init {
        start(QuizMode.EN_TO_TR, null)
    }

    fun start(mode: QuizMode, tag: String?) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, mode = mode, selectedTag = tag) }
            val all = repository.getAllWordsOnce()
            val tags = all.flatMap { it.tagList() }
                .distinctBy { SearchFold.fold(it) }
                .sortedBy { SearchFold.fold(it) }
            val tagFold = tag?.let { SearchFold.fold(it) }
            val pool = if (tagFold == null) all else all.filter { w ->
                w.tagList().any { SearchFold.fold(it) == tagFold }
            }
            val minNeeded = if (mode == QuizMode.TYPING) 1 else 4
            if (pool.size < minNeeded) {
                _state.update {
                    it.copy(
                        loading = false,
                        allTags = tags,
                        questions = emptyList(),
                        notEnoughWords = true
                    )
                }
                return@launch
            }
            val chosen = pool.shuffled().take(10)
            val qs = chosen.map { target ->
                val distractors = all.filter { it.id != target.id }.shuffled().take(3)
                QuizQuestion(target = target, options = (distractors + target).shuffled())
            }
            _state.update {
                it.copy(
                    loading = false,
                    allTags = tags,
                    questions = qs,
                    index = 0,
                    score = 0,
                    selectedOptionId = null,
                    typingInput = "",
                    revealedHints = 0,
                    answered = false,
                    lastCorrect = false,
                    notEnoughWords = false
                )
            }
        }
    }

    fun pickOption(option: WordEntry) {
        val s = _state.value
        if (s.answered) return
        val q = s.current ?: return
        val correct = option.id == q.target.id
        viewModelScope.launch { repository.logAnswer(q.target.id, correct, "quiz") }
        _state.update {
            it.copy(
                selectedOptionId = option.id,
                answered = true,
                lastCorrect = correct,
                score = it.score + if (correct) 1 else 0
            )
        }
    }

    fun updateTyping(value: String) {
        if (_state.value.answered) return
        _state.update { it.copy(typingInput = value) }
    }

    fun revealHint() {
        val q = _state.value.current ?: return
        _state.update {
            it.copy(revealedHints = (it.revealedHints + 1).coerceAtMost(q.target.word.length))
        }
    }

    fun submitTyping() {
        val s = _state.value
        if (s.answered) return
        val q = s.current ?: return
        val expected = q.target.word.trim().lowercase().replace(Regex("\\s+"), " ")
        val given = s.typingInput.trim().lowercase().replace(Regex("\\s+"), " ")
        val correct = given == expected
        viewModelScope.launch { repository.logAnswer(q.target.id, correct, "quiz") }
        _state.update {
            it.copy(
                answered = true,
                lastCorrect = correct,
                score = it.score + if (correct) 1 else 0
            )
        }
    }

    fun next() {
        _state.update {
            it.copy(
                index = it.index + 1,
                selectedOptionId = null,
                typingInput = "",
                revealedHints = 0,
                answered = false,
                lastCorrect = false
            )
        }
    }

    companion object {
        fun factory(repository: WordRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = QuizViewModel(repository) as T
            }
    }
}

@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = SnapTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
            }
            val progress = if (state.questions.isEmpty()) 0f
            else (state.index.toFloat() / state.questions.size.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Skor: ${state.score}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Mode & tag chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuizMode.entries.forEach { mode ->
                VbChoicePill(
                    text = mode.label,
                    selected = state.mode == mode,
                    onClick = { viewModel.start(mode, state.selectedTag) }
                )
            }
            state.allTags.forEach { tag ->
                VbChoicePill(
                    text = "#$tag",
                    selected = state.selectedTag == tag,
                    onClick = { viewModel.start(state.mode, if (state.selectedTag == tag) null else tag) }
                )
            }
        }

        when {
            state.loading -> {
                Text("Quiz hazırlanıyor...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            state.notEnoughWords -> {
                SnapCard(contentPadding = PaddingValues(24.dp)) {
                    Text(
                        text = "Yeterli kelime yok",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Çoktan seçmeli quiz için en az 4 kelime gerekiyor. Yazma modunu deneyebilir veya yeni kelimeler ekleyebilirsin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    TactileButton(
                        onClick = { viewModel.start(QuizMode.TYPING, state.selectedTag) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Yazma Modunu Dene") }
                }
            }
            state.done -> {
                val pct = if (state.questions.isEmpty()) 0 else (state.score * 100 / state.questions.size)
                SnapCard(contentPadding = PaddingValues(24.dp)) {
                    Text(
                        text = "Quiz Tamamlandı!",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${state.score} / ${state.questions.size} doğru (%$pct)",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (pct >= 70) colors.successGreen else colors.streakOrange,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(18.dp))
                    TactileButton(
                        onClick = { viewModel.start(state.mode, state.selectedTag) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Yeniden Başlat")
                    }
                    Spacer(Modifier.height(8.dp))
                    TactileSecondaryButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                        Text("Geri Dön")
                    }
                }
            }
            else -> {
                val q = state.current ?: return@Column
                SnapCard(contentPadding = PaddingValues(22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Soru ${state.index + 1} / ${state.questions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.mode == QuizMode.EN_TO_TR || state.answered) {
                            IconButton(onClick = { onSpeak(q.target.word) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val promptText = if (state.mode == QuizMode.EN_TO_TR) q.target.word else q.target.turkish
                    Text(
                        text = promptText,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.mode == QuizMode.EN_TO_TR && q.target.phonetic.isNotBlank()) {
                        Text(
                            text = q.target.phonetic,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (state.mode == QuizMode.TYPING) {
                    val hintPreview = if (state.revealedHints > 0) {
                        q.target.word.mapIndexed { idx, ch ->
                            if (idx < state.revealedHints || ch == ' ') ch else '_'
                        }.joinToString(" ")
                    } else null

                    OutlinedTextField(
                        value = state.typingInput,
                        onValueChange = viewModel::updateTyping,
                        label = { Text("İngilizce karşılığını yaz") },
                        singleLine = true,
                        enabled = !state.answered,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (hintPreview != null) {
                        Text(
                            text = "İpucu: $hintPreview",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!state.answered) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TactileSecondaryButton(
                                onClick = viewModel::revealHint,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Harf İpucu")
                            }
                            TactileButton(
                                onClick = viewModel::submitTyping,
                                enabled = state.typingInput.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Kontrol Et")
                            }
                        }
                    } else {
                        Text(
                            text = if (state.lastCorrect) "Doğru! ${q.target.word}" else "Doğru cevap: ${q.target.word}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (state.lastCorrect) colors.successGreen else colors.dangerRed
                        )
                    }
                } else {
                    q.options.forEach { option ->
                        val isTarget = option.id == q.target.id
                        val isSelected = option.id == state.selectedOptionId
                        val bg = when {
                            !state.answered -> MaterialTheme.colorScheme.surface
                            isTarget -> colors.successGreen
                            isSelected -> colors.dangerRed
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val shadow = when {
                            !state.answered -> colors.cardBorder
                            isTarget -> colors.successShadow
                            isSelected -> colors.dangerShadow
                            else -> colors.cardBorder
                        }
                        val fg = when {
                            state.answered && (isTarget || isSelected) -> Color.White
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        TactileButton(
                            onClick = { viewModel.pickOption(option) },
                            enabled = !state.answered || isTarget || isSelected,
                            containerColor = bg,
                            shadowColor = shadow,
                            contentColor = fg,
                            border = if (!state.answered) {
                                androidx.compose.foundation.BorderStroke(1.5.dp, colors.cardBorder)
                            } else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (state.mode == QuizMode.EN_TO_TR) option.turkish else option.word,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (state.answered) {
                    Spacer(Modifier.height(4.dp))
                    TactileButton(
                        onClick = viewModel::next,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (state.index + 1 >= state.questions.size) "Sonucu Gör" else "Sonraki Soru")
                    }
                }
            }
        }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/screens/StoryScreen.kt`
```kotlin
package com.snapword.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import com.snapword.app.ui.components.VbChoicePill
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StorySource(val label: String) {
    DUE("Tekrar Bekleyenler"),
    RECENT("Son Eklenenler"),
    HARDEST("Zorlandıklarım"),
    RANDOM("Rastgele")
}

private val STORY_LEVELS = listOf("A2", "B1", "B2", "C1")

data class StoryUiState(
    val source: StorySource = StorySource.DUE,
    val level: String = "B1",
    val loading: Boolean = false,
    val targetWords: List<WordEntry> = emptyList(),
    val story: GeminiTranslator.StoryResult? = null,
    val error: String? = null,
    val showTurkish: Boolean = false
)

class StoryViewModel(
    private val repository: WordRepository,
    private val prefs: PrefsStore
) : ViewModel() {
    private val _state = MutableStateFlow(StoryUiState())
    val state: StateFlow<StoryUiState> = _state.asStateFlow()

    fun setSource(source: StorySource) = _state.update { it.copy(source = source) }
    fun setLevel(level: String) = _state.update { it.copy(level = level) }
    fun toggleTurkish() = _state.update { it.copy(showTurkish = !it.showTurkish) }

    fun generate() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, showTurkish = false) }
            val all = repository.getAllWordsOnce()
            val chosen = when (_state.value.source) {
                StorySource.DUE -> {
                    val now = System.currentTimeMillis()
                    all.filter { !it.suspended && it.dueAt <= now }.take(6).ifEmpty { all.take(6) }
                }
                StorySource.RECENT -> all.sortedByDescending { it.createdAt }.take(6)
                StorySource.HARDEST -> all.filter { it.wrongCount > 0 }.sortedByDescending { it.wrongCount }.take(6)
                    .ifEmpty { all.take(6) }
                StorySource.RANDOM -> all.shuffled().take(6)
            }
            if (chosen.size < 2) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = "Hikâye üretmek için defterinde en az 2 kelime olmalı."
                    )
                }
                return@launch
            }
            runCatching {
                GeminiTranslator.generateStory(
                    words = chosen,
                    level = _state.value.level,
                    apiKey = prefs.getApiKey(),
                    model = prefs.getModel()
                )
            }.onSuccess { res ->
                _state.update {
                    it.copy(
                        loading = false,
                        targetWords = chosen,
                        story = res,
                        error = null
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = err.message ?: "Hikâye üretilemedi."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(repository: WordRepository, prefs: PrefsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    StoryViewModel(repository, prefs) as T
            }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryScreen(
    viewModel: StoryViewModel,
    isSpeaking: Boolean,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = SnapTheme.colors
    var selectedChipWord by remember { mutableStateOf<WordEntry?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                onStopSpeak()
                onBack()
            }) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
            }
            Text(
                text = "AI Mini Hikâye",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
        }

        SnapCard(contentPadding = PaddingValues(16.dp)) {
            Text(text = "Kelime Kaynağı", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StorySource.entries.forEach { src ->
                    VbChoicePill(
                        text = src.label,
                        selected = state.source == src,
                        onClick = { viewModel.setSource(src) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(text = "CEFR seviyesi", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                STORY_LEVELS.forEach { lv ->
                    VbChoicePill(
                        text = lv,
                        selected = state.level == lv,
                        onClick = { viewModel.setLevel(lv) }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            TactileButton(
                onClick = {
                    selectedChipWord = null
                    viewModel.generate()
                },
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                }
                Text(if (state.loading) "Hikâye yazılıyor…" else "Hikâye üret")
            }
        }

        state.error?.let { err ->
            SnapCard(containerColor = colors.dangerSoftBg, borderColor = colors.dangerRed.copy(alpha = 0.35f)) {
                Text(text = err, color = colors.dangerRed, style = MaterialTheme.typography.bodyMedium)
            }
        }

        state.story?.let { story ->
            SnapCard(contentPadding = PaddingValues(18.dp)) {
                Text(text = story.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Model: ${story.usedModel} • ${state.level}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                val highlighted = remember(story.storyEn, state.targetWords) {
                    buildAnnotatedString {
                        append(story.storyEn)
                        val lowerStory = story.storyEn.lowercase()
                        for (w in state.targetWords) {
                            val needle = w.word.trim().lowercase()
                            if (needle.length < 2) continue
                            var idx = lowerStory.indexOf(needle)
                            while (idx >= 0) {
                                addStyle(
                                    SpanStyle(
                                        color = colors.violetAccent,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    start = idx,
                                    end = (idx + needle.length).coerceAtMost(story.storyEn.length)
                                )
                                idx = lowerStory.indexOf(needle, idx + needle.length)
                            }
                        }
                    }
                }
                Text(text = highlighted, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TactileSecondaryButton(
                        onClick = { if (isSpeaking) onStopSpeak() else onSpeak(story.storyEn) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(if (isSpeaking) "Durdur" else "Dinle")
                    }
                    TactileSecondaryButton(
                        onClick = viewModel::toggleTurkish,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (state.showTurkish) "Gizle" else "Türkçesi")
                    }
                }
                AnimatedVisibility(visible = state.showTurkish && story.storyTr.isNotBlank()) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = story.storyTr,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            if (state.targetWords.isNotEmpty()) {
                SnapCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Hikâyedeki Kelimeler (dinlemek & anlamı görmek için dokun)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.targetWords.forEach { w ->
                            AssistChip(
                                onClick = {
                                    selectedChipWord = w
                                    onSpeak(w.word)
                                },
                                label = { Text(w.word) }
                            )
                        }
                    }
                    selectedChipWord?.let { w ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = colors.softAccentBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${w.word}: ",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = w.turkish,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
```

## `app/src/main/java/com/snapword/app/ui/popup/LookupViewModel.kt`
```kotlin
package com.snapword.app.ui.popup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import kotlinx.coroutines.flow.StateFlow

class LookupViewModel(
    repository: WordRepository,
    pipeline: TranslationPipeline,
    autoSaveProvider: () -> Boolean,
    onScheduleDeferredEnrich: (Long) -> Unit = {},
    onScheduleDelayedSweep: () -> Unit = {}
) : ViewModel() {

    private val controller = LookupController(
        scope = viewModelScope,
        repository = repository,
        pipeline = pipeline,
        autoSaveProvider = autoSaveProvider,
        onScheduleDeferredEnrich = onScheduleDeferredEnrich,
        onScheduleDelayedSweep = onScheduleDelayedSweep
    )

    val state: StateFlow<LookupUiState> = controller.state
    val hasRequest: Boolean get() = controller.hasRequest

    fun startWithText(rawText: String) = controller.startWithText(rawText)
    fun startWaitingForClipboard() = controller.startWaitingForClipboard()
    fun onClipboardResolved(text: String) = controller.onClipboardResolved(text)
    fun selectWordFromMessage(token: String) = controller.selectWordFromMessage(token)
    fun selectCandidate(word: String) = controller.selectCandidate(word)
    fun submitManualQuery(text: String) = controller.submitManualQuery(text)
    fun translateWholeMessage() = controller.translateWholeMessage()
    fun refreshCurrent() = controller.refreshCurrent()
    fun retryCurrent() = controller.retryCurrent()
    fun saveManual() = controller.saveManual()
    fun undo() = controller.undo()

    override fun onCleared() {
        controller.dispose()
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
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
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.theme.IpaFontFamily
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
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uiState.pickableWords.forEach { token ->
                                    VbChoicePill(
                                        text = token,
                                        selected = !uiState.sentenceMode && uiState.activeQuery.equals(token, ignoreCase = true),
                                        onClick = { onSelectWord(token) }
                                    )
                                }
                                VbChoicePill(
                                    text = "Tümünü çevir",
                                    selected = uiState.sentenceMode,
                                    onClick = onTranslateSentence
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
                                    text = "VocaBolt Hızlı Çeviri",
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
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            TactileButton(
                                onClick = { onSubmitManual(manualBoxText) },
                                enabled = manualBoxText.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Çevir ve kaydet")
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
                        val readyEvent = uiState.event as? LookupEvent.Ready
                        HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.7f))
                        PopupStickyFooter(
                            autoSave = autoSave,
                            skippedAutoSave = readyEvent?.skippedAutoSave == true,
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
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = IpaFontFamily),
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
    skippedAutoSave: Boolean,
    savedManually: Boolean,
    undone: Boolean,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SnapTheme.colors
    val effectivelySaved = (autoSave && !skippedAutoSave) || savedManually
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (effectivelySaved) {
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
                        text = "Sıraya eklendi",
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
                        Text("Geri al")
                    }
                } else {
                    TactileButton(onClick = onSaveManual, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Tekrar kaydet")
                    }
                }
                TactileButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(if (undone) "Kapat" else "Tamam")
                }
            }
        } else {
            if (skippedAutoSave) {
                Text(
                    text = "Sık kullanılan sözcük · otomatik kaydedilmedi",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.dim
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Kapat")
                }
                TactileButton(onClick = onSaveManual, modifier = Modifier.weight(1f)) {
                    Text("Kaydet")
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
            label = "VocaBolt Çevir"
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

## `app/src/test/java/com/snapword/app/RoomWordStoreContractTest.kt`
```kotlin
package com.snapword.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.local.WordStoreContractTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomWordStoreContractTest : WordStoreContractTest() {

    private val openDbs = mutableMapOf<WordStore, SnapWordDatabase>()

    override fun createStore(): WordStore {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SnapWordDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        return RoomWordStore(db.wordDao()).also { openDbs[it] = db }
    }

    override fun closeStore(store: WordStore) {
        openDbs.remove(store)?.close()
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/Main.kt`
```kotlin
package com.vocabolt.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.snapword.app.domain.ThemeMode
import com.snapword.app.domain.WordEntry
import com.sun.jna.Native
import com.vocabolt.desktop.data.DesktopOfflineDictionary
import com.vocabolt.desktop.data.DesktopPaths
import com.vocabolt.desktop.data.SqliteWordStore
import com.vocabolt.desktop.platform.SingleInstanceGuard
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.VocaBoltMainWindowAndTray
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.popup.LookupPopupWindow
import com.vocabolt.desktop.ui.theme.VocaBoltTheme
import com.vocabolt.desktop.util.DesktopCrashLog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.awt.Desktop
import java.io.File
import java.nio.file.Files
import javax.swing.JOptionPane
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    if ("--smoke-test" in args) {
        val outIdx = args.indexOf("--smoke-test-out")
        val outFile = if (outIdx >= 0 && outIdx + 1 < args.size) File(args[outIdx + 1]) else null
        runSmokeTest(outFile)
        return
    }

    val paths = DesktopPaths()
    paths.ensureDirectories()
    val crashLog = DesktopCrashLog(paths.crashLogFile)
    crashLog.install()

    val guard = SingleInstanceGuard(paths.lockFile, paths.portFile)
    var appStateRef: DesktopAppState? = null
    val acquired = guard.acquireOrSignalExisting {
        appStateRef?.showMainWindow()
    }
    if (!acquired) {
        exitProcess(0)
    }

    paths.migrateLegacyData()

    val appState = try {
        DesktopAppState(paths, crashLog, guard)
    } catch (t: Throwable) {
        crashLog.record(t)
        runCatching { guard.close() }
        showStartupErrorWindow(t, paths)
        exitProcess(1)
    }

    if ("--tray" in args) {
        appState.mainWindowVisible = false
    }
    appStateRef = appState
    appState.startServices()

    application(exitProcessOnExit = true) {
        val settings by appState.prefs.settings.collectAsState()
        VocaBoltTheme(themeMode = settings.themeMode) {
            VocaBoltMainWindowAndTray(
                appState = appState,
                onExitCompletely = { appState.close() }
            )
            LookupPopupWindow(appState = appState)
        }
    }
}

private fun showStartupErrorWindow(error: Throwable, paths: DesktopPaths) {
    val message = error.message?.takeIf { it.isNotBlank() } ?: error::class.java.simpleName
    val backups = runCatching {
        paths.safetyBackupDir.listFiles { f -> f.isFile && f.name.endsWith(".json", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.take(5)
            ?.map { it.name }
            .orEmpty()
    }.getOrDefault(emptyList())

    val shownCompose = runCatching {
        application(exitProcessOnExit = false) {
            VocaBoltTheme(themeMode = ThemeMode.SYSTEM) {
                Window(
                    onCloseRequest = ::exitApplication,
                    title = "VocaBolt — Açılış Hatası",
                    state = rememberWindowState(size = DpSize(560.dp, 380.dp))
                ) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("VocaBolt veritabanını açamadı", style = MaterialTheme.typography.headlineSmall)
                            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            Text(
                                "Veri klasörü: ${paths.rootDir.absolutePath}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                if (backups.isEmpty()) {
                                    "Güvenlik yedeği klasöründe henüz dosya yok: ${paths.safetyBackupDir.absolutePath}"
                                } else {
                                    "Güvenlik yedekleri (${paths.safetyBackupDir.absolutePath}):\n" +
                                        backups.joinToString("\n") { "• $it" }
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                VbButton("Veri klasörünü aç", primary = false, onClick = { openFolder(paths.rootDir) })
                                VbButton("Yedekleri aç", primary = false, onClick = { openFolder(paths.safetyBackupDir) })
                                Spacer(Modifier.weight(1f))
                                VbButton("Kapat", primary = true, onClick = ::exitApplication)
                            }
                        }
                    }
                }
            }
        }
    }.isSuccess

    if (!shownCompose) {
        val body = buildString {
            appendLine("VocaBolt veritabanını açamadı:")
            appendLine(message)
            appendLine()
            appendLine("Veri klasörü: ${paths.rootDir.absolutePath}")
            appendLine("Güvenlik yedekleri: ${paths.safetyBackupDir.absolutePath}")
            if (backups.isNotEmpty()) {
                appendLine()
                backups.forEach { appendLine("• $it") }
            }
        }
        runCatching {
            JOptionPane.showMessageDialog(null, body, "VocaBolt — Açılış Hatası", JOptionPane.ERROR_MESSAGE)
        }
    }
}

private fun openFolder(dir: File) {
    runCatching {
        dir.mkdirs()
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(dir)
        }
    }
}

/**
 * Kurulmuş jlink/jpackage paketi içinde `java.sql`, `sqlite-jdbc`, FTS4, gömülü sözlük,
 * yazım önerisi ve JNA çalışma zamanı bağımlılıklarının eksik olmadığını GUI açmadan doğrular.
 */
private fun runSmokeTest(outFile: File?) {
    val tmpDir: File = Files.createTempDirectory("vocabolt-smoke-").toFile()
    try {
        // 1) SQLite + FTS4 + tetikleyiciler
        SqliteWordStore(File(tmpDir, "smoke.db")).use { store ->
            runBlocking {
                val id = store.insertWord(WordEntry(word = "resilient", turkish = "dayanıklı"))
                check(id > 0L) { "Insert failed" }
                val fts = store.observeFtsSearch("resil*").first()
                check(fts.size == 1 && fts.first().word == "resilient") { "FTS4 failed" }
            }
        }
        // 2) Gömülü sözlük (.db.bin -> açma + İngilizce + Türkçe + yazım önerisi sorgusu)
        DesktopOfflineDictionary(File(tmpDir, "dict")).use { dict ->
            runBlocking {
                dict.warmUp()
                val pen = dict.lookup("pen")
                check(pen != null && pen.word == "pen") { "Dictionary lookup 'pen' failed" }
                val kalem = dict.turkishCandidates("kalem")
                check(kalem.size >= 2) { "Dictionary turkishCandidates 'kalem' failed" }
                val suggestions = dict.spellSuggestions("quailty")
                check(suggestions.any { it.word == "quality" }) { "Dictionary spellSuggestions 'quailty' failed" }
            }
        }
        // 3) JNA native erişilebilirlik kontrolü
        check(Native.VERSION.isNotBlank()) { "JNA unavailable" }
        outFile?.apply {
            parentFile?.mkdirs()
            writeText("SMOKE_TEST_OK\n", Charsets.UTF_8)
        }
        println("SMOKE_TEST_OK")
    } catch (t: Throwable) {
        val msg = "SMOKE_TEST_FAILED\n${t.stackTraceToString()}\n"
        runCatching {
            outFile?.apply {
                parentFile?.mkdirs()
                writeText(msg, Charsets.UTF_8)
            }
        }
        System.err.println(msg)
        exitProcess(1)
    } finally {
        runCatching { tmpDir.deleteRecursively() }
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/util/DesktopCrashLog.kt`
```kotlin
package com.vocabolt.desktop.util

import java.io.File
import java.util.Date

/** Son çökmeyi yalnızca yerel diskte saklar; hiçbir yere göndermez. */
class DesktopCrashLog(private val file: File) {

    fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            record(error)
            previous?.uncaughtException(thread, error)
        }
    }

    fun record(error: Throwable) {
        runCatching {
            file.parentFile?.mkdirs()
            val header = "VocaBolt PC 1.0\n" +
                "${System.getProperty("os.name")} ${System.getProperty("os.version")} / " +
                "Java ${System.getProperty("java.version")}\n${Date()}\n\n"
            file.writeText((header + error.stackTraceToString()).take(MAX_CHARS), Charsets.UTF_8)
        }
    }

    fun read(): String? =
        runCatching { file.takeIf { it.exists() }?.readText(Charsets.UTF_8) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }

    fun clear() {
        runCatching { file.delete() }
    }

    companion object {
        private const val MAX_CHARS = 20_000
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopPaths.kt`
```kotlin
package com.vocabolt.desktop.data

import java.io.File

class DesktopPaths(val rootDir: File = defaultRootDir()) {
    val dbFile: File get() = File(rootDir, "vocabolt.db")
    val dictDir: File get() = File(rootDir, "dict")
    val settingsFile: File get() = File(rootDir, "settings.json")
    val secretFile: File get() = File(rootDir, "secret.bin")
    val crashLogFile: File get() = File(rootDir, "last_crash.txt")
    val safetyBackupDir: File get() = File(rootDir, "safety-backups")
    val lockFile: File get() = File(rootDir, "instance.lock")
    val portFile: File get() = File(rootDir, "instance.port")

    fun ensureDirectories() {
        rootDir.mkdirs()
        dictDir.mkdirs()
        safetyBackupDir.mkdirs()
    }

    /** Kurulum klasöründe kalmış eski veriyi bir kez kopyalar. Tek kopya kilidi alındıktan sonra, DB açılmadan çağır. */
    fun migrateLegacyData(legacyDir: File? = defaultLegacyDir()) {
        val old = legacyDir ?: return
        val sameDir = runCatching { old.canonicalFile == rootDir.canonicalFile }.getOrDefault(false)
        if (sameDir || dbFile.exists() || !File(old, "vocabolt.db").exists()) return
        ensureDirectories()
        // Ana DB en son kopyalanır; yarıda kalırsa sonraki açılışta yeniden denenir.
        listOf("vocabolt.db-wal", "settings.json", "secret.bin", "vocabolt.db").forEach { name ->
            val src = File(old, name)
            if (src.exists()) {
                runCatching { src.copyTo(File(rootDir, name), overwrite = true) }
            }
        }
        val oldSafety = File(old, "safety-backups")
        if (oldSafety.isDirectory) {
            oldSafety.listFiles { f -> f.isFile && f.name.endsWith(".json", ignoreCase = true) }
                ?.forEach { src ->
                    val dst = File(safetyBackupDir, src.name)
                    if (!dst.exists()) {
                        runCatching { src.copyTo(dst, overwrite = false) }
                    }
                }
        }
    }

    companion object {
        fun isWindows(): Boolean =
            System.getProperty("os.name").orEmpty().lowercase().contains("win")

        fun defaultRootDir(): File {
            val localAppData = System.getenv("LOCALAPPDATA")
            return if (isWindows() && !localAppData.isNullOrBlank()) {
                File(localAppData, "VocaBoltData")
            } else {
                File(System.getProperty("user.home"), ".local/share/VocaBoltData")
            }
        }

        fun defaultLegacyDir(): File? {
            val localAppData = System.getenv("LOCALAPPDATA")
            return if (isWindows() && !localAppData.isNullOrBlank()) {
                File(localAppData, "VocaBolt")
            } else {
                File(System.getProperty("user.home"), ".local/share/VocaBolt")
            }
        }
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/data/SqliteWordStore.kt`
```kotlin
package com.vocabolt.desktop.data

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.TransactionRunner
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Statement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext

/**
 * Room v3 şemasının (`3.json`) SQLite JDBC karşılığı.
 * Tek bağlantı + re-entrant `TxContext` + `Mutex` ile güvenli eşzamanlı yazma,
 * `dataVersion` sayacı ile reaktif Flow güncellemeleri sağlar.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SqliteWordStore(
    private val dbFile: File?
) : WordStore, TransactionRunner, Closeable {

    private class TxContext : CoroutineContext.Element {
        override val key: CoroutineContext.Key<TxContext> get() = Key
        var dirty: Boolean = false

        companion object Key : CoroutineContext.Key<TxContext>
    }

    private val mutex = Mutex()
    private val dataVersion = MutableStateFlow(0L)
    private val connection: Connection

    init {
        Class.forName("org.sqlite.JDBC")
        val url = if (dbFile != null) {
            dbFile.parentFile?.mkdirs()
            "jdbc:sqlite:${dbFile.absolutePath}"
        } else {
            "jdbc:sqlite::memory:"
        }
        connection = DriverManager.getConnection(url)
        connection.autoCommit = true
        try {
            initSchema(connection)
        } catch (t: Throwable) {
            runCatching { connection.close() }
            throw t
        }
    }

    private fun initSchema(conn: Connection) {
        conn.createStatement().use { st ->
            if (dbFile != null) {
                st.execute("PRAGMA journal_mode = WAL")
            }
            st.execute("PRAGMA busy_timeout = 5000")
            val version = st.executeQuery("PRAGMA user_version").use { rs ->
                if (rs.next()) rs.getInt(1) else 0
            }
            when {
                version == 0 -> {
                    SCHEMA_STATEMENTS.forEach { st.execute(it) }
                    st.execute("PRAGMA user_version = $SCHEMA_VERSION")
                }
                version == SCHEMA_VERSION -> Unit
                version > SCHEMA_VERSION -> throw IllegalStateException(
                    "Veritabanı daha yeni bir VocaBolt sürümüne ait (şema v$version, desteklenen v$SCHEMA_VERSION). Uygulamayı güncelle."
                )
                else -> throw IllegalStateException("Desteklenmeyen veritabanı şema sürümü: v$version.")
            }
        }
    }

    override suspend fun <T> run(block: suspend () -> T): T {
        if (coroutineContext[TxContext] != null) {
            return block()
        }
        return mutex.withLock {
            val tx = TxContext()
            connection.createStatement().use { it.execute("BEGIN IMMEDIATE") }
            try {
                val result = withContext(tx) { block() }
                connection.createStatement().use { it.execute("COMMIT") }
                if (tx.dirty) bumpVersion()
                result
            } catch (e: Throwable) {
                runCatching { connection.createStatement().use { it.execute("ROLLBACK") } }
                throw e
            }
        }
    }

    private suspend fun <T> withDb(isWrite: Boolean = false, block: (Connection) -> T): T =
        withContext(Dispatchers.IO) {
            val activeTx = coroutineContext[TxContext]
            if (activeTx != null) {
                val result = block(connection)
                if (isWrite) activeTx.dirty = true
                result
            } else {
                mutex.withLock {
                    val result = block(connection)
                    if (isWrite) bumpVersion()
                    result
                }
            }
        }

    private fun bumpVersion() {
        dataVersion.value = dataVersion.value + 1L
    }

    private fun <T> observeQuery(query: (Connection) -> T): Flow<T> =
        dataVersion.mapLatest {
            withDb(isWrite = false, block = query)
        }.flowOn(Dispatchers.IO)

    override fun observeAllWords(): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList("SELECT * FROM words ORDER BY updated_at DESC") { it.toWordEntry() }
    }

    override fun observeById(id: Long): Flow<WordEntry?> = observeQuery { conn ->
        conn.queryOne("SELECT * FROM words WHERE id = ? LIMIT 1", id) { it.toWordEntry() }
    }

    override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList(
            """
            SELECT words.* FROM words
            JOIN words_fts ON words.id = words_fts.rowid
            WHERE words_fts MATCH ?
            ORDER BY words.updated_at DESC
            """.trimIndent(),
            ftsQuery
        ) { it.toWordEntry() }
    }

    override fun observeTotalCount(): Flow<Int> = observeQuery { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words")
    }

    override fun observeLearnedCount(): Flow<Int> = observeQuery { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words WHERE learned = 1")
    }

    override fun observeDueCount(now: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words WHERE suspended = 0 AND due_at <= ?", now)
    }

    override fun observeDueReviewCount(now: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM words
            WHERE suspended = 0 AND due_at <= ?
              AND NOT (last_reviewed_at = 0 AND srs_reps = 0 AND learned = 0)
            """.trimIndent(),
            now
        )
    }

    override fun observeUnseenCount(now: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM words
            WHERE suspended = 0 AND due_at <= ?
              AND last_reviewed_at = 0 AND srs_reps = 0 AND learned = 0
            """.trimIndent(),
            now
        )
    }

    override fun observeIntroducedSince(since: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM (
                SELECT MIN(reviewed_at) AS first_at FROM reviews WHERE kind = 'review' GROUP BY word_id
            ) WHERE first_at >= ?
            """.trimIndent(),
            since
        )
    }

    override fun observeMostLooked(): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList("SELECT * FROM words ORDER BY lookup_count DESC, updated_at DESC LIMIT 5") { it.toWordEntry() }
    }

    override fun observeHardest(): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList("SELECT * FROM words WHERE wrong_count > 0 ORDER BY wrong_count DESC, correct_count ASC LIMIT 5") { it.toWordEntry() }
    }

    override fun observeNonEmptyTags(): Flow<List<String>> = observeQuery { conn ->
        conn.queryList("SELECT tags FROM words WHERE tags != ''") { it.getString(1).orEmpty() }
    }

    override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> = observeQuery { conn ->
        conn.queryList(
            """
            SELECT date(reviewed_at / 1000, 'unixepoch', 'localtime') AS day,
                   COUNT(*) AS total,
                   SUM(CASE WHEN correct = 1 THEN 1 ELSE 0 END) AS correct
            FROM reviews
            GROUP BY day
            ORDER BY day DESC
            """.trimIndent()
        ) { rs ->
            DailyReviewStat(
                day = rs.getString(1).orEmpty(),
                total = rs.getInt(2),
                correct = rs.getInt(3)
            )
        }
    }

    override fun observeWordCreationDays(): Flow<List<String>> = observeQuery { conn ->
        conn.queryList("SELECT DISTINCT date(created_at / 1000, 'unixepoch', 'localtime') FROM words ORDER BY 1 DESC") {
            it.getString(1).orEmpty()
        }
    }

    override suspend fun findByWordLower(wordLower: String): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT * FROM words WHERE word_lower = ? LIMIT 1", wordLower) { it.toWordEntry() }
    }

    override suspend fun getById(id: Long): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT * FROM words WHERE id = ? LIMIT 1", id) { it.toWordEntry() }
    }

    override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = withDb { conn ->
        conn.queryList(
            """
            SELECT id FROM words
            WHERE enrich_state = 'PENDING' AND updated_at < ?
            ORDER BY updated_at ASC
            LIMIT ?
            """.trimIndent(),
            before,
            limit
        ) { it.getLong(1) }
    }

    override suspend fun requeueFailed() {
        withDb(isWrite = true) { conn ->
            conn.createStatement().use {
                it.executeUpdate("UPDATE words SET enrich_state = 'PENDING' WHERE enrich_state = 'FAILED'")
            }
        }
    }

    override suspend fun getAllWordsOnce(): List<WordEntry> = withDb { conn ->
        conn.queryList("SELECT * FROM words ORDER BY updated_at DESC") { it.toWordEntry() }
    }

    override suspend fun getDueWordsOnce(now: Long): List<WordEntry> = withDb { conn ->
        conn.queryList(
            "SELECT * FROM words WHERE suspended = 0 AND due_at <= ? ORDER BY due_at ASC",
            now
        ) { it.toWordEntry() }
    }

    override suspend fun getDueCountOnce(now: Long): Int = withDb { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words WHERE suspended = 0 AND due_at <= ?", now)
    }

    override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT * FROM words WHERE id != ? ORDER BY RANDOM() LIMIT 1", excludeId) { it.toWordEntry() }
    }

    override suspend fun getAnyRandomWord(): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT * FROM words ORDER BY RANDOM() LIMIT 1") { it.toWordEntry() }
    }

    override suspend fun insertWord(entry: WordEntry): Long = withDb(isWrite = true) { conn ->
        val normalized = normalizeForWrite(entry)
        val hasExplicitId = normalized.id > 0L
        val sql = if (hasExplicitId) {
            """
            INSERT INTO words (
                id, word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """.trimIndent()
        } else {
            """
            INSERT INTO words (
                word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """.trimIndent()
        }
        conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            var idx = 1
            if (hasExplicitId) ps.setLong(idx++, normalized.id)
            bindWordFields(ps, idx, normalized)
            ps.executeUpdate()
            if (hasExplicitId) {
                normalized.id
            } else {
                ps.generatedKeys.use { gk -> if (gk.next()) gk.getLong(1) else conn.lastInsertRowId() }
            }
        }
    }

    override suspend fun upsertRestore(entry: WordEntry): Long = withDb(isWrite = true) { conn ->
        val normalized = normalizeForWrite(entry)
        if (normalized.id <= 0L) {
            return@withDb insertWordInternal(conn, normalized)
        }
        val sql = """
            INSERT INTO words (
                id, word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            ON CONFLICT(id) DO UPDATE SET
                word = excluded.word,
                word_lower = excluded.word_lower,
                phonetic = excluded.phonetic,
                part_of_speech = excluded.part_of_speech,
                turkish = excluded.turkish,
                example_en = excluded.example_en,
                example_tr = excluded.example_tr,
                synonyms = excluded.synonyms,
                antonyms = excluded.antonyms,
                level = excluded.level,
                note = excluded.note,
                tags = excluded.tags,
                search_norm = excluded.search_norm,
                learned = excluded.learned,
                lookup_count = excluded.lookup_count,
                created_at = excluded.created_at,
                updated_at = excluded.updated_at,
                srs_interval = excluded.srs_interval,
                srs_ease = excluded.srs_ease,
                srs_reps = excluded.srs_reps,
                due_at = excluded.due_at,
                last_reviewed_at = excluded.last_reviewed_at,
                correct_count = excluded.correct_count,
                wrong_count = excluded.wrong_count,
                enrich_state = excluded.enrich_state,
                suspended = excluded.suspended,
                context_sentence = excluded.context_sentence
        """.trimIndent()
        conn.prepareStatement(sql).use { ps ->
            ps.setLong(1, normalized.id)
            bindWordFields(ps, 2, normalized)
            ps.executeUpdate()
            normalized.id
        }
    }

    private fun insertWordInternal(conn: Connection, normalized: NormalizedWord): Long {
        val sql = """
            INSERT INTO words (
                word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
        return conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            bindWordFields(ps, 1, normalized)
            ps.executeUpdate()
            ps.generatedKeys.use { gk -> if (gk.next()) gk.getLong(1) else conn.lastInsertRowId() }
        }
    }

    override suspend fun updateWord(entry: WordEntry) {
        withDb(isWrite = true) { conn ->
            val n = normalizeForWrite(entry)
            val sql = """
                UPDATE words SET
                    word = ?, word_lower = ?, phonetic = ?, part_of_speech = ?, turkish = ?,
                    example_en = ?, example_tr = ?, synonyms = ?, antonyms = ?, level = ?,
                    note = ?, tags = ?, search_norm = ?, learned = ?, lookup_count = ?,
                    created_at = ?, updated_at = ?, srs_interval = ?, srs_ease = ?, srs_reps = ?,
                    due_at = ?, last_reviewed_at = ?, correct_count = ?, wrong_count = ?,
                    enrich_state = ?, suspended = ?, context_sentence = ?
                WHERE id = ?
            """.trimIndent()
            conn.prepareStatement(sql).use { ps ->
                val next = bindWordFields(ps, 1, n)
                ps.setLong(next, n.id)
                ps.executeUpdate()
            }
        }
    }

    override suspend fun deleteWordById(id: Long) {
        withDb(isWrite = true) { conn ->
            conn.prepareStatement("DELETE FROM words WHERE id = ?").use { ps ->
                ps.setLong(1, id)
                ps.executeUpdate()
            }
        }
    }

    override suspend fun getAllReviewsOnce(): List<ReviewRecord> = withDb { conn ->
        conn.queryList("SELECT id, word_id, reviewed_at, correct, kind, grade, prev_interval, ease FROM reviews ORDER BY reviewed_at ASC") { rs ->
            ReviewRecord(
                id = rs.getLong(1),
                wordId = rs.getLong(2),
                reviewedAt = rs.getLong(3),
                correct = rs.getInt(4) != 0,
                kind = rs.getString(5).orEmpty(),
                grade = rs.getString(6).orEmpty(),
                prevInterval = rs.getInt(7),
                ease = rs.getDouble(8)
            )
        }
    }

    override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = withDb { conn ->
        conn.queryInt(
            "SELECT COUNT(*) FROM reviews WHERE word_id = ? AND reviewed_at = ? AND kind = ?",
            wordId,
            reviewedAt,
            kind
        )
    }

    override suspend fun insertReview(review: ReviewRecord): Long = withDb(isWrite = true) { conn ->
        val sql = """
            INSERT INTO reviews (word_id, reviewed_at, correct, kind, grade, prev_interval, ease)
            VALUES (?,?,?,?,?,?,?)
        """.trimIndent()
        conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            ps.setLong(1, review.wordId)
            ps.setLong(2, review.reviewedAt)
            ps.setInt(3, if (review.correct) 1 else 0)
            ps.setString(4, review.kind)
            ps.setString(5, review.grade)
            ps.setInt(6, review.prevInterval)
            ps.setDouble(7, review.ease)
            ps.executeUpdate()
            ps.generatedKeys.use { gk -> if (gk.next()) gk.getLong(1) else conn.lastInsertRowId() }
        }
    }

    override suspend fun deleteLatestReviewForWord(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.prepareStatement(
                """
                DELETE FROM reviews WHERE id = (
                    SELECT id FROM reviews WHERE word_id = ? ORDER BY reviewed_at DESC, id DESC LIMIT 1
                )
                """.trimIndent()
            ).use { ps ->
                ps.setLong(1, wordId)
                ps.executeUpdate()
            }
        }
    }

    override suspend fun incrementCorrect(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate("UPDATE words SET correct_count = correct_count + 1 WHERE id = ?", wordId)
        }
    }

    override suspend fun incrementWrong(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate("UPDATE words SET wrong_count = wrong_count + 1 WHERE id = ?", wordId)
        }
    }

    override suspend fun decrementCorrect(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate(
                "UPDATE words SET correct_count = CASE WHEN correct_count > 0 THEN correct_count - 1 ELSE 0 END WHERE id = ?",
                wordId
            )
        }
    }

    override suspend fun decrementWrong(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate(
                "UPDATE words SET wrong_count = CASE WHEN wrong_count > 0 THEN wrong_count - 1 ELSE 0 END WHERE id = ?",
                wordId
            )
        }
    }

    override fun close() {
        runCatching { connection.close() }
    }

    private data class NormalizedWord(
        val id: Long,
        val word: String,
        val wordLower: String,
        val phonetic: String,
        val partOfSpeech: String,
        val turkish: String,
        val exampleEn: String,
        val exampleTr: String,
        val synonyms: String,
        val antonyms: String,
        val level: String,
        val note: String,
        val tags: String,
        val searchNorm: String,
        val learned: Boolean,
        val lookupCount: Int,
        val createdAt: Long,
        val updatedAt: Long,
        val srsInterval: Int,
        val srsEase: Double,
        val srsReps: Int,
        val dueAt: Long,
        val lastReviewedAt: Long,
        val correctCount: Int,
        val wrongCount: Int,
        val enrichState: String,
        val suspended: Boolean,
        val contextSentence: String
    )

    private fun normalizeForWrite(entry: WordEntry): NormalizedWord = NormalizedWord(
        id = entry.id,
        word = entry.word.trim(),
        wordLower = SearchFold.normalizeKey(entry.word),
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
        searchNorm = SearchFold.buildSearchNorm(entry.word, entry.turkish, entry.note, entry.tags, entry.synonyms),
        learned = entry.learned,
        lookupCount = entry.lookupCount,
        createdAt = entry.createdAt,
        updatedAt = entry.updatedAt,
        srsInterval = entry.srsInterval,
        srsEase = entry.srsEase,
        srsReps = entry.srsReps,
        dueAt = entry.dueAt,
        lastReviewedAt = entry.lastReviewedAt,
        correctCount = entry.correctCount,
        wrongCount = entry.wrongCount,
        enrichState = entry.enrichState,
        suspended = entry.suspended,
        contextSentence = entry.contextSentence.trim()
    )

    private fun bindWordFields(ps: PreparedStatement, startIndex: Int, n: NormalizedWord): Int {
        var i = startIndex
        ps.setString(i++, n.word)
        ps.setString(i++, n.wordLower)
        ps.setString(i++, n.phonetic)
        ps.setString(i++, n.partOfSpeech)
        ps.setString(i++, n.turkish)
        ps.setString(i++, n.exampleEn)
        ps.setString(i++, n.exampleTr)
        ps.setString(i++, n.synonyms)
        ps.setString(i++, n.antonyms)
        ps.setString(i++, n.level)
        ps.setString(i++, n.note)
        ps.setString(i++, n.tags)
        ps.setString(i++, n.searchNorm)
        ps.setInt(i++, if (n.learned) 1 else 0)
        ps.setInt(i++, n.lookupCount)
        ps.setLong(i++, n.createdAt)
        ps.setLong(i++, n.updatedAt)
        ps.setInt(i++, n.srsInterval)
        ps.setDouble(i++, n.srsEase)
        ps.setInt(i++, n.srsReps)
        ps.setLong(i++, n.dueAt)
        ps.setLong(i++, n.lastReviewedAt)
        ps.setInt(i++, n.correctCount)
        ps.setInt(i++, n.wrongCount)
        ps.setString(i++, n.enrichState)
        ps.setInt(i++, if (n.suspended) 1 else 0)
        ps.setString(i++, n.contextSentence)
        return i
    }

    private fun ResultSet.toWordEntry(): WordEntry = WordEntry(
        id = getLong("id"),
        word = getString("word").orEmpty(),
        phonetic = getString("phonetic").orEmpty(),
        partOfSpeech = getString("part_of_speech").orEmpty(),
        turkish = getString("turkish").orEmpty(),
        exampleEn = getString("example_en").orEmpty(),
        exampleTr = getString("example_tr").orEmpty(),
        synonyms = getString("synonyms").orEmpty(),
        antonyms = getString("antonyms").orEmpty(),
        level = getString("level").orEmpty(),
        note = getString("note").orEmpty(),
        tags = getString("tags").orEmpty(),
        learned = getInt("learned") != 0,
        lookupCount = getInt("lookup_count"),
        createdAt = getLong("created_at"),
        updatedAt = getLong("updated_at"),
        srsInterval = getInt("srs_interval"),
        srsEase = getDouble("srs_ease"),
        srsReps = getInt("srs_reps"),
        dueAt = getLong("due_at"),
        lastReviewedAt = getLong("last_reviewed_at"),
        correctCount = getInt("correct_count"),
        wrongCount = getInt("wrong_count"),
        contextSentence = getString("context_sentence").orEmpty(),
        suspended = getInt("suspended") != 0,
        enrichState = getString("enrich_state").orEmpty().ifBlank { WordEntry.ENRICH_DONE }
    )

    private fun PreparedStatement.bindArgs(args: Array<out Any>) {
        args.forEachIndexed { idx, arg ->
            when (arg) {
                is Long -> setLong(idx + 1, arg)
                is Int -> setInt(idx + 1, arg)
                is Double -> setDouble(idx + 1, arg)
                is String -> setString(idx + 1, arg)
                else -> setObject(idx + 1, arg)
            }
        }
    }

    private fun <T> Connection.queryList(sql: String, vararg args: Any, mapper: (ResultSet) -> T): List<T> =
        prepareStatement(sql).use { ps ->
            ps.bindArgs(args)
            ps.executeQuery().use { rs ->
                buildList { while (rs.next()) add(mapper(rs)) }
            }
        }

    private fun <T> Connection.queryOne(sql: String, vararg args: Any, mapper: (ResultSet) -> T): T? =
        queryList(sql, *args, mapper = mapper).firstOrNull()

    private fun Connection.queryInt(sql: String, vararg args: Any): Int =
        prepareStatement(sql).use { ps ->
            ps.bindArgs(args)
            ps.executeQuery().use { rs -> if (rs.next()) rs.getInt(1) else 0 }
        }

    private fun Connection.executeUpdate(sql: String, vararg args: Any): Int =
        prepareStatement(sql).use { ps ->
            ps.bindArgs(args)
            ps.executeUpdate()
        }

    private fun Connection.lastInsertRowId(): Long =
        createStatement().use { st ->
            st.executeQuery("SELECT last_insert_rowid()").use { rs -> if (rs.next()) rs.getLong(1) else 0L }
        }

    companion object {
        private const val SCHEMA_VERSION = 3

        // Room 3.json şemasından birebir alındı (FTS4 + içerik senkronizasyon tetikleyicileri dahil).
        private val SCHEMA_STATEMENTS = listOf(
            "CREATE TABLE IF NOT EXISTS `words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word` TEXT NOT NULL, `word_lower` TEXT NOT NULL, `phonetic` TEXT NOT NULL, `part_of_speech` TEXT NOT NULL, `turkish` TEXT NOT NULL, `example_en` TEXT NOT NULL, `example_tr` TEXT NOT NULL, `synonyms` TEXT NOT NULL, `antonyms` TEXT NOT NULL, `level` TEXT NOT NULL, `note` TEXT NOT NULL, `tags` TEXT NOT NULL, `search_norm` TEXT NOT NULL, `learned` INTEGER NOT NULL, `lookup_count` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `srs_interval` INTEGER NOT NULL, `srs_ease` REAL NOT NULL, `srs_reps` INTEGER NOT NULL, `due_at` INTEGER NOT NULL, `last_reviewed_at` INTEGER NOT NULL, `correct_count` INTEGER NOT NULL, `wrong_count` INTEGER NOT NULL, `enrich_state` TEXT NOT NULL DEFAULT 'DONE', `suspended` INTEGER NOT NULL DEFAULT 0, `context_sentence` TEXT NOT NULL DEFAULT '')",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_words_word_lower` ON `words` (`word_lower`)",
            "CREATE INDEX IF NOT EXISTS `index_words_due_at` ON `words` (`due_at`)",
            "CREATE INDEX IF NOT EXISTS `index_words_search_norm` ON `words` (`search_norm`)",
            "CREATE INDEX IF NOT EXISTS `index_words_suspended_due_at` ON `words` (`suspended`, `due_at`)",
            "CREATE VIRTUAL TABLE IF NOT EXISTS `words_fts` USING FTS4(`search_norm` TEXT NOT NULL, content=`words`)",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_BEFORE_UPDATE BEFORE UPDATE ON `words` BEGIN DELETE FROM `words_fts` WHERE `docid`=OLD.`rowid`; END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_BEFORE_DELETE BEFORE DELETE ON `words` BEGIN DELETE FROM `words_fts` WHERE `docid`=OLD.`rowid`; END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_AFTER_UPDATE AFTER UPDATE ON `words` BEGIN INSERT INTO `words_fts`(`docid`, `search_norm`) VALUES (NEW.`rowid`, NEW.`search_norm`); END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_AFTER_INSERT AFTER INSERT ON `words` BEGIN INSERT INTO `words_fts`(`docid`, `search_norm`) VALUES (NEW.`rowid`, NEW.`search_norm`); END",
            "CREATE TABLE IF NOT EXISTS `reviews` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word_id` INTEGER NOT NULL, `reviewed_at` INTEGER NOT NULL, `correct` INTEGER NOT NULL, `kind` TEXT NOT NULL, `grade` TEXT NOT NULL DEFAULT '', `prev_interval` INTEGER NOT NULL DEFAULT 0, `ease` REAL NOT NULL DEFAULT 2.5)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_word_id` ON `reviews` (`word_id`)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_reviewed_at` ON `reviews` (`reviewed_at`)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_word_id_reviewed_at` ON `reviews` (`word_id`, `reviewed_at`)",
            "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
            "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '4c079d98a8d03fa6ee340d7d7c038b63')"
        )
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopOfflineDictionary.kt`
```kotlin
package com.vocabolt.desktop.data

import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.DictMeta
import com.snapword.app.data.local.DictionaryQueries
import com.snapword.app.data.local.DictionaryRow
import com.snapword.app.data.local.DictionarySqlExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.Closeable
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.sql.Connection
import java.sql.DriverManager
import java.util.Properties
import java.util.zip.GZIPInputStream

class DesktopOfflineDictionary(
    private val targetDir: File
) : Closeable {

    private val openMutex = Mutex()

    @Volatile
    private var connection: Connection? = null

    @Volatile
    private var queries: DictionaryQueries? = null

    @Volatile
    private var lastError: String? = null

    suspend fun warmUp() {
        withContext(Dispatchers.IO) { ensureQueries() }
    }

    suspend fun getMeta(): DictMeta = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext DictMeta(error = lastError ?: "Sözlük dosyası açılamadı.")
        q.getMeta()
    }

    suspend fun lookup(rawQuery: String): DictHit? = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext null
        q.lookup(rawQuery)
    }

    suspend fun lookupWithHyphenFallback(cleanedQuery: String, hyphenatedFallback: String?): DictHit? =
        withContext(Dispatchers.IO) {
            val q = ensureQueries() ?: return@withContext null
            q.lookup(cleanedQuery)
                ?: hyphenatedFallback?.takeIf { it.isNotBlank() && it != cleanedQuery }?.let { q.lookup(it) }
        }

    suspend fun turkishCandidates(rawQuery: String, limit: Int = 6): List<DictHit> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.turkishCandidates(rawQuery, limit)
    }

    suspend fun autocomplete(rawPrefix: String, limit: Int = 6): List<DictHit> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.autocomplete(rawPrefix, limit)
    }

    suspend fun spellSuggestions(rawQuery: String, limit: Int = 3): List<DictHit> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.spellSuggestions(rawQuery, limit)
    }

    private suspend fun ensureQueries(): DictionaryQueries? {
        val existingConn = connection
        val existingQueries = queries
        if (existingConn != null && !existingConn.isClosed && existingQueries != null) {
            return existingQueries
        }
        return openMutex.withLock {
            val lockedConn = connection
            val lockedQueries = queries
            if (lockedConn != null && !lockedConn.isClosed && lockedQueries != null) {
                return@withLock lockedQueries
            }
            runCatching {
                Class.forName("org.sqlite.JDBC")
                targetDir.mkdirs()
                val targetFile = File(targetDir, DB_FILE_NAME)
                if (!targetFile.exists() || targetFile.length() < 10_000L) {
                    targetDir.listFiles { f -> f.name.startsWith("snapword_dict_") && f.name != DB_FILE_NAME }
                        ?.forEach { it.delete() }
                    val resourceStream = DesktopOfflineDictionary::class.java.getResourceAsStream(RESOURCE_PATH)
                        ?: error("Sözlük kaynağı bulunamadı: $RESOURCE_PATH")
                    val tmpFile = File(targetDir, "$DB_FILE_NAME.tmp")
                    BufferedInputStream(resourceStream, 32 * 1024).use { bis ->
                        bis.mark(4)
                        val b0 = bis.read()
                        val b1 = bis.read()
                        bis.reset()
                        val source = if (b0 == 0x1F && b1 == 0x8B) GZIPInputStream(bis) else bis
                        source.use { input ->
                            tmpFile.outputStream().use { out ->
                                input.copyTo(out, bufferSize = 32 * 1024)
                            }
                        }
                    }
                    try {
                        Files.move(
                            tmpFile.toPath(),
                            targetFile.toPath(),
                            StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING
                        )
                    } catch (_: Exception) {
                        Files.move(
                            tmpFile.toPath(),
                            targetFile.toPath(),
                            StandardCopyOption.REPLACE_EXISTING
                        )
                    }
                }
                val props = Properties().apply {
                    setProperty("open_mode", "1") // SQLITE_OPEN_READONLY
                }
                val conn = DriverManager.getConnection("jdbc:sqlite:${targetFile.absolutePath}", props)
                val execLock = Any()
                val executor = object : DictionarySqlExecutor {
                    override fun <T> query(
                        sql: String,
                        args: Array<String>,
                        mapper: (DictionaryRow) -> T
                    ): List<T> = synchronized(execLock) {
                        conn.prepareStatement(sql).use { ps ->
                            args.forEachIndexed { idx, value -> ps.setString(idx + 1, value) }
                            ps.executeQuery().use { rs ->
                                val row = object : DictionaryRow {
                                    override fun getString(index: Int): String = rs.getString(index + 1).orEmpty()
                                }
                                buildList {
                                    while (rs.next()) add(mapper(row))
                                }
                            }
                        }
                    }
                }
                DictionaryQueries(executor).also {
                    connection = conn
                    queries = it
                    lastError = null
                }
            }.onFailure { err ->
                lastError = err.localizedMessage ?: "Sözlük yüklenemedi."
            }.getOrNull()
        }
    }

    override fun close() {
        runCatching { connection?.close() }
        connection = null
        queries = null
    }

    companion object {
        private const val RESOURCE_PATH = "/dict/snapword_dict.db.bin"
        private const val DB_FILE_NAME = "snapword_dict_2026_10_v2.db"
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopSecretStore.kt`
```kotlin
package com.vocabolt.desktop.data

import com.sun.jna.platform.win32.Crypt32Util
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

interface SecretCipher {
    val persistent: Boolean
    fun protect(plain: ByteArray): ByteArray
    fun unprotect(cipher: ByteArray): ByteArray
}

object WindowsDpapiCipher : SecretCipher {
    override val persistent: Boolean = true

    override fun protect(plain: ByteArray): ByteArray =
        Crypt32Util.cryptProtectData(plain)

    override fun unprotect(cipher: ByteArray): ByteArray =
        Crypt32Util.cryptUnprotectData(cipher)
}

object MemoryOnlyCipher : SecretCipher {
    override val persistent: Boolean = false
    override fun protect(plain: ByteArray): ByteArray = error("Persistent storage unavailable")
    override fun unprotect(cipher: ByteArray): ByteArray = error("Persistent storage unavailable")
}

/**
 * Windows'ta API anahtarını JNA `Crypt32Util` (DPAPI) ile şifreleyerek saklar.
 * DPAPI kullanılamayan platformlarda (Linux/CI) diske ASLA düz metin yazmaz; yalnızca bellekte tutar.
 */
class DesktopSecretStore(
    private val secretFile: File,
    private val cipher: SecretCipher = defaultCipher()
) {
    @Volatile
    private var memoryKey: String = ""

    @Volatile
    private var decryptError: Boolean = false

    fun isMemoryOnly(): Boolean = !cipher.persistent

    fun hasDecryptError(): Boolean = decryptError

    fun hasStoredKey(): Boolean {
        if (memoryKey.isNotBlank()) return true
        return cipher.persistent && secretFile.exists() && secretFile.length() > 0L && !decryptError
    }

    fun getApiKey(): String {
        if (memoryKey.isNotBlank()) return memoryKey
        if (!cipher.persistent || !secretFile.exists() || secretFile.length() == 0L) return ""
        return runCatching {
            val raw = secretFile.readBytes()
            val plain = cipher.unprotect(raw).toString(Charsets.UTF_8)
            decryptError = false
            memoryKey = plain
            plain
        }.getOrElse {
            decryptError = true
            ""
        }
    }

    /** Diskte şifreli saklandıysa `true`, yalnızca bellek modundaysa `false` döner. */
    fun setApiKey(key: String): Boolean {
        val clean = key.trim()
        memoryKey = clean
        decryptError = false
        if (clean.isEmpty()) {
            runCatching { secretFile.delete() }
            return cipher.persistent
        }
        if (!cipher.persistent) return false
        return runCatching {
            secretFile.parentFile?.mkdirs()
            val encrypted = cipher.protect(clean.toByteArray(Charsets.UTF_8))
            val tmp = File(secretFile.parentFile, "${secretFile.name}.tmp")
            tmp.writeBytes(encrypted)
            try {
                Files.move(
                    tmp.toPath(),
                    secretFile.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: Exception) {
                Files.move(tmp.toPath(), secretFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            true
        }.getOrDefault(false)
    }

    companion object {
        fun defaultCipher(): SecretCipher =
            if (DesktopPaths.isWindows()) WindowsDpapiCipher else MemoryOnlyCipher
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopPrefsStore.kt`
```kotlin
package com.vocabolt.desktop.data

import com.snapword.app.data.remote.ModelCatalog
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.ThemeMode
import com.vocabolt.desktop.platform.HotkeySpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@Serializable
private data class DesktopPrefsDto(
    val model: String = ModelCatalog.DEFAULT_MODEL,
    val onlineEnrichment: Boolean = true,
    val autoSave: Boolean = true,
    val autoSpeak: Boolean = false,
    val sortMode: String = SortMode.RECENT.name,
    val speechRate: Float = 0.9f,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val dailyGoal: Int = 10,
    val sessionSize: Int = 12,
    val dailyNewLimit: Int = 0,
    val pausedPromptHandled: Boolean = false,
    val typingQuestions: Boolean = true,
    val backupFolder: String = "",
    val lastBackupAt: Long = 0L,
    val backupError: String = "",
    val hotkeySpec: String = HotkeySpec.DEFAULT,
    val launchOnStartup: Boolean = false,
    val trayNoticeShown: Boolean = false
)

data class DesktopSettings(
    val hasApiKey: Boolean = false,
    val apiKeyError: Boolean = false,
    val apiKeyMemoryOnly: Boolean = false,
    val model: String = ModelCatalog.DEFAULT_MODEL,
    val onlineEnrichment: Boolean = true,
    val autoSave: Boolean = true,
    val autoSpeak: Boolean = false,
    val sortMode: SortMode = SortMode.RECENT,
    val speechRate: Float = 0.9f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dailyGoal: Int = 10,
    val sessionSize: Int = 12,
    val dailyNewLimit: Int = 0,
    val pausedPromptHandled: Boolean = false,
    val typingQuestions: Boolean = true,
    val backupFolder: String = "",
    val lastBackupAt: Long = 0L,
    val backupError: String = "",
    val hotkeySpec: String = HotkeySpec.DEFAULT,
    val launchOnStartup: Boolean = false,
    val trayNoticeShown: Boolean = false
)

class DesktopPrefsStore(
    private val settingsFile: File,
    private val secretStore: DesktopSecretStore
) {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }
    private val lock = Any()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<DesktopSettings> = _settings.asStateFlow()

    private fun loadSettings(): DesktopSettings {
        val dto = runCatching {
            if (settingsFile.exists()) {
                json.decodeFromString<DesktopPrefsDto>(settingsFile.readText(Charsets.UTF_8))
            } else {
                DesktopPrefsDto()
            }
        }.getOrDefault(DesktopPrefsDto())

        val rawModel = dto.model.trim()
        val migratedModel = if (rawModel.isEmpty() || rawModel in ModelCatalog.DEPRECATED_MODELS) {
            ModelCatalog.DEFAULT_MODEL
        } else {
            rawModel
        }
        val sortMode = runCatching { SortMode.valueOf(dto.sortMode) }.getOrDefault(SortMode.RECENT)
        val themeMode = runCatching { ThemeMode.valueOf(dto.themeMode) }.getOrDefault(ThemeMode.SYSTEM)
        val parsedHotkey = HotkeySpec.parse(dto.hotkeySpec)?.takeIf { !it.isBlocked() }?.format()
            ?: HotkeySpec.DEFAULT

        val loaded = DesktopSettings(
            hasApiKey = secretStore.hasStoredKey(),
            apiKeyError = secretStore.hasDecryptError(),
            apiKeyMemoryOnly = secretStore.isMemoryOnly(),
            model = migratedModel,
            onlineEnrichment = dto.onlineEnrichment,
            autoSave = dto.autoSave,
            autoSpeak = dto.autoSpeak,
            sortMode = sortMode,
            speechRate = dto.speechRate.coerceIn(0.6f, 1.4f),
            themeMode = themeMode,
            dailyGoal = dto.dailyGoal.coerceIn(5, 50),
            sessionSize = dto.sessionSize.coerceIn(6, 30),
            dailyNewLimit = dto.dailyNewLimit.coerceIn(0, 50),
            pausedPromptHandled = dto.pausedPromptHandled,
            typingQuestions = dto.typingQuestions,
            backupFolder = dto.backupFolder,
            lastBackupAt = dto.lastBackupAt,
            backupError = dto.backupError,
            hotkeySpec = parsedHotkey,
            launchOnStartup = dto.launchOnStartup,
            trayNoticeShown = dto.trayNoticeShown
        )

        if (migratedModel != rawModel && settingsFile.exists()) {
            persist(loaded)
        }
        return loaded
    }

    private fun updateAndPersist(transform: (DesktopSettings) -> DesktopSettings) {
        synchronized(lock) {
            val next = transform(_settings.value)
            _settings.value = next
            persist(next)
        }
    }

    private fun persist(s: DesktopSettings) {
        val dto = DesktopPrefsDto(
            model = s.model,
            onlineEnrichment = s.onlineEnrichment,
            autoSave = s.autoSave,
            autoSpeak = s.autoSpeak,
            sortMode = s.sortMode.name,
            speechRate = s.speechRate,
            themeMode = s.themeMode.name,
            dailyGoal = s.dailyGoal,
            sessionSize = s.sessionSize,
            dailyNewLimit = s.dailyNewLimit,
            pausedPromptHandled = s.pausedPromptHandled,
            typingQuestions = s.typingQuestions,
            backupFolder = s.backupFolder,
            lastBackupAt = s.lastBackupAt,
            backupError = s.backupError,
            hotkeySpec = s.hotkeySpec,
            launchOnStartup = s.launchOnStartup,
            trayNoticeShown = s.trayNoticeShown
        )
        runCatching {
            settingsFile.parentFile?.mkdirs()
            val tmp = File(settingsFile.parentFile, "${settingsFile.name}.tmp")
            tmp.writeText(json.encodeToString(dto), Charsets.UTF_8)
            try {
                Files.move(
                    tmp.toPath(),
                    settingsFile.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: Exception) {
                Files.move(tmp.toPath(), settingsFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        }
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
    fun setModel(model: String) = updateAndPersist {
        it.copy(model = model.trim().ifEmpty { ModelCatalog.DEFAULT_MODEL })
    }
    fun setOnlineEnrichment(v: Boolean) = updateAndPersist { it.copy(onlineEnrichment = v) }
    fun setAutoSave(v: Boolean) = updateAndPersist { it.copy(autoSave = v) }
    fun setAutoSpeak(v: Boolean) = updateAndPersist { it.copy(autoSpeak = v) }
    fun setSortMode(mode: SortMode) = updateAndPersist { it.copy(sortMode = mode) }
    fun setSpeechRate(rate: Float) = updateAndPersist { it.copy(speechRate = rate.coerceIn(0.6f, 1.4f)) }
    fun setThemeMode(mode: ThemeMode) = updateAndPersist { it.copy(themeMode = mode) }
    fun setDailyGoal(goal: Int) = updateAndPersist { it.copy(dailyGoal = goal.coerceIn(5, 50)) }
    fun setSessionSize(size: Int) = updateAndPersist { it.copy(sessionSize = size.coerceIn(6, 30)) }
    fun setDailyNewLimit(count: Int) = updateAndPersist { it.copy(dailyNewLimit = count.coerceIn(0, 50)) }
    fun setPausedPromptHandled(handled: Boolean) = updateAndPersist { it.copy(pausedPromptHandled = handled) }
    fun setTypingQuestions(v: Boolean) = updateAndPersist { it.copy(typingQuestions = v) }
    fun setBackupFolder(path: String) = updateAndPersist { it.copy(backupFolder = path, backupError = "") }
    fun setBackupSuccess(at: Long) = updateAndPersist { it.copy(lastBackupAt = at, backupError = "") }
    fun setBackupError(message: String) = updateAndPersist { it.copy(backupError = message) }
    fun setHotkeySpec(spec: String) = updateAndPersist { it.copy(hotkeySpec = spec) }
    fun setLaunchOnStartup(v: Boolean) = updateAndPersist { it.copy(launchOnStartup = v) }
    fun setTrayNoticeShown(v: Boolean) = updateAndPersist { it.copy(trayNoticeShown = v) }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/platform/HotkeySpec.kt`
```kotlin
package com.vocabolt.desktop.platform

import com.sun.jna.platform.win32.WinUser
import java.awt.event.KeyEvent

data class HotkeySpec(
    val ctrl: Boolean = true,
    val shift: Boolean = true,
    val alt: Boolean = false,
    val win: Boolean = false,
    val keyCode: Int = VK_SPACE,
    val keyLabel: String = "Space"
) {
    fun format(): String = buildList {
        if (ctrl) add("Ctrl")
        if (shift) add("Shift")
        if (alt) add("Alt")
        if (win) add("Win")
        add(keyLabel)
    }.joinToString("+")

    fun winModifiers(): Int {
        var mod = MOD_NOREPEAT
        if (ctrl) mod = mod or WinUser.MOD_CONTROL
        if (shift) mod = mod or WinUser.MOD_SHIFT
        if (alt) mod = mod or WinUser.MOD_ALT
        if (win) mod = mod or WinUser.MOD_WIN
        return mod
    }

    fun validationWarning(): String? {
        if (!ctrl && !alt && !win) {
            return "En az bir değiştirici tuş (Ctrl, Alt veya Win) seçmelisin."
        }
        // Türkçe klavyede Ctrl+Alt+harf AltGr ile çakışır!
        if (ctrl && alt && isLetterKey(keyCode)) {
            return "Ctrl+Alt+harf Türkçe klavyede AltGr ile çakışır; Ctrl+Shift kombinasyonu seç."
        }
        if (ctrl && shift && !alt && !win && keyCode == 'S'.code) {
            return "Ctrl+Shift+S, Edge'de ekran görüntüsü aracını açar; önerilen kısayol Ctrl+Shift+Space."
        }
        return null
    }

    fun isBlocked(): Boolean {
        if (!ctrl && !alt && !win) return true
        return ctrl && alt && isLetterKey(keyCode)
    }

    companion object {
        const val DEFAULT = "Ctrl+Shift+Space"
        const val MOD_NOREPEAT = 0x4000
        const val VK_SPACE = 0x20

        val PRESETS = listOf(
            "Ctrl+Shift+Space",
            "Ctrl+Shift+Q",
            "Ctrl+Shift+D",
            "Alt+Shift+Space"
        )

        private fun isLetterKey(vk: Int): Boolean = vk in 'A'.code..'Z'.code

        fun parse(raw: String): HotkeySpec? {
            val parts = raw.split('+').map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.isEmpty()) return null
            var ctrl = false
            var shift = false
            var alt = false
            var win = false
            var keyToken: String? = null
            for (part in parts) {
                when (part.lowercase()) {
                    "ctrl", "control" -> ctrl = true
                    "shift" -> shift = true
                    "alt" -> alt = true
                    "win", "meta", "super" -> win = true
                    else -> keyToken = part
                }
            }
            val token = keyToken ?: return null
            val (vk, label) = parseKey(token) ?: return null
            return HotkeySpec(ctrl, shift, alt, win, vk, label)
        }

        fun fromAwtKeyCode(awtCode: Int, ctrl: Boolean, shift: Boolean, alt: Boolean, win: Boolean): HotkeySpec? {
            val (vk, label) = when {
                awtCode == KeyEvent.VK_SPACE -> VK_SPACE to "Space"
                awtCode in KeyEvent.VK_A..KeyEvent.VK_Z -> {
                    val ch = ('A'.code + (awtCode - KeyEvent.VK_A))
                    ch to ch.toChar().toString()
                }
                awtCode in KeyEvent.VK_0..KeyEvent.VK_9 -> {
                    val ch = ('0'.code + (awtCode - KeyEvent.VK_0))
                    ch to ch.toChar().toString()
                }
                awtCode in KeyEvent.VK_F1..KeyEvent.VK_F12 -> {
                    val idx = awtCode - KeyEvent.VK_F1 + 1
                    (0x70 + idx - 1) to "F$idx"
                }
                else -> return null
            }
            return HotkeySpec(ctrl, shift, alt, win, vk, label)
        }

        private fun parseKey(token: String): Pair<Int, String>? {
            val upper = token.uppercase()
            if (upper == "SPACE") return VK_SPACE to "Space"
            if (upper.length == 1 && upper[0] in 'A'..'Z') return upper[0].code to upper
            if (upper.length == 1 && upper[0] in '0'..'9') return upper[0].code to upper
            if (upper.startsWith("F")) {
                val n = upper.drop(1).toIntOrNull()
                if (n != null && n in 1..12) return (0x70 + n - 1) to "F$n"
            }
            return null
        }
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/platform/FrameHitTest.kt`
```kotlin
package com.vocabolt.desktop.platform

import kotlin.math.roundToInt

/**
 * Windows özel çerçevesiz pencere (WM_NCHITTEST) geometri sınıflandırması ve COLORREF dönüşümü.
 * Saf Kotlin olduğu için Linux ortamında JUnit ile doğrudan test edilir.
 */
object FrameHitTest {
    const val HTTRANSPARENT = -1
    const val HTCLIENT = 1
    const val HTCAPTION = 2
    const val HTLEFT = 10
    const val HTRIGHT = 11
    const val HTTOP = 12
    const val HTTOPLEFT = 13
    const val HTTOPRIGHT = 14
    const val HTBOTTOM = 15
    const val HTBOTTOMLEFT = 16
    const val HTBOTTOMRIGHT = 17

    fun classify(
        x: Int,
        y: Int,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        isMaximized: Boolean,
        dpiScale: Double,
        titleBarHeightDp: Int = 36,
        controlsWidthDp: Int = 138,
        borderDp: Int = 6
    ): Int {
        val safeScale = if (dpiScale.isFinite() && dpiScale > 0.0) dpiScale else 1.0
        val borderPx = (borderDp * safeScale).roundToInt().coerceAtLeast(5)
        val titleHeightPx = (titleBarHeightDp * safeScale).roundToInt().coerceAtLeast(24)
        val controlsWidthPx = (controlsWidthDp * safeScale).roundToInt().coerceAtLeast(0)

        if (!isMaximized) {
            val onLeft = x in left until (left + borderPx)
            val onRight = x in (right - borderPx) until right
            val onTop = y in top until (top + borderPx)
            val onBottom = y in (bottom - borderPx) until bottom

            when {
                onTop && onLeft -> return HTTOPLEFT
                onTop && onRight -> return HTTOPRIGHT
                onBottom && onLeft -> return HTBOTTOMLEFT
                onBottom && onRight -> return HTBOTTOMRIGHT
                onTop -> return HTTOP
                onBottom -> return HTBOTTOM
                onLeft -> return HTLEFT
                onRight -> return HTRIGHT
            }
        }

        val inTitleBand = y in top until (top + titleHeightPx)
        val inDragWidth = x in left until (right - controlsWidthPx)
        return if (inTitleBand && inDragWidth) HTCAPTION else HTCLIENT
    }

    fun decodeScreenCoords(lParam: Long): Pair<Int, Int> {
        val x = (lParam and 0xFFFFL).toShort().toInt()
        val y = ((lParam ushr 16) and 0xFFFFL).toShort().toInt()
        return x to y
    }

    /** ARGB (0xAARRGGBB) -> Win32 COLORREF (0x00BBGGRR). */
    fun toColorRef(argb: Long): Int {
        val r = ((argb ushr 16) and 0xFFL).toInt()
        val g = ((argb ushr 8) and 0xFFL).toInt()
        val b = (argb and 0xFFL).toInt()
        return (b shl 16) or (g shl 8) or r
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsFrameStyler.kt`
```kotlin
package com.vocabolt.desktop.platform

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.platform.win32.BaseTSD.LONG_PTR
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.platform.win32.WinDef.LPARAM
import com.sun.jna.platform.win32.WinDef.LRESULT
import com.sun.jna.platform.win32.WinDef.RECT
import com.sun.jna.platform.win32.WinDef.WPARAM
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import com.vocabolt.desktop.data.DesktopPaths
import java.awt.Frame
import java.awt.Window
import java.util.concurrent.ConcurrentHashMap

/**
 * Windows 10/11 üzerinde Logi Options+ tarzı birleşik çerçevesiz pencere kurulumu:
 * - Compose `undecorated = true` ile başlar (OpenJDK insets=0 olduğu için fare kayması olmaz).
 * - `WS_THICKFRAME | WS_CAPTION | WS_MAXIMIZEBOX | WS_MINIMIZEBOX | WS_SYSMENU` eklenir:
 *   Aero Snap, Win+Ok kısayolları, görev çubuğu önizlemesi ve doğal 8 yönlü boyutlandırma korunur.
 * - `WM_NCCALCSIZE` içinde tam ekranda (`IsZoomed`) çalışma alanı (`rcWork`) görev çubuğu üstünde tutulur.
 * - Child SkiaLayer pencereleri `WM_NCHITTEST`te `HTTRANSPARENT (-1)` döndürerek parent'a geçirir.
 * - `DwmExtendFrameIntoClientArea` + `DwmSetWindowAttribute` ile gölge, yuvarlak köşe ve canlı koyu/açık tema rengi verilir.
 */
object WindowsFrameStyler {

    private const val GWLP_WNDPROC = -4
    private const val WM_SIZE = 0x0005
    private const val WM_NCCALCSIZE = 0x0083
    private const val WM_NCHITTEST = 0x0084

    private const val WS_POPUP = 0x80000000.toInt()
    private const val WS_CAPTION = 0x00C00000
    private const val WS_THICKFRAME = 0x00040000
    private const val WS_SYSMENU = 0x00080000
    private const val WS_MINIMIZEBOX = 0x00020000
    private const val WS_MAXIMIZEBOX = 0x00010000

    private const val SWP_NOSIZE = 0x0001
    private const val SWP_NOMOVE = 0x0002
    private const val SWP_NOZORDER = 0x0004
    private const val SWP_NOACTIVATE = 0x0010
    private const val SWP_FRAMECHANGED = 0x0020

    private const val SW_MINIMIZE = 6
    private const val SW_MAXIMIZE = 3
    private const val SW_RESTORE = 9

    private const val MONITOR_DEFAULTTONEAREST = 2

    private const val DWMWA_USE_IMMERSIVE_DARK_MODE_OLD = 19
    private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
    private const val DWMWA_WINDOW_CORNER_PREFERENCE = 33
    private const val DWMWA_BORDER_COLOR = 34
    private const val DWMWA_CAPTION_COLOR = 35
    private const val DWMWCP_ROUND = 2

    private const val SM_CXSIZEFRAME = 32
    private const val SM_CYSIZEFRAME = 33
    private const val SM_CXPADDEDBORDER = 92

    private interface WindowProcCallback : StdCallLibrary.StdCallCallback {
        fun callback(hwnd: HWND, uMsg: Int, wParam: WPARAM, lParam: LPARAM): LRESULT
    }

    private interface FrameUser32 : StdCallLibrary {
        fun GetWindowLongPtrW(hWnd: HWND, nIndex: Int): LONG_PTR
        fun SetWindowLongPtrW(hWnd: HWND, nIndex: Int, dwNewLong: WindowProcCallback): LONG_PTR
        fun SetWindowLongPtrW(hWnd: HWND, nIndex: Int, dwNewLong: LONG_PTR): LONG_PTR
        fun GetWindowLongW(hWnd: HWND, nIndex: Int): Int
        fun SetWindowLongW(hWnd: HWND, nIndex: Int, dwNewLong: Int): Int
        fun CallWindowProcW(lpPrevWndFunc: Pointer, hWnd: HWND, msg: Int, wParam: WPARAM, lParam: LPARAM): LRESULT
        fun SetWindowPos(hWnd: HWND, hWndInsertAfter: HWND?, x: Int, y: Int, cx: Int, cy: Int, uFlags: Int): Boolean
        fun GetWindowRect(hWnd: HWND, rect: RECT): Boolean
        fun IsZoomed(hWnd: HWND): Boolean
        fun ShowWindow(hWnd: HWND, nCmdShow: Int): Boolean
        fun EnumChildWindows(hWndParent: HWND, lpEnumFunc: WinUser.WNDENUMPROC, data: Pointer?): Boolean
        fun GetDpiForWindow(hWnd: HWND): Int
        fun MonitorFromWindow(hWnd: HWND, dwFlags: Int): Pointer?
        fun GetMonitorInfoW(hMonitor: Pointer, lpmi: MonitorInfo): Boolean
        fun GetSystemMetrics(nIndex: Int): Int
    }

    private interface FrameDwmapi : StdCallLibrary {
        fun DwmExtendFrameIntoClientArea(hWnd: HWND, pMarInset: Margins): Int
        fun DwmSetWindowAttribute(hWnd: HWND, dwAttribute: Int, pvAttribute: IntByReference, cbAttribute: Int): Int
    }

    @Structure.FieldOrder("cxLeftWidth", "cxRightWidth", "cyTopHeight", "cyBottomHeight")
    class Margins(
        @JvmField var cxLeftWidth: Int = 0,
        @JvmField var cxRightWidth: Int = 0,
        @JvmField var cyTopHeight: Int = 0,
        @JvmField var cyBottomHeight: Int = 0
    ) : Structure()

    @Structure.FieldOrder("cbSize", "rcMonitor", "rcWork", "dwFlags")
    class MonitorInfo : Structure() {
        @JvmField var cbSize: Int = 0
        @JvmField var rcMonitor: RECT = RECT()
        @JvmField var rcWork: RECT = RECT()
        @JvmField var dwFlags: Int = 0

        init {
            cbSize = size()
        }
    }

    private class SubclassEntry(
        val hwnd: HWND,
        val originalProc: LONG_PTR,
        val callback: WindowProcCallback
    )

    private class InstalledFrame(
        val parentHwnd: HWND,
        val titleBarHeightDp: Int,
        val controlsWidthDp: Int
    ) {
        val entries = ConcurrentHashMap<Long, SubclassEntry>()
        @Volatile var closed = false
    }

    private val user32: FrameUser32? by lazy {
        if (!DesktopPaths.isWindows()) null
        else runCatching { Native.load("user32", FrameUser32::class.java, W32APIOptions.DEFAULT_OPTIONS) }.getOrNull()
    }

    private val dwmapi: FrameDwmapi? by lazy {
        if (!DesktopPaths.isWindows()) null
        else runCatching { Native.load("dwmapi", FrameDwmapi::class.java, W32APIOptions.DEFAULT_OPTIONS) }.getOrNull()
    }

    private val activeFrames = ConcurrentHashMap<Long, InstalledFrame>()

    fun installMainFrame(
        window: Window,
        isDark: Boolean,
        bgArgb: Long,
        borderArgb: Long,
        controlsWidthDp: Int = 138,
        titleBarHeightDp: Int = 36
    ): AutoCloseable? {
        if (!DesktopPaths.isWindows()) return null
        val u32 = user32 ?: return null
        val hwnd = resolveHwnd(window) ?: return null
        val key = Pointer.nativeValue(hwnd.pointer)

        activeFrames[key]?.let { restoreFrame(u32, it) }

        val styled = runCatching {
            val oldStyle = u32.GetWindowLongW(hwnd, WinUser.GWL_STYLE)
            val newStyle = (oldStyle and WS_POPUP.inv()) or
                WS_THICKFRAME or WS_CAPTION or WS_MAXIMIZEBOX or WS_MINIMIZEBOX or WS_SYSMENU
            u32.SetWindowLongW(hwnd, WinUser.GWL_STYLE, newStyle)
            u32.SetWindowPos(
                hwnd,
                null,
                0,
                0,
                0,
                0,
                SWP_FRAMECHANGED or SWP_NOMOVE or SWP_NOSIZE or SWP_NOZORDER or SWP_NOACTIVATE
            )
        }.isSuccess
        if (!styled) return null

        val frame = InstalledFrame(hwnd, titleBarHeightDp, controlsWidthDp)
        activeFrames[key] = frame

        if (!attachParentProc(u32, frame)) {
            activeFrames.remove(key, frame)
            return null
        }
        attachChildHitTestPassThrough(u32, frame)
        applyTheme(window, isDark, bgArgb, borderArgb)

        return AutoCloseable {
            frame.closed = true
            activeFrames.remove(key, frame)
            restoreFrame(u32, frame)
        }
    }

    fun isInstalled(window: Window): Boolean {
        if (!DesktopPaths.isWindows()) return false
        val hwnd = resolveHwnd(window) ?: return false
        return activeFrames.containsKey(Pointer.nativeValue(hwnd.pointer))
    }

    fun refreshChildren(window: Window) {
        if (!DesktopPaths.isWindows()) return
        val u32 = user32 ?: return
        val hwnd = resolveHwnd(window) ?: return
        val frame = activeFrames[Pointer.nativeValue(hwnd.pointer)] ?: return
        attachChildHitTestPassThrough(u32, frame)
    }

    fun applyTheme(window: Window, isDark: Boolean, bgArgb: Long, borderArgb: Long) {
        if (!DesktopPaths.isWindows()) return
        val dwm = dwmapi ?: return
        val hwnd = resolveHwnd(window) ?: return

        runCatching {
            dwm.DwmExtendFrameIntoClientArea(hwnd, Margins(0, 0, 0, 1))
        }
        runCatching {
            val darkRef = IntByReference(if (isDark) 1 else 0)
            val hr = dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, darkRef, 4)
            if (hr != 0) {
                dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE_OLD, darkRef, 4)
            }
        }
        runCatching {
            dwm.DwmSetWindowAttribute(hwnd, DWMWA_WINDOW_CORNER_PREFERENCE, IntByReference(DWMWCP_ROUND), 4)
        }
        runCatching {
            dwm.DwmSetWindowAttribute(
                hwnd,
                DWMWA_CAPTION_COLOR,
                IntByReference(FrameHitTest.toColorRef(bgArgb)),
                4
            )
        }
        runCatching {
            dwm.DwmSetWindowAttribute(
                hwnd,
                DWMWA_BORDER_COLOR,
                IntByReference(FrameHitTest.toColorRef(borderArgb)),
                4
            )
        }
    }

    fun stylePopupWindow(window: Window, isDark: Boolean, bgArgb: Long, borderArgb: Long) {
        applyTheme(window, isDark, bgArgb, borderArgb)
    }

    fun minimize(window: Window) {
        val hwnd = if (DesktopPaths.isWindows()) resolveHwnd(window) else null
        val u32 = user32
        if (hwnd != null && u32 != null) {
            runCatching {
                u32.ShowWindow(hwnd, SW_MINIMIZE)
                return
            }
        }
        if (window is Frame) {
            window.extendedState = window.extendedState or Frame.ICONIFIED
        }
    }

    fun toggleMaximize(window: Window) {
        val hwnd = if (DesktopPaths.isWindows()) resolveHwnd(window) else null
        val u32 = user32
        if (hwnd != null && u32 != null) {
            runCatching {
                val cmd = if (u32.IsZoomed(hwnd)) SW_RESTORE else SW_MAXIMIZE
                u32.ShowWindow(hwnd, cmd)
                return
            }
        }
        if (window is Frame) {
            window.extendedState = if ((window.extendedState and Frame.MAXIMIZED_BOTH) != 0) {
                Frame.NORMAL
            } else {
                Frame.MAXIMIZED_BOTH
            }
        }
    }

    fun isMaximized(window: Window): Boolean {
        val hwnd = if (DesktopPaths.isWindows()) resolveHwnd(window) else null
        val u32 = user32
        if (hwnd != null && u32 != null) {
            return runCatching { u32.IsZoomed(hwnd) }.getOrDefault(false)
        }
        return window is Frame && (window.extendedState and Frame.MAXIMIZED_BOTH) != 0
    }

    private fun attachParentProc(u32: FrameUser32, frame: InstalledFrame): Boolean {
        val key = Pointer.nativeValue(frame.parentHwnd.pointer)
        if (frame.entries.containsKey(key)) return true
        val origProc = runCatching { u32.GetWindowLongPtrW(frame.parentHwnd, GWLP_WNDPROC) }.getOrNull() ?: return false
        if (origProc.toLong() == 0L) return false
        val origPtr = Pointer.createConstant(origProc.toLong())

        val proc = object : WindowProcCallback {
            override fun callback(hwnd: HWND, uMsg: Int, wParam: WPARAM, lParam: LPARAM): LRESULT {
                if (!frame.closed) {
                    when (uMsg) {
                        WM_NCCALCSIZE -> {
                            if (wParam.toLong() != 0L) {
                                runCatching {
                                    if (u32.IsZoomed(hwnd)) {
                                        adjustMaximizedRect(u32, hwnd, Pointer.createConstant(lParam.toLong()))
                                    }
                                }
                                return LRESULT(0)
                            }
                        }
                        WM_NCHITTEST -> {
                            val hit = computeHitTest(u32, frame, lParam.toLong())
                            if (hit != null) return LRESULT(hit.toLong())
                        }
                        WM_SIZE -> {
                            attachChildHitTestPassThrough(u32, frame)
                        }
                    }
                }
                return u32.CallWindowProcW(origPtr, hwnd, uMsg, wParam, lParam)
            }
        }

        val entry = SubclassEntry(frame.parentHwnd, origProc, proc)
        frame.entries[key] = entry
        val ok = runCatching { u32.SetWindowLongPtrW(frame.parentHwnd, GWLP_WNDPROC, proc) }
            .onFailure { frame.entries.remove(key, entry) }
            .isSuccess
        return ok
    }

    private fun attachChildHitTestPassThrough(u32: FrameUser32, frame: InstalledFrame) {
        if (frame.closed) return
        runCatching {
            val enumProc = WinUser.WNDENUMPROC { childHwnd, _ ->
                val childKey = Pointer.nativeValue(childHwnd.pointer)
                if (!frame.entries.containsKey(childKey)) {
                    val origProc = runCatching { u32.GetWindowLongPtrW(childHwnd, GWLP_WNDPROC) }.getOrNull()
                    if (origProc != null && origProc.toLong() != 0L) {
                        val origPtr = Pointer.createConstant(origProc.toLong())
                        val proc = object : WindowProcCallback {
                            override fun callback(hwnd: HWND, uMsg: Int, wParam: WPARAM, lParam: LPARAM): LRESULT {
                                if (!frame.closed && uMsg == WM_NCHITTEST) {
                                    val hit = computeHitTest(u32, frame, lParam.toLong())
                                    if (hit != null && hit != FrameHitTest.HTCLIENT) {
                                        return LRESULT(FrameHitTest.HTTRANSPARENT.toLong())
                                    }
                                }
                                return u32.CallWindowProcW(origPtr, hwnd, uMsg, wParam, lParam)
                            }
                        }
                        val entry = SubclassEntry(childHwnd, origProc, proc)
                        frame.entries[childKey] = entry
                        runCatching { u32.SetWindowLongPtrW(childHwnd, GWLP_WNDPROC, proc) }
                            .onFailure { frame.entries.remove(childKey, entry) }
                    }
                }
                true
            }
            u32.EnumChildWindows(frame.parentHwnd, enumProc, null)
        }
    }

    private fun adjustMaximizedRect(u32: FrameUser32, hwnd: HWND, paramsPtr: Pointer) {
        val monitor = u32.MonitorFromWindow(hwnd, MONITOR_DEFAULTTONEAREST)
        if (monitor != null) {
            val info = MonitorInfo()
            if (u32.GetMonitorInfoW(monitor, info)) {
                paramsPtr.setInt(0L, info.rcWork.left)
                paramsPtr.setInt(4L, info.rcWork.top)
                paramsPtr.setInt(8L, info.rcWork.right)
                paramsPtr.setInt(12L, info.rcWork.bottom)
                return
            }
        }
        val pad = u32.GetSystemMetrics(SM_CXPADDEDBORDER)
        val fx = u32.GetSystemMetrics(SM_CXSIZEFRAME) + pad
        val fy = u32.GetSystemMetrics(SM_CYSIZEFRAME) + pad
        paramsPtr.setInt(0L, paramsPtr.getInt(0L) + fx)
        paramsPtr.setInt(4L, paramsPtr.getInt(4L) + fy)
        paramsPtr.setInt(8L, paramsPtr.getInt(8L) - fx)
        paramsPtr.setInt(12L, paramsPtr.getInt(12L) - fy)
    }

    private fun computeHitTest(u32: FrameUser32, frame: InstalledFrame, lParam: Long): Int? {
        return runCatching {
            val rect = RECT()
            if (!u32.GetWindowRect(frame.parentHwnd, rect)) return null
            val (x, y) = FrameHitTest.decodeScreenCoords(lParam)
            val dpi = runCatching { u32.GetDpiForWindow(frame.parentHwnd) }.getOrDefault(96)
            val scale = if (dpi > 0) dpi / 96.0 else 1.0
            val zoomed = runCatching { u32.IsZoomed(frame.parentHwnd) }.getOrDefault(false)
            FrameHitTest.classify(
                x = x,
                y = y,
                left = rect.left,
                top = rect.top,
                right = rect.right,
                bottom = rect.bottom,
                isMaximized = zoomed,
                dpiScale = scale,
                titleBarHeightDp = frame.titleBarHeightDp,
                controlsWidthDp = frame.controlsWidthDp
            )
        }.getOrNull()
    }

    private fun restoreFrame(u32: FrameUser32, frame: InstalledFrame) {
        frame.entries.values.forEach { entry ->
            runCatching { u32.SetWindowLongPtrW(entry.hwnd, GWLP_WNDPROC, entry.originalProc) }
        }
        frame.entries.clear()
    }

    private fun resolveHwnd(window: Window): HWND? = runCatching {
        val ptr = Native.getWindowPointer(window) ?: return null
        if (Pointer.nativeValue(ptr) == 0L) null else HWND(ptr)
    }.getOrNull()
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsHotkeyManager.kt`
```kotlin
package com.vocabolt.desktop.platform

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.Kernel32
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.platform.win32.WinDef.LPARAM
import com.sun.jna.platform.win32.WinDef.LRESULT
import com.sun.jna.platform.win32.WinDef.WPARAM
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.platform.win32.WinUser.MSG
import com.sun.jna.platform.win32.WinUser.WNDCLASSEX
import com.sun.jna.platform.win32.WinUser.WindowProc
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import com.vocabolt.desktop.data.DesktopPaths
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

data class HotkeyRegistrationState(
    val activeSpec: String = HotkeySpec.DEFAULT,
    val registered: Boolean = false,
    val errorMessage: String? = null
)

/**
 * JNA `RegisterHotKey` tabanlı global kısayol yöneticisi.
 * Global klavye kancası (`SetWindowsHookEx`) KULLANMAZ.
 * `WM_POWERBROADCAST` ile uyku/uyanma sonrası kısayolu otomatik yeniden kaydeder.
 */
class WindowsHotkeyManager(
    initialSpec: HotkeySpec,
    private val onHotkeyPressed: () -> Unit
) {
    private val _state = MutableStateFlow(HotkeyRegistrationState(activeSpec = initialSpec.format()))
    val state: StateFlow<HotkeyRegistrationState> = _state.asStateFlow()

    private val running = AtomicBoolean(false)
    private val currentSpec = AtomicReference(initialSpec)
    private val readyLatch = CountDownLatch(1)

    @Volatile
    private var hwnd: HWND? = null

    @Volatile
    private var thread: Thread? = null

    @Volatile
    private var windowProcRef: WindowProc? = null // GC'ye karşı referansı canlı tut

    fun start() {
        if (!DesktopPaths.isWindows()) {
            _state.value = HotkeyRegistrationState(
                activeSpec = currentSpec.get().format(),
                registered = false,
                errorMessage = "Global kısayol yalnızca Windows'ta etkinleşir."
            )
            return
        }
        if (!running.compareAndSet(false, true)) return
        thread = Thread({ runMessageLoop() }, "vocabolt-hotkey").apply {
            isDaemon = true
            start()
        }
        readyLatch.await(3, TimeUnit.SECONDS)
    }

    fun updateHotkey(spec: HotkeySpec): Boolean {
        currentSpec.set(spec)
        if (!DesktopPaths.isWindows()) {
            _state.value = HotkeyRegistrationState(spec.format(), false, "Global kısayol yalnızca Windows'ta etkinleşir.")
            return false
        }
        val window = hwnd ?: return false
        User32.INSTANCE.PostMessage(window, WM_REBIND_HOTKEY, WPARAM(0), LPARAM(0))
        return true
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        val window = hwnd
        if (window != null && DesktopPaths.isWindows()) {
            runCatching { User32.INSTANCE.PostMessage(window, WinUser.WM_CLOSE, WPARAM(0), LPARAM(0)) }
        }
        runCatching { thread?.join(1_500) }
        thread = null
        hwnd = null
        windowProcRef = null
    }

    private fun runMessageLoop() {
        val user32 = User32.INSTANCE
        val hInst = Kernel32.INSTANCE.GetModuleHandle(null)
        val className = "VocaBoltHotkeyWindow_${System.nanoTime()}"

        val proc = WindowProc { window, uMsg, wParam, lParam ->
            when (uMsg) {
                WinUser.WM_HOTKEY -> {
                    if (wParam.toInt() == HOTKEY_ID) {
                        onHotkeyPressed()
                    }
                    LRESULT(0)
                }
                WM_POWERBROADCAST -> {
                    val event = wParam.toInt()
                    if (event == PBT_APMRESUMEAUTOMATIC || event == PBT_APMRESUMESUSPEND) {
                        registerCurrent(window)
                    }
                    LRESULT(1)
                }
                WM_REBIND_HOTKEY -> {
                    registerCurrent(window)
                    LRESULT(0)
                }
                WinUser.WM_CLOSE -> {
                    runCatching { user32.UnregisterHotKey(window.pointer, HOTKEY_ID) }
                    user32.DestroyWindow(window)
                    LRESULT(0)
                }
                WinUser.WM_DESTROY -> {
                    user32.PostQuitMessage(0)
                    LRESULT(0)
                }
                else -> user32.DefWindowProc(window, uMsg, wParam, lParam)
            }
        }
        windowProcRef = proc

        val wc = WNDCLASSEX().apply {
            cbSize = size()
            lpfnWndProc = proc
            hInstance = hInst
            lpszClassName = className
        }
        user32.RegisterClassEx(wc)

        // HWND_MESSAGE değil gerçek gizli üst pencere: WM_POWERBROADCAST mesajlarını alabilmesi için gerekir.
        val window = user32.CreateWindowEx(
            0,
            className,
            "VocaBoltHotkeySink",
            0,
            0, 0, 0, 0,
            null,
            null,
            hInst,
            null
        )
        if (window == null) {
            _state.value = HotkeyRegistrationState(
                activeSpec = currentSpec.get().format(),
                registered = false,
                errorMessage = "Kısayol penceresi oluşturulamadı."
            )
            readyLatch.countDown()
            return
        }
        hwnd = window
        registerCurrent(window)
        readyLatch.countDown()

        val msg = MSG()
        while (running.get() && user32.GetMessage(msg, null, 0, 0) != 0) {
            user32.TranslateMessage(msg)
            user32.DispatchMessage(msg)
        }
        runCatching { user32.UnregisterHotKey(window.pointer, HOTKEY_ID) }
        runCatching { user32.UnregisterClass(className, hInst) }
    }

    private fun registerCurrent(window: HWND) {
        val spec = currentSpec.get()
        val user32 = User32.INSTANCE
        runCatching { user32.UnregisterHotKey(window.pointer, HOTKEY_ID) }
        if (spec.isBlocked()) {
            _state.value = HotkeyRegistrationState(
                activeSpec = spec.format(),
                registered = false,
                errorMessage = spec.validationWarning() ?: "Geçersiz kısayol."
            )
            return
        }
        val ok = user32.RegisterHotKey(window, HOTKEY_ID, spec.winModifiers(), spec.keyCode)
        _state.value = if (ok) {
            HotkeyRegistrationState(
                activeSpec = spec.format(),
                registered = true,
                errorMessage = spec.validationWarning()
            )
        } else {
            val err = Kernel32.INSTANCE.GetLastError()
            HotkeyRegistrationState(
                activeSpec = spec.format(),
                registered = false,
                errorMessage = "${spec.format()} başka bir uygulama tarafından kullanılıyor (kod $err). Ayarlar'dan farklı bir kısayol seç."
            )
        }
    }

    fun windowHandle(): HWND? = hwnd

    companion object {
        private const val HOTKEY_ID = 0x5642
        private const val WM_POWERBROADCAST = 0x0218
        private const val PBT_APMRESUMESUSPEND = 0x0007
        private const val PBT_APMRESUMEAUTOMATIC = 0x0012
        private const val WM_REBIND_HOTKEY = WinUser.WM_USER + 42
    }
}

internal interface ExtendedUser32 : StdCallLibrary {
    fun GetClipboardSequenceNumber(): Int
    fun OpenClipboard(hWndNewOwner: HWND?): Boolean
    fun CloseClipboard(): Boolean
    fun EmptyClipboard(): Boolean
    fun IsClipboardFormatAvailable(format: Int): Boolean
    fun GetClipboardData(uFormat: Int): Pointer?
    fun SetClipboardData(uFormat: Int, hMem: Pointer?): Pointer?
    fun RegisterClipboardFormat(lpszFormat: String): Int
    fun GetAsyncKeyState(vKey: Int): Short

    companion object {
        val INSTANCE: ExtendedUser32 by lazy {
            Native.load("user32", ExtendedUser32::class.java, W32APIOptions.DEFAULT_OPTIONS)
        }
    }
}

internal interface ExtendedKernel32 : StdCallLibrary {
    fun GlobalLock(hMem: Pointer): Pointer?
    fun GlobalUnlock(hMem: Pointer): Boolean
    fun GlobalSize(hMem: Pointer): com.sun.jna.platform.win32.BaseTSD.SIZE_T
    fun GlobalAlloc(uFlags: Int, dwBytes: com.sun.jna.platform.win32.BaseTSD.SIZE_T): Pointer?
    fun GlobalFree(hMem: Pointer): Pointer?

    companion object {
        const val GMEM_MOVEABLE = 0x0002
        val INSTANCE: ExtendedKernel32 by lazy {
            Native.load("kernel32", ExtendedKernel32::class.java, W32APIOptions.DEFAULT_OPTIONS)
        }
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsSelectionCapturer.kt`
```kotlin
package com.vocabolt.desktop.platform

import com.snapword.app.domain.CopiedText
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.BaseTSD
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.DWORD
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.platform.win32.WinDef.WORD
import com.sun.jna.platform.win32.WinUser.INPUT
import com.vocabolt.desktop.data.DesktopPaths
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface CaptureResult {
    data class SelectedText(
        val cleaned: String,
        val hyphenAlternatives: Map<String, String>
    ) : CaptureResult

    data object NoSelection : CaptureResult

    data class Failed(val reason: String) : CaptureResult
}

interface ClipboardNativeBridge {
    fun openClipboardWithRetry(retries: Int = 5, delayMs: Long = 20L): Boolean
    fun closeClipboard()
    fun backupFormats(): Map<Int, ByteArray>
    fun restoreFormats(formats: Map<Int, ByteArray>): Boolean
    fun readUnicodeText(): String?
    fun getSequenceNumber(): Int
    fun areTriggerKeysDown(hotkeyVk: Int): Boolean
    fun releaseTriggerKeys(hotkeyVk: Int)
    fun sendCtrlC(): Boolean
    fun sleepMs(ms: Long)
}

/**
 * Seçili metni pano içeriğini engellemeden güvenli sırayla alır:
 * - Mevcut pano biçimlerini (metin, resim, dosya, HTML, RTF, PNG) yalnızca bellekte yedekler.
 * - Tetikleyici tuşların bırakılmasını bekler (≤600 ms); hâlâ basılıysa yalnızca key-up gönderir.
 * - `SendInput Ctrl+C` ile iki kez dener (500 ms + 400 ms).
 * - Pano numarası değişince metin gelene kadar kısa süre bekler (≤300 ms).
 * - Kullanıcı arada başka bir şey kopyalamadıysa önceki pano biçimlerini geri yükler.
 */
class WindowsSelectionCapturer(
    private val bridge: ClipboardNativeBridge = defaultBridge()
) {
    private val _lastDiagnostic = MutableStateFlow<String?>(null)
    val lastDiagnostic: StateFlow<String?> = _lastDiagnostic.asStateFlow()

    fun capture(spec: HotkeySpec): CaptureResult {
        val backup = withClipboard { bridge.backupFormats() }
        val backupStatus = if (backup == null) "yedek alınamadı (pano kilitli)" else "yedek ${backup.size} biçim"

        val releaseWaitMs = waitUntilMeasured(RELEASE_TIMEOUT_MS) { !bridge.areTriggerKeysDown(spec.keyCode) }
        val forcedRelease = bridge.areTriggerKeysDown(spec.keyCode)
        if (forcedRelease) {
            bridge.releaseTriggerKeys(spec.keyCode)
        }
        val releaseNote = if (forcedRelease) "tuş bırakma ${releaseWaitMs} ms (zorla bırakıldı)" else "tuş bırakma ${releaseWaitMs} ms"

        val before = bridge.getSequenceNumber()
        var copied = false
        var attempt = 0
        var totalCopyWaitMs = 0L
        for (timeout in COPY_TIMEOUTS_MS) {
            attempt++
            if (!bridge.sendCtrlC()) {
                _lastDiagnostic.value = "$releaseNote, kopyalama tuşu engellendi, deneme $attempt"
                return CaptureResult.Failed("Windows kopyalama tuşunu engelledi.")
            }
            val waited = waitUntilMeasured(timeout) { bridge.getSequenceNumber() != before }
            totalCopyWaitMs += waited
            if (bridge.getSequenceNumber() != before) {
                copied = true
                break
            }
        }
        if (!copied) {
            _lastDiagnostic.value = "$releaseNote, kopyalama yanıtı yok, deneme $attempt"
            return CaptureResult.NoSelection
        }

        // Pano numarası metinden önce değişebilir; metin gelene kadar kısa süre dene.
        var raw: String? = null
        var ownSeq: Int? = null
        val readWaitMs = waitUntilMeasured(READ_TIMEOUT_MS) {
            withClipboard {
                ownSeq = bridge.getSequenceNumber()
                raw = bridge.readUnicodeText()
            }
            !raw.isNullOrBlank()
        }

        var restored = false
        if (backup != null && ownSeq != null && bridge.getSequenceNumber() == ownSeq) {
            restored = withClipboard { bridge.restoreFormats(backup) } ?: false
        }
        val restoreNote = when {
            backup == null -> backupStatus
            ownSeq == null -> "pano okunamadı"
            bridge.getSequenceNumber() != ownSeq && !restored -> "yeni pano korundu"
            restored -> "geri yüklendi"
            else -> "geri yüklenemedi"
        }

        val text = raw
        if (text == null) {
            _lastDiagnostic.value = "$releaseNote, kopya ${totalCopyWaitMs} ms, metin yok, deneme $attempt, $restoreNote"
            return CaptureResult.Failed("Kopyalanan içerikte metin yok.")
        }
        val cleaned = CopiedText.clean(text).trim()
        if (cleaned.isEmpty()) {
            _lastDiagnostic.value = "$releaseNote, kopya ${totalCopyWaitMs} ms, boş metin, deneme $attempt, $restoreNote"
            return CaptureResult.NoSelection
        }
        // Gizlilik: seçilen metin teşhis satırına ASLA yazılmaz.
        _lastDiagnostic.value = "$releaseNote, kopya ${totalCopyWaitMs} ms, okuma ${readWaitMs} ms, deneme $attempt, $restoreNote"
        return CaptureResult.SelectedText(cleaned, CopiedText.hyphenAlternatives(text))
    }

    private fun waitUntilMeasured(timeoutMs: Long, done: () -> Boolean): Long {
        var waited = 0L
        while (!done()) {
            if (waited >= timeoutMs) return waited
            bridge.sleepMs(POLL_STEP_MS)
            waited += POLL_STEP_MS
        }
        return waited
    }

    private fun <T> withClipboard(block: () -> T): T? {
        if (!bridge.openClipboardWithRetry()) return null
        return try {
            block()
        } finally {
            bridge.closeClipboard()
        }
    }

    companion object {
        const val POLL_STEP_MS = 10L
        const val RELEASE_TIMEOUT_MS = 600L
        const val READ_TIMEOUT_MS = 300L
        val COPY_TIMEOUTS_MS = longArrayOf(500L, 400L)
        const val MAX_BACKUP_BYTES = 64L * 1024 * 1024

        fun defaultBridge(ownerHwndProvider: () -> HWND? = { null }): ClipboardNativeBridge =
            if (DesktopPaths.isWindows()) Win32ClipboardBridge(ownerHwndProvider) else NoOpClipboardBridge
    }
}

private object NoOpClipboardBridge : ClipboardNativeBridge {
    override fun openClipboardWithRetry(retries: Int, delayMs: Long): Boolean = false
    override fun closeClipboard() = Unit
    override fun backupFormats(): Map<Int, ByteArray> = emptyMap()
    override fun restoreFormats(formats: Map<Int, ByteArray>): Boolean = false
    override fun readUnicodeText(): String? = null
    override fun getSequenceNumber(): Int = 0
    override fun areTriggerKeysDown(hotkeyVk: Int): Boolean = false
    override fun releaseTriggerKeys(hotkeyVk: Int) = Unit
    override fun sendCtrlC(): Boolean = false
    override fun sleepMs(ms: Long) = Unit
}

private class Win32ClipboardBridge(
    private val ownerHwndProvider: () -> HWND?
) : ClipboardNativeBridge {
    private val user32Ext = ExtendedUser32.INSTANCE
    private val kernel32Ext = ExtendedKernel32.INSTANCE
    private val user32 = User32.INSTANCE

    private val keepFormats: List<Int> by lazy {
        listOf(CF_UNICODETEXT, CF_DIB, CF_HDROP) +
            listOf("HTML Format", "Rich Text Format", "PNG")
                .map { user32Ext.RegisterClipboardFormat(it) }
                .filter { it != 0 }
    }

    override fun openClipboardWithRetry(retries: Int, delayMs: Long): Boolean {
        val owner = ownerHwndProvider()
        repeat(retries) { attempt ->
            if (user32Ext.OpenClipboard(owner)) return true
            if (attempt < retries - 1) sleepMs(delayMs)
        }
        return false
    }

    override fun closeClipboard() {
        runCatching { user32Ext.CloseClipboard() }
    }

    override fun backupFormats(): Map<Int, ByteArray> = keepFormats
        .filter { user32Ext.IsClipboardFormatAvailable(it) }
        .mapNotNull { format ->
            val handle = user32Ext.GetClipboardData(format) ?: return@mapNotNull null
            val size = kernel32Ext.GlobalSize(handle).toLong()
            if (size !in 1..WindowsSelectionCapturer.MAX_BACKUP_BYTES) return@mapNotNull null
            val ptr = kernel32Ext.GlobalLock(handle) ?: return@mapNotNull null
            try {
                format to ptr.getByteArray(0L, size.toInt())
            } finally {
                kernel32Ext.GlobalUnlock(handle)
            }
        }.toMap()

    override fun restoreFormats(formats: Map<Int, ByteArray>): Boolean {
        if (formats.isEmpty()) return true
        if (!user32Ext.EmptyClipboard()) return false
        var restoredAny = false
        for ((format, bytes) in formats) {
            if (bytes.isEmpty()) continue
            val hMem = kernel32Ext.GlobalAlloc(ExtendedKernel32.GMEM_MOVEABLE, BaseTSD.SIZE_T(bytes.size.toLong()))
                ?: continue
            val ptr: Pointer? = kernel32Ext.GlobalLock(hMem)
            if (ptr == null) {
                kernel32Ext.GlobalFree(hMem)
                continue
            }
            try {
                ptr.write(0L, bytes, 0, bytes.size)
            } finally {
                kernel32Ext.GlobalUnlock(hMem)
            }
            if (user32Ext.SetClipboardData(format, hMem) != null) {
                restoredAny = true
            } else {
                kernel32Ext.GlobalFree(hMem)
            }
        }
        return restoredAny
    }

    override fun readUnicodeText(): String? {
        if (!user32Ext.IsClipboardFormatAvailable(CF_UNICODETEXT)) return null
        val handle = user32Ext.GetClipboardData(CF_UNICODETEXT) ?: return null
        val ptr = kernel32Ext.GlobalLock(handle) ?: return null
        return try {
            ptr.getWideString(0L)
        } finally {
            kernel32Ext.GlobalUnlock(handle)
        }
    }

    override fun getSequenceNumber(): Int = user32Ext.GetClipboardSequenceNumber()

    override fun areTriggerKeysDown(hotkeyVk: Int): Boolean {
        val keys = intArrayOf(
            VK_LCONTROL, VK_RCONTROL, VK_CONTROL,
            VK_LSHIFT, VK_RSHIFT, VK_SHIFT,
            VK_LMENU, VK_RMENU, VK_MENU,
            VK_LWIN, VK_RWIN,
            hotkeyVk
        )
        return keys.any { vk -> isKeyDown(vk) }
    }

    override fun releaseTriggerKeys(hotkeyVk: Int) {
        val candidates = buildList {
            add(hotkeyVk)
            add(VK_LSHIFT); add(VK_RSHIFT)
            add(VK_LCONTROL); add(VK_RCONTROL)
            add(VK_LMENU); add(VK_RMENU)
            add(VK_LWIN); add(VK_RWIN)
            if (isKeyDown(VK_SHIFT) && !isKeyDown(VK_LSHIFT) && !isKeyDown(VK_RSHIFT)) add(VK_SHIFT)
            if (isKeyDown(VK_CONTROL) && !isKeyDown(VK_LCONTROL) && !isKeyDown(VK_RCONTROL)) add(VK_CONTROL)
            if (isKeyDown(VK_MENU) && !isKeyDown(VK_LMENU) && !isKeyDown(VK_RMENU)) add(VK_MENU)
        }.distinct().filter { isKeyDown(it) }

        if (candidates.isEmpty()) return
        @Suppress("UNCHECKED_CAST")
        val inputs = INPUT().toArray(candidates.size) as Array<INPUT>
        candidates.forEachIndexed { idx, vk ->
            val extended = vk == VK_RCONTROL || vk == VK_RMENU || vk == VK_LWIN || vk == VK_RWIN
            setKeyInput(inputs[idx], vk, keyUp = true, extended = extended)
        }
        user32.SendInput(DWORD(candidates.size.toLong()), inputs, inputs[0].size())
    }

    override fun sendCtrlC(): Boolean {
        @Suppress("UNCHECKED_CAST")
        val inputs = INPUT().toArray(4) as Array<INPUT>
        setKeyInput(inputs[0], VK_CONTROL, keyUp = false)
        setKeyInput(inputs[1], 'C'.code, keyUp = false)
        setKeyInput(inputs[2], 'C'.code, keyUp = true)
        setKeyInput(inputs[3], VK_CONTROL, keyUp = true)
        return user32.SendInput(DWORD(4), inputs, inputs[0].size()).toInt() == 4
    }

    private fun isKeyDown(vk: Int): Boolean =
        (user32Ext.GetAsyncKeyState(vk).toInt() and 0x8000) != 0

    private fun setKeyInput(input: INPUT, vk: Int, keyUp: Boolean, extended: Boolean = false) {
        input.type = DWORD(INPUT.INPUT_KEYBOARD.toLong())
        input.input.setType("ki")
        input.input.ki.wVk = WORD(vk.toLong())
        input.input.ki.wScan = WORD(0)
        val flags = (if (keyUp) KEYEVENTF_KEYUP else 0L) or (if (extended) KEYEVENTF_EXTENDEDKEY else 0L)
        input.input.ki.dwFlags = DWORD(flags)
        input.input.ki.time = DWORD(0)
        input.input.ki.dwExtraInfo = BaseTSD.ULONG_PTR(0)
    }

    override fun sleepMs(ms: Long) {
        runCatching { Thread.sleep(ms) }
    }

    companion object {
        private const val KEYEVENTF_EXTENDEDKEY = 0x0001L
        private const val KEYEVENTF_KEYUP = 0x0002L
        private const val CF_DIB = 8
        private const val CF_UNICODETEXT = 13
        private const val CF_HDROP = 15
        private const val VK_SHIFT = 0x10
        private const val VK_CONTROL = 0x11
        private const val VK_MENU = 0x12
        private const val VK_LWIN = 0x5B
        private const val VK_RWIN = 0x5C
        private const val VK_LSHIFT = 0xA0
        private const val VK_RSHIFT = 0xA1
        private const val VK_LCONTROL = 0xA2
        private const val VK_RCONTROL = 0xA3
        private const val VK_LMENU = 0xA4
        private const val VK_RMENU = 0xA5
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/platform/PopupPositioner.kt`
```kotlin
package com.vocabolt.desktop.platform

import java.awt.GraphicsEnvironment
import java.awt.MouseInfo

data class WorkArea(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

object PopupPositioner {

    /**
     * İmlecin hemen yanında (tercihen sağ-alt) ama çalışma alanı (`rcWork`) dışına taşmadan konum hesaplar.
     * Tüm değerler dp / mantıksal piksel birimindedir.
     */
    fun computePopupOrigin(
        cursorX: Int,
        cursorY: Int,
        width: Int,
        height: Int,
        area: WorkArea,
        offset: Int = 14
    ): Pair<Int, Int> {
        val preferX = cursorX + offset
        val preferY = cursorY + offset
        val rawX = if (preferX + width <= area.right) preferX else cursorX - width - offset
        val rawY = if (preferY + height <= area.bottom) preferY else cursorY - height - offset
        val maxX = (area.right - width).coerceAtLeast(area.left)
        val maxY = (area.bottom - height).coerceAtLeast(area.top)
        return rawX.coerceIn(area.left, maxX) to rawY.coerceIn(area.top, maxY)
    }

    /** İmlecin bulunduğu monitörün AWT koordinat sistemindeki konumunu ve çalışma alanını döner. */
    fun currentOrigin(widthDp: Int, heightDp: Int): Pair<Int, Int> {
        val (cursorX, cursorY, area) = queryAwtMetrics()
        return computePopupOrigin(cursorX, cursorY, widthDp, heightDp, area)
    }

    private data class ScreenMetrics(val cursorX: Int, val cursorY: Int, val area: WorkArea)

    private fun queryAwtMetrics(): ScreenMetrics = runCatching {
        val pointer = MouseInfo.getPointerInfo()?.location
        val ge = GraphicsEnvironment.getLocalGraphicsEnvironment()
        val dev = if (pointer != null) {
            ge.screenDevices.firstOrNull { it.defaultConfiguration.bounds.contains(pointer) }
        } else null
        val target = dev ?: ge.defaultScreenDevice
        val bounds = target.defaultConfiguration.bounds
        val insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(target.defaultConfiguration)
        ScreenMetrics(
            cursorX = pointer?.x ?: (bounds.x + bounds.width / 2),
            cursorY = pointer?.y ?: (bounds.y + bounds.height / 2),
            area = WorkArea(
                left = bounds.x + insets.left,
                top = bounds.y + insets.top,
                right = bounds.x + bounds.width - insets.right,
                bottom = bounds.y + bounds.height - insets.bottom
            )
        )
    }.getOrDefault(ScreenMetrics(200, 200, WorkArea(0, 0, 1280, 720)))
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/platform/DesktopSpeaker.kt`
```kotlin
package com.vocabolt.desktop.platform

import com.vocabolt.desktop.data.DesktopPaths
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Windows yerleşik ses sentezini (System.Speech) tek kalıcı PowerShell sürecinde çalıştırır.
 * Güvenlik: Metin ASLA komut satırına eklenmez; yalnızca UTF-8 stdin üzerinden veri satırı olarak iletilir.
 * İngilizce (`en-*`) ses yüklü değilse exit 3 ile çıkar ve Türkçe sesle yanlış telaffuz yapmaz.
 */
class DesktopSpeaker(
    private val speechRateProvider: () -> Float,
    private val onError: (String) -> Unit = {},
    private val isWindows: () -> Boolean = DesktopPaths::isWindows
) {
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "vocabolt-tts").apply { isDaemon = true }
    }

    private val writerLock = Any()

    @Volatile
    private var closed = false
    private var process: Process? = null
    private var writer: BufferedWriter? = null

    fun speak(text: String) {
        val clean = text.replace(Regex("[\\r\\n]+"), " ").trim()
        if (clean.isEmpty() || closed || !isWindows()) return
        val rate = ((speechRateProvider().coerceIn(0.6f, 1.4f) - 1.0f) * 8f).roundToInt().coerceIn(-5, 5)
        runCatching {
            executor.submit {
                if (closed) return@submit
                try {
                    val w = ensureWorkerStarted() ?: return@submit
                    synchronized(writerLock) {
                        w.write("$rate|$clean\n")
                        w.flush()
                    }
                    _isSpeaking.value = true
                } catch (_: Exception) {
                    resetWorker()
                    _isSpeaking.value = false
                }
            }
        }
    }

    fun stop() {
        _isSpeaking.value = false
        if (closed || !isWindows()) return
        runCatching {
            executor.submit {
                val w = writer ?: return@submit
                runCatching {
                    synchronized(writerLock) {
                        w.write("STOP\n")
                        w.flush()
                    }
                }.onFailure { resetWorker() }
            }
        }
    }

    fun shutdown() {
        if (closed) return
        closed = true
        _isSpeaking.value = false
        val p: Process?
        val w: BufferedWriter?
        synchronized(writerLock) {
            p = process
            w = writer
            process = null
            writer = null
            if (w != null) {
                runCatching {
                    w.write("EXIT\n")
                    w.flush()
                    w.close()
                }
            }
        }
        if (p != null) {
            runCatching {
                if (!p.waitFor(500, TimeUnit.MILLISECONDS)) {
                    p.destroyForcibly()
                }
            }
        }
        executor.shutdownNow()
    }

    private fun ensureWorkerStarted(): BufferedWriter? {
        val existing = process
        val existingWriter = writer
        if (existing != null && existing.isAlive && existingWriter != null) {
            return existingWriter
        }
        resetWorker()
        val pb = ProcessBuilder(
            "powershell.exe",
            "-NoProfile",
            "-NonInteractive",
            "-WindowStyle", "Hidden",
            "-Command", CONSTANT_PS_SCRIPT
        )
        pb.redirectError(ProcessBuilder.Redirect.DISCARD)
        val proc = pb.start()
        val outWriter = BufferedWriter(OutputStreamWriter(proc.outputStream, Charsets.UTF_8))
        val inReader = BufferedReader(InputStreamReader(proc.inputStream, Charsets.UTF_8))

        val ready = inReader.readLine()
        if (ready == "READY") {
            process = proc
            writer = outWriter
            return outWriter
        }
        val exitCode = runCatching { proc.waitFor() }.getOrDefault(-1)
        runCatching { outWriter.close() }
        runCatching { inReader.close() }
        if (exitCode == EXIT_NO_ENGLISH_VOICE) {
            onError(NO_ENGLISH_VOICE_MESSAGE)
        }
        return null
    }

    private fun resetWorker() {
        val prevProc = process
        val prevWriter = writer
        process = null
        writer = null
        runCatching { prevWriter?.close() }
        runCatching { prevProc?.destroyForcibly() }
    }

    companion object {
        const val EXIT_NO_ENGLISH_VOICE = 3
        const val NO_ENGLISH_VOICE_MESSAGE =
            "İngilizce ses yüklü değil. Windows Ayarları → Zaman ve Dil → Konuşma bölümünden ekle."

        // Kullanıcı metni yalnızca stdin'den okunur; komut enjeksiyonu riski yoktur.
        internal val CONSTANT_PS_SCRIPT = """
            [Console]::InputEncoding = [System.Text.Encoding]::UTF8
            [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
            Add-Type -AssemblyName System.Speech
            ${'$'}s = New-Object System.Speech.Synthesis.SpeechSynthesizer
            ${'$'}v = ${'$'}s.GetInstalledVoices() | Where-Object { ${'$'}_.Enabled -and ${'$'}_.VoiceInfo.Culture.Name -like 'en-*' } | Select-Object -First 1
            if (-not ${'$'}v) { ${'$'}s.Dispose(); exit 3 }
            ${'$'}s.SelectVoice(${'$'}v.VoiceInfo.Name)
            [Console]::Out.WriteLine('READY')
            [Console]::Out.Flush()
            while (${'$'}null -ne (${'$'}line = [Console]::In.ReadLine())) {
                if (${'$'}line -eq 'EXIT') { break }
                if (${'$'}line -eq 'STOP') { ${'$'}s.SpeakAsyncCancelAll(); continue }
                ${'$'}idx = ${'$'}line.IndexOf('|')
                if (${'$'}idx -lt 1) { continue }
                ${'$'}r = 0
                if (-not [int]::TryParse(${'$'}line.Substring(0, ${'$'}idx), [ref]${'$'}r)) { continue }
                ${'$'}t = ${'$'}line.Substring(${'$'}idx + 1)
                if ([string]::IsNullOrWhiteSpace(${'$'}t)) { continue }
                ${'$'}s.SpeakAsyncCancelAll()
                ${'$'}s.Rate = ${'$'}r
                [void]${'$'}s.SpeakAsync(${'$'}t)
            }
            ${'$'}s.Dispose()
        """.trimIndent()
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsAutostart.kt`
```kotlin
package com.vocabolt.desktop.platform

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import com.vocabolt.desktop.data.DesktopPaths

object WindowsAutostart {
    private const val RUN_KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Run"
    private const val VALUE_NAME = "VocaBolt"

    fun isSupported(): Boolean = DesktopPaths.isWindows() && resolveExecutablePath() != null

    fun setEnabled(enabled: Boolean): Boolean {
        if (!DesktopPaths.isWindows()) return false
        return runCatching {
            if (enabled) {
                val exe = resolveExecutablePath() ?: return false
                Advapi32Util.registrySetStringValue(
                    WinReg.HKEY_CURRENT_USER,
                    RUN_KEY,
                    VALUE_NAME,
                    "\"$exe\" --tray"
                )
            } else {
                if (Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME)) {
                    Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME)
                }
            }
            true
        }.getOrDefault(false)
    }

    /** Eski sürümden kalan `--tray` parametresi olmayan başlangıç kaydını yeniler. */
    fun refreshIfEnabled() {
        if (!DesktopPaths.isWindows()) return
        runCatching {
            if (!Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME)) return
            val exe = resolveExecutablePath() ?: return
            val expected = "\"$exe\" --tray"
            val current = Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME)
            if (current != expected) {
                Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME, expected)
            }
        }
    }

    fun isEnabled(): Boolean {
        if (!DesktopPaths.isWindows()) return false
        return runCatching {
            Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, VALUE_NAME)
        }.getOrDefault(false)
    }

    private fun resolveExecutablePath(): String? {
        val cmd = ProcessHandle.current().info().command().orElse(null) ?: return null
        return cmd.takeIf { it.lowercase().endsWith("vocabolt.exe") }
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/platform/SingleInstanceGuard.kt`
```kotlin
package com.vocabolt.desktop.platform

import java.io.BufferedReader
import java.io.Closeable
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Aynı veritabanını iki kopyanın birden açmasını önler.
 * İkinci kopya açılırsa ilk kopyaya loopback soketten SHOW sinyali gönderir.
 */
class SingleInstanceGuard(
    private val lockFile: File,
    private val portFile: File
) : Closeable {

    private var raf: RandomAccessFile? = null
    private var channel: FileChannel? = null
    private var lock: FileLock? = null
    private var server: ServerSocket? = null
    private val running = AtomicBoolean(false)
    private var acceptThread: Thread? = null
    private var token: String = ""

    fun acquireOrSignalExisting(onShowRequested: () -> Unit): Boolean {
        lockFile.parentFile?.mkdirs()
        val openedRaf = RandomAccessFile(lockFile, "rw")
        val openedChannel = openedRaf.channel
        val acquired = runCatching { openedChannel.tryLock() }.getOrNull()
        if (acquired == null) {
            runCatching { openedChannel.close() }
            runCatching { openedRaf.close() }
            signalExisting()
            return false
        }
        raf = openedRaf
        channel = openedChannel
        lock = acquired
        token = UUID.randomUUID().toString()

        val ss = ServerSocket(0, 4, InetAddress.getLoopbackAddress())
        server = ss
        portFile.writeText("${ss.localPort}:$token", Charsets.UTF_8)
        running.set(true)
        acceptThread = Thread({
            while (running.get()) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
                runCatching {
                    client.soTimeout = 1_000
                    client.use { s ->
                        val line = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8)).readLine()
                        if (line == "$token:SHOW") {
                            onShowRequested()
                        }
                    }
                }
            }
        }, "vocabolt-single-instance").apply {
            isDaemon = true
            start()
        }
        return true
    }

    private fun signalExisting() {
        runCatching {
            if (!portFile.exists()) return
            val parts = portFile.readText(Charsets.UTF_8).trim().split(":", limit = 2)
            if (parts.size != 2) return
            val port = parts[0].toIntOrNull() ?: return
            val existingToken = parts[1]
            Socket(InetAddress.getLoopbackAddress(), port).use { s ->
                s.soTimeout = 1_000
                OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8).use { w ->
                    w.write("$existingToken:SHOW\n")
                    w.flush()
                }
            }
        }
    }

    override fun close() {
        running.set(false)
        runCatching { server?.close() }
        runCatching { acceptThread?.join(500) }
        runCatching { portFile.delete() }
        runCatching { lock?.release() }
        runCatching { channel?.close() }
        runCatching { raf?.close() }
        server = null
        lock = null
        channel = null
        raf = null
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/service/DesktopEnrichScheduler.kt`
```kotlin
package com.vocabolt.desktop.service

import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.worker.EnrichExecutor
import com.snapword.app.worker.EnrichStepOutcome
import com.snapword.app.worker.SweepOutcome
import com.vocabolt.desktop.data.DesktopPrefsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class DesktopEnrichScheduler(
    private val scope: CoroutineScope,
    private val repository: WordRepository,
    private val prefs: DesktopPrefsStore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val initialDelayMs: Long = 15_000L,
    private val errorBackoffMs: Long = 60_000L,
    private val rateLimitCooldownMs: Long = RATE_LIMIT_COOLDOWN_MS,
    private val enrichOne: suspend (WordEntry) -> EnrichStepOutcome = { row ->
        EnrichExecutor.enrichRow(row, repository, prefs.getApiKey(), prefs.getModel())
    }
) {
    private val wake = Channel<Boolean>(Channel.CONFLATED) // includeRecent
    private val singleWordQueue = Channel<Long>(Channel.UNLIMITED)
    private var workerJob: Job? = null

    @Volatile
    private var rateLimitedUntilMs: Long = 0L

    fun start() {
        if (workerJob?.isActive == true) return
        workerJob = scope.launch(Dispatchers.IO) {
            var retryBackoffMs = 30_000L
            var includeRecent = false
            // İlk açılışta kısa bekleme; aktif aramalarla çakışmasın.
            if (initialDelayMs > 0L) delay(initialDelayMs)
            while (isActive) {
                try {
                    val cooldownRemaining = rateLimitedUntilMs - clock()
                    if (cooldownRemaining > 0L) {
                        val woken = withTimeoutOrNull(cooldownRemaining) { wake.receive() }
                        if (woken != null) includeRecent = includeRecent || woken
                        continue
                    }

                    // Öncelik ertelenmiş tekil kelimelerde
                    while (true) {
                        val wordId = singleWordQueue.tryReceive().getOrNull() ?: break
                        if (!prefs.settings.value.onlineEnrichment) continue
                        val row = repository.getById(wordId) ?: continue
                        if (row.enrichState == WordEntry.ENRICH_DONE) continue
                        val outcome = enrichOne(row)
                        if (outcome == EnrichStepOutcome.RATE_LIMITED) {
                            notifyRateLimited()
                            break
                        }
                    }

                    if (rateLimitedUntilMs - clock() > 0L) {
                        continue
                    }

                    if (prefs.settings.value.onlineEnrichment) {
                        val before = if (includeRecent) Long.MAX_VALUE else clock() - GRACE_PERIOD_MS
                        includeRecent = false
                        val ids = repository.getPendingWordIds(before = before, limit = BATCH_LIMIT)
                        if (ids.isNotEmpty()) {
                            when (
                                EnrichExecutor.runSweep(ids = ids, repo = repository) { row ->
                                    enrichOne(row)
                                }
                            ) {
                                SweepOutcome.STOP -> retryBackoffMs = 5 * 60_000L
                                SweepOutcome.RATE_LIMITED -> {
                                    notifyRateLimited()
                                    continue
                                }
                                SweepOutcome.RETRY -> {
                                    delay(retryBackoffMs)
                                    retryBackoffMs = (retryBackoffMs * 2).coerceAtMost(10 * 60_000L)
                                    continue
                                }
                                SweepOutcome.DONE -> {
                                    retryBackoffMs = 30_000L
                                    if (ids.size == BATCH_LIMIT) {
                                        delay(5_000L)
                                        continue
                                    }
                                }
                            }
                        }
                    }

                    val woken = withTimeoutOrNull(SWEEP_INTERVAL_MS) { wake.receive() }
                    if (woken != null) {
                        includeRecent = woken
                        delay(2_000L)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    delay(errorBackoffMs)
                }
            }
        }
    }

    fun notifyRateLimited() {
        rateLimitedUntilMs = maxOf(rateLimitedUntilMs, clock() + rateLimitCooldownMs)
    }

    fun clearRateLimitCooldown() {
        rateLimitedUntilMs = 0L
    }

    fun enqueueDeferred(wordId: Long) {
        if (wordId > 0L) singleWordQueue.trySend(wordId)
        wake.trySend(false)
    }

    fun triggerSweep(includeRecent: Boolean = false) {
        wake.trySend(includeRecent)
    }

    fun stop() {
        workerJob?.cancel()
        workerJob = null
    }

    companion object {
        const val RATE_LIMIT_COOLDOWN_MS = 10 * 60_000L
        private const val GRACE_PERIOD_MS = 2 * 60_000L
        private const val BATCH_LIMIT = 10
        private const val SWEEP_INTERVAL_MS = 3 * 60_000L
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/service/DesktopBackupService.kt`
```kotlin
package com.vocabolt.desktop.service

import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.ImportStats
import com.vocabolt.desktop.data.DesktopPrefsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class DesktopBackupService(
    private val repository: WordRepository,
    private val prefs: DesktopPrefsStore,
    private val safetyBackupDir: File,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private var periodicJob: Job? = null

    fun startPeriodicScheduler(scope: CoroutineScope) {
        if (periodicJob?.isActive == true) return
        periodicJob = scope.launch(Dispatchers.IO) {
            delay(30_000L)
            while (isActive) {
                runCatching { runAutoBackupIfDue() }
                delay(CHECK_INTERVAL_MS)
            }
        }
    }

    fun stop() {
        periodicJob?.cancel()
        periodicJob = null
    }

    suspend fun exportJsonToFile(target: File): Int = withContext(Dispatchers.IO) {
        val words = repository.getAllWordsOnce()
        val reviews = repository.getBackupReviewsOnce()
        val content = BackupManager.exportJson(words, reviews, now = clock())
        writeAtomic(target, content)
        words.size
    }

    suspend fun exportCsvToFile(target: File): Int = withContext(Dispatchers.IO) {
        val words = repository.getAllWordsOnce()
        writeAtomic(target, BackupManager.exportCsv(words))
        words.size
    }

    suspend fun exportAnkiToFile(target: File): Int = withContext(Dispatchers.IO) {
        val words = repository.getAllWordsOnce()
        writeAtomic(target, BackupManager.exportAnkiTsv(words))
        words.size
    }

    /** İçe aktarmadan önce mevcut defterin doğrulanmış güvenlik yedeğini alır. */
    suspend fun importBackupFromFile(source: File): Pair<ImportStats, File?> = withContext(Dispatchers.IO) {
        val raw = source.readText(Charsets.UTF_8)
        val parsed = BackupManager.parseBackup(raw, now = clock())
        val safetyFile = createSafetyBackupIfNonEmpty()
        val stats = repository.importBackup(parsed)
        stats to safetyFile
    }

    suspend fun runAutoBackupIfDue(): Boolean {
        val s = prefs.settings.value
        val folderPath = s.backupFolder.trim()
        if (folderPath.isEmpty()) return false
        val due = s.lastBackupAt == 0L || (clock() - s.lastBackupAt) >= WEEK_MS
        if (!due) return false
        return runAutoBackupNow()
    }

    suspend fun runAutoBackupNow(): Boolean = withContext(Dispatchers.IO) {
        val folderPath = prefs.settings.value.backupFolder.trim()
        if (folderPath.isEmpty()) return@withContext false
        val folder = File(folderPath)
        if (!folder.exists() && !folder.mkdirs()) {
            prefs.setBackupError("Yedek klasörüne erişilemiyor. Klasörü yeniden seç.")
            return@withContext false
        }
        try {
            val words = repository.getAllWordsOnce()
            if (words.isEmpty()) return@withContext false
            val reviews = repository.getBackupReviewsOnce()
            val payload = BackupManager.exportJson(words, reviews, now = clock())
            writeVerifiedBackup(folder, AUTO_PREFIX, AUTO_NAME_REGEX, payload, words.size)
            prefs.setBackupSuccess(clock())
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            prefs.setBackupError("Son yedek alınamadı. Klasörü ve boş alanı kontrol et.")
            false
        }
    }

    private suspend fun createSafetyBackupIfNonEmpty(): File? {
        val words = repository.getAllWordsOnce()
        if (words.isEmpty()) return null
        safetyBackupDir.mkdirs()
        val reviews = repository.getBackupReviewsOnce()
        val payload = BackupManager.exportJson(words, reviews, now = clock())
        return writeVerifiedBackup(safetyBackupDir, SAFETY_PREFIX, SAFETY_NAME_REGEX, payload, words.size)
    }

    private fun writeVerifiedBackup(
        folder: File,
        prefix: String,
        nameRegex: Regex,
        json: String,
        expectedWords: Int
    ): File {
        val stamp = LocalDateTime.now().format(STAMP_FORMAT)
        var target = File(folder, "$prefix$stamp.json")
        var suffix = 1
        while (target.exists()) {
            target = File(folder, "$prefix$stamp-${"%02d".format(suffix)}.json")
            suffix++
        }
        val tmp = File(folder, "${target.name}.tmp")
        try {
            tmp.writeText(json, Charsets.UTF_8)
            val verified = BackupManager.parseBackup(tmp.readText(Charsets.UTF_8)).words.size
            if (verified != expectedWords) {
                throw IOException("Yedek doğrulanamadı.")
            }
            moveReplace(tmp, target)
        } catch (e: Exception) {
            runCatching { tmp.delete() }
            runCatching { target.delete() }
            throw e
        }
        runCatching {
            folder.listFiles { f -> f.isFile && nameRegex.matches(f.name) }
                ?.sortedByDescending { it.name.removeSuffix(".json") }
                ?.drop(KEEP_COUNT)
                ?.forEach { it.delete() }
        }
        return target
    }

    private fun writeAtomic(target: File, content: String) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        moveReplace(tmp, target)
    }

    private fun moveReplace(src: File, dst: File) {
        try {
            Files.move(src.toPath(), dst.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: Exception) {
            Files.move(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    companion object {
        const val AUTO_PREFIX = "vocabolt-pc-otomatik-"
        private const val SAFETY_PREFIX = "vocabolt-onceki-"
        private const val KEEP_COUNT = 4
        private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
        private const val CHECK_INTERVAL_MS = 60L * 60 * 1000
        private val STAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", Locale.US)
        private val AUTO_NAME_REGEX = Regex("vocabolt-pc-otomatik-\\d{4}-\\d{2}-\\d{2}-\\d{6}(?:-\\d+)?\\.json")
        private val SAFETY_NAME_REGEX = Regex("vocabolt-onceki-\\d{4}-\\d{2}-\\d{2}-\\d{6}(?:-\\d+)?\\.json")
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/ui/theme/DesktopTheme.kt`
```kotlin
package com.vocabolt.desktop.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.sp
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.ThemeMode

val FigtreeFontFamily = FontFamily(
    Font("fonts/figtree_regular.ttf", FontWeight.Normal),
    Font("fonts/figtree_medium.ttf", FontWeight.Medium),
    Font("fonts/figtree_semibold.ttf", FontWeight.SemiBold),
    Font("fonts/figtree_bold.ttf", FontWeight.Bold),
    Font("fonts/figtree_extrabold.ttf", FontWeight.ExtraBold)
)

/** Fonetik/IPA satırı tüm glifleri doğru çizmek için sistem fontunu kullanır. */
val IpaFontFamily = FontFamily.SansSerif

@Immutable
data class VocaColors(
    val isDark: Boolean,
    val bg: Color,
    val panel: Color,
    val raised: Color,
    val line: Color,
    val text: Color,
    val dim: Color,
    val accent: Color,
    val accentHover: Color,
    val accentText: Color,
    val onAccent: Color,
    val ok: Color,
    val okSoft: Color,
    val bad: Color,
    val badSoft: Color,
    val bgArgb: Long,
    val lineArgb: Long,
    val panelArgb: Long
)

private fun paletteToColors(p: DesignTokens.Palette, isDark: Boolean) = VocaColors(
    isDark = isDark,
    bg = Color(p.bg),
    panel = Color(p.panel),
    raised = Color(p.raised),
    line = Color(p.line),
    text = Color(p.text),
    dim = Color(p.dim),
    accent = Color(p.accent),
    accentHover = Color(p.accentHover),
    accentText = Color(p.accentText),
    onAccent = Color(p.onAccent),
    ok = Color(p.ok),
    okSoft = Color(p.okSoft),
    bad = Color(p.bad),
    badSoft = Color(p.badSoft),
    bgArgb = p.bg,
    lineArgb = p.line,
    panelArgb = p.panel
)

private val LightVocaColors = paletteToColors(DesignTokens.Light, isDark = false)
private val DarkVocaColors = paletteToColors(DesignTokens.Dark, isDark = true)
private val AmoledVocaColors = paletteToColors(DesignTokens.Amoled, isDark = true)

private fun buildLightScheme(c: VocaColors) = lightColorScheme(
    primary = c.accent,
    onPrimary = c.onAccent,
    primaryContainer = c.raised,
    onPrimaryContainer = c.accentText,
    secondary = c.text,
    onSecondary = c.panel,
    tertiary = c.ok,
    onTertiary = Color.White,
    background = c.bg,
    onBackground = c.text,
    surface = c.panel,
    onSurface = c.text,
    surfaceVariant = c.raised,
    onSurfaceVariant = c.dim,
    outline = c.line,
    outlineVariant = c.line,
    error = c.bad,
    onError = Color.White
)

private fun buildDarkScheme(c: VocaColors) = darkColorScheme(
    primary = c.accent,
    onPrimary = c.onAccent,
    primaryContainer = c.raised,
    onPrimaryContainer = c.accentText,
    secondary = c.text,
    onSecondary = c.bg,
    tertiary = c.ok,
    onTertiary = Color(0xFF0A1F10),
    background = c.bg,
    onBackground = c.text,
    surface = c.panel,
    onSurface = c.text,
    surfaceVariant = c.raised,
    onSurfaceVariant = c.dim,
    outline = c.line,
    outlineVariant = c.line,
    error = c.bad,
    onError = Color.White
)

private val LightScheme = buildLightScheme(LightVocaColors)
private val DarkScheme = buildDarkScheme(DarkVocaColors)
private val AmoledScheme = buildDarkScheme(AmoledVocaColors)

private val VocaTypography = Typography(
    displayLarge = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 72.sp, lineHeight = 72.sp, letterSpacing = (-2.5).sp),
    displaySmall = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.6).sp),
    headlineLarge = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleLarge = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleMedium = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    titleSmall = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

val LocalVocaColors = staticCompositionLocalOf { DarkVocaColors }

object VocaTheme {
    val colors: VocaColors
        @Composable get() = LocalVocaColors.current
}

fun resolveIsDark(themeMode: ThemeMode, systemDark: Boolean): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK, ThemeMode.AMOLED -> true
}

@Composable
fun VocaBoltTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = resolveIsDark(themeMode, isSystemInDarkTheme())
    val scheme = when {
        !dark -> LightScheme
        themeMode == ThemeMode.AMOLED -> AmoledScheme
        else -> DarkScheme
    }
    val colors = when {
        !dark -> LightVocaColors
        themeMode == ThemeMode.AMOLED -> AmoledVocaColors
        else -> DarkVocaColors
    }
    CompositionLocalProvider(LocalVocaColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = VocaTypography,
            content = content
        )
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/ui/components/VbComponents.kt`
```kotlin
package com.vocabolt.desktop.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.WordStatus
import com.vocabolt.desktop.ui.theme.VocaTheme

@Immutable
data class VbTabItem(val label: String, val count: Int? = null)

@Composable
fun VbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    destructive: Boolean = false,
    enabled: Boolean = true
) {
    val c = VocaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()

    val targetBg = when {
        !enabled -> c.raised.copy(alpha = 0.55f)
        destructive -> if (hovered) c.bad.copy(alpha = 0.88f) else c.bad
        primary -> if (hovered) c.accentHover else c.accent
        else -> if (hovered) c.raised.copy(alpha = 0.9f) else c.panel
    }
    val bg by animateColorAsState(targetBg, tween(DesignTokens.MOTION_FAST_MS))
    val contentColor = when {
        !enabled -> c.dim
        destructive -> Color.White
        primary -> c.onAccent
        else -> c.text
    }
    val border = when {
        focused && enabled -> BorderStroke(2.dp, if (primary) c.text else c.accent)
        !primary && !destructive -> BorderStroke(1.dp, if (hovered && enabled) c.dim.copy(alpha = 0.6f) else c.line)
        else -> null
    }
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)

    Surface(
        modifier = modifier
            .height(36.dp)
            .hoverable(interaction)
            .clip(shape)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick),
        shape = shape,
        color = bg,
        border = border
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (primary) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 13.5.sp
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VbTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true
) {
    val c = VocaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val color = when {
        !enabled -> c.dim.copy(alpha = 0.5f)
        destructive -> c.bad
        accent -> c.accentText
        hovered -> c.text
        else -> c.dim
    }
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .then(if (focused && enabled) Modifier.border(2.dp, c.accent, shape) else Modifier)
            .hoverable(interaction)
            .background(if (hovered && enabled) c.raised.copy(alpha = 0.6f) else Color.Transparent)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VbStatus(status: WordStatus, modifier: Modifier = Modifier) {
    val c = VocaTheme.colors
    val dotColor = when (status) {
        WordStatus.QUEUED -> c.accent
        WordStatus.LEARNING -> c.dim
        WordStatus.LEARNED -> c.ok
        WordStatus.PAUSED -> c.dim.copy(alpha = 0.45f)
    }
    val labelColor = when (status) {
        WordStatus.QUEUED -> c.accentText
        WordStatus.LEARNING -> c.dim
        WordStatus.LEARNED -> c.ok
        WordStatus.PAUSED -> c.dim.copy(alpha = 0.65f)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = labelColor,
            maxLines = 1
        )
    }
}

@Composable
fun VbTabs(
    items: List<VbTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            items.forEachIndexed { idx, item ->
                val selected = idx == selectedIndex
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                Column(
                    modifier = Modifier
                        .hoverable(interaction)
                        .clickable(interactionSource = interaction, indication = null) { onSelect(idx) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = when {
                                selected -> c.text
                                hovered -> c.text.copy(alpha = 0.85f)
                                else -> c.dim
                            },
                            maxLines = 1
                        )
                        if (item.count != null) {
                            Text(
                                text = item.count.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = if (selected) c.accentText else c.dim.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (selected) 1f else 0f)
                            .height(2.dp)
                            .background(if (selected) c.accent else Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(color = c.line, thickness = 1.dp)
    }
}

@Composable
fun VbSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    backgroundColor: Color = VocaTheme.colors.panel,
    onSubmit: (() -> Unit)? = null
) {
    val c = VocaTheme.colors
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(if (focused) c.accent else c.line, tween(DesignTokens.MOTION_FAST_MS))
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)

    Row(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.Rounded.Search,
            contentDescription = null,
            tint = if (focused) c.accentText else c.dim,
            modifier = Modifier.size(16.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = c.dim.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text, fontSize = 13.5.sp),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = if (onSubmit != null) ImeAction.Search else ImeAction.Default),
                keyboardActions = KeyboardActions(onSearch = { onSubmit?.invoke() }, onDone = { onSubmit?.invoke() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged { focused = it.isFocused }
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(22.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Temizle", tint = c.dim, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun VbChoicePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
    val bg by animateColorAsState(if (selected) c.accent else c.panel, tween(DesignTokens.MOTION_FAST_MS))
    val border = if (selected) null else BorderStroke(1.dp, c.line)
    Surface(
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bg,
        border = border
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.5.sp
                ),
                color = if (selected) c.onAccent else c.text,
                maxLines = 1
            )
        }
    }
}

@Composable
fun VbBanner(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    actions: @Composable RowScope.() -> Unit
) {
    val c = VocaTheme.colors
    val shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = c.panel,
        border = BorderStroke(1.dp, c.line)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (dotColor != null) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            actions()
        }
    }
}

@Composable
fun VbDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissText: String = "İptal",
    destructive: Boolean = false,
    content: @Composable () -> Unit
) {
    val c = VocaTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(DesignTokens.DIALOG_RADIUS_DP.dp),
            color = c.panel,
            border = BorderStroke(1.dp, c.line)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = c.text)
                content()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VbTextButton(text = dismissText, onClick = onDismiss)
                    if (confirmText != null && onConfirm != null) {
                        Spacer(Modifier.width(8.dp))
                        VbButton(
                            text = confirmText,
                            onClick = onConfirm,
                            primary = !destructive,
                            destructive = destructive
                        )
                    }
                }
            }
        }
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/ui/DesktopAppState.kt`
```kotlin
package com.vocabolt.desktop.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.popup.LookupController
import com.snapword.app.ui.screens.DailySessionController
import com.snapword.app.ui.screens.SessionConfig
import com.vocabolt.desktop.data.DesktopOfflineDictionary
import com.vocabolt.desktop.data.DesktopPaths
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.data.SqliteWordStore
import com.vocabolt.desktop.platform.CaptureResult
import com.vocabolt.desktop.platform.DesktopSpeaker
import com.vocabolt.desktop.platform.HotkeySpec
import com.vocabolt.desktop.platform.PopupPositioner
import com.vocabolt.desktop.platform.SingleInstanceGuard
import com.vocabolt.desktop.platform.WindowsAutostart
import com.vocabolt.desktop.platform.WindowsHotkeyManager
import com.vocabolt.desktop.platform.WindowsSelectionCapturer
import com.vocabolt.desktop.service.DesktopBackupService
import com.vocabolt.desktop.service.DesktopEnrichScheduler
import com.vocabolt.desktop.util.DesktopCrashLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withTimeoutOrNull
import java.io.Closeable
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.swing.SwingUtilities

sealed interface BulkUndoAction {
    val label: String

    data class ReviewStates(override val label: String, val snapshots: List<WordEntry>) : BulkUndoAction
    data class Tags(override val label: String, val snapshots: List<Pair<Long, String>>) : BulkUndoAction
    data class Deleted(override val label: String, val snapshots: List<WordEntry>) : BulkUndoAction
}

enum class DesktopTab(val label: String) {
    TODAY("Bugün"),
    LIBRARY("Defter"),
    STATS("İstatistik"),
    SETTINGS("Ayarlar")
}

class DesktopAppState(
    val paths: DesktopPaths,
    val crashLog: DesktopCrashLog,
    private val singleInstanceGuard: SingleInstanceGuard
) : Closeable {

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Swing)

    val secretStore = DesktopSecretStore(paths.secretFile)
    val prefs = DesktopPrefsStore(paths.settingsFile, secretStore)
    val store = SqliteWordStore(paths.dbFile)
    val dictionary = DesktopOfflineDictionary(paths.dictDir)
    val repository = WordRepository(store = store, txRunner = store)
    val speaker = DesktopSpeaker(
        speechRateProvider = { prefs.settings.value.speechRate },
        onError = { showToast(it) }
    )
    val enrichScheduler = DesktopEnrichScheduler(scope, repository, prefs)
    val backupService = DesktopBackupService(repository, prefs, paths.safetyBackupDir)

    val hotkeyManager = WindowsHotkeyManager(
        initialSpec = HotkeySpec.parse(prefs.settings.value.hotkeySpec) ?: HotkeySpec(),
        onHotkeyPressed = { handleHotkeyTrigger() }
    )

    val selectionCapturer = WindowsSelectionCapturer(
        WindowsSelectionCapturer.defaultBridge { hotkeyManager.windowHandle() }
    )

    // PDF satır sonunda bölünen tireli kelimelerin yalnızca bu seçimdeki eşlemesi (ör. wellknown -> well-known)
    private val lastHyphenAlternatives = AtomicReference<Map<String, String>>(emptyMap())
    private val capturing = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)

    @Volatile
    private var flushedBeforeClose = false

    val pipeline = TranslationPipeline(
        repository = repository,
        offlineLookup = { query ->
            val alt = lastHyphenAlternatives.get()[query.trim().lowercase(Locale.ROOT)]
            dictionary.lookupWithHyphenFallback(query, alt)
        },
        apiKeyProvider = { prefs.getApiKey() },
        modelProvider = { prefs.getModel() },
        onlineEnrichmentEnabled = { prefs.settings.value.onlineEnrichment },
        onScheduleDeferredEnrich = { id -> enrichScheduler.enqueueDeferred(id) },
        onScheduleDelayedSweep = { enrichScheduler.triggerSweep(includeRecent = false) },
        turkishCandidates = { q -> dictionary.turkishCandidates(q) },
        spellSuggestions = { q -> dictionary.spellSuggestions(q) },
        onRateLimited = { enrichScheduler.notifyRateLimited() }
    )

    val lookupController = LookupController(
        scope = scope,
        repository = repository,
        pipeline = pipeline,
        autoSaveProvider = { prefs.settings.value.autoSave },
        onScheduleDeferredEnrich = { id -> enrichScheduler.enqueueDeferred(id) },
        onScheduleDelayedSweep = { enrichScheduler.triggerSweep(includeRecent = false) }
    )

    val sessionController = DailySessionController(
        scope = scope,
        repository = repository,
        config = {
            val s = prefs.settings.value
            SessionConfig(s.sessionSize, s.dailyNewLimit, s.typingQuestions)
        },
        autoStart = false
    )

    var selectedTab by mutableStateOf(DesktopTab.TODAY)
    var sessionActive by mutableStateOf(false)
    var mainWindowVisible by mutableStateOf(true)
    var mainWindowFocusRequest by mutableStateOf(0)
    var popupVisible by mutableStateOf(false)
    var popupOrigin by mutableStateOf(160 to 160)
    var popupOpenedAtMs by mutableStateOf(0L)
    var popupToast by mutableStateOf<String?>(null)
    var libraryFocusRequest by mutableStateOf(0)
    var librarySelectionModeRequest by mutableStateOf(false)
    var selectedLibraryWordId by mutableStateOf<Long?>(null)
    var statusMessage by mutableStateOf<String?>(null)
    var pendingUndo by mutableStateOf<BulkUndoAction?>(null)
        private set
    private var undoDismissJob: Job? = null
    var trayNotificationPending by mutableStateOf<Pair<String, String>?>(null)

    fun showPendingUndo(action: BulkUndoAction?) {
        undoDismissJob?.cancel()
        undoDismissJob = null
        pendingUndo = action
        if (action != null) {
            undoDismissJob = scope.launch {
                delay(15_000L)
                if (pendingUndo === action) pendingUndo = null
            }
        }
    }

    val popupSize = DpSize(440.dp, 470.dp)

    fun startServices() {
        WindowsAutostart.refreshIfEnabled()
        scope.launch(Dispatchers.IO) { dictionary.warmUp() }
        enrichScheduler.start()
        backupService.startPeriodicScheduler(scope)
        hotkeyManager.start()
    }

    fun showMainWindow(tab: DesktopTab? = null) {
        val action: () -> Unit = {
            if (tab != null) selectedTab = tab
            mainWindowVisible = true
            mainWindowFocusRequest++
        }
        if (SwingUtilities.isEventDispatchThread()) {
            action()
        } else {
            SwingUtilities.invokeLater(action)
        }
    }

    fun hideMainWindowToTray() {
        mainWindowVisible = false
        if (!prefs.settings.value.trayNoticeShown) {
            prefs.setTrayNoticeShown(true)
            trayNotificationPending = "VocaBolt arka planda çalışıyor" to
                "${prefs.settings.value.hotkeySpec} kısayolu hazır. Tam çıkış için sağ alttaki tepsi simgesini kullan."
        }
    }

    fun handleHotkeyTrigger() {
        if (!capturing.compareAndSet(false, true)) return
        val spec = HotkeySpec.parse(prefs.settings.value.hotkeySpec) ?: HotkeySpec()
        scope.launch(Dispatchers.IO) {
            try {
                val capture = selectionCapturer.capture(spec)
                val origin = PopupPositioner.currentOrigin(
                    widthDp = popupSize.width.value.toInt(),
                    heightDp = popupSize.height.value.toInt()
                )
                scope.launch(Dispatchers.Swing) {
                    popupOrigin = origin
                    popupOpenedAtMs = System.currentTimeMillis()
                    popupToast = null
                    when (capture) {
                        is CaptureResult.SelectedText -> {
                            lastHyphenAlternatives.set(capture.hyphenAlternatives)
                            lookupController.startWithText(capture.cleaned)
                        }
                        is CaptureResult.Failed -> {
                            lastHyphenAlternatives.set(emptyMap())
                            lookupController.openManualSearch(capture.reason)
                        }
                        CaptureResult.NoSelection -> {
                            lastHyphenAlternatives.set(emptyMap())
                            lookupController.openManualSearch(null)
                        }
                    }
                    popupVisible = true
                }
            } finally {
                capturing.set(false)
            }
        }
    }

    fun submitPopupManualQuery(text: String) {
        lastHyphenAlternatives.set(emptyMap())
        lookupController.submitManualQuery(text)
    }

    fun openQuickLookupManual() {
        val origin = PopupPositioner.currentOrigin(
            widthDp = popupSize.width.value.toInt(),
            heightDp = popupSize.height.value.toInt()
        )
        popupOrigin = origin
        popupOpenedAtMs = System.currentTimeMillis()
        popupToast = null
        lastHyphenAlternatives.set(emptyMap())
        lookupController.openManualSearch(null)
        popupVisible = true
    }

    fun dismissPopup() {
        if (!popupVisible) return
        popupVisible = false
        popupToast = null
        lastHyphenAlternatives.set(emptyMap())
    }

    fun openWordInLibrary(wordId: Long?) {
        dismissPopup()
        selectedLibraryWordId = wordId
        showMainWindow(DesktopTab.LIBRARY)
    }

    fun openLibraryForSelection() {
        librarySelectionModeRequest = true
        selectedTab = DesktopTab.LIBRARY
    }

    fun startDailySession() {
        showPendingUndo(null)
        sessionActive = true
        sessionController.start()
    }

    fun startSelectedSession(ids: Set<Long>) {
        if (ids.isEmpty()) return
        showPendingUndo(null)
        selectedTab = DesktopTab.TODAY
        sessionActive = true
        sessionController.startSelected(ids)
    }

    fun exitDailySession() {
        sessionController.next()
        sessionActive = false
    }

    fun performUndo() {
        val action = pendingUndo ?: return
        showPendingUndo(null)
        launchAction("Geri alma başarısız.") {
            val restored = when (action) {
                is BulkUndoAction.ReviewStates -> repository.restoreReviewStates(action.snapshots)
                is BulkUndoAction.Tags -> repository.restoreTags(action.snapshots)
                is BulkUndoAction.Deleted -> repository.restoreDeletedWords(action.snapshots)
            }
            showToast(if (restored > 0) "$restored kelime geri alındı." else "Geri alınacak değişiklik kalmadı.")
        }
    }

    fun applyHotkey(spec: HotkeySpec): String? {
        val warning = spec.validationWarning()
        if (spec.isBlocked()) return warning
        prefs.setHotkeySpec(spec.format())
        hotkeyManager.updateHotkey(spec)
        return warning
    }

    fun setLaunchOnStartup(enabled: Boolean) {
        val ok = WindowsAutostart.setEnabled(enabled)
        prefs.setLaunchOnStartup(if (DesktopPaths.isWindows()) ok && enabled else enabled)
        if (DesktopPaths.isWindows() && !ok) {
            showToast("Windows başlangıç ayarı güncellenemedi.")
        }
    }

    fun launchAction(errorText: String, block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                showToast(errorText)
            }
        }
    }

    fun showToast(message: String) {
        val update = {
            statusMessage = message
            if (popupVisible) popupToast = message
        }
        if (SwingUtilities.isEventDispatchThread()) {
            update()
        } else {
            SwingUtilities.invokeLater(update)
        }
    }

    suspend fun flushBeforeClose() {
        withTimeoutOrNull(2_000L) {
            sessionController.flushPendingReview()
        }
        flushedBeforeClose = true
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        if (!flushedBeforeClose && !SwingUtilities.isEventDispatchThread()) {
            runCatching {
                runBlocking {
                    withTimeoutOrNull(2_000L) {
                        sessionController.flushPendingReviewDirect()
                    }
                }
            }
        }
        lookupController.dispose()
        hotkeyManager.stop()
        enrichScheduler.stop()
        backupService.stop()
        speaker.shutdown()
        dictionary.close()
        store.close()
        singleInstanceGuard.close()
        scope.cancel()
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/ui/MainWindow.kt`
```kotlin
package com.vocabolt.desktop.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import com.snapword.app.design.DesignTokens
import com.vocabolt.desktop.platform.WindowsFrameStyler
import com.vocabolt.desktop.ui.screens.LibraryDesktopScreen
import com.vocabolt.desktop.ui.screens.SettingsDesktopScreen
import com.vocabolt.desktop.ui.screens.StatsDesktopScreen
import com.vocabolt.desktop.ui.screens.TodayDesktopScreen
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.launch
import java.awt.Dimension
import java.awt.event.WindowStateListener
import java.util.concurrent.atomic.AtomicBoolean
import javax.imageio.ImageIO

@Composable
fun ApplicationScope.VocaBoltMainWindowAndTray(
    appState: DesktopAppState,
    onExitCompletely: () -> Unit
) {
    val mainIcon = remember { loadIconPainter("/icons/vocabolt.png") }
    val trayIcon = remember { loadIconPainter("/icons/vocabolt_tray.png") ?: mainIcon }
    val trayState = rememberTrayState()
    val snackbarHostState = remember { SnackbarHostState() }
    val exiting = remember { AtomicBoolean(false) }

    LaunchedEffect(appState.trayNotificationPending) {
        val pending = appState.trayNotificationPending ?: return@LaunchedEffect
        runCatching {
            trayState.sendNotification(Notification(pending.first, pending.second, Notification.Type.Info))
        }
        appState.trayNotificationPending = null
    }

    LaunchedEffect(appState.statusMessage) {
        val msg = appState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        appState.statusMessage = null
    }

    if (trayIcon != null) {
        Tray(
            state = trayState,
            icon = trayIcon,
            tooltip = "VocaBolt",
            onAction = { appState.showMainWindow() },
            menu = {
                Item("VocaBolt'u Aç", onClick = { appState.showMainWindow() })
                Item("Hızlı Çeviri", onClick = { appState.openQuickLookupManual() })
                Separator()
                Item("Tam Çıkış", onClick = {
                    if (exiting.compareAndSet(false, true)) {
                        appState.scope.launch {
                            appState.flushBeforeClose()
                            onExitCompletely()
                            exitApplication()
                        }
                    }
                })
            }
        )
    }

    val windowState = rememberWindowState(size = DpSize(1120.dp, 740.dp))
    Window(
        onCloseRequest = { appState.hideMainWindowToTray() },
        visible = appState.mainWindowVisible,
        state = windowState,
        title = "VocaBolt",
        icon = mainIcon,
        undecorated = true,
        resizable = true,
        onPreviewKeyEvent = { ev ->
            if (ev.type == KeyEventType.KeyDown && ev.isCtrlPressed && ev.key == Key.F) {
                appState.selectedTab = DesktopTab.LIBRARY
                appState.libraryFocusRequest++
                true
            } else false
        }
    ) {
        val windowScope = this
        val c = VocaTheme.colors
        var maximized by remember { mutableStateOf(false) }
        var frameHandle by remember { mutableStateOf<AutoCloseable?>(null) }

        LaunchedEffect(window, c.bgArgb) {
            window.background = java.awt.Color(c.bgArgb.toInt())
        }

        DisposableEffect(window) {
            window.minimumSize = Dimension(860, 580)
            maximized = WindowsFrameStyler.isMaximized(window)
            val listener = WindowStateListener {
                maximized = WindowsFrameStyler.isMaximized(window)
            }
            window.addWindowStateListener(listener)
            onDispose {
                window.removeWindowStateListener(listener)
                frameHandle?.close()
                frameHandle = null
            }
        }

        LaunchedEffect(window, appState.mainWindowVisible) {
            if (appState.mainWindowVisible) {
                if (frameHandle == null || !WindowsFrameStyler.isInstalled(window)) {
                    frameHandle?.close()
                    var installed = WindowsFrameStyler.installMainFrame(
                        window = window,
                        isDark = c.isDark,
                        bgArgb = c.bgArgb,
                        borderArgb = c.lineArgb,
                        controlsWidthDp = 138,
                        titleBarHeightDp = 36
                    )
                    if (installed == null) {
                        kotlinx.coroutines.delay(30L)
                        installed = WindowsFrameStyler.installMainFrame(
                            window = window,
                            isDark = c.isDark,
                            bgArgb = c.bgArgb,
                            borderArgb = c.lineArgb,
                            controlsWidthDp = 138,
                            titleBarHeightDp = 36
                        )
                    }
                    frameHandle = installed
                }
                WindowsFrameStyler.applyTheme(window, c.isDark, c.bgArgb, c.lineArgb)
                WindowsFrameStyler.refreshChildren(window)
                maximized = WindowsFrameStyler.isMaximized(window)
                kotlinx.coroutines.delay(150L)
                WindowsFrameStyler.refreshChildren(window)
            }
        }

        LaunchedEffect(window, c.isDark, c.bgArgb, c.lineArgb) {
            WindowsFrameStyler.applyTheme(window, c.isDark, c.bgArgb, c.lineArgb)
        }

        LaunchedEffect(appState.mainWindowVisible, appState.mainWindowFocusRequest) {
            if (appState.mainWindowVisible) {
                windowState.isMinimized = false
                window.toFront()
                window.requestFocus()
                maximized = WindowsFrameStyler.isMaximized(window)
            }
        }

        Surface(modifier = Modifier.fillMaxSize(), color = c.bg) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Logi Options+ tarzı sade 200dp sol kenar çubuğu
                    Column(
                        modifier = Modifier
                            .width(200.dp)
                            .fillMaxHeight()
                            .background(c.bg)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = c.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "VocaBolt",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = c.text
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        DesktopTab.entries.forEach { tab ->
                            SidebarTabItem(
                                label = tab.label,
                                selected = appState.selectedTab == tab,
                                onClick = {
                                    if (tab != DesktopTab.TODAY && appState.sessionActive) {
                                        appState.exitDailySession()
                                    }
                                    appState.selectedTab = tab
                                }
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        HorizontalDivider(
                            color = c.line.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { appState.openQuickLookupManual() }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "Hızlı çeviri",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = c.accentText
                            )
                            Text(
                                "İngilizce → Türkçe",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = c.dim
                            )
                        }
                    }

                    VerticalDivider(color = c.line, thickness = 1.dp)

                    // Sağ ana içerik (üstte 36dp kesintisiz sürükleme şeridi)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Box(modifier = Modifier.fillMaxSize().padding(top = 36.dp)) {
                            Crossfade(
                                targetState = appState.selectedTab,
                                animationSpec = tween(DesignTokens.MOTION_FAST_MS)
                            ) { tab ->
                                when (tab) {
                                    DesktopTab.TODAY -> TodayDesktopScreen(appState)
                                    DesktopTab.LIBRARY -> LibraryDesktopScreen(appState)
                                    DesktopTab.STATS -> StatsDesktopScreen(appState)
                                    DesktopTab.SETTINGS -> SettingsDesktopScreen(appState)
                                }
                            }
                        }

                        // Sağ üst native pencere kontrolleri (3 x 46dp = 138dp)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .height(36.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WindowControlButton(
                                icon = Icons.Rounded.Remove,
                                description = "Küçült",
                                hoverBg = c.raised,
                                hoverIcon = c.text,
                                onClick = { WindowsFrameStyler.minimize(window) }
                            )
                            WindowControlButton(
                                icon = if (maximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                                description = if (maximized) "Geri al" else "Ekranı kapla",
                                hoverBg = c.raised,
                                hoverIcon = c.text,
                                iconSize = if (maximized) 12 else 13,
                                onClick = {
                                    WindowsFrameStyler.toggleMaximize(window)
                                    maximized = WindowsFrameStyler.isMaximized(window)
                                }
                            )
                            WindowControlButton(
                                icon = Icons.Rounded.Close,
                                description = "Tepsiye gizle",
                                hoverBg = Color(0xFFC42B1C),
                                hoverIcon = Color.White,
                                onClick = { appState.hideMainWindowToTray() }
                            )
                        }
                    }
                }

                if (frameHandle == null) {
                    with(windowScope) {
                        WindowDraggableArea(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth()
                                .padding(end = 138.dp)
                                .height(36.dp)
                        ) {
                            Box(Modifier.fillMaxSize())
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SidebarTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = VocaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(
                when {
                    selected -> c.panel
                    hovered -> c.panel.copy(alpha = 0.5f)
                    else -> Color.Transparent
                }
            )
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(if (selected) c.accent else Color.Transparent)
        )
        Spacer(Modifier.width(17.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 14.sp
            ),
            color = if (selected) c.text else if (hovered) c.text.copy(alpha = 0.9f) else c.dim
        )
    }
}

@Composable
private fun WindowControlButton(
    icon: ImageVector,
    description: String,
    hoverBg: Color,
    hoverIcon: Color,
    iconSize: Int = 15,
    onClick: () -> Unit
) {
    val c = VocaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(36.dp)
            .background(if (hovered) hoverBg else Color.Transparent)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (hovered) hoverIcon else c.dim,
            modifier = Modifier.size(iconSize.dp)
        )
    }
}

private fun loadIconPainter(resourcePath: String): BitmapPainter? = runCatching {
    val stream = DesktopAppState::class.java.getResourceAsStream(resourcePath) ?: return null
    stream.use { BitmapPainter(ImageIO.read(it).toComposeImageBitmap()) }
}.getOrNull()
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/ui/popup/LookupPopupWindow.kt`
```kotlin
package com.vocabolt.desktop.ui.popup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.popup.LookupUiState
import com.vocabolt.desktop.platform.WindowsFrameStyler
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbChoicePill
import com.vocabolt.desktop.ui.components.VbSearchField
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.IpaFontFamily
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener

@Composable
fun LookupPopupWindow(appState: DesktopAppState) {
    val c = VocaTheme.colors
    val settings by appState.prefs.settings.collectAsState()
    val uiState by appState.lookupController.state.collectAsState()
    val windowState = rememberWindowState(
        size = appState.popupSize,
        position = WindowPosition(appState.popupOrigin.first.dp, appState.popupOrigin.second.dp)
    )

    LaunchedEffect(appState.popupOrigin, appState.popupVisible) {
        if (appState.popupVisible) {
            windowState.position = WindowPosition(appState.popupOrigin.first.dp, appState.popupOrigin.second.dp)
        }
    }

    var spokenKey by remember { mutableStateOf("") }
    LaunchedEffect(uiState.event, settings.autoSpeak, uiState.requestSeq) {
        val ready = uiState.event as? LookupEvent.Ready ?: return@LaunchedEffect
        val key = "${uiState.requestSeq}:${ready.entry.word}"
        if (settings.autoSpeak && spokenKey != key) {
            spokenKey = key
            appState.speaker.speak(ready.entry.word)
        }
    }

    Window(
        onCloseRequest = { appState.dismissPopup() },
        visible = appState.popupVisible,
        state = windowState,
        title = "VocaBolt Hızlı Çeviri",
        undecorated = true,
        transparent = false,
        alwaysOnTop = true,
        resizable = false,
        focusable = true,
        onPreviewKeyEvent = { ev ->
            if (ev.type == KeyEventType.KeyDown) {
                when (ev.key) {
                    Key.Escape -> {
                        appState.dismissPopup()
                        true
                    }
                    Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six,
                    Key.NumPad1, Key.NumPad2, Key.NumPad3, Key.NumPad4, Key.NumPad5, Key.NumPad6 -> {
                        val choices = uiState.event as? LookupEvent.Choices
                        if (choices != null) {
                            val idx = when (ev.key) {
                                Key.One, Key.NumPad1 -> 0
                                Key.Two, Key.NumPad2 -> 1
                                Key.Three, Key.NumPad3 -> 2
                                Key.Four, Key.NumPad4 -> 3
                                Key.Five, Key.NumPad5 -> 4
                                else -> 5
                            }
                            choices.candidates.getOrNull(idx)?.let {
                                appState.lookupController.selectCandidate(it.word)
                                true
                            } ?: false
                        } else false
                    }
                    else -> false
                }
            } else false
        }
    ) {
        LaunchedEffect(window, c.isDark, c.panelArgb, c.lineArgb, appState.popupVisible) {
            WindowsFrameStyler.stylePopupWindow(window, c.isDark, c.panelArgb, c.lineArgb)
        }

        LaunchedEffect(appState.popupVisible, appState.popupOpenedAtMs) {
            if (appState.popupVisible) {
                window.toFront()
                window.requestFocus()
                kotlinx.coroutines.delay(300L)
                if (appState.popupVisible && !window.isFocused) {
                    window.toFront()
                    window.requestFocus()
                }
            }
        }

        LaunchedEffect(appState.popupToast) {
            if (appState.popupToast != null) {
                kotlinx.coroutines.delay(5_000L)
                appState.popupToast = null
            }
        }

        DisposableEffect(window) {
            val listener = object : WindowFocusListener {
                override fun windowGainedFocus(e: WindowEvent?) = Unit
                override fun windowLostFocus(e: WindowEvent?) {
                    val elapsed = System.currentTimeMillis() - appState.popupOpenedAtMs
                    if (appState.popupVisible && elapsed > 180L) {
                        appState.dismissPopup()
                    }
                }
            }
            window.addWindowFocusListener(listener)
            onDispose { window.removeWindowFocusListener(listener) }
        }

        PopupContent(
            uiState = uiState,
            autoSave = settings.autoSave,
            popupToast = appState.popupToast,
            onSubmit = { appState.submitPopupManualQuery(it) },
            onSelectWord = { appState.lookupController.selectWordFromMessage(it) },
            onSelectCandidate = { appState.lookupController.selectCandidate(it) },
            onTranslateSentence = { appState.lookupController.translateWholeMessage() },
            onSpeak = { appState.speaker.speak(it) },
            onRefresh = { appState.lookupController.refreshCurrent() },
            onRetry = { appState.lookupController.retryCurrent() },
            onSaveManual = { appState.lookupController.saveManual() },
            onUndo = { appState.lookupController.undo() },
            onOpenInMain = { wordId -> appState.openWordInLibrary(wordId) },
            onDismiss = { appState.dismissPopup() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopupContent(
    uiState: LookupUiState,
    autoSave: Boolean,
    popupToast: String?,
    onSubmit: (String) -> Unit,
    onSelectWord: (String) -> Unit,
    onSelectCandidate: (String) -> Unit,
    onTranslateSentence: () -> Unit,
    onSpeak: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onOpenInMain: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val c = VocaTheme.colors
    var queryText by remember(uiState.requestSeq) { mutableStateOf(uiState.activeQuery) }
    val searchFocus = remember { FocusRequester() }

    LaunchedEffect(uiState.requestSeq, uiState.event == null && uiState.pickableWords.isEmpty()) {
        if (uiState.event == null && uiState.pickableWords.isEmpty() && !uiState.sentenceMode) {
            runCatching { searchFocus.requestFocus() }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = c.panel,
        border = BorderStroke(1.dp, c.line)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Üst arama satırı
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VbSearchField(
                    value = queryText,
                    onValueChange = { queryText = it },
                    placeholder = "Kelime ara…",
                    focusRequester = searchFocus,
                    backgroundColor = c.bg,
                    onSubmit = { onSubmit(queryText) },
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = c.dim, modifier = Modifier.size(16.dp))
                }
            }

            HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)

            // İçerik
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                popupToast?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                }
                uiState.clipboardNote?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                }

                if (uiState.pickableWords.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Bir kelime seç", style = MaterialTheme.typography.labelMedium, color = c.dim)
                        VbTextButton("Tümünü çevir", onClick = onTranslateSentence, accent = true)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.pickableWords.forEach { token ->
                            VbChoicePill(
                                text = token,
                                selected = uiState.activeQuery.equals(token, ignoreCase = true),
                                onClick = {
                                    queryText = token
                                    onSelectWord(token)
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
                }

                if (uiState.sentenceMode) {
                    when (val sev = uiState.sentenceEvent) {
                        is SentenceLookupEvent.Loading, null -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = c.accent)
                                Text("Cümle çevriliyor…", style = MaterialTheme.typography.bodyMedium, color = c.dim)
                            }
                        }
                        is SentenceLookupEvent.Ready -> {
                            Text(sev.source.badge, style = MaterialTheme.typography.labelMedium, color = c.dim)
                            Text(sev.result.translation, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = c.text)
                            if (sev.result.keyWords.isNotEmpty()) {
                                HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
                                sev.result.keyWords.forEach { kw ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                queryText = kw.word
                                                onSelectWord(kw.word)
                                            }
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(kw.word, fontWeight = FontWeight.SemiBold, color = c.text)
                                        Text(kw.turkish, color = c.dim)
                                    }
                                }
                            }
                        }
                        is SentenceLookupEvent.Error -> {
                            Text(sev.message, color = c.bad, style = MaterialTheme.typography.bodyMedium)
                            VbButton("Tekrar dene", primary = false, onClick = onRetry)
                        }
                    }
                } else {
                    when (val ev = uiState.event) {
                        null -> {
                            if (uiState.pickableWords.isEmpty() && uiState.clipboardNote == null) {
                                Text(
                                    "İngilizce veya Türkçe bir kelime yazıp Enter'a bas.\nMetin seçip kısayola bastığında anında burada açılır.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.dim
                                )
                            }
                        }
                        is LookupEvent.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = c.accent)
                                Text("\"${ev.query}\" aranıyor…", style = MaterialTheme.typography.bodyMedium, color = c.dim)
                            }
                        }
                        is LookupEvent.Choices -> {
                            Text("\"${ev.query}\" için hangisini arıyorsun?", style = MaterialTheme.typography.titleSmall, color = c.text)
                            ev.candidates.forEachIndexed { idx, hit ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp))
                                        .background(c.bg)
                                        .clickable { onSelectCandidate(hit.word) }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = c.accentText, modifier = Modifier.width(20.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            if (hit.pos.isBlank()) hit.word else "${hit.word} (${hit.pos})",
                                            fontWeight = FontWeight.SemiBold,
                                            color = c.text
                                        )
                                        Text(hit.turkish, style = MaterialTheme.typography.bodySmall, color = c.dim, maxLines = 2)
                                    }
                                }
                            }
                        }
                        is LookupEvent.Error -> {
                            Text(ev.message, color = c.bad, style = MaterialTheme.typography.bodyMedium)
                            VbButton("Tekrar dene", primary = false, onClick = onRetry)
                        }
                        is LookupEvent.Ready -> {
                            val entry = ev.entry
                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        entry.word,
                                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                                        color = c.text
                                    )
                                    if (entry.phonetic.isNotBlank()) {
                                        Text(entry.phonetic, fontFamily = IpaFontFamily, fontSize = 13.5.sp, color = c.dim)
                                    }
                                    val meta = listOfNotNull(
                                        entry.partOfSpeech.takeIf { it.isNotBlank() },
                                        entry.level.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    if (meta.isNotEmpty()) {
                                        Text(meta, style = MaterialTheme.typography.bodySmall, color = c.dim)
                                    }
                                }
                                IconButton(onClick = { onSpeak(entry.word) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = c.dim, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Yenile", tint = c.dim, modifier = Modifier.size(18.dp))
                                }
                            }

                            Text(
                                entry.turkish,
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
                                color = c.text
                            )

                            if (ev.isEnriching) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.8.dp, color = c.accent)
                                    Text("Detaylar tamamlanıyor…", style = MaterialTheme.typography.bodySmall, color = c.dim)
                                }
                            }
                            ev.enrichmentNote?.let { note ->
                                Text(note, style = MaterialTheme.typography.bodySmall, color = if (ev.isConfigWarning) c.bad else c.accentText)
                            }

                            val examples = WordFormat.examples(entry)
                            if (examples.isNotEmpty()) {
                                HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)
                                examples.take(2).forEach { ex ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(ex.en, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                        if (ex.tr.isNotBlank()) {
                                            Text(ex.tr, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = c.dim)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sabit alt çubuk: ● Sıraya eklendi / Geri al / Kaydet / Defterde aç
            val ready = uiState.event as? LookupEvent.Ready
            if (ready != null && !uiState.sentenceMode) {
                HorizontalDivider(color = c.line, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.bg.copy(alpha = 0.6f))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val savedInSession = (autoSave && !ready.skippedAutoSave && uiState.lastUpsert != null && !uiState.undone) || uiState.savedManually
                    when {
                        savedInSession -> {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(c.ok))
                            Text(
                                if (uiState.lastUpsert?.wasExisting == true) "Defterde" else "Sıraya eklendi",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.dim
                            )
                            VbTextButton("Geri al", onClick = onUndo)
                        }
                        !uiState.undone && (!autoSave || ready.skippedAutoSave) -> {
                            if (ready.skippedAutoSave) {
                                Text("Sık kullanılan sözcük", style = MaterialTheme.typography.bodySmall, color = c.dim)
                            }
                            VbButton("Kaydet", primary = true, onClick = onSaveManual)
                        }
                        else -> {
                            Text("Geri alındı", style = MaterialTheme.typography.labelMedium, color = c.dim)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    VbTextButton(
                        text = "Defterde aç",
                        accent = true,
                        onClick = { onOpenInMain(uiState.lastUpsert?.id ?: ready.entry.id.takeIf { it > 0L }) }
                    )
                }
            }
        }
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/TodayDesktopScreen.kt`
```kotlin
package com.vocabolt.desktop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.study.Question
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.domain.study.Verdict
import com.snapword.app.ui.screens.DailySessionUiState
import com.vocabolt.desktop.ui.BulkUndoAction
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.DesktopTab
import com.vocabolt.desktop.ui.components.VbBanner
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.IpaFontFamily
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TodayDesktopScreen(appState: DesktopAppState) {
    val settings by appState.prefs.settings.collectAsState()
    val statsFlow = remember(settings.dailyGoal) { appState.repository.observeDashboardStats(settings.dailyGoal) }
    val statusCountsFlow = remember { appState.repository.observeStatusCounts() }
    val countsFlow = remember(settings.sessionSize, settings.dailyNewLimit) {
        appState.repository.observeSessionCounts(settings.sessionSize, settings.dailyNewLimit)
    }
    val pausedUnseenFlow = remember { appState.repository.observePausedUnseenCount() }

    val stats by statsFlow.collectAsState(initial = DashboardStats(dailyGoal = settings.dailyGoal))
    val statusCounts by statusCountsFlow.collectAsState(initial = WordStatusCounts())
    val counts by countsFlow.collectAsState(initial = SessionCounts())
    val pausedUnseen by pausedUnseenFlow.collectAsState(initial = 0)

    if (appState.sessionActive) {
        DesktopSessionPane(appState, autoSpeak = settings.autoSpeak, counts = counts)
    } else {
        DesktopHomePane(
            stats = stats,
            statusCounts = statusCounts,
            counts = counts,
            hotkey = settings.hotkeySpec,
            popupVisible = appState.popupVisible,
            showPausedPrompt = !settings.pausedPromptHandled && pausedUnseen > 0,
            pausedUnseenCount = pausedUnseen,
            onRequeuePaused = {
                appState.prefs.setPausedPromptHandled(true)
                appState.launchAction("Kelimeler sıraya alınamadı.") {
                    val prev = appState.repository.requeuePausedUnseen()
                    if (prev.isNotEmpty()) {
                        appState.showPendingUndo(BulkUndoAction.ReviewStates("${prev.size} kelime sıraya alındı", prev))
                        appState.showToast("${prev.size} kelime sıraya alındı.")
                    }
                }
            },
            onDismissPausedPrompt = { appState.prefs.setPausedPromptHandled(true) },
            onStartSession = { appState.startDailySession() },
            onPickWords = { appState.openLibraryForSelection() },
            onOpenLibrary = { appState.selectedTab = DesktopTab.LIBRARY },
            undoAction = appState.pendingUndo,
            onUndo = { appState.performUndo() }
        )
    }
}

@Composable
private fun DesktopHomePane(
    stats: DashboardStats,
    statusCounts: WordStatusCounts,
    counts: SessionCounts,
    hotkey: String,
    popupVisible: Boolean,
    showPausedPrompt: Boolean,
    pausedUnseenCount: Int,
    onRequeuePaused: () -> Unit,
    onDismissPausedPrompt: () -> Unit,
    onStartSession: () -> Unit,
    onPickWords: () -> Unit,
    onOpenLibrary: () -> Unit,
    undoAction: BulkUndoAction?,
    onUndo: () -> Unit
) {
    val c = VocaTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(popupVisible) {
        if (!popupVisible) runCatching { focus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && (ev.key == Key.Enter || ev.key == Key.NumPadEnter) && counts.totalQueued > 0) {
                    onStartSession()
                    true
                } else false
            }
            .focusable()
            .padding(horizontal = 48.dp, vertical = 28.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            if (showPausedPrompt) {
                VbBanner(
                    text = "$pausedUnseenCount kelime tekrarda sorulmuyor. Hepsi sıraya alınsın mı?",
                    dotColor = c.accent
                ) {
                    VbTextButton("Hayır", onClick = onDismissPausedPrompt)
                    VbButton("Sıraya al", onClick = onRequeuePaused, primary = false)
                }
            }

            undoAction?.let { undo ->
                VbBanner(text = undo.label, dotColor = c.ok) {
                    VbTextButton("Geri al", onClick = onUndo, accent = true)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Ana odak satırı: sol dev sayı + sağ 7 günlük grafik
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(48.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${counts.totalQueued}",
                        style = MaterialTheme.typography.displayLarge,
                        color = c.text
                    )
                    Text(
                        text = "kelime sırada",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                        color = c.dim
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when {
                            counts.totalQueued == 0 && statusCounts.total == 0 ->
                                "Defter boş. $hotkey ile kelime çevirdikçe burada görünür."
                            counts.totalQueued == 0 ->
                                "Sırada kelime yok. Tüm tekrarlar tamamlandı."
                            counts.total < counts.totalQueued ->
                                "İlk tur ${counts.total} kelime · yaklaşık ${counts.minutes} dakika"
                            else ->
                                "Yaklaşık ${counts.minutes} dakika sürer"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (counts.totalQueued > 0) {
                            VbButton("Çalışmaya başla", onClick = onStartSession, primary = true)
                            VbTextButton("Kelime seçerek çalış", onClick = onPickWords)
                        } else if (statusCounts.total > 0) {
                            VbButton("Kelime seçerek çalış", onClick = onPickWords, primary = true)
                        } else {
                            VbButton("Deftere kelime ekle", onClick = onOpenLibrary, primary = true)
                        }
                    }
                }

                // Sağ: Son 7 gün çubuk grafiği
                MiniWeekChart(
                    stats = stats,
                    modifier = Modifier.width(280.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            // Sade 3 sütunlu alt sayaç (çerçevesiz, sadece üst hairline)
            HorizontalDivider(color = c.line, thickness = 1.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                FooterMetric("${statusCounts.total}", "kelime", Modifier.weight(1f))
                FooterMetric("${statusCounts.learned}", "öğrenildi", Modifier.weight(1f))
                FooterMetric("${stats.streak}", "gün seri", Modifier.weight(1f))
            }

            Text(
                text = "Kısayol: metin seç → $hotkey · Ctrl+F defterde ara · oturumda 1–4 şık, Enter ilerle, F1 ipucu",
                style = MaterialTheme.typography.bodySmall,
                color = c.dim.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun MiniWeekChart(stats: DashboardStats, modifier: Modifier = Modifier) {
    val c = VocaTheme.colors
    val today = LocalDate.now()
    val trLocale = Locale.forLanguageTag("tr-TR")
    val maxCount = (stats.last7Days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Son 7 gün",
            style = MaterialTheme.typography.labelMedium,
            color = c.dim
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            stats.last7Days.forEach { day ->
                val isToday = day.date == today
                val frac = if (day.count == 0) 0f else (day.count.toFloat() / maxCount).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (day.count > 0) {
                        Text(
                            "${day.count}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) c.accentText else c.dim
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(if (day.count == 0) 4.dp else (14 + 58 * frac).dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (isToday) c.accent else c.raised)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, trLocale).take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) c.text else c.dim
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterMetric(value: String, label: String, modifier: Modifier = Modifier) {
    val c = VocaTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = c.text
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.dim)
    }
}

@Composable
private fun DesktopSessionPane(
    appState: DesktopAppState,
    autoSpeak: Boolean,
    counts: SessionCounts
) {
    val c = VocaTheme.colors
    val controller = appState.sessionController
    val state by controller.state.collectAsState()
    val question = state.question
    var typed by remember(state.questionSeq) { mutableStateOf("") }
    val rootFocus = remember { FocusRequester() }
    val textFocus = remember { FocusRequester() }

    val mayHearWord = question?.kind == QuestionKind.MEANING_CHOICE || state.verdict != null
    LaunchedEffect(state.questionSeq, mayHearWord) {
        if (autoSpeak && question != null && mayHearWord) {
            appState.speaker.speak(question.entry.word)
        }
    }
    LaunchedEffect(state.questionSeq, state.verdict, appState.popupVisible) {
        if (appState.popupVisible) return@LaunchedEffect
        if (question?.kind?.isTyped == true && state.verdict == null) {
            runCatching { textFocus.requestFocus() }
        } else {
            runCatching { rootFocus.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(rootFocus)
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.Escape -> {
                        appState.exitDailySession()
                        true
                    }
                    Key.Enter, Key.NumPadEnter -> {
                        when {
                            state.finished -> {
                                if (!state.customSelection && counts.totalQueued > 0) {
                                    controller.start()
                                } else {
                                    appState.exitDailySession()
                                }
                                true
                            }
                            state.verdict != null -> {
                                controller.next()
                                true
                            }
                            question?.kind == QuestionKind.SELF && !state.revealed -> {
                                controller.reveal()
                                true
                            }
                            else -> false
                        }
                    }
                    Key.Spacebar -> {
                        if (question?.kind == QuestionKind.SELF && !state.revealed && state.verdict == null) {
                            controller.reveal()
                            true
                        } else false
                    }
                    Key.F1 -> {
                        if (question?.kind?.isTyped == true && state.verdict == null) {
                            controller.showHint()
                            true
                        } else false
                    }
                    Key.One, Key.Two, Key.Three, Key.Four,
                    Key.NumPad1, Key.NumPad2, Key.NumPad3, Key.NumPad4 -> {
                        if (state.verdict != null || question == null) return@onPreviewKeyEvent false
                        val idx = when (ev.key) {
                            Key.One, Key.NumPad1 -> 0
                            Key.Two, Key.NumPad2 -> 1
                            Key.Three, Key.NumPad3 -> 2
                            else -> 3
                        }
                        when {
                            question.kind.isChoice -> {
                                question.options.getOrNull(idx)?.let {
                                    controller.choose(it)
                                    true
                                } ?: false
                            }
                            question.kind == QuestionKind.SELF && state.revealed -> {
                                if (idx == 0) {
                                    controller.selfGrade(false)
                                    true
                                } else if (idx == 1) {
                                    controller.selfGrade(true)
                                    true
                                } else false
                            }
                            else -> false
                        }
                    }
                    else -> false
                }
            }
            .focusable()
            .padding(horizontal = 48.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { appState.exitDailySession() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Çık", tint = c.dim)
                }
                val progress = if (state.planned == 0) 0f else state.completed.toFloat() / state.planned
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = c.accent,
                    trackColor = c.raised,
                    modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.width(12.dp))
                Text("${state.completed}/${state.planned}", style = MaterialTheme.typography.labelMedium, color = c.dim)
            }

            when {
                state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.accent)
                }
                state.finished -> DesktopSessionSummary(
                    state = state,
                    remainingQueued = counts.totalQueued,
                    onContinue = { controller.start() },
                    onDone = { appState.exitDailySession() }
                )
                question != null -> {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        DesktopQuestionBody(
                            state = state,
                            question = question,
                            typed = typed,
                            onTypedChange = { typed = it },
                            textFocus = textFocus,
                            onChoose = { controller.choose(it) },
                            onSubmitTyped = { controller.submitTyped(typed) },
                            onShowHint = { controller.showHint() },
                            onReveal = { controller.reveal() },
                            onSelfGrade = { controller.selfGrade(it) },
                            onDontKnow = { controller.dontKnow() },
                            onAlreadyKnow = { controller.alreadyKnowIt() },
                            onAcceptAnyway = { controller.acceptAnyway() },
                            onNext = { controller.next() },
                            onSpeak = { appState.speaker.speak(it) }
                        )
                    }
                }
                else -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    VbButton("Tekrar dene", onClick = { controller.start() })
                }
            }
            state.error?.let {
                Text(it, color = c.bad, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DesktopQuestionBody(
    state: DailySessionUiState,
    question: Question,
    typed: String,
    onTypedChange: (String) -> Unit,
    textFocus: FocusRequester,
    onChoose: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    onShowHint: () -> Unit,
    onReveal: () -> Unit,
    onSelfGrade: (Boolean) -> Unit,
    onDontKnow: () -> Unit,
    onAlreadyKnow: () -> Unit,
    onAcceptAnyway: () -> Unit,
    onNext: () -> Unit,
    onSpeak: (String) -> Unit
) {
    val c = VocaTheme.colors
    val entry = question.entry
    val answered = state.verdict != null
    val cloze = question.cloze.takeIf { question.kind == QuestionKind.CLOZE_CHOICE || question.kind == QuestionKind.TYPE_CLOZE }
    val meaning = QuestionFactory.shortMeaning(entry.turkish)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = when (question.kind) {
                QuestionKind.MEANING_CHOICE -> if (state.isNew) "Yeni kelime · anlamı hangisi?" else "Anlamı hangisi?"
                QuestionKind.WORD_CHOICE -> "Hangi kelime?"
                QuestionKind.CLOZE_CHOICE -> "Boşluğa hangisi gelir?"
                QuestionKind.TYPE_CLOZE -> "Boşluğu doldur"
                QuestionKind.TYPE_WORD -> "İngilizcesini yaz"
                QuestionKind.SELF -> "Hatırlıyor musun?"
            },
            style = MaterialTheme.typography.labelLarge,
            color = c.accentText
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    cloze != null -> cloze.masked
                    question.kind == QuestionKind.MEANING_CHOICE || question.kind == QuestionKind.SELF -> entry.word
                    else -> meaning
                },
                style = MaterialTheme.typography.displaySmall,
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            if (question.kind == QuestionKind.MEANING_CHOICE || answered) {
                IconButton(onClick = { onSpeak(entry.word) }) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = c.dim)
                }
            }
        }
        if ((question.kind == QuestionKind.MEANING_CHOICE || answered) && entry.phonetic.isNotBlank()) {
            Text(entry.phonetic, fontFamily = IpaFontFamily, fontSize = 14.sp, color = c.dim)
        }
        if (cloze != null && meaning.isNotBlank()) {
            Text("Anlam ipucu: $meaning", style = MaterialTheme.typography.bodyMedium, color = c.dim)
        }
        if (state.hintShown && question.kind.isTyped) {
            Text(
                "İpucu: ${entry.word.take(2)}… (${entry.word.length} harf)",
                style = MaterialTheme.typography.bodyMedium,
                color = c.accentText
            )
        }
    }

    HorizontalDivider(color = c.line, thickness = 1.dp)

    when {
        question.kind.isChoice -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                question.options.forEachIndexed { idx, opt ->
                    val isCorrect = opt == question.correctOption
                    val isPicked = opt == state.answer
                    val bg = when {
                        answered && isCorrect -> c.okSoft
                        answered && isPicked && !isCorrect -> c.badSoft
                        else -> c.panel
                    }
                    val border = when {
                        answered && isCorrect -> c.ok
                        answered && isPicked && !isCorrect -> c.bad
                        else -> c.line
                    }
                    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable(enabled = !answered) { onChoose(opt) },
                        shape = shape,
                        color = bg,
                        border = BorderStroke(1.dp, border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (answered && isCorrect) c.ok else if (answered && isPicked) c.bad else c.dim,
                                modifier = Modifier.width(28.dp)
                            )
                            Text(opt, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = c.text)
                        }
                    }
                }
            }
        }
        question.kind.isTyped -> {
            val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(shape)
                    .background(c.panel)
                    .border(1.dp, if (!answered) c.line else c.line.copy(alpha = 0.5f), shape)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (typed.isEmpty()) {
                    Text("İngilizce karşılığını yaz ve Enter'a bas", style = MaterialTheme.typography.bodyMedium, color = c.dim)
                }
                BasicTextField(
                    value = typed,
                    onValueChange = onTypedChange,
                    enabled = !answered,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.text),
                    cursorBrush = SolidColor(c.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(textFocus)
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && (ev.key == Key.Enter || ev.key == Key.NumPadEnter)) {
                                if (answered) onNext() else if (typed.isNotBlank()) onSubmitTyped()
                                true
                            } else false
                        }
                )
            }
            if (!answered) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    VbButton("Kontrol et", onClick = onSubmitTyped, enabled = typed.isNotBlank())
                    if (!state.hintShown) {
                        VbTextButton("İpucu (F1)", onClick = onShowHint)
                    }
                }
            }
        }
        question.kind == QuestionKind.SELF -> {
            if (!state.revealed) {
                VbButton("Anlamı göster (Space)", onClick = onReveal, modifier = Modifier.fillMaxWidth())
            } else {
                Text(entry.turkish, style = MaterialTheme.typography.headlineSmall, color = c.accentText)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    VbButton("1 · Hatırlamadım", onClick = { onSelfGrade(false) }, primary = false, modifier = Modifier.weight(1f))
                    VbButton("2 · Hatırladım", onClick = { onSelfGrade(true) }, primary = true, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (!answered && question.kind != QuestionKind.SELF) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VbTextButton("Bilmiyorum", onClick = onDontKnow)
            if (state.isNew) {
                VbTextButton("Zaten biliyorum (+4 gün)", onClick = onAlreadyKnow)
            }
        }
    }

    if (answered) {
        val ok = state.verdict == Verdict.CORRECT
        val almost = state.verdict == Verdict.TYPO
        VbBanner(
            text = when {
                ok -> "Doğru · ${entry.word} — ${entry.turkish}"
                almost -> "Neredeyse doğru · yazım: ${entry.word}"
                else -> "Doğrusu: ${entry.word} — ${entry.turkish}"
            },
            dotColor = if (ok || almost) c.ok else c.bad
        ) {
            if (!ok && !almost && question.kind.isTyped && state.answer.isNotBlank()) {
                VbTextButton("Doğru say", onClick = onAcceptAnyway)
            }
            VbButton("Devam (Enter)", onClick = onNext)
        }
    }
}

@Composable
private fun DesktopSessionSummary(
    state: DailySessionUiState,
    remainingQueued: Int,
    onContinue: () -> Unit,
    onDone: () -> Unit
) {
    val c = VocaTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            if (state.planned == 0) "Sırada çalışılacak kelime yok" else "Tur tamamlandı",
            style = MaterialTheme.typography.headlineLarge,
            color = c.text
        )
        if (state.planned > 0) {
            Text(
                "${state.completed} kelime tamamlandı · ${state.firstTryCorrect} ilk seferde doğru · ${state.newWords} yeni",
                style = MaterialTheme.typography.bodyLarge,
                color = c.dim
            )
            if (state.struggled.isNotEmpty()) {
                HorizontalDivider(color = c.line, thickness = 1.dp)
                Text(
                    "Zorlandıkların: " + state.struggled.joinToString(", ") { it.word },
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (remainingQueued > 0) {
                VbButton("Devam et ($remainingQueued kelime)", onClick = onContinue, primary = true)
                VbTextButton("Bugün'e dön", onClick = onDone)
            } else {
                VbButton("Bugün'e dön", onClick = onDone, primary = true)
            }
        }
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/LibraryDesktopScreen.kt`
```kotlin
package com.vocabolt.desktop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.domain.WordStatus
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.status
import com.vocabolt.desktop.ui.BulkUndoAction
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbBanner
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbDialog
import com.vocabolt.desktop.ui.components.VbSearchField
import com.vocabolt.desktop.ui.components.VbStatus
import com.vocabolt.desktop.ui.components.VbTabItem
import com.vocabolt.desktop.ui.components.VbTabs
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.IpaFontFamily
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.toList

@Composable
fun LibraryDesktopScreen(appState: DesktopAppState) {
    val c = VocaTheme.colors
    val settings by appState.prefs.settings.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(FilterMode.ALL) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var editorMode by remember { mutableStateOf<EditorState?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var lastClickedId by remember { mutableStateOf<Long?>(null) }
    var selectionBannerVisible by remember { mutableStateOf(false) }
    var bulkMenuOpen by remember { mutableStateOf(false) }
    var tagDialogOpen by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }
    var deleteConfirmIds by remember { mutableStateOf<Set<Long>?>(null) }

    val searchFocus = remember { FocusRequester() }
    val statusCountsFlow = remember { appState.repository.observeStatusCounts() }
    val statusCounts by statusCountsFlow.collectAsState(initial = WordStatusCounts())
    val allWordIdsFlow = remember { appState.repository.observeAllWordIds() }
    val allWordIds by allWordIdsFlow.collectAsState(initial = emptySet())

    LaunchedEffect(appState.libraryFocusRequest) {
        if (appState.libraryFocusRequest > 0) {
            runCatching { searchFocus.requestFocus() }
        }
    }
    LaunchedEffect(appState.librarySelectionModeRequest) {
        if (appState.librarySelectionModeRequest) {
            selectionBannerVisible = true
            appState.librarySelectionModeRequest = false
        }
    }

    val visibleFilters = remember(statusCounts.paused) {
        buildList {
            add(FilterMode.ALL)
            add(FilterMode.QUEUED)
            add(FilterMode.LEARNING)
            add(FilterMode.LEARNED)
            if (statusCounts.paused > 0 || filter == FilterMode.PAUSED) {
                add(FilterMode.PAUSED)
            }
        }
    }
    LaunchedEffect(visibleFilters) {
        if (filter !in visibleFilters) filter = FilterMode.ALL
    }

    val wordsFlow = remember(query, filter, selectedTag, settings.sortMode) {
        appState.repository.observeWords(query, filter, selectedTag, settings.sortMode)
    }
    val words by wordsFlow.collectAsState(initial = emptyList())
    val selectedWord = words.firstOrNull { it.id == appState.selectedLibraryWordId } ?: words.firstOrNull()
    val now = remember(words, statusCounts) { System.currentTimeMillis() }

    LaunchedEffect(allWordIds, statusCounts.total) {
        if (allWordIds.isEmpty() && statusCounts.total > 0) return@LaunchedEffect
        if (selectedIds.any { it !in allWordIds }) {
            selectedIds = selectedIds.intersect(allWordIds)
        }
    }

    fun applyRequeue(ids: Set<Long>) {
        if (ids.isEmpty()) return
        appState.launchAction("Kelimeler sıraya alınamadı.") {
            val prev = appState.repository.requeueWords(ids)
            if (prev.isNotEmpty()) {
                appState.showPendingUndo(BulkUndoAction.ReviewStates("${prev.size} kelime sıraya alındı", prev))
            }
            selectedIds = emptySet()
            selectionBannerVisible = false
        }
    }

    fun applyLearned(ids: Set<Long>) {
        if (ids.isEmpty()) return
        appState.launchAction("Kelimeler güncellenemedi.") {
            val prev = appState.repository.markWordsLearned(ids)
            if (prev.isNotEmpty()) {
                appState.showPendingUndo(BulkUndoAction.ReviewStates("${prev.size} kelime öğrenildi sayıldı", prev))
            }
            selectedIds = emptySet()
            selectionBannerVisible = false
        }
    }

    fun applyPause(ids: Set<Long>) {
        if (ids.isEmpty()) return
        appState.launchAction("Kelimeler güncellenemedi.") {
            val prev = appState.repository.pauseWords(ids)
            if (prev.isNotEmpty()) {
                appState.showPendingUndo(BulkUndoAction.ReviewStates("${prev.size} kelime tekrardan çıkarıldı", prev))
            }
            selectedIds = emptySet()
            selectionBannerVisible = false
        }
    }

    fun applyDelete(ids: Set<Long>) {
        if (ids.isEmpty()) return
        appState.launchAction("Kelimeler silinemedi.") {
            val deleted = appState.repository.deleteWords(ids)
            if (deleted.isNotEmpty()) {
                appState.showPendingUndo(BulkUndoAction.Deleted("${deleted.size} kelime silindi", deleted))
            }
            if (appState.selectedLibraryWordId in ids) appState.selectedLibraryWordId = null
            selectedIds = emptySet()
            selectionBannerVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    ev.isCtrlPressed && ev.key == Key.A && editorMode == null && words.isNotEmpty() -> {
                        selectedIds = selectedIds + words.map { it.id }
                        selectionBannerVisible = true
                        true
                    }
                    ev.key == Key.Escape && (selectedIds.isNotEmpty() || selectionBannerVisible) -> {
                        selectedIds = emptySet()
                        selectionBannerVisible = false
                        true
                    }
                    ev.key == Key.Escape && query.isNotEmpty() -> {
                        query = ""
                        true
                    }
                    else -> false
                }
            }
            .focusable()
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Sol panel: arama, sekmeler, liste
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
                    .padding(start = 32.dp, end = 24.dp, top = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VbSearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "Kelime, anlam veya not ara (Ctrl+F)",
                        focusRequester = searchFocus,
                        modifier = Modifier.weight(1f)
                    )
                    VbButton(
                        text = "+ Ekle",
                        primary = false,
                        onClick = { editorMode = EditorState.empty() }
                    )
                }

                if (selectionBannerVisible && selectedIds.isEmpty()) {
                    VbBanner("Çalışmak istediğin kelimeleri işaretle (Ctrl+A tümü, Shift aralık)") {
                        VbTextButton("Kapat", onClick = { selectionBannerVisible = false })
                    }
                }

                val tabItems = visibleFilters.map { mode ->
                    val count = when (mode) {
                        FilterMode.ALL -> statusCounts.total
                        FilterMode.QUEUED -> statusCounts.queued
                        FilterMode.LEARNING -> statusCounts.learning
                        FilterMode.LEARNED -> statusCounts.learned
                        FilterMode.PAUSED -> statusCounts.paused
                    }
                    VbTabItem(mode.label, count)
                }
                VbTabs(
                    items = tabItems,
                    selectedIndex = visibleFilters.indexOf(filter).coerceAtLeast(0),
                    onSelect = { filter = visibleFilters[it] }
                )

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "${words.size} gösteriliyor",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedTag != null) {
                        VbTextButton("Etiket: $selectedTag ×", onClick = { selectedTag = null }, accent = true)
                    }
                    Box {
                        VbTextButton("Sırala: ${settings.sortMode.label}", onClick = { sortMenuOpen = true })
                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                            SortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.label) },
                                    onClick = {
                                        appState.prefs.setSortMode(mode)
                                        sortMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }

                appState.pendingUndo?.let { undo ->
                    VbBanner(text = undo.label, dotColor = c.accent) {
                        VbTextButton("Geri al", onClick = { appState.performUndo() }, accent = true)
                    }
                }

                if (words.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            if (query.isBlank()) "Bu görünümde kelime yok." else "Aramana uygun kelime bulunamadı.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.dim
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        itemsIndexed(words, key = { _, w -> w.id }) { idx, entry ->
                            val isChecked = entry.id in selectedIds
                            val isActive = selectedWord?.id == entry.id && editorMode == null
                            LibraryWordRow(
                                entry = entry,
                                status = entry.status(now),
                                checked = isChecked,
                                active = isActive,
                                onToggleCheck = {
                                    selectedIds = if (isChecked) selectedIds - entry.id else selectedIds + entry.id
                                    lastClickedId = entry.id
                                },
                                onRowClick = { ctrl, shift ->
                                    when {
                                        shift && lastClickedId != null -> {
                                            val anchorIdx = words.indexOfFirst { it.id == lastClickedId }
                                            if (anchorIdx >= 0) {
                                                val start = minOf(anchorIdx, idx)
                                                val end = maxOf(anchorIdx, idx)
                                                val rangeIds = words.subList(start, end + 1).map { it.id }.toSet()
                                                selectedIds = selectedIds + rangeIds
                                            } else {
                                                selectedIds = selectedIds + entry.id
                                                lastClickedId = entry.id
                                            }
                                        }
                                        ctrl -> {
                                            selectedIds = if (isChecked) selectedIds - entry.id else selectedIds + entry.id
                                            lastClickedId = entry.id
                                        }
                                        else -> {
                                            editorMode = null
                                            appState.selectedLibraryWordId = entry.id
                                            lastClickedId = entry.id
                                        }
                                    }
                                }
                            )
                            HorizontalDivider(color = c.line.copy(alpha = 0.55f), thickness = 1.dp)
                        }
                        if (selectedIds.isNotEmpty()) {
                            item { Spacer(Modifier.height(76.dp)) }
                        }
                    }
                }
            }

            VerticalDivider(color = c.line, thickness = 1.dp)

            // Sağ panel: kelime detayı veya ekle/düzenle formu
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .padding(horizontal = 32.dp, vertical = 20.dp)
            ) {
                val activeEditor = editorMode
                when {
                    activeEditor != null -> WordEditorPane(
                        state = activeEditor,
                        onChange = { editorMode = it },
                        onFillMissing = {
                            appState.launchAction("Alanlar doldurulamadı.") {
                                runCatching {
                                    val filled = appState.pipeline.fillMissingFields(activeEditor.toWordEntry())
                                    editorMode = EditorState.fromEntry(filled, activeEditor.editingId)
                                    appState.showToast("Boş alanlar dolduruldu.")
                                }.onFailure { err ->
                                    if (err is CancellationException) throw err
                                    appState.showToast(err.message ?: "Alanlar doldurulamadı.")
                                }
                            }
                        },
                        onSave = {
                            val entry = activeEditor.toWordEntry()
                            if (entry.word.isBlank() || entry.turkish.isBlank()) {
                                appState.showToast("Kelime ve Türkçe anlam gerekli.")
                            } else {
                                appState.launchAction("Kelime kaydedilemedi.") {
                                    val ok = if (activeEditor.editingId != null) {
                                        appState.repository.updateWordContent(entry)
                                    } else {
                                        appState.repository.insertManualIfAbsent(entry)
                                    }
                                    if (ok) {
                                        editorMode = null
                                        appState.showToast("Kelime kaydedildi.")
                                    } else {
                                        appState.showToast("Bu kelime zaten defterde mevcut.")
                                    }
                                }
                            }
                        },
                        onCancel = { editorMode = null }
                    )
                    selectedWord != null -> WordDetailPane(
                        entry = selectedWord,
                        status = selectedWord.status(now),
                        onSpeak = { appState.speaker.speak(selectedWord.word) },
                        onRequeue = { applyRequeue(setOf(selectedWord.id)) },
                        onMarkLearned = { applyLearned(setOf(selectedWord.id)) },
                        onPause = { applyPause(setOf(selectedWord.id)) },
                        onEdit = { editorMode = EditorState.fromEntry(selectedWord, selectedWord.id) },
                        onRefreshOnline = {
                            appState.launchAction("Kelime güncellenemedi.") {
                                appState.showToast("\"${selectedWord.word}\" güncelleniyor…")
                                val events = appState.pipeline.lookupAndEnrich(
                                    rawText = selectedWord.word,
                                    forceRefresh = true,
                                    autoSave = true,
                                    contextSentence = selectedWord.contextSentence,
                                    refreshWordId = selectedWord.id
                                ).toList()
                                val last = events.filterIsInstance<LookupEvent.Ready>().lastOrNull()
                                appState.showToast(last?.enrichmentNote ?: "Kelime güncellendi.")
                            }
                        },
                        onDelete = { applyDelete(setOf(selectedWord.id)) }
                    )
                    else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Ayrıntısını görmek için listeden bir kelime seç.", color = c.dim)
                    }
                }
            }
        }

        // Yüzen toplu işlem çubuğu
        if (selectedIds.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp),
                shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp),
                color = c.panel,
                border = BorderStroke(1.dp, c.line),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val visibleSelectedCount = words.count { it.id in selectedIds }
                    val bulkLabel = if (visibleSelectedCount == selectedIds.size) {
                        "${selectedIds.size} kelime seçildi"
                    } else {
                        "${selectedIds.size} kelime seçildi, ${formatTrPossessiveCount(visibleSelectedCount)} bu listede"
                    }
                    Text(
                        bulkLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = c.text,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    VbButton("Öğrendim", primary = false, onClick = { applyLearned(selectedIds) })
                    VbButton("Sıraya al", primary = false, onClick = { applyRequeue(selectedIds) })
                    VbButton("Şimdi çalış", primary = true, onClick = {
                        val ids = selectedIds
                        selectedIds = emptySet()
                        selectionBannerVisible = false
                        appState.startSelectedSession(ids)
                    })
                    Box {
                        IconButton(onClick = { bulkMenuOpen = true }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Diğer işlemler", tint = c.text)
                        }
                        DropdownMenu(expanded = bulkMenuOpen, onDismissRequest = { bulkMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Etiket ekle") },
                                onClick = {
                                    bulkMenuOpen = false
                                    tagInput = ""
                                    tagDialogOpen = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Tekrarda sorma") },
                                onClick = {
                                    bulkMenuOpen = false
                                    applyPause(selectedIds)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Sil", color = c.bad) },
                                onClick = {
                                    bulkMenuOpen = false
                                    deleteConfirmIds = selectedIds
                                }
                            )
                        }
                    }
                    VbTextButton("Temizle", onClick = {
                        selectedIds = emptySet()
                        selectionBannerVisible = false
                    })
                }
            }
        }
    }

    if (tagDialogOpen) {
        VbDialog(
            title = "Etiket ekle (${selectedIds.size} kelime)",
            onDismiss = { tagDialogOpen = false },
            confirmText = "Ekle",
            onConfirm = {
                val clean = tagInput.trim()
                val ids = selectedIds
                tagDialogOpen = false
                if (clean.isNotEmpty() && ids.isNotEmpty()) {
                    appState.launchAction("Etiket eklenemedi.") {
                        val prev = appState.repository.addTagToWords(ids, clean)
                        if (prev.isNotEmpty()) {
                            appState.showPendingUndo(BulkUndoAction.Tags("${prev.size} kelimeye '$clean' eklendi", prev))
                        }
                        selectedIds = emptySet()
                        selectionBannerVisible = false
                    }
                }
            }
        ) {
            OutlinedTextField(
                value = tagInput,
                onValueChange = { tagInput = it },
                label = { Text("Etiket") },
                singleLine = true,
                shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = c.line,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    deleteConfirmIds?.let { ids ->
        VbDialog(
            title = "${ids.size} kelime silinsin mi?",
            onDismiss = { deleteConfirmIds = null },
            confirmText = "Sil",
            destructive = true,
            onConfirm = {
                deleteConfirmIds = null
                applyDelete(ids)
            }
        ) {
            Text(
                "Silme işlemi sonrasında Geri al ile geri yükleyebilirsin.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.dim
            )
        }
    }
}

private fun formatTrPossessiveCount(n: Int): String {
    val suffix = when {
        n == 0 -> "'ı"
        n % 10 == 1 || n % 10 == 5 || n % 10 == 8 -> "'i"
        n % 10 == 2 || n % 10 == 7 -> "'si"
        n % 10 == 3 || n % 10 == 4 -> "'ü"
        n % 10 == 6 -> "'sı"
        n % 10 == 9 -> "'u"
        n % 100 == 10 || n % 100 == 30 -> "'u"
        n % 100 == 20 || n % 100 == 50 -> "'si"
        n % 100 == 40 || n % 100 == 60 || n % 100 == 90 -> "'ı"
        n % 100 == 0 && n > 0 -> "'ü"
        else -> "'i"
    }
    return "$n$suffix"
}

@Composable
private fun LibraryWordRow(
    entry: WordEntry,
    status: WordStatus,
    checked: Boolean,
    active: Boolean,
    onToggleCheck: () -> Unit,
    onRowClick: (ctrl: Boolean, shift: Boolean) -> Unit
) {
    val c = VocaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val currentOnRowClick by rememberUpdatedState(onRowClick)

    val bg = when {
        checked -> c.raised.copy(alpha = 0.72f)
        active -> c.panel
        hovered -> c.panel.copy(alpha = 0.55f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .hoverable(interaction)
            .pointerInput(entry.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press &&
                            event.buttons.isPrimaryPressed &&
                            event.changes.none { it.isConsumed }
                        ) {
                            currentOnRowClick(
                                event.keyboardModifiers.isCtrlPressed,
                                event.keyboardModifiers.isShiftPressed
                            )
                        }
                    }
                }
            }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggleCheck() },
            colors = CheckboxDefaults.colors(
                checkedColor = c.accent,
                checkmarkColor = c.onAccent,
                uncheckedColor = c.dim.copy(alpha = 0.6f)
            ),
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = entry.word,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.turkish,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = c.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        VbStatus(status = status)
    }
}

@Composable
private fun WordDetailPane(
    entry: WordEntry,
    status: WordStatus,
    onSpeak: () -> Unit,
    onRequeue: () -> Unit,
    onMarkLearned: () -> Unit,
    onPause: () -> Unit,
    onEdit: () -> Unit,
    onRefreshOnline: () -> Unit,
    onDelete: () -> Unit
) {
    val c = VocaTheme.colors
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VbStatus(status = status)
                Text(entry.word, style = MaterialTheme.typography.displaySmall, color = c.text)
                if (entry.phonetic.isNotBlank()) {
                    Text(entry.phonetic, fontFamily = IpaFontFamily, fontSize = 14.sp, color = c.dim)
                }
                val meta = listOfNotNull(
                    entry.partOfSpeech.takeIf { it.isNotBlank() },
                    entry.level.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = c.dim)
                }
            }
            IconButton(onClick = onSpeak) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = c.dim)
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "Diğer", tint = c.dim)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(if (status == WordStatus.PAUSED) "Sıraya al" else "Tekrarda sorma") },
                        onClick = {
                            menuOpen = false
                            if (status == WordStatus.PAUSED) onRequeue() else onPause()
                        }
                    )
                    DropdownMenuItem(text = { Text("Düzenle") }, onClick = { menuOpen = false; onEdit() })
                    DropdownMenuItem(text = { Text("Çevrimiçi yenile") }, onClick = { menuOpen = false; onRefreshOnline() })
                    DropdownMenuItem(text = { Text("Sil", color = c.bad) }, onClick = { menuOpen = false; onDelete() })
                }
            }
        }

        HorizontalDivider(color = c.line, thickness = 1.dp)

        Text(entry.turkish, style = MaterialTheme.typography.titleLarge, color = c.text)

        val examples = WordFormat.examples(entry)
        if (examples.isNotEmpty()) {
            HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                examples.forEach { ex ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(ex.en, style = MaterialTheme.typography.bodyLarge, color = c.text)
                        if (ex.tr.isNotBlank()) {
                            Text(ex.tr, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = c.dim)
                        }
                    }
                }
            }
        }

        if (entry.contextSentence.isNotBlank()) {
            HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Karşılaştığın cümle", style = MaterialTheme.typography.labelMedium, color = c.dim)
                Text(entry.contextSentence, style = MaterialTheme.typography.bodyMedium, color = c.text)
            }
        }

        if (entry.synonyms.isNotBlank() || entry.antonyms.isNotBlank() || entry.note.isNotBlank() || entry.tags.isNotBlank()) {
            HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (entry.synonyms.isNotBlank()) Text("Eş anlamlılar: ${entry.synonyms}", style = MaterialTheme.typography.bodyMedium, color = c.dim)
                if (entry.antonyms.isNotBlank()) Text("Zıt anlamlılar: ${entry.antonyms}", style = MaterialTheme.typography.bodyMedium, color = c.dim)
                if (entry.note.isNotBlank()) Text("Not: ${entry.note}", style = MaterialTheme.typography.bodyMedium, color = c.text)
                if (entry.tags.isNotBlank()) Text("Etiketler: ${entry.tags}", style = MaterialTheme.typography.bodySmall, color = c.dim)
            }
        }

        HorizontalDivider(color = c.line, thickness = 1.dp)

        // Birincil eylemler: Sıraya al (veya "Sırada") + Öğrendim; Tekrarda sorma ⋯ menüsünde
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (status != WordStatus.QUEUED) {
                VbButton("Sıraya al", primary = false, onClick = onRequeue)
            } else {
                Text("Sırada", style = MaterialTheme.typography.labelLarge, color = c.dim, modifier = Modifier.padding(horizontal = 4.dp))
            }
            if (status != WordStatus.LEARNED) {
                VbButton("Öğrendim", primary = false, onClick = onMarkLearned)
            }
        }

        Text(
            "${Srs.dueLabel(entry)} · ${entry.correctCount} doğru / ${entry.wrongCount} yanlış · ${entry.lookupCount} bakılma",
            style = MaterialTheme.typography.bodySmall,
            color = c.dim
        )
    }
}

private data class EditorState(
    val editingId: Long?,
    val word: String,
    val turkish: String,
    val phonetic: String,
    val pos: String,
    val level: String,
    val exampleEn: String,
    val exampleTr: String,
    val synonyms: String,
    val antonyms: String,
    val tags: String,
    val note: String
) {
    fun toWordEntry(): WordEntry = WordEntry(
        id = editingId ?: 0L,
        word = word,
        turkish = turkish,
        phonetic = phonetic,
        partOfSpeech = pos,
        level = level,
        exampleEn = exampleEn,
        exampleTr = exampleTr,
        synonyms = synonyms,
        antonyms = antonyms,
        tags = tags,
        note = note
    )

    companion object {
        fun empty() = EditorState(null, "", "", "", "", "", "", "", "", "", "", "")

        fun fromEntry(e: WordEntry, id: Long?) = EditorState(
            editingId = id,
            word = e.word,
            turkish = e.turkish,
            phonetic = e.phonetic,
            pos = e.partOfSpeech,
            level = e.level,
            exampleEn = e.exampleEn,
            exampleTr = e.exampleTr,
            synonyms = e.synonyms,
            antonyms = e.antonyms,
            tags = e.tags,
            note = e.note
        )
    }
}

@Composable
private fun WordEditorPane(
    state: EditorState,
    onChange: (EditorState) -> Unit,
    onFillMissing: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val c = VocaTheme.colors
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.accent,
        unfocusedBorderColor = c.line,
        focusedTextColor = c.text,
        unfocusedTextColor = c.text,
        cursorColor = c.accent
    )
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (state.editingId == null) "Yeni kelime" else "Düzenle",
                style = MaterialTheme.typography.headlineSmall,
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            VbButton("Boş alanları doldur", primary = false, onClick = onFillMissing)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.word, { onChange(state.copy(word = it)) }, label = { Text("İngilizce") }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.weight(1f))
            OutlinedTextField(state.level, { onChange(state.copy(level = it)) }, label = { Text("Seviye") }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.width(100.dp))
        }
        OutlinedTextField(state.turkish, { onChange(state.copy(turkish = it)) }, label = { Text("Türkçe anlam") }, shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.phonetic, { onChange(state.copy(phonetic = it)) }, label = { Text("Telaffuz (IPA)") }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.weight(1f))
            OutlinedTextField(state.pos, { onChange(state.copy(pos = it)) }, label = { Text("Tür") }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(state.exampleEn, { onChange(state.copy(exampleEn = it)) }, label = { Text("İngilizce örnek") }, shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.exampleTr, { onChange(state.copy(exampleTr = it)) }, label = { Text("Türkçe örnek") }, shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.synonyms, { onChange(state.copy(synonyms = it)) }, label = { Text("Eş anlamlılar") }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.weight(1f))
            OutlinedTextField(state.antonyms, { onChange(state.copy(antonyms = it)) }, label = { Text("Zıt anlamlılar") }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(state.tags, { onChange(state.copy(tags = it)) }, label = { Text("Etiketler (virgülle)") }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.note, { onChange(state.copy(note = it)) }, label = { Text("Not") }, shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            VbButton("Kaydet", primary = true, onClick = onSave)
            VbButton("Vazgeç", primary = false, onClick = onCancel)
        }
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/StatsDesktopScreen.kt`
```kotlin
package com.vocabolt.desktop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatsDesktopScreen(appState: DesktopAppState) {
    val c = VocaTheme.colors
    val settings by appState.prefs.settings.collectAsState()
    val statsFlow = remember(settings.dailyGoal) { appState.repository.observeDashboardStats(settings.dailyGoal) }
    val statusFlow = remember { appState.repository.observeStatusCounts() }
    val stats by statsFlow.collectAsState(initial = DashboardStats(dailyGoal = settings.dailyGoal))
    val statusCounts by statusFlow.collectAsState(initial = WordStatusCounts())

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp), contentAlignment = Alignment.TopStart) {
        Column(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Text("İstatistik", style = MaterialTheme.typography.headlineLarge, color = c.text)

            // Üst özet şeridi (çerçevesiz, alt hairline)
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    StatColumn("${stats.streak}", "gün seri", Modifier.weight(1f))
                    StatColumn("${stats.totalReviews}", "toplam tekrar", Modifier.weight(1f))
                    StatColumn("%${stats.accuracyPct}", "doğruluk", Modifier.weight(1f))
                    StatColumn("${statusCounts.learned}/${statusCounts.total}", "öğrenildi", Modifier.weight(1f))
                }
                HorizontalDivider(color = c.line, thickness = 1.dp)
            }

            // Son 7 gün
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Son 7 gün", style = MaterialTheme.typography.titleMedium, color = c.text)
                val today = LocalDate.now()
                val maxCount = (stats.last7Days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                val trLocale = Locale.forLanguageTag("tr-TR")
                Row(
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    stats.last7Days.forEach { day ->
                        val isToday = day.date == today
                        val frac = if (day.count == 0) 0f else (day.count.toFloat() / maxCount).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                "${day.count}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isToday) c.accentText else c.dim
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(if (day.count == 0) 6.dp else (14 + 92 * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(if (isToday) c.accent else c.raised)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, trLocale),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isToday) c.text else c.dim
                            )
                        }
                    }
                }
                HorizontalDivider(color = c.line, thickness = 1.dp)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                RankColumn(
                    title = "Zorlanılan kelimeler",
                    entries = stats.hardest,
                    badge = { "${it.wrongCount} yanlış" },
                    onPick = { appState.openWordInLibrary(it.id) },
                    modifier = Modifier.weight(1f)
                )
                RankColumn(
                    title = "En çok bakılanlar",
                    entries = stats.mostLooked,
                    badge = { "${it.lookupCount}×" },
                    onPick = { appState.openWordInLibrary(it.id) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StatColumn(value: String, label: String, modifier: Modifier = Modifier) {
    val c = VocaTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = c.text)
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.dim)
    }
}

@Composable
private fun RankColumn(
    title: String,
    entries: List<WordEntry>,
    badge: (WordEntry) -> String,
    onPick: (WordEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
        if (entries.isEmpty()) {
            Text("Henüz veri yok.", style = MaterialTheme.typography.bodySmall, color = c.dim)
        } else {
            entries.forEachIndexed { idx, w ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(w) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(w.word, fontWeight = FontWeight.SemiBold, color = c.text)
                        Text(w.turkish, style = MaterialTheme.typography.bodySmall, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(badge(w), style = MaterialTheme.typography.labelMedium, color = c.accentText)
                }
                if (idx < entries.lastIndex) {
                    HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
                }
            }
        }
    }
}
```

## `desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/SettingsDesktopScreen.kt`
```kotlin
package com.vocabolt.desktop.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.snapword.app.data.local.DictMeta
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.ModelCatalog
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.ThemeMode
import com.vocabolt.desktop.platform.HotkeySpec
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbChoicePill
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDesktopScreen(appState: DesktopAppState) {
    val c = VocaTheme.colors
    val settings by appState.prefs.settings.collectAsState()
    val hotkeyState by appState.hotkeyManager.state.collectAsState()
    val captureDiag by appState.selectionCapturer.lastDiagnostic.collectAsState()
    val scope = rememberCoroutineScope()

    var apiKeyInput by remember { mutableStateOf("") }
    var testResult by remember { mutableStateOf<String?>(null) }
    var recordingHotkey by remember { mutableStateOf(false) }
    var hotkeyWarning by remember { mutableStateOf<String?>(null) }
    var dictMeta by remember { mutableStateOf<DictMeta?>(null) }
    var crashText by remember { mutableStateOf(appState.crashLog.read()) }

    LaunchedEffect(Unit) {
        dictMeta = appState.dictionary.getMeta()
    }

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp), contentAlignment = Alignment.TopStart) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text("Ayarlar", style = MaterialTheme.typography.headlineLarge, color = c.text)

            SettingsSection("Kısayol ve çeviri") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Global kısayol: ${settings.hotkeySpec}", style = MaterialTheme.typography.titleMedium, color = c.text)
                        Text(
                            if (hotkeyState.registered) "Etkin ve hazır" else hotkeyState.errorMessage ?: "Kaydedilmedi",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hotkeyState.registered) c.ok else c.accentText
                        )
                        captureDiag?.let { diag ->
                            Text("Son deneme: $diag", style = MaterialTheme.typography.bodySmall, color = c.dim)
                        }
                    }
                    VbButton(
                        text = if (recordingHotkey) "Tuşlara bas…" else "Kısayol değiştir",
                        primary = recordingHotkey,
                        onClick = { recordingHotkey = !recordingHotkey },
                        modifier = Modifier.onPreviewKeyEvent { ev ->
                            if (recordingHotkey && ev.type == KeyEventType.KeyDown) {
                                val spec = HotkeySpec.fromAwtKeyCode(
                                    awtCode = ev.key.nativeKeyCode,
                                    ctrl = ev.isCtrlPressed,
                                    shift = ev.isShiftPressed,
                                    alt = ev.isAltPressed,
                                    win = ev.isMetaPressed
                                )
                                if (spec != null) {
                                    recordingHotkey = false
                                    hotkeyWarning = appState.applyHotkey(spec)
                                    true
                                } else false
                            } else false
                        }
                    )
                }
                hotkeyWarning?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.bad) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HotkeySpec.PRESETS.forEach { preset ->
                        VbChoicePill(
                            text = preset,
                            selected = settings.hotkeySpec == preset,
                            onClick = {
                                HotkeySpec.parse(preset)?.let { hotkeyWarning = appState.applyHotkey(it) }
                            }
                        )
                    }
                }
                ToggleRow("Otomatik kaydet", "Çevirdiğin kelimeler doğrudan sıraya eklenir (sık işlev sözcükleri hariç)", settings.autoSave, appState.prefs::setAutoSave)
                ToggleRow("Çevrimiçi zenginleştirme", "Örnek cümle ve Gemini AI ile detayları tamamla", settings.onlineEnrichment, appState.prefs::setOnlineEnrichment)
                ToggleRow("Otomatik seslendirme", "Kelime açıldığında İngilizce telaffuzu çal", settings.autoSpeak, appState.prefs::setAutoSpeak)
                Text("Konuşma hızı: ${"%.1f".format(settings.speechRate)}×", style = MaterialTheme.typography.labelMedium, color = c.dim)
                Slider(
                    value = settings.speechRate,
                    onValueChange = appState.prefs::setSpeechRate,
                    valueRange = 0.6f..1.4f,
                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.raised)
                )
            }

            SettingsSection("Günlük oturum") {
                Text("Oturumdaki kelime sayısı", style = MaterialTheme.typography.labelMedium, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(8, 12, 20, 30).forEach { n ->
                        VbChoicePill("$n", selected = settings.sessionSize == n, onClick = { appState.prefs.setSessionSize(n) })
                    }
                }
                Text("Günlük yeni kelime sınırı", style = MaterialTheme.typography.labelMedium, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 5, 10, 20).forEach { n ->
                        VbChoicePill(
                            text = if (n == 0) "Sınırsız" else "$n",
                            selected = settings.dailyNewLimit == n,
                            onClick = { appState.prefs.setDailyNewLimit(n) }
                        )
                    }
                }
                ToggleRow("Yazma soruları", "Kapalıyken tüm sorular seçmeli olur", settings.typingQuestions, appState.prefs::setTypingQuestions)
                Text("Günlük hedef: ${settings.dailyGoal} tekrar", style = MaterialTheme.typography.labelMedium, color = c.dim)
                Slider(
                    value = settings.dailyGoal.toFloat(),
                    onValueChange = { appState.prefs.setDailyGoal(it.toInt()) },
                    valueRange = 5f..50f,
                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.raised)
                )
            }

            SettingsSection("Gemini AI (isteğe bağlı)") {
                Text(
                    when {
                        settings.apiKeyError -> "Anahtar çözülemedi; yeniden gir."
                        settings.apiKeyMemoryOnly -> "Test/Linux ortamı: anahtar yalnızca bellekte tutulur."
                        settings.hasApiKey -> "Anahtar Windows DPAPI ile şifrelenerek saklanıyor."
                        else -> "Ücretsiz Gemini API anahtarı eklersen bağlama duyarlı anlam ve örnekler üretilir."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (settings.apiKeyError) c.bad else c.dim
                )
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Gemini API anahtarı") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text,
                        cursorColor = c.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    VbButton(
                        text = "Kaydet",
                        enabled = apiKeyInput.isNotBlank(),
                        onClick = {
                            val saved = appState.prefs.setApiKey(apiKeyInput)
                            apiKeyInput = ""
                            testResult = if (saved) "Şifreli olarak kaydedildi." else "Yalnızca bu oturum için belleğe alındı."
                            appState.launchAction("Bekleyen kelimeler yeniden kuyruğa alınamadı.") {
                                appState.repository.requeueFailed()
                                appState.enrichScheduler.clearRateLimitCooldown()
                                appState.enrichScheduler.triggerSweep(includeRecent = true)
                            }
                        }
                    )
                    VbButton(
                        text = "Bağlantıyı test et",
                        primary = false,
                        enabled = settings.hasApiKey,
                        onClick = {
                            val key = appState.prefs.getApiKey()
                            scope.launch {
                                testResult = "Test ediliyor…"
                                runCatching {
                                    GeminiTranslator.testConnection(key, appState.prefs.getModel())
                                }.onSuccess {
                                    testResult = "Bağlantı başarılı: $it"
                                }.onFailure {
                                    if (it is CancellationException) throw it
                                    testResult = it.message ?: "Bağlantı başarısız."
                                }
                            }
                        }
                    )
                    if (settings.hasApiKey) {
                        VbTextButton("Sil", destructive = true, onClick = {
                            appState.prefs.setApiKey("")
                            testResult = "API anahtarı silindi."
                        })
                    }
                }
                testResult?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.dim) }
                Text("Model", style = MaterialTheme.typography.labelMedium, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModelCatalog.SUGGESTED_MODELS.forEach { model ->
                        VbChoicePill(
                            text = model,
                            selected = settings.model == model,
                            onClick = {
                                appState.prefs.setModel(model)
                                appState.launchAction("Bekleyen kelimeler yeniden kuyruğa alınamadı.") {
                                    appState.repository.requeueFailed()
                                    appState.enrichScheduler.clearRateLimitCooldown()
                                    appState.enrichScheduler.triggerSweep(includeRecent = true)
                                }
                            }
                        )
                    }
                }
            }

            SettingsSection("Aktarma ve yedekleme") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbButton("JSON dışa aktar", primary = true, onClick = {
                        chooseSaveFile("vocabolt_backup.json", "json", "JSON Yedek (*.json)")?.let { file ->
                            appState.launchAction("Dosya yazılamadı.") {
                                val count = appState.backupService.exportJsonToFile(file)
                                appState.showToast("$count kelime JSON olarak dışa aktarıldı.")
                            }
                        }
                    })
                    VbButton("JSON içe aktar", primary = false, onClick = {
                        chooseOpenFile("json", "JSON Yedek (*.json)")?.let { file ->
                            appState.launchAction("Yedek okunamadı.") {
                                runCatching { appState.backupService.importBackupFromFile(file) }
                                    .onSuccess { (stats, safety) ->
                                        val note = if (safety != null) " (güvenlik yedeği alındı)" else ""
                                        appState.showToast("${stats.added} yeni, ${stats.updated} güncellenen kelime, ${stats.reviewsAdded} tekrar$note.")
                                    }
                                    .onFailure {
                                        if (it is CancellationException) throw it
                                        appState.showToast(it.message ?: "Yedek okunamadı.")
                                    }
                            }
                        }
                    })
                    VbButton("Anki TSV", primary = false, onClick = {
                        chooseSaveFile("vocabolt_anki.tsv", "tsv", "Anki TSV (*.tsv)")?.let { file ->
                            appState.launchAction("Dosya yazılamadı.") {
                                val count = appState.backupService.exportAnkiToFile(file)
                                appState.showToast("$count kelime Anki TSV olarak kaydedildi.")
                            }
                        }
                    })
                    VbButton("CSV", primary = false, onClick = {
                        chooseSaveFile("vocabolt_export.csv", "csv", "CSV (*.csv)")?.let { file ->
                            appState.launchAction("Dosya yazılamadı.") {
                                val count = appState.backupService.exportCsvToFile(file)
                                appState.showToast("$count kelime CSV olarak kaydedildi.")
                            }
                        }
                    })
                }
                Text(
                    when {
                        settings.backupFolder.isBlank() -> "Haftalık otomatik yedek kapalı (son 4 kopya saklanır)."
                        settings.lastBackupAt == 0L -> "Otomatik yedek açık: ${settings.backupFolder}"
                        else -> "Son otomatik yedek: ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(settings.lastBackupAt))}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
                if (settings.backupError.isNotBlank()) {
                    Text(settings.backupError, style = MaterialTheme.typography.bodySmall, color = c.bad)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    VbButton(
                        text = if (settings.backupFolder.isBlank()) "Otomatik yedek klasörü seç" else "Klasörü değiştir",
                        primary = false,
                        onClick = {
                            chooseFolder()?.let { dir ->
                                appState.prefs.setBackupFolder(dir.absolutePath)
                                appState.launchAction("Yedek alınamadı.") {
                                    if (appState.backupService.runAutoBackupNow()) {
                                        appState.showToast("Otomatik yedek açıldı ve ilk kopya alındı.")
                                    }
                                }
                            }
                        }
                    )
                    if (settings.backupFolder.isNotBlank()) {
                        VbTextButton("Şimdi yedekle", onClick = {
                            appState.launchAction("Yedek alınamadı.") {
                                val ok = appState.backupService.runAutoBackupNow()
                                appState.showToast(if (ok) "Otomatik yedek alındı." else "Yedek alınamadı.")
                            }
                        })
                        VbTextButton("Kapat", destructive = true, onClick = { appState.prefs.setBackupFolder("") })
                    }
                }
            }

            SettingsSection("Sistem ve görünüm") {
                ToggleRow("Windows ile başlat", "Oturum açınca tepside sessizce hazır bekler", settings.launchOnStartup, appState::setLaunchOnStartup)
                Text("Tema", style = MaterialTheme.typography.labelMedium, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        VbChoicePill(mode.label, selected = settings.themeMode == mode, onClick = { appState.prefs.setThemeMode(mode) })
                    }
                }
                dictMeta?.let { meta ->
                    Text(
                        if (meta.error != null) "Sözlük hatası: ${meta.error}"
                        else "Çevrimdışı sözlük: ${meta.entryCount} kayıt · sürüm ${meta.version}\nVeri klasörü: ${appState.paths.rootDir.absolutePath}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                }
            }

            crashText?.let { log ->
                SettingsSection("Son çökme kaydı") {
                    Text("Kayıt yalnızca bilgisayarında durur, hiçbir yere gönderilmez.", style = MaterialTheme.typography.bodySmall, color = c.dim)
                    Text(log.take(1200), style = MaterialTheme.typography.bodySmall, color = c.text)
                    VbTextButton("Kaydı sil", destructive = true, onClick = {
                        appState.crashLog.clear()
                        crashText = null
                    })
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    val c = VocaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
        content()
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = c.line, thickness = 1.dp)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = VocaTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = c.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.dim)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onAccent,
                checkedTrackColor = c.accent,
                uncheckedThumbColor = c.dim,
                uncheckedTrackColor = c.raised,
                uncheckedBorderColor = c.line
            )
        )
    }
}

private fun chooseSaveFile(defaultName: String, ext: String, description: String): File? {
    val chooser = JFileChooser().apply {
        selectedFile = File(defaultName)
        fileFilter = FileNameExtensionFilter(description, ext)
    }
    return if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
        val f = chooser.selectedFile
        if (f.name.endsWith(".$ext", ignoreCase = true)) f else File(f.parentFile, "${f.name}.$ext")
    } else null
}

private fun chooseOpenFile(ext: String, description: String): File? {
    val chooser = JFileChooser().apply {
        fileFilter = FileNameExtensionFilter(description, ext)
    }
    return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}

private fun chooseFolder(): File? {
    val chooser = JFileChooser().apply {
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
    }
    return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/SqliteWordStoreContractTest.kt`
```kotlin
package com.vocabolt.desktop

import com.snapword.app.data.local.WordStore
import com.snapword.app.data.local.WordStoreContractTest
import com.vocabolt.desktop.data.SqliteWordStore
import java.io.Closeable

class SqliteWordStoreContractTest : WordStoreContractTest() {
    override fun createStore(): WordStore = SqliteWordStore(dbFile = null)

    override fun closeStore(store: WordStore) {
        (store as? Closeable)?.close()
    }
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/SqliteWordStoreTest.kt`
```kotlin
package com.vocabolt.desktop

import com.snapword.app.domain.WordEntry
import com.vocabolt.desktop.data.DesktopPaths
import com.vocabolt.desktop.data.SqliteWordStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.sql.DriverManager

class SqliteWordStoreTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun transactionRollsBackOnException() = runBlocking {
        val db = SqliteWordStore(dbFile = null)
        try {
            try {
                db.run {
                    db.insertWord(WordEntry(word = "rollbackme", turkish = "geri al"))
                    throw IllegalStateException("simulated failure")
                }
                fail("Expected exception")
            } catch (_: IllegalStateException) {
            }
            assertTrue(db.getAllWordsOnce().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun concurrentHundredWritesAllPersistWithoutError() = runBlocking {
        val file = File(temp.root, "concurrent.db")
        val db = SqliteWordStore(file)
        try {
            (1..100).map { i ->
                async(Dispatchers.IO) {
                    db.insertWord(WordEntry(word = "word$i", turkish = "anlam $i"))
                }
            }.awaitAll()
            assertEquals(100, db.getAllWordsOnce().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun reopenPreservesDataFtsAndSchemaVersionAndRejectsNewerSchema() = runBlocking {
        val file = File(temp.root, "persist.db")
        SqliteWordStore(file).use { db ->
            db.insertWord(WordEntry(word = "resilient", turkish = "dayanıklı"))
        }
        SqliteWordStore(file).use { reopened ->
            assertEquals(1, reopened.getAllWordsOnce().size)
            val hits = reopened.observeFtsSearch("resil*").first()
            assertEquals(1, hits.size)
            assertEquals("resilient", hits.single().word)
        }

        // Bump user_version to 4 directly -> opening must fail and leave version as 4
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            conn.createStatement().use { it.execute("PRAGMA user_version = 4") }
        }
        try {
            SqliteWordStore(file).close()
            fail("Expected IllegalStateException for schema v4")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("v4"))
        }
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            val v = conn.createStatement().use { st ->
                st.executeQuery("PRAGMA user_version").use { rs -> rs.getInt(1) }
            }
            assertEquals(4, v)
        }
    }

    @Test
    fun migrateLegacyDataCopiesDbSettingsSecretWalAndSafetyBackupsOnce() {
        val legacy = temp.newFolder("VocaBolt")
        val target = temp.newFolder("VocaBoltData")
        File(legacy, "vocabolt.db").writeText("db-v1", Charsets.UTF_8)
        File(legacy, "vocabolt.db-wal").writeText("wal-v1", Charsets.UTF_8)
        File(legacy, "settings.json").writeText("{\"dailyGoal\":15}", Charsets.UTF_8)
        File(legacy, "secret.bin").writeBytes(byteArrayOf(1, 2, 3))
        File(legacy, "safety-backups").apply {
            mkdirs()
            File(this, "vocabolt-onceki-2026-12-01-120000.json").writeText("{}", Charsets.UTF_8)
        }

        val paths = DesktopPaths(target)
        paths.migrateLegacyData(legacy)

        assertEquals("db-v1", paths.dbFile.readText(Charsets.UTF_8))
        assertEquals("wal-v1", File(target, "vocabolt.db-wal").readText(Charsets.UTF_8))
        assertEquals("{\"dailyGoal\":15}", paths.settingsFile.readText(Charsets.UTF_8))
        assertEquals(3, paths.secretFile.readBytes().size)
        assertTrue(File(paths.safetyBackupDir, "vocabolt-onceki-2026-12-01-120000.json").exists())

        // Must NOT overwrite existing destination DB
        File(legacy, "vocabolt.db").writeText("db-old-changed", Charsets.UTF_8)
        paths.migrateLegacyData(legacy)
        assertEquals("db-v1", paths.dbFile.readText(Charsets.UTF_8))
    }
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/WindowsSelectionCapturerTest.kt`
```kotlin
package com.vocabolt.desktop

import com.vocabolt.desktop.platform.CaptureResult
import com.vocabolt.desktop.platform.ClipboardNativeBridge
import com.vocabolt.desktop.platform.HotkeySpec
import com.vocabolt.desktop.platform.WindowsSelectionCapturer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowsSelectionCapturerTest {

    private class FakeClipboardBridge(
        initialFormats: Map<Int, ByteArray> = emptyMap(),
        var initialOpenFailures: Int = 0,
        var readOpenFailures: Int = 0,
        var triggerDownPolls: Int = 0,
        var sendCtrlCResults: List<Boolean> = listOf(true),
        var copySeqDelayPollsByAttempt: List<Int> = listOf(0),
        var lateTextPolls: Int = 0,
        var copiedTextByAttempt: List<String?> = emptyList(),
        var simulateUserCopyBeforeRestore: String? = null
    ) : ClipboardNativeBridge {
        var formats: Map<Int, ByteArray> = initialFormats
        var unicodeText: String? = initialFormats[CF_UNICODETEXT]?.toString(Charsets.UTF_16LE)?.trimEnd('\u0000')
        var sequence: Int = 10
        var ctrlCAttempts: Int = 0
        var forcedReleaseCalled: Boolean = false
        var restoreCalls: Int = 0
        var sleptTotalMs: Long = 0L

        private var openCalls = 0
        private var pendingSeqPolls = -1
        private var pendingText: String? = null
        private var pendingSeqBump = false
        private var remainingLateTextPolls = 0
        private var readCalls = 0

        override fun openClipboardWithRetry(retries: Int, delayMs: Long): Boolean {
            openCalls++
            if (openCalls == 1 && initialOpenFailures >= retries) {
                sleptTotalMs += (retries - 1) * delayMs
                return false
            }
            if (openCalls == 1 && initialOpenFailures > 0) {
                sleptTotalMs += initialOpenFailures * delayMs
                return true
            }
            if (openCalls == 2 && readOpenFailures >= retries) {
                sleptTotalMs += (retries - 1) * delayMs
                return false
            }
            return true
        }

        override fun closeClipboard() = Unit

        override fun backupFormats(): Map<Int, ByteArray> = formats.mapValues { it.value.copyOf() }

        override fun restoreFormats(formats: Map<Int, ByteArray>): Boolean {
            restoreCalls++
            this.formats = formats.mapValues { it.value.copyOf() }
            this.unicodeText = formats[CF_UNICODETEXT]?.toString(Charsets.UTF_16LE)?.trimEnd('\u0000')
            sequence++
            return true
        }

        override fun readUnicodeText(): String? {
            readCalls++
            if (remainingLateTextPolls > 0) {
                remainingLateTextPolls--
                if (remainingLateTextPolls == 0 && pendingText != null) {
                    unicodeText = pendingText
                }
                return null
            }
            val result = unicodeText
            if (simulateUserCopyBeforeRestore != null) {
                val userCopy = simulateUserCopyBeforeRestore!!
                simulateUserCopyBeforeRestore = null
                unicodeText = userCopy
                formats = mapOf(CF_UNICODETEXT to (userCopy + "\u0000").toByteArray(Charsets.UTF_16LE))
                sequence++
            }
            return result
        }

        override fun getSequenceNumber(): Int {
            if (pendingSeqBump) {
                if (pendingSeqPolls <= 0) {
                    pendingSeqBump = false
                    sequence++
                    if (pendingText != null) {
                        if (lateTextPolls > 0) {
                            unicodeText = null
                            remainingLateTextPolls = lateTextPolls
                        } else {
                            unicodeText = pendingText
                        }
                        formats = mapOf(CF_UNICODETEXT to ((pendingText ?: "") + "\u0000").toByteArray(Charsets.UTF_16LE))
                    }
                } else {
                    pendingSeqPolls--
                }
            }
            return sequence
        }

        override fun areTriggerKeysDown(hotkeyVk: Int): Boolean {
            if (triggerDownPolls > 0) {
                triggerDownPolls--
                return true
            }
            return false
        }

        override fun releaseTriggerKeys(hotkeyVk: Int) {
            forcedReleaseCalled = true
            triggerDownPolls = 0
        }

        override fun sendCtrlC(): Boolean {
            val attemptIdx = ctrlCAttempts++
            val allowed = sendCtrlCResults.getOrElse(attemptIdx) { sendCtrlCResults.lastOrNull() ?: true }
            if (!allowed) return false
            val text = copiedTextByAttempt.getOrNull(attemptIdx)
            if (text != null) {
                pendingText = text
                pendingSeqPolls = copySeqDelayPollsByAttempt.getOrElse(attemptIdx) { 0 }
                pendingSeqBump = true
            }
            return true
        }

        override fun sleepMs(ms: Long) {
            sleptTotalMs += ms
            if (pendingSeqBump && pendingSeqPolls > 0) pendingSeqPolls--
        }
    }

    private val defaultSpec = HotkeySpec.parse(HotkeySpec.DEFAULT)!!

    @Test
    fun imageHtmlRtfInClipboardStillCopiesAndRestoresAllFormats() {
        val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3)
        val htmlBytes = "<b>hello</b>".toByteArray(Charsets.UTF_8)
        val rtfBytes = "{\\rtf1 hello}".toByteArray(Charsets.UTF_8)
        val bridge = FakeClipboardBridge(
            initialFormats = mapOf(CF_DIB to pngBytes, CF_HTML to htmlBytes, CF_RTF to rtfBytes),
            copiedTextByAttempt = listOf("e\uFB03cient well-\nknown")
        )
        val capturer = WindowsSelectionCapturer(bridge)
        val result = capturer.capture(defaultSpec)

        assertTrue(result is CaptureResult.SelectedText)
        result as CaptureResult.SelectedText
        assertEquals("efficient wellknown", result.cleaned)
        assertEquals(mapOf("wellknown" to "well-known"), result.hyphenAlternatives)
        assertEquals(1, bridge.ctrlCAttempts)
        assertEquals(1, bridge.restoreCalls)
        assertArrayEquals(pngBytes, bridge.formats[CF_DIB])
        assertArrayEquals(htmlBytes, bridge.formats[CF_HTML])
        assertArrayEquals(rtfBytes, bridge.formats[CF_RTF])
        val diag = capturer.lastDiagnostic.value
        assertNotNull(diag)
        assertFalse("Diagnostic must never leak selected text", diag!!.contains("efficient"))
    }

    @Test
    fun triggerKeysStillDownForcesReleaseAndSucceeds() {
        val bridge = FakeClipboardBridge(
            triggerDownPolls = 100,
            copiedTextByAttempt = listOf("anchor")
        )
        val capturer = WindowsSelectionCapturer(bridge)
        val result = capturer.capture(defaultSpec)

        assertTrue(bridge.forcedReleaseCalled)
        assertTrue(result is CaptureResult.SelectedText)
        assertEquals("anchor", (result as CaptureResult.SelectedText).cleaned)
        assertTrue(capturer.lastDiagnostic.value!!.contains("zorla"))
    }

    @Test
    fun slowAppAndMissedFirstCopyRetrySucceed() {
        val slowBridge = FakeClipboardBridge(
            copySeqDelayPollsByAttempt = listOf(10),
            copiedTextByAttempt = listOf("resilient")
        )
        val slowRes = WindowsSelectionCapturer(slowBridge).capture(defaultSpec)
        assertTrue(slowRes is CaptureResult.SelectedText)
        assertEquals("resilient", (slowRes as CaptureResult.SelectedText).cleaned)
        assertEquals(1, slowBridge.ctrlCAttempts)

        val retryBridge = FakeClipboardBridge(
            copiedTextByAttempt = listOf(null, "persist")
        )
        val capturer = WindowsSelectionCapturer(retryBridge)
        val retryRes = capturer.capture(defaultSpec)
        assertTrue(retryRes is CaptureResult.SelectedText)
        assertEquals("persist", (retryRes as CaptureResult.SelectedText).cleaned)
        assertEquals(2, retryBridge.ctrlCAttempts)
        assertTrue(capturer.lastDiagnostic.value!!.contains("deneme 2"))
    }

    @Test
    fun lateUnicodeTextAfterSequenceBumpSucceeds() {
        val bridge = FakeClipboardBridge(
            lateTextPolls = 3,
            copiedTextByAttempt = listOf("clarity")
        )
        val result = WindowsSelectionCapturer(bridge).capture(defaultSpec)
        assertTrue(result is CaptureResult.SelectedText)
        assertEquals("clarity", (result as CaptureResult.SelectedText).cleaned)
    }

    @Test
    fun noSelectionReturnsNoSelectionAndPreservesClipboard() {
        val oldText = "eski pano"
        val bridge = FakeClipboardBridge(
            initialFormats = mapOf(CF_UNICODETEXT to (oldText + "\u0000").toByteArray(Charsets.UTF_16LE)),
            copiedTextByAttempt = listOf(null, null)
        )
        val capturer = WindowsSelectionCapturer(bridge)
        val result = capturer.capture(defaultSpec)
        assertEquals(CaptureResult.NoSelection, result)
        assertEquals(2, bridge.ctrlCAttempts)
        assertEquals(0, bridge.restoreCalls)
        assertEquals(oldText, bridge.unicodeText)
        assertTrue(capturer.lastDiagnostic.value!!.contains("kopyalama yanıtı yok"))
    }

    @Test
    fun lockedClipboardAtInitialBackupStillCapturesSelection() {
        val bridge = FakeClipboardBridge(
            initialOpenFailures = 5,
            copiedTextByAttempt = listOf("resil-\nient")
        )
        val result = WindowsSelectionCapturer(bridge).capture(defaultSpec)
        assertTrue(result is CaptureResult.SelectedText)
        assertEquals("resilient", (result as CaptureResult.SelectedText).cleaned)
        assertEquals(0, bridge.restoreCalls)
    }

    @Test
    fun blockedSendInputReturnsFailedAndUserCopyPreventsOverwrite() {
        val blocked = FakeClipboardBridge(sendCtrlCResults = listOf(false))
        val failed = WindowsSelectionCapturer(blocked).capture(defaultSpec)
        assertTrue(failed is CaptureResult.Failed)

        val midCopy = FakeClipboardBridge(
            initialFormats = mapOf(CF_UNICODETEXT to "old\u0000".toByteArray(Charsets.UTF_16LE)),
            copiedTextByAttempt = listOf("sample"),
            simulateUserCopyBeforeRestore = "user-new-copy"
        )
        val res = WindowsSelectionCapturer(midCopy).capture(defaultSpec)
        assertTrue(res is CaptureResult.SelectedText)
        assertEquals("user-new-copy", midCopy.unicodeText)
        assertEquals(0, midCopy.restoreCalls)
    }

    companion object {
        private const val CF_DIB = 8
        private const val CF_UNICODETEXT = 13
        private const val CF_HTML = 49312
        private const val CF_RTF = 49313
    }
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/PopupPositionerTest.kt`
```kotlin
package com.vocabolt.desktop

import com.vocabolt.desktop.platform.PopupPositioner
import com.vocabolt.desktop.platform.WorkArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupPositionerTest {

    private fun assertInside(x: Int, y: Int, w: Int, h: Int, area: WorkArea) {
        assertTrue("x=$x < left=${area.left}", x >= area.left)
        assertTrue("y=$y < top=${area.top}", y >= area.top)
        assertTrue("x+w=${x + w} > right=${area.right}", x + w <= area.right)
        assertTrue("y+h=${y + h} > bottom=${area.bottom}", y + h <= area.bottom)
    }

    @Test
    fun positionsBelowRightNormallyAndStaysInsideAllFourCorners() {
        val w = 440
        val h = 500
        val primary = WorkArea(0, 0, 1920, 1040)
        assertEquals(314 to 214, PopupPositioner.computePopupOrigin(300, 200, w, h, primary))

        listOf(
            0 to 0,
            1919 to 0,
            0 to 1039,
            1919 to 1039
        ).forEach { (cx, cy) ->
            val (x, y) = PopupPositioner.computePopupOrigin(cx, cy, w, h, primary)
            assertInside(x, y, w, h, primary)
        }
    }

    @Test
    fun handlesRightAndLeftScaledSecondaryMonitorsAtAllFourCorners() {
        val w = 440
        val h = 500
        // Right secondary monitor at 125% / 150% logical bounds
        val rightMon125 = WorkArea(1920, 0, 1920 + 1536, 824)
        val rightMon150 = WorkArea(1920, 0, 1920 + 1280, 680)
        // Left secondary monitor at negative logical coordinates
        val leftMon = WorkArea(-1536, 0, 0, 824)

        listOf(rightMon125, rightMon150, leftMon).forEach { mon ->
            val corners = listOf(
                mon.left to mon.top,
                mon.right - 1 to mon.top,
                mon.left to mon.bottom - 1,
                mon.right - 1 to mon.bottom - 1
            )
            corners.forEach { (cx, cy) ->
                val (x, y) = PopupPositioner.computePopupOrigin(cx, cy, w, h, mon)
                assertInside(x, y, w, h, mon)
            }
        }
    }
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/DesktopBackupServiceTest.kt`
```kotlin
package com.vocabolt.desktop

import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.WordEntry
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.data.MemoryOnlyCipher
import com.vocabolt.desktop.data.SqliteWordStore
import com.vocabolt.desktop.service.DesktopBackupService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DesktopBackupServiceTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun importCreatesSafetyBackupIsIdempotentAndRotatesAutoBackupsToLast4() = runBlocking {
        val db = SqliteWordStore(dbFile = null)
        val repo = WordRepository(db, db)
        val prefs = DesktopPrefsStore(
            File(temp.root, "settings.json"),
            DesktopSecretStore(File(temp.root, "secret.bin"), MemoryOnlyCipher)
        )
        val safetyDir = temp.newFolder("safety")
        val autoDir = temp.newFolder("auto")
        var clockNow = 1_700_000_000_000L
        val service = DesktopBackupService(repo, prefs, safetyDir) { clockNow }

        try {
            // Seed existing PC word
            val existingId = db.insertWord(WordEntry(word = "anchor", turkish = "çapa", createdAt = clockNow, updatedAt = clockNow, dueAt = clockNow))
            db.insertReview(ReviewRecord(wordId = existingId, reviewedAt = clockNow, correct = true, grade = "GOOD"))

            // Phone JSON backup v4
            val phoneBackupFile = File(temp.root, "phone_backup.json")
            phoneBackupFile.writeText(
                BackupManager.exportJson(
                    words = listOf(WordEntry(word = "resilient", turkish = "dayanıklı", srsInterval = 7, srsReps = 2, lastReviewedAt = clockNow)),
                    reviews = listOf(com.snapword.app.domain.BackupReview(word = "resilient", reviewedAt = clockNow - 5000, correct = true, grade = "GOOD")),
                    now = clockNow
                ),
                Charsets.UTF_8
            )

            // Import creates safety backup and merges phone word + review
            val (stats1, safetyFile) = service.importBackupFromFile(phoneBackupFile)
            assertNotNull(safetyFile)
            assertTrue(safetyFile!!.exists())
            assertEquals(1, stats1.added)
            assertEquals(1, stats1.reviewsAdded)
            assertEquals(2, repo.getAllWordsOnce().size)
            assertEquals(2, repo.getBackupReviewsOnce().size)

            // Re-import is completely idempotent (no duplicate reviews)
            val (stats2, _) = service.importBackupFromFile(phoneBackupFile)
            assertEquals(0, stats2.added)
            assertEquals(0, stats2.reviewsAdded)
            assertEquals(2, repo.getBackupReviewsOnce().size)

            // Export back to file (PC -> Phone) preserves everything
            val pcExport = File(temp.root, "pc_export.json")
            assertEquals(2, service.exportJsonToFile(pcExport))
            val reparsed = BackupManager.parseBackup(pcExport.readText(Charsets.UTF_8))
            assertEquals(2, reparsed.words.size)
            assertEquals(2, reparsed.reviews.size)

            // Seed phone auto-backups in the same folder -> PC rotation must NOT touch them
            val phoneBackup1 = File(autoDir, "vocabolt-otomatik-2026-12-01-120000.json").apply { writeText("{}", Charsets.UTF_8) }
            val phoneBackup2 = File(autoDir, "snapword-otomatik-2026-11-01-120000.json").apply { writeText("{}", Charsets.UTF_8) }

            // Weekly auto-backup rotation keeps only last 4 PC backups
            prefs.setBackupFolder(autoDir.absolutePath)
            repeat(6) {
                clockNow += 8L * 24 * 60 * 60 * 1000
                assertTrue(service.runAutoBackupNow())
            }
            val files = autoDir.listFiles { f -> f.name.startsWith(DesktopBackupService.AUTO_PREFIX) }?.sortedBy { it.name }.orEmpty()
            assertEquals("Expected only last 4 PC auto backups to remain, got ${files.map { it.name }}", 4, files.size)
            assertTrue(files.all { it.name.startsWith("vocabolt-pc-otomatik-") })
            assertTrue("Phone vocabolt backup must never be deleted by PC rotation", phoneBackup1.exists())
            assertTrue("Phone snapword backup must never be deleted by PC rotation", phoneBackup2.exists())
            files.forEach { f ->
                assertEquals(2, BackupManager.parseBackup(f.readText(Charsets.UTF_8)).words.size)
            }
        } finally {
            db.close()
        }
    }
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/DesktopOfflineDictionaryTest.kt`
```kotlin
package com.vocabolt.desktop

import com.snapword.app.domain.CopiedText
import com.vocabolt.desktop.data.DesktopOfflineDictionary
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DesktopOfflineDictionaryTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun extractsBundledDictionaryAndRunsEnglishTurkishHyphenAndSpellLookups() = runBlocking {
        val dict = DesktopOfflineDictionary(temp.newFolder("dict"))
        try {
            dict.warmUp()
            val meta = dict.getMeta()
            assertTrue("Expected non-zero entries in dictionary, got ${meta.entryCount}", meta.entryCount > 10_000)

            val pen = dict.lookup("pen")
            assertNotNull(pen)
            assertEquals("pen", pen!!.word)
            assertFalse(pen.viaTurkish)

            val running = dict.lookup("running")
            assertNotNull(running)
            assertEquals("running", running!!.word)
            assertTrue(running.turkish.isNotBlank())

            val kalem = dict.turkishCandidates("kalem")
            assertTrue(kalem.size >= 2)
            assertEquals("pen", kalem.first().word)
            assertTrue(kalem.any { it.word == "pencil" })

            val yuz = dict.turkishCandidates("yüz")
            assertEquals("face", yuz.first().word)
            assertTrue(yuz.any { it.word == "hundred" })

            val cay = dict.turkishCandidates("çay")
            assertEquals("tea", cay.first().word)
            assertTrue(cay.any { it.word == "creek" })

            val rawWrapped = "well-\nbeing"
            val cleaned = CopiedText.clean(rawWrapped)
            val alts = CopiedText.hyphenAlternatives(rawWrapped)
            val hit = dict.lookupWithHyphenFallback(
                cleanedQuery = cleaned,
                hyphenatedFallback = alts[cleaned.lowercase()]
            )
            assertNotNull("Expected hyphen fallback to resolve 'well-being'", hit)
            assertEquals("well-being", hit!!.word)

            val quailtySuggestions = dict.spellSuggestions("quailty")
            assertTrue(
                "Expected 'quality' in suggestions for 'quailty', got ${quailtySuggestions.map { it.word }}",
                quailtySuggestions.any { it.word == "quality" }
            )
            val recieveSuggestions = dict.spellSuggestions("recieve")
            assertTrue(
                "Expected 'receive' in suggestions for 'recieve', got ${recieveSuggestions.map { it.word }}",
                recieveSuggestions.any { it.word == "receive" }
            )
        } finally {
            dict.close()
        }
    }
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/DesktopPrefsAndSecretStoreTest.kt`
```kotlin
package com.vocabolt.desktop

import com.snapword.app.data.remote.ModelCatalog
import com.snapword.app.domain.ThemeMode
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.data.MemoryOnlyCipher
import com.vocabolt.desktop.data.SecretCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DesktopPrefsAndSecretStoreTest {

    @get:Rule
    val temp = TemporaryFolder()

    private class FakeXorCipher : SecretCipher {
        override val persistent: Boolean = true
        override fun protect(plain: ByteArray): ByteArray = plain.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
        override fun unprotect(cipher: ByteArray): ByteArray = cipher.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
    }

    @Test
    fun secretStoreNeverWritesPlaintextAndHandlesDecryptFailure() {
        val secretFile = File(temp.root, "secret.bin")
        val apiKey = "AIzaSy-TEST-SECRET-VALUE-12345"
        val store = DesktopSecretStore(secretFile, FakeXorCipher())

        assertTrue(store.setApiKey(apiKey))
        assertTrue(secretFile.exists())
        val rawOnDisk = secretFile.readBytes().toString(Charsets.ISO_8859_1)
        assertFalse("Raw API key must never appear on disk", rawOnDisk.contains(apiKey))
        assertEquals(apiKey, DesktopSecretStore(secretFile, FakeXorCipher()).getApiKey())

        // Corrupt bytes -> sets decryptError cleanly without crashing
        secretFile.writeBytes(byteArrayOf(1, 2, 3))
        val badCipher = object : SecretCipher {
            override val persistent: Boolean = true
            override fun protect(plain: ByteArray): ByteArray = plain
            override fun unprotect(cipher: ByteArray): ByteArray = error("corrupt")
        }
        val corrupted = DesktopSecretStore(secretFile, badCipher)
        assertEquals("", corrupted.getApiKey())
        assertTrue(corrupted.hasDecryptError())

        // Non-persistent fallback never creates file
        val memFile = File(temp.root, "mem_secret.bin")
        val memStore = DesktopSecretStore(memFile, MemoryOnlyCipher)
        assertFalse(memStore.setApiKey(apiKey))
        assertFalse(memFile.exists())
        assertTrue(memStore.isMemoryOnly())
        assertEquals(apiKey, memStore.getApiKey())
    }

    @Test
    fun prefsStorePersistsAtomicallyAndMigratesDeprecatedModel() {
        val settingsFile = File(temp.root, "settings.json")
        settingsFile.writeText("""{"model":"gemini-2.0-flash","themeMode":"DARK","dailyGoal":25}""", Charsets.UTF_8)
        val secretStore = DesktopSecretStore(File(temp.root, "secret.bin"), MemoryOnlyCipher)
        val prefs = DesktopPrefsStore(settingsFile, secretStore)

        assertEquals(ModelCatalog.DEFAULT_MODEL, prefs.getModel())
        assertEquals(ThemeMode.DARK, prefs.settings.value.themeMode)
        assertEquals(25, prefs.settings.value.dailyGoal)

        prefs.setHotkeySpec("Ctrl+Shift+Q")
        prefs.setLaunchOnStartup(true)
        val reloaded = DesktopPrefsStore(settingsFile, secretStore)
        assertEquals("Ctrl+Shift+Q", reloaded.settings.value.hotkeySpec)
        assertTrue(reloaded.settings.value.launchOnStartup)
    }

    @Test
    fun prefsIgnoresLegacyNewPerDayAndDefaultsToUnlimited() {
        val settingsFile = File(temp.root, "legacy.json")
        settingsFile.writeText("""{"newPerDay":5,"themeMode":"LIGHT"}""", Charsets.UTF_8)
        val secretStore = DesktopSecretStore(File(temp.root, "legacy_secret.bin"), MemoryOnlyCipher)
        val prefs = DesktopPrefsStore(settingsFile, secretStore)

        assertEquals(0, prefs.settings.value.dailyNewLimit)
        assertFalse(prefs.settings.value.pausedPromptHandled)

        prefs.setDailyNewLimit(10)
        prefs.setPausedPromptHandled(true)
        val reloaded = DesktopPrefsStore(settingsFile, secretStore)
        assertEquals(10, reloaded.settings.value.dailyNewLimit)
        assertTrue(reloaded.settings.value.pausedPromptHandled)
    }
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/DesktopEnrichSchedulerTest.kt`
```kotlin
package com.vocabolt.desktop

import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.worker.EnrichStepOutcome
import com.vocabolt.desktop.data.DesktopPrefsStore
import com.vocabolt.desktop.data.DesktopSecretStore
import com.vocabolt.desktop.data.MemoryOnlyCipher
import com.vocabolt.desktop.data.SqliteWordStore
import com.vocabolt.desktop.service.DesktopEnrichScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class DesktopEnrichSchedulerTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun schedulerSurvivesUncaughtExceptionAndHonorsRateLimitCooldown() = runBlocking {
        val db = SqliteWordStore(dbFile = null)
        val repo = WordRepository(db, db)
        val prefs = DesktopPrefsStore(
            File(temp.root, "settings.json"),
            DesktopSecretStore(File(temp.root, "secret.bin"), MemoryOnlyCipher)
        )
        val scope = CoroutineScope(SupervisorJob())
        var nowMs = 1_000_000L
        val attempts = AtomicInteger(0)
        val id = db.insertWord(WordEntry(word = "anchor", turkish = "çapa", enrichState = WordEntry.ENRICH_PENDING, updatedAt = 1L))

        val scheduler = DesktopEnrichScheduler(
            scope = scope,
            repository = repo,
            prefs = prefs,
            clock = { nowMs },
            initialDelayMs = 0L,
            errorBackoffMs = 30L,
            rateLimitCooldownMs = 60_000L,
            enrichOne = {
                when (attempts.incrementAndGet()) {
                    1 -> throw RuntimeException("unexpected crash")
                    2 -> EnrichStepOutcome.RATE_LIMITED
                    else -> {
                        repo.markEnrichState(it.id, WordEntry.ENRICH_DONE)
                        EnrichStepOutcome.DONE
                    }
                }
            }
        )

        try {
            scheduler.start()
            waitFor { attempts.get() >= 2 }
            val countAfterRateLimit = attempts.get()
            // During cooldown, triggering sweep must NOT call enrichOne
            scheduler.triggerSweep(includeRecent = true)
            delay(150L)
            assertEquals("Cooldown must block retries", countAfterRateLimit, attempts.get())

            // Clearing cooldown + triggering sweep resumes and completes
            scheduler.clearRateLimitCooldown()
            scheduler.triggerSweep(includeRecent = true)
            waitFor { repo.getById(id)?.enrichState == WordEntry.ENRICH_DONE }
            assertTrue(attempts.get() >= 3)
        } finally {
            scheduler.stop()
            scope.cancel()
            db.close()
        }
    }

    private suspend fun waitFor(timeoutMs: Long = 2_000L, condition: suspend () -> Boolean) {
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < timeoutMs) {
            if (condition()) return
            delay(20L)
        }
        assertTrue("Timed out waiting for condition", condition())
    }
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/HotkeySpecTest.kt`
```kotlin
package com.vocabolt.desktop

import com.vocabolt.desktop.platform.HotkeySpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HotkeySpecTest {

    @Test
    fun parsesAndFormatsDefaultAndPresets() {
        val def = HotkeySpec.parse(HotkeySpec.DEFAULT)
        assertNotNull(def)
        assertEquals("Ctrl+Shift+Space", def!!.format())
        assertFalse(def.isBlocked())
        assertNull(def.validationWarning())

        HotkeySpec.PRESETS.forEach { preset ->
            val spec = HotkeySpec.parse(preset)
            assertNotNull("Failed to parse preset $preset", spec)
            assertFalse(spec!!.isBlocked())
        }
    }

    @Test
    fun blocksTurkishAltGrConflictAndWarnsOnEdgeScreenshotShortcut() {
        val altGr = HotkeySpec.parse("Ctrl+Alt+A")!!
        assertTrue(altGr.isBlocked())
        assertTrue(altGr.validationWarning().orEmpty().contains("AltGr"))

        val edgeShot = HotkeySpec.parse("Ctrl+Shift+S")!!
        assertFalse(edgeShot.isBlocked())
        assertTrue(edgeShot.validationWarning().orEmpty().contains("Edge"))

        val noMod = HotkeySpec.parse("Space")!!
        assertTrue(noMod.isBlocked())
    }
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/SingleInstanceGuardTest.kt`
```kotlin
package com.vocabolt.desktop

import com.vocabolt.desktop.platform.SingleInstanceGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class SingleInstanceGuardTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun secondInstanceSignalsPrimaryWithoutTakingLock() {
        val lockFile = File(temp.root, "instance.lock")
        val portFile = File(temp.root, "instance.port")
        val signaled = CountDownLatch(1)

        val primary = SingleInstanceGuard(lockFile, portFile)
        val secondary = SingleInstanceGuard(lockFile, portFile)
        try {
            assertTrue(primary.acquireOrSignalExisting { signaled.countDown() })
            assertFalse(secondary.acquireOrSignalExisting { })
            assertTrue("Expected secondary launch to signal primary", signaled.await(3, TimeUnit.SECONDS))
        } finally {
            secondary.close()
            primary.close()
        }
    }
}
```

## `desktop/src/test/kotlin/com/vocabolt/desktop/platform/FrameHitTestTest.kt`
```kotlin
package com.vocabolt.desktop.platform

import org.junit.Assert.assertEquals
import org.junit.Test

class FrameHitTestTest {

    @Test fun classifiesAllEightEdgesAndCorners() {
        val l = 100
        val t = 100
        val r = 1100
        val b = 800
        val s = 1.0

        assertEquals(FrameHitTest.HTTOPLEFT, FrameHitTest.classify(101, 101, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTTOPRIGHT, FrameHitTest.classify(1098, 101, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTBOTTOMLEFT, FrameHitTest.classify(101, 798, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTBOTTOMRIGHT, FrameHitTest.classify(1098, 798, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTTOP, FrameHitTest.classify(500, 102, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTBOTTOM, FrameHitTest.classify(500, 797, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTLEFT, FrameHitTest.classify(102, 400, l, t, r, b, false, s))
        assertEquals(FrameHitTest.HTRIGHT, FrameHitTest.classify(1097, 400, l, t, r, b, false, s))
    }

    @Test fun captionStripAndWindowControlsBehaveCorrectly() {
        val l = 0
        val t = 0
        val r = 1000
        val b = 700
        // Left of controls (1000 - 138 = 862) inside 36dp strip
        assertEquals(FrameHitTest.HTCAPTION, FrameHitTest.classify(300, 18, l, t, r, b, false, 1.0))
        // Inside top-right window controls
        assertEquals(FrameHitTest.HTCLIENT, FrameHitTest.classify(920, 18, l, t, r, b, false, 1.0))
        // Below title bar
        assertEquals(FrameHitTest.HTCLIENT, FrameHitTest.classify(300, 80, l, t, r, b, false, 1.0))
    }

    @Test fun maximizedDisablesEdgeResizing() {
        assertEquals(FrameHitTest.HTCAPTION, FrameHitTest.classify(2, 2, 0, 0, 1920, 1040, true, 1.0))
        assertEquals(FrameHitTest.HTCLIENT, FrameHitTest.classify(2, 500, 0, 0, 1920, 1040, true, 1.0))
        assertEquals(FrameHitTest.HTCLIENT, FrameHitTest.classify(1900, 10, 0, 0, 1920, 1040, true, 1.0))
    }

    @Test fun supports150PercentDpiAndNegativeMultiMonitorCoords() {
        // 150% DPI: border=9px, title=54px, controls=207px
        assertEquals(FrameHitTest.HTCAPTION, FrameHitTest.classify(-1000, 40, -1920, 0, 0, 1080, false, 1.5))
        assertEquals(FrameHitTest.HTCLIENT, FrameHitTest.classify(-100, 40, -1920, 0, 0, 1080, false, 1.5))
        assertEquals(FrameHitTest.HTLEFT, FrameHitTest.classify(-1915, 400, -1920, 0, 0, 1080, false, 1.5))

        // Signed 16-bit screen coords decode for (-120, -45)
        val x = (-120 and 0xFFFF).toLong()
        val y = (-45 and 0xFFFF).toLong()
        val lParam = x or (y shl 16)
        assertEquals(-120 to -45, FrameHitTest.decodeScreenCoords(lParam))
    }

    @Test fun convertsArgbToWin32ColorRef() {
        // #141414 -> 0x00141414
        assertEquals(0x00141414, FrameHitTest.toColorRef(0xFF141414L))
        // #FFC531 (R=FF, G=C5, B=31) -> COLORREF 0x0031C5FF
        assertEquals(0x0031C5FF, FrameHitTest.toColorRef(0xFFFFC531L))
    }
}
```

## `.github/workflows/desktop-windows.yml`
```yaml
name: Build Windows PC Installer

on:
  push:
    branches: [ main, master ]
  pull_request:
    branches: [ main, master ]
  workflow_dispatch:

concurrency:
  group: windows-build-${{ github.ref }}
  cancel-in-progress: true

jobs:
  build-windows:
    runs-on: windows-latest
    permissions:
      contents: write

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.8'

      - name: Ensure WiX Toolset v3 is available
        shell: pwsh
        run: |
          $found = Get-Command candle.exe -ErrorAction SilentlyContinue
          if (-not $found) {
            $wixEnv = if ($env:WIX) { Join-Path $env:WIX "bin" } else { $null }
            if ($wixEnv -and (Test-Path (Join-Path $wixEnv "candle.exe"))) {
              Write-Host "Found WiX via env at $wixEnv"
              $wixEnv | Out-File -FilePath $env:GITHUB_PATH -Encoding utf8 -Append
            } else {
              $wixDir = Get-ChildItem "C:\Program Files (x86)\WiX Toolset v3*\bin" -ErrorAction SilentlyContinue | Select-Object -First 1
              if ($wixDir) {
                Write-Host "Found WiX at $($wixDir.FullName)"
                "$($wixDir.FullName)" | Out-File -FilePath $env:GITHUB_PATH -Encoding utf8 -Append
              } else {
                Write-Host "Installing WiX Toolset v3 via Chocolatey..."
                choco install wixtoolset --yes --no-progress
                $wixDir = Get-ChildItem "C:\Program Files (x86)\WiX Toolset v3*\bin" -ErrorAction SilentlyContinue | Select-Object -First 1
                if ($wixDir) {
                  "$($wixDir.FullName)" | Out-File -FilePath $env:GITHUB_PATH -Encoding utf8 -Append
                }
              }
            }
          }

      - name: Run Core & Desktop Unit Tests
        run: gradle :core:test :desktop:test --stacktrace

      - name: Build Packaged App & Windows Installers (MSI + EXE)
        shell: pwsh
        run: gradle :desktop:suggestRuntimeModules :desktop:createDistributable :desktop:packageMsi :desktop:packageExe "-PdesktopVersion=1.0.${{ github.run_number }}" --stacktrace

      - name: Run Packaged Runtime Smoke Test
        shell: pwsh
        run: |
          $exe = Resolve-Path "desktop\build\compose\binaries\main\app\VocaBolt\VocaBolt.exe"
          $smokeOut = Join-Path $env:RUNNER_TEMP "vocabolt-smoke.txt"
          Remove-Item $smokeOut -Force -ErrorAction SilentlyContinue
          $proc = Start-Process -FilePath $exe.Path -ArgumentList "--smoke-test", "--smoke-test-out", $smokeOut -Wait -PassThru
          if (Test-Path $smokeOut) {
            $out = Get-Content $smokeOut -Raw
            Write-Host $out
          } else {
            throw "Smoke test did not write output file: $smokeOut (exit code $($proc.ExitCode))"
          }
          if ($proc.ExitCode -ne 0) { throw "Smoke test exited with code $($proc.ExitCode)" }
          if ($out -notmatch "SMOKE_TEST_OK") { throw "Smoke test did not print SMOKE_TEST_OK" }

      - name: Stage Installer Files
        shell: pwsh
        run: |
          $ver = "1.0.${{ github.run_number }}"
          New-Item -ItemType Directory -Force -Path dist | Out-Null
          $msi = Get-ChildItem "desktop\build\compose\binaries\main\msi\*.msi" | Select-Object -First 1
          $exe = Get-ChildItem "desktop\build\compose\binaries\main\exe\*.exe" | Select-Object -First 1
          if (-not $msi) { throw "No MSI installer found" }
          if (-not $exe) { throw "No EXE installer found" }
          Copy-Item $msi.FullName "dist\VocaBolt-PC-$ver.msi"
          Copy-Item $exe.FullName "dist\VocaBolt-PC-$ver.exe"
          Get-ChildItem dist

      - name: Upload Windows Installers Artifact
        uses: actions/upload-artifact@v4
        with:
          name: VocaBolt-Windows-Installers
          path: dist/*
          if-no-files-found: error

      - name: Publish GitHub Release (Windows PC)
        if: (github.event_name == 'push' && (github.ref == 'refs/heads/main' || github.ref == 'refs/heads/master')) || github.event_name == 'workflow_dispatch'
        shell: pwsh
        env:
          GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}
        run: |
          $ver = "1.0.${{ github.run_number }}"
          $tag = "pc-v$ver"
          $msi = "dist\VocaBolt-PC-$ver.msi"
          $exe = "dist\VocaBolt-PC-$ver.exe"
          $notes = @"
          **Önemli:** Güncellemeden önce Ayarlar → JSON Dışa Aktar ile yedek al, dosyayı Belgeler klasörüne kaydet.

          **VocaBolt PC v$ver (Windows 10/11, Java kurulumu gerekmez)**

          - Kurulum için ``VocaBolt-PC-$ver.exe`` veya ``VocaBolt-PC-$ver.msi`` dosyasını indirip çalıştır.
          - Kullanıcı bazlı kurulur (yönetici izni istemez).
          - Uygulama kod imzasız olduğu için Windows SmartScreen ilk açılışta uyarı gösterebilir: *"Ek bilgi"* → *"Yine de çalıştır"* diyebilirsin.
          - Tüm verilerin ``%LOCALAPPDATA%\VocaBoltData`` klasöründe saklanır; güncelleme ve kaldırma işlemlerinde silinmez.
          - Varsayılan kısayol: **Ctrl+Shift+Space** (Edge, PDF veya Word'de metin seçip bas).
          "@
          gh release view $tag *> $null
          if ($LASTEXITCODE -eq 0) {
            gh release upload $tag $msi $exe --clobber
          } else {
            gh release create $tag $msi $exe --target "${{ github.sha }}" --title "VocaBolt PC v$ver (Windows)" --notes $notes
          }
```

## `.github/workflows/main.yml`
```yaml
name: Build Android APK

on:
  push:
    branches: [ main, master ]
  pull_request:
    branches: [ main, master ]
  workflow_dispatch:

concurrency:
  group: android-build-${{ github.ref }}
  cancel-in-progress: true

jobs:
  build:
    runs-on: ubuntu-latest
    permissions:
      contents: write

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.8'

      - name: Accept Android SDK Licenses
        run: |
          if [ -x "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" ]; then
            yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses || true
          fi

      - name: Run Unit Tests, Lint, and Build Debug APK
        run: gradle :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --stacktrace

      - name: Verify APK Signature
        run: |
          APKSIGNER=$(find "$ANDROID_HOME/build-tools" -name apksigner | sort -V | tail -n 1)
          test -n "$APKSIGNER"
          "$APKSIGNER" verify --print-certs app/build/outputs/apk/debug/app-debug.apk | tee /tmp/cert.txt
          grep -q "CN=SnapWord Debug" /tmp/cert.txt

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: VocaBolt-Android-APK
          path: app/build/outputs/apk/debug/app-debug.apk
          if-no-files-found: error

      - name: Publish GitHub Release (Android APK)
        if: (github.event_name == 'push' && (github.ref == 'refs/heads/main' || github.ref == 'refs/heads/master')) || github.event_name == 'workflow_dispatch'
        env:
          GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}
        run: |
          VERSION="5.1.${{ github.run_number }}"
          TAG="android-v${VERSION}"
          APK_NAME="VocaBolt-Android-${VERSION}.apk"
          cp app/build/outputs/apk/debug/app-debug.apk "$APK_NAME"
          if gh release view "$TAG" >/dev/null 2>&1; then
            gh release upload "$TAG" "$APK_NAME" --clobber
          else
            gh release create "$TAG" "$APK_NAME" \
              --target "${{ github.sha }}" \
              --title "VocaBolt Android v${VERSION}" \
              --notes "VocaBolt Android v${VERSION} — Doğrudan kurulum için aşağıdaki \`.apk\` dosyasına dokun. Eski SnapWord uygulamasından bağımsız \`com.vocabolt.app\` kimliğiyle kurulur."
          fi
```
