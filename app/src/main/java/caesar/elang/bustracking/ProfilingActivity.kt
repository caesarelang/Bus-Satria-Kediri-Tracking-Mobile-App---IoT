package caesar.elang.bustracking

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.widget.TextView
import android.widget.Toast
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.HashMap

class ProfilingActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var tvTotalPassengers: TextView
    private lateinit var tvThisMonth: TextView
    private lateinit var tvThisWeek: TextView
    private lateinit var tvMostActiveBus: TextView
    private lateinit var tvMostActiveUser: TextView
    private lateinit var tvMostActiveUserType: TextView
    private lateinit var rvDailyStats: RecyclerView
    private lateinit var pieChartUserTypes: PieChart

    private val riwayatData = mutableMapOf<String, MutableList<UserTypeStatsAdapter.RiwayatItem>>()
    private val penumpangData = mutableMapOf<String, UserTypeStatsAdapter.PenumpangItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profiling)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initViews()
        setupFirebase()
        loadPenumpangData()
    }

    private fun initViews() {
        tvTotalPassengers = findViewById(R.id.tvTotalTrips)
        tvThisMonth = findViewById(R.id.tvThisMonth)
        tvThisWeek = findViewById(R.id.tvThisWeek)
        tvMostActiveBus = findViewById(R.id.tvMostActiveBus)
        tvMostActiveUser = findViewById(R.id.tvMostActiveUser)
        tvMostActiveUserType = findViewById(R.id.tvMostActiveUserType)
        rvDailyStats = findViewById(R.id.rvDailyStats)
        pieChartUserTypes = findViewById(R.id.pieChartUserTypes)

        rvDailyStats.layoutManager = LinearLayoutManager(this)

        setupPieChart()
    }

    private fun setupPieChart() {
        pieChartUserTypes.apply {
            description.isEnabled = false
            setUsePercentValues(true)
            setEntryLabelTextSize(12f)
            setEntryLabelColor(Color.BLACK)
            centerText = "Statistik\nTipe Pengguna"
            setCenterTextSize(16f)
            holeRadius = 40f
            transparentCircleRadius = 45f
            setDrawCenterText(true)
            rotationAngle = 0f
            isRotationEnabled = true
            isHighlightPerTapEnabled = true
            animateY(1400)
        }
    }

    private fun setupFirebase() {
        database = FirebaseDatabase.getInstance().reference
    }

    private fun loadPenumpangData() {
        database.child("penumpang").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                penumpangData.clear()

                for (penumpangSnapshot in snapshot.children) {
                    val userId = penumpangSnapshot.key ?: continue
                    val email = penumpangSnapshot.child("email").getValue(String::class.java) ?: ""
                    val name = penumpangSnapshot.child("name").getValue(String::class.java) ?: ""
                    val phone = penumpangSnapshot.child("phone").getValue(String::class.java) ?: ""
                    val poin = penumpangSnapshot.child("poin").getValue(Int::class.java) ?: 0
                    val userType = penumpangSnapshot.child("userType").getValue(String::class.java) ?: "Unknown"

                    penumpangData[userId] = UserTypeStatsAdapter.PenumpangItem(
                        userId,
                        email,
                        name,
                        phone,
                        poin,
                        userType
                    )
                }

                loadRiwayatData()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("ProfilingActivity", "Error loading penumpang data: ${error.message}")
            }
        })
    }

    private fun loadRiwayatData() {
        database.child("riwayat").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                riwayatData.clear()

                for (dateSnapshot in snapshot.children) {
                    val date = dateSnapshot.key ?: continue
                    val dayTrips = mutableListOf<UserTypeStatsAdapter.RiwayatItem>()

                    for (tripSnapshot in dateSnapshot.children) {
                        val busId = tripSnapshot.child("busId").getValue(String::class.java) ?: ""
                        val busName = tripSnapshot.child("busName").getValue(String::class.java) ?: ""
                        val email = tripSnapshot.child("email").getValue(String::class.java) ?: ""
                        val name = tripSnapshot.child("name").getValue(String::class.java) ?: ""
                        val timestamp = tripSnapshot.child("timestamp").getValue(String::class.java) ?: ""
                        val userId = tripSnapshot.child("userId").getValue(String::class.java) ?: ""

                        dayTrips.add(
                            UserTypeStatsAdapter.RiwayatItem(
                                busId,
                                busName,
                                email,
                                name,
                                timestamp,
                                userId
                            )
                        )
                    }

                    riwayatData[date] = dayTrips
                }

                calculateAnalytics()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("ProfilingActivity", "Error loading data: ${error.message}")
                Toast.makeText(this@ProfilingActivity, "Error loading data", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun calculateAnalytics() {
        val currentDate = Calendar.getInstance()
        val currentMonth = currentDate.get(Calendar.MONTH)
        val currentYear = currentDate.get(Calendar.YEAR)
        val currentWeek = currentDate.get(Calendar.WEEK_OF_YEAR)

        var totalUniquePassengers = 0
        var thisMonthUniquePassengers = 0
        var thisWeekUniquePassengers = 0

        val busCount = mutableMapOf<String, MutableSet<String>>() // Changed to track unique users per bus
        val userCount = mutableMapOf<String, Int>()
        val userTypeCount = mutableMapOf<String, MutableSet<String>>() // Track unique users per type
        val dailyStats = mutableListOf<UserTypeStatsAdapter.DailyStatItem>()

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        for ((date, trips) in riwayatData) {
            try {
                val parsedDate = dateFormat.parse(date)
                val calendar = Calendar.getInstance()
                calendar.time = parsedDate ?: continue

                // Count unique passengers per day
                val uniquePassengersToday = trips.distinctBy { it.userId }.size
                totalUniquePassengers += uniquePassengersToday

                // Check if this month
                if (calendar.get(Calendar.MONTH) == currentMonth &&
                    calendar.get(Calendar.YEAR) == currentYear) {
                    thisMonthUniquePassengers += uniquePassengersToday
                }

                // Check if this week
                if (calendar.get(Calendar.WEEK_OF_YEAR) == currentWeek &&
                    calendar.get(Calendar.YEAR) == currentYear) {
                    thisWeekUniquePassengers += uniquePassengersToday
                }

                // Count unique users per bus and user types
                trips.forEach { trip ->
                    // Track unique users per bus
                    if (!busCount.containsKey(trip.busName)) {
                        busCount[trip.busName] = mutableSetOf()
                    }
                    busCount[trip.busName]?.add(trip.userId)

                    // Count individual user activity
                    userCount[trip.name] = userCount.getOrDefault(trip.name, 0) + 1

                    // Get user type from penumpang data and track unique users per type
                    val penumpang = penumpangData[trip.userId]
                    val userType = penumpang?.userType ?: "Unknown"
                    if (!userTypeCount.containsKey(userType)) {
                        userTypeCount[userType] = mutableSetOf()
                    }
                    userTypeCount[userType]?.add(trip.userId)
                }

                // Add daily stats with unique passenger count
                dailyStats.add(
                    UserTypeStatsAdapter.DailyStatItem(
                        date,
                        uniquePassengersToday, // Changed from tripCount to uniquePassengersToday
                        trips.distinctBy { it.busId }.size
                    )
                )

            } catch (e: Exception) {
                Log.e("ProfilingActivity", "Error parsing date: $date", e)
            }
        }

        // Find most active bus, user, and user type (based on unique users)
        val mostActiveBus = busCount.maxByOrNull { it.value.size }
        val mostActiveUser = userCount.maxByOrNull { it.value }
        val mostActiveUserType = userTypeCount.maxByOrNull { it.value.size }

        // Calculate total unique users across all user types for percentage calculation
        val totalUniqueUsers = userTypeCount.values.flatten().toSet().size

        // Update UI
        runOnUiThread {
            tvTotalPassengers.text = "Total Penumpang: $totalUniquePassengers"
            tvThisMonth.text = "Bulan Ini: $thisMonthUniquePassengers penumpang"
            tvThisWeek.text = "Minggu Ini: $thisWeekUniquePassengers penumpang"
            tvMostActiveBus.text = "Bus Terpopuler: ${mostActiveBus?.key ?: "N/A"} (${mostActiveBus?.value?.size ?: 0} penumpang)"
            tvMostActiveUser.text = "Penumpang Teraktif: ${mostActiveUser?.key ?: "N/A"} (${mostActiveUser?.value ?: 0} scan)"
            tvMostActiveUserType.text = "Tipe Pengguna Terbanyak: ${mostActiveUserType?.key ?: "N/A"} (${mostActiveUserType?.value?.size ?: 0} penumpang)"

            // Sort and display daily stats
            dailyStats.sortByDescending { it.date }
            val dailyAdapter = UserTypeStatsAdapter.DailyStatsAdapter(dailyStats.take(10))
            rvDailyStats.adapter = dailyAdapter

            // Create pie chart data
            val pieEntries = mutableListOf<PieEntry>()
            val userTypeStatsList = mutableListOf<UserTypeStatsAdapter.UserTypeStatItem>()

            for ((type, users) in userTypeCount) {
                val count = users.size
                val percentage = if (totalUniqueUsers > 0) (count * 100.0 / totalUniqueUsers) else 0.0

                pieEntries.add(PieEntry(count.toFloat(), type))
                userTypeStatsList.add(UserTypeStatsAdapter.UserTypeStatItem(type, count, percentage))
            }

            // Setup pie chart
            if (pieEntries.isNotEmpty()) {
                val dataSet = PieDataSet(pieEntries, "Tipe Pengguna").apply {
                    colors = ColorTemplate.MATERIAL_COLORS.toList()
                    valueTextSize = 12f
                    valueTextColor = Color.WHITE
                    valueFormatter = PercentFormatter(pieChartUserTypes)
                }

                val pieData = PieData(dataSet)
                pieChartUserTypes.data = pieData
                pieChartUserTypes.invalidate()
            }
        }
    }
}

class UserTypeStatsAdapter(private val items: List<UserTypeStatItem>) :
    RecyclerView.Adapter<UserTypeStatsAdapter.ViewHolder>() {

    class ViewHolder(view: android.view.View) : RecyclerView.ViewHolder(view) {
        val tvUserType: TextView = view.findViewById(R.id.tvUserType)
        val tvCount: TextView = view.findViewById(R.id.tvCount)
        val tvPercentage: TextView = view.findViewById(R.id.tvPercentage)
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(R.layout.item_user_type_stat, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvUserType.text = getUserTypeIcon(item.userType) + " " + item.userType
        holder.tvCount.text = "${item.count} penumpang"
        holder.tvPercentage.text = String.format("%.1f%%", item.percentage)
    }

    override fun getItemCount() = items.size

    private fun getUserTypeIcon(userType: String): String {
        return when (userType.toLowerCase()) {
            "pelajar" -> "🎓"
            "pekerja" -> "💼"
            "lansia" -> "👵"
            "umum" -> "👤"
            else -> "👤"
        }
    }

    data class PenumpangItem(
        val userId: String,
        val email: String,
        val name: String,
        val phone: String,
        val poin: Int,
        val userType: String
    )

    data class RiwayatItem(
        val busId: String,
        val busName: String,
        val email: String,
        val name: String,
        val timestamp: String,
        val userId: String
    )

    data class UserTypeStatItem(
        val userType: String,
        val count: Int,
        val percentage: Double
    )

    data class DailyStatItem(
        val date: String,
        val passengerCount: Int, // Changed from tripCount
        val busCount: Int
    )

    class DailyStatsAdapter(private val items: List<DailyStatItem>) :
        RecyclerView.Adapter<DailyStatsAdapter.ViewHolder>() {

        class ViewHolder(view: android.view.View) : RecyclerView.ViewHolder(view) {
            val tvDate: TextView = view.findViewById(R.id.tvDate)
            val tvPassengers: TextView = view.findViewById(R.id.tvTrips) // Reuse existing TextView
            val tvBuses: TextView = view.findViewById(R.id.tvBuses)
        }

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
            val view = android.view.LayoutInflater.from(parent.context)
                .inflate(R.layout.item_daily_stat, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvDate.text = formatDate(item.date)
            holder.tvPassengers.text = "${item.passengerCount} penumpang"
            holder.tvBuses.text = "${item.busCount} bus aktif"
        }

        override fun getItemCount() = items.size

        private fun formatDate(dateString: String): String {
            return try {
                val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                val date = inputFormat.parse(dateString)
                outputFormat.format(date ?: Date())
            } catch (e: Exception) {
                dateString
            }
        }
    }
}