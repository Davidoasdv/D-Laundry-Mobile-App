package com.dlaundry.models

import com.google.firebase.database.IgnoreExtraProperties
import java.io.Serializable
import java.text.SimpleDateFormat
import java.util.*

@IgnoreExtraProperties
data class Order(
    val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val serviceType: String = "reguler",
    val estimatedWeight: Double = 0.0,
    val actualWeight: Double = 0.0,
    val estimatedPrice: Double = 0.0,
    val actualPrice: Double = 0.0,
    val paidAmount: Double = 0.0,
    val changeAmount: Double = 0.0,
    val status: String = "menunggu_konfirmasi",
    val orderDate: Long = System.currentTimeMillis(),
    val estimatedFinishDate: Long = 0,
    val pickupdate: Long = 0,
    val notes: String = "",
    val rejectionReason: String = "",
    val adminId: String = ""
) : Serializable {

    fun getStatusDisplay(): String {
        return when (status) {
            "menunggu_konfirmasi" -> "Menunggu Konfirmasi"
            "antri" -> "Dalam Antrian"
            "cuci" -> "Proses Cuci"
            "setrika" -> "Proses Setrika"
            "selesai" -> "Selesai"
            "diambil" -> "Sudah Diambil"
            "ditolak" -> "Ditolak"
            else -> status
        }
    }

    fun getStatusColor(): Int {
        return when (status) {
            "menunggu_konfirmasi" -> 0xFFFFC107.toInt()
            "antri", "cuci", "setrika" -> 0xFF2196F3.toInt()
            "selesai" -> 0xFF4CAF50.toInt()
            "diambil" -> 0xFF9E9E9E.toInt()
            "ditolak" -> 0xFFF44336.toInt()
            else -> 0xFF333333.toInt()
        }
    }

    fun getProgress(): Int {
        return when (status) {
            "menunggu_konfirmasi" -> 0
            "antri" -> 20
            "cuci" -> 40
            "setrika" -> 70
            "selesai" -> 90
            "diambil" -> 100
            else -> 0
        }
    }

    fun getFormattedDate(): String {
        val date = Date(orderDate)
        val format = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id"))
        return format.format(date)
    }

    fun getFormattedEstimateDate(): String {
        val date = Date(estimatedFinishDate)
        val format = SimpleDateFormat("dd/MM/yyyy", Locale("id"))
        return format.format(date)
    }
}