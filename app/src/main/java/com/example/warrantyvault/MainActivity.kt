package com.example.warrantyvault

import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var store: WarrantyStore
    private lateinit var adapter: ArrayAdapter<String>
    private val shown = mutableListOf<Warranty>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = WarrantyStore(this)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf<String>())
        val list = findViewById<ListView>(R.id.warrantyList)
        list.adapter = adapter
        findViewById<Button>(R.id.addButton).setOnClickListener { addItem() }
        list.setOnItemLongClickListener { _, _, position, _ ->
            val target = shown.getOrNull(position) ?: return@setOnItemLongClickListener true
            cancelReminder(target)
            store.delete(target.id)
            refresh()
            Toast.makeText(this, "Removed " + target.item, Toast.LENGTH_SHORT).show()
            true
        }
        refresh()
    }

    private fun addItem() {
        val item = findViewById<EditText>(R.id.itemInput).text.toString().trim()
        val date = findViewById<EditText>(R.id.purchaseInput).text.toString().trim()
        val months = findViewById<EditText>(R.id.monthsInput).text.toString().toIntOrNull() ?: 0
        val returnDays = findViewById<EditText>(R.id.returnInput).text.toString().toIntOrNull() ?: 30
        val receipt = findViewById<EditText>(R.id.receiptInput).text.toString().trim()
        val w = Warranty(UUID.randomUUID().toString(), item, date, months, returnDays, 14, receipt)
        val errors = WarrantyRules.validate(w)
        if (errors.isNotEmpty()) {
            Toast.makeText(this, errors.first(), Toast.LENGTH_LONG).show()
            return
        }
        if (!store.save(w)) {
            Toast.makeText(this, "Could not save warranty", Toast.LENGTH_LONG).show()
            return
        }
        scheduleReminder(w)
        refresh()
    }

    private fun scheduleReminder(w: Warranty) {
        val reminderDate = w.reminderDate() ?: return
        val expiry = w.expiryDate() ?: return
        val today = LocalDate.now()
        if (expiry.isBefore(today)) return
        val targetDay = if (reminderDate.isBefore(today)) today else reminderDate
        val triggerAt = targetDay.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(this, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_ID, w.id)
            putExtra(ReminderReceiver.EXTRA_ITEM, w.item)
            putExtra(ReminderReceiver.EXTRA_EXPIRY, expiry.toString())
        }
        val pending = PendingIntent.getBroadcast(this, w.id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarms = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    private fun cancelReminder(w: Warranty) {
        val pending = PendingIntent.getBroadcast(
            this, w.id.hashCode(), Intent(this, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        (getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
    }

    private fun refresh() {
        val today = LocalDate.now()
        val items = store.all()
        shown.clear()
        shown.addAll(items)
        adapter.clear()
        for (w in items) {
            adapter.add(w.item + " - expires " + (w.expiryDate()?.toString() ?: "unknown") + " (" + w.state(today).name + ") - " + WarrantyRules.returnState(w, today))
        }
        adapter.notifyDataSetChanged()
        findViewById<TextView>(R.id.emptyLabel).text = if (items.isEmpty()) "No items yet. Add a receipt before the box goes missing." else items.size.toString() + " items stored offline. Long-press to remove."
    }
}