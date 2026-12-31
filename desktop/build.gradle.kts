import org.gradle.language.jvm.tasks.ProcessResources
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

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
val generatedAppResourcesDir = layout.buildDirectory.dir("generated-app-resources")

val copyBundledDictionary = tasks.register<Sync>("copyBundledDictionary") {
    from(rootProject.file("app/src/main/assets/snapword_dict.db.bin"))
    into(generatedResourcesDir.map { it.dir("dict") })
}

// Extract only Windows x64 native DLLs into app resources so runtime loads from install dir instead of %TEMP%.
val extractWindowsNativeLibs = tasks.register("extractWindowsNativeLibs") {
    val outDir = generatedAppResourcesDir.map { it.dir("windows/native") }
    outputs.dir(outDir)
    inputs.files(configurations.runtimeClasspath)
    doLast {
        val target = outDir.get().asFile
        target.mkdirs()
        val wanted = mapOf(
            "org/sqlite/native/Windows/x86_64/sqlitejdbc.dll" to "sqlitejdbc.dll",
            "com/sun/jna/win32-x86-64/jnidispatch.dll" to "jnidispatch.dll"
        )
        val found = mutableSetOf<String>()
        configurations.runtimeClasspath.get().files
            .filter { it.name.endsWith(".jar") }
            .forEach { jar ->
                ZipFile(jar).use { zf ->
                    wanted.forEach { (entryName, destName) ->
                        val entry = zf.getEntry(entryName) ?: return@forEach
                        zf.getInputStream(entry).use { input ->
                            target.resolve(destName).outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        found.add(entryName)
                    }
                }
            }
        check(found.size == wanted.size) {
            "Missing Windows x64 native DLLs: ${wanted.keys - found}"
        }
    }
}

sourceSets {
    main {
        resources.srcDir(generatedResourcesDir)
    }
}

// Google masaüstü istemci kimliği yalnızca derleme ortamında tanımlıysa pakete girer.
tasks.named<ProcessResources>("processResources") {
    dependsOn(copyBundledDictionary)
    val clientId = System.getenv("VOCABOLT_DESKTOP_OAUTH_CLIENT_ID").orEmpty().replace("\r", "").replace("\n", "").trim()
    val clientSecret = System.getenv("VOCABOLT_DESKTOP_OAUTH_CLIENT_SECRET").orEmpty().replace("\r", "").replace("\n", "").trim()
    inputs.property("oauthClientId", clientId)
    inputs.property("oauthClientSecret", clientSecret)
    doLast {
        val file = destinationDir.resolve("oauth.properties")
        if (clientId.isEmpty()) {
            file.delete()
        } else {
            file.writeText("client_id=$clientId\nclient_secret=$clientSecret\n")
        }
    }
}

tasks.matching { it.name.startsWith("prepareAppResources") }.configureEach {
    dependsOn(extractWindowsNativeLibs)
}

// Strip non-Windows native binaries from sqlite-jdbc and JNA jars inside Windows release bundles.
val nonWindowsJnaRegex = Regex("^com/sun/jna/(?!win32-x86-64/)[^/]+/.*\\.(so|dylib|dll|a|jnilib)$")
tasks.matching { it.name == "proguardReleaseJars" }.configureEach {
    val shouldStrip = org.gradle.internal.os.OperatingSystem.current().isWindows ||
        project.findProperty("stripNonWindowsNatives")?.toString()?.toBoolean() == true
    if (shouldStrip) {
        doLast {
            outputs.files.asFileTree.files
                .filter { it.isFile && it.extension.equals("jar", ignoreCase = true) }
                .forEach { jarFile ->
                    var removedCount = 0
                    ZipFile(jarFile).use { zf ->
                        val entries = zf.entries()
                        while (entries.hasMoreElements()) {
                            val name = entries.nextElement().name
                            val dropSqlite = name.startsWith("org/sqlite/native/") &&
                                !name.startsWith("org/sqlite/native/Windows/x86_64/") &&
                                !name.endsWith("/")
                            val dropJna = nonWindowsJnaRegex.matches(name)
                            if (dropSqlite || dropJna) {
                                removedCount++
                            }
                        }
                    }
                    if (removedCount > 0) {
                        val tmpJar = jarFile.resolveSibling("${jarFile.name}.stripped")
                        ZipFile(jarFile).use { zf ->
                            ZipOutputStream(tmpJar.outputStream().buffered()).use { zos ->
                                val entries = zf.entries()
                                while (entries.hasMoreElements()) {
                                    val entry = entries.nextElement()
                                    val name = entry.name
                                    val dropSqlite = name.startsWith("org/sqlite/native/") &&
                                        !name.startsWith("org/sqlite/native/Windows/x86_64/") &&
                                        !name.endsWith("/")
                                    val dropJna = nonWindowsJnaRegex.matches(name)
                                    if (dropSqlite || dropJna) continue
                                    val copy = ZipEntry(entry.name).apply {
                                        time = entry.time
                                        if (entry.method == ZipEntry.STORED && entry.size >= 0L && entry.crc >= 0L) {
                                            method = ZipEntry.STORED
                                            size = entry.size
                                            compressedSize = entry.compressedSize
                                            crc = entry.crc
                                        }
                                    }
                                    zos.putNextEntry(copy)
                                    if (!entry.isDirectory) {
                                        zf.getInputStream(entry).use { it.copyTo(zos) }
                                    }
                                    zos.closeEntry()
                                }
                            }
                        }
                        if (!jarFile.delete() || !tmpJar.renameTo(jarFile)) {
                            tmpJar.copyTo(jarFile, overwrite = true)
                            tmpJar.delete()
                        }
                        logger.lifecycle("Stripped $removedCount non-Windows native entries from ${jarFile.name}")
                    }
                }
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)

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

        buildTypes.release.proguard {
            isEnabled.set(true)
            obfuscate.set(false)
            configurationFiles.from(project.file("proguard-rules.pro"))
        }

        nativeDistributions {
            targetFormats(TargetFormat.Exe)
            packageName = "Boltfolio"
            packageVersion = project.findProperty("desktopVersion")?.toString() ?: "1.5.1"
            description = "Boltfolio - Instant Translation and Vocabulary Notebook"
            vendor = "Boltfolio"
            appResourcesRootDir.set(generatedAppResourcesDir)
            modules("java.sql", "java.desktop", "java.naming", "java.logging", "jdk.unsupported", "jdk.crypto.ec", "jdk.httpserver")

            windows {
                perUserInstall = true
                menu = true
                menuGroup = "Boltfolio"
                shortcut = true
                upgradeUuid = "c7d4e9b2-6f1a-4b83-9c52-8e4f1a2d3b70"
                iconFile.set(project.file("src/main/resources/icons/vocabolt.ico"))
            }
        }
    }
}
