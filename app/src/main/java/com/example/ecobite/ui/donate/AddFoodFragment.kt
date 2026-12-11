package com.example.ecobite.ui.donate

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.example.ecobite.data.local.EcoBiteDatabaseHelper
import com.example.ecobite.data.model.FoodItem
import com.example.ecobite.data.model.FoodStatus
import com.example.ecobite.databinding.FragmentAddFoodBinding
import com.example.ecobite.util.FoodImages
import com.example.ecobite.util.ListingField
import com.example.ecobite.util.ListingInput
import com.example.ecobite.util.ListingValidator
import com.example.ecobite.util.TimeUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Locale

/** Donor screen: list surplus food (Feature 1: surplus-food listing). */
class AddFoodFragment : Fragment() {

    private var _binding: FragmentAddFoodBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: EcoBiteDatabaseHelper

    /** Path of the photo picked for this listing (already copied into internal storage). */
    private var pickedPhotoPath: String? = null

    private val categories = arrayOf("Bakery", "Cooked Meals", "Groceries", "Halal", "Beverages")
    private val areas = arrayOf("Bangsar", "Cheras", "KLCC", "Ampang", "Subang Jaya", "Petaling Jaya")

    // Android photo picker: no storage permission needed.
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@registerForActivityResult
        val saved = FoodImages.saveFromUri(requireContext(), uri)
        if (saved == null) {
            Toast.makeText(requireContext(), "Couldn't read that image. Please try another photo.", Toast.LENGTH_LONG).show()
        } else {
            FoodImages.delete(pickedPhotoPath) // replace any earlier pick
            pickedPhotoPath = saved
            showPhotoPreview()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddFoodBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = EcoBiteDatabaseHelper.getInstance(requireContext())

        pickedPhotoPath = savedInstanceState?.getString(KEY_PHOTO)
        showPhotoPreview()

        setupSpinners()
        setupTimePickers()
        setupListeners()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_PHOTO, pickedPhotoPath)
    }

    private fun setupSpinners() {
        binding.spinnerCategory.adapter =
            ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, categories)
        binding.spinnerArea.adapter =
            ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, areas)
        binding.spinnerCategory.contentDescription = "Food category"
        binding.spinnerArea.contentDescription = "Collection area"
    }

    private fun setupTimePickers() {
        attachTimePicker(binding.etStartTime, binding.tilStartTime)
        attachTimePicker(binding.etEndTime, binding.tilEndTime)
    }

    private fun attachTimePicker(field: TextInputEditText, layout: TextInputLayout) {
        field.setOnClickListener {
            val current = TimeUtils.toMinutes(field.text?.toString() ?: "") ?: (17 * 60)
            TimePickerDialog(
                requireContext(),
                { _, hour, minute ->
                    field.setText(TimeUtils.format(hour, minute))
                    layout.error = null
                },
                current / 60, current % 60, true
            ).show()
        }
    }

    private fun setupListeners() {
        binding.btnPickPhoto.setOnClickListener {
            pickPhoto.launch(
                PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    .build()
            )
        }

        binding.btnRemovePhoto.setOnClickListener {
            FoodImages.delete(pickedPhotoPath)
            pickedPhotoPath = null
            showPhotoPreview()
        }

        // Quick auto-fill for the presentation demo
        binding.btnQuickFill.setOnClickListener {
            binding.etFoodTitle.setText("Afternoon Tea Surplus Box")
            binding.etDonorName.setText("Delectable Treats Café")
            binding.etDonorContact.setText("012-7654321")
            binding.spinnerCategory.setSelection(0) // Bakery
            binding.spinnerArea.setSelection(1) // Cheras
            binding.etAddress.setText("18, Jalan Cheras Hartamas, 43200 Cheras")
            binding.etOriginalPrice.setText("32.00")
            binding.etDiscountPrice.setText("9.00")
            binding.etQuantity.setText("5")
            binding.etStartTime.setText("16:00")
            binding.etEndTime.setText("18:30")
            binding.etDietary.setText("Halal-Friendly")
            binding.etDescription.setText("Assorted fruit tarts, scones with berry jam and English muffins baked today.")
            Toast.makeText(requireContext(), "Demo sample filled in", Toast.LENGTH_SHORT).show()
        }

        binding.btnSubmitListing.setOnClickListener { validateAndSubmit() }
    }

    private fun showPhotoPreview() {
        val path = pickedPhotoPath
        val bitmap = path?.let { FoodImages.load(it, 900) }
        if (bitmap != null) {
            binding.ivPhotoPreview.setImageBitmap(bitmap)
            binding.cardPhotoPreview.visibility = View.VISIBLE
            binding.btnRemovePhoto.visibility = View.VISIBLE
            binding.btnPickPhoto.text = "Change Photo"
        } else {
            binding.ivPhotoPreview.setImageDrawable(null)
            binding.cardPhotoPreview.visibility = View.GONE
            binding.btnRemovePhoto.visibility = View.GONE
            binding.btnPickPhoto.text = "Add Photo"
        }
    }

    private fun text(field: TextInputEditText): String = field.text?.toString()?.trim() ?: ""

    private fun validateAndSubmit() {
        val input = ListingInput(
            title = text(binding.etFoodTitle),
            donorName = text(binding.etDonorName),
            donorContact = text(binding.etDonorContact),
            address = text(binding.etAddress),
            originalPrice = text(binding.etOriginalPrice),
            discountPrice = text(binding.etDiscountPrice),
            quantity = text(binding.etQuantity),
            startTime = text(binding.etStartTime),
            endTime = text(binding.etEndTime),
            description = text(binding.etDescription)
        )

        val errors = ListingValidator.validate(input)
        val fieldLayouts = mapOf(
            ListingField.TITLE to binding.tilFoodTitle,
            ListingField.DONOR_NAME to binding.tilDonorName,
            ListingField.DONOR_CONTACT to binding.tilDonorContact,
            ListingField.ADDRESS to binding.tilAddress,
            ListingField.ORIGINAL_PRICE to binding.tilOriginalPrice,
            ListingField.DISCOUNT_PRICE to binding.tilDiscountPrice,
            ListingField.QUANTITY to binding.tilQuantity,
            ListingField.START_TIME to binding.tilStartTime,
            ListingField.END_TIME to binding.tilEndTime,
            ListingField.DESCRIPTION to binding.tilDescription
        )
        fieldLayouts.forEach { (field, layout) -> layout.error = errors[field] }

        if (errors.isNotEmpty()) {
            // Scroll to and focus the first problem so the user sees what to fix.
            val first = fieldLayouts[errors.keys.first()]
            first?.let { target ->
                val scroll = binding.root
                scroll.post {
                    val targetLoc = IntArray(2).also { target.getLocationInWindow(it) }
                    val scrollLoc = IntArray(2).also { scroll.getLocationInWindow(it) }
                    val margin = (24 * resources.displayMetrics.density).toInt()
                    scroll.smoothScrollTo(0, scroll.scrollY + targetLoc[1] - scrollLoc[1] - margin)
                }
            }
            Toast.makeText(
                requireContext(),
                if (errors.size == 1) "Please fix the highlighted field." else "Please fix the ${errors.size} highlighted fields.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val category = binding.spinnerCategory.selectedItem?.toString() ?: categories[0]
        val area = binding.spinnerArea.selectedItem?.toString() ?: areas[0]
        val originalPrice = input.originalPrice.toDouble()
        val discountPrice = input.discountPrice.toDouble()
        val quantity = input.quantity.toInt()
        val dietary = text(binding.etDietary).ifBlank { "Not specified" }

        val newItem = FoodItem(
            title = input.title,
            donorName = input.donorName,
            donorContact = input.donorContact,
            category = category,
            collectionArea = area,
            address = input.address,
            originalPrice = originalPrice,
            discountedPrice = discountPrice,
            quantityAvailable = quantity,
            quantityTotal = quantity,
            pickupStartTime = input.startTime,
            pickupEndTime = input.endTime,
            pickupDate = "Today",
            description = input.description,
            dietaryTag = dietary,
            imagePath = pickedPhotoPath,
            status = FoodStatus.AVAILABLE
        )

        val insertedId = dbHelper.insertFoodItem(newItem)
        if (insertedId == -1L) {
            Toast.makeText(requireContext(), "Couldn't save the listing. Please try again.", Toast.LENGTH_LONG).show()
            return
        }

        pickedPhotoPath = null // now owned by the saved listing
        val priceText = if (discountPrice <= 0) "FREE" else String.format(Locale.US, "RM %.2f (was RM %.2f)", discountPrice, originalPrice)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Listing published")
            .setMessage(
                "${input.title} is now visible to recipients and volunteers.\n\n" +
                    "Store: ${input.donorName}\n" +
                    "Area: $area\n" +
                    "Price: $priceText\n" +
                    "Quantity: $quantity bag(s)\n" +
                    "Pickup window: ${input.startTime} - ${input.endTime}"
            )
            .setPositiveButton("List another") { _, _ -> clearForm() }
            .setCancelable(false)
            .show()
    }

    private fun clearForm() {
        listOf(
            binding.etFoodTitle, binding.etDonorName, binding.etDonorContact, binding.etAddress,
            binding.etOriginalPrice, binding.etDiscountPrice, binding.etQuantity, binding.etDescription
        ).forEach { it.text?.clear() }
        binding.etStartTime.setText("17:00")
        binding.etEndTime.setText("19:00")
        binding.etDietary.setText("Halal-Certified")
        binding.spinnerCategory.setSelection(0)
        binding.spinnerArea.setSelection(0)
        pickedPhotoPath = null
        showPhotoPreview()
        binding.root.smoothScrollTo(0, 0)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_PHOTO = "picked_photo_path"
    }
}
