package com.dlaundry.admin.fragments

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dlaundry.R
import com.dlaundry.admin.adapters.OrderManagementAdapter
import com.dlaundry.databinding.FragmentAdminOrdersBinding
import com.dlaundry.models.Notification
import com.dlaundry.models.Order
import com.dlaundry.models.Service
import com.dlaundry.utils.BluetoothPrinterHelper
import com.dlaundry.utils.FirebaseHelper
import com.dlaundry.utils.PriceCalculator
import com.google.firebase.database.*
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.*

class AdminOrdersFragment : Fragment() {
    private var _binding: FragmentAdminOrdersBinding? = null
    private val binding get() = _binding!!

    private lateinit var ordersRef: DatabaseReference
    private val ordersList = mutableListOf<Order>()
    private lateinit var adapter: OrderManagementAdapter
    private var currentFilter = "all"

    private lateinit var bluetoothHelper: BluetoothPrinterHelper
    private var pendingPrintOrder: Order? = null

    companion object {
        private const val REQUEST_ENABLE_BT = 1001
        private const val REQUEST_BLUETOOTH_PERMISSION = 1002
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ordersRef = FirebaseHelper.ordersRef

        // Inisialisasi Bluetooth Helper
        bluetoothHelper = BluetoothPrinterHelper(
            fragment = this,
            onPrintSuccess = {
                Toast.makeText(requireContext(), "✅ Nota packing berhasil dicetak", Toast.LENGTH_SHORT).show()
            },
            onPrintFailed = { message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            }
        )

        setupRecyclerView()
        loadOrders()
        setupTabs()

        binding.swipeRefresh.setOnRefreshListener {
            loadOrders()
            binding.swipeRefresh.isRefreshing = false
        }

        binding.fabAddOrder.setOnClickListener {
            showOfflineOrderDialog()
        }
    }

    private fun setupRecyclerView() {
        adapter = OrderManagementAdapter(ordersList) { action, order ->
            when (action) {
                "confirm" -> showConfirmDialog(order)
                "update_status" -> showUpdateStatusDialog(order)
                "input_weight" -> showInputWeightWithPaymentDialog(order)
                "reject" -> showRejectDialog(order)
                "print" -> showFullReceiptDialog(order)
                "delete" -> showDeleteConfirmDialog(order)
                "print_packing" -> printPackingReceipt(order)
            }
        }
        binding.rvOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOrders.adapter = adapter
    }

    private fun loadOrders() {
        ordersRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                ordersList.clear()
                for (orderSnapshot in snapshot.children) {
                    val order = orderSnapshot.getValue(Order::class.java)
                    if (order != null) {
                        ordersList.add(order)
                    }
                }
                ordersList.sortByDescending { it.orderDate }
                applyFilter()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun setupTabs() {
        binding.chipAll.setOnClickListener {
            currentFilter = "all"
            applyFilter()
            updateChipSelection(R.id.chipAll)
        }
        binding.chipWaiting.setOnClickListener {
            currentFilter = "menunggu_konfirmasi"
            applyFilter()
            updateChipSelection(R.id.chipWaiting)
        }
        binding.chipProcessing.setOnClickListener {
            currentFilter = "processing"
            applyFilter()
            updateChipSelection(R.id.chipProcessing)
        }
        binding.chipCompleted.setOnClickListener {
            currentFilter = "completed"
            applyFilter()
            updateChipSelection(R.id.chipCompleted)
        }
    }

    private fun updateChipSelection(selectedId: Int) {
        val chips = listOf(binding.chipAll, binding.chipWaiting, binding.chipProcessing, binding.chipCompleted)
        chips.forEach { chip ->
            chip.isChecked = chip.id == selectedId
        }
    }

    private fun applyFilter() {
        val filtered = when (currentFilter) {
            "menunggu_konfirmasi" -> ordersList.filter { it.status == "menunggu_konfirmasi" }
            "processing" -> ordersList.filter { it.status in listOf("antri", "cuci", "setrika") }
            "completed" -> ordersList.filter { it.status in listOf("selesai", "diambil") }
            else -> ordersList
        }
        adapter.updateList(filtered)

        if (filtered.isEmpty()) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.rvOrders.visibility = View.GONE
        } else {
            binding.tvEmpty.visibility = View.GONE
            binding.rvOrders.visibility = View.VISIBLE
        }
    }

    // ========== CEK IZIN BLUETOOTH ==========

    private fun checkBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.BLUETOOTH_SCAN
                    ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            requestPermissions(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ),
                REQUEST_BLUETOOTH_PERMISSION
            )
        }
    }

    // ========== CETAK NOTA PACKING ==========

    private fun printPackingReceipt(order: Order) {
        // Cek izin Bluetooth terlebih dahulu
        if (!checkBluetoothPermissions()) {
            pendingPrintOrder = order
            requestBluetoothPermissions()
            return
        }
        bluetoothHelper.printPackingReceipt(order)
    }

    // ========== HAPUS PESANAN ==========

    private fun showDeleteConfirmDialog(order: Order) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Pesanan")
            .setMessage("Apakah Anda yakin ingin menghapus pesanan dari ${order.customerName}?")
            .setPositiveButton("Hapus") { _, _ ->
                FirebaseHelper.ordersRef.child(order.id).removeValue()
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Pesanan dihapus", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "Gagal: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ========== INPUT BERAT + PEMBAYARAN ==========

    private fun showInputWeightWithPaymentDialog(order: Order) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_input_weight, null)
        val etWeight = dialogView.findViewById<EditText>(R.id.etActualWeight)
        val tvNewPrice = dialogView.findViewById<TextView>(R.id.tvNewPrice)
        val tvCurrentWeight = dialogView.findViewById<TextView>(R.id.tvCurrentWeight)
        val tvCurrentPrice = dialogView.findViewById<TextView>(R.id.tvCurrentPrice)

        tvCurrentWeight.text = "${order.estimatedWeight} kg"
        tvCurrentPrice.text = PriceCalculator.formatRupiah(order.estimatedPrice)

        var pricePerKg = 8000.0
        FirebaseHelper.servicesRef.orderByChild("name").equalTo(order.serviceType)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    for (serviceSnapshot in snapshot.children) {
                        val service = serviceSnapshot.getValue(Service::class.java)
                        if (service != null) {
                            pricePerKg = service.pricePerKg
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        var actualPrice = 0.0
        etWeight.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val weight = PriceCalculator.parseWeight(s.toString())
                actualPrice = weight * pricePerKg
                tvNewPrice.text = PriceCalculator.formatRupiah(actualPrice)
            }
        })

        AlertDialog.Builder(requireContext())
            .setTitle("Input Berat Aktual")
            .setView(dialogView)
            .setPositiveButton("Lanjut ke Pembayaran") { _, _ ->
                val weight = PriceCalculator.parseWeight(etWeight.text.toString())
                if (weight > 0) {
                    val finalPrice = weight * pricePerKg
                    val updates = mapOf(
                        "actualWeight" to weight,
                        "actualPrice" to finalPrice,
                        "estimatedPrice" to finalPrice
                    )
                    FirebaseHelper.ordersRef.child(order.id).updateChildren(updates)
                        .addOnSuccessListener {
                            Toast.makeText(requireContext(), "Berat dan harga diperbarui", Toast.LENGTH_SHORT).show()
                            showPaymentDialog(order, finalPrice)
                        }
                        .addOnFailureListener {
                            Toast.makeText(requireContext(), "Gagal: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    Toast.makeText(requireContext(), "Masukkan berat yang valid", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ========== DIALOG PEMBAYARAN ==========

    private fun showPaymentDialog(order: Order, totalAmount: Double) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_payment, null)
        val tvCustomerInfo = dialogView.findViewById<TextView>(R.id.tvCustomerInfo)
        val tvServiceInfo = dialogView.findViewById<TextView>(R.id.tvServiceInfo)
        val tvWeightInfo = dialogView.findViewById<TextView>(R.id.tvWeightInfo)
        val tvTotalAmount = dialogView.findViewById<TextView>(R.id.tvTotalAmount)
        val etPaidAmount = dialogView.findViewById<EditText>(R.id.etPaidAmount)
        val tvChange = dialogView.findViewById<TextView>(R.id.tvChange)

        val actualWeight = if (order.actualWeight > 0) order.actualWeight else order.estimatedWeight
        tvCustomerInfo.text = "Pelanggan: ${order.customerName}"
        tvServiceInfo.text = "Layanan: ${order.serviceType}"
        tvWeightInfo.text = "Berat: ${String.format("%.1f", actualWeight)} kg"
        tvTotalAmount.text = PriceCalculator.formatRupiah(totalAmount)

        etPaidAmount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val paid = PriceCalculator.parseWeight(s.toString())
                val change = paid - totalAmount
                if (change >= 0) {
                    tvChange.text = PriceCalculator.formatRupiah(change)
                    tvChange.setTextColor(resources.getColor(R.color.accent, null))
                } else {
                    tvChange.text = "Rp 0 (Kurang ${PriceCalculator.formatRupiah(-change)})"
                    tvChange.setTextColor(resources.getColor(R.color.red, null))
                }
            }
        })

        AlertDialog.Builder(requireContext())
            .setTitle("💰 Pembayaran")
            .setView(dialogView)
            .setPositiveButton("Cetak Struk") { _, _ ->
                val paidAmount = PriceCalculator.parseWeight(etPaidAmount.text.toString())
                val changeAmount = paidAmount - totalAmount
                showFullReceiptWithPayment(order, totalAmount, paidAmount, changeAmount)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ========== NOTA LENGKAP ==========

    private fun showFullReceiptDialog(order: Order) {
        val totalAmount = if (order.actualPrice > 0) order.actualPrice else order.estimatedPrice
        val paidAmount = order.paidAmount
        val changeAmount = order.changeAmount
        val receipt = generateReceiptText(order, totalAmount, paidAmount, changeAmount)
        showReceiptDialog(receipt, order)
    }

    private fun showFullReceiptWithPayment(order: Order, total: Double, paid: Double, change: Double) {
        val updates = mapOf<String, Any>(
            "paidAmount" to paid,
            "changeAmount" to change
        )
        FirebaseHelper.ordersRef.child(order.id).updateChildren(updates)
            .addOnSuccessListener {
                android.util.Log.d("Receipt", "Payment data saved: paid=$paid, change=$change")
            }
            .addOnFailureListener { e ->
                android.util.Log.e("Receipt", "Failed to save payment: ${e.message}")
            }

        val receipt = generateReceiptText(order, total, paid, change)
        showReceiptDialog(receipt, order)
    }

    private fun generateReceiptText(order: Order, total: Double, paid: Double, change: Double): String {
        val actualWeight = if (order.actualWeight > 0) order.actualWeight else order.estimatedWeight
        val pricePerKg = if (actualWeight > 0) total / actualWeight else 0.0

        return """
            ═══════════════════════════════════
                      D'LAUNDRY
            ═══════════════════════════════════
                       STRUK
            ═══════════════════════════════════
            No. Order    : ${order.id.take(8).uppercase()}
            Tanggal      : ${order.getFormattedDate()}
            Pelanggan    : ${order.customerName}
            Telepon      : ${if (order.customerPhone.isNotEmpty()) order.customerPhone else "-"}
            ═══════════════════════════════════
            Layanan      : ${order.serviceType}
            Berat        : ${String.format("%.1f", actualWeight)} kg
            Harga/kg     : ${PriceCalculator.formatRupiah(pricePerKg)}
            ═══════════════════════════════════
            SUBTOTAL     : ${PriceCalculator.formatRupiah(total)}
            ═══════════════════════════════════
            Uang Dibayar : ${PriceCalculator.formatRupiah(paid)}
            Kembalian    : ${PriceCalculator.formatRupiah(change)}
            ═══════════════════════════════════
            Status       : ${order.getStatusDisplay()}
            Estimasi     : ${order.getFormattedEstimateDate()}
            ═══════════════════════════════════
            Terima kasih telah menggunakan
            layanan D'Laundry!
            ═══════════════════════════════════
        """.trimIndent()
    }

    // ========== DIALOG NOTA DENGAN TOMBOL ==========

    private fun showReceiptDialog(receipt: String, order: Order) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_receipt_full, null)
        val tvReceiptContent = dialogView.findViewById<TextView>(R.id.tvReceiptContent)
        val btnShareWA = dialogView.findViewById<Button>(R.id.btnShareWA)
        val btnShareEmail = dialogView.findViewById<Button>(R.id.btnShareEmail)
        val btnPrintPacking = dialogView.findViewById<Button>(R.id.btnPrintPacking)

        tvReceiptContent.text = receipt

        btnShareWA.setOnClickListener {
            shareToWhatsApp(receipt, order.customerPhone)
        }

        btnShareEmail.setOnClickListener {
            shareToEmailDirect(receipt, order)
        }

        btnPrintPacking.setOnClickListener {
            printPackingReceipt(order)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("🧾 STRUK PEMBAYARAN")
            .setView(dialogView)
            .setPositiveButton("Tutup", null)
            .show()
    }

    // ========== SHARE WHATSAPP ==========

    private fun shareToWhatsApp(receipt: String, phone: String) {
        val cleanPhone = phone.replace(" ", "").replace("-", "").replace("+", "")
            .replace("(", "").replace(")", "").replace(".", "")

        if (cleanPhone.isEmpty()) {
            Toast.makeText(requireContext(), "Nomor telepon tidak tersedia", Toast.LENGTH_SHORT).show()
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, receipt)
            }
            intent.setPackage("com.whatsapp")
            startActivity(Intent.createChooser(intent, "Kirim via WhatsApp"))
            return
        }

        val formattedPhone = if (cleanPhone.startsWith("0")) {
            "62${cleanPhone.substring(1)}"
        } else if (cleanPhone.startsWith("62")) {
            cleanPhone
        } else {
            "62$cleanPhone"
        }

        try {
            val url = "https://wa.me/$formattedPhone?text=${URLEncoder.encode(receipt, "UTF-8")}"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            intent.setPackage("com.whatsapp")
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "WhatsApp tidak terinstall", Toast.LENGTH_SHORT).show()
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, receipt)
            }
            startActivity(Intent.createChooser(fallbackIntent, "Kirim Nota"))
        }
    }

    // ========== SHARE EMAIL ==========

    private fun shareToEmailDirect(receipt: String, order: Order) {
        val customerId = order.customerId

        if (customerId.startsWith("offline")) {
            Toast.makeText(requireContext(), "Email tidak tersedia untuk pesanan offline", Toast.LENGTH_SHORT).show()
            return
        }

        FirebaseHelper.customersRef.child(customerId).get()
            .addOnSuccessListener { snapshot ->
                val email = snapshot.child("email").getValue(String::class.java) ?: ""
                if (email.isEmpty()) {
                    Toast.makeText(requireContext(), "Email customer tidak ditemukan", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "message/rfc822"
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                    putExtra(Intent.EXTRA_SUBJECT, "Struk Laundry D'Laundry - ${order.id.take(8).uppercase()}")
                    putExtra(Intent.EXTRA_TEXT, receipt)
                }
                startActivity(Intent.createChooser(intent, "Kirim Email ke $email"))
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Gagal mengambil email: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // ========== KONFIRMASI & TOLAK ==========

    private fun showConfirmDialog(order: Order) {
        AlertDialog.Builder(requireContext())
            .setTitle("Konfirmasi Pesanan")
            .setMessage("Terima pesanan dari ${order.customerName}?")
            .setPositiveButton("Terima") { _, _ ->
                updateOrderStatus(order.id, "antri")
                sendNotification(order.customerId, "✅ Pesanan Diterima",
                    "Pesanan Anda telah diterima dan akan segera diproses.")
            }
            .setNegativeButton("Tolak") { _, _ -> showRejectDialog(order) }
            .show()
    }

    private fun showRejectDialog(order: Order) {
        val input = EditText(requireContext())
        input.hint = "Masukkan alasan penolakan"

        AlertDialog.Builder(requireContext())
            .setTitle("Tolak Pesanan")
            .setMessage("Apakah Anda yakin ingin menolak pesanan ini?")
            .setView(input)
            .setPositiveButton("Tolak") { _, _ ->
                val reason = input.text.toString()
                if (reason.isNotEmpty()) {
                    val updates = mapOf(
                        "status" to "ditolak",
                        "rejectionReason" to reason
                    )
                    FirebaseHelper.ordersRef.child(order.id).updateChildren(updates)
                        .addOnSuccessListener {
                            sendNotification(order.customerId, "❌ Pesanan Ditolak",
                                "Maaf, pesanan Anda ditolak. Alasan: $reason")
                            Toast.makeText(requireContext(), "Pesanan ditolak", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    Toast.makeText(requireContext(), "Harus mengisi alasan", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ========== UPDATE STATUS ==========

    private fun showUpdateStatusDialog(order: Order) {
        val statuses = listOf("antri", "cuci", "setrika", "selesai")
        val currentIndex = statuses.indexOf(order.status)
        val nextStatus = if (currentIndex + 1 < statuses.size) statuses[currentIndex + 1] else null

        if (nextStatus == null) {
            Toast.makeText(requireContext(), "Pesanan sudah selesai", Toast.LENGTH_SHORT).show()
            return
        }

        val statusDisplay = when (nextStatus) {
            "antri" -> "Dalam Antrian"
            "cuci" -> "Proses Cuci"
            "setrika" -> "Proses Setrika"
            "selesai" -> "Selesai"
            else -> nextStatus
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Update Status")
            .setMessage("Ubah status menjadi '$statusDisplay'?")
            .setPositiveButton("Update") { _, _ ->
                updateOrderStatus(order.id, nextStatus)
                sendNotification(order.customerId, "🔄 Status Pesanan Diupdate",
                    "Status pesanan Anda: $statusDisplay")
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun updateOrderStatus(orderId: String, newStatus: String) {
        FirebaseHelper.ordersRef.child(orderId).child("status").setValue(newStatus)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Status diperbarui", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Gagal: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // ========== NOTIFIKASI ==========

    private fun sendNotification(customerId: String, title: String, message: String) {
        val notificationId = FirebaseHelper.notificationsRef.push().key ?: ""
        val notification = Notification(
            id = notificationId,
            userId = customerId,
            userType = "customer",
            title = title,
            message = message,
            createdAt = System.currentTimeMillis()
        )
        FirebaseHelper.notificationsRef.child(notificationId).setValue(notification)
    }

    // ========== PESANAN OFFLINE ==========

    private fun showOfflineOrderDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_offline_order, null)
        val etCustomerName = dialogView.findViewById<EditText>(R.id.etCustomerName)
        val etPhone = dialogView.findViewById<EditText>(R.id.etPhone)
        val etEmail = dialogView.findViewById<EditText>(R.id.etEmail)
        val etWeight = dialogView.findViewById<EditText>(R.id.etWeight)
        val etNotes = dialogView.findViewById<EditText>(R.id.etNotes)
        val cardSelectService = dialogView.findViewById<View>(R.id.cardSelectService)
        val tvSelectedServiceName = dialogView.findViewById<TextView>(R.id.tvSelectedServiceName)

        var servicesList = listOf<Service>()
        var selectedService: Service? = null

        tvSelectedServiceName.text = "Memuat layanan..."
        cardSelectService.isEnabled = false

        val serviceListener = FirebaseHelper.servicesRef
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val tempList = mutableListOf<Service>()
                    for (serviceSnapshot in snapshot.children) {
                        val service = serviceSnapshot.getValue(Service::class.java)
                        if (service != null) {
                            val isAvailable = service.isAvailable ?: true
                            if (isAvailable) {
                                tempList.add(service)
                                android.util.Log.d("OfflineOrder", "Loaded: ${service.name}")
                            }
                        }
                    }
                    servicesList = tempList
                    android.util.Log.d("OfflineOrder", "Total services: ${servicesList.size}")

                    cardSelectService.isEnabled = true
                    if (servicesList.isNotEmpty()) {
                        selectedService = servicesList[0]
                        tvSelectedServiceName.text = selectedService!!.name
                        tvSelectedServiceName.setTextColor(resources.getColor(R.color.black, null))
                    } else {
                        tvSelectedServiceName.text = "Tidak ada layanan"
                        tvSelectedServiceName.setTextColor(resources.getColor(R.color.red, null))
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    cardSelectService.isEnabled = true
                    tvSelectedServiceName.text = "Error: ${error.message}"
                    tvSelectedServiceName.setTextColor(resources.getColor(R.color.red, null))
                    android.util.Log.e("OfflineOrder", "Error: ${error.message}")
                }
            })

        cardSelectService.setOnClickListener {
            if (servicesList.isEmpty()) {
                Toast.makeText(requireContext(), "Tidak ada layanan tersedia", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val serviceNames = servicesList.map { it.name }.toTypedArray()
            AlertDialog.Builder(requireContext())
                .setTitle("Pilih Layanan")
                .setItems(serviceNames) { _, which ->
                    selectedService = servicesList[which]
                    tvSelectedServiceName.text = selectedService!!.name
                    tvSelectedServiceName.setTextColor(resources.getColor(R.color.black, null))
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Tambah Pesanan Offline")
            .setView(dialogView)
            .setPositiveButton("Lanjut ke Pembayaran") { _, _ ->
                val name = etCustomerName.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                val email = etEmail.text.toString().trim()
                val weight = PriceCalculator.parseWeight(etWeight.text.toString())
                val notes = etNotes.text.toString().trim()

                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Nama pelanggan harus diisi", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (weight <= 0.0) {
                    Toast.makeText(requireContext(), "Berat harus diisi dan lebih dari 0", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (selectedService == null) {
                    Toast.makeText(requireContext(), "Pilih layanan terlebih dahulu", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val finalSelectedService = selectedService!!
                val estimatedPrice = weight * finalSelectedService.pricePerKg
                val estimatedFinishDate = System.currentTimeMillis() + (finalSelectedService.estimatedTime * 24L * 60L * 60L * 1000L)

                val orderId = FirebaseHelper.ordersRef.push().key ?: ""
                val order = Order(
                    id = orderId,
                    customerId = "offline_${System.currentTimeMillis()}",
                    customerName = name,
                    customerPhone = phone,
                    serviceType = finalSelectedService.name,
                    estimatedWeight = weight,
                    actualWeight = weight,
                    estimatedPrice = estimatedPrice,
                    actualPrice = estimatedPrice,
                    status = "antri",
                    orderDate = System.currentTimeMillis(),
                    estimatedFinishDate = estimatedFinishDate,
                    notes = if (notes.isNotEmpty()) notes else "Pesanan offline"
                )

                FirebaseHelper.ordersRef.child(orderId).setValue(order)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "✅ Pesanan offline berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                        FirebaseHelper.servicesRef.removeEventListener(serviceListener)
                        showPaymentDialog(order, estimatedPrice)
                    }
                    .addOnFailureListener { error ->
                        Toast.makeText(requireContext(), "Gagal: ${error.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal") { _, _ ->
                FirebaseHelper.servicesRef.removeEventListener(serviceListener)
            }
            .show()
    }

    // ========== HASIL REQUEST PERMISSION ==========

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_BLUETOOTH_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                // Izin diberikan, cetak ulang order yang pending
                pendingPrintOrder?.let {
                    bluetoothHelper.printPackingReceipt(it)
                    pendingPrintOrder = null
                }
            } else {
                Toast.makeText(requireContext(), "Izin Bluetooth diperlukan untuk mencetak nota packing", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        bluetoothHelper.onActivityResult(requestCode, resultCode)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}