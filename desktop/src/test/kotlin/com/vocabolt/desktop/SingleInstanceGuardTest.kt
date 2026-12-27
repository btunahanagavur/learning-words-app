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
