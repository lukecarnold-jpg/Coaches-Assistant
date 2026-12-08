package com.lonrad.coachesassistant.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.lonrad.coachesassistant.R
import com.lonrad.coachesassistant.data.WatchCapabilities
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WatchSubAlertsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun phoneDeclaresTheCapabilityTheWatchSendsSubNowTo() {
        // The watch finds the phone by this name, so a mismatch would quietly stop Sub now working.
        assertEquals(
            listOf(WatchCapabilities.SUB_NOW),
            app.resources.getStringArray(R.array.android_wear_capabilities).toList(),
        )
    }
}
