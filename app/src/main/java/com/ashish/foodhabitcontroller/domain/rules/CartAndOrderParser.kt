package com.ashish.foodhabitcontroller.domain.rules

import com.ashish.foodhabitcontroller.domain.model.PassType
import com.ashish.foodhabitcontroller.domain.model.SessionPass

/**
 * Pure Kotlin parser for extracting cart/order items, ₹ totals, and Grocery/Emergency
 * pass violations from on-screen text lines and food/UPI notifications (the latter are
 * only delivered in the full flavor). The app has no AccessibilityService.
 */
object CartAndOrderParser {

    enum class OrderType {
        FOOD_DELIVERY,
        ESSENTIAL_GROCERY,
        GROCERY_CHEAT,
        EMERGENCY_MEAL
    }

    data class ScreenParseResult(
        val extractedItems: List<String>,
        val extractedTotalRupees: Int?,
        val orderPlacedConfirmed: Boolean,
        val cheatDetected: Boolean,
        val cheatReason: String?
    )

    data class ParsedNotificationOrder(
        val sourceAppName: String,
        val packageName: String,
        val amountRupees: Int,
        val itemsSummary: String?,
        val isFromPaymentApp: Boolean
    )

    private val RUPEE_REGEX = Regex("""(?:₹|Rs\.?|INR)\s*([0-9,]+(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE)
    private val TOTAL_LABELS = listOf("to pay", "grand total", "bill total", "total payable", "amount paid", "you paid", "total")

    private val CONFIRMATION_PHRASES = listOf(
        "order placed",
        "order confirmed",
        "yay! order received",
        "preparing your order",
        "packing your order",
        "your order is on the way",
        "getting your order ready"
    )

    private val CHECKOUT_CONTEXT_MARKERS = listOf(
        "view cart", "to pay", "grand total", "bill details", "proceed to pay", "place order", "checkout", "item total"
    )

    private val SWIGGY_FOOD_TAB_MARKERS = listOf(
        "restaurants near you", "delivery time", "bestseller", "pure veg", "recommended for you", "menu", "add item"
    )

    private val UI_CHROME_EXACT = setOf(
        "view cart", "to pay", "grand total", "bill details", "proceed to pay", "place order",
        "apply coupon", "delivery tip", "cancellation policy", "item total", "delivery fee",
        "platform fee", "gst and restaurant charges", "handling charge", "checkout", "add",
        "instamart", "food", "grocery", "search", "home", "cart", "offers"
    )

    private val PROMO_SPAM_KEYWORDS = listOf(
        "% off", "flat ₹", "flat rs", "use code", "coupon", "hungry?", "craving",
        "free delivery on", "limited time", "order now", "miss you", "special offer", "cashback up to"
    )

    private val PAYMENT_VERBS = listOf("paid", "debited", "sent", "spent", "payment of", "completed")

    private val MERCHANT_HINTS = mapOf(
        "swiggy" to "Swiggy",
        "bundl" to "Swiggy",
        "zomato" to "Zomato",
        "eternal" to "Zomato",
        "zepto" to "Zepto",
        "kiranakart" to "Zepto",
        "blinkit" to "Blinkit",
        "grofers" to "Blinkit",
        "dominos" to "Domino's Pizza",
        "jubilant" to "Domino's Pizza",
        "eatsure" to "EatSure",
        "rebel foods" to "EatSure",
        "bigbasket" to "BigBasket"
    )

    private val FOOD_APP_NAMES = mapOf(
        "in.swiggy.android" to "Swiggy",
        "in.swiggy.instamart" to "Swiggy Instamart",
        "in.swiggy.snacc" to "Swiggy Snacc",
        "com.application.zomato" to "Zomato",
        "com.zeptoconsumerapp" to "Zepto",
        "com.zeptoconsumerapp.cafe" to "Zepto Cafe",
        "in.zeptocart.app" to "Zepto",
        "com.zeptocart" to "Zepto",
        "com.grofers.customerapp" to "Blinkit",
        "com.blinkit.customerapp" to "Blinkit",
        "com.blinkit.bistro" to "Bistro by Blinkit",
        "com.Dominos" to "Domino's Pizza",
        "com.dominos.funmobile" to "Domino's Pizza",
        "com.done.faasos" to "EatSure",
        "com.faasos.app" to "EatSure",
        "com.rebelfoods.eatsure" to "EatSure",
        "in.box8.android" to "EatClub",
        "com.bigbasket.mobileapp" to "BigBasket",
        "com.bigbasket.bbinstant" to "BB Instant",
        "com.il.mcdelivery" to "McDonald's",
        "com.mcdonalds.westside" to "McDonald's",
        "com.mcdonalds.app" to "McDonald's",
        "com.yum.kfc" to "KFC",
        "com.kfc.india" to "KFC",
        "in.burgerking" to "Burger King",
        "com.burgerking.in" to "Burger King",
        "com.magicpin.local" to "Magicpin",
        "com.magicpin.editor" to "Magicpin",
        "com.nearbuy.validate" to "Magicpin",
        "com.pizzahut.phd" to "Pizza Hut",
        "io.pizzahut.india" to "Pizza Hut"
    )

    private val UPI_PACKAGES = setOf(
        "com.google.android.apps.nbu.paisa.user",
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp",
        "com.whatsapp",
        "com.google.android.apps.messaging",
        "com.android.mms"
    )

    fun parseScreenTexts(
        packageName: String,
        nodes: List<String>,
        activePass: SessionPass?
    ): ScreenParseResult {
        val cleaned = nodes.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) {
            return ScreenParseResult(emptyList(), null, false, false, null)
        }

        val combinedLower = cleaned.joinToString("\n").lowercase()
        val inCheckoutOrCart = CHECKOUT_CONTEXT_MARKERS.any { combinedLower.contains(it) }
        val orderConfirmed = CONFIRMATION_PHRASES.any { combinedLower.contains(it) }

        val extractedTotal = extractBestTotalRupees(cleaned)
        val extractedItems = extractLikelyCartItems(cleaned, activePass)

        var cheatDetected = false
        var cheatReason: String? = null

        if (activePass?.passType == PassType.GROCERY_PASS) {
            if (packageName == "in.swiggy.android") {
                val hasFoodTabMarkers = SWIGGY_FOOD_TAB_MARKERS.count { combinedLower.contains(it) } >= 2
                if (hasFoodTabMarkers && !combinedLower.contains("instamart")) {
                    cheatDetected = true
                    cheatReason = "Switched to Swiggy Restaurant Food tab during a Grocery Pass."
                }
            } else if (packageName.contains("zepto", ignoreCase = true)) {
                val hasZeptoCafe = combinedLower.contains("zepto cafe") &&
                    (combinedLower.contains("prepared fresh") ||
                        combinedLower.contains("bestseller") ||
                        combinedLower.contains("cafe menu"))
                if (hasZeptoCafe) {
                    cheatDetected = true
                    cheatReason = "Switched to Zepto Cafe food tab during a Grocery Pass."
                }
            }

            if (!cheatDetected && (inCheckoutOrCart || orderConfirmed)) {
                val itemTextToCheck = if (extractedItems.isNotEmpty()) {
                    extractedItems.joinToString(" , ")
                } else {
                    cleaned.joinToString(" , ")
                }
                val blocked = GroceryItemValidator.findBlockedTerms(itemTextToCheck)
                if (blocked.isNotEmpty()) {
                    cheatDetected = true
                    cheatReason = "Blocked snack/food items in cart during Grocery Pass: ${blocked.joinToString(", ")}."
                }
            }
        } else if (activePass?.passType == PassType.EMERGENCY_UNLOCKED && (inCheckoutOrCart || orderConfirmed)) {
            val check = EmergencyPassManager.validateEmergencyCart(
                detectedItems = if (extractedItems.isNotEmpty()) extractedItems else cleaned,
                detectedTotalRupees = extractedTotal
            )
            if (!check.isAllowed) {
                cheatDetected = true
                cheatReason = check.violationReason
            }
        }

        return ScreenParseResult(
            extractedItems = extractedItems,
            extractedTotalRupees = extractedTotal,
            orderPlacedConfirmed = orderConfirmed,
            cheatDetected = cheatDetected,
            cheatReason = cheatReason
        )
    }

    fun parseNotification(
        packageName: String,
        title: String,
        text: String,
        hasRecentFoodSession: Boolean
    ): ParsedNotificationOrder? {
        val combined = "$title $text".trim()
        if (combined.isBlank()) return null
        val lower = combined.lowercase()

        // Never treat promo spam as a real order.
        if (PROMO_SPAM_KEYWORDS.any { lower.contains(it) }) {
            return null
        }

        val amount = extractAllAmounts(combined).firstOrNull() ?: return null

        val directFoodAppName = FOOD_APP_NAMES[packageName]
            ?: KnownFoodAppMatcher.matchFoodApp(packageName)?.appName
        if (directFoodAppName != null) {
            val looksLikeOrderConfirmation = CONFIRMATION_PHRASES.any { lower.contains(it) } ||
                lower.contains("order #") ||
                lower.contains("order id") ||
                lower.contains("paid") ||
                lower.contains("delivered") ||
                lower.contains("assigned")
            if (!looksLikeOrderConfirmation) return null

            return ParsedNotificationOrder(
                sourceAppName = directFoodAppName,
                packageName = packageName,
                amountRupees = amount,
                itemsSummary = extractItemsFromNotificationText(combined),
                isFromPaymentApp = false
            )
        }

        val isPaymentSource = packageName in UPI_PACKAGES ||
            lower.contains("upi") ||
            lower.contains("a/c") ||
            lower.contains("debited")

        if (!isPaymentSource) return null
        if (PAYMENT_VERBS.none { lower.contains(it) }) return null

        val matchedMerchant = MERCHANT_HINTS.entries.firstOrNull { (key, _) -> lower.contains(key) }
        if (matchedMerchant != null) {
            return ParsedNotificationOrder(
                sourceAppName = matchedMerchant.value,
                packageName = packageName,
                amountRupees = amount,
                itemsSummary = null,
                isFromPaymentApp = true
            )
        }

        if (hasRecentFoodSession) {
            return ParsedNotificationOrder(
                sourceAppName = "Food Delivery (UPI)",
                packageName = packageName,
                amountRupees = amount,
                itemsSummary = null,
                isFromPaymentApp = true
            )
        }

        return null
    }

    private fun extractBestTotalRupees(lines: List<String>): Int? {
        // 1. Prefer an amount on the same line or immediately following a Total/To-Pay label.
        for (i in lines.indices) {
            val lineLower = lines[i].lowercase()
            if (TOTAL_LABELS.any { lineLower.contains(it) }) {
                extractAllAmounts(lines[i]).lastOrNull()?.let { return it }
                if (i + 1 < lines.size) {
                    extractAllAmounts(lines[i + 1]).firstOrNull()?.let { return it }
                }
            }
        }
        // 2. Fallback: largest plausible bill amount in 20..10000
        return lines.flatMap { extractAllAmounts(it) }
            .filter { it in 20..10_000 }
            .maxOrNull()
    }

    private fun extractAllAmounts(text: String): List<Int> {
        return RUPEE_REGEX.findAll(text).mapNotNull { match ->
            val rawNum = match.groupValues[1].replace(",", "")
            val parsed = rawNum.toDoubleOrNull()?.toInt()
            if (parsed != null && parsed in 10..20_000) parsed else null
        }.toList()
    }

    private fun extractLikelyCartItems(lines: List<String>, activePass: SessionPass?): List<String> {
        val qtyPattern = Regex("""^(?:[1-9]\s*[xX]\s+(.+)|(.+?)\s+[xX]\s*[1-9])$""")
        val candidates = mutableListOf<String>()

        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase()
            if (lower in UI_CHROME_EXACT) continue
            if (RUPEE_REGEX.containsMatchIn(line) && line.length < 12) continue

            val qtyMatch = qtyPattern.find(line)
            if (qtyMatch != null) {
                val itemName = (qtyMatch.groupValues[1].ifBlank { qtyMatch.groupValues[2] }).trim()
                if (itemName.length >= 3 && itemName.lowercase() !in UI_CHROME_EXACT) {
                    candidates.add(itemName)
                }
                continue
            }

            // Capture explicit item names appearing near price lines or matching blocked terms in cart
            val hasNextLinePrice = i + 1 < lines.size && RUPEE_REGEX.matches(lines[i + 1].trim())
            val looksLikeItemLine = line.length in 3..55 &&
                line.any { it.isLetter() } &&
                !lower.contains("fee") &&
                !lower.contains("tax") &&
                !lower.contains("gst") &&
                !lower.contains("discount") &&
                !lower.contains("coupon") &&
                !lower.contains("address") &&
                !lower.contains("mins") &&
                !lower.contains("total")

            if (hasNextLinePrice && looksLikeItemLine) {
                candidates.add(line)
            } else if (activePass != null && GroceryItemValidator.findBlockedTerms(line).isNotEmpty() && line.length <= 60) {
                candidates.add(line)
            }
        }

        return candidates.distinct().take(10)
    }

    private fun extractItemsFromNotificationText(text: String): String? {
        val marker = Regex("""(?:items?|for|ordered)\s*:\s*([^.\n]+)""", RegexOption.IGNORE_CASE)
        return marker.find(text)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }
}
