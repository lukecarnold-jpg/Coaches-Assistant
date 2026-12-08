package com.lonrad.coachesassistant.ui

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.lonrad.coachesassistant.data.SubNowRequest
import com.lonrad.coachesassistant.data.WatchPaths
import kotlinx.coroutines.runBlocking

/** Makes the swap a watch asks for with its Sub now action; see WatchSubAlerts. */
class WatchSubNowService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != WatchPaths.SUB_NOW) return
        val request = SubNowRequest.decode(event.data) ?: return
        // This runs on a background thread, and Android may stop the service once it returns, so
        // the swap finishes here rather than in a coroutine that could be cut off partway.
        runBlocking {
            SubReminders.makeSwap(applicationContext, request.gameId, request.playerOnId, request.playerOffId)
        }
    }
}
