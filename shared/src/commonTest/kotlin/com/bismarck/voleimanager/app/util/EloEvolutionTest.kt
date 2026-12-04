package com.bismarck.voleimanager.app.util

import com.bismarck.voleimanager.app.data.model.PlayerEloLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EloEvolutionTest {
    private fun log(id: Int, playerId: Int, name: String, elo: Double, won: Boolean? = null) =
        PlayerEloLog(id = id, playerId = playerId, playerNameSnapshot = name, date = "2026-12-0${id % 9 + 1}", elo = elo, groupName = "G", won = won)

    @Test
    fun buildsPointsInMatchOrderWithSummary() {
        val logs = listOf(
            log(3, 1, "Ana", 1230.0, true),
            log(1, 1, "Ana", 1216.0, true),
            log(2, 1, "Ana", 1200.0, false),
            log(4, 2, "Bia", 1184.0, false)
        )
        val evo = EloEvolution.forPlayer(logs, playerId = 1, name = "Ana")!!
        assertEquals(listOf(1216.0, 1200.0, 1230.0), evo.points.map { it.elo })
        assertEquals(1216.0, evo.first)
        assertEquals(1230.0, evo.current)
        assertEquals(1230.0, evo.peak)
        assertEquals(1200.0, evo.low)
        assertEquals(1215.3, evo.average, 0.05)
        assertTrue(evo.hasEnoughData)
    }

    @Test
    fun changeIsAgainstPlayersOwnAverage() {
        val logs = listOf(log(1, 1, "Ana", 1290.0), log(2, 1, "Ana", 1270.0))
        val evo = EloEvolution.forPlayer(logs, playerId = 1, name = "Ana")!!
        assertEquals(1280.0, evo.average)
        assertEquals(-10.0, evo.changeFromAverage(evo.current))
        assertEquals(10.0, evo.changeFromAverage(1290.0))
    }

    private fun dated(id: Int, date: String, elo: Double) =
        PlayerEloLog(id = id, playerId = 1, playerNameSnapshot = "Ana", date = date, elo = elo, groupName = "G")

    @Test
    fun recentIsLastThirtyDaysWithGlobalMatchNumbers() {
        // 5 partidas antigas (outubro) + 12 nos últimos 30 dias.
        val old = (1..5).map { dated(it, "2026-10-0$it", 1200.0) }
        val inWindow = (6..17).map { dated(it, "2026-11-${(it + 10)}", 1200.0 + it) }
        val all = EloEvolution.forPlayer(old + inWindow, playerId = 1, name = "Ana")!!
        val recent = all.recent("2026-12-04")
        assertEquals(12, recent.points.size)
        assertEquals(5, recent.startIndex)
        assertEquals(1217.0, recent.current)
        assertFalse(all.recentUsesMinimum("2026-12-04"))
    }

    @Test
    fun recentCompletesWithOlderMatchesUpToTen() {
        // Só 3 partidas nos últimos 30 dias: completa com as anteriores até 10.
        val old = (1..12).map { dated(it, "2026-09-${(it + 10)}", 1200.0 + it) }
        val inWindow = (13..15).map { dated(it, "2026-12-0${it - 12}", 1200.0 + it) }
        val all = EloEvolution.forPlayer(old + inWindow, playerId = 1, name = "Ana")!!
        val recent = all.recent("2026-12-04")
        assertEquals(10, recent.points.size)
        assertEquals(5, recent.startIndex)
        assertTrue(all.recentUsesMinimum("2026-12-04"))
    }

    @Test
    fun thirtyDayWindowCountsTodayAndExcludesDayThirty() {
        val logs = listOf(dated(1, "2026-11-04", 1200.0)) + (2..12).map { dated(it, "2026-11-05", 1200.0 + it) }
        val all = EloEvolution.forPlayer(logs, playerId = 1, name = "Ana")!!
        // 04/11 está a 30 dias de 04/12 (fora); 05/11 está a 29 (dentro).
        assertEquals(11, all.recent("2026-12-04").points.size)
    }

    @Test
    fun recentWithFewMatchesIsTheWholeHistory() {
        val logs = (1..4).map { log(it, 1, "Ana", 1200.0 + it) }
        val all = EloEvolution.forPlayer(logs, playerId = 1, name = "Ana")!!
        assertEquals(all, all.recent("2026-12-04"))
    }

    @Test
    fun remoteLogsMatchByName() {
        val logs = listOf(log(1, 0, "Ana", 1216.0), log(2, 0, "Bia", 1184.0))
        val evo = EloEvolution.forPlayer(logs, playerId = 7, name = "Ana")!!
        assertEquals(listOf(1216.0), evo.points.map { it.elo })
        assertFalse(evo.hasEnoughData)
    }

    @Test
    fun noLogsMeansNoEvolution() {
        assertNull(EloEvolution.forPlayer(emptyList(), playerId = 1, name = "Ana"))
    }
}
