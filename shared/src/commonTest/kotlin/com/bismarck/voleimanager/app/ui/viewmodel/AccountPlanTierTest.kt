package com.bismarck.voleimanager.app.ui.viewmodel

import com.bismarck.voleimanager.app.util.AppAuthUser
import com.bismarck.voleimanager.app.util.AppDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class AccountPlanTierTest {

    private val now = AppDateTime.isoInstantToMillis("2026-12-19T12:00:00Z")!!

    private fun user(
        tier: String? = null,
        expiresAt: String? = null,
        lifetime: Boolean = false,
        anonymous: Boolean = false
    ) = AppAuthUser(
        uid = "u1", email = "a@b.c", nickname = null, fullName = null, birthDate = null,
        photoBase64 = null, photoUrl = null, emailVerified = true, hasPasswordProvider = true,
        isAnonymous = anonymous, entitlementTier = tier, entitlementExpiresAt = expiresAt,
        lifetimeActive = lifetime
    )

    @Test
    fun noUserOrNoEntitlementIsFree() {
        assertEquals(CloudPlanTier.NONE, accountPlanTierOf(null, now))
        assertEquals(CloudPlanTier.NONE, accountPlanTierOf(user(), now))
    }

    @Test
    fun subscriptionCountsOnlyUntilItExpires() {
        assertEquals(CloudPlanTier.MULTI, accountPlanTierOf(user("MULTI", "2027-01-19T12:00:00.000Z"), now))
        assertEquals(CloudPlanTier.NONE, accountPlanTierOf(user("MULTI", "2026-12-01T12:00:00.000Z"), now))
        assertEquals(CloudPlanTier.NONE, accountPlanTierOf(user("SINGLE", null), now))
    }

    @Test
    fun lifetimeIsSingleAndAnActiveMultiWins() {
        assertEquals(CloudPlanTier.SINGLE, accountPlanTierOf(user(lifetime = true), now))
        assertEquals(CloudPlanTier.MULTI, accountPlanTierOf(user("MULTI", "2027-01-19T12:00:00Z", lifetime = true), now))
        assertEquals(CloudPlanTier.SINGLE, accountPlanTierOf(user("MULTI", "2026-01-19T12:00:00Z", lifetime = true), now))
    }

    @Test
    fun anonymousSessionHasNoPlan() {
        assertEquals(CloudPlanTier.NONE, accountPlanTierOf(user(lifetime = true, anonymous = true), now))
    }
}
