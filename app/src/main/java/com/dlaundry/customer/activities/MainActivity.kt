package com.dlaundry.customer.activities

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.dlaundry.R
import com.dlaundry.customer.fragments.*
import com.dlaundry.databinding.ActivityCustomerMainBinding
import com.dlaundry.utils.SessionManager
import com.google.android.material.navigation.NavigationBarView

class MainActivity : AppCompatActivity(), NavigationBarView.OnItemSelectedListener {
    private lateinit var binding: ActivityCustomerMainBinding
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        if (!sessionManager.isLoggedIn() || sessionManager.getUserType() != "customer") {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        supportActionBar?.title = "D'Laundry"

        binding.bottomNav.setOnItemSelectedListener(this)
        loadFragment(HomeFragment())
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.nav_home -> {
                loadFragment(HomeFragment())
                supportActionBar?.title = "D'Laundry"
                true
            }
            R.id.nav_order -> {
                loadFragment(OrderFragment())
                supportActionBar?.title = "Buat Pesanan"
                true
            }
            R.id.nav_tracking -> {
                loadFragment(TrackingFragment())
                supportActionBar?.title = "Tracking Pesanan"
                true
            }
            R.id.nav_history -> {
                loadFragment(HistoryFragment())
                supportActionBar?.title = "Riwayat Pesanan"
                true
            }
            R.id.nav_profile -> {
                loadFragment(ProfileFragment())
                supportActionBar?.title = "Profil Saya"
                true
            }
            else -> false
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}