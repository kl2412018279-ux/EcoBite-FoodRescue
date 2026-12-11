package com.example.ecobite.ui.explore

import android.graphics.Color
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.ecobite.data.model.FoodItem
import com.example.ecobite.databinding.FoodItemCardBinding
import com.example.ecobite.util.FoodImages
import java.util.Locale

class FoodAdapter(
    private var items: List<FoodItem>,
    private val onItemClick: (FoodItem) -> Unit,
    private val onReserveClick: (FoodItem) -> Unit
) : RecyclerView.Adapter<FoodAdapter.FoodViewHolder>() {

    fun updateData(newItems: List<FoodItem>) {
        this.items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FoodViewHolder {
        val binding = FoodItemCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FoodViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FoodViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class FoodViewHolder(private val binding: FoodItemCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: FoodItem) {
            binding.tvFoodTitle.text = item.title
            binding.tvDonorName.text = item.donorName
            binding.tvCategoryTag.text = item.category

            // Photo or category illustration
            val hasPhoto = FoodImages.show(binding.ivFoodImage, item.imagePath, item.category)
            val pad = if (hasPhoto) 0 else (8 * binding.root.resources.displayMetrics.density).toInt()
            binding.ivFoodImage.setPadding(0, pad, 0, pad)
            binding.ivFoodImage.contentDescription =
                if (hasPhoto) "Photo of ${item.title}" else "${item.category} illustration"

            binding.tvDietaryTag.text = "🌿 ${item.dietaryTag}"
            binding.tvAreaDistance.text = item.collectionArea
            binding.tvPickupWindow.text = "${item.pickupDate}, ${item.pickupWindow}"

            // Pricing
            binding.tvOriginalPrice.text = String.format(Locale.US, "RM %.2f", item.originalPrice)
            binding.tvOriginalPrice.paintFlags = binding.tvOriginalPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            binding.tvDiscountedPrice.setTextColor(Color.parseColor("#2E7D32"))
            if (item.isFree) {
                binding.tvDiscountedPrice.text = "FREE"
                binding.tvDiscountBadge.text = "100% FREE"
                binding.cardDiscountBadge.setCardBackgroundColor(Color.parseColor("#2E7D32"))
            } else {
                binding.tvDiscountedPrice.text = String.format(Locale.US, "RM %.2f", item.discountedPrice)
                binding.tvDiscountBadge.text = "${item.discountPercentage}% OFF"
                binding.cardDiscountBadge.setCardBackgroundColor(Color.parseColor("#E65100"))
            }

            // Category banner colour (shows behind illustrations)
            val bannerColor = when (item.category.lowercase(Locale.ROOT)) {
                "bakery" -> Color.parseColor("#D35400")
                "cooked meals" -> Color.parseColor("#2E7D32")
                "groceries" -> Color.parseColor("#00796B")
                "halal" -> Color.parseColor("#512DA8")
                "beverages" -> Color.parseColor("#0288D1")
                else -> Color.parseColor("#2E7D32")
            }
            binding.bannerHeader.setBackgroundColor(bannerColor)

            // Stock and availability
            if (item.isReservable) {
                binding.tvStockBadge.text =
                    if (item.quantityAvailable == 1) "Last bag!" else "${item.quantityAvailable} of ${item.quantityTotal} bags left"
                binding.btnReserveItem.isEnabled = true
                binding.btnReserveItem.text = "Reserve"
                binding.btnReserveItem.alpha = 1.0f
                binding.root.alpha = 1.0f
            } else {
                binding.tvStockBadge.text = "Fully reserved"
                binding.btnReserveItem.isEnabled = false
                binding.btnReserveItem.text = "Fully reserved"
                binding.btnReserveItem.alpha = 0.5f
                binding.root.alpha = 0.75f
            }

            binding.root.contentDescription = buildString {
                append(item.title).append(" from ").append(item.donorName).append(". ")
                append(if (item.isFree) "Free. " else String.format(Locale.US, "RM %.2f. ", item.discountedPrice))
                append("Pickup ").append(item.pickupWindow).append(" in ").append(item.collectionArea).append(". ")
                append(if (item.isReservable) "${item.quantityAvailable} bags left." else "Fully reserved.")
            }

            binding.root.setOnClickListener { onItemClick(item) }
            binding.btnReserveItem.setOnClickListener { onReserveClick(item) }
        }
    }
}
