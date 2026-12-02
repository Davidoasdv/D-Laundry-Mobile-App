package com.dlaundry.models

data class Service(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val pricePerKg: Double = 8000.0,
    val estimatedTime: Int = 3,
    val isAvailable: Boolean = true
)