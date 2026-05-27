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

class FavoritesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorites)

        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val rv = findViewById<RecyclerView>(R.id.rvFavorites)
        val tvEmpty = findViewById<TextView>(R.id.tvEmpty)

        val items = intent.getSerializableExtra("items") as? List<TourismItem> ?: emptyList()

        if (items.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
            rv.visibility = View.GONE
        } else {
            tvEmpty.visibility = View.GONE
            rv.visibility = View.VISIBLE
            rv.layoutManager = LinearLayoutManager(this)
            rv.adapter = TourismListAdapter(items) { item ->
                if (item.tipo == "Guia") {
                    val i = Intent(this, GuideProfileActivity::class.java)
                    i.putExtra("guide_item", item)
                    startActivity(i)
                } else {
                    val i = Intent(this, TourismDetailActivity::class.java)
                    i.putExtra("item", item)
                    startActivity(i)
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
