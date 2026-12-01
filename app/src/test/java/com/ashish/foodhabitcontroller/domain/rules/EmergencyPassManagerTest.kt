package com.ashish.foodhabitcontroller.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyPassManagerTest {

    @Test
    fun `enforces rolling 30 day cooldown`() {
        val now = 1_700_000_000_000L
        assertTrue(EmergencyPassManager.canRequestEmergencyPass(null, now).isEligible)

        val twentyNineDaysAgo = now - 29L * 24L * 3600_000L
        val blocked = EmergencyPassManager.canRequestEmergencyPass(twentyNineDaysAgo, now)
        assertFalse(blocked.isEligible)
        assertEquals(1, blocked.daysRemaining)

        val thirtyOneDaysAgo = now - 31L * 24L * 3600_000L
        assertTrue(EmergencyPassManager.canRequestEmergencyPass(thirtyOneDaysAgo, now).isEligible)
    }

    @Test
    fun `enforces 10 minute delayed unlock and 15 minute claim window`() {
        val start = 1_700_000_000_000L
        val req = EmergencyPassManager.createDelayedRequest(start, "PG mess closed")

        // At 9 minutes: still locked
        assertNull(EmergencyPassManager.claimSessionPass(req, "com.application.zomato", "Zomato", start + 9 * 60_000L))

        // At 11 minutes: claimable
        val pass = EmergencyPassManager.claimSessionPass(req, "com.application.zomato", "Zomato", start + 11 * 60_000L)
        assertNotNull(pass)
        assertEquals(220, pass!!.maxSpendCapRupees)

        // At 26 minutes: claim window expired
        assertNull(EmergencyPassManager.claimSessionPass(req, "com.application.zomato", "Zomato", start + 26 * 60_000L))
    }

    @Test
    fun `plain meal emergency cart allows khichdi under 220 and rejects biryani or over cap`() {
        val plain = EmergencyPassManager.validateEmergencyCart(listOf("Curd Rice x1", "Dal Khichdi"), 180)
        assertTrue(plain.isAllowed)

        val junk = EmergencyPassManager.validateEmergencyCart(listOf("Chicken Biryani"), 190)
        assertFalse(junk.isAllowed)

        val overCap = EmergencyPassManager.validateEmergencyCart(listOf("Plain Dal Thali"), 260)
        assertFalse(overCap.isAllowed)
    }
}
