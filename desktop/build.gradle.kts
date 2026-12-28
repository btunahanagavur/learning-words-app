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

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.xerial:sqlite-jdbc:3.54.1.0")
    implementation("net.java.dev.jna:jna:5.19.1")
    implementation("net.java.dev.jna:jna-platform:5.19.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation(kotlin("test-junit"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation(project(":core-test"))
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
