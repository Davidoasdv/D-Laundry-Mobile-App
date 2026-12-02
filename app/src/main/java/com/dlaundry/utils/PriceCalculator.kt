package com.dlaundry.utils

object PriceCalculator {

    fun calculatePrice(weight: Double, pricePerKg: Double): Double {
        return weight * pricePerKg
    }

    fun calculateEstimatedFinishDate(days: Int, orderDate: Long): Long {
        return orderDate + (days * 24 * 60 * 60 * 1000L)
    }

    fun formatRupiah(amount: Double): String {
        return "Rp ${String.format("%,.0f", amount)}"
    }

    fun parseWeight(weightStr: String): Double {
        val cleanStr = weightStr.replace(",", ".")
        return cleanStr.toDoubleOrNull() ?: 0.0
    }
}
