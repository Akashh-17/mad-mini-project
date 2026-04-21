package com.example.smart_internship.ui.student

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.smart_internship.R
import com.google.android.material.bottomnavigation.BottomNavigationView

class StudentMainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }

        val nav = findViewById<BottomNavigationView>(R.id.studentBottomNav)
        nav.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.menu_student_home -> open(StudentDashboardFragment())
                R.id.menu_student_jobs -> open(BrowseJobsFragment())
                R.id.menu_student_apply -> open(MyApplicationsFragment())
                R.id.menu_student_analytics -> open(StudentAnalyticsFragment())
                R.id.menu_student_profile -> open(StudentProfileFragment())
            }
            true
        }

        if (savedInstanceState == null) {
            nav.selectedItemId = R.id.menu_student_home
        }
    }

    fun open(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.studentContainer, fragment)
            .commit()
    }

    fun openDetails(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.studentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }
}

