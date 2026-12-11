package com.example.ecobite.data.model

/** A row in the `donors` table: a shop, restaurant or person who lists surplus food. */
data class Donor(
    val id: Long = 0,
    val name: String,
    val contact: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** A row in the `recipients` table: a person or charity who reserves food. Identified by phone number. */
data class Recipient(
    val id: Long = 0,
    val name: String,
    val phone: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** A row in the `status_updates` table: one step in a reservation's tracking timeline. */
data class StatusUpdate(
    val id: Long = 0,
    val reservationId: Long,
    val status: String,
    val updatedBy: String,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/** A food listing together with how many of its bags were actually collected. Used for donor history. */
data class DonationSummary(
    val item: FoodItem,
    val collectedQuantity: Int,
    val activeQuantity: Int
)

/** Result of trying to create a reservation. */
sealed class ReserveResult {
    data class Success(val reservationId: Long, val code: String) : ReserveResult()
    /** Someone else reserved the remaining bags first; [available] is what is left now. */
    data class NotEnoughStock(val available: Int) : ReserveResult()
    data object Failed : ReserveResult()
}
