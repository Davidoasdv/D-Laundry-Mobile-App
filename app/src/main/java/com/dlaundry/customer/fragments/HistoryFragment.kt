package com.dlaundry.customer.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dlaundry.R
import com.dlaundry.customer.adapters.HistoryAdapter
import com.dlaundry.databinding.FragmentHistoryBinding
import com.dlaundry.models.Order
import com.dlaundry.utils.FirebaseHelper
import com.dlaundry.utils.PriceCalculator
import com.dlaundry.utils.SessionManager
import com.google.firebase.database.*

class HistoryFragment : Fragment() {
    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager
    private lateinit var ordersRef: DatabaseReference
    private val completedOrders = mutableListOf<Order>()
    private lateinit var adapter: HistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        ordersRef = FirebaseHelper.ordersRef

        setupRecyclerView()
        loadHistory()

        binding.btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun setupRecyclerView() {
        adapter = HistoryAdapter(completedOrders) { order ->
            showReceiptDialog(order)
        }
        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = adapter
    }

    private fun loadHistory() {
        val customerId = sessionManager.getUserId()

        ordersRef.orderByChild("customerId").equalTo(customerId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    completedOrders.clear()
                    for (orderSnapshot in snapshot.children) {
                        val order = orderSnapshot.getValue(Order::class.java)
                        if (order != null && order.status in listOf("selesai", "diambil", "ditolak")) {
                            completedOrders.add(order)
                        }
                    }
                    completedOrders.sortByDescending { it.orderDate }
                    adapter.notifyDataSetChanged()

                    if (completedOrders.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                        binding.rvHistory.visibility = View.GONE
                    } else {
                        binding.tvEmpty.visibility = View.GONE
                        binding.rvHistory.visibility = View.VISIBLE
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun showReceiptDialog(order: Order) {
        val totalAmount = if (order.actualPrice > 0) order.actualPrice else order.estimatedPrice
        val actualWeight = if (order.actualWeight > 0) order.actualWeight else order.estimatedWeight
        val pricePerKg = if (actualWeight > 0) totalAmount / actualWeight else 0.0
        val paidAmount = order.paidAmount
        val changeAmount = order.changeAmount

        val receipt = """
            ═══════════════════════════════════
                      D'LAUNDRY
            ═══════════════════════════════════
                       STRUK
            ═══════════════════════════════════
            No. Order    : ${order.id.take(8).uppercase()}
            Tanggal      : ${order.getFormattedDate()}
            Pelanggan    : ${order.customerName}
            ═══════════════════════════════════
            Layanan      : ${order.serviceType}
            Berat        : ${String.format("%.1f", actualWeight)} kg
            Harga/kg     : ${PriceCalculator.formatRupiah(pricePerKg)}
            ═══════════════════════════════════
            SUBTOTAL     : ${PriceCalculator.formatRupiah(totalAmount)}
            ═══════════════════════════════════
            Uang Dibayar : ${PriceCalculator.formatRupiah(paidAmount)}
            Kembalian    : ${PriceCalculator.formatRupiah(changeAmount)}
            ═══════════════════════════════════
            Status       : ${order.getStatusDisplay()}
            Estimasi     : ${order.getFormattedEstimateDate()}
            ═══════════════════════════════════
            Terima kasih telah menggunakan
            layanan D'Laundry!
            ═══════════════════════════════════
        """.trimIndent()

        AlertDialog.Builder(requireContext())
            .setTitle("🧾 STRUK")
            .setMessage(receipt)
            .setPositiveButton("Bagikan") { _, _ ->
                shareReceipt(receipt)
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun shareReceipt(receipt: String) {
        // Untuk customer, karena tidak ada nomor tujuan spesifik, gunakan share biasa
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, receipt)
            putExtra(Intent.EXTRA_SUBJECT, "Nota Laundry D'Laundry")
        }
        startActivity(Intent.createChooser(shareIntent, "Bagikan Nota"))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}