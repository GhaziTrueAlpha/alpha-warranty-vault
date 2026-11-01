package com.example.warrantyvault

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WarrantyRulesTest {
    private fun item(
        purchase: String = "2024-01-31",
        months: Int = 24,
        reminder: Int = 14,
        returnDays: Int = 30,
        name: String = "Laptop",
        id: String = "w1"
    ) = Warranty(id = id, item = name, purchaseDate = purchase, warrantyMonths = months, returnWindowDays = returnDays, reminderDaysBefore = reminder)

    @Test
    fun monthEndClampsToLeapDayAndShortMonth() {
        assertEquals(LocalDate.of(2024, 2, 29), WarrantyRules.expiryFor("2023-11-30", 3))
        assertEquals(LocalDate.of(2025, 2, 28), WarrantyRules.expiryFor("2024-11-30", 3))
        assertEquals(LocalDate.of(2026, 2, 28), WarrantyRules.expiryFor("2025-08-31", 6))
    }

    @Test
    fun yearBoundaryAcrossLeapAndCommonYearsStaysStable() {
        assertEquals(LocalDate.of(2027, 2, 28), WarrantyRules.expiryFor("2026-11-30", 3))
        assertEquals(LocalDate.of(2028, 2, 29), WarrantyRules.expiryFor("2027-11-30", 3))
        assertEquals(LocalDate.of(2027, 1, 1), WarrantyRules.expiryFor("2026-01-01", 12))
        assertEquals(LocalDate.of(2024, 2, 29), WarrantyRules.addMonthsClamped(LocalDate.of(2024, 1, 31), 1))
    }

    @Test
    fun expiryRejectsInvalidInputs() {
        assertNull(WarrantyRules.expiryFor("2026-02-30", 12))
        assertNull(WarrantyRules.expiryFor("2026-1-5", 12))
        assertNull(WarrantyRules.expiryFor("2026-01-05", 0))
        assertNull(WarrantyRules.expiryFor("2026-01-05", 121))
        assertNull(WarrantyRules.parseDate(null))
    }

    @Test
    fun stateMovesFromActiveToExpiringToExpired() {
        val w = item(purchase = "2026-01-01", months = 12, reminder = 14)
        val expiry = LocalDate.of(2027, 1, 1)
        assertEquals(WarrantyState.ACTIVE, WarrantyRules.stateFor(w, expiry.minusDays(15)))
        assertEquals(WarrantyState.EXPIRING_SOON, WarrantyRules.stateFor(w, expiry.minusDays(14)))
        assertEquals(WarrantyState.EXPIRING_SOON, WarrantyRules.stateFor(w, expiry))
        assertEquals(WarrantyState.EXPIRED, WarrantyRules.stateFor(w, expiry.plusDays(1)))
        assertEquals(WarrantyState.INVALID, WarrantyRules.stateFor(item(purchase = "bad"), expiry))
    }

    @Test
    fun reminderClampsLeadAndAllowsZeroLead() {
        val w = item(purchase = "2026-01-01", months = 12, reminder = 400)
        assertEquals(LocalDate.of(2027, 1, 1).minusDays(120), WarrantyRules.reminderFor(w))
        val early = item(purchase = "2026-01-01", months = 6, reminder = -5)
        assertEquals(LocalDate.of(2026, 7, 1), WarrantyRules.reminderFor(early))
    }

    @Test
    fun returnWindowBoundaryIsInclusive() {
        val w = item(purchase = "2026-12-01", returnDays = 30)
        assertEquals("return by 2026-12-31", WarrantyRules.returnState(w, LocalDate.of(2026, 12, 31)))
        assertEquals("return closed", WarrantyRules.returnState(w, LocalDate.of(2027, 1, 1)))
        assertEquals("return unknown", WarrantyRules.returnState(item(returnDays = 400), LocalDate.of(2026, 12, 2)))
    }

    @Test
    fun validationFlagsOutOfRangeFields() {
        assertTrue(WarrantyRules.validate(item()).isEmpty())
        assertFalse(WarrantyRules.validate(item(months = 0)).isEmpty())
        assertFalse(WarrantyRules.validate(item(purchase = "2026-02-30")).isEmpty())
        assertFalse(WarrantyRules.validate(item(returnDays = -1)).isEmpty())
        assertFalse(WarrantyRules.validate(item(reminder = 121)).isEmpty())
        assertFalse(WarrantyRules.validate(item(name = "x".repeat(81))).isEmpty())
        assertFalse(WarrantyRules.validate(item().copy(receiptRef = "r".repeat(121))).isEmpty())
        assertFalse(WarrantyRules.validate(item().copy(id = " ")).isEmpty())
    }

    @Test
    fun displaySortPutsExpiringFirstThenActiveExpiredInvalid() {
        val on = LocalDate.of(2026, 12, 23)
        val list = listOf(
            item(id = "inv", purchase = "bad", name = "Broken", months = 12),
            item(id = "exp", purchase = "2024-01-01", months = 12, name = "Old phone"),
            item(id = "act", purchase = "2026-06-01", months = 24, reminder = 14, name = "Camera"),
            item(id = "soon", purchase = "2025-01-05", months = 24, reminder = 14, name = "Alpha"),
            item(id = "soon2", purchase = "2025-01-05", months = 24, reminder = 14, name = "Beta")
        )
        val sorted = WarrantyRules.sortForDisplay(list, on)
        assertEquals(listOf("soon", "soon2", "act", "exp", "inv"), sorted.map { it.id })
    }
}