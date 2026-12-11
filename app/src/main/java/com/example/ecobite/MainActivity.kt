package com.example.ecobite

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.ecobite.databinding.ActivityMainBinding
import com.example.ecobite.ui.donate.AddFoodFragment
import com.example.ecobite.ui.explore.ExploreFragment
import com.example.ecobite.ui.history.HistoryFragment
import com.example.ecobite.ui.rescue.VolunteerFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainRoot) { _, insets ->
            val statusBar = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val navBar = insets.getInsets(WindowInsetsCompat.Type.navigationBars())

            // Pad top bar below status bar / camera cutout
            binding.appBarLayout.setPadding(0, statusBar.top, 0, 0)

            // Pad bottom navigation bar above system gesture navigation pill
            binding.bottomNavigation.setPadding(0, 0, 0, navBar.bottom)

            insets
        }

        setupBottomNavigation()
        setupRoleSwitcher()

        // Default to Explore Fragment
        if (savedInstanceState == null) {
            switchFragment(ExploreFragment(), "Recipient Mode")
        } else {
            updateRoleLabel(roleLabelFor(binding.bottomNavigation.selectedItemId))
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_explore -> {
                    switchFragment(ExploreFragment(), roleLabelFor(item.itemId))
                    true
                }
                R.id.nav_donate -> {
                    switchFragment(AddFoodFragment(), roleLabelFor(item.itemId))
                    true
                }
                R.id.nav_volunteer -> {
                    switchFragment(VolunteerFragment(), roleLabelFor(item.itemId))
                    true
                }
                R.id.nav_history -> {
                    switchFragment(HistoryFragment(), roleLabelFor(item.itemId))
                    true
                }
                else -> false
            }
        }
    }

    private fun setupRoleSwitcher() {
        val roles = arrayOf("Recipient (Browse & Reserve)", "Donor (List Surplus Food)", "Volunteer Collector (Rescue Ops)")

        binding.cardRoleSelector.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Switch Persona / Role for Demo")
                .setItems(roles) { _, which ->
                    when (which) {
                        0 -> {
                            binding.bottomNavigation.selectedItemId = R.id.nav_explore
                        }
                        1 -> {
                            binding.bottomNavigation.selectedItemId = R.id.nav_donate
                        }
                        2 -> {
                            binding.bottomNavigation.selectedItemId = R.id.nav_volunteer
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    // A new fragment instance is created on every tab switch so each screen reloads fresh data from SQLite.
    private fun switchFragment(fragment: Fragment, roleLabel: String) {
        updateRoleLabel(roleLabel)
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    private fun roleLabelFor(itemId: Int): String = when (itemId) {
        R.id.nav_donate -> "Donor Mode"
        R.id.nav_volunteer -> "Volunteer Mode"
        R.id.nav_history -> "History & Impact"
        else -> "Recipient Mode"
    }

    private fun updateRoleLabel(label: String) {
        binding.tvCurrentRole.text = label
        binding.cardRoleSelector.contentDescription = "Current role: $label. Tap to switch role."
    }
}