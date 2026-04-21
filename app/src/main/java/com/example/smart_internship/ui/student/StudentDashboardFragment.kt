package com.example.smart_internship.ui.student

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.JobApplication
import com.example.smart_internship.data.model.StudentProfile
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.auth.AuthActivity
import com.example.smart_internship.ui.adapter.RecentActivityAdapter
import com.example.smart_internship.ui.adapter.UpcomingDeadlineAdapter
import com.example.smart_internship.ui.common.BundleKeys
import com.example.smart_internship.ui.common.SettingsFragment
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.launch

class StudentDashboardFragment : Fragment(R.layout.fragment_student_dashboard) {

    private var topRecommendationJobId: String? = null
    private var recommendationReady: Boolean = false

    private val applicationsViewModel: StudentApplicationsViewModel by activityViewModels {
        SimpleViewModelFactory { StudentApplicationsViewModel(ServiceLocator.provideApplicationRepository()) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val uid = ServiceLocator.provideAuthRepository().currentUserId() ?: return
        applicationsViewModel.observe(uid)

        val tvWelcomeName = view.findViewById<TextView>(R.id.tvWelcomeName)
        val tvAvatarLetter = view.findViewById<TextView>(R.id.tvAvatarLetter)
        val total = view.findViewById<TextView>(R.id.tvTotalCount)
        val active = view.findViewById<TextView>(R.id.tvActiveCount)
        val offers = view.findViewById<TextView>(R.id.tvPendingCount)
        val smartRecCard = view.findViewById<View>(R.id.cardSmartRecommendation)
        val smartRecTitle = view.findViewById<TextView>(R.id.tvSmartRecTitle)
        val smartRecCompany = view.findViewById<TextView>(R.id.tvSmartRecCompany)
        val smartRecScore = view.findViewById<TextView>(R.id.tvSmartRecScore)
        val smartRecReason = view.findViewById<TextView>(R.id.tvSmartRecReason)
        val rvUpcoming = view.findViewById<RecyclerView>(R.id.rvUpcoming)
        val rvRecentActivity = view.findViewById<RecyclerView>(R.id.rvRecentActivity)

        val upcomingAdapter = UpcomingDeadlineAdapter { app ->
            if (isInterviewRelated(app)) {
                openApplicationDetails(app)
            } else {
                openJobDetails(app)
            }
        }
        val recentActivityAdapter = RecentActivityAdapter { app ->
            if (isJobRelatedActivity(app)) {
                openJobDetails(app)
            } else {
                openApplicationDetails(app)
            }
        }

        rvUpcoming.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvUpcoming.adapter = upcomingAdapter

        rvRecentActivity.layoutManager = LinearLayoutManager(requireContext())
        rvRecentActivity.adapter = recentActivityAdapter

        lifecycleScope.launch {
            val profileRepository = ServiceLocator.provideProfileRepository()
            val recommendationRepository = ServiceLocator.provideRecommendationRepository()
            val profile = profileRepository.getStudentProfile(uid)
            val studentName = profile?.fullName.orEmpty()
            val userName = profileRepository.getUserFullName(uid)
            val authName = ServiceLocator.provideAuthRepository().currentDisplayName().orEmpty()
            val firstName = extractFirstName(studentName, userName, authName)
            tvWelcomeName.text = if (firstName.isNotBlank()) {
                getString(R.string.dashboard_welcome_name, firstName)
            } else {
                getString(R.string.welcome_back)
            }
            tvAvatarLetter.text = (firstName.firstOrNull() ?: 'S').uppercaseChar().toString()

            recommendationReady = profile != null && isAnalysisReady(profile)
            val topRecommendation = if (recommendationReady) {
                recommendationRepository.getStoredRecommendations(uid, 1).firstOrNull()
            } else {
                null
            }

            if (topRecommendation == null && recommendationReady) {
                smartRecTitle.text = getString(R.string.recommended_jobs_empty)
                smartRecCompany.text = ""
                smartRecScore.text = getString(R.string.recommendation_score_format, 0)
                smartRecScore.visibility = View.VISIBLE
                smartRecReason.text = getString(R.string.recommended_jobs_empty)
                topRecommendationJobId = null
            } else if (!recommendationReady) {
                smartRecTitle.text = getString(R.string.dashboard_resume_cta_title)
                smartRecCompany.text = ""
                smartRecScore.visibility = View.GONE
                smartRecReason.text = getString(R.string.dashboard_resume_cta_body)
                topRecommendationJobId = null
            } else {
                val readyRecommendation = topRecommendation ?: return@launch
                topRecommendationJobId = readyRecommendation.jobId
                smartRecTitle.text = readyRecommendation.jobTitle
                smartRecCompany.text = readyRecommendation.companyName
                smartRecScore.visibility = View.VISIBLE
                smartRecScore.text = getString(R.string.recommendation_score_format, readyRecommendation.matchScore)
                smartRecReason.text = readyRecommendation.reason
            }
        }

        smartRecCard.setOnClickListener {
            if (!recommendationReady) {
                activity?.findViewById<BottomNavigationView>(R.id.studentBottomNav)
                    ?.selectedItemId = R.id.menu_student_analytics
                return@setOnClickListener
            }
            val jobId = topRecommendationJobId ?: return@setOnClickListener
            lifecycleScope.launch {
                val job = ServiceLocator.provideJobRepository(requireContext()).getJobById(jobId) ?: return@launch
                (activity as? StudentMainActivity)?.openDetails(
                    JobDetailsFragment().apply {
                        arguments = Bundle().apply { putSerializable(BundleKeys.KEY_JOB, job) }
                    }
                )
            }
        }

        applicationsViewModel.applications.observe(viewLifecycleOwner) { apps ->
            val activeFeedApps = apps.filterNot {
                it.jobDeleted || it.jobStatus.equals("deleted", ignoreCase = true) || !it.jobActive
            }

            total.text = activeFeedApps.size.toString()
            active.text = activeFeedApps.count { it.status.equals("active", ignoreCase = true) }.toString()
            offers.text = activeFeedApps.count {
                it.currentStage.equals("OFFER", ignoreCase = true) ||
                    it.status.equals("offered", ignoreCase = true)
            }.toString()

            val now = System.currentTimeMillis()
            val upcoming = activeFeedApps
                .filter {
                    (it.interviewDate != null && it.interviewDate > now) ||
                        (it.followUpDate != null && it.followUpDate > now) ||
                        it.currentStage.equals("INTERVIEW", ignoreCase = true)
                }
                .sortedBy { it.interviewDate ?: it.followUpDate ?: Long.MAX_VALUE }
                .take(6)
            upcomingAdapter.submitList(upcoming)

            val upcomingIds = upcoming.map { it.applicationId }.toSet()
            val recent = apps
                .filterNot { upcomingIds.contains(it.applicationId) }
                .sortedByDescending { it.updatedAt }
                .take(8)
            recentActivityAdapter.submitList(recent)
        }

        view.findViewById<View>(R.id.cardAvatar).setOnClickListener { anchor ->
            showAvatarMenu(anchor)
        }

    }

    private fun openApplicationDetails(application: JobApplication) {
        (activity as? StudentMainActivity)?.openDetails(
            ApplicationDetailsFragment().apply {
                arguments = Bundle().apply { putSerializable(BundleKeys.KEY_APPLICATION, application) }
            }
        )
    }

    private fun openJobDetails(application: JobApplication) {
        lifecycleScope.launch {
            val job = ServiceLocator.provideJobRepository(requireContext()).getJobById(application.jobId)
            if (job == null) {
                Toast.makeText(requireContext(), "Posting removed. Showing application details.", Toast.LENGTH_SHORT).show()
                openApplicationDetails(application)
                return@launch
            }
            (activity as? StudentMainActivity)?.openDetails(
                JobDetailsFragment().apply {
                    arguments = Bundle().apply { putSerializable(BundleKeys.KEY_JOB, job) }
                }
            )
        }
    }

    private fun isInterviewRelated(application: JobApplication): Boolean {
        return application.interviewDate != null || application.currentStage.equals("INTERVIEW", ignoreCase = true)
    }

    private fun isJobRelatedActivity(application: JobApplication): Boolean {
        return application.followUpDate != null && !application.jobDeleted
    }

    private fun extractFirstName(vararg candidates: String): String {
        val fullName = candidates.firstOrNull { it.trim().isNotBlank() }.orEmpty().trim()
        return fullName.split(" ").firstOrNull().orEmpty()
    }

    private fun isAnalysisReady(profile: StudentProfile): Boolean {
        return profile.resumeUrl.isNotBlank() &&
            profile.resumeAnalyzed &&
            profile.recommendationsReady &&
            profile.resumeAnalysisUpdatedAt > 0L &&
            profile.resumeAnalysisUpdatedAt >= profile.resumeUploadedAt
    }

    private fun showAvatarMenu(anchor: View) {
        val profileActionId = 1
        val settingsActionId = 2
        val logoutActionId = 3

        PopupMenu(requireContext(), anchor).apply {
            menu.add(0, profileActionId, 0, getString(R.string.my_profile))
            menu.add(0, settingsActionId, 1, getString(R.string.settings))
            menu.add(0, logoutActionId, 2, getString(R.string.logout))
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    profileActionId -> {
                        activity?.findViewById<BottomNavigationView>(R.id.studentBottomNav)
                            ?.selectedItemId = R.id.menu_student_profile
                        true
                    }

                    settingsActionId -> {
                        (activity as? StudentMainActivity)?.openDetails(SettingsFragment())
                        true
                    }

                    logoutActionId -> {
                        ServiceLocator.provideAuthRepository().logout()
                        startActivity(Intent(requireContext(), AuthActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        })
                        activity?.finish()
                        true
                    }

                    else -> false
                }
            }
        }.show()
    }
}

