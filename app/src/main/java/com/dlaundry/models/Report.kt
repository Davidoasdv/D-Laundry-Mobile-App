package com.dlaundry.models

data class Report(
    val id: String = "",
    val periodStart: String = "",
    val periodEnd: String = "",
    val totalOrders: Int = 0,
    val totalRevenue: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)