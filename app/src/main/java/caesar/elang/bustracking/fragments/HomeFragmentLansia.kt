package caesar.elang.bustracking.fragments
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import caesar.elang.bustracking.BusTrackingService
import caesar.elang.bustracking.MainActivity
import caesar.elang.bustracking.PortraitCaptureActivity
import caesar.elang.bustracking.R
import caesar.elang.bustracking.adapters.HistoryAdapterLansia
import caesar.elang.bustracking.models.HistoryItem
import com.google.android.gms.location.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.zxing.integration.android.IntentIntegrator
import java.text.SimpleDateFormat
import java.util.*


    class HomeFragmentLansia : Fragment() {
        private lateinit var database: DatabaseReference
        private lateinit var historyRecyclerView: RecyclerView
        private lateinit var historyAdapter: HistoryAdapterLansia
        private var historyList: MutableList<HistoryItem> = mutableListOf()
        private lateinit var auth: FirebaseAuth
        private lateinit var tvUserPoints: TextView
        private lateinit var btnScanBarcode: Button
        private lateinit var fusedLocationClient: FusedLocationProviderClient
        private lateinit var locationRequest: LocationRequest
        private lateinit var locationCallback: LocationCallback

        private var busTrackingService: BusTrackingService? = null
        private var serviceBound = false

        // Bus tracking connection
        private val serviceConnection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service as BusTrackingService.LocalBinder
                busTrackingService = binder.getService()
                serviceBound = true
                updateUIBasedOnTrackingState()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                busTrackingService = null
                serviceBound = false
            }
        }

        override fun onCreateView(
            inflater: LayoutInflater, container: ViewGroup?,
            savedInstanceState: Bundle?
        ): View? {
            // Inflate layout untuk HomeFragment
            val view = inflater.inflate(R.layout.activity_home_fragment_lansia, container, false)

            // Inisialisasi Firebase Auth dan Database
            auth = FirebaseAuth.getInstance()
            database = FirebaseDatabase.getInstance().reference

            // Inisialisasi location services
            fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
            createLocationRequest()
            createLocationCallback()

            // Initialize notification channel for foreground service
            createNotificationChannel()

            // Inisialisasi TextView dan Button
            tvUserPoints = view.findViewById(R.id.tvUserPoints)
            btnScanBarcode = view.findViewById(R.id.btnScanBarcode)

            // Setup tombol scan barcode
            btnScanBarcode.setOnClickListener {
                // Check if service is running
                if (busTrackingService != null && busTrackingService!!.isTracking()) {
                    Toast.makeText(
                        context,
                        "Anda sedang berada dalam perjalanan. Tunggu sampai perjalanan selesai.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    // Periksa izin kamera terlebih dahulu
                    checkCameraPermission()
                }
            }

            // Mendapatkan UID pengguna yang sedang login
            val currentUser = auth.currentUser
            if (currentUser != null) {
                val uid = currentUser.uid
                fetchUserPoints(uid)
            }
            historyRecyclerView = view.findViewById(R.id.rvHistory)
            historyRecyclerView.layoutManager = LinearLayoutManager(context)
            historyAdapter = HistoryAdapterLansia(historyList)
            historyRecyclerView.adapter = historyAdapter

            fetchHistory()

            return view
        }
        private fun fetchHistory() {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                val uid = currentUser.uid
                // Change this line to point to the root "riwayat" node
                val historyRef = database.child("riwayat")

                historyRef.addValueEventListener(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        historyList.clear()
                        // Loop through each date node
                        for (dateSnapshot in snapshot.children) {
                            // Loop through entries for each date
                            for (entrySnapshot in dateSnapshot.children) {
                                // Check if this entry belongs to the current user
                                val userId = entrySnapshot.child("userId").getValue(String::class.java)
                                if (userId == uid) {
                                    // Create a history item from the data
                                    val busId = entrySnapshot.child("busId").getValue(String::class.java) ?: ""
                                    val busName = entrySnapshot.child("busName").getValue(String::class.java) ?: ""
                                    val timestamp = entrySnapshot.child("timestamp").getValue(String::class.java) ?: ""
                                    val email = entrySnapshot.child("email").getValue(String::class.java) ?: ""
                                    val name = entrySnapshot.child("name").getValue(String::class.java) ?: ""

                                    val historyItem = HistoryItem(busId, busName, timestamp, uid, email, name)
                                    historyList.add(historyItem)
                                }
                            }
                        }
                        // Sort by timestamp (newest first)
                        historyList.sortByDescending { it.timestamp }
                        historyAdapter.updateList(historyList)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Toast.makeText(context, "Gagal mengambil data riwayat", Toast.LENGTH_SHORT).show()
                    }
                })
            }
        }

        override fun onStart() {
            super.onStart()
            // Bind to the tracking service
            Intent(activity, BusTrackingService::class.java).also { intent ->
                activity?.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
            }
        }

        override fun onResume() {
            super.onResume()
            updateUIBasedOnTrackingState()
        }

        override fun onStop() {
            super.onStop()
            if (serviceBound) {
                activity?.unbindService(serviceConnection)
                serviceBound = false
            }
        }

        private fun updateUIBasedOnTrackingState() {
            if (busTrackingService != null && busTrackingService!!.isTracking()) {
                btnScanBarcode.isEnabled = false
            } else {
                btnScanBarcode.isEnabled = true
            }
        }

        private fun createNotificationChannel() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val name = "Bus Tracking"
                val descriptionText = "Tracking bus untuk mendapatkan poin"
                val importance = NotificationManager.IMPORTANCE_DEFAULT
                val channel = NotificationChannel("bus_tracking_channel", name, importance).apply {
                    description = descriptionText
                }
                val notificationManager = requireActivity().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.createNotificationChannel(channel)
            }
        }

        private fun createLocationRequest() {
            locationRequest = LocationRequest.create().apply {
                interval = 10000 // Update interval in milliseconds
                fastestInterval = 5000
                priority = LocationRequest.PRIORITY_HIGH_ACCURACY
            }
        }

        private fun createLocationCallback() {
            locationCallback = object : LocationCallback() {
                override fun onLocationResult(locationResult: LocationResult) {
                    for (location in locationResult.locations) {
                        // We'll use this for the initial proximity check
                    }
                }
            }
        }

        // Launcher untuk permintaan izin lokasi
        private val requestLocationPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                startBarcodeScanner()
            } else {
                Toast.makeText(
                    context,
                    "Izin lokasi diperlukan untuk memverifikasi posisi bus",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // Launcher untuk permintaan izin kamera
        private val requestPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                // Check location permission before starting scan
                checkLocationPermission()
            } else {
                Toast.makeText(
                    context,
                    "Izin kamera diperlukan untuk memindai barcode",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        private fun checkCameraPermission() {
            when {
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED -> {
                    // Izin sudah diberikan, check location permission
                    checkLocationPermission()
                }
                else -> {
                    // Minta izin kamera
                    requestPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        }

        private fun checkLocationPermission() {
            when {
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED -> {
                    // Location permission granted, start scanning
                    startBarcodeScanner()
                }
                else -> {
                    // Request location permission
                    requestLocationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            }
        }

        private fun startBarcodeScanner() {
            val integrator = IntentIntegrator.forSupportFragment(this)
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
            integrator.setPrompt("Scan barcode bus")
            integrator.setCameraId(0)  // Kamera belakang
            integrator.setBeepEnabled(true)
            integrator.setBarcodeImageEnabled(false)
            // Menambahkan orientasi portrait untuk kamera
            integrator.setOrientationLocked(true)
            integrator.setCaptureActivity(PortraitCaptureActivity::class.java)
            integrator.initiateScan()
        }

        override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
            val result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data)
            if (result != null) {
                if (result.contents == null) {
                    Toast.makeText(context, "Pemindaian dibatalkan", Toast.LENGTH_SHORT).show()
                } else {
                    // Handle hasil scan
                    handleScanResult(result.contents)
                }
            } else {
                super.onActivityResult(requestCode, resultCode, data)
            }
        }

        private fun handleScanResult(scanContent: String) {
            if (scanContent.startsWith("https://bus-tracking-c9636-default-rtdb.firebaseio.com/buses/")) {
                val busId = scanContent.substringAfterLast("/")

                val currentUser = auth.currentUser
                if (currentUser != null) {
                    val uid = currentUser.uid
                    val email = currentUser.email ?: ""

                    // 1. Ambil data bus dari node buses
                    val busRef = database.child("buses").child(busId)
                    busRef.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            if (snapshot.exists()) {
                                val busName = snapshot.child("busName").getValue(String::class.java) ?: busId
                                val latitude = snapshot.child("latitude").getValue(Double::class.java)
                                val longitude = snapshot.child("longitude").getValue(Double::class.java)

                                if (latitude != null && longitude != null) {
                                    // 2. Ambil nama pengguna dari node penumpang
                                    val userRef = database.child("penumpang").child(uid)
                                    userRef.addListenerForSingleValueEvent(object :
                                        ValueEventListener {
                                        override fun onDataChange(userSnapshot: DataSnapshot) {
                                            // Ambil nama pengguna dari database
                                            val userName = userSnapshot.child("name").getValue(String::class.java) ?: "User"

                                            // Lanjutkan proses dengan data lengkap
                                            checkUserProximityToBus(uid, email, userName, busId, busName, latitude, longitude)
                                        }

                                        override fun onCancelled(error: DatabaseError) {
                                            // Fallback jika gagal mengambil nama
                                            Toast.makeText(context, "Gagal mengambil data pengguna", Toast.LENGTH_SHORT).show()
                                            checkUserProximityToBus(uid, email, "User", busId, busName, latitude, longitude)
                                        }
                                    })
                                } else {
                                    Toast.makeText(context, "Data lokasi bus tidak ditemukan", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "Bus tidak ditemukan di database", Toast.LENGTH_SHORT).show()
                            }
                        }

                        override fun onCancelled(error: DatabaseError) {
                            Toast.makeText(context, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                        }
                    })
                } else {
                    Toast.makeText(context, "Anda harus login terlebih dahulu", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Barcode tidak valid. Format harus URL bus tracking", Toast.LENGTH_SHORT).show()
            }
        }

        private fun checkUserProximityToBus(
            uid: String,
            email: String,
            displayName: String,
            busId: String,
            busName: String,
            busLatitude: Double,
            busLongitude: Double
        ) {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED) {
                return
            }

            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    val busLocation = Location("bus").apply {
                        latitude = busLatitude
                        longitude = busLongitude
                    }

                    val distanceToBus = location.distanceTo(busLocation)

                    // Set proximity threshold (e.g., 100 meters)
                    val proximityThreshold = 100f

                    if (distanceToBus <= proximityThreshold) {
                        // User is near the bus, process the scan
                        processBusScan(uid, email, displayName, busId, busName, busLatitude, busLongitude)
                    } else {
                        // User is not near the bus
                        Toast.makeText(
                            context,
                            "Anda tidak berada di dekat bus $busName. Jarak Anda dengan bus: ${distanceToBus.toInt()} meter",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    // Location not available, request a fresh location
                    requestFreshLocation(uid, email, displayName, busId, busName, busLatitude, busLongitude)
                }
            }
        }

        private fun requestFreshLocation(
            uid: String,
            email: String,
            displayName: String,
            busId: String,
            busName: String,
            busLatitude: Double,
            busLongitude: Double
        ) {
            // Create one-time location request
            val locationRequest = LocationRequest.create().apply {
                priority = LocationRequest.PRIORITY_HIGH_ACCURACY
                numUpdates = 1
            }

            val locationCallback = object : LocationCallback() {
                override fun onLocationResult(locationResult: LocationResult) {
                    val location = locationResult.lastLocation

                    if (location != null) {
                        val busLocation = Location("bus").apply {
                            latitude = busLatitude
                            longitude = busLongitude
                        }

                        val distanceToBus = location.distanceTo(busLocation)

                        // Set proximity threshold (e.g., 100 meters)
                        val proximityThreshold = 100f

                        if (distanceToBus <= proximityThreshold) {
                            // User is near the bus, process the scan
                            processBusScan(uid, email, displayName, busId, busName, busLatitude, busLongitude)
                        } else {
                            // User is not near the bus
                            Toast.makeText(
                                context,
                                "Anda tidak berada di dekat bus $busName. Jarak Anda dengan bus: ${distanceToBus.toInt()} meter",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            context,
                            "Tidak dapat menentukan lokasi Anda. Pastikan GPS Anda aktif.",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    // Remove the callback after processing
                    fusedLocationClient.removeLocationUpdates(this)
                }
            }

            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED) {
                fusedLocationClient.requestLocationUpdates(
                    locationRequest,
                    locationCallback,
                    Looper.getMainLooper()
                )
            }
        }

        private fun processBusScan(
            uid: String,
            email: String,
            displayName: String,
            busId: String,
            busName: String,
            busLatitude: Double,
            busLongitude: Double
        ) {
            // Mendapatkan tanggal hari ini untuk node
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val dateTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val today = dateFormat.format(Date())
            val currentTime = dateTimeFormat.format(Date()) // Format datetime yang mudah dibaca

            // Referensi ke node hari ini
            val todayRef = database.child("riwayat").child(today)

            // Buat entry baru di node hari ini
            val entryKey = todayRef.push().key ?: return
            val entry = HashMap<String, Any>()
            entry["userId"] = uid
            entry["email"] = email
            entry["name"] = displayName
            entry["busId"] = busId
            entry["busName"] = busName
            entry["timestamp"] = currentTime // Menyimpan dalam format "yyyy-MM-dd HH:mm:ss"

            // Simpan entry ke node hari ini
            todayRef.child(entryKey).setValue(entry)

            // Tambahkan poin ke pengguna
            addPointsToUser(uid, 100)

            Toast.makeText(
                context,
                "Berhasil scan bus $busName. +100 poin! Anda akan mendapatkan +10 poin setiap 60 detik selama berada di dekat bus.",
                Toast.LENGTH_LONG
            ).show()

            // Start the background service for tracking
            startBusTrackingService(uid, busId, busName, busLatitude, busLongitude)
        }


        private fun startBusTrackingService(
            uid: String,
            busId: String,
            busName: String,
            busLatitude: Double,
            busLongitude: Double
        ) {
            val serviceIntent = Intent(requireContext(), BusTrackingService::class.java).apply {
                putExtra("uid", uid)
                putExtra("busId", busId)
                putExtra("busName", busName)
                putExtra("busLatitude", busLatitude)
                putExtra("busLongitude", busLongitude)
            }

            // Start foreground service to handle tracking even when app is closed
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                requireContext().startForegroundService(serviceIntent)
            } else {
                requireContext().startService(serviceIntent)
            }

            // Update UI
            updateUIBasedOnTrackingState()
        }

        private fun addPointsToUser(uid: String, pointsToAdd: Int) {
            val userPointsRef = database.child("penumpang").child(uid).child("poin")

            userPointsRef.runTransaction(object : Transaction.Handler {
                override fun doTransaction(mutableData: MutableData): Transaction.Result {
                    val currentPoints = mutableData.getValue(Int::class.java) ?: 0
                    mutableData.value = currentPoints + pointsToAdd
                    return Transaction.success(mutableData)
                }

                override fun onComplete(
                    error: DatabaseError?,
                    committed: Boolean,
                    currentData: DataSnapshot?
                ) {
                    if (error != null) {
                        Toast.makeText(
                            context,
                            "Gagal menambahkan poin: ${error.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else if (committed) {
                        // Poin berhasil ditambahkan, update UI
                        fetchUserPoints(uid)
                    }
                }
            })
        }

        private fun fetchUserPoints(uid: String) {
            // Referensi ke node penumpang/{uid}/poin
            val userPointsRef = database.child("penumpang").child(uid).child("poin")

            userPointsRef.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val points = snapshot.getValue(Int::class.java) ?: 0
                        // Menampilkan poin di TextView
                        tvUserPoints.text = "Poin Kamu: $points"
                    } else {
                        tvUserPoints.text = "Poin Kamu: 0"
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    // Tangani error
                    tvUserPoints.text = "Failed to load points"
                }
            })
        }
    }