package com.lonrad.coachesassistant.wear

import com.google.android.gms.wearable.DataMap
import com.lonrad.coachesassistant.data.WatchKeys
import com.lonrad.coachesassistant.data.WatchSubAlert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Reading an alert from the data item the phone publishes (see app ui/WatchSubAlerts.kt). */
class WatchSubAlertDataMapTest {
    private fun publishedAlert() = DataMap().apply {
        putLong(WatchKeys.GAME_ID, 3L)
        putLong(WatchKeys.PLAYER_OFF_ID, 4L)
        putLong(WatchKeys.PLAYER_ON_ID, 7L)
        putString(WatchKeys.PLAYER_OFF_NAME, "#4 Sam")
        putString(WatchKeys.PLAYER_ON_NAME, "#7 Kit")
        putLong(WatchKeys.OFF_AHEAD_MILLIS, 150_000L)
        putLong(WatchKeys.ON_BEHIND_MILLIS, 130_000L)
        putLong(WatchKeys.PUBLISHED_AT, 1_000L)
    }

    @Test
    fun readsEveryField() {
        assertEquals(
            WatchSubAlert(
                gameId = 3L,
                playerOffId = 4L,
                playerOnId = 7L,
                playerOffName = "#4 Sam",
                playerOnName = "#7 Kit",
                offAheadMillis = 150_000L,
                onBehindMillis = 130_000L,
                publishedAtMillis = 1_000L,
            ),
            publishedAlert().toWatchSubAlert(),
        )
    }

    @Test
    fun anItemMissingAFieldIsntAnAlert() {
        // E.g. one an older phone app published before alerts carried when they were sent.
        val keys = publishedAlert().keySet()
        for (key in keys) {
            val partial = publishedAlert().apply { remove(key) }
            assertNull("without $key", partial.toWatchSubAlert())
        }
    }
}
