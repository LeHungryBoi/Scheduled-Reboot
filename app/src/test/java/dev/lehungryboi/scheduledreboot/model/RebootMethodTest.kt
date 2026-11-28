package dev.lehungryboi.scheduledreboot.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RebootMethodTest {
    @Test
    fun storedValuesRoundTrip() {
        RebootMethod.entries.forEach { method ->
            assertEquals(method, RebootMethod.fromStorage(method.storageValue))
        }
    }

    @Test
    fun missingOrUnknownValueDefaultsToRootForBackwardCompatibility() {
        assertEquals(RebootMethod.ROOT, RebootMethod.fromStorage(null))
        assertEquals(RebootMethod.ROOT, RebootMethod.fromStorage("unknown"))
    }
}
