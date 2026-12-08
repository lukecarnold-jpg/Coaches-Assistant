package com.lonrad.coachesassistant.data

import java.nio.ByteBuffer

/**
 * What the phone and the watch exchange over the Wear Data Layer for substitution alerts. The
 * phone computes each suggestion (see SubReminders); the watch shows it, and its Sub now action
 * sends the pair back so the phone makes the swap, since the phone holds the game.
 */
object WatchPaths {
    /** A data item holding a [WatchSubAlert]. The phone deletes it when the suggestion goes away. */
    const val SUB_ALERT = "/sub_alert"

    /** A message holding a [SubNowRequest], sent when the coach taps Sub now on the watch. */
    const val SUB_NOW = "/sub_now"

    /** A message holding a [SubNowResult], the phone's answer to a [SUB_NOW]. */
    const val SUB_NOW_RESULT = "/sub_now_result"
}

/**
 * Data Layer capabilities, which tell the watch which connected device is the phone with this app,
 * so it sends Sub now there and nowhere else. The phone app declares them in res/values/wear.xml.
 */
object WatchCapabilities {
    /** The phone app, which makes the swaps a watch's Sub now asks for. */
    const val SUB_NOW = "coaches_assistant_sub_now"
}

/** The keys a [WatchSubAlert] is stored under in its data item. */
object WatchKeys {
    const val GAME_ID = "gameId"
    const val PLAYER_OFF_ID = "playerOffId"
    const val PLAYER_ON_ID = "playerOnId"
    const val PLAYER_OFF_NAME = "playerOffName"
    const val PLAYER_ON_NAME = "playerOnName"
    const val OFF_AHEAD_MILLIS = "offAheadMillis"
    const val ON_BEHIND_MILLIS = "onBehindMillis"
    const val PUBLISHED_AT = "publishedAt"
}

/**
 * A substitution due now, as the watch shows it. Names are as the phone displays them, and
 * [publishedAtMillis] is wall-clock time on the phone.
 */
data class WatchSubAlert(
    val gameId: Long,
    val playerOffId: Long,
    val playerOnId: Long,
    val playerOffName: String,
    val playerOnName: String,
    val offAheadMillis: Long,
    val onBehindMillis: Long,
    val publishedAtMillis: Long,
) {
    val expiresAtMillis: Long get() = publishedAtMillis + MAX_AGE_MILLIS

    fun isExpired(nowMillis: Long): Boolean = nowMillis >= expiresAtMillis

    companion object {
        /**
         * How long the watch shows an alert. The phone deletes it when the suggestion goes away or
         * its game ends; this is a backstop for when it can't (Android stopped the app, or the
         * watch was out of range), long enough to outlast a halftime break.
         */
        const val MAX_AGE_MILLIS = 30 * 60 * 1000L
    }
}

/** The swap the watch asks the phone to make, as the message's bytes. */
data class SubNowRequest(val gameId: Long, val playerOnId: Long, val playerOffId: Long) {
    fun encode(): ByteArray = ByteBuffer.allocate(BYTES)
        .putLong(gameId)
        .putLong(playerOnId)
        .putLong(playerOffId)
        .array()

    companion object {
        private const val BYTES = 3 * java.lang.Long.BYTES

        /** The request in [bytes], or null if they aren't one (the wrong length). */
        fun decode(bytes: ByteArray): SubNowRequest? {
            if (bytes.size != BYTES) return null
            val buffer = ByteBuffer.wrap(bytes)
            return SubNowRequest(gameId = buffer.long, playerOnId = buffer.long, playerOffId = buffer.long)
        }
    }
}

/**
 * The phone's answer to a [SubNowRequest]: whether it [made] the swap. It isn't made when the
 * lineup changed after the alert was sent (the coach subbed on the phone, or ended the game).
 */
data class SubNowResult(val request: SubNowRequest, val made: Boolean) {
    fun encode(): ByteArray = request.encode() + byteArrayOf(if (made) 1 else 0)

    companion object {
        /** The result in [bytes], or null if they aren't one. */
        fun decode(bytes: ByteArray): SubNowResult? {
            if (bytes.isEmpty()) return null
            val request = SubNowRequest.decode(bytes.copyOf(bytes.size - 1)) ?: return null
            return when (bytes.last()) {
                1.toByte() -> SubNowResult(request, made = true)
                0.toByte() -> SubNowResult(request, made = false)
                else -> null
            }
        }
    }
}
