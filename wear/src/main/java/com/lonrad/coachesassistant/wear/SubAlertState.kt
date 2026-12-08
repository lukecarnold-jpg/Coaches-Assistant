package com.lonrad.coachesassistant.wear

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.lonrad.coachesassistant.data.WatchKeys
import com.lonrad.coachesassistant.data.WatchPaths
import com.lonrad.coachesassistant.data.WatchSubAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The substitution alert the phone has published, or null when none is due. */
object SubAlertState {
    private val _alert = MutableStateFlow<WatchSubAlert?>(null)
    val alert: StateFlow<WatchSubAlert?> = _alert.asStateFlow()

    /** Sets the alert the phone published; one past its age limit counts as none. */
    fun set(alert: WatchSubAlert?) {
        _alert.value = alert?.takeUnless { it.isExpired(System.currentTimeMillis()) }
    }

    /**
     * Reads the alert the phone last published. The listener service keeps [alert] up to date
     * while the watch runs, but the app can start after the alert arrived, so it asks too.
     */
    fun refresh(context: Context) {
        val uri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME).path(WatchPaths.SUB_ALERT).build()
        Wearable.getDataClient(context).getDataItems(uri).addOnSuccessListener { items ->
            try {
                val item = items.firstOrNull()
                set(item?.let { DataMapItem.fromDataItem(it).dataMap.toWatchSubAlert() })
            } finally {
                items.release()
            }
        }
    }
}

/** Reads an alert from its data item; null if any field is missing. */
fun DataMap.toWatchSubAlert(): WatchSubAlert? {
    val keys = listOf(
        WatchKeys.GAME_ID,
        WatchKeys.PLAYER_OFF_ID,
        WatchKeys.PLAYER_ON_ID,
        WatchKeys.PLAYER_OFF_NAME,
        WatchKeys.PLAYER_ON_NAME,
        WatchKeys.OFF_AHEAD_MILLIS,
        WatchKeys.ON_BEHIND_MILLIS,
        WatchKeys.PUBLISHED_AT,
    )
    if (keys.any { !containsKey(it) }) return null
    return WatchSubAlert(
        gameId = getLong(WatchKeys.GAME_ID),
        playerOffId = getLong(WatchKeys.PLAYER_OFF_ID),
        playerOnId = getLong(WatchKeys.PLAYER_ON_ID),
        playerOffName = getString(WatchKeys.PLAYER_OFF_NAME).orEmpty(),
        playerOnName = getString(WatchKeys.PLAYER_ON_NAME).orEmpty(),
        offAheadMillis = getLong(WatchKeys.OFF_AHEAD_MILLIS),
        onBehindMillis = getLong(WatchKeys.ON_BEHIND_MILLIS),
        publishedAtMillis = getLong(WatchKeys.PUBLISHED_AT),
    )
}
