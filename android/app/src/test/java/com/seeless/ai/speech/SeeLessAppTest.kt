package com.seeless.ai.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Pure tab mapping for the Lite in-app button's open-tab request
// (SeeLessApp.openTabIndex): no Context, no Application instance.
class SeeLessAppTest {

    @Test
    fun openTabIndex_speakIsTabTwo() {
        assertEquals(2, SeeLessApp.openTabIndex(SeeLessApp.TAB_SPEAK))
    }

    @Test
    fun openTabIndex_nullAndUnknownAreIgnored() {
        assertNull(SeeLessApp.openTabIndex(null))
        assertNull(SeeLessApp.openTabIndex("home"))
        assertNull(SeeLessApp.openTabIndex("bogus"))
    }
}
