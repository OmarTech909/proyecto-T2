package com.yourcompany.guimax

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.floatingactionbutton.FloatingActionButton
import de.hdodenhof.circleimageview.CircleImageView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import kotlin.math.*

class MapActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var googleMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var searchMarker: Marker? = null
    private var isRouteMode = false
    private var originMarker: Marker? = null
    private var destMarker: Marker? = null
    private var routePolyline: Polyline? = null
    private var originLatLng: LatLng? = null
    private val okHttpClient = OkHttpClient()

    // POIs de Cusco
    private val pois = listOf(
        POI("Sacsayhuamán", LatLng(-13.5078, -71.9822), POIType.TURISTICO),
        POI("Belmond Lodge", LatLng(-13.5156, -71.9753), POIType.HOTEL),
        POI("Mil Centro", LatLng(-13.5220, -71.9700), POIType.RESTAURANTE),
        POI("Plaza de Armas", LatLng(-13.5167, -71.9788), POIType.TURISTICO),
        POI("Cristo Blanco", LatLng(-13.5030, -71.9825), POIType.TURISTICO),
        POI("San Pedro Market", LatLng(-13.5205, -71.9830), POIType.RESTAURANTE)
    )

    private val markers = mutableListOf<Marker>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)

        // Inicializar ubicación
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Configurar mapa
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        setupUI()
    }

    private fun setupUI() {
        val btnCreateRoute = findViewById<MaterialButton>(R.id.btnCreateRoute)
        val btnNearby = findViewById<MaterialCardView>(R.id.btnNearby)
        val fabMyLocation = findViewById<FloatingActionButton>(R.id.fabMyLocation)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        val profileAvatar = findViewById<CircleImageView>(R.id.ivUserAvatar)
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val ivSearchAction = findViewById<ImageView>(R.id.ivSearchAction)

        val chipTuristico = findViewById<Chip>(R.id.chipTuristico)
        val chipRestaurante = findViewById<Chip>(R.id.chipRestaurante)
        val chipHotel = findViewById<Chip>(R.id.chipHotel)

        chipTuristico.setOnClickListener { filterPOIs(POIType.TURISTICO) }
        chipRestaurante.setOnClickListener { filterPOIs(POIType.RESTAURANTE) }
        chipHotel.setOnClickListener { filterPOIs(POIType.HOTEL) }

        profileAvatar.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        btnCreateRoute.setOnClickListener {
            if (isRouteMode) {
                clearRoute()
            } else {
                startRouteCreation()
            }
        }

        btnNearby.setOnClickListener {
            Toast.makeText(this, "Buscando lugares cercanos...", Toast.LENGTH_SHORT).show()
        }

        fabMyLocation.setOnClickListener {
            moveToCurrentLocation()
        }

        // Buscar lugar al presionar el icono de búsqueda
        ivSearchAction.setOnClickListener {
            searchPlace(etSearch.text.toString().trim())
        }

        // Buscar lugar al presionar "Search" en el teclado
        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchPlace(etSearch.text.toString().trim())
                true
            } else false
        }

        bottomNav.selectedItemId = R.id.nav_map
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_map -> true
                R.id.nav_budget -> {
                    Toast.makeText(this, "Presupuesto", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    true
                }
                R.id.nav_more -> {
                    Toast.makeText(this, "Más opciones", Toast.LENGTH_SHORT).show()
                    true
                }
                else -> false
            }
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // Estilo oscuro
        try {
            val success = googleMap.setMapStyle(
                MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style_dark)
            )
            if (!success) {
                Toast.makeText(this, "Error cargando estilo", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Configuración
        googleMap.uiSettings.apply {
            isZoomControlsEnabled = false
            isMyLocationButtonEnabled = false
            isMapToolbarEnabled = false
        }

        // Centro en Cusco
        googleMap.moveCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(-13.5167, -71.9788), 14f)
        )

        // Recibir destino desde otra actividad
        val lat = intent.getDoubleExtra("lat", -1.0)
        val lng = intent.getDoubleExtra("lng", -1.0)
        val nombre = intent.getStringExtra("nombre")
        if (lat != -1.0 && lng != -1.0 && nombre != null) {
            val destLatLng = LatLng(lat, lng)
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(destLatLng, 15f))
            googleMap.addMarker(MarkerOptions().position(destLatLng).title(nombre))
        }

        // Pedir permisos
        checkLocationPermission()

        // Agregar POIs
        addPOIsToMap()
    }

    private fun addPOIsToMap() {
        pois.forEach { poi ->
            val marker = googleMap.addMarker(
                MarkerOptions()
                    .position(poi.location)
                    .title(poi.name)
                    .icon(getMarkerIcon(poi.type))
            )
            marker?.let { markers.add(it) }
        }

        googleMap.setOnMarkerClickListener { marker ->
            Toast.makeText(this, marker.title, Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun getMarkerIcon(type: POIType): BitmapDescriptor {
        val color = when (type) {
            POIType.TURISTICO -> BitmapDescriptorFactory.HUE_ORANGE
            POIType.RESTAURANTE -> BitmapDescriptorFactory.HUE_RED
            POIType.HOTEL -> BitmapDescriptorFactory.HUE_CYAN
        }
        return BitmapDescriptorFactory.defaultMarker(color)
    }

    private fun filterPOIs(type: POIType) {
        markers.forEach { marker ->
            val poi = pois.find { it.name == marker.title }
            marker.isVisible = poi?.type == type
        }
    }

    private fun checkLocationPermission() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED -> {
                enableMyLocation()
            }
            else -> {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ),
                    1001
                )
            }
        }
    }

    private fun enableMyLocation() {
        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            googleMap.isMyLocationEnabled = true

            // Obtener última ubicación conocida
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    val currentLatLng = LatLng(it.latitude, it.longitude)
                    googleMap.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f)
                    )
                }
            }
        }
    }

    private fun moveToCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    val currentLatLng = LatLng(it.latitude, it.longitude)
                    googleMap.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(currentLatLng, 16f)
                    )
                } ?: Toast.makeText(this, "Ubicación no disponible", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001 && grantResults.isNotEmpty()
            && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            enableMyLocation()
        }
    }

    private fun searchPlace(query: String) {
        if (query.isEmpty()) {
            Toast.makeText(this, "Escribe un lugar para buscar", Toast.LENGTH_SHORT).show()
            return
        }

        val geocoder = Geocoder(this, Locale.getDefault())
        try {
            val addresses = geocoder.getFromLocationName(query, 1)
            if (addresses.isNullOrEmpty()) {
                Toast.makeText(this, "No se encontró \"$query\"", Toast.LENGTH_SHORT).show()
                return
            }

            val address = addresses[0]
            val latLng = LatLng(address.latitude, address.longitude)
            val placeName = address.featureName ?: query

            // Ocultar teclado
            val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.hideSoftInputFromWindow(
                findViewById<EditText>(R.id.etSearch).windowToken, 0
            )

            if (isRouteMode) {
                if (originLatLng != null) {
                    findViewById<EditText>(R.id.etSearch).hint = "¿A dónde quieres explorar?"
                    requestRoute(originLatLng!!, latLng, placeName)
                } else {
                    isRouteMode = false
                    findViewById<MaterialButton>(R.id.btnCreateRoute).text = "🔗  Crear ruta desde aquí"
                    Toast.makeText(this, "Espera a que se obtenga tu ubicación", Toast.LENGTH_SHORT).show()
                    searchMarker?.remove()
                    searchMarker = googleMap.addMarker(
                        MarkerOptions()
                            .position(latLng)
                            .title(placeName)
                            .snippet(address.getAddressLine(0))
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_VIOLET))
                    )
                    searchMarker?.showInfoWindow()
                    googleMap.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(latLng, 15f)
                    )
                }
            } else {
                searchMarker?.remove()
                searchMarker = googleMap.addMarker(
                    MarkerOptions()
                        .position(latLng)
                        .title(placeName)
                        .snippet(address.getAddressLine(0))
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_VIOLET))
                )
                searchMarker?.showInfoWindow()
                googleMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(latLng, 15f)
                )
            }

        } catch (e: Exception) {
            Toast.makeText(this, "Error al buscar: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startRouteCreation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            checkLocationPermission()
            return
        }

        clearRoute()
        isRouteMode = true
        findViewById<MaterialButton>(R.id.btnCreateRoute).text = "🗑  Cancelar ruta"
        findViewById<EditText>(R.id.etSearch).hint = "Destino: ¿a dónde quieres ir?"
        Toast.makeText(this, "Escribe tu destino en el buscador", Toast.LENGTH_SHORT).show()

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                originLatLng = LatLng(location.latitude, location.longitude)
                originMarker = googleMap.addMarker(
                    MarkerOptions()
                        .position(originLatLng!!)
                        .title("Mi ubicación")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
                )
                googleMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(originLatLng!!, 15f)
                )
            } else {
                Toast.makeText(this, "Ubicación no disponible. Activa el GPS", Toast.LENGTH_SHORT).show()
                isRouteMode = false
                findViewById<MaterialButton>(R.id.btnCreateRoute).text = "🔗  Crear ruta desde aquí"
                findViewById<EditText>(R.id.etSearch).hint = "¿A dónde quieres explorar?"
            }
        }
    }

    private fun requestRoute(origin: LatLng, destination: LatLng, destName: String) {
        isRouteMode = false
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "https://maps.googleapis.com/maps/api/directions/json" +
                        "?origin=${origin.latitude},${origin.longitude}" +
                        "&destination=${destination.latitude},${destination.longitude}" +
                        "&key=AIzaSyDTDupf0OMm6qC2DP8HTP3qUOmMclUAvMw&language=es&alternatives=true"

                val request = Request.Builder().url(url).build()
                val response = okHttpClient.newCall(request).execute()
                val json = JSONObject(response.body!!.string())

                if (json.getString("status") != "OK") {
                    val errorMsg = json.optString("error_message", "Sin mensaje")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@MapActivity,
                            "Error: ${json.getString("status")} - $errorMsg",
                            Toast.LENGTH_LONG).show()
                    }
                    return@launch
                }

                val routes = json.getJSONArray("routes")
                if (routes.length() == 0) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@MapActivity,
                            "No se encontró ninguna ruta", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                var bestRoute: JSONObject? = null
                var bestDuration = Long.MAX_VALUE
                for (i in 0 until routes.length()) {
                    val route = routes.getJSONObject(i)
                    val leg = route.getJSONArray("legs").getJSONObject(0)
                    val duration = leg.getJSONObject("duration").getLong("value")
                    if (duration < bestDuration) {
                        bestDuration = duration
                        bestRoute = route
                    }
                }

                val leg = bestRoute!!.getJSONArray("legs").getJSONObject(0)
                val distanceText = leg.getJSONObject("distance").getString("text")
                val durationText = leg.getJSONObject("duration").getString("text")
                val points = bestRoute.getJSONObject("overview_polyline").getString("points")
                val routePoints = decodePolyline(points)

                withContext(Dispatchers.Main) {
                    destMarker = googleMap.addMarker(
                        MarkerOptions()
                            .position(destination)
                            .title(destName)
                            .snippet("🕐 $durationText · $distanceText")
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
                    )
                    destMarker?.showInfoWindow()

                    routePolyline?.remove()
                    routePolyline = googleMap.addPolyline(
                        PolylineOptions()
                            .addAll(routePoints)
                            .width(6f)
                            .color(0xFF448AFF.toInt())
                            .startCap(SquareCap())
                            .endCap(SquareCap())
                            .jointType(JointType.ROUND)
                    )

                    val bounds = LatLngBounds.builder()
                        .include(origin)
                        .include(destination)
                        .build()
                    googleMap.animateCamera(
                        CameraUpdateFactory.newLatLngBounds(bounds, 100)
                    )

                    findViewById<MaterialButton>(R.id.btnCreateRoute).text = "🗑  Limpiar ruta"
                    Toast.makeText(this@MapActivity,
                        "🕐 $durationText", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MapActivity,
                        "Error de conexión: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun clearRoute() {
        isRouteMode = false
        originMarker?.remove()
        destMarker?.remove()
        routePolyline?.remove()
        originMarker = null
        destMarker = null
        routePolyline = null
        originLatLng = null
        findViewById<MaterialButton>(R.id.btnCreateRoute).text = "🔗  Crear ruta desde aquí"
        findViewById<EditText>(R.id.etSearch).hint = "¿A dónde quieres explorar?"
    }

    private fun decodePolyline(encoded: String): List<LatLng> {
        val poly = mutableListOf<LatLng>()
        var index = 0
        var lat = 0
        var lng = 0
        while (index < encoded.length) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lat += dlat
            shift = 0
            result = 0
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lng += dlng
            poly.add(LatLng(lat / 1e5, lng / 1e5))
        }
        return poly
    }

    data class POI(val name: String, val location: LatLng, val type: POIType)

    enum class POIType { TURISTICO, RESTAURANTE, HOTEL }
}