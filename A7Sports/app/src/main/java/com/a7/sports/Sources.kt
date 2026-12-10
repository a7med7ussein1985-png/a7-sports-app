package com.a7.sports

/**
 * The NEEDS SOURCE items sit behind these interfaces so the screen and the data layer exist while no free source
 * qualifies. Every implementation in this file answers "not available" and returns nothing. Nothing here invents data.
 */

/** One moment in a match: a goal, a card, a substitution. */
data class MatchEvent(val minute: Int, val kind: String, val teamId: Int, val player: String)

/** What a source can answer right now. */
enum class SourceState { AVAILABLE, NO_SOURCE }

/** Lineups and events for one match. */
interface MatchDetailSource {
    val state: SourceState
    suspend fun events(matchId: Long): List<MatchEvent>

    /** Team name to the list of player names. */
    suspend fun lineups(matchId: Long): List<Pair<String, List<String>>>
}

/** Season statistics for one player. */
interface PlayerStatsSource {
    val state: SourceState
    suspend fun stats(playerName: String): Map<String, Int>
}

/** Transfer moves for one team. */
interface TransferSource {
    val state: SourceState
    suspend fun latest(teamName: String): List<String>
}

/**
 * Used until a free, licensed source is chosen. It reports NO_SOURCE and returns empty lists, so the screens can say
 * "no data yet" honestly instead of showing something made up.
 */
object NoFreeSource : MatchDetailSource, PlayerStatsSource, TransferSource {
    override val state = SourceState.NO_SOURCE
    override suspend fun events(matchId: Long): List<MatchEvent> = emptyList()
    override suspend fun lineups(matchId: Long): List<Pair<String, List<String>>> = emptyList()
    override suspend fun stats(playerName: String): Map<String, Int> = emptyMap()
    override suspend fun latest(teamName: String): List<String> = emptyList()
}

/** The sources the app uses. Replace an entry here when a licensed free source is chosen. */
object Sources {
    val matchDetail: MatchDetailSource = NoFreeSource
    val playerStats: PlayerStatsSource = NoFreeSource
    val transfers: TransferSource = NoFreeSource
}
