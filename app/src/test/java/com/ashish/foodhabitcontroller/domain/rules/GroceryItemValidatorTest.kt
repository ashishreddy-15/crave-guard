package com.ashish.foodhabitcontroller.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GroceryItemValidatorTest {

    @Test
    fun `accepts genuine essential grocery list`() {
        val res = GroceryItemValidator.validateGroceryList("milk, banana, toothpaste, roasted chana")
        assertTrue(res is GroceryItemValidator.GroceryValidationResult.Valid)
        val valid = res as GroceryItemValidator.GroceryValidationResult.Valid
        assertEquals(listOf("milk", "banana", "toothpaste", "roasted chana"), valid.items)
    }

    @Test
    fun `rejects snack chips and soda disguised as grocery`() {
        val res = GroceryItemValidator.validateGroceryList("milk, lays chips, coke")
        assertTrue(res is GroceryItemValidator.GroceryValidationResult.Rejected)
        val rejected = res as GroceryItemValidator.GroceryValidationResult.Rejected
        assertTrue(rejected.flaggedWords.containsAll(listOf("lays", "chips", "coke")))
    }

    @Test
    fun `rejects empty input and gibberish`() {
        val empty = GroceryItemValidator.validateGroceryList("   ")
        assertTrue(empty is GroceryItemValidator.GroceryValidationResult.Rejected)

        val gibberish = GroceryItemValidator.validateGroceryList("asdf, 123")
        assertTrue(gibberish is GroceryItemValidator.GroceryValidationResult.Rejected)
    }
}
