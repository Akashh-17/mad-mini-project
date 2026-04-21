package com.example.smart_internship.ui.student

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.example.smart_internship.R
import com.example.smart_internship.data.model.StudentProfile
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.common.ProfileViewModel
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class EditStudentProfileFragment : Fragment(R.layout.fragment_edit_student_profile) {
    companion object {
        private const val TAG = "EditProfile_DEBUG"
    }

    private val viewModel: ProfileViewModel by viewModels {
        SimpleViewModelFactory {
            ProfileViewModel(
                ServiceLocator.provideAuthRepository(),
                ServiceLocator.provideProfileRepository()
            )
        }
    }

    private val authRepository = ServiceLocator.provideAuthRepository()
    private val storageService = ServiceLocator.provideSupabaseStorageService()
    private var selectedResumeUri: Uri? = null
    private var existingResumeName: String = ""
    private var existingResumePath: String = ""
    private var existingResumeUrl: String = ""
    private var existingResumeUploadedAt: Long = 0L
    private var existingResumeAnalyzed: Boolean = false
    private var existingResumeAnalysisUpdatedAt: Long = 0L
    private var existingRecommendationsReady: Boolean = false
    private var existingParsedSkills: List<String> = emptyList()
    private var existingParsedRoleKeywords: List<String> = emptyList()
    private var existingStrongestJobDomain: String = ""
    private var existingAverageMatchScore: Int = 0
    private var existingBestMatchedJobId: String = ""
    private var existingMissingSkills: List<String> = emptyList()

    private val resumePickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedResumeUri = uri
            try {
                requireContext().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Some providers don't allow persistable permissions; continue with URI.
            }
            val fileName = getFileName(uri) ?: "Resume"
            view?.findViewById<TextView>(R.id.tvResumeFileName)?.text = fileName
            view?.findViewById<TextView>(R.id.tvResumeFileName)?.visibility = View.VISIBLE
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etName = view.findViewById<EditText>(R.id.etEditName)
        val etEmail = view.findViewById<EditText>(R.id.etEditEmail)
        val etCollege = view.findViewById<EditText>(R.id.etEditCollege)
        val etDegree = view.findViewById<EditText>(R.id.etEditDegree)
        val etSemester = view.findViewById<EditText>(R.id.etEditSemester)
        val etLocation = view.findViewById<EditText>(R.id.etEditLocation)
        val etSkills = view.findViewById<EditText>(R.id.etEditSkills)
        val etResumeUrl = view.findViewById<EditText>(R.id.etEditResumeUrl)
        val etPortfolio = view.findViewById<EditText>(R.id.etEditPortfolio)
        val switchActive = view.findViewById<SwitchMaterial>(R.id.switchActivelyLooking)
        val btnUploadResume = view.findViewById<MaterialButton>(R.id.btnUploadResume)
        val tvResumeFileName = view.findViewById<TextView>(R.id.tvResumeFileName)

        val btnSave = view.findViewById<MaterialButton>(R.id.btnSaveProfile)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnCancelEdit)

        val uid = authRepository.currentUserId()
        if (uid == null) {
            Toast.makeText(requireContext(), "Not logged in", Toast.LENGTH_SHORT).show()
            (activity as? StudentMainActivity)?.open(StudentProfileFragment())
            return
        }

        // Resume Upload Button
        btnUploadResume?.setOnClickListener {
            resumePickerLauncher.launch(arrayOf("application/pdf"))
        }

        // Load current profile
        viewModel.loadStudent(uid)
        viewModel.studentProfile.observe(viewLifecycleOwner) { profile ->
            if (profile != null) {
                Log.d(TAG, "Profile loaded: ${profile.fullName}")
                existingResumeName = profile.resumeName
                existingResumePath = profile.resumePath
                existingResumeUrl = profile.resumeUrl
                existingResumeUploadedAt = profile.resumeUploadedAt
                existingResumeAnalyzed = profile.resumeAnalyzed
                existingResumeAnalysisUpdatedAt = profile.resumeAnalysisUpdatedAt
                existingRecommendationsReady = profile.recommendationsReady
                existingParsedSkills = profile.parsedSkills
                existingParsedRoleKeywords = profile.parsedRoleKeywords
                existingStrongestJobDomain = profile.strongestJobDomain
                existingAverageMatchScore = profile.averageMatchScore
                existingBestMatchedJobId = profile.bestMatchedJobId
                existingMissingSkills = profile.missingSkills
                etName.setText(profile.fullName)
                etEmail.setText(profile.email)
                etCollege.setText(profile.collegeName)
                etDegree.setText(profile.degree)
                etSemester.setText(profile.semester)
                etLocation.setText(profile.location)
                etSkills.setText(profile.skills.joinToString(", "))
                etResumeUrl.setText(profile.resumeUrl)
                etPortfolio.setText(profile.portfolioUrl)
                switchActive.isChecked = profile.activelyLooking
                
                if (profile.resumeName.isNotBlank()) {
                    tvResumeFileName?.text = profile.resumeName
                    tvResumeFileName?.visibility = View.VISIBLE
                } else if (profile.resumeUrl.isNotEmpty()) {
                    tvResumeFileName?.text = "Resume uploaded"
                    tvResumeFileName?.visibility = View.VISIBLE
                }

                LocalResumeStore.getFileName(requireContext(), uid)?.let { localFileName ->
                    tvResumeFileName?.text = localFileName
                    tvResumeFileName?.visibility = View.VISIBLE
                }
            }
        }

        btnSave.setOnClickListener {
            saveProfile(uid, etName, etEmail, etCollege, etDegree, etSemester, etLocation, etSkills, etResumeUrl, etPortfolio, switchActive)
        }

        btnCancel.setOnClickListener {
            (activity as? StudentMainActivity)?.open(StudentProfileFragment())
        }
    }

    private fun saveProfile(
        uid: String,
        etName: EditText,
        etEmail: EditText,
        etCollege: EditText,
        etDegree: EditText,
        etSemester: EditText,
        etLocation: EditText,
        etSkills: EditText,
        etResumeUrl: EditText,
        etPortfolio: EditText,
        switchActive: SwitchMaterial
    ) {
        lifecycleScope.launch {
            try {
                var resumeUrl = etResumeUrl.text.toString().trim()
                var resumeName = ""
                var resumePath = existingResumePath

                if (selectedResumeUri != null) {
                    val localFileName = getFileName(selectedResumeUri!!) ?: "Resume.pdf"
                    LocalResumeStore.save(
                        requireContext(),
                        uid,
                        selectedResumeUri.toString(),
                        localFileName
                    )

                    val uploadResult = storageService.uploadResumePdf(
                        contentResolver = requireContext().contentResolver,
                        uid = uid,
                        fileUri = selectedResumeUri!!
                    )
                    resumeUrl = uploadResult.resumeUrl
                    resumeName = uploadResult.resumeName
                    resumePath = uploadResult.resumePath
                    etResumeUrl.setText(resumeUrl)
                }

                if (resumeName.isBlank()) {
                    resumeName = view?.findViewById<TextView>(R.id.tvResumeFileName)
                        ?.text
                        ?.toString()
                        ?.takeIf { it.isNotBlank() && !it.equals("Resume uploaded", ignoreCase = true) }
                        .orEmpty()
                    if (resumeName.isBlank()) {
                        resumeName = existingResumeName
                    }
                }

                if (resumeName.isBlank() && resumeUrl.isNotBlank()) {
                    resumeName = Uri.parse(resumeUrl).lastPathSegment
                        ?.substringAfterLast('/')
                        ?.substringAfter('_')
                        .orEmpty()
                }

                val resumeChanged = selectedResumeUri != null || resumeUrl != existingResumeUrl
                val updatedResumeUploadedAt = when {
                    selectedResumeUri != null -> System.currentTimeMillis()
                    resumeUrl.isNotBlank() && existingResumeUploadedAt == 0L -> System.currentTimeMillis()
                    else -> existingResumeUploadedAt
                }

                val resumeAnalyzed = if (resumeChanged) false else existingResumeAnalyzed
                val resumeAnalysisUpdatedAt = if (resumeChanged) 0L else existingResumeAnalysisUpdatedAt
                val recommendationsReady = if (resumeChanged) false else existingRecommendationsReady
                val parsedSkills = if (resumeChanged) emptyList() else existingParsedSkills
                val parsedRoleKeywords = if (resumeChanged) emptyList() else existingParsedRoleKeywords
                val strongestJobDomain = if (resumeChanged) "" else existingStrongestJobDomain
                val averageMatchScore = if (resumeChanged) 0 else existingAverageMatchScore
                val bestMatchedJobId = if (resumeChanged) "" else existingBestMatchedJobId
                val missingSkills = if (resumeChanged) emptyList() else existingMissingSkills

                val updatedProfile = StudentProfile(
                    studentId = uid,
                    fullName = etName.text.toString().trim(),
                    email = etEmail.text.toString().trim(),
                    collegeName = etCollege.text.toString().trim(),
                    degree = etDegree.text.toString().trim(),
                    semester = etSemester.text.toString().trim(),
                    location = etLocation.text.toString().trim(),
                    skills = etSkills.text.toString().split(",").map { it.trim() }.filter { it.isNotBlank() },
                    resumeName = resumeName,
                    resumePath = resumePath,
                    resumeUrl = resumeUrl,
                    resumeUploadedAt = updatedResumeUploadedAt,
                    resumeAnalyzed = resumeAnalyzed,
                    resumeAnalysisUpdatedAt = resumeAnalysisUpdatedAt,
                    recommendationsReady = recommendationsReady,
                    parsedSkills = parsedSkills,
                    parsedRoleKeywords = parsedRoleKeywords,
                    strongestJobDomain = strongestJobDomain,
                    averageMatchScore = averageMatchScore,
                    bestMatchedJobId = bestMatchedJobId,
                    missingSkills = missingSkills,
                    portfolioUrl = etPortfolio.text.toString().trim(),
                    activelyLooking = switchActive.isChecked
                )

                Log.d(TAG, "Saving profile: ${updatedProfile.fullName}")
                
                // Save to Firestore
                FirebaseFirestore.getInstance()
                    .collection("students")
                    .document(uid)
                    .set(updatedProfile)
                    .await()

                Log.d(TAG, "Profile saved successfully")
                Toast.makeText(requireContext(), "Profile updated!", Toast.LENGTH_SHORT).show()
                (activity as? StudentMainActivity)?.open(StudentProfileFragment())
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save: ${e.message}")
                Toast.makeText(requireContext(), "Failed to save: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }


    private fun getFileName(uri: Uri): String? {
        return try {
            val cursor = requireContext().contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                it.moveToFirst()
                it.getString(nameIndex)
            }
        } catch (e: Exception) {
            null
        }
    }
}








