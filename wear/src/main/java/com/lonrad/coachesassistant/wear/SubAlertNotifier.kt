package com.lonrad.coachesassistant.wear

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.lonrad.coachesassistant.data.SubNowRequest
import com.lonrad.coachesassistant.data.WatchSubAlert
import com.lonrad.coachesassistant.data.formatDuration

/** The watch's notification for a substitution alert, with a Sub now action. */
object SubAlertNotifier {
    private const val CHANNEL_ID = "sub_alerts"
    private const val NOTIFICATION_ID = 1
    private const val NOT_MADE_NOTIFICATION_ID = 2
    private const val EXTRA_GAME_ID = "game_id"
    private const val EXTRA_PLAYER_ON = "player_on"
    private const val EXTRA_PLAYER_OFF = "player_off"

    fun show(context: Context, alert: WatchSubAlert) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        ensureChannel(context)
        val text = context.getString(
            R.string.sub_off_line,
            alert.playerOffName,
            formatDuration(alert.offAheadMillis),
        ) + "\n" + context.getString(
            R.string.sub_on_line,
            alert.playerOnName,
            formatDuration(alert.onBehindMillis),
        )
        val subNow = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, SubNowReceiver::class.java)
                .putExtra(EXTRA_GAME_ID, alert.gameId)
                .putExtra(EXTRA_PLAYER_ON, alert.playerOnId)
                .putExtra(EXTRA_PLAYER_OFF, alert.playerOffId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_game_clock)
            .setContentTitle(context.getString(R.string.sub_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
            // Goes away with the alert's age limit, in case the phone can't delete it.
            .setTimeoutAfter((alert.expiresAtMillis - System.currentTimeMillis()).coerceAtLeast(1L))
            .addAction(0, context.getString(R.string.sub_now), subNow)
            .build()
        @Suppress("MissingPermission") // checked above: notifications are enabled
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    /**
     * Says a Sub now wasn't made, for when the screen isn't showing to say it. It has its own ID,
     * since the phone also deletes the alert, which cancels the alert's notification.
     */
    fun showNotMade(context: Context) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        ensureChannel(context)
        val text = context.getString(R.string.sub_not_made)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_game_clock)
            .setContentTitle(context.getString(R.string.sub_not_made_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
            .setSilent(true) // buzz() has already signalled it
            .build()
        @Suppress("MissingPermission") // checked above: notifications are enabled
        NotificationManagerCompat.from(context).notify(NOT_MADE_NOTIFICATION_ID, notification)
    }

    fun cancelNotMade(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOT_MADE_NOTIFICATION_ID)
    }

    /** The phone's answer to a Sub now, felt on the wrist: one tap if made, two if not. */
    fun buzz(context: Context, made: Boolean) {
        val effect = if (made) VibrationEffect.EFFECT_CLICK else VibrationEffect.EFFECT_DOUBLE_CLICK
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION") // VibratorManager replaces it from Android 12
            context.getSystemService(Vibrator::class.java)
        }
        vibrator.vibrate(VibrationEffect.createPredefined(effect))
    }

    /** The request in a Sub now action's intent, or null if it doesn't carry one. */
    fun requestFrom(intent: Intent): SubNowRequest? {
        val gameId = intent.getLongExtra(EXTRA_GAME_ID, -1L).takeIf { it >= 0 } ?: return null
        val playerOn = intent.getLongExtra(EXTRA_PLAYER_ON, -1L).takeIf { it >= 0 } ?: return null
        val playerOff = intent.getLongExtra(EXTRA_PLAYER_OFF, -1L).takeIf { it >= 0 } ?: return null
        return SubNowRequest(gameId = gameId, playerOnId = playerOn, playerOffId = playerOff)
    }

    /** Tapping a notification opens the alert screen, which shows the alert and the last Sub now. */
    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )

    private fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.sub_alerts_channel),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.sub_alerts_channel_description)
            enableVibration(true)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
