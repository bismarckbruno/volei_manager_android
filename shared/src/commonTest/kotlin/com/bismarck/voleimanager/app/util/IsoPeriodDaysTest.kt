package com.bismarck.voleimanager.app.util

import kotlin.test.Test
import kotlin.test.assertEquals

/** Períodos das fases de preço da Play (teste grátis de 7 dias pode vir como P7D ou P1W). */
class IsoPeriodDaysTest {
    @Test
    fun readsPlayBillingPeriods() {
        assertEquals(7, isoPeriodDays("P7D"))
        assertEquals(7, isoPeriodDays("P1W"))
        assertEquals(3, isoPeriodDays("P3D"))
        assertEquals(30, isoPeriodDays("P1M"))
        assertEquals(365, isoPeriodDays("P1Y"))
        assertEquals(0, isoPeriodDays("algo"))
    }
}
