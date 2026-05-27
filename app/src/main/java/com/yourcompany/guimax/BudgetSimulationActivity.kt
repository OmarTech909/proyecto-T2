package com.yourcompany.guimax

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.yourcompany.guimax.data.model.TourismItem
import java.util.*

class BudgetSimulationActivity : AppCompatActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var originLatLng: Pair<Double, Double>? = null
    private var currentAddress = ""
    private var lastTotal = 0.0
    private var lastCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_budget_simulation)

        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Simular Presupuesto"

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val items = intent.getSerializableExtra("items") as? List<TourismItem> ?: emptyList()

        setupOrigin(items)
        setupDestinations(items)
        setupSimulate(items)
        setupRefresh(items)
        setupSave(items)
    }

    private fun setupOrigin(items: List<TourismItem>) {
        getCurrentLocation { lat, lng, address ->
            originLatLng = Pair(lat, lng)
            val et = findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etOrigin)
            et.setText(address)
            currentAddress = address
        }
    }

    private fun setupRefresh(items: List<TourismItem>) {
        findViewById<View>(R.id.ivRefreshLocation)?.setOnClickListener {
            setupOrigin(items)
            Toast.makeText(this, "Ubicación actualizada", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupSave(items: List<TourismItem>) {
        findViewById<View>(R.id.btnSaveBudget)?.setOnClickListener {
            if (lastCount == 0) {
                Toast.makeText(this, "Primero simula el presupuesto", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val perPlacePen = lastTotal / lastCount
            val perPlaceUsd = perPlacePen / 3.7

            val prefs = getSharedPreferences("budget_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putFloat("per_place_pen", perPlacePen.toFloat())
                .putFloat("per_place_usd", perPlaceUsd.toFloat())
                .putInt("total_places", lastCount)
                .apply()

            Toast.makeText(this, "Presupuesto guardado: S/${"%.0f".format(perPlacePen)} x lugar", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun setupDestinations(items: List<TourismItem>) {
        val container = findViewById<LinearLayout>(R.id.destinationsContainer)
        container.removeAllViews()

        for ((index, item) in items.withIndex()) {
            val row = layoutInflater.inflate(R.layout.item_trip_row, container, false)
            row.findViewById<TextView>(android.R.id.text1).text =
                "${index + 1}. ${item.getCategoryEmoji()} ${item.nombre}"
            container.addView(row)
        }
    }

    private fun setupSimulate(items: List<TourismItem>) {
        findViewById<View>(R.id.btnSimulate)?.setOnClickListener {
            val originText = findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etOrigin)
                .text?.toString()?.trim() ?: ""

            if (originText.isEmpty()) {
                Toast.makeText(this, "Ingresa tu origen", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val includeGuide = findViewById<com.google.android.material.checkbox.MaterialCheckBox>(R.id.cbIncludeGuide).isChecked
            val includeLodging = findViewById<com.google.android.material.checkbox.MaterialCheckBox>(R.id.cbIncludeLodging).isChecked
            val roundTrip = findViewById<com.google.android.material.checkbox.MaterialCheckBox>(R.id.cbRoundTrip).isChecked

            calculateBudget(items, includeGuide, includeLodging, roundTrip)
        }
    }

    private fun calculateBudget(
        items: List<TourismItem>,
        includeGuide: Boolean,
        includeLodging: Boolean,
        roundTrip: Boolean
    ) {
        val count = items.size.coerceAtLeast(1)

        // Transport: flat cost per place
        val costPerPlace = 375.0 // S/ por lugar
        val totalTransport = count * costPerPlace

        // Lodging
        val totalLodging = if (includeLodging) count * 80.0 else 0.0

        // Food
        val totalFood = if (includeLodging) count * 45.0 else 0.0

        // Guide
        val totalGuide = if (includeGuide) count * 150.0 else 0.0

        var total = totalTransport + totalLodging + totalFood + totalGuide

        // Round trip multiplier
        if (roundTrip) total *= 2

        lastTotal = total
        lastCount = count

        showResults(totalTransport, totalLodging, totalFood, totalGuide, total, roundTrip)
    }

    private fun showResults(
        transport: Double,
        lodging: Double,
        food: Double,
        guide: Double,
        total: Double,
        roundTrip: Boolean
    ) {
        findViewById<View>(R.id.resultsSection)?.visibility = View.VISIBLE

        findViewById<TextView>(R.id.tvTransportCost)?.text = "S/${"%.0f".format(transport)}"
        findViewById<TextView>(R.id.tvTransportDetail)?.text = "S/20 x lugar"

        findViewById<TextView>(R.id.tvLodgingCost)?.text = "S/${"%.0f".format(lodging)}"
        findViewById<TextView>(R.id.tvLodgingDetail)?.text = if (lodging > 0) "S/80 x noche" else "No incluido"

        findViewById<TextView>(R.id.tvFoodCost)?.text = "S/${"%.0f".format(food)}"
        findViewById<TextView>(R.id.tvFoodDetail)?.text = if (food > 0) "S/45 x día" else "No incluido"

        findViewById<TextView>(R.id.tvGuideCost)?.text = "S/${"%.0f".format(guide)}"
        findViewById<TextView>(R.id.tvGuideDetail)?.text = if (guide > 0) "S/150 x día" else "No incluido"

        val totalText = if (roundTrip) "S/${"%.0f".format(total)} (Ida y Vuelta)" else "S/${"%.0f".format(total)}"
        findViewById<TextView>(R.id.tvTotalCost)?.text = totalText

        findViewById<View>(R.id.resultsSection)?.animate()?.alpha(0f)?.setDuration(0)?.start()
        findViewById<View>(R.id.resultsSection)?.animate()?.alpha(1f)?.setDuration(500)?.start()
    }

    private fun getCurrentLocation(onResult: (Double, Double, String) -> Unit) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            onResult(-13.5167, -71.9788, "Cusco, Cusco")
            return
        }

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    val lat = location.latitude
                    val lng = location.longitude
                    val address = getAddressFromLocation(lat, lng)
                    onResult(lat, lng, address)
                } else {
                    onResult(-13.5167, -71.9788, "Cusco, Cusco")
                }
            }
            .addOnFailureListener {
                onResult(-13.5167, -71.9788, "Cusco, Cusco")
            }
    }

    private fun getAddressFromLocation(lat: Double, lng: Double): String {
        return try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            if (!addresses.isNullOrEmpty()) {
                val addr = addresses[0]
                val adminArea = addr.adminArea ?: ""
                val subAdmin = addr.subAdminArea ?: ""
                val locality = addr.locality ?: ""
                listOfNotNull(locality.ifEmpty { null }, adminArea.ifEmpty { null })
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                    .ifEmpty { "Cusco, Cusco" }
            } else "Cusco, Cusco"
        } catch (e: Exception) {
            "Cusco, Cusco"
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

}
