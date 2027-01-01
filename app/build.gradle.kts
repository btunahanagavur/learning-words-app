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
    val refType = System.getenv("GITHUB_REF_TYPE")
    val refName = System.getenv("GITHUB_REF_NAME").orEmpty()
    val tagVersion = if (refType == "tag") {
        when {
            refName.startsWith("android-dev-v") -> refName.removePrefix("android-dev-v")
            refName.startsWith("android-v") -> refName.removePrefix("android-v")
            else -> ""
        }.trim().takeIf { it.isNotEmpty() }
    } else System.getenv("VOCABOLT_VERSION_NAME")?.trim()?.takeIf { it.isNotEmpty() }

    defaultConfig {
        applicationId = "com.vocabolt.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 5300 + runNumber
        versionName = tagVersion ?: if (runNumber > 0) "5.3.$runNumber" else "5.3.1"
        val aiProxyUrl = (System.getenv("VOCABOLT_AI_PROXY_URL") ?: "").replace("\\", "").replace("\"", "")
        val aiProxyWebClientId = (System.getenv("VOCABOLT_AI_PROXY_WEB_CLIENT_ID") ?: "").replace("\\", "").replace("\"", "")
        buildConfigField("String", "AI_PROXY_URL", "\"$aiProxyUrl\"")
        buildConfigField("String", "AI_PROXY_WEB_CLIENT_ID", "\"$aiProxyWebClientId\"")
    }

    androidResources {
        noCompress += "bin"
    }

    signingConfigs {
        val releasePath = System.getenv("SIGNING_KEYSTORE_PATH")
        if (!releasePath.isNullOrBlank() && file(releasePath).exists()) {
            create("release") {
                storeFile = file(releasePath)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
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
        create("dev") {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.findByName("debug")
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
            excludes += "DebugProbesKt.bin"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    val enableAbiSplits = project.findProperty("enableAbiSplits")?.toString()?.toBoolean() == true
    if (enableAbiSplits) {
        splits {
            abi {
                isEnable = true
                reset()
                include("arm64-v8a")
                isUniversalApk = true
            }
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
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.navigation:navigation-compose:2.8.3")

    implementation("androidx.room:room-runtime:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    ksp("androidx.room:room-compiler:2.7.2")

    implementation("androidx.work:work-runtime-ktx:2.12.0")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.mlkit:translate:17.0.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation(kotlin("test-junit"))
    testImplementation(project(":core-test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("androidx.room:room-testing:2.7.2")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
