package com.example.smart_internship.ui.recruiter

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.URLUtil
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.smart_internship.R
import com.example.smart_internship.data.model.JobApplication
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.common.BundleKeys
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.example.smart_internship.util.ReminderScheduler
import com.example.smart_internship.util.ResultState
import com.google.android.material.button.MaterialButton
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ApplicantDetailsFragment : Fragment(R.layout.fragment_applicant_details) {

    private val viewModel: RecruiterApplicantsViewModel by activityViewModels {
        SimpleViewModelFactory { RecruiterApplicantsViewModel(ServiceLocator.provideApplicationRepository()) }
    }

    private var interviewDate: Long? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        @Suppress("DEPRECATION")
        val app = arguments?.getSerializable(BundleKeys.KEY_APPLICATION) as? JobApplication ?: return
        view.findViewById<TextView>(R.id.tvApplicantName).text = app.studentName
        view.findViewById<TextView>(R.id.tvApplicantEmail).text = app.studentEmail
        
        val resume = view.findViewById<TextView>(R.id.tvResume)
        val btnViewResume = view.findViewById<MaterialButton>(R.id.btnViewResume)
        val portfolio = view.findViewById<TextView>(R.id.tvPortfolio)
        val note = view.findViewById<EditText>(R.id.etRecruiterNote)
        var resumeLink = app.resumeUrl.ifBlank { app.studentResumeUrl }
        var resumeName = app.resumeName.ifBlank { app.studentResumeName }

        // Resume name + explicit view action button
        if (resumeLink.isNotEmpty()) {
            resume.text = resumeName.ifBlank { "Resume available" }
            btnViewResume.visibility = View.VISIBLE
            btnViewResume.setOnClickListener {
                openResumeUrl(resumeLink)
            }
        } else {
            resume.text = "No resume"
            resume.setTextColor(requireContext().getColor(R.color.text_secondary))
            btnViewResume.visibility = View.GONE

            // Backward-compatibility for applications created before resume fields were added.
            lifecycleScope.launch {
                runCatching {
                    val studentDoc = FirebaseFirestore.getInstance()
                        .collection("students")
                        .document(app.studentId)
                        .get()
                        .await()

                    resumeLink = studentDoc.getString("resumeUrl").orEmpty().trim()
                    resumeName = studentDoc.getString("resumeName").orEmpty().trim()
                        .ifBlank { resumeLink.substringAfterLast('/').substringAfter('_').substringBefore('?') }

                    if (resumeLink.isNotBlank()) {
                        resume.text = resumeName.ifBlank { "Resume available" }
                        resume.setTextColor(requireContext().getColor(R.color.text_primary))
                        btnViewResume.visibility = View.VISIBLE
                        btnViewResume.setOnClickListener { openResumeUrl(resumeLink) }

                        // Auto-backfill application doc so future recruiter opens are fast and consistent.
                        FirebaseFirestore.getInstance()
                            .collection("applications")
                            .document(app.applicationId)
                            .update(
                                mapOf(
                                    "resumeUrl" to resumeLink,
                                    "resumeName" to resumeName,
                                    "studentResumeUrl" to resumeLink,
                                    "studentResumeName" to resumeName,
                                    "updatedAt" to System.currentTimeMillis()
                                )
                            )
                    }
                }
            }
        }

        // Portfolio - make it clickable
        if (app.studentPortfolioUrl.isNotEmpty()) {
            portfolio.text = "View Portfolio"
            portfolio.setTextColor(requireContext().getColor(R.color.blue_primary))
            portfolio.isClickable = true
            portfolio.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(app.studentPortfolioUrl))
                startActivity(intent)
            }
        } else {
            portfolio.text = "No portfolio"
            portfolio.setTextColor(requireContext().getColor(R.color.text_secondary))
            portfolio.isClickable = false
        }

        view.findViewById<MaterialButton>(R.id.btnScheduleInterview).setOnClickListener {
            MaterialDatePicker.Builder.datePicker().setTitleText(R.string.schedule_interview).build()
                .apply {
                    addOnPositiveButtonClickListener { picked ->
                        interviewDate = picked
                        viewModel.updateStage(
                            application = app,
                            newStage = "INTERVIEW",
                            note = note.text.toString(),
                            interviewDate = picked,
                            interviewMode = "Online",
                            interviewLocationOrLink = "To be shared by recruiter"
                        )
                        ReminderScheduler.scheduleReminder(
                            requireContext(),
                            picked,
                            getString(R.string.interview_reminder_title),
                            getString(R.string.interview_reminder_message, app.jobTitle)
                        )
                    }
                }
                .show(childFragmentManager, "interview")
        }

        view.findViewById<MaterialButton>(R.id.btnNextStage).setOnClickListener {
            viewModel.updateStage(app, "SHORTLISTED", note.text.toString())
        }

        view.findViewById<MaterialButton>(R.id.btnOffer).setOnClickListener {
            viewModel.updateStage(app, "OFFER", note.text.toString())
        }

        view.findViewById<MaterialButton>(R.id.btnReject).setOnClickListener {
            viewModel.updateStage(app, "REJECTED", note.text.toString())
        }

        viewModel.updateState.observe(viewLifecycleOwner) {
            when (it) {
                is ResultState.Success -> Toast.makeText(requireContext(), R.string.stage_updated, Toast.LENGTH_SHORT).show()
                is ResultState.Error -> Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                else -> Unit
            }
        }
    }

    private fun openResumeUrl(rawUrl: String?) {
        val resumeUrl = rawUrl?.trim().orEmpty()
        if (resumeUrl.isBlank()) {
            Toast.makeText(requireContext(), "Resume URL not available", Toast.LENGTH_SHORT).show()
            return
        }

        if (!URLUtil.isHttpUrl(resumeUrl) && !URLUtil.isHttpsUrl(resumeUrl)) {
            Toast.makeText(requireContext(), "Invalid resume URL", Toast.LENGTH_SHORT).show()
            return
        }

        val uri = Uri.parse(resumeUrl)
        if (uri.scheme.isNullOrBlank() || uri.host.isNullOrBlank()) {
            Toast.makeText(requireContext(), "Malformed resume URL", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }

        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), "No app found to open resume", Toast.LENGTH_SHORT).show()
        }
    }
}

