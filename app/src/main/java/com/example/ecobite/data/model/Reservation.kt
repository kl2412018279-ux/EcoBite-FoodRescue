package com.example.ecobite.data.model

/**
 * A recipient's reservation of one or more bags from a [FoodItem].
 *
 * Stored in the `reservations` table, which only keeps foreign keys to `food_items` and
 * `recipients`. The display fields (food title, donor, address, recipient name/phone,
 * pickup window, original price) are filled in with a JOIN when reservations are read.
 */
data class Reservation(
    val id: Long = 0,
    val reservationCode: String = "",
    val foodId: Long,
    val recipientId: Long = 0,
    val foodTitle: String = "",
    val donorName: String = "",
    val recipientName: String,
    val recipientPhone: String,
    val quantity: Int,
    val totalAmount: Double,
    val unitOriginalPrice: Double = 0.0,
    val scheduledPickupTime: String,
    val pickupWindow: String = "",
    val status: String = ReservationStatus.RESERVED,
    val collectionArea: String = "",
    val address: String = "",
    val volunteerCollector: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val collectedAt: Long? = null
) {
    /** Retail value of the food in this reservation (what it would have cost at full price). */
    val retailValue: Double
        get() = unitOriginalPrice * quantity

    val isActive: Boolean
        get() = ReservationStatus.isActive(status)
}
