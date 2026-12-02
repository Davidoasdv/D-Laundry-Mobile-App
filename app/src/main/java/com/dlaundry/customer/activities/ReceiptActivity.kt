package com.dlaundry.admin.activities

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.dlaundry.R
import com.dlaundry.models.Order
import com.dlaundry.utils.PriceCalculator
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

class ReceiptActivity : AppCompatActivity() {

    private lateinit var order: Order
    private lateinit var customerEmail: String
    private lateinit var customerPhone: String
    private lateinit var tvOrderId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvCustomerName: TextView
    private lateinit var tvPhone: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvServiceType: TextView
    private lateinit var tvWeight: TextView
    private lateinit var tvPricePerKg: TextView
    private lateinit var tvTotal: TextView
    private lateinit var tvEstimateDate: TextView
    private lateinit var btnPrintBluetooth: Button
    private lateinit var btnShareWA: Button
    private lateinit var btnShareEmail: Button

    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null

    companion object {
        private const val REQUEST_ENABLE_BT = 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_receipt)

        // Ambil data dari intent
        order = intent.getSerializableExtra("order") as Order
        customerEmail = intent.getStringExtra("customerEmail") ?: ""
        customerPhone = intent.getStringExtra("customerPhone") ?: ""

        initViews()
        displayReceipt()
        setupButtons()
    }

    private fun initViews() {
        tvOrderId = findViewById(R.id.tvOrderId)
        tvDate = findViewById(R.id.tvDate)
        tvCustomerName = findViewById(R.id.tvCustomerName)
        tvPhone = findViewById(R.id.tvPhone)
        tvEmail = findViewById(R.id.tvEmail)
        tvServiceType = findViewById(R.id.tvServiceType)
        tvWeight = findViewById(R.id.tvWeight)
        tvPricePerKg = findViewById(R.id.tvPricePerKg)
        tvTotal = findViewById(R.id.tvTotal)
        tvEstimateDate = findViewById(R.id.tvEstimateDate)
        btnPrintBluetooth = findViewById(R.id.btnPrintBluetooth)
        btnShareWA = findViewById(R.id.btnShareWA)
        btnShareEmail = findViewById(R.id.btnShareEmail)
    }

    private fun displayReceipt() {
        val actualWeight = if (order.actualWeight > 0) order.actualWeight else order.estimatedWeight
        val actualPrice = if (order.actualPrice > 0) order.actualPrice else order.estimatedPrice
        val pricePerKg = if (actualWeight > 0) actualPrice / actualWeight else 0.0

        tvOrderId.text = order.id.take(8).uppercase()
        tvDate.text = order.getFormattedDate()
        tvCustomerName.text = order.customerName
        tvPhone.text = if (customerPhone.isNotEmpty()) customerPhone else "-"
        tvEmail.text = if (customerEmail.isNotEmpty()) customerEmail else "-"
        tvServiceType.text = order.serviceType
        tvWeight.text = String.format("%.1f kg", actualWeight)
        tvPricePerKg.text = PriceCalculator.formatRupiah(pricePerKg)
        tvTotal.text = PriceCalculator.formatRupiah(actualPrice)
        tvEstimateDate.text = "Estimasi selesai: ${order.getFormattedEstimateDate()}"
    }

    private fun setupButtons() {
        btnPrintBluetooth.setOnClickListener {
            showBluetoothDevicePicker()
        }

        btnShareWA.setOnClickListener {
            shareToWhatsApp()
        }

        btnShareEmail.setOnClickListener {
            shareToEmail()
        }
    }

    // ========== CETAK BLUETOOTH ==========

    private fun showBluetoothDevicePicker() {
        val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Device tidak mendukung Bluetooth", Toast.LENGTH_SHORT).show()
            return
        }

        if (!bluetoothAdapter.isEnabled) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT)
            return
        }

        val pairedDevices = bluetoothAdapter.bondedDevices
        if (pairedDevices.isEmpty()) {
            Toast.makeText(this, "Tidak ada perangkat Bluetooth terpasang", Toast.LENGTH_SHORT).show()
            return
        }

        val deviceNames = pairedDevices.map { it.name }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Pilih Printer Bluetooth")
            .setItems(deviceNames) { _, which ->
                val device = pairedDevices.elementAt(which)
                connectToPrinter(device)
            }
            .show()
    }

    private fun connectToPrinter(device: BluetoothDevice) {
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            try {
                bluetoothSocket = device.createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"))
                bluetoothSocket?.connect()
                outputStream = bluetoothSocket?.outputStream

                val receiptText = generateReceiptText()
                outputStream?.write(receiptText.toByteArray())
                outputStream?.flush()

                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(this, "Struk berhasil dicetak", Toast.LENGTH_SHORT).show()
                }

                bluetoothSocket?.close()
            } catch (e: Exception) {
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(this, "Gagal mencetak: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun generateReceiptText(): String {
        val actualWeight = if (order.actualWeight > 0) order.actualWeight else order.estimatedWeight
        val actualPrice = if (order.actualPrice > 0) order.actualPrice else order.estimatedPrice
        val pricePerKg = if (actualWeight > 0) actualPrice / actualWeight else 0.0

        return """
            
            
            ═══════════════════════════════
                  D'LAUNDRY
            ═══════════════════════════════
            No. Order   : ${order.id.take(8).uppercase()}
            Tanggal     : ${order.getFormattedDate()}
            Pelanggan   : ${order.customerName}
            ═══════════════════════════════
            Layanan     : ${order.serviceType}
            Berat       : ${String.format("%.1f", actualWeight)} kg
            Harga/kg    : ${PriceCalculator.formatRupiah(pricePerKg)}
            ═══════════════════════════════
            TOTAL       : ${PriceCalculator.formatRupiah(actualPrice)}
            ═══════════════════════════════
            Estimasi    : ${order.getFormattedEstimateDate()}
            ═══════════════════════════════
            Terima kasih!
            
            
        """.trimIndent()
    }

    // ========== KIRIM KE WHATSAPP ==========

    private fun shareToWhatsApp() {
        val phone = customerPhone.replace(" ", "").replace("-", "")
        val message = generateReceiptText()

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra(Intent.EXTRA_STREAM, Uri.parse("smsto:$phone"))
        }

        intent.setPackage("com.whatsapp")
        startActivity(Intent.createChooser(intent, "Kirim via WhatsApp"))
    }

    // ========== KIRIM KE EMAIL ==========

    private fun shareToEmail() {
        val email = customerEmail
        if (email.isEmpty()) {
            Toast.makeText(this, "Email customer tidak tersedia", Toast.LENGTH_SHORT).show()
            return
        }

        val subject = "Struk Laundry D'Laundry - ${order.id.take(8).uppercase()}"
        val body = generateReceiptText()

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "message/rfc822"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }

        startActivity(Intent.createChooser(intent, "Kirim Email"))
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_ENABLE_BT && resultCode == RESULT_OK) {
            showBluetoothDevicePicker()
        }
    }
}