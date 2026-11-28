package com.bismarck.voleimanager.app.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bismarck.voleimanager.app.data.VoleiRepository
import com.bismarck.voleimanager.app.data.model.BalancingMode
import com.bismarck.voleimanager.app.data.model.GroupConfig
import com.bismarck.voleimanager.app.data.model.GroupType
import com.bismarck.voleimanager.app.data.model.ONBOARDING_STEP_COMPLETE
import com.bismarck.voleimanager.app.data.model.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SHORT_GROUP = "Sábado"

/** "Time com um a menos" (GroupConfig.allowShortTeam) no ViewModel real, com DAO em memória. */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class ShortTeamIntegrationTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun setup(allowShortTeam: Boolean, playerCount: Int, teamSize: Int = 3): Pair<VoleiViewModel, List<Player>> = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("volei", Context.MODE_PRIVATE).edit().clear().apply()
        val repo = VoleiRepository(FakeVoleiDao())
        val vm = createVoleiViewModel(app, repo, KeyStringProvider)
        repo.saveGroupConfig(
            GroupConfig(
                groupName = SHORT_GROUP,
                teamSize = teamSize,
                victoryLimit = 3,
                priorityEnabled = false,
                balancingMode = BalancingMode.REBALANCE.name,
                groupType = GroupType.RECREATIONAL.name,
                onboardingStep = ONBOARDING_STEP_COMPLETE,
                allowShortTeam = allowShortTeam
            )
        )
        repo.insertPlayers((1..playerCount).map { Player(id = it, name = "J$it", elo = 1150.0 + it * 10, groupName = SHORT_GROUP) })
        vm.loadGroupConfig(SHORT_GROUP)
        withTimeout(5_000) { while (vm.currentGroupConfig.value.groupName != SHORT_GROUP) delay(20) }
        val players = withTimeout(5_000) { vm.currentGroupPlayers.first { it.size == playerCount } }
        vm.setAllPlayersPresence(players, present = true)
        vm to players
    }

    @Test
    fun off_twoNMinusOnePresent_doesNotStart() = runBlocking {
        val (vm, players) = setup(allowShortTeam = false, playerCount = 5)
        vm.startNewAutomaticGame(players, 3)
        assertTrue(vm.teamA.value.isEmpty() && vm.teamB.value.isEmpty())
    }

    @Test
    fun on_twoNMinusOnePresent_startsThreeVersusTwo() = runBlocking {
        val (vm, players) = setup(allowShortTeam = true, playerCount = 5)
        vm.startNewAutomaticGame(players, 3)
        val sizes = listOf(vm.teamA.value.size, vm.teamB.value.size).sorted()
        assertEquals(listOf(2, 3), sizes)
        assertTrue(vm.waitingList.value.isEmpty())
    }

    @Test
    fun on_fullTeamsAvailable_stillPlaysFullSize() = runBlocking {
        val (vm, players) = setup(allowShortTeam = true, playerCount = 7)
        vm.startNewAutomaticGame(players, 3)
        assertEquals(listOf(3, 3), listOf(vm.teamA.value.size, vm.teamB.value.size))
        assertEquals(1, vm.waitingList.value.size)
    }

    @Test
    fun on_movePlayer_goesFromLargerToSmallerTeamOnly() = runBlocking {
        val (vm, players) = setup(allowShortTeam = true, playerCount = 5)
        vm.startNewAutomaticGame(players, 3)
        val (larger, smaller) = if (vm.teamA.value.size == 3) vm.teamA to vm.teamB else vm.teamB to vm.teamA
        val mover = larger.value.first()
        val stayer = smaller.value.first()
        assertTrue(vm.canMovePlayerToOtherTeam(mover))
        assertTrue(!vm.canMovePlayerToOtherTeam(stayer))
        vm.movePlayerToOtherTeam(mover)
        assertEquals(2, larger.value.size)
        assertEquals(3, smaller.value.size)
        assertTrue(smaller.value.any { it.id == mover.id })
    }

    @Test
    fun off_movePlayer_notAllowed() = runBlocking {
        val (vm, players) = setup(allowShortTeam = false, playerCount = 6)
        vm.startNewAutomaticGame(players, 3)
        val p = vm.teamA.value.first()
        assertTrue(!vm.canMovePlayerToOtherTeam(p))
        vm.movePlayerToOtherTeam(p)
        assertEquals(listOf(3, 3), listOf(vm.teamA.value.size, vm.teamB.value.size))
    }

    @Test
    fun on_nextRoundWithTwoNMinusOne_keepsOneTeamShort() = runBlocking {
        val (vm, players) = setup(allowShortTeam = true, playerCount = 5)
        vm.startNewAutomaticGame(players, 3)
        vm.finishGame("A")
        withTimeout(5_000) { while (!vm.hasPreviousMatch.value || vm.teamA.value.isNotEmpty()) delay(20) }
        vm.startNextRound()
        val sizes = listOf(vm.teamA.value.size, vm.teamB.value.size).sorted()
        assertEquals(listOf(2, 3), sizes)
    }
}
