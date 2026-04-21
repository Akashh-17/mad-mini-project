package com.example.smart_internship.ui.student

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.smart_internship.R
import com.example.smart_internship.data.model.Job
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.common.BundleKeys
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.example.smart_internship.util.ResultState
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.chip.Chip
import java.text.SimpleDateFormat
import java.util.*

class JobDetailsFragment : Fragment(R.layout.fragment_job_details_redesign) {

    private val viewModel: StudentJobsViewModel by activityViewModels {
        SimpleViewModelFactory {
            StudentJobsViewModel(
                ServiceLocator.provideJobRepository(requireContext()),
                ServiceLocator.provideApplicationRepository(),
                ServiceLocator.provideProfileRepository(),
                ServiceLocator.provideRecommendationRepository()
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        @Suppress("DEPRECATION")
        val job = arguments?.getSerializable(BundleKeys.KEY_JOB) as? Job ?: return
        
        // Header Card
        view.findViewById<TextView>(R.id.tvJobTitle).text = job.title
        view.findViewById<TextView>(R.id.tvCompanyName).text = job.companyName
        view.findViewById<TextView>(R.id.tvLocation).text = job.location
        view.findViewById<TextView>(R.id.tvMode).text = job.mode
        view.findViewById<TextView>(R.id.tvSalary).text = job.stipendOrSalary
        
        // Description Card
        view.findViewById<TextView>(R.id.tvDescription).text = job.description
        
        // Skills Card with ChipGroup
        val chipGroup = view.findViewById<ChipGroup>(R.id.chipGroupSkills)
        chipGroup.removeAllViews()
        job.skillsRequired.forEach { skill ->
            val chip = Chip(requireContext()).apply {
                text = skill
                isClickable = false
                isCheckable = false
            }
            chipGroup.addView(chip)
        }
        
        // Deadline Card - Format the timestamp
        val deadlineText = if (job.applicationDeadline > 0) {
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                .format(Date(job.applicationDeadline))
        } else {
            "No deadline"
        }
        view.findViewById<TextView>(R.id.tvDeadline).text = deadlineText
        
        // Apply Button
        view.findViewById<MaterialButton>(R.id.btnApply).setOnClickListener {
            val uid = ServiceLocator.provideAuthRepository().currentUserId() ?: return@setOnClickListener
            viewModel.apply(job, uid)
        }

        viewModel.applyState.observe(viewLifecycleOwner) {
            when (it) {
                is ResultState.Error -> Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                is ResultState.Success -> Toast.makeText(requireContext(), getString(R.string.application_success), Toast.LENGTH_SHORT).show()
                else -> Unit
            }
        }
    }
}
