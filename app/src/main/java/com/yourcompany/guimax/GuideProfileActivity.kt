package com.yourcompany.guimax

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.chip.Chip
import com.yourcompany.guimax.data.model.TourismItem
import com.yourcompany.guimax.databinding.ActivityGuideProfileBinding
import java.util.Locale

class GuideProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGuideProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGuideProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        @Suppress("DEPRECATION")
        val guide = intent.getSerializableExtra("guide_item") as? TourismItem
        if (guide == null) {
            finish()
            return
        }

        setupUI(guide)
    }

    private fun setupUI(guide: TourismItem) {
        binding.toolbar.setNavigationOnClickListener { finish() }

        // Nombre y Foto
        binding.tvGuideName.text = guide.nombre
        Glide.with(this)
            .load(guide.imagen)
            .centerCrop()
            .into(binding.ivGuidePhoto)

        // Rating y Reseñas
        val rating = guide.rating ?: 0.0
        val reviews = guide.totalResenas ?: 0
        binding.tvRatingReviews.text = String.format(Locale.getDefault(), "%.1f ★ · %d opiniones", rating, reviews)

        // Biografía
        binding.tvBioShort.text = guide.biografiaCorta ?: "Guía profesional disponible."
        binding.tvBioFull.text = guide.biografia ?: guide.descripcion

        // Información General
        binding.tvLocation.text = guide.ciudad ?: guide.departamento
        binding.tvExperience.text = String.format(Locale.getDefault(), "%d años", guide.experienciaAnos ?: 0)
        binding.tvLanguages.text = guide.idiomas?.joinToString(", ") ?: "Español"
        binding.tvLicense.text = guide.licencia ?: "No especificada"

        // Especialidades
        binding.cgSpecialties.removeAllViews()
        guide.especialidades?.forEach { specialty ->
            val chip = Chip(this).apply {
                text = specialty
                isClickable = false
                setChipBackgroundColorResource(R.color.chip_background)
            }
            binding.cgSpecialties.addView(chip)
        }

        // Certificaciones
        binding.tvCertifications.text = guide.certificaciones?.joinToString("\n") { "• $it" } ?: "Guía certificado por Mincetur"

        // Contacto
        binding.tvGuideEmail.text = guide.email ?: "contacto@guimax.com"
        binding.tvGuidePhone.text = guide.telefono ?: "+51 900 000 000"

        binding.btnContact.setOnClickListener {
            val phone = guide.telefono ?: ""
            if (phone.isNotEmpty()) {
                val intent = Intent(Intent.ACTION_DIAL).apply {
                    data = Uri.parse("tel:$phone")
                }
                startActivity(intent)
            }
        }

        binding.btnWriteReviewGuide.setOnClickListener {
            val intent = Intent(this, WriteReviewActivity::class.java)
            intent.putExtra("target_id", guide.id)
            intent.putExtra("target_name", guide.nombre)
            intent.putExtra("target_type", "guia")
            startActivity(intent)
        }
    }
}
