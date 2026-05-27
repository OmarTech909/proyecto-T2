package com.yourcompany.guimax

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.slider.RangeSlider
import java.io.Serializable

class FiltersActivity : AppCompatActivity() {

    private var minRating = 4
    private val selectedLanguages = mutableSetOf("Español", "Quechua")
    private val selectedAdventures = mutableSetOf("Montaña")
    private var selectedDifficulty = "Moderado"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_filters)

        setupButtons()
    }

    private fun setupButtons() {
        findViewById<ImageButton>(R.id.btnClose).setOnClickListener {
            finish()
        }

        findViewById<MaterialButton>(R.id.btnApplyFilters).setOnClickListener {
            applyFilters()
        }
    }

    private fun applyFilters() {
        val budgetRange = findViewById<RangeSlider>(R.id.sliderBudget).values

        val filterData = FilterData(
            minBudget = budgetRange[0].toInt(),
            maxBudget = budgetRange[1].toInt(),
            adventures = selectedAdventures.toList(),
            difficulty = selectedDifficulty,
            languages = selectedLanguages.toList(),
            transport = findViewById<SwitchCompat>(R.id.switchTransporte).isChecked,
            equipment = findViewById<SwitchCompat>(R.id.switchEquipo).isChecked,
            food = findViewById<SwitchCompat>(R.id.switchComida).isChecked,
            minRating = minRating
        )

        val result = Intent().apply {
            putExtra("filters", filterData)
        }

        setResult(RESULT_OK, result)
        finish()
    }

    data class FilterData(
        val minBudget: Int,
        val maxBudget: Int,
        val adventures: List<String>,
        val difficulty: String,
        val languages: List<String>,
        val transport: Boolean,
        val equipment: Boolean,
        val food: Boolean,
        val minRating: Int
    ) : Serializable
}