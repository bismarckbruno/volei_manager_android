package com.bismarck.voleimanager.app.data.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GroupConfigShortTeamTest {

    @Test
    fun offByDefault_requiresTwoFullTeams() {
        val config = GroupConfig(groupName = "G", teamSize = 6)
        assertFalse(config.allowShortTeam)
        assertFalse(config.allowsShortTeam)
        assertEquals(12, config.minPlayersToStart)
    }

    @Test
    fun on_allowsOneLessPlayer() {
        val config = GroupConfig(groupName = "G", teamSize = 6, allowShortTeam = true)
        assertTrue(config.allowsShortTeam)
        assertEquals(11, config.minPlayersToStart)
    }

    @Test
    fun ignoredInTournamentsAndAtMinimumTeamSize() {
        val tournament = GroupConfig(groupName = "G", teamSize = 6, allowShortTeam = true, groupType = GroupType.TOURNAMENT_RECREATIONAL.name)
        assertFalse(tournament.allowsShortTeam)
        assertEquals(12, tournament.minPlayersToStart)
        // 2x2 com um a menos viraria 2x1: não faz sentido, então fica desligado.
        val twoByTwo = GroupConfig(groupName = "G", teamSize = 2, allowShortTeam = true)
        assertFalse(twoByTwo.allowsShortTeam)
        assertEquals(4, twoByTwo.minPlayersToStart)
    }
}
