package com.yourcompany.guimax

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.guimax.adapters.TourismListAdapter
import com.yourcompany.guimax.data.model.TourismItem

class TripItemsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_trip_items)

        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Mi Viaje"

        val rv = findViewById<RecyclerView>(R.id.rvTripItems)
        val tvEmpty = findViewById<TextView>(R.id.tvEmpty)

        val items = intent.getSerializableExtra("items") as? List<TourismItem> ?: emptyList()

        val btnSimulate = findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSimulateBudget)

        if (items.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
            rv.visibility = View.GONE
            btnSimulate.visibility = View.GONE
        } else {
            tvEmpty.visibility = View.GONE
            rv.visibility = View.VISIBLE
            btnSimulate.visibility = View.VISIBLE
            rv.layoutManager = LinearLayoutManager(this)
            rv.adapter = TourismListAdapter(items) { item ->
                val i = Intent(this, TourismDetailActivity::class.java)
                i.putExtra("item", item)
                startActivity(i)
            }
            btnSimulate.setOnClickListener {
                val intent = Intent(this, BudgetSimulationActivity::class.java)
                intent.putExtra("items", ArrayList(items))
                startActivity(intent)
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
