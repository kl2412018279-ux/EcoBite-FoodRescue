package com.example.ecobite.data.model

/**
 * A surplus food listing posted by a [Donor].
 *
 * Stored in the `food_items` table. [donorName] and [donorContact] are not stored on this
 * table; they are filled in from the `donors` table with a JOIN when listings are read.
 */
data class FoodItem(
    val id: Long = 0,
    val donorId: Long = 0,
    val title: String,
    val donorName: String,
    val donorContact: String,
    val category: String,
    val collectionArea: String,
    val address: String,
    val originalPrice: Double,
    val discountedPrice: Double,
    val quantityAvailable: Int,
    val quantityTotal: Int,
    val pickupStartTime: String,
    val pickupEndTime: String,
    val pickupDate: String = "Today",
    val description: String,
    val dietaryTag: String = "Halal-Friendly",
    /** Absolute path of a photo saved in the app's internal storage, or null to use the category illustration. */
    val imagePath: String? = null,
    val status: String = FoodStatus.AVAILABLE,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isFree: Boolean
        get() = discountedPrice <= 0.0

    val isReservable: Boolean
        get() = quantityAvailable > 0 && status == FoodStatus.AVAILABLE

    val quantityReserved: Int
        get() = (quantityTotal - quantityAvailable).coerceAtLeast(0)

    val discountPercentage: Int
        get() = if (originalPrice > 0 && discountedPrice < originalPrice) {
            (((originalPrice - discountedPrice) / originalPrice) * 100).toInt()
        } else 0

    val pickupWindow: String
        get() = "$pickupStartTime - $pickupEndTime"
}
