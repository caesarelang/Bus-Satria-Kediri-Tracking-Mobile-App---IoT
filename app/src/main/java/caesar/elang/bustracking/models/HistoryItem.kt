package caesar.elang.bustracking.models

import java.util.*

data class HistoryItem(
    val busId: String = "",
    val busName: String = "",
    val timestamp: String = "",
    val userId: String = "",
    val email: String = "",
    val name: String = "",
    val points: Int = 100  // Default value assuming each ride gives 100 points
)