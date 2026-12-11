package com.example.ecobite.util

import com.example.ecobite.data.model.Reservation
import com.example.ecobite.data.model.ReservationStatus

/** Community impact totals shown on the History screen. Only COLLECTED reservations count. */
data class Impact(val bagsRescued: Int, val co2eKg: Double, val retailValueRescued: Double, val recipientSavings: Double)

object ImpactCalculator {
    /**
     * Estimated kg of CO2-equivalent avoided per rescued bag/meal. This is an approximation for
     * the prototype; state the source of the figure you use in the project report.
     */
    const val KG_CO2E_PER_BAG = 2.5

    fun calculate(reservations: List<Reservation>): Impact {
        val collected = reservations.filter { it.status == ReservationStatus.COLLECTED }
        val bags = collected.sumOf { it.quantity }
        val retail = collected.sumOf { it.retailValue }
        val paid = collected.sumOf { it.totalAmount }
        return Impact(
            bagsRescued = bags,
            co2eKg = bags * KG_CO2E_PER_BAG,
            retailValueRescued = retail,
            recipientSavings = (retail - paid).coerceAtLeast(0.0)
        )
    }
}
