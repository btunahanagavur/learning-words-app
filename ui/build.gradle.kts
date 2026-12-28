import java.util.zip.GZIPInputStream

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    iosArm64 {
        binaries.framework {
            baseName = "VocaBoltUi"
            isStatic = true
        }
    }
    iosSimulatorArm64 {
        binaries.framework {
            baseName = "VocaBoltUi"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
        }
    }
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
