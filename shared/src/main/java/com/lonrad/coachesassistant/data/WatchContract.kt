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
}

/** A substitution due now, as the watch shows it. Names are as the phone displays them. */
data class WatchSubAlert(
    val gameId: Long,
    val playerOffId: Long,
    val playerOnId: Long,
    val playerOffName: String,
    val playerOnName: String,
    val offAheadMillis: Long,
    val onBehindMillis: Long,
)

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
