package com.dlaundry.customer.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dlaundry.R
import com.dlaundry.customer.adapters.ServiceAdapter
import com.dlaundry.databinding.FragmentOrderBinding
import com.dlaundry.models.Order
import com.dlaundry.models.Notification
import com.dlaundry.models.Service
import com.dlaundry.utils.FirebaseHelper
import com.dlaundry.utils.PriceCalculator
import com.dlaundry.utils.SessionManager
import com.google.firebase.database.*

class OrderFragment : Fragment() {
    private var _binding: FragmentOrderBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager
    private lateinit var servicesRef: DatabaseReference
    private lateinit var servicesListener: ValueEventListener

    private val servicesList = mutableListOf<Service>()
    private lateinit var serviceAdapter: ServiceAdapter
    private var selectedService: Service? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        servicesRef = FirebaseHelper.servicesRef

        setupRecyclerView()
        loadServicesFromFirebase()
        setupWeightInput()

        binding.btnSubmitOrder.setOnClickListener { createOrder() }
        binding.btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun setupRecyclerView() {
        serviceAdapter = ServiceAdapter(servicesList, 0) { service, position ->
            selectedService = service
            updateSelectedServiceInfo(service)
            updateEstimatedPrice()
        }

        binding.rvServices.layoutManager = LinearLayoutManager(requireContext())
        binding.rvServices.adapter = serviceAdapter
        binding.rvServices.setHasFixedSize(true)
    }

    private fun loadServicesFromFirebase() {
        binding.progressBar.visibility = View.VISIBLE

        servicesListener = servicesRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                servicesList.clear()
                for (serviceSnapshot in snapshot.children) {
                    val service = serviceSnapshot.getValue(Service::class.java)
                    if (service != null) {
                        // Cek isAvailable: jika null atau tidak ada, anggap true
                        val isAvailable = service.isAvailable ?: true
                        if (isAvailable) {
                            servicesList.add(service)
                            android.util.Log.d("CustomerOrder", "Loaded: ${service.name}")
                        }
                    }
                }

                binding.progressBar.visibility = View.GONE

                android.util.Log.d("CustomerOrder", "Total services: ${servicesList.size}")

                if (servicesList.isNotEmpty()) {
                    serviceAdapter.updateServices(servicesList)
                    selectedService = servicesList[0]
                    updateSelectedServiceInfo(selectedService!!)
                    updateEstimatedPrice()
                    binding.btnSubmitOrder.isEnabled = true
                } else {
                    binding.btnSubmitOrder.isEnabled = false
                    Toast.makeText(requireContext(), "Tidak ada layanan tersedia", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                android.util.Log.e("CustomerOrder", "Error: ${error.message}")
            }
        })
    }

    private fun updateSelectedServiceInfo(service: Service) {
        binding.tvSelectedService.text = service.name
        binding.tvServiceEstimate.text = "Estimasi selesai: ${service.estimatedTime} hari"
        binding.tvPricePerKg.text = PriceCalculator.formatRupiah(service.pricePerKg) + "/kg"
    }

    private fun setupWeightInput() {
        binding.etWeight.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, after: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                updateEstimatedPrice()
            }
        })
    }

    private fun updateEstimatedPrice() {
        val weightStr = binding.etWeight.text.toString()
        val weight = if (weightStr.isNotEmpty()) PriceCalculator.parseWeight(weightStr) else 0.0
        val estimatedPrice = PriceCalculator.calculatePrice(weight, selectedService?.pricePerKg ?: 0.0)
        binding.tvEstimatedPrice.text = PriceCalculator.formatRupiah(estimatedPrice)
    }

    private fun createOrder() {
        val weightStr = binding.etWeight.text.toString()
        val weight = PriceCalculator.parseWeight(weightStr)
        val notes = binding.etNotes.text.toString()

        if (selectedService == null) {
            Toast.makeText(requireContext(), "Pilih layanan terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }

        if (weight <= 0.0) {
            Toast.makeText(requireContext(), "Masukkan estimasi berat yang valid", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnSubmitOrder.isEnabled = false

        val estimatedPrice = weight * selectedService!!.pricePerKg
        val estimatedFinishDate = PriceCalculator.calculateEstimatedFinishDate(
            selectedService!!.estimatedTime,
            System.currentTimeMillis()
        )

        val orderId = FirebaseHelper.ordersRef.push().key ?: ""
        val order = Order(
            id = orderId,
            customerId = sessionManager.getUserId(),
            customerName = sessionManager.getUserName(),
            serviceType = selectedService!!.name,
            estimatedWeight = weight,
            estimatedPrice = estimatedPrice,
            status = "menunggu_konfirmasi",
            orderDate = System.currentTimeMillis(),
            estimatedFinishDate = estimatedFinishDate,
            notes = notes
        )

        FirebaseHelper.ordersRef.child(orderId).setValue(order)
            .addOnSuccessListener {
                sendNotificationToAdmins(order)

                binding.progressBar.visibility = View.GONE
                Toast.makeText(requireContext(), "Pesanan berhasil dibuat! Menunggu konfirmasi admin.", Toast.LENGTH_LONG).show()

                clearForm()
                parentFragmentManager.popBackStack()
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                binding.btnSubmitOrder.isEnabled = true
                Toast.makeText(requireContext(), "Gagal: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun sendNotificationToAdmins(order: Order) {
        FirebaseHelper.adminsRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (adminSnapshot in snapshot.children) {
                    val adminId = adminSnapshot.key ?: continue
                    val notificationId = FirebaseHelper.notificationsRef.push().key ?: ""
                    val notification = Notification(
                        id = notificationId,
                        userId = adminId,
                        userType = "admin",
                        title = "🆕 Pesanan Baru!",
                        message = "${order.customerName} - ${order.serviceType} (${order.estimatedWeight} kg)",
                        createdAt = System.currentTimeMillis()
                    )
                    FirebaseHelper.notificationsRef.child(notificationId).setValue(notification)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun clearForm() {
        binding.etWeight.text?.clear()
        binding.etNotes.text?.clear()
        binding.tvEstimatedPrice.text = "Rp 0"
        if (servicesList.isNotEmpty()) {
            selectedService = servicesList[0]
            serviceAdapter.updateServices(servicesList)
            updateSelectedServiceInfo(servicesList[0])
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        servicesRef.removeEventListener(servicesListener)
        _binding = null
    }
}