package com.multiverse.continuity

import com.multiverse.continuity.update.AppUpdater
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun `isRemoteVersionNewer compares semantic tags accurately`() {
        assertTrue(AppUpdater.isRemoteVersionNewer("v1.3.1", "1.3.0"))
        assertTrue(AppUpdater.isRemoteVersionNewer("1.10.0", "1.2.0"))
        assertTrue(AppUpdater.isRemoteVersionNewer("v2.0.0", "1.9.9"))
        assertFalse(AppUpdater.isRemoteVersionNewer("v1.3.0", "1.3.0"))
        assertFalse(AppUpdater.isRemoteVersionNewer("1.2.9", "1.3.0"))
    }
}
