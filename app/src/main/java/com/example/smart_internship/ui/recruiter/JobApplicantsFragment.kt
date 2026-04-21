package com.example.smart_internship.ui.recruiter

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.adapter.ApplicantAdapter

class JobApplicantsFragment : Fragment(R.layout.fragment_job_applicants) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val jobId = arguments?.getString("jobId") ?: return
        
        val tvHeader = view.findViewById<TextView>(R.id.tvJobTitle)
        val adapter = ApplicantAdapter(
            onDetail = { app ->
                (activity as? RecruiterMainActivity)?.openDetails(
                    ApplicantDetailsFragment().apply {
                        arguments = Bundle().apply { putSerializable("application", app) }
                    }
                )
            },
            onShortlist = { app ->
                // Will be handled through fragment activity
            },
            onReject = { app ->
                // Will be handled through fragment activity
            }
        )

        view.findViewById<RecyclerView>(R.id.rvJobApplicants).apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = adapter
        }

        tvHeader.text = "Applicants"
        // In a real implementation, would fetch and observe applicants for this jobId
    }
}

