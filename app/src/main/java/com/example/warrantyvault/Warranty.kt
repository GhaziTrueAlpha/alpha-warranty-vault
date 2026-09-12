package com.example.warrantyvault

import java.time.LocalDate
import java.time.YearMonth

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
    fun returnDeadline(): LocalDate? = WarrantyRules.parseDate(purchaseDate)?.plusDays(returnWindowDays.coerceIn(0, 365).toLong())
    fun reminderDate(): LocalDate? = WarrantyRules.reminderFor(this)
    fun state(on: LocalDate = LocalDate.now()): WarrantyState = WarrantyRules.stateFor(this, on)
}

object WarrantyRules {
    const val MAX_MONTHS = 120
    const val MAX_REMINDER_DAYS = 120
    const val MAX_RETURN_DAYS = 365
    private val DATE_PATTERN = Regex("\\d{4}-\\d{2}-\\d{2}")

    fun parseDate(value: String?): LocalDate? {
        val text = value?.trim().orEmpty()
        if (!DATE_PATTERN.matches(text)) return null
        return try { LocalDate.parse(text) } catch (e: Exception) { null }
    }

    fun addMonthsClamped(date: LocalDate, months: Int): LocalDate {
        val total = date.year * 12 + (date.monthValue - 1) + months
        val year = Math.floorDiv(total, 12)
        val month = Math.floorMod(total, 12) + 1
        val lastDay = YearMonth.of(year, month).lengthOfMonth()
        return LocalDate.of(year, month, minOf(date.dayOfMonth, lastDay))
    }

    fun expiryFor(purchaseDate: String?, months: Int): LocalDate? {
        val start = parseDate(purchaseDate) ?: return null
        if (months !in 1..MAX_MONTHS) return null
        return addMonthsClamped(start, months)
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
        if (w.returnWindowDays !in 0..MAX_RETURN_DAYS) return "return unknown"
        val deadline = start.plusDays(w.returnWindowDays.toLong())
        return if (on.isAfter(deadline)) "return closed" else "return by " + deadline
    }

    fun validate(w: Warranty): List<String> {
        val errors = mutableListOf<String>()
        if (w.id.isBlank() || w.id.length > 64) errors.add("id must be 1 to 64 characters")
        if (w.item.isBlank() || w.item.length > 80) errors.add("item must be 1 to 80 characters")
        if (parseDate(w.purchaseDate) == null) errors.add("purchase date must be a real YYYY-MM-DD date")
        if (w.warrantyMonths !in 1..MAX_MONTHS) errors.add("warranty months must be 1 to " + MAX_MONTHS)
        if (w.returnWindowDays !in 0..MAX_RETURN_DAYS) errors.add("return window must be 0 to " + MAX_RETURN_DAYS + " days")
        if (w.reminderDaysBefore !in 0..MAX_REMINDER_DAYS) errors.add("reminder days must be 0 to " + MAX_REMINDER_DAYS)
        if (w.receiptRef.length > 120) errors.add("receipt reference must be at most 120 characters")
        return errors
    }

    fun sortForDisplay(items: List<Warranty>, on: LocalDate): List<Warranty> {
        val order = mapOf(
            WarrantyState.EXPIRING_SOON to 0,
            WarrantyState.ACTIVE to 1,
            WarrantyState.EXPIRED to 2,
            WarrantyState.INVALID to 3
        )
        return items.sortedWith(
            compareBy<Warranty> { order[stateFor(it, on)] ?: 3 }
                .thenBy { expiryFor(it.purchaseDate, it.warrantyMonths) ?: LocalDate.MAX }
                .thenBy { it.item.lowercase() }
                .thenBy { it.id }
        )
    }
}