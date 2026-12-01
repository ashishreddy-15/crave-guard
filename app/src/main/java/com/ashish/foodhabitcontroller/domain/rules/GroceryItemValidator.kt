package com.ashish.foodhabitcontroller.domain.rules

/**
 * Validates that a Grocery Pass shopping list contains only genuine essentials
 * and rejects snack, dessert, beverage, or restaurant cravings.
 */
object GroceryItemValidator {

    sealed class GroceryValidationResult {
        data class Valid(val items: List<String>) : GroceryValidationResult()
        data class Rejected(val flaggedWords: List<String>, val reason: String) : GroceryValidationResult()
    }

    val BLOCKED_JUNK_TERMS: List<String> = listOf(
        "chips", "lays", "kurkure", "nachos", "pringles", "cheetos", "doritos", "popcorn",
        "coke", "pepsi", "thums up", "thumbs up", "sprite", "fanta", "mirinda", "mountain dew",
        "cold drink", "soft drink", "soda", "energy drink", "red bull", "monster", "sting",
        "ice cream", "icecream", "cornetto", "magnum", "kulfi", "gelato", "sundae",
        "chocolate", "cadbury", "dairy milk", "kitkat", "snickers", "perk", "munch", "five star",
        "oreo", "biscuit", "biscuits", "cookie", "cookies", "cream roll",
        "cake", "pastry", "brownie", "donut", "doughnut", "muffin", "cupcake", "waffle", "pancake",
        "gulab jamun", "rasmalai", "jalebi", "laddu", "halwa", "dessert", "sweet", "sweets",
        "maggi", "noodles", "yippee", "ramen", "pasta", "macaroni",
        "pizza", "burger", "fries", "french fries", "momos", "momo", "roll", "kathi roll",
        "shawarma", "biryani", "fried rice", "manchurian", "paneer tikka", "chilli chicken",
        "chicken", "samosa", "kachori", "pakora", "vada pav", "pav bhaji", "chaat",
        "namkeen", "bhujia", "sev", "mixture", "milkshake", "thickshake", "boba", "cold coffee"
    )

    private val GIBBERISH_WORDS = setOf(
        "asdf", "qwer", "qwerty", "zxcv", "test", "none", "nothing", "na", "abc", "xyz", "misc", "stuff", "things"
    )

    private val VOWELS = setOf('a', 'e', 'i', 'o', 'u')

    private val blockedPatterns: List<Pair<String, Regex>> = BLOCKED_JUNK_TERMS.map { term ->
        term to Regex("\\b${Regex.escape(term)}\\b", RegexOption.IGNORE_CASE)
    }

    fun validateGroceryList(rawInput: String): GroceryValidationResult {
        val items = rawInput
            .split(',', '\n', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (items.isEmpty()) {
            return GroceryValidationResult.Rejected(
                flaggedWords = emptyList(),
                reason = "Enter 1 to 6 essential grocery items (for example: milk, bananas, soap)."
            )
        }

        if (items.size > 6) {
            return GroceryValidationResult.Rejected(
                flaggedWords = emptyList(),
                reason = "Limit essential grocery passes to at most 6 specific items."
            )
        }

        for (item in items) {
            val lettersOnly = item.filter { it.isLetter() }.lowercase()
            if (lettersOnly.length < 2) {
                return GroceryValidationResult.Rejected(
                    flaggedWords = listOf(item),
                    reason = "'$item' is too short. Write the actual item name."
                )
            }
            if (lettersOnly in GIBBERISH_WORDS ||
                lettersOnly.toSet().size == 1 ||
                (lettersOnly.length >= 4 && lettersOnly.none { it in VOWELS })
            ) {
                return GroceryValidationResult.Rejected(
                    flaggedWords = listOf(item),
                    reason = "'$item' looks like placeholder text. Type real essentials you need."
                )
            }
        }

        val flagged = findBlockedTerms(items.joinToString(" , "))
        if (flagged.isNotEmpty()) {
            return GroceryValidationResult.Rejected(
                flaggedWords = flagged,
                reason = "Grocery Pass is for essentials only. Blocked craving items: ${flagged.joinToString(", ")}."
            )
        }

        return GroceryValidationResult.Valid(items)
    }

    fun findBlockedTerms(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return blockedPatterns
            .filter { (_, regex) -> regex.containsMatchIn(text) }
            .map { (term, _) -> term }
            .distinct()
    }
}
