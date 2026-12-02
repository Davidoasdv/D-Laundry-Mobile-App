package com.dlaundry.utils

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Intent
import androidx.fragment.app.Fragment
import com.dlaundry.models.Order
import java.io.IOException
import java.util.*
import java.util.concurrent.Executors

class BluetoothPrinterHelper(
    private val fragment: Fragment,
    private val onPrintSuccess: () -> Unit,
    private val onPrintFailed: (String) -> Unit
) {

    companion object {
        private const val REQUEST_ENABLE_BT = 1001
        private val UUID_SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    // Gunakan lateinit var agar tidak ada smart cast issue
    private lateinit var bluetoothAdapter: BluetoothAdapter
    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: java.io.OutputStream? = null
    private var pendingPrintText: String = ""

    // ========== CEK DAN MULAI PROSES CETAK ==========

    fun print(text: String) {
        pendingPrintText = text

        // Cek apakah device support Bluetooth
        val adapter = BluetoothAdapter.getDefaultAdapter()
        if (adapter == null) {
            onPrintFailed("Device tidak mendukung Bluetooth")
            return
        }
        bluetoothAdapter = adapter

        // Cek apakah Bluetooth aktif
        if (!bluetoothAdapter.isEnabled) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            fragment.startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT)
            return
        }

        // Ambil daftar perangkat yang sudah terpair
        val pairedDevices = bluetoothAdapter.bondedDevices
        if (pairedDevices.isEmpty()) {
            onPrintFailed("Tidak ada perangkat Bluetooth terpasang")
            return
        }

        // Tampilkan dialog pilih printer
        showDevicePicker(pairedDevices, text)
    }

    // ========== TAMPILKAN DIALOG PILIH PRINTER ==========

    private fun showDevicePicker(devices: Set<BluetoothDevice>, text: String) {
        val deviceNames = devices.map { it.name }.toTypedArray()

        androidx.appcompat.app.AlertDialog.Builder(fragment.requireContext())
            .setTitle("Pilih Printer Bluetooth")
            .setItems(deviceNames) { _, which ->
                val device = devices.elementAt(which)
                connectAndPrint(device, text)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ========== KONEKSI DAN CETAK ==========

    private fun connectAndPrint(device: BluetoothDevice, text: String) {
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            try {
                // Buat koneksi ke printer
                bluetoothSocket = device.createRfcommSocketToServiceRecord(UUID_SPP)
                bluetoothSocket?.connect()

                // Dapatkan output stream
                outputStream = bluetoothSocket?.outputStream

                // Kirim data ke printer
                val data = text.toByteArray()
                outputStream?.write(data)
                outputStream?.flush()

                // Tutup koneksi
                closeConnection()

                // Notifikasi sukses
                fragment.requireActivity().runOnUiThread {
                    onPrintSuccess()
                }

            } catch (e: IOException) {
                e.printStackTrace()
                closeConnection()
                fragment.requireActivity().runOnUiThread {
                    onPrintFailed("Gagal mencetak: ${e.message}")
                }
            }
        }
    }

    // ========== TUTUP KONEKSI ==========

    private fun closeConnection() {
        try {
            outputStream?.close()
            bluetoothSocket?.close()
        } catch (e: IOException) {
            e.printStackTrace()
        } finally {
            outputStream = null
            bluetoothSocket = null
        }
    }

    // ========== HANDLE HASIL REQUEST ENABLE BLUETOOTH ==========

    fun onActivityResult(requestCode: Int, resultCode: Int) {
        if (requestCode == REQUEST_ENABLE_BT && resultCode == Activity.RESULT_OK) {
            // Bluetooth sudah aktif, coba cetak ulang
            if (pendingPrintText.isNotEmpty()) {
                print(pendingPrintText)
            }
        }
    }

    // ========== CETAK NOTA PACKING ==========

    fun printPackingReceipt(order: Order) {
        val actualWeight = if (order.actualWeight > 0) order.actualWeight else order.estimatedWeight
        val totalAmount = if (order.actualPrice > 0) order.actualPrice else order.estimatedPrice

        val receipt = """
            ═══════════════════════════════
                  D'LAUNDRY
            ═══════════════════════════════
            📦 NOTA PACKING
            ═══════════════════════════════
            No. Order   : ${order.id.take(8).uppercase()}
            Pelanggan   : ${order.customerName}
            Layanan     : ${order.serviceType}
            Berat       : ${String.format("%.1f", actualWeight)} kg
            Total       : ${PriceCalculator.formatRupiah(totalAmount)}
            Estimasi    : ${order.getFormattedEstimateDate()}
            ═══════════════════════════════
            📌 Jangan tertukar!
            ═══════════════════════════════
        """.trimIndent()

        androidx.appcompat.app.AlertDialog.Builder(fragment.requireContext())
            .setTitle("📦 Nota Packing")
            .setMessage(receipt)
            .setPositiveButton("🖨️ Cetak Bluetooth") { _, _ ->
                print(receipt)
            }
            .setNegativeButton("Tutup", null)
            .show()
    }
}