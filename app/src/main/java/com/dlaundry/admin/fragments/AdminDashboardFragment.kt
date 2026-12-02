package com.dlaundry.admin.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dlaundry.R
import com.dlaundry.admin.adapters.OrderManagementAdapter
import com.dlaundry.databinding.FragmentAdminDashboardBinding
import com.dlaundry.models.Order
import com.dlaundry.utils.FirebaseHelper
import com.dlaundry.utils.PriceCalculator
import com.google.firebase.database.*

class AdminDashboardFragment : Fragment() {
    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var ordersRef: DatabaseReference
    private val pendingOrders = mutableListOf<Order>()
    private lateinit var adapter: OrderManagementAdapter

    private var totalToday = 0.0
    private var totalOrdersToday = 0
    private var pendingCount = 0
    private var completedCount = 0  // <-- TAMBAHKAN INI

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ordersRef = FirebaseHelper.ordersRef

        setupRecyclerView()
        loadData()

        binding.swipeRefresh.setOnRefreshListener {
            loadData()
            binding.swipeRefresh.isRefreshing = false
        }
    }

    private fun setupRecyclerView() {
        adapter = OrderManagementAdapter(pendingOrders) { action, order ->
            // Actions will be handled in parent fragment
        }
        binding.rvPendingOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPendingOrders.adapter = adapter
    }

    private fun loadData() {
        ordersRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!isAdded || _binding == null) return

                val today = getTodayDate()
                totalToday = 0.0
                totalOrdersToday = 0
                pendingOrders.clear()
                pendingCount = 0
                completedCount = 0  // <-- RESET

                for (orderSnapshot in snapshot.children) {
                    val order = orderSnapshot.getValue(Order::class.java) ?: continue

                    val orderDate = java.util.Date(order.orderDate)
                    val todayDate = java.util.Date()

                    // Hitung pesanan hari ini
                    if (orderDate.date == todayDate.date &&
                        orderDate.month == todayDate.month &&
                        orderDate.year == todayDate.year) {
                        if (order.status in listOf("selesai", "diambil")) {
                            totalToday += order.actualPrice
                            totalOrdersToday++
                        }
                    }

                    // Hitung pesanan menunggu konfirmasi
                    if (order.status == "menunggu_konfirmasi") {
                        pendingOrders.add(order)
                        pendingCount++
                    }

                    // HITUNG PESANAN SELESAI (SEMUA WAKTU)  <-- TAMBAHKAN INI
                    if (order.status in listOf("selesai", "diambil")) {
                        completedCount++
                    }
                }

                pendingOrders.sortByDescending { it.orderDate }
                adapter.updateList(pendingOrders)

                if (isAdded && _binding != null) {
                    updateUI()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                if (isAdded) {
                    Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun updateUI() {
        if (_binding == null) return

        binding.tvTotalRevenue.text = PriceCalculator.formatRupiah(totalToday)
        binding.tvTotalOrders.text = totalOrdersToday.toString()
        binding.tvPendingOrders.text = pendingCount.toString()
        binding.tvCompletedOrders.text = completedCount.toString()  // <-- TAMBAHKAN INI

        if (pendingOrders.isEmpty()) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.rvPendingOrders.visibility = View.GONE
        } else {
            binding.tvEmpty.visibility = View.GONE
            binding.rvPendingOrders.visibility = View.VISIBLE
        }
    }

    private fun getTodayDate(): java.util.Date {
        return java.util.Date()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}