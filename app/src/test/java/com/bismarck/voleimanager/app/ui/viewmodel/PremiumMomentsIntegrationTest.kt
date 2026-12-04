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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val MOMENT_GROUP = "Quarta"

/** Oferta do placar ao vivo depois da 3ª partida do dia (uma vez a cada 30 dias, só sem Premium). */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class PremiumMomentsIntegrationTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun setup(clearPrefs: Boolean = true): Pair<VoleiViewModel, VoleiRepository> = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        if (clearPrefs) app.getSharedPreferences("volei", Context.MODE_PRIVATE).edit().clear().apply()
        val repo = VoleiRepository(FakeVoleiDao())
        val vm = createVoleiViewModel(app, repo, KeyStringProvider)
        repo.saveGroupConfig(
            GroupConfig(
                groupName = MOMENT_GROUP,
                teamSize = 2,
                priorityEnabled = false,
                balancingMode = BalancingMode.REBALANCE.name,
                groupType = GroupType.RECREATIONAL.name,
                onboardingStep = ONBOARDING_STEP_COMPLETE
            )
        )
        repo.insertPlayers((1..4).map { Player(id = it, name = "J$it", groupName = MOMENT_GROUP) })
        vm.loadGroupConfig(MOMENT_GROUP)
        withTimeout(5_000) { while (vm.currentGroupConfig.value.groupName != MOMENT_GROUP) delay(20) }
        val players = withTimeout(5_000) { vm.currentGroupPlayers.first { it.size == 4 } }
        vm.setAllPlayersPresence(players, present = true)
        vm to repo
    }

    private suspend fun playMatches(vm: VoleiViewModel, repo: VoleiRepository, count: Int) {
        val players = vm.currentGroupPlayers.value
        val start = repo.getHistoryByGroupSync(MOMENT_GROUP).size
        repeat(count) { i ->
            vm.startNewAutomaticGame(players, 2)
            vm.finishGame("A")
            withTimeout(5_000) { while (repo.getHistoryByGroupSync(MOMENT_GROUP).size < start + i + 1 || vm.teamA.value.isNotEmpty()) delay(20) }
        }
    }

    @Test
    fun thirdMatchOfTheDay_offersLiveScoreboard_onceInThirtyDays() = runBlocking {
        val (vm, repo) = setup()
        playMatches(vm, repo, 2)
        assertNull(vm.premiumMoment.value)
        playMatches(vm, repo, 1)
        withTimeout(5_000) { while (vm.premiumMoment.value == null) delay(20) }
        assertEquals(PremiumMoment.LIVE_AFTER_MATCHES, vm.premiumMoment.value)

        vm.dismissPremiumMoment()
        playMatches(vm, repo, 1)
        delay(100)
        assertNull(vm.premiumMoment.value)
    }

    @Test
    fun premiumUsersAreNotOffered() = runBlocking {
        val (vm, repo) = setup()
        vm.setDebugPremiumOverride(true)
        withTimeout(5_000) { while (!vm.hasPremiumAccess.value) delay(20) }
        playMatches(vm, repo, 3)
        delay(100)
        assertNull(vm.premiumMoment.value)
    }
}
