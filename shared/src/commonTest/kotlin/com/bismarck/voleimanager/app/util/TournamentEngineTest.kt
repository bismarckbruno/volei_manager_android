package com.bismarck.voleimanager.app.util

import com.bismarck.voleimanager.app.data.model.MatchFormat
import com.bismarck.voleimanager.app.data.model.Player
import com.bismarck.voleimanager.app.data.model.PlayerPosition
import com.bismarck.voleimanager.app.data.model.TournamentMatch
import com.bismarck.voleimanager.app.data.model.TournamentMatchStatus
import com.bismarck.voleimanager.app.data.model.TournamentPhase
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TournamentEngineTest {

    private fun player(id: Int, elo: Double, priority: Boolean = false, position: PlayerPosition? = null) =
        Player(id = id, name = "P$id", elo = elo, groupName = "G", isPriority = priority, preferredPosition = position?.name)

    @Test
    fun drawBalancedTeams_keepsEveryoneAndBalancesElo() {
        val players = (1..24).map { player(it, 1000.0 + it * 15) }
        val teams = TournamentEngine.drawBalancedTeams(players, 4, usesPositions = false, usePriority = false, random = Random(1))
        assertEquals(4, teams.size)
        assertEquals(24, teams.sumOf { it.size })
        assertTrue(teams.all { it.size == 6 })
        val averages = teams.map { t -> t.map { it.elo }.average() }
        assertTrue(averages.max() - averages.min() < 30.0, "médias muito diferentes: $averages")
    }

    @Test
    fun drawBalancedTeams_spreadsSettersFirstWhenUsingPositions() {
        val setters = (1..3).map { player(it, 1500.0, position = PlayerPosition.SETTER) }
        val others = (4..12).map { player(it, 1200.0 + it) }
        val teams = TournamentEngine.drawBalancedTeams(setters + others, 3, usesPositions = true, usePriority = false, random = Random(2))
        teams.forEach { team ->
            assertEquals(1, team.count { it.preferredPosition == PlayerPosition.SETTER.name })
        }
    }

    @Test
    fun drawBalancedTeams_placesAtMostOneCaptainPerTeam() {
        // Os 4 mais fortes são cabeças: sem eles marcados, dois poderiam cair juntos.
        val players = (1..16).map { player(it, 1000.0 + it * 20) }
        val captains = setOf(13, 14, 15, 16)
        repeat(10) { seed ->
            val teams = TournamentEngine.drawBalancedTeams(players, 4, usesPositions = false, usePriority = false, captainIds = captains, random = Random(seed))
            teams.forEach { team -> assertEquals(1, team.count { it.id in captains }) }
            assertEquals(16, teams.sumOf { it.size })
        }
    }

    @Test
    fun drawBalancedTeams_captainSetterCountsAsTheTeamSetter() {
        // Um cabeça é levantador: os outros 2 levantadores vão para os times sem levantador.
        val captainSetter = player(1, 1600.0, position = PlayerPosition.SETTER)
        val setters = (2..3).map { player(it, 1300.0, position = PlayerPosition.SETTER) }
        val captains = listOf(player(4, 1550.0), player(5, 1500.0))
        val others = (6..12).map { player(it, 1200.0) }
        val teams = TournamentEngine.drawBalancedTeams(
            listOf(captainSetter) + setters + captains + others, 3,
            usesPositions = true, usePriority = false, captainIds = setOf(1, 4, 5), random = Random(4)
        )
        teams.forEach { team ->
            assertEquals(1, team.count { it.preferredPosition == PlayerPosition.SETTER.name })
            assertEquals(1, team.count { it.id in setOf(1, 4, 5) })
        }
    }

    @Test
    fun drawBalancedTeams_extraPlayersBecomeReserves() {
        val players = (1..14).map { player(it, 1200.0) }
        val teams = TournamentEngine.drawBalancedTeams(players, 2, usesPositions = false, usePriority = true, random = Random(3))
        assertEquals(listOf(7, 7), teams.map { it.size })
    }

    @Test
    fun bracketSeedOrder_isStandard() {
        assertEquals(listOf(1, 2), TournamentEngine.bracketSeedOrder(2))
        assertEquals(listOf(1, 4, 2, 3), TournamentEngine.bracketSeedOrder(4))
        assertEquals(listOf(1, 8, 4, 5, 2, 7, 3, 6), TournamentEngine.bracketSeedOrder(8))
    }

    @Test
    fun planKnockout_sixTeamsGetsTwoByesForTopSeedsAndThirdPlace() {
        val plan = TournamentEngine.planKnockout(listOf(1, 2, 3, 4, 5, 6), thirdPlace = true)
        val firstRound = plan.filter { it.roundIndex == 0 && it.phase == TournamentPhase.KNOCKOUT }
        assertEquals(4, firstRound.size)
        val byes = firstRound.filter { it.isBye }
        assertEquals(2, byes.size)
        assertEquals(setOf(1, 2), byes.map { it.homeTeamId ?: it.awayTeamId }.toSet())
        // Quartas (4) + semis (2) + final (1) + 3º lugar (1)
        assertEquals(8, plan.size)
        val third = plan.single { it.phase == TournamentPhase.THIRD_PLACE }
        val semis = plan.filter { it.phase == TournamentPhase.KNOCKOUT && it.roundIndex == 1 }
        assertEquals(semis.map { plan.indexOf(it) }.toSet(), setOf(third.homeSourceIndex, third.awaySourceIndex))
    }

    @Test
    fun planKnockout_fourTeamsNoThirdPlaceWhenDisabled() {
        val plan = TournamentEngine.planKnockout(listOf(10, 20, 30, 40), thirdPlace = false)
        assertEquals(3, plan.size)
        assertEquals(listOf(10 to 40, 20 to 30), plan.take(2).map { it.homeTeamId to it.awayTeamId })
        assertEquals(0 to 1, plan[2].homeSourceIndex to plan[2].awaySourceIndex)
    }

    @Test
    fun planRoundRobin_everyPairOnce_andTwiceWhenDouble() {
        val ids = listOf(1, 2, 3, 4, 5)
        val single = TournamentEngine.planRoundRobin(ids, doubleRound = false)
        assertEquals(10, single.size)
        val pairs = single.map { setOf(it.homeTeamId, it.awayTeamId) }.toSet()
        assertEquals(10, pairs.size)
        assertEquals(5, single.map { it.roundIndex }.distinct().size)
        single.groupBy { it.roundIndex }.values.forEach { round ->
            val teams = round.flatMap { listOf(it.homeTeamId, it.awayTeamId) }
            assertEquals(teams.size, teams.toSet().size, "time repetido na mesma rodada")
        }
        val double = TournamentEngine.planRoundRobin(ids, doubleRound = true)
        assertEquals(20, double.size)
        assertEquals(TournamentEngine.roundRobinRounds(5, true), double.map { it.roundIndex }.distinct().size)
    }

    @Test
    fun assignPools_snakeBySeed() {
        val pools = TournamentEngine.assignPools(listOf(1, 2, 3, 4, 5, 6, 7, 8), 2)
        assertEquals(listOf(0, 1, 1, 0, 0, 1, 1, 0), (1..8).map { pools.getValue(it) })
    }

    @Test
    fun groupStage_plansRoundRobinPerPool() {
        val pools = TournamentEngine.assignPools((1..8).toList(), 2)
        val plan = TournamentEngine.planGroupStage(pools, 2, doubleRound = false)
        assertEquals(12, plan.size)
        plan.forEach { m -> assertEquals(pools[m.homeTeamId], pools[m.awayTeamId]) }
    }

    @Test
    fun setRules_regularAndTiebreak() {
        assertEquals(25, TournamentEngine.setTarget(0, MatchFormat.BO3, 25, 15))
        assertEquals(15, TournamentEngine.setTarget(2, MatchFormat.BO3, 25, 15))
        assertEquals(15, TournamentEngine.setTarget(4, MatchFormat.BO5, 25, 15))
        assertEquals(25, TournamentEngine.setTarget(0, MatchFormat.BO1, 25, 15))
        assertFalse(TournamentEngine.isSetComplete(25, 24, 25, winByTwo = true))
        assertTrue(TournamentEngine.isSetComplete(26, 24, 25, winByTwo = true))
        assertTrue(TournamentEngine.isSetComplete(25, 24, 25, winByTwo = false))
        assertFalse(TournamentEngine.isSetComplete(14, 10, 15, winByTwo = true))
    }

    @Test
    fun setScores_roundTrip() {
        val sets = listOf(25 to 21, 18 to 25, 15 to 12)
        assertEquals(sets, TournamentEngine.parseSetScores(TournamentEngine.formatSetScores(sets)))
        assertNull(TournamentEngine.formatSetScores(emptyList()))
        assertEquals(2 to 1, TournamentEngine.setsWon(sets))
    }

    @Test
    fun classificationPoints_fivb() {
        assertEquals(3 to 0, TournamentEngine.classificationPoints(2, 0, MatchFormat.BO3))
        assertEquals(2 to 1, TournamentEngine.classificationPoints(2, 1, MatchFormat.BO3))
        assertEquals(3 to 0, TournamentEngine.classificationPoints(3, 1, MatchFormat.BO5))
        assertEquals(2 to 1, TournamentEngine.classificationPoints(3, 2, MatchFormat.BO5))
        assertEquals(3 to 0, TournamentEngine.classificationPoints(1, 0, MatchFormat.BO1))
    }

    private fun finished(id: Int, home: Int, away: Int, sets: String, phase: TournamentPhase = TournamentPhase.ROUND_ROBIN): TournamentMatch {
        val parsed = TournamentEngine.parseSetScores(sets)
        val (h, a) = TournamentEngine.setsWon(parsed)
        return TournamentMatch(
            id = id, groupName = "G", phase = phase.name, homeTeamId = home, awayTeamId = away,
            setScores = sets, homeSetsWon = h, awaySetsWon = a,
            winnerTeamId = if (h > a) home else away, status = TournamentMatchStatus.FINISHED.name,
            matchFormat = MatchFormat.BO3.name
        )
    }

    @Test
    fun standings_sortByPointsThenSetRatio() {
        val matches = listOf(
            finished(1, 1, 2, "25-20;25-20"), // 1 vence 2 por 2x0 → 3 pts
            finished(2, 3, 1, "25-20;20-25;15-10"), // 3 vence 1 por 2x1 → 3:2 / 1:1
            finished(3, 2, 3, "25-20;25-20") // 2 vence 3 por 2x0
        )
        val table = TournamentEngine.standings(listOf(1, 2, 3), matches, MatchFormat.BO3)
        assertEquals(listOf(1, 2, 3), table.map { it.teamId })
        assertEquals(listOf(4, 3, 2), table.map { it.points })
        assertEquals(2, table.first().played)
    }

    @Test
    fun knockoutSeedsFromPools_crossesGroups() {
        val a = listOf(TournamentEngine.StandingRow(11), TournamentEngine.StandingRow(12))
        val b = listOf(TournamentEngine.StandingRow(21), TournamentEngine.StandingRow(22))
        val seeds = TournamentEngine.knockoutSeedsFromPools(listOf(a, b), 2)
        assertEquals(listOf(11, 21, 12, 22), seeds)
        val plan = TournamentEngine.planKnockout(seeds, thirdPlace = false)
        assertEquals(listOf(11 to 22, 21 to 12), plan.take(2).map { it.homeTeamId to it.awayTeamId })
    }

    @Test
    fun propagate_movesWinnerForwardAndLoserToThirdPlace() {
        val semi = TournamentMatch(id = 5, groupName = "G", phase = TournamentPhase.KNOCKOUT.name, roundIndex = 1, homeTeamId = 1, awayTeamId = 2, winnerTeamId = 2, status = TournamentMatchStatus.FINISHED.name)
        val final = TournamentMatch(id = 7, groupName = "G", phase = TournamentPhase.KNOCKOUT.name, roundIndex = 2, homeSourceMatchId = 5, awaySourceMatchId = 6)
        val third = TournamentMatch(id = 8, groupName = "G", phase = TournamentPhase.THIRD_PLACE.name, roundIndex = 2, homeSourceMatchId = 5, awaySourceMatchId = 6)
        val changed = TournamentEngine.propagate(semi, listOf(semi, final, third)).associateBy { it.id }
        assertEquals(2, changed.getValue(7).homeTeamId)
        assertEquals(1, changed.getValue(8).homeTeamId)
    }

    @Test
    fun matchNumbers_skipByesAndPutThirdPlaceBeforeFinal() {
        val m = listOf(
            TournamentMatch(id = 1, groupName = "G", roundIndex = 0, orderInRound = 0, status = TournamentMatchStatus.BYE.name),
            TournamentMatch(id = 2, groupName = "G", roundIndex = 0, orderInRound = 1),
            TournamentMatch(id = 3, groupName = "G", roundIndex = 1, orderInRound = 0),
            TournamentMatch(id = 4, groupName = "G", phase = TournamentPhase.THIRD_PLACE.name, roundIndex = 1, orderInRound = -1)
        )
        assertEquals(mapOf(2 to 1, 4 to 2, 3 to 3), TournamentEngine.matchNumbers(m))
    }

    @Test
    fun podium_fromFinalAndThirdPlace() {
        val final = TournamentMatch(id = 7, groupName = "G", phase = TournamentPhase.KNOCKOUT.name, roundIndex = 2, homeTeamId = 1, awayTeamId = 2, winnerTeamId = 1, status = TournamentMatchStatus.FINISHED.name)
        val third = TournamentMatch(id = 8, groupName = "G", phase = TournamentPhase.THIRD_PLACE.name, roundIndex = 2, homeTeamId = 3, awayTeamId = 4, winnerTeamId = 4, status = TournamentMatchStatus.FINISHED.name)
        assertEquals(listOf(1, 2, 4), TournamentEngine.podium(listOf(final, third), null))
        assertTrue(TournamentEngine.isComplete(listOf(final, third), hasKnockoutStage = true))
    }

    @Test
    fun coerceGroupAndQualifiers() {
        assertEquals(4, TournamentEngine.coerceGroupCount(8, 6))
        assertEquals(1, TournamentEngine.coerceGroupCount(3, 2))
        assertEquals(3, TournamentEngine.coerceQualifiers(8, 2, 5))
        assertTrue(abs(TournamentEngine.coerceQualifiers(4, 2, 2) - 1) == 0)
    }
}
