package com.dlaundry.admin.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.dlaundry.R
import com.dlaundry.databinding.FragmentAdminServicesBinding
import com.dlaundry.models.Service
import com.dlaundry.utils.FirebaseHelper
import com.google.firebase.database.*

class AdminServicesFragment : Fragment() {
    private var _binding: FragmentAdminServicesBinding? = null
    private val binding get() = _binding!!

    private lateinit var servicesRef: DatabaseReference
    private val servicesList = mutableListOf<Service>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminServicesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        servicesRef = FirebaseHelper.servicesRef
        loadServices()
        binding.btnAddService.setOnClickListener { showAddServiceDialog() }
    }

    private fun loadServices() {
        servicesRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                servicesList.clear()

                for (serviceSnapshot in snapshot.children) {
                    val service = serviceSnapshot.getValue(Service::class.java)
                    if (service != null && service.isAvailable) {
                        servicesList.add(service)
                    }
                }

                // Urutkan berdasarkan nama
                servicesList.sortBy { it.name }

                // Debug: cetak jumlah layanan ke Logcat
                android.util.Log.d("AdminServices", "Jumlah layanan: ${servicesList.size}")

                // Tampilkan ke UI
                displayServices()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                android.util.Log.e("AdminServices", "Error: ${error.message}")
            }
        })
    }

    private fun displayServices() {
        val container = binding.servicesContainer
        container.removeAllViews()

        if (servicesList.isEmpty()) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.tvEmpty.text = "Belum ada layanan"
            return
        }

        binding.tvEmpty.visibility = View.GONE

        for (service in servicesList) {
            val serviceView = layoutInflater.inflate(R.layout.item_service, container, false)

            serviceView.findViewById<TextView>(R.id.tvServiceName).text = service.name
            serviceView.findViewById<TextView>(R.id.tvServicePrice).text = "Rp ${String.format("%,.0f", service.pricePerKg)}/kg"
            serviceView.findViewById<TextView>(R.id.tvServiceTime).text = "Estimasi: ${service.estimatedTime} hari"

            serviceView.findViewById<View>(R.id.btnEdit).setOnClickListener {
                showEditServiceDialog(service)
            }
            serviceView.findViewById<View>(R.id.btnDelete).setOnClickListener {
                showDeleteConfirmDialog(service)
            }

            container.addView(serviceView)
        }
    }

    private fun showAddServiceDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_service, null)
        val etName = dialogView.findViewById<EditText>(R.id.etServiceName)
        val etPrice = dialogView.findViewById<EditText>(R.id.etServicePrice)
        val etTime = dialogView.findViewById<EditText>(R.id.etServiceTime)

        AlertDialog.Builder(requireContext())
            .setTitle("Tambah Layanan")
            .setView(dialogView)
            .setPositiveButton("Simpan") { _, _ ->
                val name = etName.text.toString().trim()
                val price = etPrice.text.toString().toDoubleOrNull()
                val time = etTime.text.toString().toIntOrNull()

                if (name.isEmpty() || price == null || time == null || price <= 0.0 || time <= 0) {
                    Toast.makeText(requireContext(), "Data tidak valid", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val id = name.lowercase()
                    .replace(" ", "_")
                    .replace("-", "_")
                    .replace("+", "_")
                    .replace("&", "and")

                val service = Service(
                    id = id,
                    name = name,
                    pricePerKg = price,
                    estimatedTime = time,
                    isAvailable = true
                )

                servicesRef.child(id).setValue(service)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Layanan ditambahkan", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(requireContext(), "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showEditServiceDialog(service: Service) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_service, null)
        val etName = dialogView.findViewById<EditText>(R.id.etServiceName)
        val etPrice = dialogView.findViewById<EditText>(R.id.etServicePrice)
        val etTime = dialogView.findViewById<EditText>(R.id.etServiceTime)

        etName.setText(service.name)
        etPrice.setText(service.pricePerKg.toString())
        etTime.setText(service.estimatedTime.toString())

        AlertDialog.Builder(requireContext())
            .setTitle("Edit Layanan")
            .setView(dialogView)
            .setPositiveButton("Update") { _, _ ->
                val name = etName.text.toString().trim()
                val price = etPrice.text.toString().toDoubleOrNull()
                val time = etTime.text.toString().toIntOrNull()

                if (name.isEmpty() || price == null || time == null || price <= 0.0 || time <= 0) {
                    Toast.makeText(requireContext(), "Data tidak valid", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val updates = mapOf<String, Any>(
                    "name" to name,
                    "pricePerKg" to price,
                    "estimatedTime" to time
                )

                servicesRef.child(service.id).updateChildren(updates)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Layanan diupdate", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(requireContext(), "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showDeleteConfirmDialog(service: Service) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Layanan")
            .setMessage("Apakah Anda yakin ingin menghapus layanan '${service.name}'?")
            .setPositiveButton("Hapus") { _, _ ->
                servicesRef.child(service.id).removeValue()
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Layanan dihapus", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(requireContext(), "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}