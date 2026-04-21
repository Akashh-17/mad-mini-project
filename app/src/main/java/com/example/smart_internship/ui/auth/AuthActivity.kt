package com.example.smart_internship.ui.auth

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.smart_internship.R

class AuthActivity : AppCompatActivity(), AuthNavigator {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_auth)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.authContainer, RoleSelectionFragment())
                .commit()
        }
    }

    override fun openLogin() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.authContainer, LoginFragment())
            .addToBackStack(null)
            .commit()
    }

    override fun openSignup() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.authContainer, SignupFragment())
            .addToBackStack(null)
            .commit()
    }
}

