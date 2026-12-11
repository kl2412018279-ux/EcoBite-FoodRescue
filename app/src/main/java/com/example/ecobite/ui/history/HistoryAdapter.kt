package com.example.ecobite.ui.history

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.ecobite.data.model.Reservation
import com.example.ecobite.data.model.ReservationStatus
import com.example.ecobite.databinding.ItemHistoryCardBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Recipient / collection history. Tapping a card opens its tracking timeline. */
class HistoryAdapter(
    private var historyList: List<Reservation>,
    private val onClick: (Reservation) -> Unit = {}
) : RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() {

    private val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

    fun updateData(newList: List<Reservation>) {
        this.historyList = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(historyList[position])
    }

    override fun getItemCount(): Int = historyList.size

    inner class HistoryViewHolder(private val binding: ItemHistoryCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(res: Reservation) {
            binding.tvHistoryCode.text = "#${res.reservationCode}"
            binding.tvHistoryTitle.text = res.foodTitle
            binding.tvHistoryDonor.text = "Donor: ${res.donorName} (${res.collectionArea})"
            binding.tvHistoryRecipient.text = "Recipient: ${res.recipientName} (${res.recipientPhone})"

            binding.tvHistoryQtyAndAmount.text = if (res.totalAmount <= 0.0) {
                "${res.quantity} bag(s) • Free"
            } else {
                String.format(Locale.US, "%d bag(s) • RM %.2f", res.quantity, res.totalAmount)
            }

            val dateToDisplay = res.collectedAt?.let { Date(it) } ?: Date(res.createdAt)
            binding.tvHistoryDate.text = dateFormat.format(dateToDisplay)

            binding.tvHistoryVolunteer.text = when {
                res.status == ReservationStatus.CANCELLED -> "Cancelled • tap to see timeline"
                res.volunteerCollector.isNotBlank() -> "Handled by: ${res.volunteerCollector} • tap for timeline"
                else -> "Awaiting volunteer • tap for timeline"
            }

            val (textColor, badgeColor) = when (res.status) {
                ReservationStatus.COLLECTED -> "#2E7D32" to "#E8F5E9"
                ReservationStatus.RESERVED -> "#0288D1" to "#E1F5FE"
                ReservationStatus.IN_TRANSIT -> "#E65100" to "#FFF3E0"
                ReservationStatus.CANCELLED -> "#D32F2F" to "#FFEBEE"
                else -> "#757575" to "#F5F5F5"
            }
            binding.tvHistoryStatus.text = ReservationStatus.label(res.status).uppercase()
            binding.tvHistoryStatus.setTextColor(Color.parseColor(textColor))
            binding.cardHistoryStatusBadge.setCardBackgroundColor(Color.parseColor(badgeColor))

            binding.root.contentDescription =
                "Reservation ${res.reservationCode}, ${res.foodTitle}, ${ReservationStatus.label(res.status)}. Double tap to see tracking timeline."
            binding.root.setOnClickListener { onClick(res) }
        }
    }
}
