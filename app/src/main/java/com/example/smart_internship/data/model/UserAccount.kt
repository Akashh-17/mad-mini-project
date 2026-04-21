package com.example.smart_internship.data.model

data class UserAccount(
    val uid: String = "",
    val userId: String = "",
    val role: String = RoleType.STUDENT.name,
    val fullName: String = "",
    val email: String = "",
    val profileImageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

