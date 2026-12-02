package com.dlaundry.models

data class ItemType(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val weightRange: String = "",
    val averageWeight: Float = 0.0f,
    val isActive: Boolean = true
)