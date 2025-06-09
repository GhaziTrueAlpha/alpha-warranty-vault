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
    fun returnDeadline(): LocalDate? = WarrantyRules.parseDate(purchaseDate)?.plusDays(returnWindowDays.coerceAtLeast(0).toLong())
    fun reminderDate(): LocalDate? = WarrantyRules.reminderFor(this)
    fun state(on: LocalDate = LocalDate.now()): WarrantyState = WarrantyRules.stateFor(this, on)
}

object WarrantyRules {
    const val MAX_MONTHS = 120
    const val MAX_REMINDER_DAYS = 120
    private val DATE_PATTERN = Regex("\\d{4}-\\d{2}-\\d{2}")

    fun parseDate(value: String?): LocalDate? {
        val text = value?.trim().orEmpty()
        if (!DATE_PATTERN.matches(text)) return null
        return try { LocalDate.parse(text) } catch (e: Exception) { null }
    }

    fun expiryFor(purchaseDate: String?, months: Int): LocalDate? {
        val start = parseDate(purchaseDate) ?: return null
        if (months !in 1..MAX_MONTHS) return null
        return start.plusMonths(months.toLong())
    }

    fun reminderFor(w: Warranty): LocalDate? {
        val expiry = expiryFor(w.purchaseDate, w.warrantyMonths) ?: return null
        return expiry.minusDays(w.reminderDaysBefore.coerceIn(0, MAX_REMINDER_DAYS).toLong())
    }

    fun stateFor(w: Warranty, on: LocalDate): WarrantyState {
        val expiry = expiryFor(w.purchaseDate, w.warrantyMonths) ?: return WarrantyState.INVALID
        if (on.isAfter(expiry)) return WarrantyState.EXPIRED
        val lead = w.reminderDaysBefore.coerceIn(0, MAX_REMINDER_DAYS)
        return if (!on.isBefore(expiry.minusDays(lead.toLong()))) WarrantyState.EXPIRING_SOON else WarrantyState.ACTIVE
    }

    fun returnState(w: Warranty, on: LocalDate): String {
        val start = parseDate(w.purchaseDate) ?: return "return unknown"
        if (w.returnWindowDays < 0) return "return unknown"
        val deadline = start.plusDays(w.returnWindowDays.toLong())
        return if (on.isAfter(deadline)) "return closed" else "return by " + deadline
    }

    fun validate(w: Warranty): List<String> {
        val errors = mutableListOf<String>()
        if (w.item.isBlank()) errors.add("item name is required")
        if (parseDate(w.purchaseDate) == null) errors.add("purchase date must be YYYY-MM-DD")
        if (w.warrantyMonths !in 1..MAX_MONTHS) errors.add("warranty months must be 1 to " + MAX_MONTHS)
        if (w.reminderDaysBefore !in 0..MAX_REMINDER_DAYS) errors.add("reminder days must be 0 to " + MAX_REMINDER_DAYS)
        return errors
    }
}