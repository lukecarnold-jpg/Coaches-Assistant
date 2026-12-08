package com.lonrad.coachesassistant.wear

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import com.lonrad.coachesassistant.data.WatchPaths

/**
 * Receives substitution alerts from the phone, even when the watch app isn't open: each new alert
 * updates [SubAlertState] and shows a notification, and the phone deleting the alert clears both.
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
                    SubAlertNotifier.show(this, alert)
                }

                DataEvent.TYPE_DELETED -> {
                    SubAlertState.set(null)
                    SubAlertNotifier.cancel(this)
                }
            }
        }
    }
}
