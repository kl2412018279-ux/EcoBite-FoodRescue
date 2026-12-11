package com.example.ecobite.ui.history

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.ecobite.data.model.DonationSummary
import com.example.ecobite.databinding.ItemDonationCardBinding
import com.example.ecobite.util.FoodImages
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Donor history: each listing with its reserved / collected progress. */
class DonationAdapter(private var donations: List<DonationSummary>) :
    RecyclerView.Adapter<DonationAdapter.DonationViewHolder>() {

    private val dateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

    fun updateData(newList: List<DonationSummary>) {
        donations = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DonationViewHolder =
        DonationViewHolder(ItemDonationCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: DonationViewHolder, position: Int) = holder.bind(donations[position])

    override fun getItemCount(): Int = donations.size

    inner class DonationViewHolder(private val binding: ItemDonationCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(summary: DonationSummary) {
            val item = summary.item
            binding.tvDonationTitle.text = item.title
            binding.tvDonationDonor.text = "${item.donorName} • ${item.collectionArea}"

            val hasPhoto = FoodImages.show(binding.ivDonationImage, item.imagePath, item.category, 200)
            binding.cardDonationImage.setCardBackgroundColor(
                if (hasPhoto) Color.TRANSPARENT else Color.parseColor(categoryColor(item.category))
            )

            val total = item.quantityTotal
            // Bar shows how much of the listing has been claimed (collected + awaiting pickup).
            binding.progressDonation.max = total
            binding.progressDonation.progress = (summary.collectedQuantity + summary.activeQuantity).coerceAtMost(total)

            binding.tvDonationStats.text = buildString {
                append("${summary.collectedQuantity} of $total bag(s) collected")
                if (summary.activeQuantity > 0) append(" • ${summary.activeQuantity} awaiting pickup")
                if (item.quantityAvailable > 0) append(" • ${item.quantityAvailable} still open")
            }

            val price = if (item.isFree) "Free" else String.format(Locale.US, "RM %.2f per bag", item.discountedPrice)
            binding.tvDonationMeta.text = "Listed ${dateFormat.format(Date(item.createdAt))} • $price"

            val (label, color) = when {
                item.quantityAvailable > 0 -> "OPEN" to "#2E7D32"
                summary.activeQuantity > 0 -> "RESERVED" to "#0288D1"
                else -> "DONE" to "#757575"
            }
            binding.tvDonationStatus.text = label
            binding.tvDonationStatus.setTextColor(Color.parseColor(color))

            binding.root.contentDescription =
                "${item.title} by ${item.donorName}. ${binding.tvDonationStats.text}. Status $label."
        }
    }

    private fun categoryColor(category: String): String = when (category.lowercase(Locale.ROOT)) {
        "bakery" -> "#D35400"
        "groceries" -> "#00796B"
        "halal" -> "#512DA8"
        "beverages" -> "#0288D1"
        else -> "#2E7D32"
    }
}
