package com.example.smart_internship.ui.recruiter

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.smart_internship.R
import com.example.smart_internship.data.model.Job
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.example.smart_internship.util.ResultState
import com.google.android.material.button.MaterialButton
import com.google.android.material.datepicker.MaterialDatePicker

class PostJobFragment : Fragment(R.layout.fragment_post_job) {

    private val viewModel: RecruiterJobsViewModel by activityViewModels {
        SimpleViewModelFactory { RecruiterJobsViewModel(ServiceLocator.provideJobRepository(requireContext())) }
    }

    private var deadlineMillis: Long = System.currentTimeMillis()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val company = view.findViewById<EditText>(R.id.etCompany)
        val title = view.findViewById<EditText>(R.id.etTitle)
        val description = view.findViewById<EditText>(R.id.etDescription)
        val location = view.findViewById<EditText>(R.id.etLocation)
        val type = view.findViewById<EditText>(R.id.etType)
        val mode = view.findViewById<EditText>(R.id.etMode)
        val salary = view.findViewById<EditText>(R.id.etSalary)
        val skills = view.findViewById<EditText>(R.id.etSkills)

        view.findViewById<MaterialButton>(R.id.btnPickDeadline).setOnClickListener {
            MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.select_deadline)
                .build()
                .apply {
                    addOnPositiveButtonClickListener { deadlineMillis = it }
                }
                .show(childFragmentManager, "deadline")
        }

        view.findViewById<MaterialButton>(R.id.btnSubmitJob).setOnClickListener {
            val uid = ServiceLocator.provideAuthRepository().currentUserId() ?: return@setOnClickListener
            if (company.text.isNullOrBlank() || title.text.isNullOrBlank()) {
                Toast.makeText(requireContext(), R.string.required_field, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.postJob(
                Job(
                    recruiterId = uid,
                    companyName = company.text.toString().trim(),
                    title = title.text.toString().trim(),
                    description = description.text.toString().trim(),
                    location = location.text.toString().trim(),
                    type = type.text.toString().trim().ifBlank { "internship" },
                    mode = mode.text.toString().trim().ifBlank { "remote" },
                    stipendOrSalary = salary.text.toString().trim(),
                    skillsRequired = skills.text.toString().split(",").map { it.trim() }.filter { it.isNotBlank() },
                    applicationDeadline = deadlineMillis
                )
            )
        }

        viewModel.postState.observe(viewLifecycleOwner) {
            when (it) {
                is ResultState.Success -> Toast.makeText(requireContext(), R.string.job_posted, Toast.LENGTH_SHORT).show()
                is ResultState.Error -> Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                else -> Unit
            }
        }
    }
}

