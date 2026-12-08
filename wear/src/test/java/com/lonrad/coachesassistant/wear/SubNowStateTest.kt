package com.lonrad.coachesassistant.wear

import com.lonrad.coachesassistant.data.SubNowRequest
import com.lonrad.coachesassistant.data.SubNowResult
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SubNowStateTest {
    private val request = SubNowRequest(gameId = 1L, playerOnId = 2L, playerOffId = 3L)
    private val earlier = SubNowRequest(gameId = 1L, playerOnId = 4L, playerOffId = 5L)

    @Before
    fun setUp() {
        SubNowState.reset()
    }

    @Test
    fun theAnswerSaysWhetherTheSubWasMade() {
        SubNowState.sending(request)
        SubNowState.sent(request, reached = true)
        assertEquals(SubNowStatus.Sending(request), SubNowState.status.value) // still waiting

        SubNowState.answered(SubNowResult(request, made = false))
        assertEquals(SubNowStatus.NotMade, SubNowState.status.value)

        SubNowState.sending(request)
        SubNowState.answered(SubNowResult(request, made = true))
        assertEquals(SubNowStatus.Made, SubNowState.status.value)
    }

    @Test
    fun aSendThatFailsSaysThePhoneIsntReachable() {
        SubNowState.sending(request)
        SubNowState.sent(request, reached = false)
        assertEquals(SubNowStatus.NotReachable, SubNowState.status.value)
    }

    @Test
    fun noAnswerInTimeSaysSo_butALateOneStillCounts() {
        SubNowState.sending(request)
        SubNowState.timedOut(request)
        assertEquals(SubNowStatus.NoAnswer(request), SubNowState.status.value)

        SubNowState.answered(SubNowResult(request, made = true))
        assertEquals(SubNowStatus.Made, SubNowState.status.value)
    }

    @Test
    fun anAnswerToAnEarlierRequestDoesntOverwriteTheCurrentOne() {
        SubNowState.sending(request)
        SubNowState.answered(SubNowResult(earlier, made = true))
        SubNowState.timedOut(earlier)
        assertEquals(SubNowStatus.Sending(request), SubNowState.status.value)
    }
}
