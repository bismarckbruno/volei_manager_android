package com.bismarck.voleimanager.app.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bismarck.voleimanager.app.data.VoleiRepository
import com.bismarck.voleimanager.app.platform.BillingService
import com.bismarck.voleimanager.app.platform.SharedPreferencesStore
import com.bismarck.voleimanager.app.platform.Telemetry
import com.bismarck.voleimanager.app.platform.UnavailableAuthService
import com.bismarck.voleimanager.app.platform.UnavailableCloudFunctionsService
import com.bismarck.voleimanager.app.platform.UnavailableCloudSyncService
import com.bismarck.voleimanager.app.platform.UnavailableLivePresenceService
import com.bismarck.voleimanager.app.util.AcknowledgedPurchase
import com.bismarck.voleimanager.app.util.AndroidDeviceInfo
import com.bismarck.voleimanager.app.util.AndroidFileService
import com.bismarck.voleimanager.app.util.AndroidGoogleSignInService
import com.bismarck.voleimanager.app.util.AndroidSpreadsheetCodec
import com.bismarck.voleimanager.app.util.BillingProductIds
import com.bismarck.voleimanager.app.util.BillingPurchaseLauncher
import com.bismarck.voleimanager.app.util.SubscriptionOffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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

/** "Apoiador vitalício" no ViewModel real, com um Play Billing falso. */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class LifetimeSupporterIntegrationTest {

    private class FakeBilling : BillingService {
        override val offers = MutableStateFlow<List<SubscriptionOffer>>(emptyList())
        override val activeProductIds = MutableStateFlow<Set<String>>(emptySet())
        override val purchaseEvents = MutableSharedFlow<AcknowledgedPurchase>(extraBufferCapacity = 4)
        override fun refreshPurchases() {}
    }

    private class RecordingTelemetry : Telemetry by com.bismarck.voleimanager.app.platform.NoOpTelemetry {
        val purchased = mutableListOf<Pair<String, Boolean>>()
        override fun logPremiumPurchased(planTier: String, isAnnual: Boolean) {
            purchased += planTier to isAnnual
        }
    }

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var app: Application
    private val billing = FakeBilling()
    private val telemetry = RecordingTelemetry()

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

    private fun viewModel() = VoleiViewModel(
        repository = VoleiRepository(FakeVoleiDao()),
        preferences = SharedPreferencesStore.create(app),
        telemetry = telemetry,
        fileService = AndroidFileService(app),
        deviceInfo = AndroidDeviceInfo(app),
        googleSignIn = AndroidGoogleSignInService(),
        purchaseLauncher = BillingPurchaseLauncher(),
        strings = KeyStringProvider,
        auth = UnavailableAuthService,
        billing = billing,
        cloudFunctions = UnavailableCloudFunctionsService,
        livePresence = UnavailableLivePresenceService,
        cloudSync = UnavailableCloudSyncService,
        spreadsheet = AndroidSpreadsheetCodec()
    )

    @Test
    fun lifetimeGivesPremiumAndOneCloudGroup() = runBlocking {
        val vm = viewModel()
        assertFalse(vm.hasPremiumAccess.value)

        billing.activeProductIds.value = setOf(BillingProductIds.LIFETIME)

        waitUntil("Premium liberado pelo vitalício") { vm.hasPremiumAccess.value }
        assertTrue(vm.isLifetimeSupporter.value)
        assertFalse(vm.hasActiveSubscription.value)
        assertEquals(CloudPlanTier.SINGLE, vm.effectivePremiumPlanTier.value)
    }

    @Test
    fun multiSubscriptionWinsOverLifetimeWhileActive() = runBlocking {
        val vm = viewModel()
        billing.activeProductIds.value = setOf(BillingProductIds.LIFETIME, BillingProductIds.MULTI_GROUP)
        waitUntil("plano MULTI") { vm.effectivePremiumPlanTier.value == CloudPlanTier.MULTI }
        assertTrue(vm.hasActiveSubscription.value)

        // Assinatura acabou: o vitalício segura o plano SINGLE.
        billing.activeProductIds.value = setOf(BillingProductIds.LIFETIME)
        waitUntil("volta ao SINGLE") { vm.effectivePremiumPlanTier.value == CloudPlanTier.SINGLE }
        assertTrue(vm.hasPremiumAccess.value)
    }

    @Test
    fun onlyNewPurchasesAreLoggedAsPurchased() = runBlocking {
        viewModel()
        billing.purchaseEvents.emit(AcknowledgedPurchase("old", BillingProductIds.LIFETIME, isNew = false))
        billing.purchaseEvents.emit(AcknowledgedPurchase("new", BillingProductIds.LIFETIME, isNew = true))
        waitUntil("compra nova registrada") { telemetry.purchased.isNotEmpty() }
        assertEquals(listOf("LIFETIME" to false), telemetry.purchased)
    }
}
