package com.lonrad.coachesassistant.ui

import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.lonrad.coachesassistant.BuildConfig
import com.lonrad.coachesassistant.data.SubNowRequest
import com.lonrad.coachesassistant.data.SubNowResult
import com.lonrad.coachesassistant.data.WatchPaths
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.runBlocking

/**
 * Makes the swap a watch asks for with its Sub now action, then tells that watch whether it was
 * made (see SubNowResult); see WatchSubAlerts.
 */
class WatchSubNowService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != WatchPaths.SUB_NOW) return
        val request = SubNowRequest.decode(event.data) ?: return
        // This runs on a background thread, and Android may stop the service once it returns, so
        // the swap and the answer finish here rather than in work that could be cut off partway.
        val made = runBlocking {
            SubReminders.makeSwap(applicationContext, request.gameId, request.playerOnId, request.playerOffId)
        }
        val answer = Wearable.getMessageClient(this)
            .sendMessage(event.sourceNodeId, WatchPaths.SUB_NOW_RESULT, SubNowResult(request, made).encode())
        try {
            Tasks.await(answer, ANSWER_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        } catch (e: ExecutionException) {
            // The watch went out of range; it says the phone didn't answer.
            logSendFailure(e)
        } catch (e: TimeoutException) {
            logSendFailure(e)
        }
    }

    // A release build logs only the failure's type, like launchSafely.
    private fun logSendFailure(e: Exception) {
        val message = "Couldn't send the Sub now result to the watch"
        if (BuildConfig.DEBUG) Log.w(TAG, message, e) else Log.w(TAG, "$message: ${e.javaClass.simpleName}")
    }

    private companion object {
        const val TAG = "WatchSubNowService"
        const val ANSWER_TIMEOUT_SECONDS = 5L
    }
}
