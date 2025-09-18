package caesar.elang.bustracking

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.firebase.database.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.DecimalFormat
import kotlin.math.*

class EstimasiActivityLansia : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var map: GoogleMap
    private lateinit var btnEstimate: Button
    private lateinit var textViewEta: TextView
    private lateinit var textViewDistance: TextView
    private lateinit var spinnerBus: Spinner

    private var selectedDest: LatLng? = null
    private var selectedBusKey: String? = null
    private val busList = mutableListOf<String>()
    private val busMap = mutableMapOf<String, LatLng>()
    private val busNameMap = mutableMapOf<String, String>() // To store bus names
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var dbRef: DatabaseReference
    private var polyline: Polyline? = null
    private val routeTolerance = 25.0 // Tolerance in meters
    private val halteTolerance = 50.0

    private lateinit var spinnerTerminal: Spinner
    // Predefined bus route points
    private val busRoutePath = listOf(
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
    private val updateTask = object : Runnable {
        override fun run() {
            if (selectedBusKey != null) {
                updateEta()
            }
            handler.postDelayed(this, 5000) // update setiap 5 detik
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_estimasi_lansia)
        spinnerTerminal = findViewById(R.id.spinnerTerminal)
        spinnerTerminal = findViewById(R.id.spinnerTerminal)
        btnEstimate = findViewById(R.id.btnEstimate)
        textViewEta = findViewById(R.id.textViewDuration)
        textViewDistance = findViewById(R.id.textViewDistance)
        spinnerBus = findViewById(R.id.spinnerBus)

        val mapFragment = supportFragmentManager.findFragmentById(R.id.mapFragment) as SupportMapFragment
        mapFragment.getMapAsync(this)
        val terminalNames = halteStops.map { it.first }

        val terminalAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            terminalNames
        )
        terminalAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerTerminal.adapter = terminalAdapter
        spinnerTerminal.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                // Set selectedDest sesuai pilihan
                selectedDest = halteStops[position].second
                // Bersihkan marker/ETA sebelumnya
                map.clear()
                drawBusRoutePath()
                drawHalteMarkers()
                textViewEta.text = ""
                textViewDistance.text = ""
                btnEstimate.isEnabled = (selectedBusKey != null && selectedDest != null)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedDest = null
                btnEstimate.isEnabled = false
            }
        }

        dbRef = FirebaseDatabase.getInstance().getReference("buses")
        fetchBusList()

        btnEstimate.setOnClickListener {
            if (selectedDest != null && selectedBusKey != null) {
                handler.post(updateTask)
            } else {
                Toast.makeText(this, "Pilih bus dan lokasi tujuan terlebih dahulu", Toast.LENGTH_SHORT).show()
            }
        }

        spinnerBus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedBusKey = busList[position]
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedBusKey = null
            }
        }
    }

    private fun fetchBusList() {
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                busList.clear()
                busMap.clear()
                busNameMap.clear()

                for (busNode in snapshot.children) {
                    val busId = busNode.key ?: continue

                    // Baca langsung field di busNode
                    val latestTimestamp = busNode.child("timestamp")
                        .getValue(Long::class.java) ?: 0L
                    val latestLat = busNode.child("latitude")
                        .getValue(Double::class.java) ?: continue
                    val latestLng = busNode.child("longitude")
                        .getValue(Double::class.java) ?: continue
                    val busName = busNode.child("busName")
                        .getValue(String::class.java) ?: "Bus $busId"

                    if (latestTimestamp > 0) {
                        busList.add(busId)
                        busMap[busId] = LatLng(latestLat, latestLng)
                        busNameMap[busId] = busName

                        Log.d("EstimasiActivity",
                            "Added bus $busId at $latestLat,$latestLng @ $latestTimestamp")
                    }
                }

                // Adapter untuk spinner
                val displayNames = busList.map { id ->
                    busNameMap[id] ?: "Bus $id"
                }
                val adapter = ArrayAdapter(
                    this@EstimasiActivityLansia,
                    android.R.layout.simple_spinner_item,
                    displayNames
                )
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerBus.adapter = adapter
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@EstimasiActivityLansia,
                    "Gagal mengambil data bus",
                    Toast.LENGTH_SHORT).show()
                Log.e("EstimasiActivity",
                    "Database error: ${error.message}")
            }
        })
    }

    private fun updateEta() {
        val dest = selectedDest ?: return
        val busKey = selectedBusKey ?: return
        val busLatLng = busMap[busKey] ?: return

        // Calculate the relevant bus route that includes the destination point
        val routeToDestination = calculateBusRouteThroughDestination(busLatLng, dest) ?: return

        // Calculate total distance along route
        var totalDistanceMeters = 0.0
        for (i in 0 until routeToDestination.size - 1) {
            totalDistanceMeters += calculateDistance(
                routeToDestination[i].latitude,
                routeToDestination[i].longitude,
                routeToDestination[i + 1].latitude,
                routeToDestination[i + 1].longitude
            )
        }

        // Konversi ke kilometer dengan format 1 desimal
        val distanceKm = totalDistanceMeters / 1000.0
        val df = DecimalFormat("#.#")
        val formattedDistance = df.format(distanceKm)

        // Update TextView jarak
        textViewDistance.text = "$formattedDistance km"

        // Hitung estimasi waktu (based on full route)
        val speed = 40_000.0 / 3600.0 // m/s (40 km/h)
        val timeSec = totalDistanceMeters / speed
        val etaMinutes = (timeSec / 60).roundToInt()
        val hours = etaMinutes / 60
        val minutes = etaMinutes % 60
        val displayEta = if (hours > 0) "$hours jam $minutes menit" else "$minutes menit"

        textViewEta.text = "Estimasi tiba: $displayEta"
        map.clear()
        polyline = null

        // Set destination marker with default icon
        map.addMarker(
            MarkerOptions().position(dest).title("Tujuan")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
        )

        // Add markers for all buses with custom icon
        busMap.forEach { (key, latLng) ->
            // Create a scaled bitmap for the bus icon
            val originalBitmap = BitmapFactory.decodeResource(resources, R.drawable.ic_bus_logo)
            val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, 180, 80, false)
            val scaledIcon = BitmapDescriptorFactory.fromBitmap(scaledBitmap)

            val markerOptions = MarkerOptions()
                .position(latLng)
                .title(if (key == busKey) "Bus yang Dipilih: ${busNameMap[key] ?: key}" else "Lokasi Bus ${busNameMap[key] ?: key}")
                .icon(scaledIcon)

            // Highlight the selected bus with a different color or size if needed
            if (key == busKey) {
                // You could use a different color or size for the selected bus
                // For now, we're just using the same icon but with a different title
            }

            map.addMarker(markerOptions)
        }

        // Draw the route from bus location to destination following predefined route
        drawRoute(routeToDestination)

        // Ensure both the bus and destination are visible
        val builder = LatLngBounds.Builder()
        routeToDestination.forEach { builder.include(it) }
        val bounds = builder.build()
        val padding = 150 // Offset from edges of the map in pixels
        val cameraUpdate = CameraUpdateFactory.newLatLngBounds(bounds, padding)
        map.animateCamera(cameraUpdate)
    }

    // Function to calculate the full bus route between current bus position and destination
    private fun calculateBusRouteThroughDestination(busLocation: LatLng, destination: LatLng): List<LatLng>? {
        // Find the nearest route segment to current bus location
        val (busSegmentIndex, busProjection) = findNearestPointOnRoute(busLocation)
        if (busSegmentIndex == -1) return null

        // Find the nearest route segment to destination
        val (destSegmentIndex, destProjection) = findNearestPointOnRoute(destination)
        if (destSegmentIndex == -1) return null

        // Create a list to hold the complete route
        val completeRoute = mutableListOf<LatLng>()

        // Add the bus location as starting point
        completeRoute.add(busLocation)

        // If destination comes before bus in the route, we need to go around the circuit
        if (destSegmentIndex < busSegmentIndex) {
            // Add all route points from bus to end of route
            for (i in busSegmentIndex + 1 until busRoutePath.size) {
                completeRoute.add(busRoutePath[i])
            }
            // Add points from beginning to destination
            for (i in 0..destSegmentIndex) {
                completeRoute.add(busRoutePath[i])
            }
            // Add the destination projection point
            completeRoute.add(destProjection)
        } else {
            // Add points between bus location and destination
            for (i in busSegmentIndex + 1..destSegmentIndex) {
                completeRoute.add(busRoutePath[i])
            }
            // Add the destination projection point
            completeRoute.add(destProjection)
        }

        return completeRoute
    }

    // Find the nearest point on the route to a given location
    private fun findNearestPointOnRoute(location: LatLng): Pair<Int, LatLng> {
        var minDistance = Double.MAX_VALUE
        var nearestSegmentIndex = -1
        var nearestPoint = location

        for (i in 0 until busRoutePath.size - 1) {
            val point1 = busRoutePath[i]
            val point2 = busRoutePath[i + 1]

            val projectedPoint = projectPointOnSegment(location, point1, point2)
            val distance = calculateDistance(
                location.latitude, location.longitude,
                projectedPoint.latitude, projectedPoint.longitude
            )

            if (distance < minDistance) {
                minDistance = distance
                nearestSegmentIndex = i
                nearestPoint = projectedPoint
            }
        }

        // Also check the segment connecting the last and first points (loop closure)
        val point1 = busRoutePath.last()
        val point2 = busRoutePath.first()

        val projectedPoint = projectPointOnSegment(location, point1, point2)
        val distance = calculateDistance(
            location.latitude, location.longitude,
            projectedPoint.latitude, projectedPoint.longitude
        )

        if (distance < minDistance) {
            minDistance = distance
            nearestSegmentIndex = busRoutePath.size - 1
            nearestPoint = projectedPoint
        }

        // If the nearest point is too far from the route, return invalid
        if (minDistance > routeTolerance) {
            return Pair(-1, location)
        }

        return Pair(nearestSegmentIndex, nearestPoint)
    }
    private fun drawHalteMarkers() {
        halteStops.forEach { (name, pos) ->
            map.addMarker(
                MarkerOptions()
                    .position(pos)
                    .title(name)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE))
            )
        }
    }

    // Project a point onto a line segment
    private fun projectPointOnSegment(point: LatLng, segmentStart: LatLng, segmentEnd: LatLng): LatLng {
        val x = point.longitude
        val y = point.latitude
        val x1 = segmentStart.longitude
        val y1 = segmentStart.latitude
        val x2 = segmentEnd.longitude
        val y2 = segmentEnd.latitude

        val dx = x2 - x1
        val dy = y2 - y1
        val d2 = dx * dx + dy * dy

        // If segment is just a point, return segmentStart
        if (d2 == 0.0) return segmentStart

        // Calculate projection ratio (t)
        val t = ((x - x1) * dx + (y - y1) * dy) / d2

        // Clamp t to [0,1] to ensure projection falls on segment
        val clampedT = t.coerceIn(0.0, 1.0)

        // Calculate projected point
        val projectedX = x1 + clampedT * dx
        val projectedY = y1 + clampedT * dy

        return LatLng(projectedY, projectedX)
    }

    // Fungsi untuk menghitung jarak antar koordinat (Haversine formula)
    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6371e3 // meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c // jarak dalam meter
    }

    private fun drawRoute(points: List<LatLng>) {
        if (points.size < 2) return

        val polylineOptions = PolylineOptions()
            .addAll(points)
            .color(Color.BLUE)
            .width(8f)

        polyline?.remove()
        polyline = map.addPolyline(polylineOptions)
    }

    // Draw the bus route path (for visualization)
    private fun drawBusRoutePath() {
        val routePolylineOptions = PolylineOptions()
            .addAll(busRoutePath)
            .color(Color.GRAY)
            .width(5f)
            .geodesic(true)

        map.addPolyline(routePolylineOptions)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap

        // Display the predefined bus route
        drawBusRoutePath()
        drawHalteMarkers()

        map.setOnMapClickListener { latLng ->
            // Cari halte terdekat beserta jaraknya
            val (nearestName, nearestPos, nearestDist) = halteStops
                .map { it.first to it.second }
                .map { (name, pos) ->
                    Triple(name, pos, calculateDistance(
                        latLng.latitude, latLng.longitude,
                        pos.latitude, pos.longitude
                    ))
                }
                .minByOrNull { it.third }!!

            if (nearestDist <= halteTolerance) {
                // Pin di halte terdekat
                map.clear()
                drawBusRoutePath()  // redraw rute bus bila ingin terlihat
                map.addMarker(
                    MarkerOptions()
                        .position(nearestPos)
                        .title("Halte: $nearestName")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
                )
                selectedDest = nearestPos
                textViewEta.text = ""      // reset
                textViewDistance.text = "" // reset
                btnEstimate.isEnabled = true
                Toast.makeText(
                    this,
                    "Halte terpilih: $nearestName",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                // Di luar jangkauan halte
                AlertDialog.Builder(this)
                    .setTitle("Lokasi Di Luar Halte")
                    .setMessage("Anda hanya bisa turun di halte. Silakan pilih lokasi di dekat halte (≤ ${halteTolerance.toInt()} m).")
                    .setPositiveButton("OK") { d, _ -> d.dismiss() }
                    .show()
            }
        }

        val defaultPos = LatLng(-7.8150, 112.0130) // Center of the route area
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultPos, 14f))
    }

    override fun onDestroy() {
        handler.removeCallbacks(updateTask)
        super.onDestroy()
    }
}