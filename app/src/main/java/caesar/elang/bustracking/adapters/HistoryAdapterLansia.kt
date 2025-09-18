package caesar.elang.bustracking.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import caesar.elang.bustracking.R
import caesar.elang.bustracking.models.HistoryItem

class HistoryAdapterLansia(private var historyList: List<HistoryItem>) :
    RecyclerView.Adapter<HistoryAdapterLansia.HistoryViewHolder>() {

    class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvBusName: TextView = itemView.findViewById(R.id.tvBusName)
        val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        val tvPoints: TextView = itemView.findViewById(R.id.tvPoints)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.senior_history_item, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val historyItem = historyList[position]

        holder.tvBusName.text = historyItem.busName
        holder.tvTime.text = historyItem.timestamp
        holder.tvPoints.text = "+${historyItem.points} poin"
    }

    override fun getItemCount(): Int = historyList.size

    fun updateList(newList: List<HistoryItem>) {
        historyList = newList
        notifyDataSetChanged()
    }
}