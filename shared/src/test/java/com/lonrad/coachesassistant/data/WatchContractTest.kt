package com.lonrad.coachesassistant.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchContractTest {
    @Test
    fun subNowRequestRoundTrips() {
        val request = SubNowRequest(gameId = 42L, playerOnId = 7L, playerOffId = -1L)
        assertEquals(request, SubNowRequest.decode(request.encode()))
    }

    @Test
    fun subNowRequestRejectsBytesOfTheWrongLength() {
        assertNull(SubNowRequest.decode(ByteArray(23)))
        assertNull(SubNowRequest.decode(ByteArray(25)))
        assertNull(SubNowRequest.decode(ByteArray(0)))
    }
}
