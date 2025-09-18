package caesar.elang.bustracking.fragments

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import caesar.elang.bustracking.EstimasiActivity
import caesar.elang.bustracking.EstimasiActivityLansia
import caesar.elang.bustracking.R
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import com.google.maps.android.SphericalUtil


class TrackingFragmentLansia : Fragment(), OnMapReadyCallback {

    private lateinit var map: GoogleMap
    private lateinit var database: DatabaseReference
    private lateinit var busListeners: MutableList<Pair<String, ValueEventListener>>
    private var btnToggleRoute: FloatingActionButton? = null
    private var btnTrackMe: FloatingActionButton? = null
    private var btnBusInfo: Button? = null
    private var btnCreateRoute: Button? = null
    private var isRouteVisible = false
    private var busRoutePolyline: Polyline? = null
    private var userMarker: Marker? = null
    private var busMarkers = mutableMapOf<String, Marker>()
    private var selectedBusId: String? = null
    private var selectedBusLocation: LatLng? = null
    private var btnEstimasi: Button? = null
    private var userPointsRef: DatabaseReference? = null
    private var userId: String? = null

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var isLocationTracking = false

    private lateinit var busIcon: BitmapDescriptor

    private val busRouteCoordinates = listOf(
        LatLng(-7.82831281294474, 111.98489899716273),
        LatLng(-7.811317566498112, 111.99146075429418),
        LatLng(-7.811160447797574, 112.00120686519108),
        LatLng(-7.806777513758512, 112.00250832438866),
        LatLng(-7.804253581078329, 112.00266544764823),
        LatLng(-7.802939194600957, 112.00291189528194),
        LatLng(-7.804332598844037, 112.00438579000382),
        LatLng(-7.804655074311861, 112.00453853583197),
        LatLng(-7.811656143578387, 112.00482812188801),
        LatLng(-7.811883808297708, 112.00521674957537),
        LatLng(-7.812945126039671, 112.00622380230908),
        LatLng(-7.81338698288305, 112.00872872014956),
        LatLng(-7.812248931087683, 112.00881980883644),
        LatLng(-7.810981468650963, 112.00880098014707),
        LatLng(-7.810849101443432, 112.00899464062645),
        LatLng(-7.812483694791871, 112.02050115889655),
        LatLng(-7.815608681027171, 112.01985746652508),
        LatLng(-7.822207825626904, 112.01858713844767),
        LatLng(-7.824223277843923, 112.02684300462703),
        LatLng(-7.818304498266264, 112.02908944021009),
        LatLng(-7.81641476801101, 112.02348730068864),
        LatLng(-7.815633484098571, 112.01984337750258),
        LatLng(-7.815630166299863, 112.01985986115821),
        LatLng(-7.814427837856035, 112.01411207601932),
        LatLng(-7.820468375523616, 112.01205231114413),
        LatLng(-7.822130367928089, 112.01858452358493),
        LatLng(-7.829033802171172, 112.01719054976753),
        LatLng(-7.827015670216393, 112.00568758748071),
        LatLng(-7.82295686799563, 112.00596292584213),
        LatLng(-7.81305261341804, 112.00557121364993),
        LatLng(-7.81305261341804, 112.00570746137402),
        LatLng(-7.8128939270514755, 112.00555745281143),
        LatLng(-7.811162340312162, 112.00445691622775),
        LatLng(-7.811102076024751, 112.00426429204555),
        LatLng(-7.8111491057118405, 112.0012080296844),
        LatLng(-7.827612989715103, 111.99653899471866),
        LatLng(-7.828350558970665, 111.98484395321596)
    )
    private val halteStops = listOf(
        "Terminal Tamanan"          to LatLng(-7.82831281294474, 111.98489899716273),
        "Halte Dr. Sahardjo"        to LatLng(-7.826958, 111.9853849),
        "RSU Lirboyo"               to LatLng(-7.8166472, 111.9892803),
        "Kantor Kelurahan Sukorame" to LatLng(-7.8114017, 111.9920135),
        "RSU Daha Husada"           to LatLng(-7.8112626, 111.9979557),
        "Mojoroto Indah"            to LatLng(-7.8085926, 112.0019598),
        "Wisata"                    to LatLng(-7.8035645, 112.0035702),
        "Dinas Sosial"              to LatLng(-7.8097816, 112.0046836),
        "Taman Harmoni"             to LatLng(-7.8127827, 112.0060185),
        "Kantor Pos"                to LatLng(-7.8109684, 112.0096481),
        "SMPN 1 Kediri"             to LatLng(-7.8113574, 112.0124423),
        "Halte Hasanudin I"         to LatLng(-7.8117968, 112.0153999),
        "Halte Hasanudin II"        to LatLng(-7.8122724, 112.0187843),
        "Apotek Pemuda 2"           to LatLng(-7.8138539, 112.0202411),
        "Citihub Hotel"             to LatLng(-7.8169867, 112.0196041),
        "SMPN 3 Kediri"             to LatLng(-7.8207004, 112.0188925),
        "Pasar Pahing"              to LatLng(-7.8228179, 112.0211097),
        "Pondok LDII"               to LatLng(-7.8242002, 112.0266003),
        "Halte A. Yani I"           to LatLng(-7.8194246, 112.0287107),
        "SDN Banjaran 5"            to LatLng(-7.8175084, 112.0266208),
        "HokBen"                    to LatLng(-7.8160537, 112.0217659),
        "Kediri Mall"               to LatLng(-7.8155403, 112.0193204),
        "Stasiun Kediri"            to LatLng(-7.8167962, 112.0132933),
        "Pasar Setono Betek"        to LatLng(-7.8215565, 112.0160176),
        "Ruko Kilisuci"             to LatLng(-7.8227323, 112.0185018),
        "Percetakan Dalas"          to LatLng(-7.825722, 112.0179263),
        "Simpang Tiga Sunan Geseng" to LatLng(-7.8288301, 112.0157255),
        "Halte Brigjen Katamso"     to LatLng(-7.8280112, 112.0111768),
        "Bandar Ngalim"             to LatLng(-7.8271593, 112.0063201),
        "Pizza Hut Delivery"        to LatLng(-7.8249014, 112.0058226),
        "RSUD Kilisuci"             to LatLng(-7.8175682, 112.0056878),
        "Gereja Merah"              to LatLng(-7.8121702, 112.0051123),
        "SMAN 1 Kediri"             to LatLng(-7.8111035, 112.0030879),
        "Halte Penanggungan"        to LatLng(-7.8138822, 112.0004985),
        "UDINUS"                    to LatLng(-7.8175821, 111.9994483),
        "Halte Semeru"              to LatLng(-7.8277757, 111.9942414)
    )
    private val halteMarkers = mutableListOf<Marker>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_tracking_lansia, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Inisialisasi tombol dengan tipe yang benar
        btnToggleRoute = view.findViewById(R.id.btnToggleRoute)
        btnTrackMe = view.findViewById(R.id.btnTrackMe)

        // Gunakan Button atau AppCompatButton di sini
        btnBusInfo = view.findViewById(R.id.btnBusInfo)
        btnCreateRoute = view.findViewById(R.id.btnCreateRoute)

        // Initialize database reference - no change needed for buses reference
        database = FirebaseDatabase.getInstance().reference.child("buses")
        busListeners = mutableListOf()

        // Initialize location services
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
        btnEstimasi = view.findViewById(R.id.btnEstimasi)
        if (btnEstimasi == null) {
            Log.e("EstimasiFitur", "btnEstimasi not found in layout")
        } else {
            Log.d("EstimasiFitur", "btnEstimasi found in layout")
            // Force initial state to ensure it's in the correct state
            btnEstimasi?.visibility = View.GONE
        }

        // Setup map fragment
        // Buat instance SupportMapFragment baru
        val mapFragment = SupportMapFragment.newInstance()
        val firebaseAuth = FirebaseAuth.getInstance()
        userId = firebaseAuth.currentUser?.uid
        Log.d("EstimasiFitur", "Current user ID: $userId")

        // Update database reference with logging
        if (userId != null) {
            // The reference to penumpang doesn't need to change as we're handling
            // both structures in checkUserPoints()
            userPointsRef = FirebaseDatabase.getInstance().reference.child("penumpang").child(userId!!)
            Log.d("EstimasiFitur", "Database reference set to: ${userPointsRef?.path}")
            checkUserPoints()
        } else {
            Log.e("EstimasiFitur", "User ID is null, can't check points")
        }

        // Tambahkan fragment ke container
        childFragmentManager
            .beginTransaction()
            .replace(R.id.mapView, mapFragment)
            .commit()

        // Dapatkan callback saat peta siap
        mapFragment.getMapAsync(this)

        // Initialize UI components
        setupUI(view)

        // Pre-cache bus icon for better performance
        lifecycleScope.launch(Dispatchers.IO) {
            val icon = resizeMapIcon(R.drawable.ic_bus_logo, 150, 60)
            withContext(Dispatchers.Main) {
                busIcon = icon
            }
        }

        // Initialize location callback
        setupLocationCallback()
    }

    private fun checkUserPoints() {
        // Add logging to confirm the reference path
        Log.d("EstimasiFitur", "Checking points for user ID: ${userId}, Path: ${userPointsRef?.path}")

        userPointsRef?.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                // Log the entire snapshot to see what we're getting
                Log.d("EstimasiFitur", "Data snapshot: ${snapshot.value}")

                var points = 0L

                // Check if the structure has unique IDs as sub-nodes
                if (snapshot.hasChildren() && !snapshot.hasChild("poin")) {
                    // New structure with unique IDs - find the most recent entry
                    var latestTimestamp = 0L

                    for (entrySnapshot in snapshot.children) {
                        val timestamp = entrySnapshot.child("timestamp").getValue(Long::class.java) ?: 0L

                        if (timestamp > latestTimestamp) {
                            latestTimestamp = timestamp
                            points = entrySnapshot.child("poin").getValue(Long::class.java) ?: 0L
                        }
                    }

                    Log.d("EstimasiFitur", "Using new structure, latest points: $points")
                } else {
                    // Original structure with direct "poin" child
                    points = snapshot.child("poin").getValue(Long::class.java) ?: 0L
                    Log.d("EstimasiFitur", "Using original structure, points: $points")
                }

                // Show the estimasi button if points are 1000 or more
                if (points >= 1000) {
                    Log.d("EstimasiFitur", "Points ≥ 1000, trying to show button")

                    if (btnEstimasi == null) {
                        Log.e("EstimasiFitur", "Button is null!")
                    } else {
                        btnEstimasi?.visibility = View.VISIBLE
                        Log.d("EstimasiFitur", "Button visibility set to VISIBLE")

                        // Toast notification
                        if (btnEstimasi?.tag != "shown") {
                            Toast.makeText(
                                context,
                                "Selamat! Anda telah membuka fitur Estimasi Tujuan!",
                                Toast.LENGTH_LONG
                            ).show()
                            btnEstimasi?.tag = "shown"
                            Log.d("EstimasiFitur", "Toast shown and button tagged")
                        }
                    }
                } else {
                    Log.d("EstimasiFitur", "Points < 1000, hiding button")
                    btnEstimasi?.visibility = View.GONE
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("EstimasiFitur", "Failed to check user points", error.toException())
            }
        })
    }
    private fun navigateToEstimasiActivity() {
        val intent = Intent(activity, EstimasiActivityLansia::class.java)

        // Optionally pass any data to the EstimasiActivity
        if (selectedBusId != null) {
            intent.putExtra("BUS_ID", selectedBusId)
        }

        // Start the activity
        startActivity(intent)
    }
    private fun showBusSelectionDialog() {
        val busInfoDialog = AlertDialog.Builder(requireContext())
        val inflater = requireActivity().layoutInflater
        val dialogView = inflater.inflate(R.layout.dialog_bus_selection, null)
        val busList = dialogView.findViewById<ListView>(R.id.busListView)

        busInfoDialog.setTitle("Select Bus")
        busInfoDialog.setView(dialogView)

        val dialog = busInfoDialog.create()

        // Fetch buses from Firebase
        database.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val busItems = mutableListOf<BusItem>()

                for (busSnapshot in snapshot.children) {
                    val busId = busSnapshot.key ?: continue

                    // Get the first entry to read bus name
                    val firstEntry = busSnapshot.children.firstOrNull()
                    val busName = firstEntry?.child("busName")?.getValue(String::class.java) ?: "Bus $busId"

                    busItems.add(BusItem(busId, busName))
                }

                val adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_list_item_1,
                    busItems.map { it.busName }
                )

                busList.adapter = adapter

                busList.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
                    val selectedBus = busItems[position]
                    selectBus(selectedBus.busId)
                    dialog.dismiss()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Failed to load buses", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        })

        dialog.show()
    }
    private fun selectBus(busId: String) {
        selectedBusId = busId
        Toast.makeText(context, "Bus selected. Tracking bus $busId", Toast.LENGTH_SHORT).show()

        // Focus camera on selected bus
        val marker = busMarkers[busId]
        if (marker != null) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(marker.position, 16f))
            selectedBusLocation = marker.position
        } else {
            // If marker doesn't exist yet, fetch the location from Firebase
            database.child(busId).addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    // Find the most recent entry
                    var latestTimestamp = 0L
                    var latitude = 0.0
                    var longitude = 0.0

                    // Loop through all unique ID entries
                    for (entrySnapshot in snapshot.children) {
                        val timestamp = entrySnapshot.child("timestamp").getValue(Long::class.java) ?: 0L

                        // Check if this is the most recent entry
                        if (timestamp > latestTimestamp) {
                            latestTimestamp = timestamp
                            latitude = entrySnapshot.child("latitude").getValue(Double::class.java) ?: 0.0
                            longitude = entrySnapshot.child("longitude").getValue(Double::class.java) ?: 0.0
                        }
                    }

                    // Only update if we found valid entries
                    if (latestTimestamp > 0) {
                        val position = LatLng(latitude, longitude)
                        map.animateCamera(CameraUpdateFactory.newLatLngZoom(position, 16f))
                        selectedBusLocation = position
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(context, "Failed to get bus location", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }

    private fun createRouteToSelectedBus() {
        if (selectedBusId == null || selectedBusLocation == null) {
            Toast.makeText(context, "Please select a bus first", Toast.LENGTH_SHORT).show()
            return
        }
        if (userMarker == null) {
            Toast.makeText(context, "Your location is not available. Enable tracking first.", Toast.LENGTH_SHORT).show()
            return
        }

        val busLoc = selectedBusLocation!!

        // 1) Cari halte terdekat BESERTA indeks-nya
        val nearestEntry = halteStops
            .mapIndexed { idx, pair -> Triple(idx, pair.first, pair.second) }
            .minByOrNull { (_, _, pos) ->
                SphericalUtil.computeDistanceBetween(busLoc, pos)
            } ?: run {
            Toast.makeText(context, "Tidak ada halte tersedia", Toast.LENGTH_SHORT).show()
            return
        }

        val nearestIndex = nearestEntry.first
        val nearestName  = nearestEntry.second
        // 2) Pilih halte selanjutnya dalam urutan
        val nextIndex = (nearestIndex + 1).coerceAtMost(halteStops.lastIndex)
        val nextName  = halteStops[nextIndex].first
        val nextLatLng = halteStops[nextIndex].second

        Toast.makeText(
            context,
            "Bus sudah lewat $nearestName, menuju halte selanjutnya: $nextName",
            Toast.LENGTH_LONG
        ).show()

        // 3) Gambar rute dari lokasi user ke nextLatLng
        val loadingIndicator = view?.findViewById<ProgressBar>(R.id.loadingIndicator)
        loadingIndicator?.visibility = View.VISIBLE

        // Hapus rute/marker sebelumnya
        busRoutePolyline?.remove()
        halteMarkers.forEach { it.remove() }
        halteMarkers.clear()

        val userLoc = userMarker!!.position

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val jsonData = getOSRMDirectionsData(userLoc, nextLatLng)
                withContext(Dispatchers.Main) {
                    drawRouteFromOSRMResult(jsonData)
                    loadingIndicator?.visibility = View.GONE
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Failed to get directions: ${e.message}", Toast.LENGTH_SHORT).show()
                    loadingIndicator?.visibility = View.GONE
                }
            }
        }
    }

    // Function to request routes from OSRM API
    private fun drawRouteFromOSRMResult(jsonData: String) {
        try {
            val jsonObject = JSONObject(jsonData)
            val code = jsonObject.getString("code")

            if (code != "Ok") {
                Toast.makeText(context, "No routes found", Toast.LENGTH_SHORT).show()
                return
            }

            val routes = jsonObject.getJSONArray("routes")
            if (routes.length() == 0) {
                Toast.makeText(context, "No routes found", Toast.LENGTH_SHORT).show()
                return
            }

            // Get the first route
            val route = routes.getJSONObject(0)
            val geometry = route.getString("geometry")
            val path = decodePolyline(geometry)

            // Create polyline using the points
            if (path.isNotEmpty()) {
                val polylineOptions = PolylineOptions()
                    .addAll(path)
                    .width(10f)
                    .color(Color.parseColor("#4CAF50"))
                    .geodesic(true)

                busRoutePolyline = map.addPolyline(polylineOptions)

                // FIXED: Properly access distance and duration values
                // They are directly numbers, not objects
                val distance = route.getDouble("distance") / 1000 // Convert to km
                val duration = route.getDouble("duration") / 60 // Convert to minutes

                Toast.makeText(
                    context,
                    "Distance: ${String.format("%.2f", distance)} km, Duration: ${String.format("%.0f", duration)} min",
                    Toast.LENGTH_LONG
                ).show()

                // Zoom to show the entire route
                val boundsBuilder = LatLngBounds.Builder()
                for (point in path) {
                    boundsBuilder.include(point)
                }

                val bounds = boundsBuilder.build()
                val padding = 100 // padding in pixels
                val cameraUpdate = CameraUpdateFactory.newLatLngBounds(bounds, padding)
                map.animateCamera(cameraUpdate)
            }
        } catch (e: Exception) {
            Log.e("OSRMAPI", "Error parsing JSON: ${e.message}", e)
            // Log detailed error information for debugging
            Log.e("OSRMAPI", "JSON data: $jsonData")
            e.printStackTrace()

            Toast.makeText(context, "Route calculation failed", Toast.LENGTH_SHORT).show()
        }
    }

    // Also update the getOSRMDirectionsData function to add logging
    private suspend fun getOSRMDirectionsData(origin: LatLng, destination: LatLng): String {
        val baseUrl = "https://router.project-osrm.org/route/v1/driving"
        val coordinates = "${origin.longitude},${origin.latitude};${destination.longitude},${destination.latitude}"
        val url = "$baseUrl/$coordinates?overview=full&geometries=polyline"

        Log.d("OSRMAPI", "Making request to: $url")

        var connection: HttpURLConnection? = null
        try {
            val urlObj = URL(url)
            connection = urlObj.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.connect()

            val responseCode = connection.responseCode
            if (responseCode != 200) {
                throw Exception("HTTP error code: $responseCode")
            }

            val reader = BufferedReader(InputStreamReader(connection.inputStream))
            val stringBuilder = StringBuilder()
            var line: String?

            while (reader.readLine().also { line = it } != null) {
                stringBuilder.append(line)
            }

            val response = stringBuilder.toString()
            Log.d("OSRMAPI", "Received response with length: ${response.length}")
            return response
        } catch (e: Exception) {
            Log.e("OSRMAPI", "Error making request: ${e.message}", e)
            throw e
        } finally {
            connection?.disconnect()
        }
    }
    private fun decodePolyline(encoded: String): List<LatLng> {
        val poly = ArrayList<LatLng>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                b = encoded[index++].toInt() - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lat += dlat

            shift = 0
            result = 0
            do {
                b = encoded[index++].toInt() - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lng += dlng

            val p = LatLng(lat.toDouble() / 1E5, lng.toDouble() / 1E5)
            poly.add(p)
        }
        return poly
    }


    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap

        // Apply modern map styling
        applyMapStyling()

        // Set initial view to Kediri
        val kediriLocation = LatLng(-7.8480, 112.0175)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(kediriLocation, 12f))

        // Start listening for bus location updates
        setupBusLocationTracking()
    }

    private fun applyMapStyling() {
        try {
            // Enable zoom controls but with modern UI
            map.uiSettings.apply {
                isZoomControlsEnabled = true
                isCompassEnabled = true
                isMapToolbarEnabled = false
            }

            // Apply night mode or custom styling here if needed
            // val success = map.setMapStyle(MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style))
        } catch (e: Exception) {
            // Handle map styling errors
        }
    }


    private fun toggleBusRoute() {
        if (isRouteVisible) {
            // Sembunyikan polyline
            busRoutePolyline?.remove()
            // Sembunyikan semua halte
            halteMarkers.forEach { it.remove() }
            halteMarkers.clear()

            btnToggleRoute?.setImageResource(R.drawable.ic_route_on)
            Toast.makeText(requireContext(), "Rute disembunyikan", Toast.LENGTH_SHORT).show()
        } else {
            addBusRoutePolyline()
            btnToggleRoute?.setImageResource(R.drawable.ic_route_on)
            Toast.makeText(requireContext(), "Rute ditampilkan", Toast.LENGTH_SHORT).show()
        }
        isRouteVisible = !isRouteVisible
    }


    private fun addBusRoutePolyline() {
        // Buat polyline seperti sebelumnya
        val polylineOptions = PolylineOptions()
            .addAll(busRouteCoordinates)
            .width(8f)
            .color(Color.parseColor("#3F51B5"))
            .pattern(listOf(Dot(), Gap(20f)))
            .geodesic(true)

        busRoutePolyline = map.addPolyline(polylineOptions)

        // Marker terminal awal & akhir
        map.addMarker(
            MarkerOptions()
                .position(busRouteCoordinates.first())
                .title("Terminal Awal")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
        )
        map.addMarker(
            MarkerOptions()
                .position(busRouteCoordinates.last())
                .title("Terminal Akhir")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
        )

        // 3. Tambahkan marker halte
        halteStops.forEach { (name, position) ->
            val m = map.addMarker(
                MarkerOptions()
                    .position(position)
                    .title(name)
                    // pilih ikon halte, misal default color OR gambar custom
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE))
            )
            m?.let { halteMarkers.add(it) }
        }
    }


    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    updateUserLocation(location)
                }
            }
        }
    }

    private fun toggleLocationTracking() {
        if (isLocationTracking) {
            stopLocationUpdates() // Stop location tracking
            btnTrackMe?.setImageResource(R.drawable.ic_lokasiku) // Change icon
            Toast.makeText(requireContext(), "Pelacakan dihentikan", Toast.LENGTH_SHORT).show()
        } else {
            startLocationUpdates() // Start location tracking
            btnTrackMe?.setImageResource(R.drawable.ic_lokasiku) // Change icon
            Toast.makeText(requireContext(), "Pelacakan dimulai", Toast.LENGTH_SHORT).show()
        }
        isLocationTracking = !isLocationTracking
    }

    // Modified updateUserLocation() method


    private fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    private fun requestLocationPermission() {
        ActivityCompat.requestPermissions(
            requireActivity(),
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            LOCATION_PERMISSION_REQUEST_CODE
        )
    }

    // Efficiently cache and resize map icons on background thread
    private suspend fun resizeMapIcon(iconId: Int, width: Int, height: Int): BitmapDescriptor = withContext(Dispatchers.IO) {
        val imageBitmap = BitmapFactory.decodeResource(resources, iconId)
        val resizedBitmap = Bitmap.createScaledBitmap(imageBitmap, width, height, true)
        return@withContext BitmapDescriptorFactory.fromBitmap(resizedBitmap)
    }


    override fun onDestroyView() {
        super.onDestroyView()
        clearBusListeners()
    }

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001

        // Marker animation helper class
        object MarkerAnimation {
            fun animateMarkerToGB(marker: Marker, finalPosition: LatLng, latLngInterpolator: LatLngInterpolator) {
                val startPosition = marker.position
                val handler = android.os.Handler(Looper.getMainLooper())
                val start = android.os.SystemClock.uptimeMillis()
                val interpolator = android.view.animation.AccelerateDecelerateInterpolator()
                val durationInMs = 1000f

                handler.post(object : Runnable {
                    override fun run() {
                        val elapsed = android.os.SystemClock.uptimeMillis() - start
                        val t = elapsed / durationInMs
                        val ft = interpolator.getInterpolation(t.coerceIn(0f, 1f))

                        marker.position = latLngInterpolator.interpolate(ft, startPosition, finalPosition)

                        // Repeat if animation not finished
                        if (t < 1) {
                            handler.postDelayed(this, 16)
                        }
                    }
                })
            }
        }

        // LatLng interpolator for smooth marker animation
        interface LatLngInterpolator {
            fun interpolate(fraction: Float, a: LatLng, b: LatLng): LatLng

            class Linear : LatLngInterpolator {
                override fun interpolate(fraction: Float, a: LatLng, b: LatLng): LatLng {
                    val lat = (b.latitude - a.latitude) * fraction + a.latitude
                    val lng = (b.longitude - a.longitude) * fraction + a.longitude
                    return LatLng(lat, lng)
                }
            }
        }
    }

    // Data class for bus selection list
    data class BusItem(val busId: String, val busName: String) {
        override fun toString(): String = busName
    }
    private fun setupBusListener(busId: String) {
        val busRef = database.child(busId)
        val listener = busRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                // Handle both old and new data structures
                var latitude = 0.0
                var longitude = 0.0
                var busName = "Unknown"
                var latestTimestamp = 0L

                // Check if data has direct children (old structure)
                if (snapshot.hasChild("latitude") && snapshot.hasChild("longitude")) {
                    // Old structure - direct children
                    latitude = snapshot.child("latitude").getValue(Double::class.java) ?: 0.0
                    longitude = snapshot.child("longitude").getValue(Double::class.java) ?: 0.0
                    busName = snapshot.child("busName").getValue(String::class.java) ?: "Bus $busId"
                } else {
                    // New structure - entries with unique IDs
                    for (entrySnapshot in snapshot.children) {
                        val timestamp = entrySnapshot.child("timestamp").getValue(Long::class.java) ?: 0L

                        // Find the most recent entry
                        if (timestamp > latestTimestamp) {
                            latestTimestamp = timestamp
                            latitude = entrySnapshot.child("latitude").getValue(Double::class.java) ?: 0.0
                            longitude = entrySnapshot.child("longitude").getValue(Double::class.java) ?: 0.0
                            busName = entrySnapshot.child("busName").getValue(String::class.java) ?: "Bus $busId"
                        }
                    }
                }

                // Only update if we have valid coordinates
                if (latitude != 0.0 && longitude != 0.0) {
                    val position = LatLng(latitude, longitude)
                    updateBusMarker(busId, busName, position)
                    Log.d("BusTracking", "Updated bus $busId to position: $position")
                } else {
                    Log.w("BusTracking", "Invalid coordinates for bus $busId: lat=$latitude, lng=$longitude")
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("BusTracking", "Bus listener cancelled for $busId: ${error.message}")
            }
        })

        // Store the listener reference so we can remove it later
        busListeners.add(Pair(busId, listener))
        Log.d("BusTracking", "Setup listener for bus: $busId")
    }

    // Perbaiki updateBusMarker untuk menghindari konflik dengan user tracking
    private fun updateBusMarker(busId: String, busName: String, position: LatLng) {
        val existingMarker = busMarkers[busId]

        try {
            if (existingMarker != null) {
                // Update posisi marker langsung tanpa animasi untuk menghindari konflik
                existingMarker.position = position
                existingMarker.title = busName
                Log.d("BusTracking", "Updated existing marker for bus $busId")
            } else {
                // Buat marker baru jika belum ada
                val marker = createBusMarker(position, busName)
                marker?.let {
                    busMarkers[busId] = it
                    Log.d("BusTracking", "Created new marker for bus $busId")
                }
            }

            // Update selected bus location jika ini bus yang dipilih
            if (busId == selectedBusId) {
                selectedBusLocation = position
                Log.d("BusTracking", "Updated selected bus location for $busId")
            }
        } catch (e: Exception) {
            Log.e("BusTracking", "Error updating bus marker for $busId: ${e.message}", e)
        }
    }

    // Helper function untuk membuat bus marker
    private fun createBusMarker(position: LatLng, busName: String): Marker? {
        // Pastikan icon bus sudah diinisialisasi
        if (!::busIcon.isInitialized) {
            val imageBitmap = BitmapFactory.decodeResource(resources, R.drawable.ic_bus_logo)
            val resizedBitmap = Bitmap.createScaledBitmap(imageBitmap, 150, 60, true)
            busIcon = BitmapDescriptorFactory.fromBitmap(resizedBitmap)
        }

        return map.addMarker(
            MarkerOptions()
                .position(position)
                .title(busName)
                .icon(busIcon)
                .anchor(0.5f, 0.5f)
                .zIndex(1.5f)  // Pastikan bus icons ada di atas marker reguler tapi di bawah user marker
        )
    }

    // Perbaiki setupBusLocationTracking untuk memastikan tracking yang stabil
    private fun setupBusLocationTracking() {
        Log.d("BusTracking", "Setting up bus location tracking...")

        // Hapus listener lama terlebih dahulu
        clearBusListeners()

        // Setup listener untuk mendapatkan daftar bus
        database.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                Log.d("BusTracking", "Found ${snapshot.childrenCount} buses")

                // Setup individual listeners untuk setiap bus
                for (busSnapshot in snapshot.children) {
                    val busId = busSnapshot.key ?: continue
                    setupBusListener(busId)
                }

                Log.d("BusTracking", "Setup complete. Total listeners: ${busListeners.size}")
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("BusTracking", "Failed to load bus list: ${error.message}")
                Toast.makeText(context, "Gagal load data bus", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // Perbaiki startLocationUpdates untuk tidak mengganggu bus tracking
    private fun startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestLocationPermission()
            return
        }

        Log.d("UserTracking", "Starting location updates...")

        // Request update lokasi dengan interval yang wajar
        val locationRequest = LocationRequest.create().apply {
            interval = TimeUnit.SECONDS.toMillis(5)
            fastestInterval = TimeUnit.SECONDS.toMillis(2)
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
            maxWaitTime = TimeUnit.SECONDS.toMillis(10)
        }

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )

        // Get initial location
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            location?.let {
                updateUserLocation(it)
                Log.d("UserTracking", "Got initial location: ${it.latitude}, ${it.longitude}")
            }
        }

        // JANGAN refresh bus tracking di sini - biarkan bus listeners tetap aktif
        Log.d("UserTracking", "Location updates started, bus listeners remain active")
    }

    // Perbaiki updateUserLocation untuk menghindari konflik
    private fun updateUserLocation(location: Location) {
        val userLatLng = LatLng(location.latitude, location.longitude)
        Log.d("UserTracking", "Updating user location to: $userLatLng")

        if (userMarker == null) {
            // Buat marker baru untuk user
            userMarker = map.addMarker(
                MarkerOptions()
                    .position(userLatLng)
                    .title("Lokasi Saya")
                    .icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_find_on))
                    .anchor(0.5f, 0.5f)
                    .zIndex(2f) // User marker paling atas
            )

            // Tambah accuracy circle
            map.addCircle(
                CircleOptions()
                    .center(userLatLng)
                    .radius(location.accuracy.toDouble())
                    .strokeWidth(2f)
                    .strokeColor(Color.parseColor("#4D2196F3"))
                    .fillColor(Color.parseColor("#1A2196F3"))
            )

            // Animate camera ke user location - hanya saat pertama kali
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 16f))
            Log.d("UserTracking", "Created initial user marker and moved camera")
        } else {
            // Update posisi marker user yang ada
            userMarker?.position = userLatLng

            // Hanya gerakkan kamera jika tracking aktif DAN tidak ada bus yang dipilih
            if (isLocationTracking && selectedBusId == null) {
                // Gunakan animateCamera dengan durasi pendek untuk smooth movement
                map.animateCamera(CameraUpdateFactory.newLatLng(userLatLng), 1000, null)
            }
        }
    }

    // Perbaiki onResume untuk memastikan kedua tracking berjalan bersamaan
    override fun onResume() {
        super.onResume()

        Log.d("TrackingFragment", "onResume called")

        // Selalu setup bus tracking dulu
        setupBusLocationTracking()

        // Kemudian restart location tracking jika sedang aktif
        if (isLocationTracking) {
            startLocationUpdates()
            Log.d("TrackingFragment", "Resumed location tracking")
        }

        Log.d("TrackingFragment", "onResume complete - Bus listeners: ${busListeners.size}, Location tracking: $isLocationTracking")
    }

    // Perbaiki onPause untuk hanya menghentikan location updates, bukan bus tracking
    override fun onPause() {
        super.onPause()

        // Hanya stop location updates, biarkan bus tracking tetap aktif
        if (isLocationTracking) {
            stopLocationUpdates()
            Log.d("TrackingFragment", "Paused location tracking, bus tracking remains active")
        }
    }

    // Tambah method untuk manual refresh bus tracking jika diperlukan
    private fun forceRefreshBusTracking() {
        Log.d("BusTracking", "Force refreshing bus tracking...")
        clearBusListeners()

        // Delay singkat sebelum setup ulang untuk memastikan cleanup selesai
        Handler(Looper.getMainLooper()).postDelayed({
            setupBusLocationTracking()
        }, 100)
    }

    // Perbaiki clearBusListeners dengan logging yang lebih baik
    private fun clearBusListeners() {
        Log.d("BusTracking", "Clearing ${busListeners.size} bus listeners")

        for ((busId, listener) in busListeners) {
            database.child(busId).removeEventListener(listener)
            Log.d("BusTracking", "Removed listener for bus: $busId")
        }
        busListeners.clear()

        Log.d("BusTracking", "All bus listeners cleared")
    }
    // Replace the showBusSelectionDialog() method with this new implementation
    private fun showDestinationSelectionDialog() {
        val destinationDialog = AlertDialog.Builder(requireContext())
        val inflater = requireActivity().layoutInflater
        val dialogView = inflater.inflate(R.layout.dialog_bus_selection, null)
        val destinationList = dialogView.findViewById<ListView>(R.id.busListView)

        destinationDialog.setTitle("Pilih Tujuan")
        destinationDialog.setView(dialogView)

        val dialog = destinationDialog.create()

        // Create list of destination names (excluding Terminal Tamanan as it's the starting point)
        val destinationNames = halteStops.drop(1).map { it.first }

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            destinationNames
        )

        destinationList.adapter = adapter

        destinationList.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            // position + 1 because we dropped the first item (Terminal Tamanan)
            val selectedDestinationIndex = position + 1
            val selectedDestination = halteStops[selectedDestinationIndex]

            findNearestBusForDestination(selectedDestination.first, selectedDestinationIndex)
            dialog.dismiss()
        }

        dialog.show()
    }

    // New method to find the nearest bus for selected destination
    private fun findNearestBusForDestination(destinationName: String, destinationIndex: Int) {
        if (destinationIndex <= 0) {
            Toast.makeText(context, "Invalid destination selected", Toast.LENGTH_SHORT).show()
            return
        }

        val loadingIndicator = view?.findViewById<ProgressBar>(R.id.loadingIndicator)
        loadingIndicator?.visibility = View.VISIBLE

        // Get all stops before the destination
        val stopsBeforeDestination = halteStops.take(destinationIndex)

        Toast.makeText(context, "Mencari bus menuju $destinationName...", Toast.LENGTH_SHORT).show()

        // Fetch all buses and find the best one
        database.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val busData = mutableListOf<BusLocationData>()

                // Collect all bus locations
                for (busSnapshot in snapshot.children) {
                    val busId = busSnapshot.key ?: continue

                    var latitude = 0.0
                    var longitude = 0.0
                    var busName = "Unknown"
                    var latestTimestamp = 0L

                    // Handle both old and new data structures
                    if (busSnapshot.hasChild("latitude") && busSnapshot.hasChild("longitude")) {
                        latitude = busSnapshot.child("latitude").getValue(Double::class.java) ?: 0.0
                        longitude = busSnapshot.child("longitude").getValue(Double::class.java) ?: 0.0
                        busName = busSnapshot.child("busName").getValue(String::class.java) ?: "Bus $busId"
                    } else {
                        for (entrySnapshot in busSnapshot.children) {
                            val timestamp = entrySnapshot.child("timestamp").getValue(Long::class.java) ?: 0L
                            if (timestamp > latestTimestamp) {
                                latestTimestamp = timestamp
                                latitude = entrySnapshot.child("latitude").getValue(Double::class.java) ?: 0.0
                                longitude = entrySnapshot.child("longitude").getValue(Double::class.java) ?: 0.0
                                busName = entrySnapshot.child("busName").getValue(String::class.java) ?: "Bus $busId"
                            }
                        }
                    }

                    if (latitude != 0.0 && longitude != 0.0) {
                        busData.add(BusLocationData(busId, busName, LatLng(latitude, longitude)))
                    }
                }

                // Find the best bus for the destination
                findOptimalBusAndRoute(busData, stopsBeforeDestination, destinationName, destinationIndex)
                loadingIndicator?.visibility = View.GONE
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Failed to load bus data", Toast.LENGTH_SHORT).show()
                loadingIndicator?.visibility = View.GONE
            }
        })
    }

    // Method to find optimal bus and create route
    private fun findOptimalBusAndRoute(
        busData: List<BusLocationData>,
        stopsBeforeDestination: List<Pair<String, LatLng>>,
        destinationName: String,
        destinationIndex: Int
    ) {
        var bestBus: BusLocationData? = null
        var bestStopIndex = -1
        var bestBusStopIndex = -1 // Indeks halte terdekat dengan bus terpilih

        // Untuk setiap bus, cari posisi bus dalam urutan halte
        for (bus in busData) {
            val busStopIndex = findBusPositionInRoute(bus.location)

            // Bus harus berada SEBELUM tujuan (destinationIndex)
            if (busStopIndex >= 0 && busStopIndex < destinationIndex) {
                // Pilih bus yang paling dekat dengan tujuan (indeks paling tinggi tapi masih < destinationIndex)
                if (busStopIndex > bestBusStopIndex) {
                    bestBus = bus
                    bestBusStopIndex = busStopIndex
                    // Halte yang direkomendasikan adalah halte terdekat dengan bus
                    bestStopIndex = busStopIndex
                }
            }
        }

        if (bestBus != null && bestStopIndex != -1) {
            val recommendedStop = halteStops[bestStopIndex] // Gunakan halteStops asli dengan indeks yang benar

            // Update selected bus info
            selectedBusId = bestBus.busId
            selectedBusLocation = bestBus.location

            // Hitung jarak untuk display
            val distance = SphericalUtil.computeDistanceBetween(bestBus.location, recommendedStop.second)

            // Show recommendation to user
            showBusRecommendation(bestBus, recommendedStop, destinationName, distance)

            // Automatically create route to recommended stop
            createRouteToRecommendedStop(recommendedStop.second, recommendedStop.first)

        } else {
            Toast.makeText(context, "Tidak ada bus yang tersedia menuju $destinationName saat ini", Toast.LENGTH_LONG).show()
        }
    }

    // Method untuk menemukan posisi bus dalam urutan rute halte
    private fun findBusPositionInRoute(busLocation: LatLng): Int {
        var closestStopIndex = -1
        var shortestDistance = Double.MAX_VALUE

        // Cari halte terdekat dengan bus
        for (i in halteStops.indices) {
            val stop = halteStops[i]
            val distance = SphericalUtil.computeDistanceBetween(busLocation, stop.second)

            if (distance < shortestDistance) {
                shortestDistance = distance
                closestStopIndex = i
            }
        }

        // Hanya return indeks jika bus cukup dekat dengan halte (dalam radius 300m)
        return if (shortestDistance <= 300) {
            closestStopIndex
        } else {
            -1 // Bus tidak berada di dekat halte manapun
        }
    }
    // Method to show bus recommendation dialog
    private fun showBusRecommendation(
        bus: BusLocationData,
        recommendedStop: Pair<String, LatLng>,
        destinationName: String,
        distance: Double
    ) {
        val recommendationDialog = AlertDialog.Builder(requireContext())
            .setTitle("Rekomendasi Bus")
            .setMessage(
                "Bus yang direkomendasikan: ${bus.busName}\n\n" +
                        "Silakan menuju ke halte: ${recommendedStop.first}\n" +
                        "Tujuan Anda: $destinationName\n\n" +
                        "Jarak bus ke halte: ${String.format("%.0f", distance)} meter\n\n" +
                        "Rute ke halte akan ditampilkan di peta."
            )
            .setPositiveButton("OK") { dialog, _ ->
                // Focus camera on selected bus
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(bus.location, 16f))
                dialog.dismiss()
            }
            .setNegativeButton("Pilih Tujuan Lain") { dialog, _ ->
                dialog.dismiss()
                showDestinationSelectionDialog() // Show destination selection again
            }
            .create()

        recommendationDialog.show()
    }

    // Method to create route to recommended stop
    private fun createRouteToRecommendedStop(stopLocation: LatLng, stopName: String) {
        if (userMarker == null) {
            Toast.makeText(context, "Your location is not available. Enable tracking first.", Toast.LENGTH_SHORT).show()
            return
        }

        val loadingIndicator = view?.findViewById<ProgressBar>(R.id.loadingIndicator)
        loadingIndicator?.visibility = View.VISIBLE

        // Clear previous routes and markers
        busRoutePolyline?.remove()
        halteMarkers.forEach { it.remove() }
        halteMarkers.clear()

        val userLoc = userMarker!!.position

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val jsonData = getOSRMDirectionsData(userLoc, stopLocation)
                withContext(Dispatchers.Main) {
                    drawRouteFromOSRMResult(jsonData)

                    // Add marker for recommended stop
                    val stopMarker = map.addMarker(
                        MarkerOptions()
                            .position(stopLocation)
                            .title("Halte: $stopName")
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
                    )
                    stopMarker?.let { halteMarkers.add(it) }

                    loadingIndicator?.visibility = View.GONE
                    Toast.makeText(context, "Rute ke $stopName berhasil dibuat", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Failed to get directions: ${e.message}", Toast.LENGTH_SHORT).show()
                    loadingIndicator?.visibility = View.GONE
                }
            }
        }
    }

    // Data class for bus location data
    data class BusLocationData(
        val busId: String,
        val busName: String,
        val location: LatLng
    )

    // Update the setupUI method to use the new function
    private fun setupUI(view: View) {
        // Update button text
        btnCreateRoute?.text = "Create Route"

        btnToggleRoute?.setOnClickListener {
            toggleBusRoute()
        }

        btnTrackMe?.setOnClickListener {
            toggleLocationTracking()
        }

        // UPDATED: Change the bus info button to use destination selection
        btnBusInfo?.text = "Pilih Tujuan" // Update button text
        btnBusInfo?.setOnClickListener {
            showDestinationSelectionDialog() // Use new method instead of showBusSelectionDialog()
        }

        btnCreateRoute?.setOnClickListener {
            createRouteToSelectedBus()
        }

        btnEstimasi?.setOnClickListener {
            Log.d("EstimasiFitur", "Estimasi button clicked, navigating to EstimasiActivity")
            navigateToEstimasiActivity()
        }
    }

}