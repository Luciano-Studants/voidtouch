package com.voidtouch.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class QuickActionTest {
    @Test fun idsAreUnique() {
        assertEquals(QuickAction.entries.size, QuickAction.entries.map { it.id }.toSet().size)
    }

    @Test fun cleanActionRoundTrips() {
        assertEquals(QuickAction.Clean, GestureTarget.action(GestureTarget.encode(QuickAction.Clean)))
        assertNotNull(QuickAction.fromId("clean"))
    }
}
