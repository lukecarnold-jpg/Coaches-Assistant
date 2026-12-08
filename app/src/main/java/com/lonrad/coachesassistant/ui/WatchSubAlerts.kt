package com.lonrad.coachesassistant.ui

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.lonrad.coachesassistant.data.WatchKeys
import com.lonrad.coachesassistant.data.WatchPaths
import com.lonrad.coachesassistant.data.displayLabel

/**
 * Sends substitution alerts to a paired watch over the Wear Data Layer. The alert is a data item
 * the watch shows, which the phone deletes when the suggestion goes away. Alerts follow the same
 * check as the phone's notifications (see SubReminders.check), so they're sent only while sub
 * notifications are on.
 */
object WatchSubAlerts {
    fun publish(context: Context, gameId: Long, suggestion: SubSuggestion) {
        val request = PutDataMapRequest.create(WatchPaths.SUB_ALERT).run {
            dataMap.putLong(WatchKeys.GAME_ID, gameId)
            dataMap.putLong(WatchKeys.PLAYER_OFF_ID, suggestion.playerOff.player.id)
            dataMap.putLong(WatchKeys.PLAYER_ON_ID, suggestion.playerOn.player.id)
            dataMap.putString(WatchKeys.PLAYER_OFF_NAME, suggestion.playerOff.player.displayLabel())
            dataMap.putString(WatchKeys.PLAYER_ON_NAME, suggestion.playerOn.player.displayLabel())
            dataMap.putLong(WatchKeys.OFF_AHEAD_MILLIS, suggestion.offAheadMillis)
            dataMap.putLong(WatchKeys.ON_BEHIND_MILLIS, suggestion.onBehindMillis)
            dataMap.putLong(WatchKeys.PUBLISHED_AT, System.currentTimeMillis())
            asPutDataRequest().setUrgent()
        }
        Wearable.getDataClient(context).putDataItem(request)
    }

    fun clear(context: Context) {
        val uri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME).path(WatchPaths.SUB_ALERT).build()
        Wearable.getDataClient(context).deleteDataItems(uri)
    }
}
