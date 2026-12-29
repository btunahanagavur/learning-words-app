package com.snapword.app

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.test.core.app.ApplicationProvider
import com.snapword.app.ui.popup.ClipboardReader
import com.snapword.app.util.CrashLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ClipboardSecurityTest {

    @Test
    fun readTextBlocksSensitiveClipboardOnApi33Plus() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        val sensitiveClip = ClipData.newPlainText("secret", "SuperSecret123!").apply {
            description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        cm.setPrimaryClip(sensitiveClip)
        assertEquals("", ClipboardReader.readText(context))
        assertFalse(ClipboardReader.peekMeta(context).hasSafeText)

        val normalClip = ClipData.newPlainText("word", "resilient")
        cm.setPrimaryClip(normalClip)
        assertEquals("resilient", ClipboardReader.readText(context))
        assertTrue(ClipboardReader.peekMeta(context).hasSafeText)
    }

    @Test
    fun crashLogRedactsSecretsAndPersonalDataOnRead() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.applicationContext.noBackupFilesDir, "last_crash.txt")
        val fakeKey = "AIza" + "AbCdEfGhIjKlMnOpQrStUvWxYz012345"
        file.writeText("Boom $fakeKey email=bob@example.com şifre: gizli999")
        val read = CrashLog.read(context).orEmpty()
        assertFalse(read.contains(fakeKey))
        assertFalse(read.contains("bob@example.com"))
        assertFalse(read.contains("gizli999"))
        assertTrue(read.contains("[REDACTED]"))
        CrashLog.clear(context)
    }
}
