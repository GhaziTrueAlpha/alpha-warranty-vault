package com.example.warrantyvault

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
    private lateinit var itemInput: EditText
    private lateinit var purchaseInput: EditText
    private lateinit var monthsInput: EditText
    private lateinit var returnInput: EditText
    private lateinit var receiptInput: EditText
    private lateinit var statusView: TextView
    private val shown = mutableListOf<Warranty>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = WarrantyStore(this)
        itemInput = findViewById(R.id.itemInput)
        purchaseInput = findViewById(R.id.purchaseInput)
        monthsInput = findViewById(R.id.monthsInput)
        returnInput = findViewById(R.id.returnInput)
        receiptInput = findViewById(R.id.receiptInput)
        statusView = findViewById(R.id.emptyLabel)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf<String>())
        val list = findViewById<ListView>(R.id.warrantyList)
        list.adapter = adapter
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
        findViewById<Button>(R.id.addButton).setOnClickListener { saveFromForm() }
        list.setOnItemLongClickListener { _, _, position, _ ->
            val target = shown.getOrNull(position)
            if (target != null) {
                cancelReminder(target)
                store.delete(target.id)
                refresh()
                Toast.makeText(this, "Removed " + target.item, Toast.LENGTH_SHORT).show()
            }
            true
        }
        refresh()
    }

    private fun saveFromForm() {
        val months = monthsInput.text.toString().toIntOrNull() ?: 0
        val returnDays = returnInput.text.toString().toIntOrNull() ?: 30
        val warranty = Warranty(
            id = UUID.randomUUID().toString(),
            item = itemInput.text.toString().trim(),
            purchaseDate = purchaseInput.text.toString().trim(),
            warrantyMonths = months,
            returnWindowDays = returnDays,
            reminderDaysBefore = 14,
            receiptRef = receiptInput.text.toString().trim()
        )
        val errors = WarrantyRules.validate(warranty)
        if (errors.isNotEmpty()) {
            Toast.makeText(this, errors.first(), Toast.LENGTH_LONG).show()
            return
        }
        if (!store.save(warranty)) {
            Toast.makeText(this, "Could not save warranty", Toast.LENGTH_LONG).show()
            return
        }
        scheduleReminder(warranty)
        itemInput.setText("")
        purchaseInput.setText("")
        monthsInput.setText("")
        returnInput.setText("")
        receiptInput.setText("")
        refresh()
    }

    private fun refresh() {
        val today = LocalDate.now()
        val items = WarrantyRules.sortForDisplay(store.all(), today)
        shown.clear()
        shown.addAll(items)
        adapter.clear()
        for (w in items) {
            val expiry = w.expiryDate()?.toString() ?: "invalid date"
            val state = w.state(today).name.replace('_', ' ')
            val line = w.item + "  |  expires " + expiry + "  |  " + state + "  |  " + WarrantyRules.returnState(w, today)
            adapter.add(line)
        }
        adapter.notifyDataSetChanged()
        statusView.text = if (items.isEmpty()) {
            "No items yet. Add a receipt before the box goes missing."
        } else {
            items.size.toString() + " items stored offline. Long-press an item to remove it."
        }
    }

    private fun scheduleReminder(w: Warranty) {
        val reminderDate = w.reminderDate() ?: return
        val expiry = w.expiryDate() ?: return
        val today = LocalDate.now()
        if (expiry.isBefore(today)) return
        val targetDay = if (reminderDate.isBefore(today)) today else reminderDate
        var triggerAt = targetDay.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (triggerAt < System.currentTimeMillis()) triggerAt = System.currentTimeMillis() + 5000L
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
}