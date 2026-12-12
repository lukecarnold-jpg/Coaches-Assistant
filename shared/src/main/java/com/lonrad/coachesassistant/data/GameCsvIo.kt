package com.lonrad.coachesassistant.data

import android.content.ContentResolver
import android.content.res.Resources
import android.net.Uri
import androidx.room.withTransaction
import com.lonrad.coachesassistant.shared.R
import java.io.Writer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** How a roster CSV import went: players added, and players skipped as already on the roster. */
data class RosterImportResult(val added: Int, val skipped: Int)

/**
 * CSV/TXT import and export for rosters, games, and coaching notes. Split out of
 * [GameRepository] so that class stays focused on transactional game-state changes, and so
 * the pure formatting/parsing helpers below can be unit tested without a database.
 */
class GameCsvIo(private val database: AppDatabase) {
    private val playerDao = database.playerDao()
    private val gameDao = database.gameDao()
    private val gameEventDao = database.gameEventDao()
    private val cricketDao = database.cricketDao()

    suspend fun exportPlayersCsv(contentResolver: ContentResolver, uri: Uri, sport: Sport) {
        withContext(Dispatchers.IO) {
            val players = playerDao.getAllBySport(sport.name)

            contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.appendLine("id,name,jerseyNumber,position")

                players.forEach { player ->
                    writer.appendLine(
                        listOf(
                            player.id.toString(),
                            // Import reads the file line by line, so a line break in a name would split the row.
                            escapeCsv(player.name.replace(LINE_BREAKS, " ")),
                            player.jerseyNumber?.toString().orEmpty(),
                            escapeCsv(player.position.orEmpty()),
                        ).joinToString(","),
                    )
                }
            } ?: throw UserFacingException(R.string.export_file_unopenable)
        }
    }

    /**
     * Adds the players in a roster CSV (`id,name,jerseyNumber[,position]`; the id is ignored) to
     * [sport]'s roster. Players already on the roster (same name, ignoring case, and number) are
     * skipped, as are repeats within the file, so re-importing a file doesn't duplicate anyone. A
     * position is kept only if it's one of [allowedPositions] (the sport's squad positions), since a
     * CSV may come from another sport. Files from before the position column still import.
     */
    suspend fun importPlayersCsv(
        contentResolver: ContentResolver,
        uri: Uri,
        sport: Sport,
        allowedPositions: Collection<String> = emptyList(),
    ): RosterImportResult = withContext(Dispatchers.IO) {
        val lines = contentResolver.openInputStream(uri)?.use { it.readTextUpTo(MAX_CSV_BYTES).lines() }
            ?: throw UserFacingException(R.string.import_file_unopenable)
        // Skip header if present
        val rows = lines.drop(if (lines.firstOrNull()?.contains("name", ignoreCase = true) == true) 1 else 0)

        database.withTransaction {
            val onRoster = playerDao.getAllBySport(sport.name).map { rosterKey(it.name, it.jerseyNumber) }.toMutableSet()
            var added = 0
            var skipped = 0
            for (line in rows) {
                if (line.isBlank()) continue
                val parts = parseCsvLine(line).map { unescapeCsvFormula(it.trim().removeSurrounding("\"")) }
                val name = parts.getOrNull(1).orEmpty()
                if (name.isBlank()) continue
                val jersey = parts.getOrNull(2)?.toIntOrNull()
                if (!onRoster.add(rosterKey(name, jersey))) {
                    skipped++
                    continue
                }
                playerDao.insert(
                    PlayerEntity(
                        name = name,
                        jerseyNumber = jersey,
                        sport = sport.name,
                        position = parts.getOrNull(3)?.takeIf { it in allowedPositions },
                    ),
                )
                added++
            }
            RosterImportResult(added = added, skipped = skipped)
        }
    }

    private fun rosterKey(name: String, jerseyNumber: Int?) = name.trim().lowercase() to jerseyNumber

    companion object {
        /** A roster is a few hundred rows; this only stops a wrong file from exhausting memory. */
        const val MAX_CSV_BYTES = 8 * 1024 * 1024
    }

    suspend fun exportGameCsv(contentResolver: ContentResolver, gameId: Long, uri: Uri) {
        withContext(Dispatchers.IO) {
            val game = gameDao.getById(gameId) ?: throw UserFacingException(R.string.game_not_found)
            val players = playerDao.getAll().associateBy { it.id }
            if (Sport.entries.firstOrNull { it.name == game.sport }?.usesScorecards == true) {
                contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                    writeCricketCsv(writer, game, players, cricketDao.getScorecards(gameId), cricketDao.getField(gameId))
                } ?: throw UserFacingException(R.string.export_file_unopenable)
                return@withContext
            }
            val events = gameEventDao.getByGame(gameId)

            contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.appendLine(
                    "gameId,gameTitle,opponent,createdAt,teamScoreAtExport,gameNotes,eventId,eventTimestamp,eventGameTime,eventType,playerName,playerNumber,relatedPlayerName,relatedPlayerNumber,points,note",
                )

                if (events.isEmpty()) {
                    writer.appendLine(
                        listOf(
                            game.id.toString(),
                            escapeCsv(game.title),
                            escapeCsv(game.opponent),
                            escapeCsv(formatDate(game.createdAt)),
                            game.teamScore.toString(),
                            escapeCsv(game.notes),
                            "",
                            "",
                            "",
                            "",
                            "",
                            "",
                            "",
                            "",
                            "",
                            "",
                        ).joinToString(","),
                    )
                } else {
                    events.forEach { event ->
                        val player = event.playerId?.let(players::get)
                        val relatedPlayer = event.relatedPlayerId?.let(players::get)
                        val eventNote = when (EventType.fromRaw(event.type)) {
                            EventType.START_LINEUP -> lineupNoteToNames(event.note, players)
                            else -> event.note
                        }

                        writer.appendLine(
                            listOf(
                                game.id.toString(),
                                escapeCsv(game.title),
                                escapeCsv(game.opponent),
                                escapeCsv(formatDate(game.createdAt)),
                                game.teamScore.toString(),
                                escapeCsv(game.notes),
                                event.id.toString(),
                                escapeCsv(formatDate(event.timestamp)),
                                formatDuration(event.gameTimeMillis, Locale.ROOT),
                                escapeCsv(event.type),
                                escapeCsv(player?.name.orEmpty()),
                                player?.jerseyNumber?.toString().orEmpty(),
                                escapeCsv(relatedPlayer?.name.orEmpty()),
                                relatedPlayer?.jerseyNumber?.toString().orEmpty(),
                                if ((event.points == 0) && (EventType.fromRaw(event.type) != EventType.FOUL)) "" else event.points.toString(),
                                escapeCsv(eventNote),
                            ).joinToString(","),
                        )
                    }
                }
            } ?: throw UserFacingException(R.string.export_file_unopenable)
        }
    }

    /**
     * A cricket game as CSV: the game and both teams' scores on every row, then one row per player
     * with a scorecard or field position, in roster order.
     */
    private fun writeCricketCsv(
        writer: Writer,
        game: GameEntity,
        players: Map<Long, PlayerEntity>,
        scorecards: List<CricketScorecardEntity>,
        field: List<CricketFieldPositionEntity>,
    ) {
        val (runs, wickets) = cricketTotals(game, scorecards)
        val cardsByPlayer = scorecards.associateBy { it.playerId }
        val positionByPlayer = field.associate { it.playerId to CricketPosition.fromRaw(it.position)?.displayName.orEmpty() }
        val playerIds = (scorecards.mapNotNull { it.playerId } + field.map { it.playerId }).distinct()
            .sortedWith(compareBy({ players[it]?.jerseyNumber ?: Int.MAX_VALUE }, { players[it]?.name.orEmpty() }))
        writer.appendLine(
            "gameId,gameTitle,opponent,createdAt,ourRuns,ourWickets,extras,theirRuns,theirWickets,gameNotes," +
                "playerName,playerNumber,howOut,runs,ballsFaced,fours,sixes,overs,maidens,runsConceded,wickets,catches,runOuts,stumpings,fieldPosition",
        )
        val gameColumns = listOf(
            game.id.toString(),
            escapeCsv(game.title),
            escapeCsv(game.opponent),
            escapeCsv(formatDate(game.createdAt)),
            runs.toString(),
            wickets.toString(),
            game.extras.toString(),
            game.opponentScore.toString(),
            game.opponentWickets.toString(),
            escapeCsv(game.notes),
        )
        // Scorecards whose player was deleted still count towards the totals; they're listed unnamed.
        val rows = playerIds.map { cardsByPlayer[it] to it } + scorecards.filter { it.playerId == null }.map { it to null }
        if (rows.isEmpty()) writer.appendLine((gameColumns + List(15) { "" }).joinToString(","))
        rows.forEach { (card, playerId) ->
            val player = playerId?.let(players::get)
            writer.appendLine(
                (
                    gameColumns + listOf(
                        escapeCsv(player?.name.orEmpty()),
                        player?.jerseyNumber?.toString().orEmpty(),
                        card?.howOut?.name.orEmpty(),
                        card?.runs?.toString().orEmpty(),
                        card?.ballsFaced?.toString().orEmpty(),
                        card?.fours?.toString().orEmpty(),
                        card?.sixes?.toString().orEmpty(),
                        card?.let { formatOvers(it.ballsBowled) }.orEmpty(),
                        card?.maidens?.toString().orEmpty(),
                        card?.runsConceded?.toString().orEmpty(),
                        card?.wickets?.toString().orEmpty(),
                        card?.catches?.toString().orEmpty(),
                        card?.runOuts?.toString().orEmpty(),
                        card?.stumpings?.toString().orEmpty(),
                        escapeCsv(playerId?.let(positionByPlayer::get).orEmpty()),
                    )
                    ).joinToString(","),
            )
        }
    }

    /** Writes the game's coaching notes under a short summary, labelled in the app's language from [resources]. */
    suspend fun exportGameNotesTxt(contentResolver: ContentResolver, resources: Resources, gameId: Long, uri: Uri) {
        withContext(Dispatchers.IO) {
            val game = gameDao.getById(gameId) ?: throw UserFacingException(R.string.game_not_found)
            contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.write(resources.getString(R.string.notes_file_game, game.title) + "\n")
                writer.write(resources.getString(R.string.notes_file_opponent, game.opponent) + "\n")
                writer.write(resources.getString(R.string.notes_file_date, formatDate(game.createdAt)) + "\n")
                writer.write(resources.getString(R.string.notes_file_score, game.teamScore, game.opponentScore, game.opponent) + "\n")
                writer.write("\n" + resources.getString(R.string.notes_file_heading) + "\n\n")
                writer.write(game.notes)
            } ?: throw UserFacingException(R.string.export_file_unopenable)
        }
    }
}

internal fun lineupNoteToNames(note: String, players: Map<Long, PlayerEntity>): String {
    val names = note.split(',')
        .asSequence()
        .mapNotNull { raw -> raw.trim().toLongOrNull() }
        .mapNotNull(players::get)
        .map(PlayerEntity::displayLabel)

    return names.joinToString(" | ")
}

/** A date for the exported files: always ASCII digits, so the files read the same on any phone. */
internal fun formatDate(timeMillis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)
    return formatter.format(Date(timeMillis))
}

/**
 * Minutes and seconds (00:00), how playing time and the game clock read everywhere: on the phone,
 * on the watch, and in CSV exports. Exports pass [Locale.ROOT] for ASCII digits.
 */
fun formatDuration(millis: Long, locale: Locale = Locale.getDefault()): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(locale, "%02d:%02d", minutes, seconds)
}

/**
 * Quotes [value] as a CSV field. A value a spreadsheet would treat as a formula (starting with `=`,
 * `+`, `-`, `@`, tab, or carriage return, e.g. a player named `=HYPERLINK(...)`) is prefixed with
 * `'` so it opens as text; [unescapeCsvFormula] undoes that on import.
 */
internal fun escapeCsv(value: String): String {
    val safe = if (value.firstOrNull() in FORMULA_TRIGGERS) "'$value" else value
    val escaped = safe.replace("\"", "\"\"")
    return "\"$escaped\""
}

/** Removes the `'` that [escapeCsv] puts in front of a formula-like value. */
internal fun unescapeCsvFormula(value: String): String =
    if (value.length >= 2 && value[0] == '\'' && value[1] in FORMULA_TRIGGERS) value.substring(1) else value

private val FORMULA_TRIGGERS = setOf('=', '+', '-', '@', '\t', '\r')

private val LINE_BREAKS = Regex("[\\r\\n]+")

internal fun parseCsvLine(line: String): List<String> {
    val result = mutableListOf<String>()
    var current = StringBuilder()
    var inQuotes = false

    var index = 0
    while (index < line.length) {
        val char = line[index]
        when {
            (char == '"') && inQuotes && (index + 1 < line.length) && (line[index + 1] == '"') -> {
                current.append('"')
                index++ // Skip the escaped quote partner.
            }

            char == '"' -> inQuotes = !inQuotes

            (char == ',') && !inQuotes -> {
                result.add(current.toString())
                current = StringBuilder()
            }

            else -> current.append(char)
        }
        index++
    }

    result.add(current.toString())
    return result
}
