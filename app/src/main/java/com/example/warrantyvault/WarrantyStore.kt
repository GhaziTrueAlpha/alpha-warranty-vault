package com.example.warrantyvault

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class WarrantyStore(context: Context) {
    private val prefs = context.getSharedPreferences("warranty_vault", Context.MODE_PRIVATE)

    fun all(): List<Warranty> {
        val raw = prefs.getString(KEY, "[]") ?: "[]"
        val array = try { JSONArray(raw) } catch (e: Exception) { return emptyList() }
        val seen = mutableSetOf<String>()
        val result = mutableListOf<Warranty>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val item = Warranty(
                id = o.optString("id").trim(),
                item = o.optString("item").trim(),
                purchaseDate = o.optString("purchaseDate").trim(),
                warrantyMonths = o.optInt("warrantyMonths", 0),
                returnWindowDays = o.optInt("returnWindowDays", 30),
                reminderDaysBefore = o.optInt("reminderDaysBefore", 14),
                receiptRef = o.optString("receiptRef").trim()
            )
            if (WarrantyRules.validate(item).isNotEmpty()) continue
            if (!seen.add(item.id)) continue
            result.add(item)
        }
        return result
    }

    fun save(item: Warranty): Boolean {
        if (WarrantyRules.validate(item).isNotEmpty()) return false
        val items = all().filterNot { it.id == item.id }.toMutableList()
        items.add(item)
        if (items.size > MAX_ITEMS) return false
        return write(items)
    }

    fun delete(id: String): Boolean = write(all().filterNot { it.id == id })

    fun replaceAll(items: List<Warranty>): Int {
        val valid = items.filter { WarrantyRules.validate(it).isEmpty() }.distinctBy { it.id }.take(MAX_ITEMS)
        write(valid)
        return valid.size
    }

    fun exportJson(): String = toJson(all())

    private fun write(items: List<Warranty>): Boolean {
        return try {
            prefs.edit().putString(KEY, toJson(items)).commit()
        } catch (e: Exception) {
            false
        }
    }

    private fun toJson(items: List<Warranty>): String {
        val array = JSONArray()
        for (w in items) {
            array.put(JSONObject().apply {
                put("id", w.id)
                put("item", w.item)
                put("purchaseDate", w.purchaseDate)
                put("warrantyMonths", w.warrantyMonths)
                put("returnWindowDays", w.returnWindowDays)
                put("reminderDaysBefore", w.reminderDaysBefore)
                put("receiptRef", w.receiptRef)
            })
        }
        return array.toString()
    }

    companion object {
        const val KEY = "items_v1"
        const val MAX_ITEMS = 500
    }
}