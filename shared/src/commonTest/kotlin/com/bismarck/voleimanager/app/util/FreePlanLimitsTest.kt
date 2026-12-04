package com.bismarck.voleimanager.app.util

import com.bismarck.voleimanager.app.data.model.GroupConfig
import com.bismarck.voleimanager.app.data.model.GroupType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FreePlanLimitsTest {

    private fun rot(name: String, premiumOnly: Boolean = false, remote: String? = null) =
        GroupConfig(groupName = name, groupType = GroupType.RECREATIONAL.name, premiumOnly = premiumOnly, remoteRole = remote)

    private fun tour(name: String, premiumOnly: Boolean = false) =
        GroupConfig(groupName = name, groupType = GroupType.TOURNAMENT_RECREATIONAL.name, premiumOnly = premiumOnly)

    @Test
    fun freePlan_allowsThreeRotatingAndOneTournamentInProgress() {
        val two = listOf(rot("A"), rot("B"))
        assertFalse(FreePlanLimits.isAtFreeLimit(two, emptySet(), GroupType.FIXED_POSITIONS))
        val three = two + rot("C")
        assertTrue(FreePlanLimits.isAtFreeLimit(three, emptySet(), GroupType.RECREATIONAL))
        // Campeonato tem limite próprio.
        assertFalse(FreePlanLimits.isAtFreeLimit(three, emptySet(), GroupType.TOURNAMENT_PRO))
        val withTournament = three + tour("Copa")
        assertTrue(FreePlanLimits.isAtFreeLimit(withTournament, emptySet(), GroupType.TOURNAMENT_PRO))
        // Campeonato encerrado vira histórico e libera outro.
        assertFalse(FreePlanLimits.isAtFreeLimit(withTournament, setOf("Copa"), GroupType.TOURNAMENT_PRO))
    }

    @Test
    fun groupsFollowedAsSpectatorDoNotCount() {
        val list = listOf(rot("A"), rot("B"), rot("Outro grupo", remote = "SPECTATOR"))
        assertFalse(FreePlanLimits.isAtFreeLimit(list, emptySet(), GroupType.RECREATIONAL))
    }

    @Test
    fun existingUsersAboveTheLimitKeepEverything() {
        // 5 grupos criados antes do limite (nenhum premiumOnly): nada é bloqueado.
        val list = (1..5).map { rot("G$it") }
        assertEquals(5, FreePlanLimits.allowedActive(list, emptySet(), GroupLimitKind.ROTATING))
        assertTrue(FreePlanLimits.groupsToLock(list, emptySet(), null).isEmpty())
    }

    @Test
    fun lapsedPremium_locksTheNewestByDefault_orThePersonsChoice() {
        val list = listOf(rot("A"), rot("B"), rot("C"), rot("D", premiumOnly = true), rot("E", premiumOnly = true))
        assertEquals(3, FreePlanLimits.allowedActive(list, emptySet(), GroupLimitKind.ROTATING))
        assertEquals(setOf("D", "E"), FreePlanLimits.groupsToLock(list, emptySet(), null))
        // A pessoa escolhe manter D e E ativos: bloqueia outros dois.
        assertEquals(setOf("A", "B"), FreePlanLimits.groupsToLock(list, emptySet(), setOf("C", "D", "E")))
        // Escolha com quantidade errada é ignorada (volta ao padrão).
        assertEquals(setOf("D", "E"), FreePlanLimits.groupsToLock(list, emptySet(), setOf("A")))
    }

    @Test
    fun graceCountsFourteenDays() {
        assertEquals(14, FreePlanLimits.graceDaysLeft("2026-12-01", "2026-12-01"))
        assertEquals(1, FreePlanLimits.graceDaysLeft("2026-12-01", "2026-12-14"))
        assertEquals(0, FreePlanLimits.graceDaysLeft("2026-12-01", "2026-12-15"))
        assertEquals(0, FreePlanLimits.graceDaysLeft("2026-11-01", "2026-12-15"))
    }
}
