package com.bismarck.voleimanager.app.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bismarck.voleimanager.app.data.VoleiRepository
import com.bismarck.voleimanager.app.data.model.BalancingMode
import com.bismarck.voleimanager.app.data.model.GroupConfig
import com.bismarck.voleimanager.app.data.model.GroupType
import com.bismarck.voleimanager.app.data.model.MatchFormat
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

private const val SETS_GROUP = "Domingo"

/** Partidas em melhor de 3/5 no jogo rotativo (Recreativo), com DAO em memória. */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class MatchSetsIntegrationTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun setup(format: MatchFormat, scoreEnabled: Boolean = true): Triple<VoleiViewModel, VoleiRepository, List<Player>> = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("volei", Context.MODE_PRIVATE).edit().clear().apply()
        val repo = VoleiRepository(FakeVoleiDao())
        val vm = createVoleiViewModel(app, repo, KeyStringProvider)
        repo.saveGroupConfig(
            GroupConfig(
                groupName = SETS_GROUP,
                teamSize = 2,
                priorityEnabled = false,
                scoreEnabled = scoreEnabled,
                balancingMode = BalancingMode.REBALANCE.name,
                groupType = GroupType.RECREATIONAL.name,
                onboardingStep = ONBOARDING_STEP_COMPLETE,
                matchFormat = format.name
            )
        )
        repo.insertPlayers((1..4).map { Player(id = it, name = "J$it", groupName = SETS_GROUP) })
        vm.loadGroupConfig(SETS_GROUP)
        withTimeout(5_000) { while (vm.currentGroupConfig.value.groupName != SETS_GROUP) delay(20) }
        val players = withTimeout(5_000) { vm.currentGroupPlayers.first { it.size == 4 } }
        vm.setAllPlayersPresence(players, present = true)
        vm.startNewAutomaticGame(players, 2)
        Triple(vm, repo, players)
    }

    private fun score(vm: VoleiViewModel, a: Int, b: Int) {
        repeat(a) { vm.incrementScoreA() }
        repeat(b) { vm.incrementScoreB() }
    }

    @Test
    fun bestOfThree_closesSetsAndRecordsSetsInHistory() = runBlocking {
        val (vm, repo, _) = setup(MatchFormat.BO3)
        score(vm, 5, 3)
        vm.closeSetOrFinish("A")
        assertEquals(listOf(5 to 3), vm.currentSetScores.value)
        assertEquals(0, vm.scoreA.value)
        assertTrue(vm.teamA.value.isNotEmpty())

        // Fechar o set para quem está atrás não faz nada.
        score(vm, 1, 4)
        vm.closeSetOrFinish("A")
        assertEquals(1, vm.currentSetScores.value.size)

        vm.closeSetOrFinish("B")
        assertEquals(2, vm.currentSetScores.value.size)
        score(vm, 6, 2)
        vm.closeSetOrFinish("A")

        val history = withTimeout(5_000) {
            var h = repo.getHistoryByGroupSync(SETS_GROUP)
            while (h.isEmpty()) { delay(20); h = repo.getHistoryByGroupSync(SETS_GROUP) }
            h
        }.single()
        assertEquals("A", history.winner)
        assertEquals(2, history.teamAScore)
        assertEquals(1, history.teamBScore)
        assertEquals("5-3;1-4;6-2", history.setScores)
        assertEquals(MatchFormat.BO3.name, history.matchFormat)
    }

    @Test
    fun singleSet_finishesRightAway() = runBlocking {
        val (vm, repo, _) = setup(MatchFormat.BO1)
        score(vm, 3, 1)
        vm.closeSetOrFinish("A")
        val history = withTimeout(5_000) {
            var h = repo.getHistoryByGroupSync(SETS_GROUP)
            while (h.isEmpty()) { delay(20); h = repo.getHistoryByGroupSync(SETS_GROUP) }
            h
        }.single()
        assertEquals(3, history.teamAScore)
        assertEquals(null, history.setScores)
    }

    @Test
    fun bestOfThreeWithoutScoreboard_behavesAsSingleSet() = runBlocking {
        val (vm, repo, _) = setup(MatchFormat.BO3, scoreEnabled = false)
        vm.closeSetOrFinish("B")
        val history = withTimeout(5_000) {
            var h = repo.getHistoryByGroupSync(SETS_GROUP)
            while (h.isEmpty()) { delay(20); h = repo.getHistoryByGroupSync(SETS_GROUP) }
            h
        }.single()
        assertEquals("B", history.winner)
        assertEquals(null, history.setScores)
    }
}
