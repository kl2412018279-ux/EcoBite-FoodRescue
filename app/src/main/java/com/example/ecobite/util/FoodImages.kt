package com.example.ecobite.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import android.widget.ImageView
import androidx.annotation.DrawableRes
import com.example.ecobite.R
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Food photos and illustrations.
 *
 * - Donors can attach a photo from their gallery. It is resized, rotated upright and saved as a
 *   JPEG in the app's internal storage (files/food_photos/). Only the file path goes in SQLite.
 * - Listings without a photo show an illustration for their category.
 */
object FoodImages {

    private const val PHOTO_DIR = "food_photos"
    private const val MAX_SAVED_SIZE = 1280
    private const val JPEG_QUALITY = 85

    private val cache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    @DrawableRes
    fun illustrationFor(category: String): Int = when (category.lowercase()) {
        "bakery" -> R.drawable.img_food_bakery
        "cooked meals" -> R.drawable.img_food_meals
        "groceries" -> R.drawable.img_food_groceries
        "halal" -> R.drawable.img_food_halal
        "beverages" -> R.drawable.img_food_beverages
        else -> R.drawable.img_food_meals
    }

    /**
     * Shows the listing's photo in [target] if it has one, otherwise the category illustration.
     * Returns true if a photo was shown.
     */
    fun show(target: ImageView, imagePath: String?, category: String, targetWidthPx: Int = 720): Boolean {
        val bitmap = imagePath?.let { load(it, targetWidthPx) }
        return if (bitmap != null) {
            target.scaleType = ImageView.ScaleType.CENTER_CROP
            target.setImageBitmap(bitmap)
            true
        } else {
            target.scaleType = ImageView.ScaleType.FIT_CENTER
            target.setImageResource(illustrationFor(category))
            false
        }
    }

    /** Decodes a saved photo, scaled down to roughly [targetWidthPx]. Returns null if the file is missing. */
    fun load(path: String, targetWidthPx: Int): Bitmap? {
        val key = "$path@$targetWidthPx"
        cache.get(key)?.let { return it }

        val file = File(path)
        if (!file.exists()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, targetWidthPx)
        }
        val bitmap = BitmapFactory.decodeFile(path, options) ?: return null
        cache.put(key, bitmap)
        return bitmap
    }

    /**
     * Copies the picked image into internal storage. Returns the saved file's absolute path,
     * or null if the image could not be read.
     */
    fun saveFromUri(context: Context, uri: Uri): String? = try {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            null
        } else {
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(longest, MAX_SAVED_SIZE) }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }

            if (decoded == null) {
                null
            } else {
                val rotation = resolver.openInputStream(uri)?.use { readRotation(it) } ?: 0
                val upright = scaleAndRotate(decoded, MAX_SAVED_SIZE, rotation)

                val dir = File(context.filesDir, PHOTO_DIR).apply { mkdirs() }
                val file = File(dir, "food_${UUID.randomUUID()}.jpg")
                FileOutputStream(file).use { out -> upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out) }
                file.absolutePath
            }
        }
    } catch (e: Exception) {
        null
    }

    /** Deletes a photo that was picked but never saved with a listing. */
    fun delete(path: String?) {
        if (path != null) File(path).delete()
    }

    private fun sampleSizeFor(sourcePx: Int, targetPx: Int): Int {
        var sample = 1
        while (sourcePx / (sample * 2) >= targetPx) sample *= 2
        return sample
    }

    private fun readRotation(stream: java.io.InputStream): Int =
        when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

    private fun scaleAndRotate(source: Bitmap, maxSize: Int, rotation: Int): Bitmap {
        val longest = maxOf(source.width, source.height)
        val scale = if (longest > maxSize) maxSize.toFloat() / longest else 1f
        if (scale == 1f && rotation == 0) return source
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postRotate(rotation.toFloat())
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }
}
