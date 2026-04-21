package com.example.smart_internship.ui.recruiter

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.Job
import com.example.smart_internship.data.model.JobApplication
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.common.BundleKeys
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

class RecruiterDashboardFragment : Fragment(R.layout.fragment_recruiter_dashboard) {

    private val jobsViewModel: RecruiterJobsViewModel by activityViewModels {
        SimpleViewModelFactory { RecruiterJobsViewModel(ServiceLocator.provideJobRepository(requireContext())) }
    }
    private val applicantsViewModel: RecruiterApplicantsViewModel by activityViewModels {
        SimpleViewModelFactory { RecruiterApplicantsViewModel(ServiceLocator.provideApplicationRepository()) }
    }

    private val alertAdapter = DashboardAlertAdapter()
    private val pipelineAdapter = PipelineAdapter { app -> openApplicantDetails(app) }
    private val interviewsAdapter = UpcomingInterviewAdapter { app -> openApplicantDetails(app) }
    private val jobsAdapter = JobsSnapshotAdapter {
        (activity as? RecruiterMainActivity)?.openDetails(ManageJobsFragment())
    }

    private var currentJobs: List<Job> = emptyList()
    private var currentApps: List<JobApplication> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val uid = ServiceLocator.provideAuthRepository().currentUserId() ?: return
        setupLists(view)
        bindHeader(view, uid)

        jobsViewModel.observeJobs(uid)
        applicantsViewModel.observe(uid)

        val activeJobs = view.findViewById<TextView>(R.id.tvActiveJobs)
        val totalApplicants = view.findViewById<TextView>(R.id.tvTotalApplicants)
        val interviewsScheduled = view.findViewById<TextView>(R.id.tvInterviewsScheduled)
        val offersMade = view.findViewById<TextView>(R.id.tvOffersMade)

        jobsViewModel.jobs.observe(viewLifecycleOwner) { jobs ->
            currentJobs = jobs
            renderDashboard(view, activeJobs, totalApplicants, interviewsScheduled, offersMade)
        }

        applicantsViewModel.applicants.observe(viewLifecycleOwner) { apps ->
            currentApps = apps
            renderDashboard(view, activeJobs, totalApplicants, interviewsScheduled, offersMade)
        }

        view.findViewById<View>(R.id.btnPostJob).setOnClickListener {
            (activity as? RecruiterMainActivity)?.openDetails(PostJobFragment())
        }
        view.findViewById<View>(R.id.btnViewApplicants).setOnClickListener {
            (activity as? RecruiterMainActivity)?.openDetails(ApplicantsFragment())
        }
    }

    private fun setupLists(view: View) {
        view.findViewById<RecyclerView>(R.id.rvNeedsAttention).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = alertAdapter
        }
        view.findViewById<RecyclerView>(R.id.rvLivePipeline).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = pipelineAdapter
        }
        view.findViewById<RecyclerView>(R.id.rvUpcomingInterviews).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = interviewsAdapter
        }
        view.findViewById<RecyclerView>(R.id.rvJobsSnapshot).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = jobsAdapter
        }
    }

    private fun bindHeader(view: View, uid: String) {
        val name = view.findViewById<TextView>(R.id.tvHeaderName)
        val company = view.findViewById<TextView>(R.id.tvHeaderCompany)
        val avatar = view.findViewById<TextView>(R.id.tvHeaderAvatar)
        avatar.setOnClickListener {
            (activity as? RecruiterMainActivity)?.openDetails(RecruiterProfileFragment())
        }

        lifecycleScope.launch {
            val profileRepository = ServiceLocator.provideProfileRepository()
            val recruiterProfile = profileRepository.getRecruiterProfile(uid)
            val fullName = firstNonBlank(
                recruiterProfile?.fullName,
                profileRepository.getUserFullName(uid),
                ServiceLocator.provideAuthRepository().currentDisplayName()
            )
            val firstName = fullName.split(" ").firstOrNull().orEmpty()
            name.text = if (firstName.isNotBlank()) {
                getString(R.string.recruiter_dashboard_welcome_name, firstName)
            } else {
                getString(R.string.welcome_back)
            }
            company.text = recruiterProfile?.companyName?.takeIf { it.isNotBlank() }
                ?: getString(R.string.recruiter_dashboard_company_fallback)
            avatar.text = (firstName.ifBlank { fullName }.firstOrNull() ?: 'R').uppercaseChar().toString()
        }
    }

    private fun firstNonBlank(vararg values: String?): String {
        return values.firstOrNull { !it.isNullOrBlank() }.orEmpty().trim()
    }

    private fun renderDashboard(
        root: View,
        activeJobs: TextView,
        totalApplicants: TextView,
        interviewsScheduled: TextView,
        offersMade: TextView
    ) {
        val now = System.currentTimeMillis()
        val sevenDays = TimeUnit.DAYS.toMillis(7)
        val tomorrowStart = startOfDay(now + TimeUnit.DAYS.toMillis(1))
        val tomorrowEnd = tomorrowStart + TimeUnit.DAYS.toMillis(1)

        val activeJobsList = currentJobs.filter { it.status.equals("active", true) }
        val appsByJobId = currentApps.groupBy { it.jobId }

        val interviewsThisWeek = currentApps.count {
            it.interviewDate != null && it.interviewDate in now..(now + sevenDays)
        }
        val offersCount = currentApps.count {
            it.currentStage.equals("OFFER", true) || it.status.equals("offered", true)
        }

        activeJobs.text = activeJobsList.size.toString()
        totalApplicants.text = currentApps.size.toString()
        interviewsScheduled.text = interviewsThisWeek.toString()
        offersMade.text = offersCount.toString()

        val pendingReview = currentApps.count {
            it.currentStage.equals("APPLIED", true) || it.status.equals("pending", true)
        }
        val closingSoon = activeJobsList.count {
            it.applicationDeadline in (now + 1)..(now + sevenDays)
        }
        val interviewsTomorrow = currentApps.count {
            it.interviewDate != null && it.interviewDate in tomorrowStart until tomorrowEnd
        }
        val jobsNoApplicants = activeJobsList.count { job -> appsByJobId[job.jobId].isNullOrEmpty() }

        val alerts = buildList {
            if (pendingReview > 0) {
                add(DashboardAlertItem(getString(R.string.recruiter_dashboard_alert_pending_review, pendingReview), AlertSeverity.HIGH))
            }
            if (closingSoon > 0) {
                add(DashboardAlertItem(getString(R.string.recruiter_dashboard_alert_closing_soon, closingSoon), AlertSeverity.MEDIUM))
            }
            if (interviewsTomorrow > 0) {
                add(DashboardAlertItem(getString(R.string.recruiter_dashboard_alert_interviews_tomorrow, interviewsTomorrow), AlertSeverity.HIGH))
            }
            if (jobsNoApplicants > 0) {
                add(DashboardAlertItem(getString(R.string.recruiter_dashboard_alert_no_applicants, jobsNoApplicants), AlertSeverity.LOW))
            }
        }

        alertAdapter.submitItems(alerts)
        root.findViewById<TextView>(R.id.tvNeedsAttentionEmpty).isVisible = alerts.isEmpty()

        val pipeline = currentApps
            .sortedByDescending { if (it.updatedAt > 0L) it.updatedAt else it.appliedAt }
            .take(5)
        pipelineAdapter.submitItems(pipeline)
        root.findViewById<TextView>(R.id.tvLivePipelineEmpty).isVisible = pipeline.isEmpty()

        val upcomingInterviews = currentApps
            .filter { it.interviewDate != null && it.interviewDate > now }
            .sortedBy { it.interviewDate }
            .take(5)
        interviewsAdapter.submitItems(upcomingInterviews)
        root.findViewById<TextView>(R.id.tvUpcomingInterviewsEmpty).isVisible = upcomingInterviews.isEmpty()

        val jobSnapshot = activeJobsList
            .sortedByDescending { it.postedAt }
            .take(5)
            .map { job ->
                JobSnapshotItem(
                    job = job,
                    applicantsCount = appsByJobId[job.jobId]?.size ?: job.applicantsCount,
                    closingSoon = job.applicationDeadline in (now + 1)..(now + sevenDays)
                )
            }
        jobsAdapter.submitItems(jobSnapshot)
        root.findViewById<TextView>(R.id.tvJobsSnapshotEmpty).isVisible = jobSnapshot.isEmpty()
    }

    private fun openApplicantDetails(app: JobApplication) {
        (activity as? RecruiterMainActivity)?.openDetails(
            ApplicantDetailsFragment().apply {
                arguments = Bundle().apply { putSerializable(BundleKeys.KEY_APPLICATION, app) }
            }
        )
    }

    private fun startOfDay(timeMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
