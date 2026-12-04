package com.bismarck.voleimanager.app.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bismarck.voleimanager.app.data.VoleiRepository
import com.bismarck.voleimanager.app.data.model.GroupConfig
import com.bismarck.voleimanager.app.data.model.GroupType
import com.bismarck.voleimanager.app.data.model.ONBOARDING_STEP_COMPLETE
import com.bismarck.voleimanager.app.util.AppDateTime
import com.bismarck.voleimanager.app.util.GroupLimitKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Limites do plano grátis no ViewModel real (DAO falso em memória). */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class PlanLimitsIntegrationTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var app: Application

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("volei", Context.MODE_PRIVATE).edit().clear().apply()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun waitUntil(message: String, condition: suspend () -> Boolean) {
        try {
            withTimeout(5_000) { while (!condition()) delay(20) }
        } catch (e: Exception) {
            throw AssertionError("Timeout esperando: $message", e)
        }
    }

    private fun setup(existing: Int): Pair<VoleiViewModel, VoleiRepository> = runBlocking {
        val repo = VoleiRepository(FakeVoleiDao())
        val vm = createVoleiViewModel(app, repo, KeyStringProvider)
        (1..existing).forEach {
            repo.saveGroupConfig(GroupConfig(groupName = "G$it", groupType = GroupType.RECREATIONAL.name, onboardingStep = ONBOARDING_STEP_COMPLETE))
        }
        vm to repo
    }

    @Test
    fun freeUser_fourthGroupShowsTheLimitAndIsNotCreated() = runBlocking {
        val (vm, repo) = setup(3)
        vm.createGroup("Quarto", groupType = GroupType.RECREATIONAL.name)
        waitUntil("aviso de limite") { vm.groupLimitPaywall.value == GroupLimitKind.ROTATING }
        assertNull(repo.getGroupConfig("Quarto"))
        // Campeonato tem o próprio limite: o primeiro passa.
        vm.dismissGroupLimitPaywall()
        vm.createGroup("Copa", groupType = GroupType.TOURNAMENT_RECREATIONAL.name)
        waitUntil("campeonato criado") { repo.getGroupConfig("Copa") != null }
        vm.createGroup("Copa 2", groupType = GroupType.TOURNAMENT_RECREATIONAL.name)
        waitUntil("aviso de campeonato") { vm.groupLimitPaywall.value == GroupLimitKind.TOURNAMENT }
        assertNull(repo.getGroupConfig("Copa 2"))
    }

    @Test
    fun premiumUser_createsBeyondTheLimit_andLapseLocksAfterGrace() = runBlocking {
        val (vm, repo) = setup(3)
        vm.setDebugPremiumOverride(true)
        waitUntil("premium ativo") { vm.hasPremiumAccess.value }
        vm.createGroup("Quarto", groupType = GroupType.RECREATIONAL.name)
        waitUntil("quarto grupo criado") { repo.getGroupConfig("Quarto") != null }
        assertTrue(repo.getGroupConfig("Quarto")!!.premiumOnly)
        assertFalse(repo.getGroupConfig("G1")!!.premiumOnly)

        // Assinatura acabou: começa a carência, nada é bloqueado ainda.
        vm.setDebugPremiumOverride(false)
        waitUntil("sem premium") { !vm.hasPremiumAccess.value }
        vm.evaluatePlanLocks()
        assertEquals(14, vm.planGraceDaysLeft.value)
        assertEquals(1, vm.planGroupsAtRisk.value)
        assertFalse(repo.getGroupConfig("Quarto")!!.lockedByPlan)

        // Carência vencida: o grupo acima do limite fica somente leitura.
        val prefs = app.getSharedPreferences("volei", Context.MODE_PRIVATE)
        prefs.edit().putString("plan_lapse_date", AppDateTime.plusDaysIso(AppDateTime.todayIsoDate(), -15)).apply()
        vm.evaluatePlanLocks()
        assertTrue(repo.getGroupConfig("Quarto")!!.lockedByPlan)
        assertFalse(repo.getGroupConfig("G1")!!.lockedByPlan)

        // A pessoa escolhe manter o "Quarto" e deixar o G1 somente leitura.
        vm.setPlanKeepActive(setOf("G2", "G3", "Quarto"))
        waitUntil("escolha aplicada") { repo.getGroupConfig("G1")!!.lockedByPlan && !repo.getGroupConfig("Quarto")!!.lockedByPlan }

        // Assinou de novo: tudo volta ao normal.
        vm.setDebugPremiumOverride(true)
        waitUntil("premium de volta") { vm.hasPremiumAccess.value }
        vm.evaluatePlanLocks()
        assertFalse(repo.getGroupConfig("G1")!!.lockedByPlan)
        assertNull(vm.planGraceDaysLeft.value)
    }

    @Test
    fun existingUserWithManyGroupsKeepsAllOfThem() = runBlocking {
        val (vm, repo) = setup(5)
        vm.evaluatePlanLocks()
        assertNull(vm.planGraceDaysLeft.value)
        (1..5).forEach { assertFalse(repo.getGroupConfig("G$it")!!.lockedByPlan) }
    }
}
