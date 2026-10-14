package com.lonrad.coachesassistant.ui

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.lonrad.coachesassistant.data.SubNowRequest
import com.lonrad.coachesassistant.data.WatchPaths
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Makes the swap a watch asks for with its Sub now action; see WatchSubAlerts. */
class WatchSubNowService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != WatchPaths.SUB_NOW) return
        val request = SubNowRequest.decode(event.data) ?: return
        val appContext = applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            SubReminders.makeSwap(appContext, request.gameId, request.playerOnId, request.playerOffId)
        }
    }
}
