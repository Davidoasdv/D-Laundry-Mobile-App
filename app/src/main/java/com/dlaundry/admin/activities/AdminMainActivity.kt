package com.dlaundry.admin.activities

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.dlaundry.R
import com.dlaundry.admin.fragments.*
import com.dlaundry.databinding.ActivityAdminMainBinding
import com.dlaundry.utils.SessionManager
import com.google.android.material.navigation.NavigationBarView

class AdminMainActivity : AppCompatActivity(), NavigationBarView.OnItemSelectedListener {
    private lateinit var binding: ActivityAdminMainBinding
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        if (!sessionManager.isLoggedIn() || sessionManager.getUserType() != "admin") {
            startActivity(Intent(this, AdminLoginActivity::class.java))
            finish()
            return
        }

        supportActionBar?.title = "D'Laundry Admin"

        binding.bottomNavAdmin.setOnItemSelectedListener(this)
        loadFragment(AdminDashboardFragment())
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.nav_dashboard -> {
                loadFragment(AdminDashboardFragment())
                supportActionBar?.title = "Dashboard"
                true
            }
            R.id.nav_orders -> {
                loadFragment(AdminOrdersFragment())
                supportActionBar?.title = "Kelola Pesanan"
                true
            }
            R.id.nav_services -> {
                loadFragment(AdminServicesFragment())
                supportActionBar?.title = "Kelola Layanan"
                true
            }
            R.id.nav_reports -> {
                loadFragment(AdminReportsFragment())
                supportActionBar?.title = "Laporan"
                true
            }
            R.id.nav_profile -> {
                loadFragment(AdminProfileFragment())
                supportActionBar?.title = "Profil Admin"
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