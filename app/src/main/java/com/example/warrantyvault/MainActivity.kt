package com.example.warrantyvault

import android.app.Activity
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var store: WarrantyStore
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = WarrantyStore(this)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf<String>())
        findViewById<ListView>(R.id.warrantyList).adapter = adapter
        findViewById<Button>(R.id.addButton).setOnClickListener { addItem() }
        refresh()
    }

    private fun addItem() {
        val item = findViewById<EditText>(R.id.itemInput).text.toString().trim()
        val date = findViewById<EditText>(R.id.purchaseInput).text.toString().trim()
        val months = findViewById<EditText>(R.id.monthsInput).text.toString().toIntOrNull() ?: 0
        val w = Warranty(UUID.randomUUID().toString(), item, date, months)
        val errors = WarrantyRules.validate(w)
        if (errors.isNotEmpty()) {
            Toast.makeText(this, errors.first(), Toast.LENGTH_LONG).show()
            return
        }
        store.save(w)
        refresh()
    }

    private fun refresh() {
        val items = store.all()
        adapter.clear()
        for (w in items) {
            adapter.add(w.item + " - expires " + (w.expiryDate()?.toString() ?: "unknown") + " (" + w.state().name + ")")
        }
        adapter.notifyDataSetChanged()
        findViewById<TextView>(R.id.emptyLabel).text = if (items.isEmpty()) "No items yet. Add a receipt before the box goes missing." else items.size.toString() + " items stored offline."
    }
}