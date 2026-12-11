package com.example.ecobite.ui.common

import android.content.Context
import android.text.InputType
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import com.example.ecobite.data.local.EcoBiteDatabaseHelper
import com.example.ecobite.data.model.Reservation
import com.example.ecobite.data.model.ReservationStatus
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Dialogs {

    private val timeFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

    /** Shows every status change of a reservation, oldest first (collection-status tracking). */
    fun showTimeline(context: Context, db: EcoBiteDatabaseHelper, reservation: Reservation) {
        val steps = db.getStatusTimeline(reservation.id)
        val message = if (steps.isEmpty()) {
            "No status updates recorded yet."
        } else {
            steps.joinToString("\n\n") { step ->
                buildString {
                    append("● ").append(ReservationStatus.label(step.status))
                    append("  ·  ").append(timeFormat.format(Date(step.updatedAt)))
                    append("\n    by ").append(step.updatedBy)
                    if (step.note.isNotBlank()) append("\n    ").append(step.note)
                }
            }
        }
        MaterialAlertDialogBuilder(context)
            .setTitle("#${reservation.reservationCode} · ${reservation.foodTitle}")
            .setMessage(message)
            .setPositiveButton("Close", null)
            .show()
    }

    /** A text field for building small forms inside dialogs. */
    fun field(context: Context, hint: String, value: String = "", inputType: Int = InputType.TYPE_CLASS_TEXT): Pair<TextInputLayout, TextInputEditText> {
        val layout = TextInputLayout(context).apply {
            this.hint = hint
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = (8 * context.resources.displayMetrics.density).toInt()
            }
        }
        val edit = TextInputEditText(layout.context).apply {
            this.inputType = inputType
            setText(value)
        }
        layout.addView(edit)
        return layout to edit
    }

    fun formContainer(context: Context): LinearLayout {
        val pad = (20 * context.resources.displayMetrics.density).toInt()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }
    }

    /**
     * Shows [dialog] and runs [onConfirm] when the positive button is pressed. The dialog only closes
     * if [onConfirm] returns true, so validation errors can be shown in place.
     */
    fun showValidated(dialog: AlertDialog, onConfirm: () -> Boolean) {
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (onConfirm()) dialog.dismiss()
            }
        }
        dialog.show()
    }
}
