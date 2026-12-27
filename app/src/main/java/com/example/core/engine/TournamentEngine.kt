package com.example.core.engine

import com.example.core.model.CricketTeam
import com.example.core.model.GameMode
import kotlin.random.Random

data class StandingRow(
    val teamId: String,
    val teamName: String,
    val shortCode: String,
    val played: Int = 0,
    val won: Int = 0,
    val lost: Int = 0,
    val points: Int = 0,
    val nrr: Float = 0f
)

data class FixtureItem(
    val id: String,
    val roundName: String,
    val teamAId: String,
    val teamAShort: String,
    val teamBId: String,
    val teamBShort: String,
    val winnerShort: String = "",
    val scoreSummary: String = ""
)

data class TournamentBracket(
    val mode: GameMode,
    val title: String,
    val standings: List<StandingRow>,
    val fixtures: List<FixtureItem>,
    val currentRoundIndex: Int = 0,
    val championName: String = ""
)

object TournamentEngine {

    fun createNew(mode: GameMode, teams: List<CricketTeam>): TournamentBracket {
        val selected = teams.take(if (mode == GameMode.TOURNAMENT) 4 else 6)
        val standings = selected.map {
            StandingRow(teamId = it.id, teamName = it.name, shortCode = it.shortCode)
        }
        val fixtures = ArrayList<FixtureItem>()
        var idx = 1
        for (i in selected.indices) {
            for (j in i + 1 until selected.size) {
                fixtures.add(
                    FixtureItem(
                        id = "fx_$idx",
                        roundName = if (mode == GameMode.TOURNAMENT) "Semi / Group" else "League Match $idx",
                        teamAId = selected[i].id,
                        teamAShort = selected[i].shortCode,
                        teamBId = selected[j].id,
                        teamBShort = selected[j].shortCode
                    )
                )
                idx++
            }
        }
        val title = when (mode) {
            GameMode.IPL_MODE -> "IPL T20 Franchise League"
            GameMode.WORLD_CUP -> "Global World Cup"
            else -> "Champions Knockout Cup"
        }
        return TournamentBracket(mode = mode, title = title, standings = standings, fixtures = fixtures)
    }

    fun simulateNextFixture(bracket: TournamentBracket, userTeamId: String): TournamentBracket {
        val nextIdx = bracket.fixtures.indexOfFirst { it.winnerShort.isEmpty() }
        if (nextIdx == -1) return bracket
        val fx = bracket.fixtures[nextIdx]
        val scoreA = 145 + Random.nextInt(55)
        val scoreB = 135 + Random.nextInt(60)
        val aWon = scoreA >= scoreB
        val winnerId = if (aWon) fx.teamAId else fx.teamBId
        val loserId = if (aWon) fx.teamBId else fx.teamAId
        val winnerShort = if (aWon) fx.teamAShort else fx.teamBShort
        val nrrDelta = (kotlin.math.abs(scoreA - scoreB) / 20f).coerceIn(0.05f, 1.8f)

        val updatedFixtures = bracket.fixtures.toMutableList()
        updatedFixtures[nextIdx] = fx.copy(
            winnerShort = winnerShort,
            scoreSummary = "${fx.teamAShort} $scoreA vs ${fx.teamBShort} $scoreB"
        )
        val updatedStandings = bracket.standings.map { row ->
            when (row.teamId) {
                winnerId -> row.copy(played = row.played + 1, won = row.won + 1, points = row.points + 2, nrr = row.nrr + nrrDelta)
                loserId -> row.copy(played = row.played + 1, lost = row.lost + 1, nrr = row.nrr - nrrDelta)
                else -> row
            }
        }.sortedWith(compareByDescending<StandingRow> { it.points }.thenByDescending { it.nrr })

        val allDone = updatedFixtures.none { it.winnerShort.isEmpty() }
        val champ = if (allDone) updatedStandings.firstOrNull()?.teamName.orEmpty() else ""

        return bracket.copy(
            standings = updatedStandings,
            fixtures = updatedFixtures,
            currentRoundIndex = nextIdx + 1,
            championName = champ
        )
    }
}
