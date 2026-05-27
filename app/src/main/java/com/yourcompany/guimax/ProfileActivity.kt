package com.yourcompany.guimax

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.yourcompany.guimax.data.model.TourismItem
import com.yourcompany.guimax.utils.TripManager
import org.json.JSONObject
import java.util.*
import kotlin.collections.ArrayList

class ProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var tripManager: TripManager
    private val fullTourismList = mutableListOf<TourismItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        auth = FirebaseAuth.getInstance()
        tripManager = TripManager.getInstance(this)

        loadTourismData()
        loadUserData()
        loadProfileData()
        setupClickListeners()
    }

    private fun loadTourismData() {
        try {
            val jsonString = assets.open("datos_turismo.json").bufferedReader().use { it.readText() }
            val json = JSONObject(jsonString)
            val keys = listOf("lugares_turisticos", "hoteles", "restaurantes", "museos", "guias_turisticos", "agencias_turisticas")
            
            for (key in keys) {
                if (json.has(key)) {
                    val arr = json.getJSONArray(key)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        fullTourismList.add(TourismItem(
                            id = obj.optString("id"),
                            nombre = obj.optString("nombre"),
                            departamento = obj.optString("departamento"),
                            tipo = if (key == "guias_turisticos") "Guia" else "Lugar"
                        ))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onResume() {
        super.onResume()
        loadProfileData()
    }

    private val DB_URL = "https://prueba-3a785-default-rtdb.firebaseio.com"

    private fun loadUserData() {
        val user = auth.currentUser ?: return

        if (user.photoUrl != null) {
            Glide.with(this)
                .load(user.photoUrl)
                .placeholder(R.drawable.avatar_placeholder)
                .into(findViewById(R.id.avatarImage))
        }

        val db = FirebaseDatabase.getInstance(DB_URL)
        db.getReference("users").child(user.uid).get()
            .addOnSuccessListener { snapshot ->
                val name = snapshot.child("name").getValue(String::class.java)
                val email = snapshot.child("email").getValue(String::class.java)
                val photoUrl = snapshot.child("photoUrl").getValue(String::class.java)

                if (!name.isNullOrBlank()) {
                    findViewById<TextView>(R.id.tvStatus).text = name
                    findViewById<TextView>(R.id.tvName).text = name
                } else {
                    findViewById<TextView>(R.id.tvName).text = user.displayName ?: "Usuario"
                    findViewById<TextView>(R.id.tvStatus).text = user.email ?: ""
                }
                if (!photoUrl.isNullOrBlank()) {
                    Glide.with(this)
                        .load(photoUrl)
                        .placeholder(R.drawable.avatar_placeholder)
                        .into(findViewById(R.id.avatarImage))
                }
            }
            .addOnFailureListener {
                findViewById<TextView>(R.id.tvName).text = user.displayName ?: "Usuario"
                findViewById<TextView>(R.id.tvStatus).text = user.email ?: ""
            }
    }

    private fun loadProfileData() {
        val prefs = getSharedPreferences("profile_data_prefs", Context.MODE_PRIVATE)
        val nombres = prefs.getString("nombres", "")
        val apellidos = prefs.getString("apellidos", "")
        val tipo = prefs.getString("tipo", "explorador")

        // 1. Información de Nombre y Estado
        if (!nombres.isNullOrBlank()) {
            findViewById<TextView>(R.id.tvName).text = "$nombres $apellidos"
        }
        findViewById<TextView>(R.id.tvStatus).text = if (tipo.equals("guia", ignoreCase = true)) "Guía Verificado" else "Explorador Pro"

        // 2. Cálculo de estadísticas REALES desde TripManager
        val myTripItems = tripManager.getTripItems(fullTourismList)
        val savedItems = tripManager.getSavedItems(fullTourismList)
        
        // Países/Departamentos únicos visitados (basado en lo que tiene en su viaje)
        val uniqueDepts = (myTripItems + savedItems).map { it.departamento }.distinct().filter { it.isNotEmpty() }
        val countriesCount = if (uniqueDepts.isEmpty()) 1 else uniqueDepts.size
        
        // Rutas (número de lugares en su plan de viaje)
        val routesCount = myTripItems.size
        
        // KM (Cálculo simulado: 12km promedio por lugar visitado)
        val totalKm = (myTripItems.size * 12.5).toInt()

        findViewById<TextView>(R.id.tvCountries).text = countriesCount.toString()
        findViewById<TextView>(R.id.tvRoutes).text = routesCount.toString()
        findViewById<TextView>(R.id.tvKm).text = totalKm.toString()

        // 3. Actualizar Medallas dinámicamente
        updateMedals(routesCount, totalKm)
    }

    private fun updateMedals(routesCount: Int, totalKm: Int) {
        // Logic for Level based on KM
        val level = when {
            totalKm < 100 -> 1
            totalKm < 300 -> 2
            totalKm < 600 -> 3
            totalKm < 1000 -> 4
            else -> 5
        }

        // Logic for Badge title based on Level
        val levelTitle = when (level) {
            1 -> "Novato\nAndino"
            2 -> "Caminante\nFrecuente"
            3 -> "Explorador\nSenior"
            4 -> "Montañista\nExperto"
            5 -> "Leyenda\nPURIQ"
            else -> "Explorador"
        }

        findViewById<TextView>(R.id.tvLevelTitle).text = levelTitle
        findViewById<TextView>(R.id.tvLevelRank).text = "NIVEL $level"

        // Experience Badge based on routes
        val expTitle = when {
            routesCount < 5 -> "Ahorrador\nNovato"
            routesCount < 10 -> "Ahorrador\nExperto"
            else -> "Ahorrador\nMaster"
        }
        val expRank = when {
            routesCount < 5 -> "BRONCE"
            routesCount < 10 -> "PLATA"
            else -> "ORO"
        }

        findViewById<TextView>(R.id.tvExpTitle).text = expTitle
        findViewById<TextView>(R.id.tvExpRank).text = expRank
    }

    private fun setupClickListeners() {
        findViewById<androidx.appcompat.widget.AppCompatButton>(R.id.btnEditProfile).setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        findViewById<android.widget.ImageButton>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, RegisterProfileDataActivity::class.java))
        }

        findViewById<android.widget.ImageButton>(R.id.btnMenu).setOnClickListener {
            Toast.makeText(this, "Menú", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.itemDifficulty).setOnClickListener {
            Toast.makeText(this, "Dificultad de Ruta", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.itemAccommodation).setOnClickListener {
            Toast.makeText(this, "Alojamiento", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.itemBudget).setOnClickListener {
            Toast.makeText(this, "Presupuesto Diario", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.navExplore).setOnClickListener {
            Toast.makeText(this, "Explore", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.navTrips).setOnClickListener {
            Toast.makeText(this, "Trips", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.navAlerts).setOnClickListener {
            Toast.makeText(this, "Alerts", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.navCenter).setOnClickListener {
            Toast.makeText(this, "Center", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.navProfile).setOnClickListener {
            // Ya estamos en Profile
        }
    }
}
