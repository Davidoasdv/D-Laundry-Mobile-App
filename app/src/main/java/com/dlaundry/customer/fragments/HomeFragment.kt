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
import com.dlaundry.customer.adapters.OrderTrackingAdapter
import com.dlaundry.databinding.FragmentHomeBinding
import com.dlaundry.models.Order
import com.dlaundry.utils.FirebaseHelper
import com.dlaundry.utils.PriceCalculator
import com.dlaundry.utils.SessionManager
import com.google.firebase.database.*

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager
    private lateinit var ordersRef: DatabaseReference
    private val activeOrders = mutableListOf<Order>()
    private lateinit var adapter: OrderTrackingAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        ordersRef = FirebaseHelper.ordersRef

        binding.tvUserName.text = "Halo, ${sessionManager.getUserName()}"

        adapter = OrderTrackingAdapter(
            activeOrders,
            { order -> showOrderDetailDialog(order) },
            { order -> showReceiptDialog(order) }
        )
        binding.rvActiveOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvActiveOrders.adapter = adapter

        binding.btnNewOrder.setOnClickListener {
            val fragment = OrderFragment()
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit()
        }

        binding.btnTracking.setOnClickListener {
            val fragment = TrackingFragment()
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit()
        }

        loadActiveOrders()
    }

    private fun loadActiveOrders() {
        val customerId = sessionManager.getUserId()

        ordersRef.orderByChild("customerId").equalTo(customerId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    activeOrders.clear()
                    for (orderSnapshot in snapshot.children) {
                        val order = orderSnapshot.getValue(Order::class.java)
                        if (order != null && order.status !in listOf("selesai", "diambil", "ditolak")) {
                            activeOrders.add(order)
                        }
                    }
                    activeOrders.sortByDescending { it.orderDate }
                    adapter.notifyDataSetChanged()

                    if (activeOrders.isEmpty()) {
                        binding.tvEmptyOrders.visibility = View.VISIBLE
                        binding.rvActiveOrders.visibility = View.GONE
                    } else {
                        binding.tvEmptyOrders.visibility = View.GONE
                        binding.rvActiveOrders.visibility = View.VISIBLE
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun showOrderDetailDialog(order: Order) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_order_detail, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setTitle("Detail Pesanan")
            .setPositiveButton("Tutup", null)
            .create()

        dialogView.findViewById<TextView>(R.id.tvOrderId).text = order.id.take(8).uppercase()
        dialogView.findViewById<TextView>(R.id.tvServiceType).text = order.serviceType
        dialogView.findViewById<TextView>(R.id.tvWeight).text = "${order.estimatedWeight} kg"
        dialogView.findViewById<TextView>(R.id.tvActualWeight).text =
            if (order.actualWeight > 0) "${order.actualWeight} kg" else "Belum ditimbang"

        val displayPrice = if (order.actualPrice > 0) order.actualPrice else order.estimatedPrice
        dialogView.findViewById<TextView>(R.id.tvPrice).text = PriceCalculator.formatRupiah(displayPrice)

        dialogView.findViewById<TextView>(R.id.tvStatus).text = order.getStatusDisplay()
        dialogView.findViewById<TextView>(R.id.tvOrderDate).text = order.getFormattedDate()
        dialogView.findViewById<TextView>(R.id.tvEstimateDate).text = order.getFormattedEstimateDate()
        dialogView.findViewById<TextView>(R.id.tvNotes).text = if (order.notes.isNotEmpty()) order.notes else "-"

        val progressBar = dialogView.findViewById<android.widget.ProgressBar>(R.id.progressStatus)
        progressBar.progress = order.getProgress()

        if (order.rejectionReason.isNotEmpty()) {
            dialogView.findViewById<TextView>(R.id.tvRejectionReason).apply {
                text = "Alasan: ${order.rejectionReason}"
                visibility = View.VISIBLE
            }
        }

        dialog.show()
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