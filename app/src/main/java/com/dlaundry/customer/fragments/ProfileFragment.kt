package com.dlaundry.customer.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.dlaundry.R
import com.dlaundry.customer.activities.LoginActivity
import com.dlaundry.databinding.FragmentProfileBinding
import com.dlaundry.utils.FirebaseHelper
import com.dlaundry.utils.SessionManager
import com.google.firebase.database.*

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager
    private lateinit var customersRef: DatabaseReference

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        customersRef = FirebaseHelper.customersRef

        displayUserInfo()

        binding.btnLogout.setOnClickListener { showLogoutDialog() }
        binding.cardEditProfile.setOnClickListener { showEditProfileDialog() }
    }

    private fun displayUserInfo() {
        binding.tvName.text = sessionManager.getUserName()
        binding.tvEmail.text = sessionManager.getUserEmail()
        binding.tvPhone.text = sessionManager.getUserPhone()
        binding.tvAddress.text = sessionManager.getUserAddress()
        binding.tvMemberSince.text = "Member sejak ${java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale("id")).format(java.util.Date())}"
    }

    // ========== FITUR EDIT PROFIL ==========

    private fun showEditProfileDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_profile, null)
        val etName = dialogView.findViewById<EditText>(R.id.etName)
        val etPhone = dialogView.findViewById<EditText>(R.id.etPhone)
        val etAddress = dialogView.findViewById<EditText>(R.id.etAddress)
        val etEmail = dialogView.findViewById<EditText>(R.id.etEmail)

        // Isi data saat ini
        etName.setText(sessionManager.getUserName())
        etPhone.setText(sessionManager.getUserPhone())
        etAddress.setText(sessionManager.getUserAddress())
        etEmail.setText(sessionManager.getUserEmail())

        AlertDialog.Builder(requireContext())
            .setTitle("Edit Profil")
            .setView(dialogView)
            .setPositiveButton("Simpan") { _, _ ->
                val name = etName.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                val address = etAddress.text.toString().trim()

                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Nama tidak boleh kosong", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                updateProfile(name, phone, address)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun updateProfile(name: String, phone: String, address: String) {
        val userId = sessionManager.getUserId()

        val updates = mapOf<String, Any>(
            "name" to name,
            "phone" to phone,
            "address" to address
        )

        customersRef.child(userId).updateChildren(updates)
            .addOnSuccessListener {
                // Update session manager
                sessionManager.saveCustomer(
                    userId,
                    name,
                    sessionManager.getUserEmail(),
                    phone,
                    address
                )
                displayUserInfo()
                Toast.makeText(requireContext(), "Profil berhasil diperbarui", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // ========== LOGOUT ==========

    private fun showLogoutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Logout")
            .setMessage("Apakah Anda yakin ingin keluar?")
            .setPositiveButton("Ya") { _, _ ->
                sessionManager.logout()
                startActivity(Intent(requireContext(), LoginActivity::class.java))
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