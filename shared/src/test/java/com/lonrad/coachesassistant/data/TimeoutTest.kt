package com.lonrad.coachesassistant.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TimeoutTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: GameRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = GameRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun newGame(periodCount: Int): Long =
        repository.createGame(sport = Sport.BASKETBALL, title = "Test", opponent = "Rivals", periodCount = periodCount)

    private suspend fun timeoutEvents(gameId: Long) =
        repository.getEvents(gameId).filter { it.type == EventType.TIMEOUT.name }

    @Test
    fun callTimeout_logsATimeout_andStopsARunningClock() = runBlocking {
        val gameId = newGame(periodCount = 4)
        repository.toggleTimer(gameId)
        assertNotNull(repository.getGame(gameId)!!.timerLastStartedAt)

        assertNotNull(repository.callTimeout(gameId, timeoutsPerHalf = 2))

        assertNull(repository.getGame(gameId)!!.timerLastStartedAt)
        assertEquals(1, timeoutEvents(gameId).size)
    }

    @Test
    fun callTimeout_isRefusedOnceTheHalfsAllowanceIsUsed() = runBlocking {
        val gameId = newGame(periodCount = 4)

        assertNotNull(repository.callTimeout(gameId, timeoutsPerHalf = 2))
        assertNotNull(repository.callTimeout(gameId, timeoutsPerHalf = 2))
        assertNull(repository.callTimeout(gameId, timeoutsPerHalf = 2))

        assertEquals(2, timeoutEvents(gameId).size)
    }

    @Test
    fun callTimeout_allowanceResetsAtTheNextHalf_notAtEachQuarter() = runBlocking {
        val gameId = newGame(periodCount = 4)
        repository.callTimeout(gameId, timeoutsPerHalf = 2)
        repository.callTimeout(gameId, timeoutsPerHalf = 2)

        repository.advancePeriod(gameId) // Quarter 2, still the first half
        assertNull(repository.callTimeout(gameId, timeoutsPerHalf = 2))

        repository.advancePeriod(gameId) // Quarter 3, the second half
        assertNotNull(repository.callTimeout(gameId, timeoutsPerHalf = 2))

        assertEquals(3, timeoutEvents(gameId).size)
    }

    @Test
    fun callTimeout_twoPeriodGame_resetsAtTheSecondPeriod() = runBlocking {
        val gameId = newGame(periodCount = 2)
        repository.callTimeout(gameId, timeoutsPerHalf = 1)
        assertNull(repository.callTimeout(gameId, timeoutsPerHalf = 1))

        repository.advancePeriod(gameId)
        assertNotNull(repository.callTimeout(gameId, timeoutsPerHalf = 1))
    }

    @Test
    fun callTimeout_isRefusedOnceTheGameIsFinished() = runBlocking {
        val gameId = newGame(periodCount = 4)
        repository.endGame(gameId)

        assertNull(repository.callTimeout(gameId, timeoutsPerHalf = 2))
        assertTrue(timeoutEvents(gameId).isEmpty())
    }

    @Test
    fun timeoutsCalledInCurrentHalf_countsOnlyThisHalf() = runBlocking {
        val gameId = newGame(periodCount = 4)
        repository.callTimeout(gameId, timeoutsPerHalf = 2)
        repository.advancePeriod(gameId)
        repository.advancePeriod(gameId)
        repository.callTimeout(gameId, timeoutsPerHalf = 2)

        val events = repository.getEvents(gameId)
        val game = database.gameDao().getById(gameId)!!
        assertEquals(1, events.timeoutsCalledInCurrentHalf(game)) // Quarter 3: only the second half's timeout
        assertEquals(1, events.timeoutsCalledInCurrentHalf(game.copy(currentPeriod = 1))) // Quarter 1: the first half's
    }

    @Test
    fun halfOfPeriod_splitsTwoHalvesOrFourQuarters() {
        assertEquals(0, halfOfPeriod(period = 1, periodCount = 2))
        assertEquals(1, halfOfPeriod(period = 2, periodCount = 2))
        assertEquals(0, halfOfPeriod(period = 2, periodCount = 4))
        assertEquals(1, halfOfPeriod(period = 3, periodCount = 4))
        assertEquals(1, halfOfPeriod(period = 4, periodCount = 4))
    }

    @Test
    fun deletingEventsMidGame_restartsThePeriod_soTheHalfAllowanceStillApplies() = runBlocking {
        val gameId = newGame(periodCount = 4)
        repository.advancePeriod(gameId)
        repository.advancePeriod(gameId)
        repository.clearSelectedData(Sport.BASKETBALL, players = false, games = false, events = true)
        assertEquals(1, database.gameDao().getById(gameId)!!.currentPeriod)

        assertNotNull(repository.callTimeout(gameId, timeoutsPerHalf = 2))
        assertNotNull(repository.callTimeout(gameId, timeoutsPerHalf = 2))
        assertNull(repository.callTimeout(gameId, timeoutsPerHalf = 2))
    }

    @Test
    fun eventPeriods_followRecordingOrder_evenIfTheClockWasSetBack() {
        // The phone's clock went back after the period change, so this timeout has an earlier timestamp.
        val events = listOf(
            GameEventEntity(id = 1, gameId = 1, timestamp = 5_000, type = EventType.PERIOD_CHANGE.name, gameTimeMillis = 0),
            GameEventEntity(id = 2, gameId = 1, timestamp = 1_000, type = EventType.TIMEOUT.name, gameTimeMillis = 0),
        )
        assertEquals(2, eventPeriods(events).getValue(2))
    }

    @Test
    fun halfOfPeriod_threePeriodsGiveTwoHalves_notOneEachPeriod() {
        assertEquals(0, halfOfPeriod(period = 1, periodCount = 3))
        assertEquals(0, halfOfPeriod(period = 2, periodCount = 3))
        assertEquals(1, halfOfPeriod(period = 3, periodCount = 3))
    }
}
