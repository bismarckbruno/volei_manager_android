package com.bismarck.voleimanager.app.util

import com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor
import kotlin.test.Test
import kotlin.test.assertEquals

class TournamentTeamColorsTest {
    private val a = TeamAccentColor.BLUE
    private val b = TeamAccentColor.YELLOW

    @Test
    fun withoutChoiceUsesSideDefaults() {
        assertEquals(a to b, resolveTournamentTeamColors(null, null, a, b))
    }

    @Test
    fun usesEachTeamChoice() {
        assertEquals(TeamAccentColor.RED to TeamAccentColor.GREEN, resolveTournamentTeamColors(TeamAccentColor.RED, TeamAccentColor.GREEN, a, b))
    }

    @Test
    fun sameColorFallsBackForAwayTeam() {
        assertEquals(TeamAccentColor.RED to b, resolveTournamentTeamColors(TeamAccentColor.RED, TeamAccentColor.RED, a, b))
        assertEquals(b to a, resolveTournamentTeamColors(b, null, a, b))
    }

    @Test
    fun remoteTeamKeepsColor() {
        val team = RemoteTournamentTeam(teamKey = "A", color = "RED")
        assertEquals("RED", RemoteTournamentTeam.fromMap(team.toMap()).color)
        assertEquals(null, RemoteTournamentTeam.fromMap(RemoteTournamentTeam(teamKey = "B").toMap()).color)
    }
}
