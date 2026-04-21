package com.example.smart_internship.data.model

data class AuthRequest(
    val fullName: String,
    val email: String,
    val password: String,
    val roleType: RoleType
)
