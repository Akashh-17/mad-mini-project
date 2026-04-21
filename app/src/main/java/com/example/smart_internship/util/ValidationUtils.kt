package com.example.smart_internship.util

import android.util.Patterns

object ValidationUtils {
    fun isEmailValid(email: String): Boolean = Patterns.EMAIL_ADDRESS.matcher(email).matches()

    fun isStrongPassword(password: String): Boolean = password.length >= 6
}

