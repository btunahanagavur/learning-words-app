package com.snapword.app

import android.content.Intent
import com.snapword.app.ui.popup.LookupController
import com.snapword.app.ui.popup.isPopupEffectivelySaved
import com.snapword.app.ui.popup.resolvePopupIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProcessTextIntentTest {

    @Test
    fun processTextIntentTrimsAndAllowsAutoSave() {
        val intent = Intent(Intent.ACTION_PROCESS_TEXT).apply {
            putExtra(Intent.EXTRA_PROCESS_TEXT, "  resilient  ")
        }
        val resolved = resolvePopupIntent(intent)
        assertEquals("resilient", resolved.text)
        assertTrue(resolved.allowAutoSave)
    }

    @Test
    fun sendIntentAllowsAutoSave() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, "anchor")
        }
        val resolved = resolvePopupIntent(intent)
        assertEquals("anchor", resolved.text)
        assertTrue(resolved.allowAutoSave)
    }

    @Test
    fun oversizedProcessTextIsTruncatedToMaxInputChars() {
        val huge = "a".repeat(LookupController.MAX_INPUT_CHARS + 500)
        val intent = Intent(Intent.ACTION_PROCESS_TEXT).apply {
            putExtra(Intent.EXTRA_PROCESS_TEXT, huge)
        }
        val resolved = resolvePopupIntent(intent)
        assertEquals(LookupController.MAX_INPUT_CHARS, resolved.text.length)
        assertTrue(resolved.allowAutoSave)
    }

    @Test
    fun popupFooterOnlyClaimsSavedWhenUpsertOrManualSaveExists() {
        assertFalse(isPopupEffectivelySaved(hasSavedUpsert = false, savedManually = false))
        assertTrue(isPopupEffectivelySaved(hasSavedUpsert = true, savedManually = false))
        assertTrue(isPopupEffectivelySaved(hasSavedUpsert = false, savedManually = true))
    }
}
