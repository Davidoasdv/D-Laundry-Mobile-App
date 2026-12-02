package com.dlaundry.admin.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.dlaundry.R
import com.dlaundry.admin.activities.AdminLoginActivity
import com.dlaundry.databinding.FragmentAdminProfileBinding
import com.dlaundry.utils.SessionManager

class AdminProfileFragment : Fragment() {
    private var _binding: FragmentAdminProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())

        displayAdminInfo()

        binding.btnLogout.setOnClickListener { showLogoutDialog() }
    }

    private fun displayAdminInfo() {
        binding.tvName.text = sessionManager.getUserName()
        binding.tvEmail.text = sessionManager.getUserEmail()
        binding.tvPhone.text = sessionManager.getUserPhone()
        binding.tvRole.text = "Administrator"
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Logout")
            .setMessage("Apakah Anda yakin ingin keluar?")
            .setPositiveButton("Ya") { _, _ ->
                sessionManager.logout()
                startActivity(Intent(requireContext(), AdminLoginActivity::class.java))
                requireActivity().finish()
            }
            .setNegativeButton("Tidak", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}