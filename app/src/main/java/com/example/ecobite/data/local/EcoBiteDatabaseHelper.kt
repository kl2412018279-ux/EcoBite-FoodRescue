package com.example.ecobite.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.ecobite.data.model.DonationSummary
import com.example.ecobite.data.model.FoodItem
import com.example.ecobite.data.model.FoodStatus
import com.example.ecobite.data.model.Reservation
import com.example.ecobite.data.model.ReservationStatus
import com.example.ecobite.data.model.ReserveResult
import com.example.ecobite.data.model.StatusUpdate
import java.util.Random

/**
 * Internal storage for EcoBite: a single SQLite database (ecobite_rescue.db) in the app's
 * private data folder.
 *
 * Tables (see README for the ERD):
 *   donors          1 ──< food_items
 *   food_items      1 ──< reservations
 *   recipients      1 ──< reservations
 *   reservations    1 ──< status_updates   (tracking timeline)
 *
 * Use [getInstance] so the whole app shares one connection.
 */
class EcoBiteDatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "ecobite_rescue.db"
        const val DATABASE_VERSION = 2

        // donors
        const val TABLE_DONORS = "donors"
        const val COL_DONOR_ID = "id"
        const val COL_DONOR_NAME = "name"
        const val COL_DONOR_CONTACT = "contact"
        const val COL_DONOR_CREATED_AT = "created_at"

        // recipients
        const val TABLE_RECIPIENTS = "recipients"
        const val COL_RECIPIENT_ID = "id"
        const val COL_RECIPIENT_NAME = "name"
        const val COL_RECIPIENT_PHONE = "phone"
        const val COL_RECIPIENT_CREATED_AT = "created_at"

        // food_items
        const val TABLE_FOOD = "food_items"
        const val COL_FOOD_ID = "id"
        const val COL_FOOD_DONOR_ID = "donor_id"
        const val COL_FOOD_TITLE = "title"
        const val COL_FOOD_CATEGORY = "category"
        const val COL_FOOD_AREA = "collection_area"
        const val COL_FOOD_ADDRESS = "address"
        const val COL_FOOD_ORIGINAL_PRICE = "original_price"
        const val COL_FOOD_DISCOUNT_PRICE = "discounted_price"
        const val COL_FOOD_QTY_AVAILABLE = "quantity_available"
        const val COL_FOOD_QTY_TOTAL = "quantity_total"
        const val COL_FOOD_START_TIME = "pickup_start_time"
        const val COL_FOOD_END_TIME = "pickup_end_time"
        const val COL_FOOD_DATE = "pickup_date"
        const val COL_FOOD_DESC = "description"
        const val COL_FOOD_DIETARY = "dietary_tag"
        const val COL_FOOD_IMAGE_PATH = "image_path"
        const val COL_FOOD_STATUS = "status"
        const val COL_FOOD_CREATED_AT = "created_at"

        // reservations
        const val TABLE_RESERVATIONS = "reservations"
        const val COL_RES_ID = "id"
        const val COL_RES_CODE = "reservation_code"
        const val COL_RES_FOOD_ID = "food_id"
        const val COL_RES_RECIPIENT_ID = "recipient_id"
        const val COL_RES_QTY = "quantity"
        const val COL_RES_TOTAL_AMOUNT = "total_amount"
        const val COL_RES_SCHEDULED_TIME = "scheduled_pickup_time"
        const val COL_RES_STATUS = "status"
        const val COL_RES_VOLUNTEER = "volunteer_collector"
        const val COL_RES_CREATED_AT = "created_at"
        const val COL_RES_COLLECTED_AT = "collected_at"

        // status_updates
        const val TABLE_STATUS = "status_updates"
        const val COL_STATUS_ID = "id"
        const val COL_STATUS_RES_ID = "reservation_id"
        const val COL_STATUS_VALUE = "status"
        const val COL_STATUS_BY = "updated_by"
        const val COL_STATUS_NOTE = "note"
        const val COL_STATUS_AT = "updated_at"

        private const val HOUR_MS = 3_600_000L

        @Volatile
        private var instance: EcoBiteDatabaseHelper? = null

        fun getInstance(context: Context): EcoBiteDatabaseHelper =
            instance ?: synchronized(this) {
                instance ?: EcoBiteDatabaseHelper(context).also { instance = it }
            }

        /** SELECT used for every food read: food columns plus the donor's name and contact. */
        private val FOOD_SELECT = """
            SELECT f.*, d.$COL_DONOR_NAME AS donor_name, d.$COL_DONOR_CONTACT AS donor_contact
            FROM $TABLE_FOOD f
            JOIN $TABLE_DONORS d ON d.$COL_DONOR_ID = f.$COL_FOOD_DONOR_ID
        """.trimIndent()

        /** SELECT used for every reservation read: reservation columns plus food, donor and recipient details. */
        private val RESERVATION_SELECT = """
            SELECT r.*,
                   f.$COL_FOOD_TITLE AS food_title,
                   f.$COL_FOOD_AREA AS collection_area,
                   f.$COL_FOOD_ADDRESS AS address,
                   f.$COL_FOOD_START_TIME AS pickup_start_time,
                   f.$COL_FOOD_END_TIME AS pickup_end_time,
                   f.$COL_FOOD_ORIGINAL_PRICE AS unit_original_price,
                   d.$COL_DONOR_NAME AS donor_name,
                   p.$COL_RECIPIENT_NAME AS recipient_name,
                   p.$COL_RECIPIENT_PHONE AS recipient_phone
            FROM $TABLE_RESERVATIONS r
            JOIN $TABLE_FOOD f ON f.$COL_FOOD_ID = r.$COL_RES_FOOD_ID
            JOIN $TABLE_DONORS d ON d.$COL_DONOR_ID = f.$COL_FOOD_DONOR_ID
            JOIN $TABLE_RECIPIENTS p ON p.$COL_RECIPIENT_ID = r.$COL_RES_RECIPIENT_ID
        """.trimIndent()
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_DONORS (
                $COL_DONOR_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_DONOR_NAME TEXT NOT NULL,
                $COL_DONOR_CONTACT TEXT NOT NULL,
                $COL_DONOR_CREATED_AT INTEGER NOT NULL,
                UNIQUE ($COL_DONOR_NAME, $COL_DONOR_CONTACT)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_RECIPIENTS (
                $COL_RECIPIENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_RECIPIENT_NAME TEXT NOT NULL,
                $COL_RECIPIENT_PHONE TEXT NOT NULL UNIQUE,
                $COL_RECIPIENT_CREATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_FOOD (
                $COL_FOOD_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_FOOD_DONOR_ID INTEGER NOT NULL REFERENCES $TABLE_DONORS($COL_DONOR_ID),
                $COL_FOOD_TITLE TEXT NOT NULL,
                $COL_FOOD_CATEGORY TEXT NOT NULL,
                $COL_FOOD_AREA TEXT NOT NULL,
                $COL_FOOD_ADDRESS TEXT NOT NULL,
                $COL_FOOD_ORIGINAL_PRICE REAL NOT NULL CHECK ($COL_FOOD_ORIGINAL_PRICE > 0),
                $COL_FOOD_DISCOUNT_PRICE REAL NOT NULL CHECK ($COL_FOOD_DISCOUNT_PRICE >= 0),
                $COL_FOOD_QTY_AVAILABLE INTEGER NOT NULL CHECK ($COL_FOOD_QTY_AVAILABLE >= 0),
                $COL_FOOD_QTY_TOTAL INTEGER NOT NULL CHECK ($COL_FOOD_QTY_TOTAL > 0),
                $COL_FOOD_START_TIME TEXT NOT NULL,
                $COL_FOOD_END_TIME TEXT NOT NULL,
                $COL_FOOD_DATE TEXT NOT NULL,
                $COL_FOOD_DESC TEXT NOT NULL,
                $COL_FOOD_DIETARY TEXT NOT NULL,
                $COL_FOOD_IMAGE_PATH TEXT,
                $COL_FOOD_STATUS TEXT NOT NULL,
                $COL_FOOD_CREATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_RESERVATIONS (
                $COL_RES_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_RES_CODE TEXT NOT NULL UNIQUE,
                $COL_RES_FOOD_ID INTEGER NOT NULL REFERENCES $TABLE_FOOD($COL_FOOD_ID),
                $COL_RES_RECIPIENT_ID INTEGER NOT NULL REFERENCES $TABLE_RECIPIENTS($COL_RECIPIENT_ID),
                $COL_RES_QTY INTEGER NOT NULL CHECK ($COL_RES_QTY > 0),
                $COL_RES_TOTAL_AMOUNT REAL NOT NULL,
                $COL_RES_SCHEDULED_TIME TEXT NOT NULL,
                $COL_RES_STATUS TEXT NOT NULL,
                $COL_RES_VOLUNTEER TEXT,
                $COL_RES_CREATED_AT INTEGER NOT NULL,
                $COL_RES_COLLECTED_AT INTEGER
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_STATUS (
                $COL_STATUS_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_STATUS_RES_ID INTEGER NOT NULL REFERENCES $TABLE_RESERVATIONS($COL_RES_ID) ON DELETE CASCADE,
                $COL_STATUS_VALUE TEXT NOT NULL,
                $COL_STATUS_BY TEXT NOT NULL,
                $COL_STATUS_NOTE TEXT,
                $COL_STATUS_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX idx_food_category ON $TABLE_FOOD($COL_FOOD_CATEGORY)")
        db.execSQL("CREATE INDEX idx_food_area ON $TABLE_FOOD($COL_FOOD_AREA)")
        db.execSQL("CREATE INDEX idx_res_food ON $TABLE_RESERVATIONS($COL_RES_FOOD_ID)")
        db.execSQL("CREATE INDEX idx_status_res ON $TABLE_STATUS($COL_STATUS_RES_ID)")

        SampleData.seed(db, this)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 kept donor/recipient details inside food_items/reservations. The schema changed
        // completely, so for this prototype we rebuild the database with fresh sample data.
        db.execSQL("DROP TABLE IF EXISTS $TABLE_STATUS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RESERVATIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_FOOD")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RECIPIENTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_DONORS")
        onCreate(db)
    }

    // ------------------------------------------------------------------------------------------
    // Donors & recipients
    // ------------------------------------------------------------------------------------------

    /** Returns the id of the donor with this name + contact, creating the donor if needed. */
    internal fun getOrCreateDonor(db: SQLiteDatabase, name: String, contact: String): Long {
        db.query(
            TABLE_DONORS, arrayOf(COL_DONOR_ID),
            "$COL_DONOR_NAME = ? AND $COL_DONOR_CONTACT = ?", arrayOf(name, contact),
            null, null, null
        ).use { if (it.moveToFirst()) return it.getLong(0) }

        val values = ContentValues().apply {
            put(COL_DONOR_NAME, name)
            put(COL_DONOR_CONTACT, contact)
            put(COL_DONOR_CREATED_AT, System.currentTimeMillis())
        }
        return db.insertOrThrow(TABLE_DONORS, null, values)
    }

    /** Returns the id of the recipient with this phone number (updating their name), creating them if needed. */
    internal fun getOrCreateRecipient(db: SQLiteDatabase, name: String, phone: String): Long {
        db.query(
            TABLE_RECIPIENTS, arrayOf(COL_RECIPIENT_ID),
            "$COL_RECIPIENT_PHONE = ?", arrayOf(phone),
            null, null, null
        ).use {
            if (it.moveToFirst()) {
                val id = it.getLong(0)
                db.update(
                    TABLE_RECIPIENTS, ContentValues().apply { put(COL_RECIPIENT_NAME, name) },
                    "$COL_RECIPIENT_ID = ?", arrayOf(id.toString())
                )
                return id
            }
        }

        val values = ContentValues().apply {
            put(COL_RECIPIENT_NAME, name)
            put(COL_RECIPIENT_PHONE, phone)
            put(COL_RECIPIENT_CREATED_AT, System.currentTimeMillis())
        }
        return db.insertOrThrow(TABLE_RECIPIENTS, null, values)
    }

    // ------------------------------------------------------------------------------------------
    // Food listings
    // ------------------------------------------------------------------------------------------

    /** Saves a new listing (and its donor, if new). Returns the new food id, or -1 on failure. */
    fun insertFoodItem(item: FoodItem): Long {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val id = insertFoodItem(db, item)
            db.setTransactionSuccessful()
            return id
        } catch (e: Exception) {
            return -1L
        } finally {
            db.endTransaction()
        }
    }

    internal fun insertFoodItem(db: SQLiteDatabase, item: FoodItem): Long {
        val donorId = getOrCreateDonor(db, item.donorName, item.donorContact)
        val values = ContentValues().apply {
            put(COL_FOOD_DONOR_ID, donorId)
            put(COL_FOOD_TITLE, item.title)
            put(COL_FOOD_CATEGORY, item.category)
            put(COL_FOOD_AREA, item.collectionArea)
            put(COL_FOOD_ADDRESS, item.address)
            put(COL_FOOD_ORIGINAL_PRICE, item.originalPrice)
            put(COL_FOOD_DISCOUNT_PRICE, item.discountedPrice)
            put(COL_FOOD_QTY_AVAILABLE, item.quantityAvailable)
            put(COL_FOOD_QTY_TOTAL, item.quantityTotal)
            put(COL_FOOD_START_TIME, item.pickupStartTime)
            put(COL_FOOD_END_TIME, item.pickupEndTime)
            put(COL_FOOD_DATE, item.pickupDate)
            put(COL_FOOD_DESC, item.description)
            put(COL_FOOD_DIETARY, item.dietaryTag)
            put(COL_FOOD_IMAGE_PATH, item.imagePath)
            put(COL_FOOD_STATUS, item.status)
            put(COL_FOOD_CREATED_AT, item.createdAt)
        }
        return db.insertOrThrow(TABLE_FOOD, null, values)
    }

    fun getAllFoodItems(): List<FoodItem> = searchAndFilterFoodItems(null, null, null)

    /**
     * Search by keyword (title, donor or description) and filter by category and collection area.
     * Listings that can still be reserved are shown first.
     */
    fun searchAndFilterFoodItems(query: String?, category: String?, area: String?): List<FoodItem> {
        val where = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (!query.isNullOrBlank()) {
            where.add("(f.$COL_FOOD_TITLE LIKE ? OR d.$COL_DONOR_NAME LIKE ? OR f.$COL_FOOD_DESC LIKE ?)")
            val wildcard = "%${query.trim()}%"
            repeat(3) { args.add(wildcard) }
        }
        if (!category.isNullOrBlank() && !category.equals("All", ignoreCase = true)) {
            where.add("f.$COL_FOOD_CATEGORY = ?")
            args.add(category)
        }
        if (!area.isNullOrBlank() && !area.equals("All Areas", ignoreCase = true)) {
            where.add("f.$COL_FOOD_AREA = ?")
            args.add(area)
        }

        val sql = buildString {
            append(FOOD_SELECT)
            if (where.isNotEmpty()) append(" WHERE ").append(where.joinToString(" AND "))
            append(" ORDER BY (f.$COL_FOOD_QTY_AVAILABLE > 0) DESC, f.$COL_FOOD_ID DESC")
        }

        return readableDatabase.rawQuery(sql, args.toTypedArray()).use { c ->
            buildList { while (c.moveToNext()) add(cursorToFoodItem(c)) }
        }
    }

    fun getFoodItemById(id: Long): FoodItem? =
        readableDatabase.rawQuery("$FOOD_SELECT WHERE f.$COL_FOOD_ID = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) cursorToFoodItem(c) else null
        }

    /** Every listing with how many bags were collected and how many are still active. For donor history. */
    fun getDonationHistory(): List<DonationSummary> {
        val sql = """
            SELECT f.*, d.$COL_DONOR_NAME AS donor_name, d.$COL_DONOR_CONTACT AS donor_contact,
                   COALESCE((SELECT SUM(r.$COL_RES_QTY) FROM $TABLE_RESERVATIONS r
                             WHERE r.$COL_RES_FOOD_ID = f.$COL_FOOD_ID AND r.$COL_RES_STATUS = ?), 0) AS collected_qty,
                   COALESCE((SELECT SUM(r.$COL_RES_QTY) FROM $TABLE_RESERVATIONS r
                             WHERE r.$COL_RES_FOOD_ID = f.$COL_FOOD_ID AND r.$COL_RES_STATUS IN (?, ?)), 0) AS active_qty
            FROM $TABLE_FOOD f
            JOIN $TABLE_DONORS d ON d.$COL_DONOR_ID = f.$COL_FOOD_DONOR_ID
            ORDER BY f.$COL_FOOD_ID DESC
        """.trimIndent()
        val args = arrayOf(ReservationStatus.COLLECTED, ReservationStatus.RESERVED, ReservationStatus.IN_TRANSIT)
        return readableDatabase.rawQuery(sql, args).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        DonationSummary(
                            item = cursorToFoodItem(c),
                            collectedQuantity = c.getInt(c.getColumnIndexOrThrow("collected_qty")),
                            activeQuantity = c.getInt(c.getColumnIndexOrThrow("active_qty"))
                        )
                    )
                }
            }
        }
    }

    /** Adds [delta] bags to a listing's stock (negative to take away) and updates its status. */
    private fun adjustFoodStock(db: SQLiteDatabase, foodId: Long, delta: Int) {
        db.execSQL(
            """
            UPDATE $TABLE_FOOD
            SET $COL_FOOD_QTY_AVAILABLE = MIN($COL_FOOD_QTY_TOTAL, MAX(0, $COL_FOOD_QTY_AVAILABLE + ?))
            WHERE $COL_FOOD_ID = ?
            """.trimIndent(),
            arrayOf<Any>(delta, foodId)
        )
        db.execSQL(
            """
            UPDATE $TABLE_FOOD
            SET $COL_FOOD_STATUS = CASE WHEN $COL_FOOD_QTY_AVAILABLE > 0 THEN ? ELSE ? END
            WHERE $COL_FOOD_ID = ?
            """.trimIndent(),
            arrayOf<Any>(FoodStatus.AVAILABLE, FoodStatus.FULLY_RESERVED, foodId)
        )
    }

    // ------------------------------------------------------------------------------------------
    // Reservations
    // ------------------------------------------------------------------------------------------

    /** A reservation code like "EB-4821" that is not already used. */
    private fun generateUniqueCode(db: SQLiteDatabase): String {
        val random = Random()
        repeat(50) {
            val code = "EB-${random.nextInt(9000) + 1000}"
            val exists = db.query(
                TABLE_RESERVATIONS, arrayOf(COL_RES_ID), "$COL_RES_CODE = ?", arrayOf(code),
                null, null, null
            ).use { it.moveToFirst() }
            if (!exists) return code
        }
        // Practically unreachable; fall back to a longer, time-based code.
        return "EB-" + (System.currentTimeMillis() % 1_000_000).toString().padStart(6, '0')
    }

    /**
     * Reserves food in one transaction: checks stock, saves the recipient, creates the
     * reservation with a unique code, takes the bags out of stock and logs the first status.
     */
    fun createReservation(reservation: Reservation): ReserveResult {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val available = db.query(
                TABLE_FOOD, arrayOf(COL_FOOD_QTY_AVAILABLE), "$COL_FOOD_ID = ?",
                arrayOf(reservation.foodId.toString()), null, null, null
            ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

            if (available < reservation.quantity) {
                return ReserveResult.NotEnoughStock(available)
            }

            val recipientId = getOrCreateRecipient(db, reservation.recipientName, reservation.recipientPhone)
            val code = generateUniqueCode(db)
            val values = ContentValues().apply {
                put(COL_RES_CODE, code)
                put(COL_RES_FOOD_ID, reservation.foodId)
                put(COL_RES_RECIPIENT_ID, recipientId)
                put(COL_RES_QTY, reservation.quantity)
                put(COL_RES_TOTAL_AMOUNT, reservation.totalAmount)
                put(COL_RES_SCHEDULED_TIME, reservation.scheduledPickupTime)
                put(COL_RES_STATUS, ReservationStatus.RESERVED)
                put(COL_RES_VOLUNTEER, "")
                put(COL_RES_CREATED_AT, reservation.createdAt)
            }
            val id = db.insertOrThrow(TABLE_RESERVATIONS, null, values)
            adjustFoodStock(db, reservation.foodId, -reservation.quantity)
            logStatus(db, id, ReservationStatus.RESERVED, reservation.recipientName, "Pickup scheduled for ${reservation.scheduledPickupTime}")

            db.setTransactionSuccessful()
            return ReserveResult.Success(id, code)
        } catch (e: Exception) {
            return ReserveResult.Failed
        } finally {
            db.endTransaction()
        }
    }

    fun getAllReservations(): List<Reservation> = queryReservations(null, emptyArray())

    fun getReservationById(id: Long): Reservation? =
        queryReservations("r.$COL_RES_ID = ?", arrayOf(id.toString())).firstOrNull()

    fun getActiveReservations(): List<Reservation> =
        queryReservations("r.$COL_RES_STATUS IN (?, ?)", arrayOf(ReservationStatus.RESERVED, ReservationStatus.IN_TRANSIT))

    fun getReservationsByStatus(vararg statuses: String): List<Reservation> {
        if (statuses.isEmpty()) return getAllReservations()
        val placeholders = statuses.joinToString(",") { "?" }
        return queryReservations("r.$COL_RES_STATUS IN ($placeholders)", arrayOf(*statuses))
    }

    private fun queryReservations(where: String?, args: Array<String>): List<Reservation> {
        val sql = buildString {
            append(RESERVATION_SELECT)
            if (where != null) append(" WHERE ").append(where)
            append(" ORDER BY r.$COL_RES_ID DESC")
        }
        return readableDatabase.rawQuery(sql, args).use { c ->
            buildList { while (c.moveToNext()) add(cursorToReservation(c)) }
        }
    }

    /**
     * Moves a reservation to [newStatus] if that step is allowed (see [ReservationStatus.canMoveTo]),
     * records who did it in the timeline, and returns stock to the listing when cancelled.
     * Returns false if the reservation doesn't exist or the step isn't allowed.
     */
    fun updateReservationStatus(id: Long, newStatus: String, updatedBy: String, note: String = ""): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val current = db.query(
                TABLE_RESERVATIONS, arrayOf(COL_RES_STATUS, COL_RES_FOOD_ID, COL_RES_QTY),
                "$COL_RES_ID = ?", arrayOf(id.toString()), null, null, null
            ).use { if (it.moveToFirst()) Triple(it.getString(0), it.getLong(1), it.getInt(2)) else null }
                ?: return false

            val (oldStatus, foodId, qty) = current
            if (!ReservationStatus.canMoveTo(oldStatus, newStatus)) return false

            val values = ContentValues().apply {
                put(COL_RES_STATUS, newStatus)
                if (newStatus == ReservationStatus.IN_TRANSIT || newStatus == ReservationStatus.COLLECTED) {
                    put(COL_RES_VOLUNTEER, updatedBy)
                }
                if (newStatus == ReservationStatus.COLLECTED) {
                    put(COL_RES_COLLECTED_AT, System.currentTimeMillis())
                }
            }
            db.update(TABLE_RESERVATIONS, values, "$COL_RES_ID = ?", arrayOf(id.toString()))

            if (newStatus == ReservationStatus.CANCELLED) {
                adjustFoodStock(db, foodId, qty)
            }
            logStatus(db, id, newStatus, updatedBy, note)

            db.setTransactionSuccessful()
            return true
        } catch (e: Exception) {
            return false
        } finally {
            db.endTransaction()
        }
    }

    // ------------------------------------------------------------------------------------------
    // Status timeline
    // ------------------------------------------------------------------------------------------

    internal fun logStatus(db: SQLiteDatabase, reservationId: Long, status: String, by: String, note: String, at: Long = System.currentTimeMillis()) {
        val values = ContentValues().apply {
            put(COL_STATUS_RES_ID, reservationId)
            put(COL_STATUS_VALUE, status)
            put(COL_STATUS_BY, by)
            put(COL_STATUS_NOTE, note)
            put(COL_STATUS_AT, at)
        }
        db.insertOrThrow(TABLE_STATUS, null, values)
    }

    fun getStatusTimeline(reservationId: Long): List<StatusUpdate> =
        readableDatabase.query(
            TABLE_STATUS, null, "$COL_STATUS_RES_ID = ?", arrayOf(reservationId.toString()),
            null, null, "$COL_STATUS_AT ASC, $COL_STATUS_ID ASC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StatusUpdate(
                            id = c.getLong(c.getColumnIndexOrThrow(COL_STATUS_ID)),
                            reservationId = c.getLong(c.getColumnIndexOrThrow(COL_STATUS_RES_ID)),
                            status = c.getString(c.getColumnIndexOrThrow(COL_STATUS_VALUE)),
                            updatedBy = c.getString(c.getColumnIndexOrThrow(COL_STATUS_BY)),
                            note = c.getString(c.getColumnIndexOrThrow(COL_STATUS_NOTE)) ?: "",
                            updatedAt = c.getLong(c.getColumnIndexOrThrow(COL_STATUS_AT))
                        )
                    )
                }
            }
        }

    // ------------------------------------------------------------------------------------------
    // Cursor mapping
    // ------------------------------------------------------------------------------------------

    private fun cursorToFoodItem(c: Cursor): FoodItem {
        val imageIdx = c.getColumnIndexOrThrow(COL_FOOD_IMAGE_PATH)
        return FoodItem(
            id = c.getLong(c.getColumnIndexOrThrow(COL_FOOD_ID)),
            donorId = c.getLong(c.getColumnIndexOrThrow(COL_FOOD_DONOR_ID)),
            title = c.getString(c.getColumnIndexOrThrow(COL_FOOD_TITLE)),
            donorName = c.getString(c.getColumnIndexOrThrow("donor_name")),
            donorContact = c.getString(c.getColumnIndexOrThrow("donor_contact")),
            category = c.getString(c.getColumnIndexOrThrow(COL_FOOD_CATEGORY)),
            collectionArea = c.getString(c.getColumnIndexOrThrow(COL_FOOD_AREA)),
            address = c.getString(c.getColumnIndexOrThrow(COL_FOOD_ADDRESS)),
            originalPrice = c.getDouble(c.getColumnIndexOrThrow(COL_FOOD_ORIGINAL_PRICE)),
            discountedPrice = c.getDouble(c.getColumnIndexOrThrow(COL_FOOD_DISCOUNT_PRICE)),
            quantityAvailable = c.getInt(c.getColumnIndexOrThrow(COL_FOOD_QTY_AVAILABLE)),
            quantityTotal = c.getInt(c.getColumnIndexOrThrow(COL_FOOD_QTY_TOTAL)),
            pickupStartTime = c.getString(c.getColumnIndexOrThrow(COL_FOOD_START_TIME)),
            pickupEndTime = c.getString(c.getColumnIndexOrThrow(COL_FOOD_END_TIME)),
            pickupDate = c.getString(c.getColumnIndexOrThrow(COL_FOOD_DATE)),
            description = c.getString(c.getColumnIndexOrThrow(COL_FOOD_DESC)),
            dietaryTag = c.getString(c.getColumnIndexOrThrow(COL_FOOD_DIETARY)),
            imagePath = if (c.isNull(imageIdx)) null else c.getString(imageIdx),
            status = c.getString(c.getColumnIndexOrThrow(COL_FOOD_STATUS)),
            createdAt = c.getLong(c.getColumnIndexOrThrow(COL_FOOD_CREATED_AT))
        )
    }

    private fun cursorToReservation(c: Cursor): Reservation {
        val collectedIdx = c.getColumnIndexOrThrow(COL_RES_COLLECTED_AT)
        val volunteerIdx = c.getColumnIndexOrThrow(COL_RES_VOLUNTEER)
        val start = c.getString(c.getColumnIndexOrThrow("pickup_start_time"))
        val end = c.getString(c.getColumnIndexOrThrow("pickup_end_time"))
        return Reservation(
            id = c.getLong(c.getColumnIndexOrThrow(COL_RES_ID)),
            reservationCode = c.getString(c.getColumnIndexOrThrow(COL_RES_CODE)),
            foodId = c.getLong(c.getColumnIndexOrThrow(COL_RES_FOOD_ID)),
            recipientId = c.getLong(c.getColumnIndexOrThrow(COL_RES_RECIPIENT_ID)),
            foodTitle = c.getString(c.getColumnIndexOrThrow("food_title")),
            donorName = c.getString(c.getColumnIndexOrThrow("donor_name")),
            recipientName = c.getString(c.getColumnIndexOrThrow("recipient_name")),
            recipientPhone = c.getString(c.getColumnIndexOrThrow("recipient_phone")),
            quantity = c.getInt(c.getColumnIndexOrThrow(COL_RES_QTY)),
            totalAmount = c.getDouble(c.getColumnIndexOrThrow(COL_RES_TOTAL_AMOUNT)),
            unitOriginalPrice = c.getDouble(c.getColumnIndexOrThrow("unit_original_price")),
            scheduledPickupTime = c.getString(c.getColumnIndexOrThrow(COL_RES_SCHEDULED_TIME)),
            pickupWindow = "$start - $end",
            status = c.getString(c.getColumnIndexOrThrow(COL_RES_STATUS)),
            collectionArea = c.getString(c.getColumnIndexOrThrow("collection_area")),
            address = c.getString(c.getColumnIndexOrThrow("address")),
            volunteerCollector = if (c.isNull(volunteerIdx)) "" else c.getString(volunteerIdx),
            createdAt = c.getLong(c.getColumnIndexOrThrow(COL_RES_CREATED_AT)),
            collectedAt = if (c.isNull(collectedIdx)) null else c.getLong(collectedIdx)
        )
    }
}
