package com.example.ecobite.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.COL_RES_CODE
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.COL_RES_COLLECTED_AT
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.COL_RES_CREATED_AT
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.COL_RES_FOOD_ID
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.COL_RES_QTY
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.COL_RES_RECIPIENT_ID
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.COL_RES_SCHEDULED_TIME
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.COL_RES_STATUS
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.COL_RES_TOTAL_AMOUNT
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.COL_RES_VOLUNTEER
import com.example.ecobite.data.local.EcoBiteDatabaseHelper.Companion.TABLE_RESERVATIONS
import com.example.ecobite.data.model.FoodItem
import com.example.ecobite.data.model.FoodStatus
import com.example.ecobite.data.model.ReservationStatus

/**
 * Realistic Klang Valley sample data, inserted the first time the database is created so the
 * demo shows every feature straight away. Stock numbers are consistent with the reservations:
 * quantityAvailable = quantityTotal - (bags in RESERVED, IN_TRANSIT or COLLECTED reservations).
 */
internal object SampleData {

    private const val HOUR = 3_600_000L
    private const val MINUTE = 60_000L

    private val listings = listOf(
        FoodItem(
            title = "Surplus Pastry Surprise Bag",
            donorName = "Lisette's Café & Bakery",
            donorContact = "012-3849102",
            category = "Bakery",
            collectionArea = "Bangsar",
            address = "8, Jalan Bangsar Utama 1, 59000 Kuala Lumpur",
            originalPrice = 28.00,
            discountedPrice = 8.50,
            quantityAvailable = 4,
            quantityTotal = 5,
            pickupStartTime = "17:00",
            pickupEndTime = "19:00",
            description = "Assorted artisan baked goods including croissants, pain au chocolat and almond brioche. Baked this morning.",
            dietaryTag = "Vegetarian-Friendly"
        ),
        FoodItem(
            title = "Surplus Bento & Salad Box",
            donorName = "Salad Atelier",
            donorContact = "017-8823194",
            category = "Cooked Meals",
            collectionArea = "KLCC",
            address = "Lot 245, Level 2, Suria KLCC, 50088 Kuala Lumpur",
            originalPrice = 24.50,
            discountedPrice = 7.00,
            quantityAvailable = 3,
            quantityTotal = 4,
            pickupStartTime = "20:00",
            pickupEndTime = "21:30",
            description = "Grain bowl with roasted chicken, quinoa, edamame, mixed greens and honey sesame dressing.",
            dietaryTag = "Halal-Certified"
        ),
        FoodItem(
            title = "Fresh Fruit & Veggie Rescue Pack",
            donorName = "Pasar Fresh Grocer",
            donorContact = "019-4567812",
            category = "Groceries",
            collectionArea = "Cheras",
            address = "12, Jalan Manis 3, Taman Segar, 56100 Cheras",
            originalPrice = 35.00,
            discountedPrice = 0.00,
            quantityAvailable = 5,
            quantityTotal = 6,
            pickupStartTime = "16:00",
            pickupEndTime = "18:00",
            description = "Ripe seasonal fruit (bananas, papayas, local apples) and fresh leafy vegetables. Ideal for home cooking or a charity kitchen.",
            dietaryTag = "100% Free Donation"
        ),
        FoodItem(
            title = "Traditional Nasi Campur Surplus",
            donorName = "Warung Selera Kampung",
            donorContact = "013-9912834",
            category = "Halal",
            collectionArea = "Ampang",
            address = "45, Jalan Ampang Putra, 68000 Ampang",
            originalPrice = 18.00,
            discountedPrice = 5.00,
            quantityAvailable = 6,
            quantityTotal = 8,
            pickupStartTime = "18:30",
            pickupEndTime = "20:00",
            description = "White rice with Ayam Masak Merah, sayur campur and sambal belacan, packed in sealed bento boxes.",
            dietaryTag = "Halal-Certified"
        ),
        FoodItem(
            title = "Artisan Sourdough & Focaccia",
            donorName = "The Loaf Artisan Bakery",
            donorContact = "016-7733221",
            category = "Bakery",
            collectionArea = "Subang Jaya",
            address = "G-12, Empire Subang, SS16/1, 47500 Subang Jaya",
            originalPrice = 22.00,
            discountedPrice = 6.90,
            quantityAvailable = 0,
            quantityTotal = 1,
            pickupStartTime = "19:00",
            pickupEndTime = "21:00",
            description = "Country sourdough loaf and rosemary sea salt focaccia. Good for freezing or eating today.",
            dietaryTag = "Halal-Friendly",
            status = FoodStatus.FULLY_RESERVED
        ),
        FoodItem(
            title = "Assorted Chilled Fresh Juices",
            donorName = "JuiceWorks Express",
            donorContact = "011-2345678",
            category = "Beverages",
            collectionArea = "Petaling Jaya",
            address = "1 Utama Shopping Centre, 47800 Petaling Jaya",
            originalPrice = 26.00,
            discountedPrice = 8.00,
            quantityAvailable = 5,
            quantityTotal = 5,
            pickupStartTime = "18:00",
            pickupEndTime = "20:00",
            description = "Cold-pressed juices (orange, carrot ginger, apple celery). Best consumed within 24 hours.",
            dietaryTag = "Vegan & Halal"
        )
    )

    private data class SeedReservation(
        val code: String,
        val foodIndex: Int,
        val recipientName: String,
        val recipientPhone: String,
        val quantity: Int,
        val scheduledTime: String,
        val hoursAgo: Long,
        /** Status steps after RESERVED, each with who did it and minutes after creation. */
        val steps: List<Triple<String, String, Long>> = emptyList()
    )

    private val reservations = listOf(
        SeedReservation("EB-4912", 0, "Siti Nurhaliza", "018-2938475", 1, "17:30", hoursAgo = 1),
        SeedReservation(
            "EB-1088", 2, "Pusat Jagaan Kasih (Charity)", "019-3322110", 1, "16:30", hoursAgo = 26,
            steps = listOf(
                Triple(ReservationStatus.IN_TRANSIT, "Luqman Hakim", 40L),
                Triple(ReservationStatus.COLLECTED, "Luqman Hakim", 75L)
            )
        ),
        SeedReservation(
            "EB-2207", 3, "Ravi Kumar", "012-6677889", 2, "19:00", hoursAgo = 2,
            steps = listOf(Triple(ReservationStatus.IN_TRANSIT, "Ahmad Firdaus", 50L))
        ),
        SeedReservation(
            "EB-3051", 1, "Tan Mei Ling", "016-2244668", 1, "20:30", hoursAgo = 30,
            steps = listOf(Triple(ReservationStatus.COLLECTED, "Tan Mei Ling", 60L))
        ),
        SeedReservation("EB-5530", 4, "Farah Aziz", "017-5566778", 1, "19:30", hoursAgo = 3),
        SeedReservation(
            "EB-6174", 5, "Daniel Wong", "011-10203040", 2, "18:30", hoursAgo = 20,
            steps = listOf(Triple(ReservationStatus.CANCELLED, "Daniel Wong", 15L))
        )
    )

    fun seed(db: SQLiteDatabase, helper: EcoBiteDatabaseHelper) {
        val now = System.currentTimeMillis()

        val foodIds = listings.mapIndexed { index, item ->
            helper.insertFoodItem(db, item.copy(createdAt = now - (48 - index) * HOUR))
        }

        for (seed in reservations) {
            val food = listings[seed.foodIndex]
            val createdAt = now - seed.hoursAgo * HOUR
            val recipientId = helper.getOrCreateRecipient(db, seed.recipientName, seed.recipientPhone)
            val last = seed.steps.lastOrNull()
            val finalStatus = last?.first ?: ReservationStatus.RESERVED
            val volunteer = seed.steps.lastOrNull { it.first != ReservationStatus.CANCELLED }?.second ?: ""

            val values = ContentValues().apply {
                put(COL_RES_CODE, seed.code)
                put(COL_RES_FOOD_ID, foodIds[seed.foodIndex])
                put(COL_RES_RECIPIENT_ID, recipientId)
                put(COL_RES_QTY, seed.quantity)
                put(COL_RES_TOTAL_AMOUNT, food.discountedPrice * seed.quantity)
                put(COL_RES_SCHEDULED_TIME, seed.scheduledTime)
                put(COL_RES_STATUS, finalStatus)
                put(COL_RES_VOLUNTEER, volunteer)
                put(COL_RES_CREATED_AT, createdAt)
                if (finalStatus == ReservationStatus.COLLECTED) {
                    put(COL_RES_COLLECTED_AT, createdAt + last!!.third * MINUTE)
                }
            }
            val resId = db.insertOrThrow(TABLE_RESERVATIONS, null, values)

            helper.logStatus(db, resId, ReservationStatus.RESERVED, seed.recipientName, "Pickup scheduled for ${seed.scheduledTime}", createdAt)
            for ((status, by, minutesAfter) in seed.steps) {
                val note = when (status) {
                    ReservationStatus.IN_TRANSIT -> "Collected from ${food.donorName}"
                    ReservationStatus.COLLECTED -> "Handed over to ${seed.recipientName}"
                    ReservationStatus.CANCELLED -> "Cancelled by recipient; stock returned"
                    else -> ""
                }
                helper.logStatus(db, resId, status, by, note, createdAt + minutesAfter * MINUTE)
            }
        }
    }
}
