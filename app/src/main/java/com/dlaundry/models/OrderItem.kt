package com.dlaundry.models

data class OrderItem(
    val orderId: String = "",
    val itemTypeId: String = "",
    val quantity: Int = 0,
    val notes: String = ""
)