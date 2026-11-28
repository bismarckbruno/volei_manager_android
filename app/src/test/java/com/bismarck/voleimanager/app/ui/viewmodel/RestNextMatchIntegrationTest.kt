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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val REST_GROUP = "Quinta"

/** "Descansar próxima partida": o jogador fica fora de uma formação e depois volta ao normal. */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class RestNextMatchIntegrationTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun setup(playerCount: Int): Pair<VoleiViewModel, List<Player>> = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("volei", Context.MODE_PRIVATE).edit().clear().apply()
        val repo = VoleiRepository(FakeVoleiDao())
        val vm = createVoleiViewModel(app, repo, KeyStringProvider)
        repo.saveGroupConfig(
            GroupConfig(
                groupName = REST_GROUP,
                teamSize = 2,
                priorityEnabled = false,
                balancingMode = BalancingMode.REBALANCE.name,
                groupType = GroupType.RECREATIONAL.name,
                onboardingStep = ONBOARDING_STEP_COMPLETE
            )
        )
        repo.insertPlayers((1..playerCount).map { Player(id = it, name = "J$it", elo = 1200.0 + it, groupName = REST_GROUP) })
        vm.loadGroupConfig(REST_GROUP)
        withTimeout(5_000) { while (vm.currentGroupConfig.value.groupName != REST_GROUP) delay(20) }
        val players = withTimeout(5_000) { vm.currentGroupPlayers.first { it.size == playerCount } }
        vm.setAllPlayersPresence(players, present = true)
        vm to players
    }

    private fun onCourt(vm: VoleiViewModel) = (vm.teamA.value + vm.teamB.value).map { it.id }.toSet()

    @Test
    fun restingPlayer_skipsNewGameAndReturnsToFrontOfQueue() = runBlocking {
        val (vm, players) = setup(6)
        val resting = players.first()
        vm.toggleRestNextMatchPlayer(resting)
        assertEquals(listOf(resting.id), vm.restNextMatchPlayerIds.value)

        vm.startNewAutomaticGame(players, 2)

        assertFalse(onCourt(vm).contains(resting.id))
        assertEquals(resting.id, vm.waitingList.value.first().id)
        assertTrue(vm.presentPlayerIds.value.contains(resting.id))
        assertTrue(vm.restNextMatchPlayerIds.value.isEmpty())
    }

    @Test
    fun restingPlayerOnCourt_sitsOutNextRoundOnly() = runBlocking {
        val (vm, players) = setup(6)
        vm.startNewAutomaticGame(players, 2)
        val winner = vm.teamA.value.first()
        vm.toggleRestNextMatchPlayer(winner)
        vm.finishGame("A")
        delay(100)
        vm.startNextRound()

        assertFalse(onCourt(vm).contains(winner.id))
        assertTrue(vm.waitingList.value.any { it.id == winner.id })
        assertTrue(vm.restNextMatchPlayerIds.value.isEmpty())
    }

    @Test
    fun restIsIgnoredWhenThereAreNotEnoughPlayers() = runBlocking {
        val (vm, players) = setup(4)
        vm.toggleRestNextMatchPlayer(players.first())
        vm.startNewAutomaticGame(players, 2)
        assertEquals(4, onCourt(vm).size)
        assertTrue(vm.restNextMatchPlayerIds.value.isEmpty())
    }

    @Test
    fun restAndGuaranteeAreExclusive() = runBlocking {
        val (vm, players) = setup(6)
        val p = players[2]
        vm.toggleGuaranteedNextMatchPlayer(p)
        vm.toggleRestNextMatchPlayer(p)
        assertFalse(vm.guaranteedNextMatchPlayerIds.value.contains(p.id))
        vm.toggleGuaranteedNextMatchPlayer(p)
        assertFalse(vm.restNextMatchPlayerIds.value.contains(p.id))
    }
}
