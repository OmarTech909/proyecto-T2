package com.yourcompany.guimax

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.yourcompany.guimax.data.model.TourismItem
import com.yourcompany.guimax.databinding.ActivityTourismDetailBinding
import com.yourcompany.guimax.utils.TripManager

class TourismDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTourismDetailBinding
    private lateinit var tripManager: TripManager
    private lateinit var item: TourismItem

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTourismDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        item = intent.getSerializableExtra("item") as? TourismItem ?: run {
            finish()
            return
        }
        tripManager = TripManager.getInstance(this)

        Glide.with(this).load(item.imagen).centerCrop().into(binding.ivDetailImage)
        binding.tvDetailTitle.text = item.nombre
        binding.tvDetailCategory.text = "${item.getCategoryEmoji()} ${item.tipo}"
        binding.tvDetailDescription.text = item.descripcion

        updateSaveButton()
        updateTripButton()

        binding.btnViewMap.setOnClickListener {
            val intent = Intent(this, MapActivity::class.java)
            intent.putExtra("lat", item.latitud)
            intent.putExtra("lng", item.longitud)
            intent.putExtra("nombre", item.nombre)
            startActivity(intent)
        }

        binding.btnSave.setOnClickListener {
            val saved = tripManager.toggleSaved(item.id)
            updateSaveButton()
            val msg = if (saved) "❤️ ${item.nombre} guardado" else "💔 ${item.nombre} quitado de favoritos"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        binding.btnAddToTrip.setOnClickListener {
            val added = tripManager.toggleTrip(item.id)
            if (added) {
                Toast.makeText(this, "➕ ${item.nombre} agregado al viaje", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "➖ ${item.nombre} quitado del viaje", Toast.LENGTH_SHORT).show()
            }
            updateTripButton()
        }

        binding.btnWriteReview.setOnClickListener {
            val intent = Intent(this, WriteReviewActivity::class.java)
            intent.putExtra("target_id", item.id)
            intent.putExtra("target_name", item.nombre)
            intent.putExtra("target_type", "lugar")
            startActivity(intent)
        }
    }

    private fun updateSaveButton() {
        if (tripManager.isSaved(item.id)) {
            binding.btnSave.text = "❤️  Guardado"
            binding.btnSave.setBackgroundColor(0xFFE53935.toInt())
        } else {
            binding.btnSave.text = "❤️  Guardar"
            binding.btnSave.setBackgroundColor(0xFF2A2A40.toInt())
        }
    }

    private fun updateTripButton() {
        if (tripManager.isAdded(item.id)) {
            binding.btnAddToTrip.text = "✔️  Agregado"
            binding.btnAddToTrip.setBackgroundColor(0xFF4CAF50.toInt())
        } else {
            binding.btnAddToTrip.text = "➕  Agregar al viaje"
            binding.btnAddToTrip.setBackgroundColor(0xFFFF8F00.toInt())
        }
    }
}
