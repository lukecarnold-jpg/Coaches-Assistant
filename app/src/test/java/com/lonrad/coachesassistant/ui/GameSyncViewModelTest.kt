package com.lonrad.coachesassistant.ui

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.lonrad.coachesassistant.data.AppDatabase
import com.lonrad.coachesassistant.data.GameRepository
import com.lonrad.coachesassistant.data.PlayerEntity
import com.lonrad.coachesassistant.data.Sport
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** [GameSyncViewModel] following every sport's games, against a real in-memory database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GameSyncViewModelTest {

    private val application = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var database: AppDatabase
    private lateinit var repository: GameRepository
    private lateinit var gameDay: GameDayMode

    @Before
    fun setUp() {
        shadowOf(application.getSystemService(NotificationManager::class.java)).setNotificationPolicyAccessGranted(true)
        database = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java).allowMainThreadQueries().build()
        repository = GameRepository(database)
        val prefs = application.getSharedPreferences("game_sync_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        gameDay = GameDayMode(application, prefs)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun awaitUntil(condition: () -> Boolean) {
        repeat(200) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(10)
        }
        throw AssertionError("Timed out waiting")
    }

    @Test
    fun deletingTheGameDayGame_turnsGameDayModeOff_inWhicheverSport() {
        val soccerGame = runBlocking { repository.createGame(Sport.SOCCER, "Round 1", "Rovers") }
        val basketballGame = runBlocking { repository.createGame(Sport.BASKETBALL, "Round 1", "Hawks") }
        gameDay.start(soccerGame)
        GameSyncViewModel(application, repository, gameDay)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(soccerGame, gameDay.activeGameId.value) // still being played

        runBlocking { repository.deleteGame(basketballGame) }
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(soccerGame, gameDay.activeGameId.value) // another game going doesn't matter

        runBlocking { repository.deleteGame(soccerGame) }
        awaitUntil { gameDay.activeGameId.value == null }
    }

    @Test
    fun endingAGame_clearsItsSubAlert_butNotAnotherGames() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val notifications = shadowOf(application.getSystemService(NotificationManager::class.java))
        fun stat(id: Long, onCourt: Boolean) = PlayerGameStat(
            player = PlayerEntity(id = id, name = "P$id", jerseyNumber = id.toInt()),
            points = 0, fouls = 0, mvpVotes = 0, timesSubbedOff = 0, onCourt = onCourt,
            currentShiftTimeMillis = 0L, currentBenchTimeMillis = 0L, shiftStartGameTimeMillis = null, totalTimeMillis = 0L,
        )
        val suggestion = SubSuggestion(stat(4, onCourt = true), stat(7, onCourt = false), 150_000L, 130_000L)
        val game = runBlocking { repository.createGame(Sport.BASKETBALL, "Round 1", "Hawks") }
        val otherGame = runBlocking { repository.createGame(Sport.SOCCER, "Round 1", "Rovers") }
        SubReminders.notify(application, game, suggestion)
        GameSyncViewModel(application, repository, gameDay)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, notifications.allNotifications.count { it.channelId == "sub_reminders" })

        runBlocking { repository.endGame(otherGame) }
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, notifications.allNotifications.count { it.channelId == "sub_reminders" })

        runBlocking { repository.endGame(game) }
        awaitUntil { notifications.allNotifications.none { it.channelId == "sub_reminders" } }
        assertTrue(notifications.allNotifications.none { it.channelId == "sub_reminders" })
    }
}
