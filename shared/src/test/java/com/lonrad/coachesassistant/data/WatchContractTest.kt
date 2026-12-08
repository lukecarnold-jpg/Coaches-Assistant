package com.lonrad.coachesassistant.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun subAlertExpiresAfterItsMaxAge() {
        val alert = WatchSubAlert(1L, 2L, 3L, "Sam", "Kit", 0L, 0L, publishedAtMillis = 1_000L)
        assertFalse(alert.isExpired(1_000L + WatchSubAlert.MAX_AGE_MILLIS - 1))
        assertTrue(alert.isExpired(1_000L + WatchSubAlert.MAX_AGE_MILLIS))
    }
}
