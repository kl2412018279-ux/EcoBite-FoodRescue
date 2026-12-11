package com.example.ecobite

import com.example.ecobite.data.model.FoodItem
import com.example.ecobite.data.model.FoodStatus
import com.example.ecobite.data.model.Reservation
import com.example.ecobite.data.model.ReservationStatus
import com.example.ecobite.util.ImpactCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for status rules, pricing and impact maths (run with: ./gradlew test). */
class ModelLogicTest {

    private fun food(original: Double, discounted: Double, available: Int = 3, total: Int = 5, status: String = FoodStatus.AVAILABLE) =
        FoodItem(
            title = "Bag", donorName = "Shop", donorContact = "012-3456789", category = "Bakery",
            collectionArea = "Bangsar", address = "Addr", originalPrice = original, discountedPrice = discounted,
            quantityAvailable = available, quantityTotal = total, pickupStartTime = "17:00", pickupEndTime = "19:00",
            description = "Desc", status = status
        )

    private fun reservation(status: String, qty: Int, paid: Double, unitRetail: Double) =
        Reservation(
            foodId = 1, recipientName = "R", recipientPhone = "012-3456789", quantity = qty,
            totalAmount = paid, unitOriginalPrice = unitRetail, scheduledPickupTime = "17:30", status = status
        )

    @Test
    fun statusTransitionsFollowTheLifecycle() {
        assertTrue(ReservationStatus.canMoveTo(ReservationStatus.RESERVED, ReservationStatus.IN_TRANSIT))
        assertTrue(ReservationStatus.canMoveTo(ReservationStatus.RESERVED, ReservationStatus.COLLECTED))
        assertTrue(ReservationStatus.canMoveTo(ReservationStatus.IN_TRANSIT, ReservationStatus.COLLECTED))
        assertTrue(ReservationStatus.canMoveTo(ReservationStatus.IN_TRANSIT, ReservationStatus.CANCELLED))
        // Final states can't change, and you can't go backwards.
        assertFalse(ReservationStatus.canMoveTo(ReservationStatus.COLLECTED, ReservationStatus.CANCELLED))
        assertFalse(ReservationStatus.canMoveTo(ReservationStatus.CANCELLED, ReservationStatus.RESERVED))
        assertFalse(ReservationStatus.canMoveTo(ReservationStatus.IN_TRANSIT, ReservationStatus.RESERVED))
    }

    @Test
    fun discountPercentageAndFreeFlag() {
        assertEquals(69, food(28.0, 8.5).discountPercentage)
        assertTrue(food(35.0, 0.0).isFree)
        assertFalse(food(35.0, 5.0).isFree)
    }

    @Test
    fun onlyAvailableListingsWithStockAreReservable() {
        assertTrue(food(10.0, 3.0, available = 1).isReservable)
        assertFalse(food(10.0, 3.0, available = 0, status = FoodStatus.FULLY_RESERVED).isReservable)
        assertEquals(2, food(10.0, 3.0, available = 3, total = 5).quantityReserved)
    }

    @Test
    fun impactCountsOnlyCollectedReservations() {
        val impact = ImpactCalculator.calculate(
            listOf(
                reservation(ReservationStatus.COLLECTED, qty = 2, paid = 10.0, unitRetail = 18.0), // retail 36
                reservation(ReservationStatus.COLLECTED, qty = 1, paid = 0.0, unitRetail = 35.0),  // retail 35
                reservation(ReservationStatus.RESERVED, qty = 4, paid = 20.0, unitRetail = 18.0),  // ignored
                reservation(ReservationStatus.CANCELLED, qty = 2, paid = 16.0, unitRetail = 26.0)  // ignored
            )
        )
        assertEquals(3, impact.bagsRescued)
        assertEquals(3 * ImpactCalculator.KG_CO2E_PER_BAG, impact.co2eKg, 0.0001)
        assertEquals(71.0, impact.retailValueRescued, 0.0001)
        assertEquals(61.0, impact.recipientSavings, 0.0001)
    }
}
