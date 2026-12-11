package com.example.ecobite

import com.example.ecobite.util.ListingField
import com.example.ecobite.util.ListingInput
import com.example.ecobite.util.ListingValidator
import com.example.ecobite.util.PhoneValidator
import com.example.ecobite.util.ReservationField
import com.example.ecobite.util.ReservationValidator
import com.example.ecobite.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for input validation (run with: ./gradlew test). */
class ValidationTest {

    private val validListing = ListingInput(
        title = "Surplus Pastry Bag",
        donorName = "Lisette's Café",
        donorContact = "012-3849102",
        address = "8, Jalan Bangsar Utama 1",
        originalPrice = "28.00",
        discountPrice = "8.50",
        quantity = "5",
        startTime = "17:00",
        endTime = "19:00",
        description = "Croissants and brioche baked this morning"
    )

    // ---- Time ----

    @Test
    fun parsesValid24HourTimes() {
        assertEquals(0, TimeUtils.toMinutes("00:00"))
        assertEquals(17 * 60 + 30, TimeUtils.toMinutes("17:30"))
        assertEquals(23 * 60 + 59, TimeUtils.toMinutes("23:59"))
    }

    @Test
    fun rejectsInvalidTimes() {
        assertNull(TimeUtils.toMinutes("24:00"))
        assertNull(TimeUtils.toMinutes("7:30"))
        assertNull(TimeUtils.toMinutes("17:60"))
        assertNull(TimeUtils.toMinutes("five pm"))
        assertNull(TimeUtils.toMinutes(""))
    }

    @Test
    fun pickupWindowIsInclusive() {
        assertTrue(TimeUtils.isWithinWindow("17:00", "17:00", "19:00"))
        assertTrue(TimeUtils.isWithinWindow("19:00", "17:00", "19:00"))
        assertFalse(TimeUtils.isWithinWindow("16:59", "17:00", "19:00"))
        assertFalse(TimeUtils.isWithinWindow("19:01", "17:00", "19:00"))
    }

    // ---- Phone ----

    @Test
    fun acceptsMalaysianPhoneFormats() {
        assertTrue(PhoneValidator.isValid("012-3456789"))
        assertTrue(PhoneValidator.isValid("011-23456789"))
        assertTrue(PhoneValidator.isValid("03-21234567"))
        assertTrue(PhoneValidator.isValid("+60123456789"))
        assertTrue(PhoneValidator.isValid("012 345 6789"))
    }

    @Test
    fun rejectsBadPhoneNumbers() {
        assertFalse(PhoneValidator.isValid("12345"))
        assertFalse(PhoneValidator.isValid("abc-defghij"))
        assertFalse(PhoneValidator.isValid("123-4567890")) // must start with 0
        assertFalse(PhoneValidator.isValid("012-345678901234"))
    }

    // ---- Listing form ----

    @Test
    fun validListingHasNoErrors() {
        assertTrue(ListingValidator.validate(validListing).isEmpty())
    }

    @Test
    fun blankDiscountPriceIsAnErrorNotFree() {
        val errors = ListingValidator.validate(validListing.copy(discountPrice = ""))
        assertTrue(errors.containsKey(ListingField.DISCOUNT_PRICE))
    }

    @Test
    fun zeroDiscountPriceMeansFreeAndIsAllowed() {
        assertTrue(ListingValidator.validate(validListing.copy(discountPrice = "0")).isEmpty())
    }

    @Test
    fun discountMustBeBelowRetail() {
        val errors = ListingValidator.validate(validListing.copy(discountPrice = "28.00"))
        assertTrue(errors.containsKey(ListingField.DISCOUNT_PRICE))
    }

    @Test
    fun endTimeMustBeAfterStartTime() {
        val errors = ListingValidator.validate(validListing.copy(startTime = "19:00", endTime = "17:00"))
        assertTrue(errors.containsKey(ListingField.END_TIME))
    }

    @Test
    fun windowMustBeAtLeast30Minutes() {
        val errors = ListingValidator.validate(validListing.copy(startTime = "17:00", endTime = "17:15"))
        assertTrue(errors.containsKey(ListingField.END_TIME))
    }

    @Test
    fun quantityMustBePositiveAndReasonable() {
        assertTrue(ListingValidator.validate(validListing.copy(quantity = "0")).containsKey(ListingField.QUANTITY))
        assertTrue(ListingValidator.validate(validListing.copy(quantity = "500")).containsKey(ListingField.QUANTITY))
        assertTrue(ListingValidator.validate(validListing.copy(quantity = "two")).containsKey(ListingField.QUANTITY))
    }

    @Test
    fun emptyFormReportsEveryRequiredField() {
        val empty = ListingInput("", "", "", "", "", "", "", "", "", "")
        assertEquals(ListingField.values().toSet(), ListingValidator.validate(empty).keys)
    }

    // ---- Reservation form ----

    @Test
    fun validReservationHasNoErrors() {
        assertTrue(ReservationValidator.validate("Siti Nurhaliza", "018-2938475", "17:30", "17:00", "19:00").isEmpty())
    }

    @Test
    fun pickupTimeOutsideWindowIsRejected() {
        val errors = ReservationValidator.validate("Siti", "018-2938475", "20:00", "17:00", "19:00")
        assertTrue(errors.containsKey(ReservationField.PICKUP_TIME))
    }

    @Test
    fun reservationNeedsNameAndValidPhone() {
        val errors = ReservationValidator.validate("", "123", "17:30", "17:00", "19:00")
        assertTrue(errors.containsKey(ReservationField.NAME))
        assertTrue(errors.containsKey(ReservationField.PHONE))
    }
}
