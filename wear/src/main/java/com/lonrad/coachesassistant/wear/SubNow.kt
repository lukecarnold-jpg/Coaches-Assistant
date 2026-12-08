package com.lonrad.coachesassistant.wear

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Wearable
import com.lonrad.coachesassistant.data.SubNowRequest
import com.lonrad.coachesassistant.data.WatchCapabilities
import com.lonrad.coachesassistant.data.WatchPaths

/** Sends the swap an alert suggests to the phone, which makes it. */
object SubNow {
    /**
     * Calls [onDone] with whether the request reached the phone. It goes only to a reachable device
     * with the phone app (see WatchCapabilities), preferring one connected directly over one reached
     * through the cloud. Reaching it means the phone has the request, not that the swap was made: the
     * alert going away shows that.
     */
    fun send(context: Context, request: SubNowRequest, onDone: (sent: Boolean) -> Unit) {
        val appContext = context.applicationContext
        Wearable.getCapabilityClient(appContext)
            .getCapability(WatchCapabilities.SUB_NOW, CapabilityClient.FILTER_REACHABLE)
            .onSuccessTask { capability ->
                val phone = capability.nodes.firstOrNull { it.isNearby } ?: capability.nodes.firstOrNull()
                    ?: throw IllegalStateException("No reachable phone with the app")
                Wearable.getMessageClient(appContext).sendMessage(phone.id, WatchPaths.SUB_NOW, request.encode())
            }
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }
}

/**
 * The notification's Sub now action; sends the request, then clears the notification. The phone's
 * answer comes to SubAlertListenerService.
 */
class SubNowReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val request = SubAlertNotifier.requestFrom(intent) ?: return
        val pending = goAsync()
        SubNowState.sending(request)
        SubNow.send(context, request) { sent ->
            SubNowState.sent(request, sent)
            if (sent) SubAlertNotifier.cancel(context)
            pending.finish()
        }
    }
}
