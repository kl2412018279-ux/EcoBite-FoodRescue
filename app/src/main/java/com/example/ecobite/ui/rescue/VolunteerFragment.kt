package com.example.ecobite.ui.rescue

import android.content.Context
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ecobite.R
import com.example.ecobite.data.local.EcoBiteDatabaseHelper
import com.example.ecobite.data.model.Reservation
import com.example.ecobite.data.model.ReservationStatus
import com.example.ecobite.databinding.FragmentVolunteerBinding
import com.example.ecobite.ui.common.Dialogs
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Volunteer collector screen: collection-status updates (Feature 5). */
class VolunteerFragment : Fragment() {

    private var _binding: FragmentVolunteerBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: EcoBiteDatabaseHelper
    private lateinit var adapter: VolunteerAdapter

    private var filterMode = FILTER_ALL

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVolunteerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = EcoBiteDatabaseHelper.getInstance(requireContext())

        adapter = VolunteerAdapter(emptyList()) { task, action -> onTaskAction(task, action) }
        binding.rvVolunteerTasks.layoutManager = LinearLayoutManager(requireContext())
        binding.rvVolunteerTasks.adapter = adapter

        binding.chipGroupVolunteerStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            filterMode = when {
                checkedIds.contains(R.id.chipVolReserved) -> FILTER_ACTIVE
                checkedIds.contains(R.id.chipVolCollected) -> FILTER_COLLECTED
                checkedIds.contains(R.id.chipVolCancelled) -> FILTER_CANCELLED
                else -> FILTER_ALL
            }
            loadTasks()
        }
        loadTasks()
    }

    fun loadTasks() {
        val list = when (filterMode) {
            FILTER_ACTIVE -> dbHelper.getActiveReservations()
            FILTER_COLLECTED -> dbHelper.getReservationsByStatus(ReservationStatus.COLLECTED)
            FILTER_CANCELLED -> dbHelper.getReservationsByStatus(ReservationStatus.CANCELLED)
            else -> dbHelper.getAllReservations()
        }
        adapter.updateData(list)
        binding.rvVolunteerTasks.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
        binding.layoutVolEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun onTaskAction(task: Reservation, action: VolunteerAdapter.Action) {
        when (action) {
            VolunteerAdapter.Action.START_TRANSIT -> confirmStartTransit(task)
            VolunteerAdapter.Action.COMPLETE -> confirmHandover(task)
            VolunteerAdapter.Action.CANCEL -> confirmCancel(task)
            VolunteerAdapter.Action.TIMELINE -> Dialogs.showTimeline(requireContext(), dbHelper, task)
        }
    }

    private val prefs get() = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** RESERVED -> IN_TRANSIT: the volunteer has picked the food up from the donor. */
    private fun confirmStartTransit(task: Reservation) {
        val ctx = requireContext()
        val form = Dialogs.formContainer(ctx)
        val (nameLayout, nameField) = Dialogs.field(ctx, "Your name (volunteer) *", prefs.getString(KEY_VOLUNTEER, "") ?: "", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        form.addView(nameLayout)

        val dialog = MaterialAlertDialogBuilder(ctx)
            .setTitle("Start transit #${task.reservationCode}")
            .setMessage("Confirm you have collected ${task.quantity} bag(s) of \"${task.foodTitle}\" from ${task.donorName}.")
            .setView(form)
            .setPositiveButton("Confirm pickup", null)
            .setNegativeButton("Back", null)
            .create()

        Dialogs.showValidated(dialog) {
            val name = nameField.text?.toString()?.trim().orEmpty()
            if (name.length < 2) {
                nameLayout.error = "Enter your name so the recipient knows who is coming"
                return@showValidated false
            }
            nameLayout.error = null
            prefs.edit().putString(KEY_VOLUNTEER, name).apply()
            applyStatus(task, ReservationStatus.IN_TRANSIT, name, "Collected from ${task.donorName}",
                "#${task.reservationCode} is now in transit")
            true
        }
    }

    /** RESERVED/IN_TRANSIT -> COLLECTED: the volunteer checks the recipient's reservation code before handing over. */
    private fun confirmHandover(task: Reservation) {
        val ctx = requireContext()
        val form = Dialogs.formContainer(ctx)
        val defaultName = task.volunteerCollector.ifBlank { prefs.getString(KEY_VOLUNTEER, "") ?: "" }
        val (nameLayout, nameField) = Dialogs.field(ctx, "Handed over by *", defaultName, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        val (codeLayout, codeField) = Dialogs.field(ctx, "Recipient's reservation code * (e.g. EB-1234)", "", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS)
        form.addView(nameLayout)
        form.addView(codeLayout)

        val dialog = MaterialAlertDialogBuilder(ctx)
            .setTitle("Complete handover")
            .setMessage("Ask ${task.recipientName} for their reservation code and enter it to confirm the food was received.")
            .setView(form)
            .setPositiveButton("Verify & complete", null)
            .setNegativeButton("Back", null)
            .create()

        Dialogs.showValidated(dialog) {
            val name = nameField.text?.toString()?.trim().orEmpty()
            val code = codeField.text?.toString()?.trim()?.uppercase().orEmpty()
            var ok = true

            if (name.length < 2) {
                nameLayout.error = "Enter who handed the food over"
                ok = false
            } else nameLayout.error = null

            val expected = task.reservationCode.uppercase()
            val normalised = if (code.isNotEmpty() && !code.startsWith("EB-")) "EB-$code" else code
            if (code.isEmpty()) {
                codeLayout.error = "Enter the code shown on the recipient's phone"
                ok = false
            } else if (normalised != expected) {
                codeLayout.error = "Code doesn't match this reservation. Check with the recipient."
                ok = false
            } else codeLayout.error = null

            if (!ok) return@showValidated false
            prefs.edit().putString(KEY_VOLUNTEER, name).apply()
            applyStatus(task, ReservationStatus.COLLECTED, name, "Handed over to ${task.recipientName} (code verified)",
                "Rescue #${task.reservationCode} completed. Thank you!")
            true
        }
    }

    private fun confirmCancel(task: Reservation) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Cancel #${task.reservationCode}?")
            .setMessage("${task.quantity} bag(s) will go back on the listing so someone else can reserve them. This can't be undone.")
            .setPositiveButton("Cancel reservation") { _, _ ->
                val by = prefs.getString(KEY_VOLUNTEER, null)?.takeIf { it.isNotBlank() } ?: "Volunteer"
                applyStatus(task, ReservationStatus.CANCELLED, by, "Cancelled; ${task.quantity} bag(s) returned to stock",
                    "#${task.reservationCode} cancelled; stock returned")
            }
            .setNegativeButton("Keep it", null)
            .show()
    }

    private fun applyStatus(task: Reservation, status: String, by: String, note: String, successMessage: String) {
        val ok = dbHelper.updateReservationStatus(task.id, status, by, note)
        val msg = if (ok) successMessage else "Couldn't update #${task.reservationCode}. It may have already been updated."
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
        loadTasks()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val FILTER_ALL = "ALL"
        private const val FILTER_ACTIVE = "ACTIVE"
        private const val FILTER_COLLECTED = "COLLECTED"
        private const val FILTER_CANCELLED = "CANCELLED"
        private const val PREFS = "ecobite_prefs"
        private const val KEY_VOLUNTEER = "last_volunteer_name"
    }
}
