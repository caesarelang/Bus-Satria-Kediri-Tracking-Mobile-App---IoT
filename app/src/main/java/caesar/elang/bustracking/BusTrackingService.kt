package caesar.elang.bustracking

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import caesar.elang.bustracking.MainActivity
import caesar.elang.bustracking.R
import com.google.android.gms.location.*
import com.google.firebase.database.*
import org.json.JSONException
import org.json.JSONObject

class BusTrackingService : Service() {
    private val TAG = "BusTrackingService"
    private val binder = LocalBinder()

    // Tracking state
    private var isTracking = false
    private var uid: String? = null
    private var busId: String? = null
    private var busName: String? = null
    private var lastBusLocation: Location? = null

    // Firebase
    private lateinit var database: DatabaseReference

    // Location
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationRequest: LocationRequest
    private lateinit var locationCallback: LocationCallback

    // Points handler
    private val handler = Handler(Looper.getMainLooper())
    private val pointsRunnable = object : Runnable {
        override fun run() {
            if (isTracking && uid != null) {
                addPointsToUser(uid!!, 10)
                // Schedule next points addition in 60 seconds
                handler.postDelayed(this, 60000)
            }
        }
    }

    // Bus location listener
    private var busValueEventListener: ValueEventListener? = null

    inner class LocalBinder : Binder() {
        fun getService(): BusTrackingService = this@BusTrackingService
    }

    override fun onCreate() {
        super.onCreate()

        // Initialize Firebase
        database = FirebaseDatabase.getInstance().reference

        // Initialize location services
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        createLocationRequest()
        createLocationCallback()
    }


    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent != null) {
            uid = intent.getStringExtra("uid")
            busId = intent.getStringExtra("busId")
            busName = intent.getStringExtra("busName")

            // Ambil JSON string dari extra
            val busDataJson = intent.getStringExtra("busData")
            val (busLatitude, busLongitude) = if (busDataJson != null) {
                // Parse JSON { "latitude": ..., "longitude": ..., ... }
                try {
                    val obj = JSONObject(busDataJson)
                    obj.optDouble("latitude", 0.0) to obj.optDouble("longitude", 0.0)
                } catch (e: JSONException) {
                    Log.e(TAG, "JSON parse error: ${e.message}")
                    0.0 to 0.0
                }
            } else {
                // Fallback membaca dari extra terpisah
                intent.getDoubleExtra("busLatitude", 0.0) to
                        intent.getDoubleExtra("busLongitude", 0.0)
            }

            if (uid != null && busId != null) {
                // Create last known bus location
                lastBusLocation = Location("firebase").apply {
                    latitude = busLatitude
                    longitude = busLongitude
                }

                // Start foreground service dengan notification sebelum tracking
                try {
                    startForeground(NOTIFICATION_ID, createNotification())
                    // Start tracking setelah startForeground
                    startTracking()
                    return START_STICKY
                } catch (e: Exception) {
                    Log.e(TAG, "Error starting foreground service: ${e.message}")
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent): IBinder {
        return binder
    }

    override fun onDestroy() {
        super.onDestroy()
        stopTracking()
    }

    private fun createNotification(): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent, flags
        )

        return NotificationCompat.Builder(this, "bus_tracking_channel")
            .setContentTitle("Bus Tracking Aktif")
            .setContentText("Sedang mendapatkan poin dari bus $busName")
            .setSmallIcon(R.drawable.satria)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification(message: String) {
        val notification = NotificationCompat.Builder(this, "bus_tracking_channel")
            .setContentTitle("Bus Tracking Aktif")
            .setContentText(message)
            .setSmallIcon(R.drawable.satria)
            .build()

        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    fun isTracking(): Boolean = isTracking

    private fun startTracking() {
        isTracking = true

        // Start location updates
        startLocationUpdates()

        // Listen for bus location updates
        listenForBusUpdates()

        // Start the points incrementing process
        handler.postDelayed(pointsRunnable, 60000) // First +10 points after 60 seconds

        Log.d(TAG, "Tracking started for bus $busId")
    }

    private fun stopTracking() {
        isTracking = false

        // Stop location updates
        stopLocationUpdates()

        // Stop listening for bus updates
        stopBusUpdates()

        // Remove callbacks to stop adding points
        handler.removeCallbacks(pointsRunnable)

        // Reset tracking variables
        uid = null
        busId = null
        busName = null
        lastBusLocation = null

        // Stop service
        stopForeground(true)
        stopSelf()

        Log.d(TAG, "Tracking stopped")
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
                    // Check if we're tracking a bus and have last bus location
                    if (isTracking && lastBusLocation != null) {
                        val userLocation = location
                        val distanceToBus = userLocation.distanceTo(lastBusLocation!!)

                        // Set proximity threshold (e.g., 100 meters)
                        val proximityThreshold = 100f

                        if (distanceToBus > proximityThreshold) {
                            // User has moved away from the bus
                            updateNotification("Anda telah meninggalkan area bus. Pemberian poin dihentikan.")
                            stopTracking()
                        }
                    }
                }
            }
        }
    }

    private fun startLocationUpdates() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        }
    }

    private fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    private fun listenForBusUpdates() {
        if (busId != null) {
            val busRef = database.child("buses").child(busId!!)

            busValueEventListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists() && isTracking) {
                        val latitude = snapshot.child("latitude").getValue(Double::class.java)
                        val longitude = snapshot.child("longitude").getValue(Double::class.java)

                        if (latitude != null && longitude != null) {
                            // Update bus location
                            lastBusLocation = Location("firebase").apply {
                                this.latitude = latitude
                                this.longitude = longitude
                            }
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e(TAG, "Error getting bus updates: ${error.message}")
                }
            }

            busRef.addValueEventListener(busValueEventListener!!)
        }
    }

    private fun stopBusUpdates() {
        if (busId != null && busValueEventListener != null) {
            database.child("buses").child(busId!!).removeEventListener(busValueEventListener!!)
            busValueEventListener = null
        }
    }

    private fun addPointsToUser(uid: String, pointsToAdd: Int) {
        val userPointsRef = database.child("penumpang").child(uid).child("poin")

        try {
            userPointsRef.runTransaction(object : Transaction.Handler {
                override fun doTransaction(mutableData: MutableData): Transaction.Result {
                    try {
                        val currentPoints = mutableData.getValue(Int::class.java) ?: 0
                        mutableData.value = currentPoints + pointsToAdd
                        return Transaction.success(mutableData)
                    } catch (e: Exception) {
                        Log.e(TAG, "Transaction error: ${e.message}")
                        return Transaction.abort()
                    }
                }

                override fun onComplete(
                    error: DatabaseError?,
                    committed: Boolean,
                    currentData: DataSnapshot?
                ) {
                    if (error != null) {
                        Log.e(TAG, "Failed to add points: ${error.message}")
                    } else if (committed) {
                        // Points successfully added
                        val points = currentData?.getValue(Int::class.java) ?: 0
                        updateNotification("+10 poin ditambahkan. Total: $points")
                        Log.d(TAG, "Added $pointsToAdd points to user $uid")
                    }
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Error updating points: ${e.message}")
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
    }
}