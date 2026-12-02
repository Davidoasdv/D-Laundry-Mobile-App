package com.dlaundry.utils

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.storage.FirebaseStorage

object FirebaseHelper {
    val auth: FirebaseAuth = FirebaseAuth.getInstance()
    val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    val storage: FirebaseStorage = FirebaseStorage.getInstance()

    // References sesuai class diagram skripsi
    val customersRef = database.getReference("customers")
    val adminsRef = database.getReference("admins")
    val ordersRef = database.getReference("orders")
    val servicesRef = database.getReference("services")
    val orderItemsRef = database.getReference("order_items")
    val itemTypesRef = database.getReference("item_types")
    val notificationsRef = database.getReference("notifications")
    val reportsRef = database.getReference("reports")

    // Helper function
    fun getUserRef(userType: String, userId: String) = when (userType) {
        "customer" -> customersRef.child(userId)
        "admin" -> adminsRef.child(userId)
        else -> customersRef.child(userId)
    }
}