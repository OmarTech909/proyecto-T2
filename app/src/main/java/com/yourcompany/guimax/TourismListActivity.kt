package com.yourcompany.guimax

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.yourcompany.guimax.adapters.TourismListAdapter
import com.yourcompany.guimax.data.model.TourismItem
import com.yourcompany.guimax.databinding.ActivityTourismListBinding

class TourismListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTourismListBinding
    private var allItems: List<TourismItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTourismListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        allItems = intent.getSerializableExtra("items") as? List<TourismItem> ?: emptyList()
        val title = intent.getStringExtra("title") ?: "Todos los destinos"

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = title

        binding.rvList.layoutManager = LinearLayoutManager(this)
        val adapter = TourismListAdapter(allItems) { item ->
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
        binding.rvList.adapter = adapter
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
