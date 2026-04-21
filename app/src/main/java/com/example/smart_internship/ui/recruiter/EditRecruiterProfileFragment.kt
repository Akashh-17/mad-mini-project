package com.example.smart_internship.ui.recruiter

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.smart_internship.R
import com.example.smart_internship.data.model.RecruiterProfile
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class EditRecruiterProfileFragment : Fragment(R.layout.fragment_edit_recruiter_profile) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        val etFullName = view.findViewById<EditText>(R.id.etRecruiterFullName)
        val etWorkEmail = view.findViewById<EditText>(R.id.etRecruiterWorkEmail)
        val etDesignation = view.findViewById<EditText>(R.id.etRecruiterDesignation)
        val etPhone = view.findViewById<EditText>(R.id.etRecruiterPhone)
        val etCompanyName = view.findViewById<EditText>(R.id.etCompanyName)
        val etCompanyWebsite = view.findViewById<EditText>(R.id.etCompanyWebsite)
        val etCompanyLocation = view.findViewById<EditText>(R.id.etCompanyLocation)
        val etCompanyDescription = view.findViewById<EditText>(R.id.etCompanyDescription)
        val etCompanyLogo = view.findViewById<EditText>(R.id.etCompanyLogoUrl)

        val firestore = FirebaseFirestore.getInstance()

        lifecycleScope.launch {
            val profile = firestore.collection("recruiters").document(uid).get().await()
                .toObject(RecruiterProfile::class.java)
            if (profile != null) {
                etFullName.setText(profile.fullName)
                etWorkEmail.setText(profile.email)
                etDesignation.setText(profile.designation)
                etPhone.setText(profile.phone)
                etCompanyName.setText(profile.companyName)
                etCompanyWebsite.setText(profile.companyWebsite)
                etCompanyLocation.setText(profile.companyLocation)
                etCompanyDescription.setText(profile.companyDescription)
                etCompanyLogo.setText(profile.companyLogoUrl)
            }
        }

        view.findViewById<MaterialButton>(R.id.btnSaveRecruiterProfile).setOnClickListener {
            lifecycleScope.launch {
                val updated = RecruiterProfile(
                    recruiterId = uid,
                    fullName = etFullName.text.toString().trim(),
                    email = etWorkEmail.text.toString().trim(),
                    designation = etDesignation.text.toString().trim(),
                    phone = etPhone.text.toString().trim(),
                    companyName = etCompanyName.text.toString().trim(),
                    companyWebsite = etCompanyWebsite.text.toString().trim(),
                    companyLocation = etCompanyLocation.text.toString().trim(),
                    companyDescription = etCompanyDescription.text.toString().trim(),
                    companyLogoUrl = etCompanyLogo.text.toString().trim()
                )

                firestore.collection("recruiters").document(uid).set(updated).await()
                firestore.collection("users").document(uid).set(
                    mapOf(
                        "uid" to uid,
                        "userId" to uid,
                        "fullName" to updated.fullName,
                        "email" to updated.email,
                        "role" to "RECRUITER"
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                ).await()

                FirebaseAuth.getInstance().currentUser?.updateProfile(
                    UserProfileChangeRequest.Builder().setDisplayName(updated.fullName).build()
                )?.await()

                Toast.makeText(requireContext(), R.string.profile_updated, Toast.LENGTH_SHORT).show()
                (activity as? RecruiterMainActivity)?.open(RecruiterProfileFragment())
            }
        }

        view.findViewById<MaterialButton>(R.id.btnCancelRecruiterEdit).setOnClickListener {
            activity?.onBackPressedDispatcher?.onBackPressed()
        }
    }
}

