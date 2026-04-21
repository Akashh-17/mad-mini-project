package com.example.smart_internship.ui.recruiter

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.smart_internship.R
import com.google.android.material.bottomnavigation.BottomNavigationView

class RecruiterMainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recruiter_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }

        val nav = findViewById<BottomNavigationView>(R.id.recruiterBottomNav)
        nav.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.menu_recruiter_dashboard -> open(RecruiterDashboardFragment())
                R.id.menu_recruiter_applicants -> open(ApplicantsFragment())
                R.id.menu_recruiter_add_job -> open(PostJobFragment())
                R.id.menu_recruiter_manage_jobs -> open(ManageJobsFragment())
                R.id.menu_recruiter_profile -> open(RecruiterProfileFragment())
            }
            true
        }

        if (savedInstanceState == null) {
            nav.selectedItemId = R.id.menu_recruiter_dashboard
        }
    }

    fun open(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.recruiterContainer, fragment)
            .commit()
    }

    fun openDetails(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.recruiterContainer, fragment)
            .addToBackStack(null)
            .commit()
    }
}

