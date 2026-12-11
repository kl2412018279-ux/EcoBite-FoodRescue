package com.example.ecobite.ui.explore

import android.app.TimePickerDialog
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ecobite.R
import com.example.ecobite.data.local.EcoBiteDatabaseHelper
import com.example.ecobite.data.model.FoodItem
import com.example.ecobite.data.model.Reservation
import com.example.ecobite.data.model.ReserveResult
import com.example.ecobite.util.FoodImages
import com.example.ecobite.util.ReservationField
import com.example.ecobite.util.ReservationValidator
import com.example.ecobite.util.TimeUtils
import com.example.ecobite.databinding.DialogReserveFoodBinding
import com.example.ecobite.databinding.FragmentExploreBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale

/** Recipient screen: browse, search/filter (Feature 2), reserve (Feature 3) and schedule pickup (Feature 4). */
class ExploreFragment : Fragment() {

    private var _binding: FragmentExploreBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: EcoBiteDatabaseHelper
    private lateinit var adapter: FoodAdapter

    private var currentCategory = "All"
    private var currentArea = "All Areas"
    private var currentQuery = ""

    private val availableAreas = arrayOf(
        "All Areas",
        "Bangsar",
        "Cheras",
        "KLCC",
        "Ampang",
        "Subang Jaya",
        "Petaling Jaya"
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExploreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = EcoBiteDatabaseHelper.getInstance(requireContext())

        setupRecyclerView()
        setupCategoryChips()
        setupAreaFilter()
        setupSearch()
        setupResetButton()

        loadFoodItems()
    }

    private fun setupRecyclerView() {
        adapter = FoodAdapter(
            items = emptyList(),
            onItemClick = { item -> showReserveDialog(item) },
            onReserveClick = { item -> showReserveDialog(item) }
        )
        binding.rvFoodList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvFoodList.adapter = adapter
    }

    private fun setupCategoryChips() {
        binding.chipGroupCategories.setOnCheckedStateChangeListener { _, checkedIds ->
            currentCategory = when {
                checkedIds.contains(R.id.chipBakery) -> "Bakery"
                checkedIds.contains(R.id.chipMeals) -> "Cooked Meals"
                checkedIds.contains(R.id.chipHalal) -> "Halal"
                checkedIds.contains(R.id.chipGroceries) -> "Groceries"
                checkedIds.contains(R.id.chipBeverages) -> "Beverages"
                else -> "All"
            }
            loadFoodItems()
        }
    }

    private fun setupAreaFilter() {
        binding.btnAreaFilter.setOnClickListener {
            val currentIndex = availableAreas.indexOf(currentArea).coerceAtLeast(0)
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Filter by Collection Area")
                .setSingleChoiceItems(availableAreas, currentIndex) { dialog, which ->
                    currentArea = availableAreas[which]
                    binding.btnAreaFilter.text = currentArea
                    binding.tvActiveAreaIndicator.text = currentArea
                    dialog.dismiss()
                    loadFoodItems()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun setupSearch() {
        binding.etSearchQuery.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentQuery = s?.toString()?.trim() ?: ""
                loadFoodItems()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupResetButton() {
        binding.btnResetFilters.setOnClickListener {
            currentCategory = "All"
            currentArea = "All Areas"
            currentQuery = ""
            binding.etSearchQuery.setText("")
            binding.chipAll.isChecked = true
            binding.btnAreaFilter.text = "All Areas"
            binding.tvActiveAreaIndicator.text = "Klang Valley"
            loadFoodItems()
        }
    }

    fun loadFoodItems() {
        val items = dbHelper.searchAndFilterFoodItems(
            query = currentQuery,
            category = currentCategory,
            area = currentArea
        )

        adapter.updateData(items)
        val reservable = items.count { it.isReservable }
        binding.tvListingsCount.text = "${items.size} listing(s) • $reservable open for reservation"

        if (items.isEmpty()) {
            binding.rvFoodList.visibility = View.GONE
            binding.layoutEmptyState.visibility = View.VISIBLE
        } else {
            binding.rvFoodList.visibility = View.VISIBLE
            binding.layoutEmptyState.visibility = View.GONE
        }
    }

    private fun showReserveDialog(item: FoodItem) {
        // Re-read from the database so we never show stale stock.
        val fresh = dbHelper.getFoodItemById(item.id) ?: item
        if (!fresh.isReservable) {
            Toast.makeText(requireContext(), "Sorry, every bag of this listing has been reserved.", Toast.LENGTH_SHORT).show()
            loadFoodItems()
            return
        }

        val dialogBinding = DialogReserveFoodBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        FoodImages.show(dialogBinding.ivDialogFoodImage, fresh.imagePath, fresh.category, 600)
        dialogBinding.tvDialogFoodTitle.text = fresh.title
        dialogBinding.tvDialogDonorName.text = "${fresh.donorName} • ${fresh.donorContact}"
        dialogBinding.tvDialogFoodDesc.text = fresh.description
        dialogBinding.tvDialogAddress.text = "${fresh.address} (${fresh.collectionArea})"
        dialogBinding.tvDialogWindow.text = "Collection window: ${fresh.pickupWindow}"
        dialogBinding.tvDialogAvailableStock.text = "${fresh.quantityAvailable} bag(s) available"

        // Remember the last recipient on this phone so they don't retype their details.
        val prefs = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        dialogBinding.etRecipientName.setText(prefs.getString(KEY_LAST_NAME, ""))
        dialogBinding.etRecipientPhone.setText(prefs.getString(KEY_LAST_PHONE, ""))
        dialogBinding.etScheduledPickupTime.setText(fresh.pickupStartTime)

        var selectedQty = 1
        val maxQty = fresh.quantityAvailable

        fun updateQuantityAndPrice() {
            dialogBinding.tvSelectedQty.text = selectedQty.toString()
            dialogBinding.tvSelectedQty.contentDescription = "Quantity $selectedQty"
            dialogBinding.btnQtyMinus.isEnabled = selectedQty > 1
            dialogBinding.btnQtyPlus.isEnabled = selectedQty < maxQty
            dialogBinding.tvDialogTotalPrice.text = if (fresh.isFree) {
                "FREE"
            } else {
                String.format(Locale.US, "RM %.2f", fresh.discountedPrice * selectedQty)
            }
        }
        updateQuantityAndPrice()

        dialogBinding.btnQtyPlus.setOnClickListener {
            if (selectedQty < maxQty) {
                selectedQty++
                updateQuantityAndPrice()
            }
        }
        dialogBinding.btnQtyMinus.setOnClickListener {
            if (selectedQty > 1) {
                selectedQty--
                updateQuantityAndPrice()
            }
        }

        dialogBinding.ivCloseDialog.setOnClickListener { dialog.dismiss() }

        // Pickup scheduling: the picker opens at the chosen/start time; the time is checked against the window on confirm.
        val openTimePicker = View.OnClickListener {
            val current = TimeUtils.toMinutes(dialogBinding.etScheduledPickupTime.text?.toString() ?: "")
                ?: TimeUtils.toMinutes(fresh.pickupStartTime) ?: (17 * 60)
            TimePickerDialog(
                requireContext(),
                { _, hourOfDay, minute ->
                    val picked = TimeUtils.format(hourOfDay, minute)
                    dialogBinding.etScheduledPickupTime.setText(picked)
                    dialogBinding.tilPickupTime.error =
                        if (TimeUtils.isWithinWindow(picked, fresh.pickupStartTime, fresh.pickupEndTime)) null
                        else "Must be within ${fresh.pickupWindow}"
                },
                current / 60, current % 60, true
            ).show()
        }
        dialogBinding.btnPickTime.setOnClickListener(openTimePicker)
        dialogBinding.etScheduledPickupTime.setOnClickListener(openTimePicker)

        dialogBinding.btnConfirmReservation.setOnClickListener {
            val recipientName = dialogBinding.etRecipientName.text?.toString()?.trim() ?: ""
            val recipientPhone = dialogBinding.etRecipientPhone.text?.toString()?.trim() ?: ""
            val scheduledTime = dialogBinding.etScheduledPickupTime.text?.toString()?.trim() ?: ""

            val errors = ReservationValidator.validate(
                recipientName, recipientPhone, scheduledTime, fresh.pickupStartTime, fresh.pickupEndTime
            )
            dialogBinding.tilRecipientName.error = errors[ReservationField.NAME]
            dialogBinding.tilRecipientPhone.error = errors[ReservationField.PHONE]
            dialogBinding.tilPickupTime.error = errors[ReservationField.PICKUP_TIME]
            if (errors.isNotEmpty()) return@setOnClickListener

            val totalAmount = if (fresh.isFree) 0.0 else fresh.discountedPrice * selectedQty
            val reservation = Reservation(
                foodId = fresh.id,
                recipientName = recipientName,
                recipientPhone = recipientPhone,
                quantity = selectedQty,
                totalAmount = totalAmount,
                scheduledPickupTime = scheduledTime
            )

            when (val result = dbHelper.createReservation(reservation)) {
                is ReserveResult.Success -> {
                    prefs.edit()
                        .putString(KEY_LAST_NAME, recipientName)
                        .putString(KEY_LAST_PHONE, recipientPhone)
                        .apply()
                    dialog.dismiss()
                    loadFoodItems()
                    showConfirmation(fresh, result.code, scheduledTime, selectedQty, totalAmount)
                }
                is ReserveResult.NotEnoughStock -> {
                    dialog.dismiss()
                    loadFoodItems()
                    val msg = if (result.available == 0) "Sorry, someone just reserved the last bag."
                    else "Only ${result.available} bag(s) left now. Please try again with a smaller quantity."
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
                }
                ReserveResult.Failed ->
                    Toast.makeText(requireContext(), "Couldn't save the reservation. Please try again.", Toast.LENGTH_LONG).show()
            }
        }

        dialog.show()
    }

    private fun showConfirmation(item: FoodItem, code: String, time: String, qty: Int, total: Double) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Reservation confirmed")
            .setIcon(R.drawable.ic_check_circle)
            .setMessage(
                "Reservation code: $code\n\n" +
                    "${item.title}\n" +
                    "From: ${item.donorName}\n" +
                    "Pickup: today at $time\n" +
                    "Address: ${item.address}\n" +
                    "Quantity: $qty bag(s)\n" +
                    "Total: ${if (total <= 0) "FREE" else String.format(Locale.US, "RM %.2f", total)}\n\n" +
                    "Show this code to the donor or volunteer at pickup. You can track it under History."
            )
            .setPositiveButton("Done", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val PREFS = "ecobite_prefs"
        private const val KEY_LAST_NAME = "last_recipient_name"
        private const val KEY_LAST_PHONE = "last_recipient_phone"
    }
}
