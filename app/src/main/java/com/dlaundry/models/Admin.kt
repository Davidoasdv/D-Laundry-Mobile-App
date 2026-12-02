package com.dlaundry.models

data class Admin(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val userType: String = "admin"
)