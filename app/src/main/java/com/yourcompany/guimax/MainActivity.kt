package com.yourcompany.guimax

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextWatcher
import android.view.View
import android.widget.TextView
import android.widget.Toast
import android.widget.ViewFlipper
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.yourcompany.guimax.utils.CurrencyManager
import com.yourcompany.guimax.utils.ThemeManager
import com.yourcompany.guimax.utils.TripManager
import android.widget.EditText
import android.widget.HorizontalScrollView
import androidx.core.widget.NestedScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.guimax.adapter.ReviewAdapter
import com.yourcompany.guimax.adapters.GuideHomeAdapter
import com.yourcompany.guimax.adapters.TourismAdapter
import com.yourcompany.guimax.data.model.Review
import com.yourcompany.guimax.data.model.TourismItem
import de.hdodenhof.circleimageview.CircleImageView
import org.json.JSONArray
import org.json.JSONObject
import android.location.Geocoder
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    private lateinit var headerHandler: Handler
    private lateinit var headerRunnable: Runnable

    private val LOCATION_PERMISSION_REQUEST = 1001

    // ViewFlipper para navegación entre pantallas
    private lateinit var viewFlipper: ViewFlipper

    private val registerProfileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Al volver del registro de perfil, recargar datos
        loadProfileData()
    }

    // Tourism data
    private lateinit var rvDestinations: RecyclerView
    private lateinit var rvVerifiedGuides: RecyclerView
    private lateinit var rvReviews: RecyclerView
    private lateinit var etSearch: EditText
    private lateinit var tvSeeAll: TextView
    private lateinit var tourismAdapter: TourismAdapter
    private lateinit var guidesAdapter: GuideHomeAdapter
    private lateinit var reviewsAdapter: ReviewAdapter
    private lateinit var tripManager: TripManager
    private val fullTourismList = mutableListOf<TourismItem>()

    // =========================================================
    // FILTERS LAUNCHER
    // =========================================================

    private val filtersLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->

        if (result.resultCode == RESULT_OK) {

            val data = result.data

            val filters =
                data?.getSerializableExtra("filters")
                        as? FiltersActivity.FilterData

            filters?.let {

                Toast.makeText(
                    this,
                    "Presupuesto: ${it.minBudget} - ${it.maxBudget}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // =========================================================
    // ON CREATE
    // =========================================================

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()

        fusedLocationClient =
            LocationServices.getFusedLocationProviderClient(this)

        // ViewFlipper
        viewFlipper = findViewById(R.id.viewFlipper)

        // Referencias
        val searchCard =
            findViewById<MaterialCardView>(R.id.search_card)

        val profileAvatar =
            findViewById<CircleImageView>(R.id.ivUserAvatar)

        val fabEmergency =
            findViewById<FloatingActionButton>(R.id.fabEmergency)

        val bottomNav =
            findViewById<BottomNavigationView>(R.id.bottom_nav)

        rvDestinations = findViewById(R.id.rvDestinations)
        rvVerifiedGuides = findViewById(R.id.rvVerifiedGuides)
        rvReviews = findViewById(R.id.rvReviews)
        etSearch = findViewById(R.id.etSearch)
        tvSeeAll = findViewById(R.id.tvSeeAll)

        tripManager = TripManager.getInstance(this)

        // Inicializar funciones
        setupHeader()
        setupLocation()
        setupChips()
        setupBudget()
        setupRoute()
        setupTransport()
        setupProfileSection()

        setupBackPressed()

        setupTourismData()
        setupReviews()

        // =====================================================
        // SEARCH
        // =====================================================

        searchCard.setOnClickListener {
            val intent = Intent(this, FiltersActivity::class.java)
            filtersLauncher.launch(intent)
        }

        // =====================================================
        // PROFILE AVATAR (Header) -> Abre Profile en ViewFlipper
        // =====================================================

        profileAvatar.setOnClickListener {
            switchToProfile()
        }

        findViewById<android.widget.TextView>(R.id.btnThemeToggle)?.setOnClickListener {
            ThemeManager.toggle(this)
            recreate()
        }
        updateThemeIcon()

        // =====================================================
        // EMERGENCY
        // =====================================================

        fabEmergency.setOnClickListener {

            showEmergencyDialog()
        }

        // =====================================================
        // BOTTOM NAVIGATION
        // =====================================================

        bottomNav.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.nav_home -> {
                    switchToExplore()
                    true
                }

                R.id.nav_map -> {

                    startActivity(
                        Intent(this, MapActivity::class.java)
                    )

                    true
                }

                R.id.nav_budget -> {
                    val intent = Intent(this, TripItemsActivity::class.java)
                    val addedItems = tripManager.getTripItems(fullTourismList)
                    intent.putExtra("items", ArrayList(addedItems))
                    startActivity(intent)
                    true
                }

                R.id.nav_profile -> {

                    switchToProfile()
                    true
                }

                R.id.nav_more -> {

                    showMoreOptions()

                    true
                }

                else -> false
            }
        }
    }

    // =========================================================
    // NAVEGACIÓN VIEW FLIPPER
    // =========================================================

    private fun switchToExplore() {
        viewFlipper.displayedChild = 0
        findViewById<FloatingActionButton>(R.id.fabEmergency).visibility = View.VISIBLE
        updateBottomNavSelection(R.id.nav_home)
        if (::tripManager.isInitialized) updateTripItemsDisplay()
    }

    private fun switchToProfile() {
        viewFlipper.displayedChild = 1
        findViewById<FloatingActionButton>(R.id.fabEmergency).visibility = View.GONE
        updateBottomNavSelection(R.id.nav_profile)
        loadProfileData()
    }

    private fun updateBottomNavSelection(selectedId: Int) {
        // El BottomNavigationView maneja su propio estado visual
        // Este método es para lógica adicional si la necesitas
    }

    // =========================================================
    // PROFILE SECTION SETUP
    // =========================================================

    private fun setupProfileSection() {

        // Editar Perfil
        findViewById<androidx.appcompat.widget.AppCompatButton>(R.id.btnEditProfile)
            ?.setOnClickListener {
                startActivity(Intent(this, EditProfileActivity::class.java))
            }

        // Settings → abre formulario de registro de perfil
        findViewById<android.widget.ImageButton>(R.id.btnSettings)
            ?.setOnClickListener {
                registerProfileLauncher.launch(Intent(this, RegisterProfileDataActivity::class.java))
            }

        // Preferencias clickeables
        findViewById<android.widget.LinearLayout>(R.id.itemDifficulty)
            ?.setOnClickListener {
                Toast.makeText(this, "Dificultad de ruta", Toast.LENGTH_SHORT).show()
            }

        findViewById<android.widget.LinearLayout>(R.id.itemAccommodation)
            ?.setOnClickListener {
                Toast.makeText(this, "Alojamiento", Toast.LENGTH_SHORT).show()
            }

        findViewById<android.widget.LinearLayout>(R.id.itemBudget)
            ?.setOnClickListener {
                startActivity(Intent(this, TripItemsActivity::class.java).apply {
                    putExtra("items", ArrayList(tripManager.getTripItems(fullTourismList)))
                })
            }
    }

    private fun loadProfileData() {
        val user = auth.currentUser

        // Load from profile_data_prefs
        val prefs = getSharedPreferences("profile_data_prefs", MODE_PRIVATE)
        val nombres = prefs.getString("nombres", "")
        val apellidos = prefs.getString("apellidos", "")
        val tipo = prefs.getString("tipo", "explorador")

        if (!nombres.isNullOrBlank()) {
            findViewById<TextView>(R.id.tvName)?.text = "$nombres $apellidos"
        } else {
            findViewById<TextView>(R.id.tvName)?.text = user?.displayName ?: "Explorador"
        }

        findViewById<TextView>(R.id.tvStatus)?.text =
            if (tipo.equals("guia", ignoreCase = true)) "Guía Verificado" else "Explorador Pro"

        // Datos REALES desde TripManager para el fragmento de perfil en MainActivity
        if (::tripManager.isInitialized && fullTourismList.isNotEmpty()) {
            val myTripItems = tripManager.getTripItems(fullTourismList)
            val savedItems = tripManager.getSavedItems(fullTourismList)
            
            val uniqueDepts = (myTripItems + savedItems).map { it.departamento }.distinct().filter { it.isNotEmpty() }
            val countriesCount = if (uniqueDepts.isEmpty()) 1 else uniqueDepts.size
            val routesCount = myTripItems.size
            val totalKm = (myTripItems.size * 12.5).toInt()

            findViewById<TextView>(R.id.tvCountries)?.text = countriesCount.toString()
            findViewById<TextView>(R.id.tvRoutes)?.text = routesCount.toString()
            findViewById<TextView>(R.id.tvKm)?.text = totalKm.toString()
        }

        // Asegurar que las etiquetas sean correctas
        val col0 = findViewById<TextView>(R.id.tvCountries)?.parent as? LinearLayout
        val statsRow = col0?.parent as? LinearLayout
        val labels = arrayOf("PAÍSES", "RUTAS", "KM")
        for (i in 0 until (statsRow?.childCount ?: 0).coerceAtMost(3)) {
            val col = statsRow?.getChildAt(i) as? LinearLayout
            val labelTv = col?.getChildAt(1) as? TextView
            labelTv?.text = labels[i]
        }
    }

    // =========================================================
    // HEADER INTELIGENTE
    // =========================================================

    private fun setupHeader() {

        val user = auth.currentUser

        val name = user?.displayName ?: "Explorador"

        updateHeaderUI(name)

        headerHandler = Handler(Looper.getMainLooper())

        headerRunnable = object : Runnable {

            override fun run() {

                updateHeaderUI(name)

                headerHandler.postDelayed(this, 60000)
            }
        }

        headerHandler.post(headerRunnable)
    }

    private fun updateHeaderUI(name: String) {

        val calendar = Calendar.getInstance()

        val hour = calendar.get(Calendar.HOUR_OF_DAY)

        val minute = calendar.get(Calendar.MINUTE)

        val timeString =
            String.format("%02d:%02d", hour, minute)

        val greeting = when (hour) {

            in 5..11 ->
                "¡Buenos días, $name! ☀️"

            in 12..17 ->
                "¡Buenas tardes, $name! 🌤️"

            in 18..23 ->
                "¡Buenas noches, $name! 🌙"

            else ->
                "¡Hola, $name! 👋"
        }

        val subGreeting = when (hour) {

            in 5..11 ->
                "¿Listo para la aventura? Son las ${timeString}h"

            in 12..14 ->
                "¿Dónde almorzamos hoy? Son las ${timeString}h"

            in 15..17 ->
                "¿Un café con vista? Son las ${timeString}h"

            in 18..21 ->
                "¿Cena con vista? Son las ${timeString}h"

            in 22..23 ->
                "¿Noche de estrellas? Son las ${timeString}h"

            else ->
                "¿Planeando tu próximo amanecer? Son las ${timeString}h"
        }

        findViewById<TextView>(R.id.tvGreeting)?.text =
            greeting

        findViewById<TextView>(R.id.tvSubGreeting)?.text =
            subGreeting
    }

    // =========================================================
    // LOCATION
    // =========================================================

    private fun setupLocation() {

        locationCallback = object : LocationCallback() {

            override fun onLocationResult(
                result: LocationResult
            ) {

                result.lastLocation?.let { location ->

                    updateLocationUI(location)
                }
            }
        }

        checkLocationPermission()
    }

    private fun checkLocationPermission() {

        when {

            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {

                startLocationUpdates()
            }

            ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) -> {

                showLocationRationale()
            }

            else -> {

                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ),
                    LOCATION_PERMISSION_REQUEST
                )
            }
        }
    }

    private fun showLocationRationale() {

        AlertDialog.Builder(this)
            .setTitle("📍 Ubicación necesaria")
            .setMessage(
                "PURIQ necesita tu ubicación para recomendarte lugares cercanos."
            )

            .setPositiveButton("Permitir") { _, _ ->

                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ),
                    LOCATION_PERMISSION_REQUEST
                )
            }

            .setNegativeButton("Cancelar", null)

            .show()
    }

    private fun startLocationUpdates() {

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            10000L
        ).build()

        if (
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {

            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )

            getLastLocation()
        }
    }

    private fun getLastLocation() {

        if (
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {

            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->

                    location?.let {

                        updateLocationUI(it)
                    }
                }
        }
    }

    private fun updateLocationUI(location: Location) {

        val lat = String.format("%.4f", location.latitude)
        val lon = String.format("%.4f", location.longitude)

        findViewById<TextView>(R.id.tvLatLon)?.text = "Lat: $lat, Lon: $lon"

        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val adminArea = addresses[0].adminArea ?: ""
                val countryCode = addresses[0].countryName ?: ""
                findViewById<TextView>(R.id.tvLocation)?.text =
                    if (adminArea.isNotEmpty()) adminArea else countryCode
            }
        } catch (e: Exception) {
            findViewById<TextView>(R.id.tvLocation)?.text = "Cusco"
        }

        saveLocationToFirebase(location)
    }

    private val DB_URL = "https://prueba-3a785-default-rtdb.firebaseio.com"

    private fun saveLocationToFirebase(location: Location) {

        val userId =
            auth.currentUser?.uid ?: return

        val locationData = hashMapOf(
            "latitude" to location.latitude,
            "longitude" to location.longitude,
            "timestamp" to System.currentTimeMillis()
        )

        FirebaseDatabase.getInstance(DB_URL)
            .getReference("users")
            .child(userId)
            .child("location")
            .setValue(locationData)
    }

    // =========================================================
    // CHIPS
    // =========================================================

    private fun setupChips() {

        val chipNear =
            findViewById<Chip>(R.id.chipNear)

        val chipPopular =
            findViewById<Chip>(R.id.chipPopular)

        val chipFavorites =
            findViewById<Chip>(R.id.chipFavorites)

        val chipImpredecible =
            findViewById<Chip>(R.id.chipImpredecible)

        val chips = listOf(
            chipNear,
            chipPopular,
            chipFavorites,
            chipImpredecible
        ).filterNotNull()

        chips.forEach { chip ->

            chip.setOnClickListener { view ->

                val clickedChip = view as Chip

                chips.forEach {

                    it.isChecked = false
                }

                clickedChip.isChecked = true

                when (clickedChip.id) {

                    R.id.chipNear ->
                        filterDestinations("near")

                    R.id.chipPopular ->
                        filterDestinations("popular")

                    R.id.chipFavorites -> {
                        val saved = tripManager.getSavedItems(fullTourismList)
                        val intent = Intent(this, FavoritesActivity::class.java)
                        intent.putExtra("items", ArrayList(saved))
                        startActivity(intent)
                    }

                    R.id.chipImpredecible ->
                        filterDestinations("impredecible")
                }
            }
        }

        chipNear?.isChecked = true
    }

    private fun filterDestinations(type: String) {
        val filtered = when (type) {
            "impredecible" -> fullTourismList.shuffled().take(6)
            else -> fullTourismList.take(6)
        }
        tourismAdapter.updateData(filtered)
        if (filtered.isNotEmpty()) {
            Toast.makeText(this, "${filtered.size} resultados", Toast.LENGTH_SHORT).show()
        }
    }

    // =========================================================
    // PRESUPUESTO
    // =========================================================

    private fun setupBudget() {
        findViewById<View>(R.id.ivWalletBudget)?.setOnClickListener {
            loadSavedBudget()
        }
        loadSavedBudget()
    }

    private fun loadSavedBudget() {
        val addedItems = tripManager.getTripItems(fullTourismList)
        val totalPlaces = addedItems.size

        if (totalPlaces > 0) {
            var totalPen = 0.0
            for (item in addedItems) {
                val cost = when (item.tipo) {
                    "Hotel" -> 120.0
                    "Guia" -> 80.0
                    "Restaurante" -> 45.0
                    "Agencia" -> 150.0
                    "Museo" -> 25.0
                    "Lugar" -> 20.0
                    else -> 20.0
                }
                totalPen += (cost + 30.0) // Costo + Transporte base
            }

            val totalUsd = totalPen / 3.7
            val perPlacePen = totalPen / totalPlaces
            val perPlaceUsd = perPlacePen / 3.7

            findViewById<TextView>(R.id.tvBudgetAmount)?.text =
                "S/${"%.0f".format(totalPen)} / \$${"%.0f".format(totalUsd)} USD"

            findViewById<TextView>(R.id.tvBudgetRemaining)?.text =
                "x $totalPlaces servicios • S/${"%.0f".format(perPlacePen)} prom. x lugar"

            findViewById<TextView>(R.id.tvLastExpense)?.text =
                "Presupuesto Total"

            findViewById<TextView>(R.id.tvLastExpenseAmount)?.text =
                "S/${"%.0f".format(totalPen)}"
            
            findViewById<android.widget.ProgressBar>(R.id.progressBudget)?.progress = 100
        } else {
            // Si no hay items, intentar cargar el simulado o mostrar 0
            val prefs = getSharedPreferences("budget_prefs", MODE_PRIVATE)
            val savedPerPlace = prefs.getFloat("per_place_pen", 0f)
            
            if (savedPerPlace > 0f) {
                val count = prefs.getInt("total_places", 1)
                val total = savedPerPlace * count
                findViewById<TextView>(R.id.tvBudgetAmount)?.text = "S/${"%.0f".format(total.toDouble())} / \$${"%.0f".format((total/3.7).toDouble())} USD"
                findViewById<TextView>(R.id.tvBudgetRemaining)?.text = "Simulación: $count lugares"
                findViewById<TextView>(R.id.tvLastExpense)?.text = "Último: Simulación"
                findViewById<TextView>(R.id.tvLastExpenseAmount)?.text = "S/${"%.0f".format(savedPerPlace.toDouble())}"
            } else {
                findViewById<TextView>(R.id.tvBudgetAmount)?.text = "S/0 / \$0 USD"
                findViewById<TextView>(R.id.tvBudgetRemaining)?.text = "Agrega servicios para ver tu presupuesto"
                findViewById<TextView>(R.id.tvLastExpense)?.text = "Último: Ninguno"
                findViewById<TextView>(R.id.tvLastExpenseAmount)?.text = "S/0"
            }
            findViewById<android.widget.ProgressBar>(R.id.progressBudget)?.progress = 0
        }

        updateTripItemsDisplay()
    }

    private fun updateTripItemsDisplay() {
        val container = findViewById<LinearLayout>(R.id.tripItemsContainer) ?: return
        container.removeAllViews()

        val addedItems = tripManager.getTripItems(fullTourismList)
        if (addedItems.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "No hay servicios en tu viaje"
                setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                setPadding(0, 20, 0, 20)
            }
            container.addView(emptyTv)
            return
        }

        for (item in addedItems) {
            val row = layoutInflater.inflate(R.layout.item_trip_row, container, false)
            row.findViewById<TextView>(android.R.id.text1).text = "${item.getCategoryEmoji()} ${item.nombre}"
            container.addView(row)
        }
    }

    // =========================================================
    // ROUTE
    // =========================================================

    private fun setupRoute() {

        findViewById<MaterialCardView>(R.id.cardRoute)
            ?.setOnClickListener {

                Toast.makeText(
                    this,
                    "🗺️ Abriendo ruta completa",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    // =========================================================
    // TRANSPORTE PREMIUM
    // =========================================================

    private fun setupTransport() {

        findViewById<MaterialCardView>(R.id.cardUber)
            ?.setOnClickListener {

                openUberAdvanced()
            }

        findViewById<MaterialCardView>(R.id.cardTaxi)
            ?.setOnClickListener {

                callTaxi()
            }

        findViewById<MaterialCardView>(R.id.cardBus)
            ?.setOnClickListener {

                showBusSchedule()
            }
    }

    private fun openUberAdvanced() {

        if (
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            Toast.makeText(
                this,
                "Permiso de ubicación requerido",
                Toast.LENGTH_SHORT
            ).show()

            checkLocationPermission()

            return
        }

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->

                if (location != null) {

                    showTransportOptions(location)

                } else {

                    Toast.makeText(
                        this,
                        "No se pudo obtener tu ubicación",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
    }

    private fun showTransportOptions(location: Location) {

        val options = arrayOf(
            "🚗 Abrir Uber",
            "🗺️ Google Maps",
            "🚕 Taxi Local",
            "🌐 Uber Web"
        )

        AlertDialog.Builder(this)
            .setTitle("Selecciona transporte")
            .setItems(options) { _, which ->

                when (which) {

                    0 -> launchUber(location)

                    1 -> openGoogleMaps(location)

                    2 -> callTaxi()

                    3 -> openUberWeb()
                }
            }
            .show()
    }

    private fun launchUber(location: Location) {

        try {

            val pickupLat = location.latitude
            val pickupLng = location.longitude

            // DESTINO DEMO
            val dropLat = -6.7714
            val dropLng = -79.8409

            val uri = Uri.parse(
                "uber://?action=setPickup" +
                        "&pickup[latitude]=$pickupLat" +
                        "&pickup[longitude]=$pickupLng" +
                        "&pickup[nickname]=Mi ubicación" +
                        "&dropoff[latitude]=$dropLat" +
                        "&dropoff[longitude]=$dropLng" +
                        "&dropoff[nickname]=Destino"
            )

            val intent =
                Intent(Intent.ACTION_VIEW, uri)

            intent.setPackage("com.ubercab")

            startActivity(intent)

        } catch (e: Exception) {

            showUberNotInstalledDialog()
        }
    }

    private fun openGoogleMaps(location: Location) {

        val uri = Uri.parse(
            "geo:${location.latitude},${location.longitude}?q=restaurantes"
        )

        val intent =
            Intent(Intent.ACTION_VIEW, uri)

        intent.setPackage("com.google.android.apps.maps")

        try {

            startActivity(intent)

        } catch (e: Exception) {

            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(
                        "https://maps.google.com"
                    )
                )
            )
        }
    }

    private fun openUberWeb() {

        startActivity(
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://m.uber.com")
            )
        )
    }

    private fun showUberNotInstalledDialog() {

        AlertDialog.Builder(this)
            .setTitle("Uber no instalada")
            .setMessage(
                "No encontramos Uber en tu dispositivo."
            )

            .setPositiveButton("🌐 Uber Web") { _, _ ->

                openUberWeb()
            }

            .setNegativeButton("🗺️ Google Maps") { _, _ ->

                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(
                            "https://maps.google.com"
                        )
                    )
                )
            }

            .setNeutralButton("Cancelar", null)

            .show()
    }

    // =========================================================
    // TAXI
    // =========================================================

    private fun callTaxi() {

        AlertDialog.Builder(this)
            .setTitle("🚕 Taxi Local")
            .setMessage("¿Llamar a un taxi?")

            .setPositiveButton("Llamar") { _, _ ->

                val intent =
                    Intent(Intent.ACTION_DIAL)

                intent.data =
                    Uri.parse("tel:+51999999999")

                startActivity(intent)
            }

            .setNegativeButton("Cancelar", null)

            .show()
    }

    // =========================================================
    // BUS
    // =========================================================

    private fun showBusSchedule() {

        Toast.makeText(
            this,
            "🚌 Horarios de bus próximamente",
            Toast.LENGTH_SHORT
        ).show()
    }

    // =========================================================
    // EMERGENCY
    // =========================================================

    private fun showEmergencyDialog() {

        val emergencyNumbers = arrayOf(
            "🚔 Policía: 105",
            "🚑 Ambulancia: 116",
            "🚒 Bomberos: 116",
            "🛡️ Defensa Civil: 119",
            "📞 Soporte PURIQ: +51 999 888 777"
        )

        AlertDialog.Builder(this)
            .setTitle("🚨 EMERGENCIA")

            .setItems(emergencyNumbers) { _, which ->

                val number = when (which) {

                    0 -> "105"
                    1 -> "116"
                    2 -> "116"
                    3 -> "119"
                    4 -> "+51999888777"

                    else -> ""
                }

                val intent =
                    Intent(Intent.ACTION_DIAL)

                intent.data =
                    Uri.parse("tel:$number")

                startActivity(intent)
            }

            .setPositiveButton("📍 Enviar ubicación") { _, _ ->

                sendEmergencyLocation()
            }

            .setNegativeButton("Cancelar", null)

            .show()
    }

    private fun sendEmergencyLocation() {

        Toast.makeText(
            this,
            "📍 Ubicación enviada",
            Toast.LENGTH_LONG
        ).show()
    }

    // =========================================================
    // MÁS OPCIONES
    // =========================================================

    private fun showMoreOptions() {

        val options = arrayOf(
            "⚙️ Configuración",
            "💱 Cambiar moneda",
            "❓ Ayuda",
            "🚪 Cerrar sesión"
        )

        AlertDialog.Builder(this)
            .setTitle("Más opciones")

            .setItems(options) { _, which ->

                when (which) {

                    0 ->
                        Toast.makeText(
                            this,
                            "Configuración",
                            Toast.LENGTH_SHORT
                        ).show()

                    1 -> changeCurrency()

                    2 ->
                        Toast.makeText(
                            this,
                            "Centro de ayuda",
                            Toast.LENGTH_SHORT
                        ).show()

                    3 -> logout()
                }
            }

            .show()
    }

    private fun changeCurrency() {

        val currencies = arrayOf(
            "USD ($)",
            "EUR (€)",
            "PEN (S/)",
            "MXN ($)",
            "BRL (R$)"
        )

        AlertDialog.Builder(this)
            .setTitle("💱 Seleccionar moneda")

            .setItems(currencies) { _, which ->

                val selected =
                    currencies[which]

                CurrencyManager.setCurrency(
                    code = selected.substring(0, 3),
                    symbol = selected.substring(5, 6)
                )

                Toast.makeText(
                    this,
                    "Moneda cambiada a $selected",
                    Toast.LENGTH_SHORT
                ).show()

                recreate()
            }

            .show()
    }

    private fun logout() {

        AlertDialog.Builder(this)
            .setTitle("Cerrar sesión")
            .setMessage(
                "¿Seguro que quieres salir de PURIQ?"
            )

            .setPositiveButton("Sí, cerrar") { _, _ ->

                getSharedPreferences("budget_prefs", MODE_PRIVATE).edit().clear().apply()
                getSharedPreferences("trip_prefs", MODE_PRIVATE).edit().clear().apply()
                getSharedPreferences("profile_data_prefs", MODE_PRIVATE).edit().clear().apply()
                auth.signOut()

                startActivity(
                    Intent(
                        this,
                        LoginActivity::class.java
                    ).apply {

                        flags =
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                )

                finish()
            }

            .setNegativeButton("Cancelar", null)

            .show()
    }

    // =========================================================
    // PERMISSIONS
    // =========================================================

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {

        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        when (requestCode) {

            LOCATION_PERMISSION_REQUEST -> {

                if (
                    grantResults.isNotEmpty() &&
                    grantResults[0] ==
                    PackageManager.PERMISSION_GRANTED
                ) {

                    startLocationUpdates()

                } else {

                    Toast.makeText(
                        this,
                        "Permiso de ubicación denegado",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // =========================================================
    // TOURISM DATA
    // =========================================================

    private fun setupTourismData() {
        loadTourismJson()
        setupDestinationsRecycler()
        setupSeeAll()
        setupSearchInput()
    }

    private fun loadTourismJson() {
        try {
            val jsonString = assets.open("datos_turismo.json").bufferedReader().use { it.readText() }
            val json = JSONObject(jsonString)

            val categories = mapOf(
                "lugares_turisticos" to "Lugar",
                "hoteles" to "Hotel",
                "restaurantes" to "Restaurante",
                "museos" to "Museo",
                "guias_turisticos" to "Guia",
                "agencias_turisticas" to "Agencia"
            )

            for ((key, tipo) in categories) {
                if (json.has(key)) {
                    val arr = json.getJSONArray(key)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        fullTourismList.add(parseTourismItem(obj, tipo))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun parseTourismItem(obj: JSONObject, tipo: String): TourismItem {
        val idiomasArr = obj.optJSONArray("idiomas")
        val idiomas = mutableListOf<String>()
        if (idiomasArr != null) {
            for (i in 0 until idiomasArr.length()) {
                idiomas.add(idiomasArr.getString(i))
            }
        }

        val especialidadesArr = obj.optJSONArray("especialidades")
        val especialidades = mutableListOf<String>()
        if (especialidadesArr != null) {
            for (i in 0 until especialidadesArr.length()) {
                especialidades.add(especialidadesArr.getString(i))
            }
        }

        val certificacionesArr = obj.optJSONArray("certificaciones")
        val certificaciones = mutableListOf<String>()
        if (certificacionesArr != null) {
            for (i in 0 until certificacionesArr.length()) {
                certificaciones.add(certificacionesArr.getString(i))
            }
        }

        return TourismItem(
            id = obj.optString("id", ""),
            nombre = obj.optString("nombre", ""),
            descripcion = obj.optString("descripcion", ""),
            departamento = obj.optString("departamento", ""),
            categoria = obj.optString("categoria", obj.optString("tipo_comida", "")),
            imagen = obj.optString("imagen", ""),
            latitud = obj.optDouble("latitud", 0.0),
            longitud = obj.optDouble("longitud", 0.0),
            tipo = tipo,
            // Nuevos campos para Guías
            email = if (obj.has("email")) obj.getString("email") else null,
            telefono = if (obj.has("telefono")) obj.getString("telefono") else null,
            ciudad = if (obj.has("ciudad")) obj.getString("ciudad") else null,
            idiomas = if (idiomas.isNotEmpty()) idiomas else null,
            biografia = if (obj.has("biografia")) obj.getString("biografia") else null,
            especialidades = if (especialidades.isNotEmpty()) especialidades else null,
            experienciaAnos = if (obj.has("experiencia_anos")) obj.getInt("experiencia_anos") else null,
            licencia = if (obj.has("licencia")) obj.getString("licencia") else null,
            rating = if (obj.has("rating")) obj.getDouble("rating") else null,
            totalResenas = if (obj.has("total_resenas")) obj.getInt("total_resenas") else null,
            biografiaCorta = if (obj.has("biografia_corta")) obj.getString("biografia_corta") else null,
            certificaciones = if (certificaciones.isNotEmpty()) certificaciones else null
        )
    }

    private fun setupDestinationsRecycler() {
        // Destinations Recycler
        rvDestinations.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        val displayDestinations = fullTourismList.filter { it.tipo != "Guia" }.take(6)
        tourismAdapter = TourismAdapter(displayDestinations) { item ->
            val intent = Intent(this, TourismDetailActivity::class.java)
            intent.putExtra("item", item)
            startActivity(intent)
        }
        rvDestinations.adapter = tourismAdapter

        // Verified Guides Recycler
        rvVerifiedGuides.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        val displayGuides = fullTourismList.filter { it.tipo == "Guia" }
        guidesAdapter = GuideHomeAdapter(displayGuides) { guide: TourismItem ->
            val intent = Intent(this, GuideProfileActivity::class.java)
            intent.putExtra("guide_item", guide)
            startActivity(intent)
        }
        rvVerifiedGuides.adapter = guidesAdapter
    }

    private fun setupSeeAll() {
        tvSeeAll.setOnClickListener {
            val intent = Intent(this, TourismListActivity::class.java)
            intent.putExtra("items", ArrayList(fullTourismList))
            intent.putExtra("title", "Todos los destinos")
            startActivity(intent)
        }
    }

    private fun updateResultSaveButton(btn: com.google.android.material.button.MaterialButton, item: TourismItem) {
        if (tripManager.isSaved(item.id)) {
            btn.text = "❤️  Guardado"
            btn.setBackgroundColor(0xFFE53935.toInt())
        } else {
            btn.text = "❤️  Guardar"
            btn.setBackgroundColor(0xFF2A2A40.toInt())
        }
    }

    private fun updateResultTripButton(btn: com.google.android.material.button.MaterialButton, item: TourismItem) {
        if (tripManager.isAdded(item.id)) {
            btn.text = "✔️  Agregado"
            btn.setBackgroundColor(0xFF4CAF50.toInt())
        } else {
            btn.text = "➕  Agregar al viaje"
            btn.setBackgroundColor(0xFFFF8F00.toInt())
        }
    }

    private fun setupSearchInput() {
        val searchResultCard = findViewById<com.google.android.material.card.MaterialCardView>(R.id.searchResultCard)
        val ivSearchResult = findViewById<ImageView>(R.id.ivSearchResult)
        val tvSearchResultTitle = findViewById<TextView>(R.id.tvSearchResultTitle)
        val tvSearchResultCategory = findViewById<TextView>(R.id.tvSearchResultCategory)
        val tvSearchResultDesc = findViewById<TextView>(R.id.tvSearchResultDesc)
        val btnResultSave = findViewById<com.google.android.material.button.MaterialButton>(R.id.btnResultSave)
        val btnResultMap = findViewById<com.google.android.material.button.MaterialButton>(R.id.btnResultMap)
        val btnResultAddTrip = findViewById<com.google.android.material.button.MaterialButton>(R.id.btnResultAddTrip)
        val searchChips = findViewById<HorizontalScrollView>(R.id.searchChips)
        val recommendationsSection = findViewById<LinearLayout>(R.id.recommendationsSection)

        etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val query = s?.toString()?.lowercase() ?: ""
                if (query.isEmpty()) {
                    searchResultCard.visibility = View.GONE
                    searchChips.visibility = View.VISIBLE
                    recommendationsSection.visibility = View.VISIBLE
                    rvDestinations.visibility = View.VISIBLE
                    tourismAdapter.updateData(fullTourismList.take(6))
                } else {
                    val filtered = fullTourismList.filter {
                        it.nombre.lowercase().contains(query) ||
                        it.descripcion.lowercase().contains(query) ||
                        it.tipo.lowercase().contains(query) ||
                        it.categoria.lowercase().contains(query)
                    }
                    if (filtered.isEmpty()) {
                        searchResultCard.visibility = View.GONE
                        searchChips.visibility = View.GONE
                        recommendationsSection.visibility = View.GONE
                        rvDestinations.visibility = View.GONE
                    } else {
                        val first = filtered.first()
                        tvSearchResultTitle.text = first.nombre
                        tvSearchResultCategory.text = "${first.getCategoryEmoji()} ${first.tipo}"
                        tvSearchResultDesc.text = first.descripcion
                        com.bumptech.glide.Glide.with(this@MainActivity)
                            .load(first.imagen)
                            .centerCrop()
                            .into(ivSearchResult)

                        updateResultTripButton(btnResultAddTrip, first)

                        btnResultSave.setOnClickListener {
                            tripManager.toggleSaved(first.id)
                            updateResultSaveButton(btnResultSave, first)
                        }
                        btnResultMap.setOnClickListener {
                            val intent = Intent(this@MainActivity, MapActivity::class.java)
                            intent.putExtra("lat", first.latitud)
                            intent.putExtra("lng", first.longitud)
                            intent.putExtra("nombre", first.nombre)
                            startActivity(intent)
                        }
                        btnResultAddTrip.setOnClickListener {
                            tripManager.toggleTrip(first.id)
                            updateResultTripButton(btnResultAddTrip, first)
                            loadSavedBudget() // Recalcular presupuesto inmediatamente
                        }

                        searchResultCard.setOnClickListener {
                            if (first.tipo == "Guia") {
                                val intent = Intent(this@MainActivity, GuideProfileActivity::class.java)
                                intent.putExtra("guide_item", first)
                                startActivity(intent)
                            } else {
                                val intent = Intent(this@MainActivity, TourismDetailActivity::class.java)
                                intent.putExtra("item", first)
                                startActivity(intent)
                            }
                        }

                        updateResultSaveButton(btnResultSave, first)
                        searchResultCard.visibility = View.VISIBLE
                        searchChips.visibility = View.GONE
                        recommendationsSection.visibility = View.GONE
                        rvDestinations.visibility = View.GONE
                    }
                }
            }
        })
    }

    private fun setupReviews() {
        rvReviews.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        val database = FirebaseDatabase.getInstance(DB_URL).getReference("reviews")
        
        database.addValueEventListener(object : com.google.firebase.database.ValueEventListener {
            override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                val reviews = mutableListOf<Review>()
                for (postSnapshot in snapshot.children) {
                    val review = postSnapshot.getValue(Review::class.java)
                    if (review != null) {
                        reviews.add(review)
                    }
                }
                reviews.reverse() // Mostrar las más recientes primero
                reviewsAdapter = ReviewAdapter(reviews)
                rvReviews.adapter = reviewsAdapter
            }

            override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
                Toast.makeText(this@MainActivity, "Error al cargar reseñas", Toast.LENGTH_SHORT).show()
            }
        })

        // Botón opcional para escribir reseña de la app en el home si no existe ya uno
        findViewById<TextView>(R.id.tvSeeAllReviews)?.setOnClickListener {
            val intent = Intent(this, WriteReviewActivity::class.java)
            intent.putExtra("target_id", "app")
            intent.putExtra("target_name", "PURIQ App")
            intent.putExtra("target_type", "app")
            startActivity(intent)
        }
    }

    // =========================================================
    // TEMA
    // =========================================================

    private fun updateThemeIcon() {
        val icon = findViewById<android.widget.TextView>(R.id.btnThemeToggle)
        icon?.text = if (ThemeManager.isDarkMode(this)) "\uD83C\uDF19" else "\u2600\uFE0F"
    }

    // =========================================================
    // NAVEGACIÓN
    // =========================================================

    private fun setupBackPressed() {
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (viewFlipper.displayedChild == 1) {
                    switchToExplore()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    // =========================================================
    // LIFECYCLE
    // =========================================================

    override fun onPause() {
        super.onPause()

        if (::fusedLocationClient.isInitialized) {

            fusedLocationClient.removeLocationUpdates(
                locationCallback
            )
        }

        if (::headerHandler.isInitialized &&
            ::headerRunnable.isInitialized
        ) {

            headerHandler.removeCallbacks(
                headerRunnable
            )
        }
    }

    override fun onResume() {
        super.onResume()

        if (
            ::fusedLocationClient.isInitialized &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {

            startLocationUpdates()
        }

        if (::headerHandler.isInitialized &&
            ::headerRunnable.isInitialized
        ) {

            headerHandler.post(headerRunnable)
        }

        if (::tripManager.isInitialized) {
            loadSavedBudget()
        }
    }
}