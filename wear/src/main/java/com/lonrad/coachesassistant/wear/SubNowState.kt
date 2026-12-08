package com.lonrad.coachesassistant.wear

import com.lonrad.coachesassistant.data.SubNowRequest
import com.lonrad.coachesassistant.data.SubNowResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Where the last Sub now stands, from tapping it to the phone's answer. */
sealed interface SubNowStatus {
    /** Nothing sent since the current alert arrived. */
    data object Idle : SubNowStatus

    /** Sent, or being sent, and waiting for the phone's answer. */
    data class Sending(val request: SubNowRequest) : SubNowStatus

    /** The request couldn't reach the phone. */
    data object NotReachable : SubNowStatus

    /** The phone got the request but didn't answer in time; a late answer still replaces this. */
    data class NoAnswer(val request: SubNowRequest) : SubNowStatus

    /** The phone made the swap. */
    data object Made : SubNowStatus

    /** The phone didn't make it: the lineup changed there since the alert. */
    data object NotMade : SubNowStatus
}

/**
 * The last Sub now's progress, for the screen to show. Each step names the request it's for, so a
 * late answer to an earlier request doesn't overwrite a newer one.
 */
object SubNowState {
    /** How long the screen waits for the phone's answer before saying it didn't come. */
    const val ANSWER_TIMEOUT_MILLIS = 10_000L

    private val _status = MutableStateFlow<SubNowStatus>(SubNowStatus.Idle)
    val status: StateFlow<SubNowStatus> = _status.asStateFlow()

    /** Whether the app's screen is showing, so a result there needs no notification. */
    @Volatile
    var screenShowing = false

    fun sending(request: SubNowRequest) {
        _status.value = SubNowStatus.Sending(request)
    }

    /** The send finished: only a failed one changes anything, since the answer is still to come. */
    fun sent(request: SubNowRequest, reached: Boolean) {
        if (!reached) whileSending(request) { SubNowStatus.NotReachable }
    }

    fun answered(result: SubNowResult) {
        val next = if (result.made) SubNowStatus.Made else SubNowStatus.NotMade
        _status.update { current ->
            val waitingFor = when (current) {
                is SubNowStatus.Sending -> current.request
                is SubNowStatus.NoAnswer -> current.request
                else -> null
            }
            if (waitingFor == result.request) next else current
        }
    }

    fun timedOut(request: SubNowRequest) {
        whileSending(request) { SubNowStatus.NoAnswer(request) }
    }

    /** A new alert arrived, so the last Sub now's outcome no longer applies. */
    fun reset() {
        _status.value = SubNowStatus.Idle
    }

    private fun whileSending(request: SubNowRequest, next: () -> SubNowStatus) {
        _status.update { current -> if (current == SubNowStatus.Sending(request)) next() else current }
    }
}
