package com.example.ecobite.ui.rescue

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.ecobite.data.model.Reservation
import com.example.ecobite.data.model.ReservationStatus
import com.example.ecobite.databinding.ItemVolunteerTaskBinding

class VolunteerAdapter(
    private var tasks: List<Reservation>,
    private val onAction: (Reservation, Action) -> Unit
) : RecyclerView.Adapter<VolunteerAdapter.VolunteerViewHolder>() {

    enum class Action { START_TRANSIT, COMPLETE, CANCEL, TIMELINE }

    fun updateData(newTasks: List<Reservation>) {
        this.tasks = newTasks
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VolunteerViewHolder {
        val binding = ItemVolunteerTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VolunteerViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VolunteerViewHolder, position: Int) {
        holder.bind(tasks[position])
    }

    override fun getItemCount(): Int = tasks.size

    inner class VolunteerViewHolder(private val binding: ItemVolunteerTaskBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(task: Reservation) {
            binding.tvTaskResCode.text = "#${task.reservationCode}"
            binding.tvTaskFoodTitle.text = task.foodTitle
            binding.tvTaskDonor.text = "Donor: ${task.donorName}"
            binding.tvTaskRecipient.text = "Recipient: ${task.recipientName} (${task.recipientPhone})"
            binding.tvTaskQty.text = "Qty: ${task.quantity} bag(s)"
            binding.tvTaskAddress.text = "${task.address} (${task.collectionArea})"
            binding.tvTaskTime.text = "Pickup: ${task.scheduledPickupTime} (window ${task.pickupWindow})"

            binding.tvTaskVolunteerAssigned.visibility = View.VISIBLE
            binding.tvTaskVolunteerAssigned.text = when {
                task.status == ReservationStatus.CANCELLED -> "Reservation cancelled; bags returned to stock"
                task.volunteerCollector.isNotBlank() -> "Volunteer: ${task.volunteerCollector}"
                else -> "Volunteer: not assigned yet"
            }

            val (textColor, badgeColor) = when (task.status) {
                ReservationStatus.RESERVED -> "#0288D1" to "#E1F5FE"
                ReservationStatus.IN_TRANSIT -> "#E65100" to "#FFF3E0"
                ReservationStatus.COLLECTED -> "#2E7D32" to "#E8F5E9"
                ReservationStatus.CANCELLED -> "#D32F2F" to "#FFEBEE"
                else -> "#757575" to "#F5F5F5"
            }
            binding.tvTaskStatus.text = ReservationStatus.label(task.status).uppercase()
            binding.tvTaskStatus.setTextColor(Color.parseColor(textColor))
            binding.cardTaskStatusBadge.setCardBackgroundColor(Color.parseColor(badgeColor))

            when (task.status) {
                ReservationStatus.RESERVED -> {
                    binding.layoutTaskActions.visibility = View.VISIBLE
                    binding.btnMarkReady.visibility = View.VISIBLE
                    binding.btnMarkReady.text = "Start Transit"
                    binding.btnMarkCollected.text = "Mark Collected"
                    binding.btnCancelTask.visibility = View.VISIBLE
                }
                ReservationStatus.IN_TRANSIT -> {
                    binding.layoutTaskActions.visibility = View.VISIBLE
                    binding.btnMarkReady.visibility = View.GONE
                    binding.btnMarkCollected.text = "Complete Handover"
                    binding.btnCancelTask.visibility = View.VISIBLE
                }
                else -> {
                    binding.layoutTaskActions.visibility = View.GONE
                    binding.btnCancelTask.visibility = View.GONE
                }
            }

            binding.btnMarkReady.setOnClickListener { onAction(task, Action.START_TRANSIT) }
            binding.btnMarkCollected.setOnClickListener { onAction(task, Action.COMPLETE) }
            binding.btnCancelTask.setOnClickListener { onAction(task, Action.CANCEL) }
            binding.btnTaskTimeline.setOnClickListener { onAction(task, Action.TIMELINE) }
        }
    }
}
