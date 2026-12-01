package ru.greenmarket.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CartLogicTest {
    @Test fun quantityCannotBecomeNegative() {
        assertEquals(0, CartLogic.nextQuantity(0, -1))
        assertEquals(0, CartLogic.nextQuantity(1, -1))
        assertEquals(3, CartLogic.nextQuantity(2, 1))
    }

    @Test fun totalIncludesQuantitiesAndIgnoresUnknownProducts() {
        assertEquals(727, CartLogic.total(mapOf(1 to 2, 2 to 1, 99 to 5), mapOf(1 to 189, 2 to 349)))
        assertEquals(0, CartLogic.total(emptyMap(), mapOf(1 to 189)))
    }

    @Test fun checkoutRequiresANonBlankAddress() {
        assertFalse(CartLogic.addressIsValid("   "))
        assertTrue(CartLogic.addressIsValid("ул. Садовая, 1"))
    }
}
