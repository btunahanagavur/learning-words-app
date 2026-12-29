import java.util.zip.GZIPInputStream

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
        iosX64()
    ).forEach { target ->
        target.binaries.framework {
            baseName = "VocaBoltUi"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.6.2")
        }
        iosMain.dependencies {
            implementation("androidx.sqlite:sqlite-bundled:2.6.2")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
        }
        iosTest.dependencies {
            implementation(project(":core-test"))
        }
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest>().configureEach {
    testLogging {
        showStandardStreams = true
        events("passed", "skipped", "failed")
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "com.vocabolt.ui.resources"
    generateResClass = always
}

val unpackIosDictionary = tasks.register("unpackIosDictionary") {
    val srcFile = rootProject.file("app/src/main/assets/snapword_dict.db.bin")
    val outFile = rootProject.file("iosApp/iosApp/Resources/snapword_dict.db")
    inputs.file(srcFile)
    outputs.file(outFile)
    doLast {
        outFile.parentFile.mkdirs()
        GZIPInputStream(srcFile.inputStream().buffered()).use { input ->
            outFile.outputStream().buffered().use { output ->
                input.copyTo(output)
            }
        }
        logger.lifecycle("Unpacked iOS offline dictionary: ${outFile.absolutePath} (${outFile.length()} bytes)")
    }
}
