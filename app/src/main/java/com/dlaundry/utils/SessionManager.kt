package com.dlaundry.utils

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("dlaundry_prefs", Context.MODE_PRIVATE)

    fun saveCustomer(id: String, name: String, email: String, phone: String, address: String) {
        prefs.edit().apply {
            putString("user_id", id)
            putString("user_name", name)
            putString("user_email", email)
            putString("user_phone", phone)
            putString("user_address", address)
            putString("user_type", "customer")
            putBoolean("is_logged_in", true)
            apply()
        }
    }

    fun saveAdmin(id: String, name: String, email: String, phone: String) {
        prefs.edit().apply {
            putString("user_id", id)
            putString("user_name", name)
            putString("user_email", email)
            putString("user_phone", phone)
            putString("user_type", "admin")
            putBoolean("is_logged_in", true)
            apply()
        }
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean("is_logged_in", false)
    fun getUserId(): String = prefs.getString("user_id", "") ?: ""
    fun getUserName(): String = prefs.getString("user_name", "") ?: ""
    fun getUserEmail(): String = prefs.getString("user_email", "") ?: ""
    fun getUserPhone(): String = prefs.getString("user_phone", "") ?: ""
    fun getUserAddress(): String = prefs.getString("user_address", "") ?: ""
    fun getUserType(): String = prefs.getString("user_type", "") ?: ""

    fun logout() {
        prefs.edit().clear().apply()
        FirebaseHelper.auth.signOut()
    }
}