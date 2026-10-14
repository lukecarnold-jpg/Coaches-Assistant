package com.lonrad.coachesassistant.wear

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.wearable.Wearable
import com.lonrad.coachesassistant.data.SubNowRequest
import com.lonrad.coachesassistant.data.WatchPaths

/** Sends the swap an alert suggests to the phone, which makes it. */
object SubNow {
    /** Calls [onDone] with whether the request reached a connected phone. */
    fun send(context: Context, request: SubNowRequest, onDone: (sent: Boolean) -> Unit) {
        val appContext = context.applicationContext
        Wearable.getNodeClient(appContext).connectedNodes
            .addOnSuccessListener { nodes ->
                val messages = Wearable.getMessageClient(appContext)
                nodes.forEach { node -> messages.sendMessage(node.id, WatchPaths.SUB_NOW, request.encode()) }
                onDone(nodes.isNotEmpty())
            }
            .addOnFailureListener { onDone(false) }
    }
}

/** The notification's Sub now action; sends the request, then clears the notification. */
class SubNowReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val request = SubAlertNotifier.requestFrom(intent) ?: return
        val pending = goAsync()
        SubNow.send(context, request) { sent ->
            if (sent) SubAlertNotifier.cancel(context)
            pending.finish()
        }
    }
}
