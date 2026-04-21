package com.example.smart_internship.ui.recruiter

import android.os.Bundle
import android.view.View
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.JobApplication
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.adapter.ApplicantAdapter
import com.example.smart_internship.ui.common.BundleKeys
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.google.android.material.button.MaterialButton

class ApplicantsFragment : Fragment(R.layout.fragment_applicants) {

    private val viewModel: RecruiterApplicantsViewModel by activityViewModels {
        SimpleViewModelFactory { RecruiterApplicantsViewModel(ServiceLocator.provideApplicationRepository()) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val searchEt = view.findViewById<EditText>(R.id.etSearchApplicants)
        val adapter = ApplicantAdapter(
            onDetail = { app ->
                (activity as? RecruiterMainActivity)?.openDetails(
                    ApplicantDetailsFragment().apply {
                        arguments = Bundle().apply { putSerializable(BundleKeys.KEY_APPLICATION, app) }
                    }
                )
            },
            onShortlist = { app ->
                viewModel.updateStage(app, "SHORTLISTED", "Shortlisted")
            },
            onReject = { app ->
                viewModel.updateStage(app, "REJECTED", "Rejected")
            }
        )

        view.findViewById<RecyclerView>(R.id.rvApplicants).apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = adapter
        }

        val uid = ServiceLocator.provideAuthRepository().currentUserId() ?: return
        viewModel.observe(uid)

        fun applyFilters(apps: List<JobApplication>) {
            val query = searchEt.text.toString().trim()
            val visibleApps = apps.filter { !it.jobDeleted && !it.jobStatus.equals("deleted", true) && it.jobActive }
            val filtered = visibleApps.filter { app ->
                val searchMatch = query.isBlank() ||
                    app.studentName.contains(query, true) ||
                    app.jobTitle.contains(query, true)

                searchMatch
            }
            adapter.submitList(filtered)
        }

        viewModel.applicants.observe(viewLifecycleOwner) { apps ->
            applyFilters(apps)
        }

        view.findViewById<MaterialButton>(R.id.btnSearchApplicants).setOnClickListener {
            viewModel.applicants.value?.let { apps ->
                applyFilters(apps)
            }
        }

    }
}

