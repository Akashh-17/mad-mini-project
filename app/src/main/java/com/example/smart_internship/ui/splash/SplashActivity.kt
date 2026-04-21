package com.example.smart_internship.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smart_internship.R
import com.example.smart_internship.data.model.RoleType
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.auth.AuthActivity
import com.example.smart_internship.ui.recruiter.RecruiterMainActivity
import com.example.smart_internship.ui.student.StudentMainActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        lifecycleScope.launch {
            delay(1200)
            val authRepo = ServiceLocator.provideAuthRepository()
            val uid = authRepo.currentUserId()
            if (uid == null) {
                startActivity(Intent(this@SplashActivity, AuthActivity::class.java))
            } else {
                authRepo.fetchRole(uid).onSuccess { role ->
                    when (role) {
                        RoleType.STUDENT -> startActivity(Intent(this@SplashActivity, StudentMainActivity::class.java))
                        RoleType.RECRUITER -> startActivity(Intent(this@SplashActivity, RecruiterMainActivity::class.java))
                    }
                }.onFailure {
                    startActivity(Intent(this@SplashActivity, AuthActivity::class.java))
                }
            }
            finish()
        }
    }
}

