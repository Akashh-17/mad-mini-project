package com.example.smart_internship.data.model

data class AppNotification(
    val notificationId: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "info",
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

