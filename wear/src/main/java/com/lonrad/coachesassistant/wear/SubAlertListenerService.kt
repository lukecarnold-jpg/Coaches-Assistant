package com.lonrad.coachesassistant.wear

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.lonrad.coachesassistant.data.SubNowResult
import com.lonrad.coachesassistant.data.WatchPaths

/**
 * Receives substitution alerts from the phone, even when the watch app isn't open: each new alert
 * updates [SubAlertState] and shows a notification, and the phone deleting the alert clears both.
 * Also receives the phone's answer to a Sub now, which buzzes and, if the swap wasn't made and the
 * screen isn't showing, says so in a notification.
 */
class SubAlertListenerService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        for (event in events) {
            if (event.dataItem.uri.path != WatchPaths.SUB_ALERT) continue
            when (event.type) {
                DataEvent.TYPE_CHANGED -> {
                    val alert = DataMapItem.fromDataItem(event.dataItem).dataMap.toWatchSubAlert()
                        ?.takeUnless { it.isExpired(System.currentTimeMillis()) }
                        ?: continue
                    SubAlertState.set(alert)
                    SubNowState.reset()
                    SubAlertNotifier.cancelNotMade(this)
                    SubAlertNotifier.show(this, alert)
                }

                DataEvent.TYPE_DELETED -> {
                    SubAlertState.set(null)
                    SubAlertNotifier.cancel(this)
                }
            }
        }
    }

    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != WatchPaths.SUB_NOW_RESULT) return
        val result = SubNowResult.decode(event.data) ?: return
        SubNowState.answered(result)
        SubAlertNotifier.buzz(this, made = result.made)
        if (!result.made && !SubNowState.screenShowing) SubAlertNotifier.showNotMade(this)
    }
}
