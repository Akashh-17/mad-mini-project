package com.example.smart_internship.ui.student

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.webkit.URLUtil
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.smart_internship.R
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.auth.AuthActivity
import com.example.smart_internship.ui.common.ProfileViewModel
import com.example.smart_internship.ui.common.SettingsFragment
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.google.android.material.button.MaterialButton

class StudentProfileFragment : Fragment(R.layout.fragment_student_profile) {
    companion object {
        private const val TAG = "StudentProfile_DEBUG"
    }

    private val viewModel: ProfileViewModel by activityViewModels {
        SimpleViewModelFactory {
            ProfileViewModel(
                ServiceLocator.provideAuthRepository(),
                ServiceLocator.provideProfileRepository()
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val name = view.findViewById<TextView>(R.id.tvProfileName)
        val email = view.findViewById<TextView>(R.id.tvProfileEmail)
        val status = view.findViewById<TextView>(R.id.tvProfileStatus)
        val college = view.findViewById<TextView>(R.id.tvProfileCollege)
        val skills = view.findViewById<TextView>(R.id.tvProfileSkills)
        val resume = view.findViewById<TextView>(R.id.tvProfileResume)
        val portfolio = view.findViewById<TextView>(R.id.tvProfilePortfolio)
        val btnEdit = view.findViewById<MaterialButton>(R.id.btnEditProfile)
        val logoutButton = view.findViewById<MaterialButton>(R.id.btnLogout)

        btnEdit.setOnClickListener {
            (activity as? StudentMainActivity)?.openDetails(EditStudentProfileFragment())
        }

        view.findViewById<MaterialButton>(R.id.btnSettings)?.setOnClickListener {
            (activity as? StudentMainActivity)?.openDetails(SettingsFragment())
        }

        logoutButton.setOnClickListener {
            viewModel.logout()
            startActivity(
                Intent(requireContext(), AuthActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
            )
            activity?.finish()
        }

        val uid = ServiceLocator.provideAuthRepository().currentUserId()
        if (uid == null) {
            Log.d(TAG, "No UID - user not logged in")
            name.text = getString(R.string.profile_guest_name)
            email.text = getString(R.string.profile_guest_email)
            status.text = getString(R.string.profile_status_signed_out)
            college.text = getString(R.string.profile_not_available)
            skills.text = getString(R.string.profile_not_available)
            resume.text = getString(R.string.profile_not_available)
            portfolio.text = getString(R.string.profile_not_available)
            return
        }

        Log.d(TAG, "Loading profile for UID: $uid")
        viewModel.loadStudent(uid)
        viewModel.studentProfile.observe(viewLifecycleOwner) { profile ->
            if (profile != null) {
                Log.d(TAG, "Profile loaded: ${profile.fullName}")
            } else {
                Log.d(TAG, "Profile is null - creating new")
            }
            name.text = profile?.fullName.orEmpty().ifBlank { "No name provided" }
            email.text = profile?.email.orEmpty().ifBlank { "No email provided" }
            status.text = if (profile?.activelyLooking == true) {
                "Actively looking"
            } else {
                "Not actively looking"
            }
            college.text = profile?.collegeName.orEmpty().ifBlank { "Not specified" }
            skills.text = if (profile?.skills.isNullOrEmpty()) {
                "Not specified"
            } else {
                profile?.skills?.joinToString(", ").orEmpty()
            }
            
            val localResumeUri = LocalResumeStore.getUri(requireContext(), uid)
            val localResumeName = LocalResumeStore.getFileName(requireContext(), uid)
            val shareableResumeLink = profile?.resumeUrl.orEmpty().trim()
            val shareableResumeName = profile?.resumeName.orEmpty().trim()

            // Resume behavior:
            // - local URI from file picker: student-side open only
            // - shareable link: optional recruiter-facing link
            when {
                shareableResumeLink.startsWith("http://") || shareableResumeLink.startsWith("https://") -> {
                    resume.text = if (shareableResumeName.isNotBlank()) {
                        "View $shareableResumeName"
                    } else {
                        "View Resume"
                    }
                    resume.setTextColor(requireContext().getColor(R.color.blue_primary))
                    resume.isClickable = true
                    resume.setOnClickListener {
                        openResumeUrl(shareableResumeLink)
                    }
                }

                !localResumeUri.isNullOrEmpty() -> {
                    resume.text = localResumeName ?: "View Selected Resume"
                    resume.setTextColor(requireContext().getColor(R.color.blue_primary))
                    resume.isClickable = true
                    resume.setOnClickListener {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(localResumeUri)))
                    }
                }

                else -> {
                    resume.text = "Not uploaded"
                    resume.setTextColor(requireContext().getColor(R.color.text_secondary))
                    resume.isClickable = false
                }
            }
            
            // Portfolio - make it clickable if available
            if (!profile?.portfolioUrl.isNullOrEmpty()) {
                portfolio.text = "View Portfolio"
                portfolio.setTextColor(requireContext().getColor(R.color.blue_primary))
                portfolio.isClickable = true
                portfolio.setOnClickListener {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(profile?.portfolioUrl))
                    startActivity(intent)
                }
            } else {
                portfolio.text = "Not provided"
                portfolio.setTextColor(requireContext().getColor(R.color.text_secondary))
                portfolio.isClickable = false
            }
        }
    }

    private fun openResumeUrl(rawUrl: String?) {
        val resumeUrl = rawUrl?.trim().orEmpty()
        if (resumeUrl.isBlank()) {
            android.widget.Toast.makeText(requireContext(), "Resume URL not available", android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        if (!URLUtil.isHttpUrl(resumeUrl) && !URLUtil.isHttpsUrl(resumeUrl)) {
            android.widget.Toast.makeText(requireContext(), "Invalid resume URL", android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        val uri = Uri.parse(resumeUrl)
        if (uri.scheme.isNullOrBlank() || uri.host.isNullOrBlank()) {
            android.widget.Toast.makeText(requireContext(), "Malformed resume URL", android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }

        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            android.widget.Toast.makeText(requireContext(), "No app found to open resume", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}

