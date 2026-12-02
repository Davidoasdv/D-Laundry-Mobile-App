package com.dlaundry.models

data class Customer(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val registeredDate: Long = System.currentTimeMillis()
)