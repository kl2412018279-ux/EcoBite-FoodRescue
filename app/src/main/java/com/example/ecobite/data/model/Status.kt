package com.example.ecobite.data.model

/** Status values for a food listing (`food_items.status`). */
object FoodStatus {
    const val AVAILABLE = "AVAILABLE"
    /** Every bag has been reserved. Goes back to AVAILABLE if a reservation is cancelled. */
    const val FULLY_RESERVED = "FULLY_RESERVED"
}

/**
 * Status values for a reservation (`reservations.status`).
 *
 * Lifecycle:
 *   RESERVED ──► IN_TRANSIT ──► COLLECTED
 *      │              │
 *      └──────────────┴──► CANCELLED   (stock is returned to the listing)
 *
 * RESERVED → COLLECTED directly is also allowed (recipient collects from the donor themself).
 */
object ReservationStatus {
    const val RESERVED = "RESERVED"
    const val IN_TRANSIT = "IN_TRANSIT"
    const val COLLECTED = "COLLECTED"
    const val CANCELLED = "CANCELLED"

    fun isActive(status: String): Boolean = status == RESERVED || status == IN_TRANSIT

    fun canMoveTo(from: String, to: String): Boolean = when (from) {
        RESERVED -> to == IN_TRANSIT || to == COLLECTED || to == CANCELLED
        IN_TRANSIT -> to == COLLECTED || to == CANCELLED
        else -> false // COLLECTED and CANCELLED are final
    }

    fun label(status: String): String = when (status) {
        RESERVED -> "Awaiting Pickup"
        IN_TRANSIT -> "In Transit"
        COLLECTED -> "Collected"
        CANCELLED -> "Cancelled"
        else -> status
    }
}
