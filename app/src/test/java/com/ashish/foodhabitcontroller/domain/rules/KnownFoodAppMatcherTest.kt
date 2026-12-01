package com.ashish.foodhabitcontroller.domain.rules

import com.ashish.foodhabitcontroller.domain.model.AppCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class KnownFoodAppMatcherTest {

    @Test
    fun `matches official Zepto and Zepto Cafe package ids`() {
        val zepto = KnownFoodAppMatcher.matchFoodApp("com.zeptoconsumerapp", "Zepto")
        assertNotNull(zepto)
        assertEquals("Zepto", zepto!!.appName)
        assertEquals(AppCategory.HYBRID_GROCERY, zepto.category)

        val zeptoCafe = KnownFoodAppMatcher.matchFoodApp("com.zeptoconsumerapp.cafe", "Zepto Cafe")
        assertNotNull(zeptoCafe)
        assertEquals("Zepto Cafe", zeptoCafe!!.appName)
        assertEquals(AppCategory.PURE_FOOD, zeptoCafe.category)
    }

    @Test
    fun `matches regional and label variants for food apps`() {
        val zeptoVariant = KnownFoodAppMatcher.matchFoodApp("com.zepto.delivery.india", "Zepto: 10-Min Delivery")
        assertNotNull(zeptoVariant)
        assertEquals(AppCategory.HYBRID_GROCERY, zeptoVariant!!.category)

        val eatsure = KnownFoodAppMatcher.matchFoodApp("com.done.faasos", "EatSure")
        assertNotNull(eatsure)
        assertEquals(AppCategory.PURE_FOOD, eatsure!!.category)

        val dominos = KnownFoodAppMatcher.matchFoodApp("com.dominos.funmobile", "Domino's")
        assertNotNull(dominos)
        assertEquals(AppCategory.PURE_FOOD, dominos!!.category)
    }

    @Test
    fun `ignores rider partner payment and self packages`() {
        assertNull(KnownFoodAppMatcher.matchFoodApp("in.swiggy.deliveryapp", "Swiggy Delivery Partner"))
        assertNull(KnownFoodAppMatcher.matchFoodApp("com.zepto.rider", "Zepto Rider"))
        assertNull(KnownFoodAppMatcher.matchFoodApp("com.phonepe.app", "PhonePe"))
        assertNull(KnownFoodAppMatcher.matchFoodApp("com.ashish.foodhabitcontroller", "CraveGuard"))
    }
}
