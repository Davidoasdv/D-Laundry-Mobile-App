package com.dlaundry.admin.fragments

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.dlaundry.R
import com.dlaundry.databinding.FragmentAdminReportsBinding
import com.dlaundry.models.Order
import com.dlaundry.utils.FirebaseHelper
import com.dlaundry.utils.PDFGenerator
import com.dlaundry.utils.PriceCalculator
import com.google.firebase.database.*
import java.util.*

class AdminReportsFragment : Fragment() {
    private var _binding: FragmentAdminReportsBinding? = null
    private val binding get() = _binding!!

    private lateinit var ordersRef: DatabaseReference
    private val ordersList = mutableListOf<Order>()
    private var startDate: Long = 0
    private var endDate: Long = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminReportsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ordersRef = FirebaseHelper.ordersRef

        setupDatePickers()
        loadAllOrders()

        binding.btnFilter.setOnClickListener { filterReports() }
        binding.btnExportPDF.setOnClickListener { exportPDF() }
        binding.btnExportExcel.setOnClickListener { exportExcel() }
    }

    private fun setupDatePickers() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.MONTH, -1)
        startDate = calendar.timeInMillis
        endDate = System.currentTimeMillis()

        updateDateDisplay()

        binding.tvStartDate.setOnClickListener {
            val cal = Calendar.getInstance()
            cal.timeInMillis = startDate
            DatePickerDialog(requireContext(), { _, year, month, day ->
                cal.set(year, month, day, 0, 0, 0)
                startDate = cal.timeInMillis
                updateDateDisplay()
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        binding.tvEndDate.setOnClickListener {
            val cal = Calendar.getInstance()
            cal.timeInMillis = endDate
            DatePickerDialog(requireContext(), { _, year, month, day ->
                cal.set(year, month, day, 23, 59, 59)
                endDate = cal.timeInMillis
                updateDateDisplay()
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }
    }

    private fun updateDateDisplay() {
        val format = java.text.SimpleDateFormat("dd/MM/yyyy", Locale("id"))
        binding.tvStartDateText.text = format.format(Date(startDate))
        binding.tvEndDateText.text = format.format(Date(endDate))
    }

    private fun loadAllOrders() {
        ordersRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                ordersList.clear()
                for (orderSnapshot in snapshot.children) {
                    val order = orderSnapshot.getValue(Order::class.java)
                    if (order != null && order.status in listOf("selesai", "diambil")) {
                        ordersList.add(order)
                    }
                }
                filterReports()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun filterReports() {
        val filtered = ordersList.filter { it.orderDate in startDate..endDate }
        displaySummary(filtered)
    }

    private fun displaySummary(orders: List<Order>) {
        val totalRevenue = orders.sumOf { it.actualPrice }
        val totalOrders = orders.size
        val averagePerOrder = if (totalOrders > 0) totalRevenue / totalOrders else 0.0

        binding.tvTotalRevenue.text = PriceCalculator.formatRupiah(totalRevenue)
        binding.tvTotalOrders.text = totalOrders.toString()
        binding.tvAverageOrder.text = PriceCalculator.formatRupiah(averagePerOrder)

        val regulerCount = orders.count { it.serviceType.contains("Reguler", ignoreCase = true) }
        val expressCount = orders.count { it.serviceType.contains("Express", ignoreCase = true) }
        binding.tvRegulerCount.text = regulerCount.toString()
        binding.tvExpressCount.text = expressCount.toString()
    }

    private fun exportPDF() {
        val filtered = ordersList.filter { it.orderDate in startDate..endDate }
        if (filtered.isEmpty()) {
            Toast.makeText(requireContext(), "Tidak ada data untuk diekspor", Toast.LENGTH_SHORT).show()
            return
        }

        val totalRevenue = filtered.sumOf { it.actualPrice }
        val period = "${binding.tvStartDateText.text} - ${binding.tvEndDateText.text}"

        val filePath = PDFGenerator.generateReport(requireContext(), filtered, period, totalRevenue)
        Toast.makeText(requireContext(), "PDF disimpan di: $filePath", Toast.LENGTH_LONG).show()
    }

    private fun exportExcel() {
        Toast.makeText(requireContext(), "Fitur Excel akan segera hadir", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}