package com.ashish.foodhabitcontroller.domain.rules

import com.ashish.foodhabitcontroller.domain.model.AppCategory
import com.ashish.foodhabitcontroller.domain.model.GuardedAppInfo

/**
 * Matches known Indian food delivery and quick-commerce apps by Play Store package ID
 * as well as safe brand/package fallbacks (ignoring rider, partner, system, and UPI apps).
 */
object KnownFoodAppMatcher {

    private val EXACT_PACKAGES: Map<String, Pair<String, AppCategory>> = mapOf(
        // Zepto
        "com.zeptoconsumerapp" to ("Zepto" to AppCategory.HYBRID_GROCERY),
        "in.zeptocart.app" to ("Zepto" to AppCategory.HYBRID_GROCERY),
        "com.zeptocart" to ("Zepto" to AppCategory.HYBRID_GROCERY),
        "com.zeptoconsumerapp.cafe" to ("Zepto Cafe" to AppCategory.PURE_FOOD),

        // Swiggy
        "in.swiggy.android" to ("Swiggy" to AppCategory.HYBRID_GROCERY),
        "in.swiggy.instamart" to ("Swiggy Instamart" to AppCategory.HYBRID_GROCERY),
        "in.swiggy.snacc" to ("Swiggy Snacc" to AppCategory.PURE_FOOD),

        // Blinkit
        "com.grofers.customerapp" to ("Blinkit" to AppCategory.HYBRID_GROCERY),
        "com.blinkit.customerapp" to ("Blinkit" to AppCategory.HYBRID_GROCERY),
        "com.blinkit.bistro" to ("Bistro by Blinkit" to AppCategory.PURE_FOOD),

        // Zomato
        "com.application.zomato" to ("Zomato" to AppCategory.PURE_FOOD),

        // BigBasket
        "com.bigbasket.mobileapp" to ("BigBasket" to AppCategory.HYBRID_GROCERY),
        "com.bigbasket.bbinstant" to ("BB Instant" to AppCategory.HYBRID_GROCERY),

        // Domino's
        "com.Dominos" to ("Domino's Pizza" to AppCategory.PURE_FOOD),
        "com.dominos.funmobile" to ("Domino's Pizza" to AppCategory.PURE_FOOD),

        // EatSure / Faasos / EatClub
        "com.done.faasos" to ("EatSure" to AppCategory.PURE_FOOD),
        "com.faasos.app" to ("EatSure" to AppCategory.PURE_FOOD),
        "com.rebelfoods.eatsure" to ("EatSure" to AppCategory.PURE_FOOD),
        "in.box8.android" to ("EatClub" to AppCategory.PURE_FOOD),

        // Magicpin
        "com.magicpin.local" to ("Magicpin" to AppCategory.PURE_FOOD),
        "com.magicpin.editor" to ("Magicpin" to AppCategory.PURE_FOOD),
        "com.nearbuy.validate" to ("Magicpin" to AppCategory.PURE_FOOD),

        // QSR apps
        "com.il.mcdelivery" to ("McDonald's" to AppCategory.PURE_FOOD),
        "com.mcdonalds.westside" to ("McDonald's" to AppCategory.PURE_FOOD),
        "com.mcdonalds.app" to ("McDonald's" to AppCategory.PURE_FOOD),
        "com.yum.kfc" to ("KFC" to AppCategory.PURE_FOOD),
        "com.kfc.india" to ("KFC" to AppCategory.PURE_FOOD),
        "in.burgerking" to ("Burger King" to AppCategory.PURE_FOOD),
        "com.burgerking.in" to ("Burger King" to AppCategory.PURE_FOOD),
        "com.pizzahut.phd" to ("Pizza Hut" to AppCategory.PURE_FOOD),
        "io.pizzahut.india" to ("Pizza Hut" to AppCategory.PURE_FOOD)
    )

    private val IGNORED_PACKAGE_PREFIXES = listOf(
        "com.ashish.foodhabitcontroller",
        "com.android.",
        "com.google.android.",
        "android"
    )

    private val EXCLUDED_KEYWORDS = listOf(
        "partner", "rider", "deliverypartner", "deliveryapp", "merchant",
        "fleet", "storemanager", "paisa", "phonepe", "paytm", "upi"
    )

    private data class BrandRule(
        val keywords: List<String>,
        val defaultName: String,
        val category: AppCategory
    )

    private val BRAND_RULES = listOf(
        BrandRule(listOf("zepto cafe"), "Zepto Cafe", AppCategory.PURE_FOOD),
        BrandRule(listOf("zepto"), "Zepto", AppCategory.HYBRID_GROCERY),
        BrandRule(listOf("blinkit", "grofers"), "Blinkit", AppCategory.HYBRID_GROCERY),
        BrandRule(listOf("swiggy"), "Swiggy", AppCategory.HYBRID_GROCERY),
        BrandRule(listOf("bigbasket"), "BigBasket", AppCategory.HYBRID_GROCERY),
        BrandRule(listOf("zomato"), "Zomato", AppCategory.PURE_FOOD),
        BrandRule(listOf("eatsure", "faasos", "eatclub"), "EatSure", AppCategory.PURE_FOOD),
        BrandRule(listOf("dominos", "domino's"), "Domino's Pizza", AppCategory.PURE_FOOD),
        BrandRule(listOf("magicpin"), "Magicpin", AppCategory.PURE_FOOD),
        BrandRule(listOf("mcdelivery"), "McDonald's", AppCategory.PURE_FOOD)
    )

    fun matchFoodApp(packageName: String, appLabel: String? = null): GuardedAppInfo? {
        if (packageName.isBlank()) return null

        val exact = EXACT_PACKAGES[packageName]
        if (exact != null) {
            return GuardedAppInfo(
                packageName = packageName,
                appName = appLabel?.takeIf { it.isNotBlank() } ?: exact.first,
                category = exact.second,
                isEnabled = true
            )
        }

        val pkgLower = packageName.lowercase()
        if (IGNORED_PACKAGE_PREFIXES.any { pkgLower == it || pkgLower.startsWith(it) }) {
            return null
        }

        val labelLower = appLabel?.lowercase().orEmpty()
        if (EXCLUDED_KEYWORDS.any { pkgLower.contains(it) || labelLower.contains(it) }) {
            return null
        }

        for (rule in BRAND_RULES) {
            val matched = rule.keywords.any { kw ->
                val compactKw = kw.replace(" ", "").replace("'", "")
                pkgLower.contains(compactKw) || containsWordOrPhrase(labelLower, kw)
            }
            if (matched) {
                return GuardedAppInfo(
                    packageName = packageName,
                    appName = appLabel?.takeIf { it.isNotBlank() } ?: rule.defaultName,
                    category = rule.category,
                    isEnabled = true
                )
            }
        }

        return null
    }

    private fun containsWordOrPhrase(text: String, phrase: String): Boolean {
        if (text.isBlank()) return false
        return Regex("\\b${Regex.escape(phrase)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)
    }
}
