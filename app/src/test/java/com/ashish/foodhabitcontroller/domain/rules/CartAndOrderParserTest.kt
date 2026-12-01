package com.ashish.foodhabitcontroller.domain.rules

import com.ashish.foodhabitcontroller.domain.model.PassType
import com.ashish.foodhabitcontroller.domain.model.SessionPass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CartAndOrderParserTest {

    @Test
    fun `extracts items and grand total from checkout screen`() {
        val nodes = listOf(
            "Paneer Butter Masala x1",
            "₹220",
            "Butter Naan x2",
            "₹60",
            "Delivery Fee",
            "₹25",
            "To Pay",
            "₹285",
            "Order placed"
        )
        val result = CartAndOrderParser.parseScreenTexts("com.application.zomato", nodes, null)
        assertEquals(285, result.extractedTotalRupees)
        assertTrue(result.extractedItems.any { it.contains("Paneer Butter Masala") })
        assertTrue(result.orderPlacedConfirmed)
        assertFalse(result.cheatDetected)
    }

    @Test
    fun `detects grocery cheat when blinkit cart contains maggi or oreo`() {
        val groceryPass = SessionPass(
            packageName = "com.grofers.customerapp",
            appName = "Blinkit",
            passType = PassType.GROCERY_PASS,
            allowedGroceryItems = listOf("milk", "bananas"),
            startedAtMs = 1000L,
            expiresAtMs = 300_000L
        )
        val nodes = listOf(
            "View Cart",
            "Amul Taaza Milk x1",
            "Maggi 2-Minute Noodles x2",
            "Oreo Biscuit x1",
            "To Pay",
            "₹145"
        )
        val result = CartAndOrderParser.parseScreenTexts("com.grofers.customerapp", nodes, groceryPass)
        assertTrue(result.cheatDetected)
        assertNotNull(result.cheatReason)
    }

    @Test
    fun `parses upi notification and ignores promo spam`() {
        val upi = CartAndOrderParser.parseNotification(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Paid ₹245.00 to Zomato Limited",
            text = "Sent ₹245 via UPI to Zomato",
            hasRecentFoodSession = false
        )
        assertNotNull(upi)
        assertEquals(245, upi!!.amountRupees)
        assertEquals("Zomato", upi.sourceAppName)

        val promo = CartAndOrderParser.parseNotification(
            packageName = "in.swiggy.android",
            title = "Hungry? Get 60% OFF up to ₹120!",
            text = "Use code SWIGGY60 on your next order now",
            hasRecentFoodSession = false
        )
        assertNull(promo)
    }

    @Test
    fun `detects Zepto Cafe tab cheat during Grocery Pass and parses Zepto notification`() {
        val groceryPass = SessionPass(
            packageName = "com.zeptoconsumerapp",
            appName = "Zepto",
            passType = PassType.GROCERY_PASS,
            allowedGroceryItems = listOf("milk", "eggs"),
            startedAtMs = 1000L,
            expiresAtMs = 300_000L
        )
        val cafeNodes = listOf("Zepto Cafe", "Prepared Fresh", "Vietnamese Cold Coffee", "Add")
        val screenResult = CartAndOrderParser.parseScreenTexts("com.zeptoconsumerapp", cafeNodes, groceryPass)
        assertTrue(screenResult.cheatDetected)
        assertNotNull(screenResult.cheatReason)

        val notif = CartAndOrderParser.parseNotification(
            packageName = "com.zeptoconsumerapp",
            title = "Order confirmed",
            text = "Order #ZP9921 placed! Paid ₹185",
            hasRecentFoodSession = true
        )
        assertNotNull(notif)
        assertEquals("Zepto", notif!!.sourceAppName)
        assertEquals(185, notif.amountRupees)
    }
}
