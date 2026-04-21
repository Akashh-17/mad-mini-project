package com.example.smart_internship.ui.recruiter

import android.content.Intent
import android.os.Bundle
import android.view.View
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

class RecruiterProfileFragment : Fragment(R.layout.fragment_recruiter_profile) {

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

        val uid = ServiceLocator.provideAuthRepository().currentUserId() ?: return
        viewModel.loadRecruiter(uid)

        val tvHeaderName = view.findViewById<TextView>(R.id.tvHeaderName)
        val tvHeaderDesignation = view.findViewById<TextView>(R.id.tvHeaderDesignation)
        val tvHeaderCompany = view.findViewById<TextView>(R.id.tvHeaderCompany)
        val tvHeaderEmail = view.findViewById<TextView>(R.id.tvHeaderEmail)
        val tvHeaderAvatar = view.findViewById<TextView>(R.id.tvHeaderAvatar)

        val tvRecruiterName = view.findViewById<TextView>(R.id.tvRecruiterName)
        val tvRecruiterEmail = view.findViewById<TextView>(R.id.tvRecruiterEmail)
        val tvDesignation = view.findViewById<TextView>(R.id.tvDesignation)
        val tvRecruiterPhone = view.findViewById<TextView>(R.id.tvRecruiterPhone)

        val tvCompanyName = view.findViewById<TextView>(R.id.tvCompanyName)
        val tvWebsite = view.findViewById<TextView>(R.id.tvWebsite)
        val tvCompanyLocation = view.findViewById<TextView>(R.id.tvCompanyLocation)
        val tvCompanyDescription = view.findViewById<TextView>(R.id.tvCompanyDescription)

        viewModel.recruiterProfile.observe(viewLifecycleOwner) { profile ->
            val fullName = profile?.fullName.orEmpty().ifBlank { getString(R.string.recruiter_add_name) }
            val email = profile?.email.orEmpty().ifBlank { getString(R.string.recruiter_add_work_email) }
            val designation = profile?.designation.orEmpty().ifBlank { getString(R.string.recruiter_add_designation) }
            val companyName = profile?.companyName.orEmpty().ifBlank { getString(R.string.recruiter_add_company_name) }
            val website = profile?.companyWebsite.orEmpty().ifBlank { getString(R.string.recruiter_add_website) }
            val location = profile?.companyLocation.orEmpty().ifBlank { getString(R.string.recruiter_add_company_location) }
            val description = profile?.companyDescription.orEmpty().ifBlank { getString(R.string.recruiter_add_company_description) }
            val phone = profile?.phone.orEmpty().ifBlank { getString(R.string.recruiter_add_phone) }

            tvHeaderName.text = fullName
            tvHeaderDesignation.text = designation
            tvHeaderCompany.text = companyName
            tvHeaderEmail.text = email
            tvHeaderAvatar.text = fullName.firstOrNull()?.uppercaseChar()?.toString() ?: "R"

            tvRecruiterName.text = fullName
            tvRecruiterEmail.text = email
            tvDesignation.text = designation
            tvRecruiterPhone.text = phone
            tvCompanyName.text = companyName
            tvWebsite.text = website
            tvCompanyLocation.text = location
            tvCompanyDescription.text = description
        }

        view.findViewById<MaterialButton>(R.id.btnEditProfile)?.setOnClickListener {
            (activity as? RecruiterMainActivity)?.openDetails(EditRecruiterProfileFragment())
        }

        view.findViewById<MaterialButton>(R.id.btnSettings)?.setOnClickListener {
            (activity as? RecruiterMainActivity)?.openDetails(SettingsFragment())
        }

        view.findViewById<MaterialButton>(R.id.btnLogout).setOnClickListener {
            viewModel.logout()
            startActivity(Intent(requireContext(), AuthActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            activity?.finish()
        }
    }
}

