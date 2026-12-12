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

    /** [perDay] partidas por dia, a partir de 2026-01-05 (segunda), Elo subindo 1 por partida. */
    private fun daily(days: Int, perDay: Int): EloEvolution {
        val start = AppDateTime.utcMillisFromIsoDate("2026-01-05")!!
        val points = (0 until days).flatMap { d ->
            val date = AppDateTime.isoDateFromUtcMillis(start + d * 86_400_000L)
            (0 until perDay).map { m -> EloPoint(date, 1200.0 + d * perDay + m, null) }
        }
        return EloEvolution.of(points)
    }

    @Test
    fun upTo200MatchesKeepsOnePointPerMatch() {
        val chart = daily(days = 20, perDay = 10).chart()
        assertEquals(EloGrouping.MATCH, chart.grouping)
        assertEquals(200, chart.points.size)
        assertEquals(1, chart.points[7].matches)
    }

    @Test
    fun moreThan200MatchesGroupsByDay() {
        val evolution = daily(days = 30, perDay = 8)
        val chart = evolution.chart()
        assertEquals(EloGrouping.DAY, chart.grouping)
        assertEquals(30, chart.points.size)
        val day = chart.points[2]
        assertEquals(8, day.matches)
        assertEquals(1200.0 + 16, day.min)
        assertEquals(1200.0 + 23, day.max)
        assertEquals(day.max, day.elo) // Elo ao fim do dia
        assertEquals(23, day.lastMatchIndex)
        assertEquals("2026-01-07", day.firstDate)
    }

    @Test
    fun tooManyDaysGroupsByWeekStartingMonday() {
        val chart = daily(days = 210, perDay = 2).chart()
        assertEquals(EloGrouping.WEEK, chart.grouping)
        assertEquals(30, chart.points.size)
        assertEquals("2026-01-05", chart.points[0].firstDate)
        assertEquals("2026-01-11", chart.points[0].lastDate)
        assertEquals(14, chart.points[0].matches)
    }

    @Test
    fun tooManyWeeksGroupsByMonth() {
        val chart = daily(days = 1500, perDay = 1).chart()
        assertEquals(EloGrouping.MONTH, chart.grouping)
        assertEquals("2026-01-05", chart.points[0].firstDate)
        assertEquals("2026-01-31", chart.points[0].lastDate)
    }
}
