package com.example.smart_internship.ui.recruiter

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.smart_internship.R
import com.example.smart_internship.data.model.Job
import com.example.smart_internship.di.ServiceLocator
import com.google.android.material.button.MaterialButton
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EditJobFragment : Fragment(R.layout.fragment_edit_job) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        @Suppress("DEPRECATION")
        val job = arguments?.getSerializable("job") as? Job ?: return
        var deadlineMillis = job.applicationDeadline

        val etCompany = view.findViewById<EditText>(R.id.etEditCompany)
        val etTitle = view.findViewById<EditText>(R.id.etEditJobTitle)
        val etDescription = view.findViewById<EditText>(R.id.etEditJobDescription)
        val etLocation = view.findViewById<EditText>(R.id.etEditLocation)
        val etType = view.findViewById<EditText>(R.id.etEditType)
        val etMode = view.findViewById<EditText>(R.id.etEditMode)
        val etSalary = view.findViewById<EditText>(R.id.etEditJobSalary)
        val etSkills = view.findViewById<EditText>(R.id.etEditSkills)
        val tvDeadline = view.findViewById<TextView>(R.id.tvEditDeadline)

        val btnPickDeadline = view.findViewById<MaterialButton>(R.id.btnPickEditDeadline)
        val btnSave = view.findViewById<MaterialButton>(R.id.btnSaveJob)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnCancelEdit)

        etCompany.setText(job.companyName)
        etTitle.setText(job.title)
        etDescription.setText(job.description)
        etLocation.setText(job.location)
        etType.setText(job.type)
        etMode.setText(job.mode)
        etSalary.setText(job.stipendOrSalary)
        etSkills.setText(job.skillsRequired.joinToString(", "))
        tvDeadline.text = formatDate(deadlineMillis)

        btnPickDeadline.setOnClickListener {
            MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.select_deadline)
                .setSelection(deadlineMillis)
                .build()
                .apply {
                    addOnPositiveButtonClickListener { picked ->
                        deadlineMillis = picked
                        tvDeadline.text = formatDate(picked)
                    }
                }
                .show(childFragmentManager, "edit_deadline")
        }

        btnSave.setOnClickListener {
            if (etCompany.text.toString().trim().isBlank() || etTitle.text.toString().trim().isBlank()) {
                Toast.makeText(requireContext(), R.string.required_field, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val updated = job.copy(
                companyName = etCompany.text.toString().trim(),
                title = etTitle.text.toString().trim(),
                description = etDescription.text.toString().trim(),
                location = etLocation.text.toString().trim(),
                type = etType.text.toString().trim().ifBlank { "internship" },
                mode = etMode.text.toString().trim().ifBlank { "remote" },
                stipendOrSalary = etSalary.text.toString().trim(),
                skillsRequired = etSkills.text.toString().split(",").map { it.trim() }.filter { it.isNotBlank() },
                applicationDeadline = deadlineMillis
            )

            viewLifecycleOwner.lifecycleScope.launch {
                ServiceLocator.provideJobRepository(requireContext())
                    .updateJob(updated)
                    .onSuccess {
                        Toast.makeText(requireContext(), "Job updated", Toast.LENGTH_SHORT).show()
                        (activity as? RecruiterMainActivity)?.open(ManageJobsFragment())
                    }
                    .onFailure { e ->
                        Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
        }

        btnCancel.setOnClickListener {
            (activity as? RecruiterMainActivity)?.onBackPressed()
        }
    }

    private fun formatDate(timestamp: Long): String {
        if (timestamp <= 0L) return getString(R.string.not_scheduled)
        return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

