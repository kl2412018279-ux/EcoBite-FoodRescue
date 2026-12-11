package com.example.ecobite.util

/**
 * Pure validation helpers with no Android dependencies, so they can be unit tested
 * (see app/src/test/.../ValidationTest.kt).
 */
object TimeUtils {
    private val HH_MM = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")

    /** "17:30" -> 1050 (minutes since midnight), or null if not a valid 24-hour HH:mm time. */
    fun toMinutes(time: String): Int? {
        val match = HH_MM.matchEntire(time.trim()) ?: return null
        return match.groupValues[1].toInt() * 60 + match.groupValues[2].toInt()
    }

    fun format(hour: Int, minute: Int): String = String.format(java.util.Locale.US, "%02d:%02d", hour, minute)

    /** True if [time] falls inside the window [start, end] (inclusive). */
    fun isWithinWindow(time: String, start: String, end: String): Boolean {
        val t = toMinutes(time) ?: return false
        val s = toMinutes(start) ?: return false
        val e = toMinutes(end) ?: return false
        return t in s..e
    }
}

object PhoneValidator {
    /**
     * Accepts Malaysian mobile and landline numbers, with or without dashes/spaces or +60:
     * 012-3456789, 011-23456789, 03-21234567, +60123456789.
     */
    fun isValid(phone: String): Boolean {
        var digits = phone.trim().replace(Regex("[\\s-]"), "")
        if (digits.startsWith("+60")) digits = "0" + digits.removePrefix("+60")
        if (!digits.all { it.isDigit() }) return false
        return digits.startsWith("0") && digits.length in 9..11
    }
}

/** What the donor typed into the "List Surplus Food" form, before conversion. */
data class ListingInput(
    val title: String,
    val donorName: String,
    val donorContact: String,
    val address: String,
    val originalPrice: String,
    val discountPrice: String,
    val quantity: String,
    val startTime: String,
    val endTime: String,
    val description: String
)

enum class ListingField {
    TITLE, DONOR_NAME, DONOR_CONTACT, ADDRESS, ORIGINAL_PRICE, DISCOUNT_PRICE, QUANTITY, START_TIME, END_TIME, DESCRIPTION
}

object ListingValidator {
    const val MAX_QUANTITY = 100
    const val MIN_WINDOW_MINUTES = 30

    /** Returns an error message per invalid field. An empty map means the input is valid. */
    fun validate(input: ListingInput): Map<ListingField, String> {
        val errors = linkedMapOf<ListingField, String>()

        if (input.title.isBlank()) errors[ListingField.TITLE] = "Title is required"
        else if (input.title.trim().length < 3) errors[ListingField.TITLE] = "Title must be at least 3 characters"

        if (input.donorName.isBlank()) errors[ListingField.DONOR_NAME] = "Donor / store name is required"

        if (input.donorContact.isBlank()) errors[ListingField.DONOR_CONTACT] = "Contact number is required"
        else if (!PhoneValidator.isValid(input.donorContact)) errors[ListingField.DONOR_CONTACT] = "Enter a valid Malaysian phone number, e.g. 012-3456789"

        if (input.address.isBlank()) errors[ListingField.ADDRESS] = "Pickup address is required"

        val original = input.originalPrice.trim().toDoubleOrNull()
        if (input.originalPrice.isBlank()) errors[ListingField.ORIGINAL_PRICE] = "Retail price is required"
        else if (original == null || original <= 0.0) errors[ListingField.ORIGINAL_PRICE] = "Enter a price above RM 0"

        val discount = input.discountPrice.trim().toDoubleOrNull()
        if (input.discountPrice.isBlank()) errors[ListingField.DISCOUNT_PRICE] = "Enter a rescue price (0 for free)"
        else if (discount == null || discount < 0.0) errors[ListingField.DISCOUNT_PRICE] = "Enter a valid price"
        else if (original != null && discount >= original) errors[ListingField.DISCOUNT_PRICE] = "Must be lower than the retail price"

        val qty = input.quantity.trim().toIntOrNull()
        if (input.quantity.isBlank()) errors[ListingField.QUANTITY] = "Quantity is required"
        else if (qty == null || qty <= 0) errors[ListingField.QUANTITY] = "Must be at least 1"
        else if (qty > MAX_QUANTITY) errors[ListingField.QUANTITY] = "Maximum $MAX_QUANTITY bags per listing"

        val start = TimeUtils.toMinutes(input.startTime)
        val end = TimeUtils.toMinutes(input.endTime)
        if (start == null) errors[ListingField.START_TIME] = "Pick a start time"
        if (end == null) errors[ListingField.END_TIME] = "Pick an end time"
        if (start != null && end != null) {
            if (end <= start) errors[ListingField.END_TIME] = "Must be after the start time"
            else if (end - start < MIN_WINDOW_MINUTES) errors[ListingField.END_TIME] = "Window must be at least $MIN_WINDOW_MINUTES minutes"
        }

        if (input.description.isBlank()) errors[ListingField.DESCRIPTION] = "Please describe the food"
        else if (input.description.trim().length < 10) errors[ListingField.DESCRIPTION] = "Add a little more detail (at least 10 characters)"

        return errors
    }
}

enum class ReservationField { NAME, PHONE, PICKUP_TIME }

object ReservationValidator {
    fun validate(name: String, phone: String, pickupTime: String, windowStart: String, windowEnd: String): Map<ReservationField, String> {
        val errors = linkedMapOf<ReservationField, String>()

        if (name.isBlank()) errors[ReservationField.NAME] = "Recipient name is required"
        else if (name.trim().length < 2) errors[ReservationField.NAME] = "Enter your full name"

        if (phone.isBlank()) errors[ReservationField.PHONE] = "Phone number is required"
        else if (!PhoneValidator.isValid(phone)) errors[ReservationField.PHONE] = "Enter a valid Malaysian phone number, e.g. 012-3456789"

        if (pickupTime.isBlank()) errors[ReservationField.PICKUP_TIME] = "Please choose a pickup time"
        else if (TimeUtils.toMinutes(pickupTime) == null) errors[ReservationField.PICKUP_TIME] = "Use 24-hour format, e.g. 17:30"
        else if (!TimeUtils.isWithinWindow(pickupTime, windowStart, windowEnd)) errors[ReservationField.PICKUP_TIME] = "Must be within $windowStart - $windowEnd"

        return errors
    }
}
