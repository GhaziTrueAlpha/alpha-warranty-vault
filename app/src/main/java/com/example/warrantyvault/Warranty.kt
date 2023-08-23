package com.example.warrantyvault

import java.time.LocalDate

enum class WarrantyState { ACTIVE, EXPIRING_SOON, EXPIRED, INVALID }

data class Warranty(
    val id: String,
    val item: String,
    val purchaseDate: String,
    val warrantyMonths: Int,
    val returnWindowDays: Int = 30,
    val reminderDaysBefore: Int = 14,
    val receiptRef: String = ""
) {
    fun expiryDate(): LocalDate? = WarrantyRules.expiryFor(purchaseDate, warrantyMonths)
    fun state(on: LocalDate = LocalDate.now()): WarrantyState = WarrantyRules.stateFor(this, on)
}

object WarrantyRules {
    fun expiryFor(purchaseDate: String?, months: Int): LocalDate? {
        if (purchaseDate.isNullOrBlank() || months !in 1..120) return null
        return try {
            LocalDate.parse(purchaseDate.trim()).plusMonths(months.toLong())
        } catch (e: Exception) {
            null
        }
    }

    fun stateFor(w: Warranty, on: LocalDate): WarrantyState {
        val expiry = expiryFor(w.purchaseDate, w.warrantyMonths) ?: return WarrantyState.INVALID
        return if (on.isAfter(expiry)) WarrantyState.EXPIRED else WarrantyState.ACTIVE
    }

    fun validate(w: Warranty): List<String> {
        val errors = mutableListOf<String>()
        if (w.item.isBlank()) errors.add("item name is required")
        if (expiryFor(w.purchaseDate, w.warrantyMonths) == null) errors.add("enter a real YYYY-MM-DD date and 1 to 120 months")
        return errors
    }
}