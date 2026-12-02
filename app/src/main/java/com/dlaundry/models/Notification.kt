package com.dlaundry.models

data class Notification(
    val id: String = "",
    val userId: String = "",
    val userType: String = "",
    val title: String = "",
    val message: String = "",
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun getFormattedTime(): String {
        val date = java.util.Date(createdAt)
        val format = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale("id"))
        return format.format(date)
    }
}