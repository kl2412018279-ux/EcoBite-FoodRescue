package com.example.ecobite.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ecobite.R
import com.example.ecobite.data.local.EcoBiteDatabaseHelper
import com.example.ecobite.data.model.ReservationStatus
import com.example.ecobite.databinding.FragmentHistoryBinding
import com.example.ecobite.ui.common.Dialogs
import com.example.ecobite.util.ImpactCalculator
import java.util.Locale

/**
 * Donation / collection history (Feature 6).
 * - Collections: every reservation, filterable by status; tap one to see its tracking timeline.
 * - Donations: every listing with how many bags were claimed and collected.
 */
class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: EcoBiteDatabaseHelper
    private lateinit var historyAdapter: HistoryAdapter
    private lateinit var donationAdapter: DonationAdapter

    private var showingDonations = false
    private var statusFilter = FILTER_ALL

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = EcoBiteDatabaseHelper.getInstance(requireContext())

        historyAdapter = HistoryAdapter(emptyList()) { res -> Dialogs.showTimeline(requireContext(), dbHelper, res) }
        donationAdapter = DonationAdapter(emptyList())
        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())

        binding.toggleHistoryType.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            showingDonations = checkedId == R.id.btnHistoryDonations
            loadHistory()
        }

        binding.chipGroupHistoryStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            statusFilter = when {
                checkedIds.contains(R.id.chipHistActive) -> FILTER_ACTIVE
                checkedIds.contains(R.id.chipHistCollected) -> FILTER_COLLECTED
                checkedIds.contains(R.id.chipHistCancelled) -> FILTER_CANCELLED
                else -> FILTER_ALL
            }
            loadHistory()
        }

        loadHistory()
    }

    fun loadHistory() {
        // Impact always reflects all completed rescues.
        val all = dbHelper.getAllReservations()
        val impact = ImpactCalculator.calculate(all)
        binding.tvImpactMeals.text = impact.bagsRescued.toString()
        binding.tvImpactCO2.text = String.format(Locale.US, "%.1f", impact.co2eKg)
        binding.tvImpactSaved.text = String.format(Locale.US, "RM %.0f", impact.retailValueRescued)

        if (showingDonations) {
            binding.scrollHistoryFilter.visibility = View.GONE
            binding.tvHistoryHeader.text = "Donation history (listings)"
            val donations = dbHelper.getDonationHistory()
            if (binding.rvHistory.adapter !== donationAdapter) binding.rvHistory.adapter = donationAdapter
            donationAdapter.updateData(donations)
            binding.tvHistoryCount.text = "${donations.size} listing(s)"
            binding.tvHistoryEmptyMessage.text = "No food has been listed yet. Donors can add listings from the List Surplus tab."
            showEmpty(donations.isEmpty())
        } else {
            binding.scrollHistoryFilter.visibility = View.VISIBLE
            binding.tvHistoryHeader.text = "Collection history (reservations)"
            val list = when (statusFilter) {
                FILTER_ACTIVE -> all.filter { ReservationStatus.isActive(it.status) }
                FILTER_COLLECTED -> all.filter { it.status == ReservationStatus.COLLECTED }
                FILTER_CANCELLED -> all.filter { it.status == ReservationStatus.CANCELLED }
                else -> all
            }
            if (binding.rvHistory.adapter !== historyAdapter) binding.rvHistory.adapter = historyAdapter
            historyAdapter.updateData(list)
            binding.tvHistoryCount.text = "${list.size} record(s)"
            binding.tvHistoryEmptyMessage.text = "No reservations match this filter."
            showEmpty(list.isEmpty())
        }
    }

    private fun showEmpty(empty: Boolean) {
        binding.rvHistory.visibility = if (empty) View.GONE else View.VISIBLE
        binding.layoutHistoryEmpty.visibility = if (empty) View.VISIBLE else View.GONE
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
    }
}
