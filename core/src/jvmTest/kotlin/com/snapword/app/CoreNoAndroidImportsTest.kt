package com.snapword.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CoreNoAndroidImportsTest {

    @Test
    fun coreMainHasNoAndroidOrAndroidxImports() {
        val root = File("src/commonMain/kotlin")
        assertTrue("Expected core source directory at ${root.absolutePath}", root.exists())
        val offenders = mutableListOf<String>()
        root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                file.readLines().forEachIndexed { idx, line ->
                    val trimmed = line.trim()
                    if (trimmed.startsWith("import android.") || trimmed.startsWith("import androidx.")) {
                        offenders.add("${file.path}:${idx + 1}: $trimmed")
                    }
                }
            }
        assertTrue("Found forbidden Android imports in :core:\n${offenders.joinToString("\n")}", offenders.isEmpty())
    }
}
