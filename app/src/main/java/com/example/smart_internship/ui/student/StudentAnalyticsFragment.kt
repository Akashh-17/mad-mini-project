package com.example.smart_internship.ui.student

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.JobApplication
import com.example.smart_internship.data.model.JobRecommendation
import com.example.smart_internship.data.model.ResumeAnalysis
import com.example.smart_internship.data.model.StudentProfile
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.adapter.RecommendedJobAdapter
import com.example.smart_internship.ui.common.BundleKeys
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.google.android.material.button.MaterialButton
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class StudentAnalyticsFragment : Fragment(R.layout.fragment_student_analytics) {

    private lateinit var recommendedAdapter: RecommendedJobAdapter

    private val viewModel: StudentApplicationsViewModel by activityViewModels {
        SimpleViewModelFactory { StudentApplicationsViewModel(ServiceLocator.provideApplicationRepository()) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val uid = ServiceLocator.provideAuthRepository().currentUserId() ?: return
        viewModel.observe(uid)

        val totalCount = view.findViewById<TextView>(R.id.tvTotalApplications)
        val offeredCount = view.findViewById<TextView>(R.id.tvOffered)
        val interviewingCount = view.findViewById<TextView>(R.id.tvInterviewing)
        val rejectedCount = view.findViewById<TextView>(R.id.tvRejected)
        val pieStatus = view.findViewById<PieChart>(R.id.pieStatus)
        val barMonthly = view.findViewById<BarChart>(R.id.barMonthly)

        val offerConversion = view.findViewById<TextView>(R.id.tvOfferConversion)
        val interviewConversion = view.findViewById<TextView>(R.id.tvInterviewConversion)
        val shortlistRate = view.findViewById<TextView>(R.id.tvShortlistRate)
        val upcomingInterview = view.findViewById<TextView>(R.id.tvUpcomingInterview)
        val smartInsight = view.findViewById<TextView>(R.id.tvSmartInsight)

        val topSkills = view.findViewById<TextView>(R.id.tvTopSkills)
        val bestDomain = view.findViewById<TextView>(R.id.tvBestDomain)
        val averageMatch = view.findViewById<TextView>(R.id.tvAverageMatch)
        val bestMatchedJob = view.findViewById<TextView>(R.id.tvBestMatchedJob)
        val missingSkills = view.findViewById<TextView>(R.id.tvMissingSkills)
        val cardAnalyzeResume = view.findViewById<View>(R.id.cardAnalyzeResume)
        val tvAnalyzeResumeHelper = view.findViewById<TextView>(R.id.tvAnalyzeResumeHelper)
        val btnAnalyzeResume = view.findViewById<MaterialButton>(R.id.btnAnalyzeResume)
        val cardResumeInsights = view.findViewById<View>(R.id.cardResumeInsights)
        val cardRecommended = view.findViewById<View>(R.id.cardRecommendedJobsAnalytics)
        val tvRecommendationsEmpty = view.findViewById<TextView>(R.id.tvRecommendationsEmptyAnalytics)
        val rvRecommended = view.findViewById<RecyclerView>(R.id.rvRecommendedJobsAnalytics)

        recommendedAdapter = RecommendedJobAdapter { recommendation ->
            lifecycleScope.launch {
                val job = ServiceLocator.provideJobRepository(requireContext()).getJobById(recommendation.jobId) ?: return@launch
                (activity as? StudentMainActivity)?.openDetails(
                    JobDetailsFragment().apply {
                        arguments = Bundle().apply { putSerializable(BundleKeys.KEY_JOB, job) }
                    }
                )
            }
        }
        rvRecommended.layoutManager = LinearLayoutManager(requireContext())
        rvRecommended.adapter = recommendedAdapter

        viewModel.applications.observe(viewLifecycleOwner) { apps ->
            val total = apps.size
            val interviews = apps.count { isInterview(it) }
            val offers = apps.count { isOffer(it) }
            val rejects = apps.count { isRejected(it) }
            val shortlisted = apps.count { isShortlisted(it) }
            val applied = apps.count { it.currentStage.equals("APPLIED", true) }

            totalCount.text = total.toString()
            offeredCount.text = offers.toString()
            interviewingCount.text = interviews.toString()
            rejectedCount.text = rejects.toString()

            offerConversion.text = getString(R.string.offer_conversion_format, percent(offers, total))
            interviewConversion.text = getString(R.string.interview_conversion_format, percent(interviews, total))
            shortlistRate.text = getString(R.string.shortlist_rate_format, percent(shortlisted, total))

            setupStatusChart(pieStatus, applied, shortlisted, interviews, offers, rejects)
            setupMonthlyChart(barMonthly, apps)
            upcomingInterview.text = buildUpcomingInterviewText(apps)
        }

        lifecycleScope.launch {
            renderResumeIntelligence(
                uid = uid,
                apps = viewModel.applications.value.orEmpty(),
                total = viewModel.applications.value.orEmpty().size,
                interviews = viewModel.applications.value.orEmpty().count { isInterview(it) },
                offers = viewModel.applications.value.orEmpty().count { isOffer(it) },
                shortlisted = viewModel.applications.value.orEmpty().count { isShortlisted(it) },
                smartInsightView = smartInsight,
                cardAnalyzeResume = cardAnalyzeResume,
                helperView = tvAnalyzeResumeHelper,
                analyzeButton = btnAnalyzeResume,
                cardResumeInsights = cardResumeInsights,
                cardRecommended = cardRecommended,
                topSkillsView = topSkills,
                bestDomainView = bestDomain,
                averageMatchView = averageMatch,
                bestMatchedJobView = bestMatchedJob,
                missingSkillsView = missingSkills,
                recommendationsEmptyView = tvRecommendationsEmpty
            )
        }

        btnAnalyzeResume.setOnClickListener {
            lifecycleScope.launch {
                val profile = ServiceLocator.provideProfileRepository().getStudentProfile(uid)
                if (profile == null || profile.resumeUrl.isBlank()) {
                    Toast.makeText(requireContext(), getString(R.string.analytics_upload_resume_first), Toast.LENGTH_SHORT).show()
                    return@launch
                }

                btnAnalyzeResume.isEnabled = false
                btnAnalyzeResume.text = getString(R.string.analyzing_resume)
                runCatching {
                    ServiceLocator.provideResumeAnalysisRepository().analyzeAndStore(profile)
                    ServiceLocator.provideRecommendationRepository().refreshRecommendations(uid)
                }.onFailure {
                    Toast.makeText(requireContext(), it.message ?: getString(R.string.analysis_failed), Toast.LENGTH_SHORT).show()
                }

                renderResumeIntelligence(
                    uid = uid,
                    apps = viewModel.applications.value.orEmpty(),
                    total = viewModel.applications.value.orEmpty().size,
                    interviews = viewModel.applications.value.orEmpty().count { app -> isInterview(app) },
                    offers = viewModel.applications.value.orEmpty().count { app -> isOffer(app) },
                    shortlisted = viewModel.applications.value.orEmpty().count { app -> isShortlisted(app) },
                    smartInsightView = smartInsight,
                    cardAnalyzeResume = cardAnalyzeResume,
                    helperView = tvAnalyzeResumeHelper,
                    analyzeButton = btnAnalyzeResume,
                    cardResumeInsights = cardResumeInsights,
                    cardRecommended = cardRecommended,
                    topSkillsView = topSkills,
                    bestDomainView = bestDomain,
                    averageMatchView = averageMatch,
                    bestMatchedJobView = bestMatchedJob,
                    missingSkillsView = missingSkills,
                    recommendationsEmptyView = tvRecommendationsEmpty
                )
            }
        }
    }

    private suspend fun renderResumeIntelligence(
        uid: String,
        apps: List<JobApplication>,
        total: Int,
        interviews: Int,
        offers: Int,
        shortlisted: Int,
        smartInsightView: TextView,
        cardAnalyzeResume: View,
        helperView: TextView,
        analyzeButton: MaterialButton,
        cardResumeInsights: View,
        cardRecommended: View,
        topSkillsView: TextView,
        bestDomainView: TextView,
        averageMatchView: TextView,
        bestMatchedJobView: TextView,
        missingSkillsView: TextView,
        recommendationsEmptyView: TextView
    ) {
        val profile = ServiceLocator.provideProfileRepository().getStudentProfile(uid)
        val hasResume = profile?.resumeUrl?.isNotBlank() == true
        val analysisReady = profile?.let { isAnalysisReady(it) } == true

        analyzeButton.isEnabled = hasResume
        analyzeButton.text = getString(if (analysisReady) R.string.reanalyze_resume else R.string.analyze_resume)
        helperView.text = if (!hasResume) {
            getString(R.string.analytics_upload_resume_first)
        } else {
            getString(R.string.analytics_resume_helper)
        }

        cardAnalyzeResume.visibility = if (analysisReady) View.GONE else View.VISIBLE
        cardResumeInsights.visibility = if (analysisReady) View.VISIBLE else View.GONE
        cardRecommended.visibility = if (analysisReady) View.VISIBLE else View.GONE

        if (!analysisReady) {
            recommendedAdapter.submitList(emptyList())
            recommendationsEmptyView.visibility = View.GONE
            smartInsightView.text = buildInsightText(total, interviews, offers, shortlisted, emptyList())
            return
        }

        val recommendationRepository = ServiceLocator.provideRecommendationRepository()
        val resumeRepository = ServiceLocator.provideResumeAnalysisRepository()
        val recommendations = recommendationRepository.getStoredRecommendations(uid)
        val resumeAnalysis = resumeRepository.getLatestAnalysis(uid)

        smartInsightView.text = buildInsightText(total, interviews, offers, shortlisted, recommendations)
        bindResumeInsights(
            analysis = resumeAnalysis,
            recommendations = recommendations,
            topSkillsView = topSkillsView,
            bestDomainView = bestDomainView,
            averageMatchView = averageMatchView,
            bestMatchedJobView = bestMatchedJobView,
            missingSkillsView = missingSkillsView
        )

        recommendedAdapter.submitList(recommendations.take(6))
        recommendationsEmptyView.visibility = if (recommendations.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun isAnalysisReady(profile: StudentProfile): Boolean {
        return profile.resumeUrl.isNotBlank() &&
            profile.resumeAnalyzed &&
            profile.recommendationsReady &&
            profile.resumeAnalysisUpdatedAt > 0L &&
            profile.resumeAnalysisUpdatedAt >= profile.resumeUploadedAt
    }

    private fun percent(part: Int, total: Int): Int {
        return if (total == 0) 0 else (part * 100 / total)
    }

    private fun setupStatusChart(
        chart: PieChart,
        applied: Int,
        shortlisted: Int,
        interviews: Int,
        offers: Int,
        rejected: Int
    ) {
        chart.description = Description().apply { text = "" }
        chart.setUsePercentValues(false)
        chart.setHoleColor(android.graphics.Color.TRANSPARENT)
        chart.holeRadius = 62f
        chart.transparentCircleRadius = 66f
        chart.centerText = getString(R.string.status_distribution)
        chart.setCenterTextSize(12f)

        val values = listOf(
            PieEntry(applied.toFloat(), getString(R.string.applied)),
            PieEntry(shortlisted.toFloat(), getString(R.string.shortlisted)),
            PieEntry(interviews.toFloat(), getString(R.string.interview)),
            PieEntry(offers.toFloat(), getString(R.string.offer)),
            PieEntry(rejected.toFloat(), getString(R.string.rejected))
        ).filter { it.value > 0f }

        if (values.isEmpty()) {
            chart.clear()
            chart.setNoDataText(getString(R.string.analytics_no_data))
            return
        }

        val dataSet = PieDataSet(values, "").apply {
            colors = listOf(
                requireContext().getColor(R.color.stage_applied),
                requireContext().getColor(R.color.stage_shortlisted),
                requireContext().getColor(R.color.stage_interview),
                requireContext().getColor(R.color.stage_offer),
                requireContext().getColor(R.color.stage_rejected)
            )
            valueTextColor = requireContext().getColor(R.color.text_primary)
            valueTextSize = 11f
            sliceSpace = 3f
        }
        chart.data = PieData(dataSet)
        chart.legend.textColor = requireContext().getColor(R.color.text_secondary)
        chart.invalidate()
    }

    private fun setupMonthlyChart(chart: BarChart, applications: List<JobApplication>) {
        val now = Calendar.getInstance()
        val currentMonth = now.get(Calendar.MONTH)
        val currentYear = now.get(Calendar.YEAR)

        val monthApplications = applications.count { isInCurrentMonth(it.appliedAt, currentMonth, currentYear) }
        val monthInterviews = applications.count { it.interviewDate?.let { millis -> isInCurrentMonth(millis, currentMonth, currentYear) } == true }
        val monthOffers = applications.count {
            isOffer(it) && isInCurrentMonth(it.updatedAt, currentMonth, currentYear)
        }

        val entries = listOf(
            BarEntry(0f, monthApplications.toFloat()),
            BarEntry(1f, monthInterviews.toFloat()),
            BarEntry(2f, monthOffers.toFloat())
        )
        val dataSet = BarDataSet(entries, "").apply {
            colors = listOf(
                requireContext().getColor(R.color.stage_applied),
                requireContext().getColor(R.color.stage_interview),
                requireContext().getColor(R.color.stage_offer)
            )
            valueTextColor = requireContext().getColor(R.color.text_primary)
            valueTextSize = 11f
        }

        chart.description = Description().apply { text = "" }
        chart.axisRight.isEnabled = false
        chart.legend.isEnabled = false
        chart.xAxis.valueFormatter = IndexAxisValueFormatter(
            listOf(
                getString(R.string.monthly_applications_label),
                getString(R.string.monthly_interviews_label),
                getString(R.string.monthly_offers_label)
            )
        )
        chart.xAxis.granularity = 1f
        chart.xAxis.textColor = requireContext().getColor(R.color.text_secondary)
        chart.axisLeft.axisMinimum = 0f
        chart.axisLeft.textColor = requireContext().getColor(R.color.text_secondary)
        chart.data = BarData(dataSet).apply { barWidth = 0.5f }
        chart.invalidate()
    }

    private fun buildUpcomingInterviewText(applications: List<JobApplication>): String {
        val now = System.currentTimeMillis()
        val next = applications
            .filter { it.interviewDate != null && it.interviewDate >= now }
            .sortedBy { it.interviewDate }
            .firstOrNull()
            ?: return getString(R.string.no_upcoming_interview)

        val time = next.interviewDate?.let {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(it))
        }.orEmpty()
        val mode = next.interviewMode.ifBlank { getString(R.string.profile_not_available) }
        return getString(
            R.string.upcoming_interview_format,
            next.companyName,
            next.jobTitle,
            time,
            mode
        )
    }

    private fun buildInsightText(
        total: Int,
        interviews: Int,
        offers: Int,
        shortlisted: Int,
        recommendations: List<JobRecommendation>
    ): String {
        if (total == 0) return getString(R.string.analytics_insight_start_applying)
        if (offers == 0 && interviews > 0) return getString(R.string.analytics_insight_offer_zero)
        if (shortlisted >= interviews && shortlisted > 0) return getString(R.string.analytics_insight_shortlist_strong)
        val top = recommendations.firstOrNull()
        if (top != null && top.matchScore >= 75) {
            return getString(R.string.analytics_insight_reco_strong, top.jobTitle)
        }
        return getString(R.string.analytics_insight_keep_momentum)
    }

    private fun bindResumeInsights(
        analysis: ResumeAnalysis?,
        recommendations: List<JobRecommendation>,
        topSkillsView: TextView,
        bestDomainView: TextView,
        averageMatchView: TextView,
        bestMatchedJobView: TextView,
        missingSkillsView: TextView
    ) {
        val topSkills = analysis?.parsedSkills.orEmpty().take(5)
        topSkillsView.text = if (topSkills.isEmpty()) {
            getString(R.string.resume_insights_top_skills_empty)
        } else {
            getString(R.string.resume_insights_top_skills_format, topSkills.joinToString(", "))
        }

        val topRecommendation = recommendations.firstOrNull()
        val avg = if (recommendations.isEmpty()) 0 else recommendations.map { it.matchScore }.average().toInt()
        averageMatchView.text = getString(R.string.resume_insights_average_match_format, avg)
        bestMatchedJobView.text = if (topRecommendation == null) {
            getString(R.string.resume_insights_best_job_empty)
        } else {
            getString(
                R.string.resume_insights_best_job_format,
                topRecommendation.jobTitle,
                topRecommendation.matchScore
            )
        }

        val dominantDomain = detectDomain(recommendations)
        bestDomainView.text = getString(R.string.resume_insights_domain_format, dominantDomain)

        val commonMissing = recommendations
            .flatMap { it.missingSkills }
            .groupingBy { it.lowercase(Locale.getDefault()) }
            .eachCount()
            .toList()
            .sortedByDescending { it.second }
            .map { it.first }
            .take(5)
        missingSkillsView.text = if (commonMissing.isEmpty()) {
            getString(R.string.resume_insights_missing_skills_empty)
        } else {
            getString(R.string.resume_insights_missing_skills_format, commonMissing.joinToString(", "))
        }
    }

    private fun detectDomain(recommendations: List<JobRecommendation>): String {
        if (recommendations.isEmpty()) return getString(R.string.profile_not_available)
        val text = recommendations.take(8).joinToString(" ") { it.jobTitle.lowercase(Locale.getDefault()) }
        return when {
            text.contains("frontend") || text.contains("react") || text.contains("ui") -> "Frontend"
            text.contains("backend") || text.contains("api") || text.contains("server") -> "Backend"
            text.contains("android") || text.contains("mobile") -> "Mobile"
            text.contains("data") || text.contains("analyst") -> "Data"
            else -> "Software"
        }
    }

    private fun isInCurrentMonth(millis: Long, month: Int, year: Int): Boolean {
        val calendar = Calendar.getInstance().apply { timeInMillis = millis }
        return calendar.get(Calendar.MONTH) == month && calendar.get(Calendar.YEAR) == year
    }

    private fun isInterview(item: JobApplication): Boolean {
        return item.currentStage.contains("INTERVIEW", true) || item.status.contains("interview", true)
    }

    private fun isOffer(item: JobApplication): Boolean {
        return item.currentStage.equals("OFFER", true) || item.status.equals("offered", true)
    }

    private fun isShortlisted(item: JobApplication): Boolean {
        return item.currentStage.equals("SHORTLISTED", true)
    }

    private fun isRejected(item: JobApplication): Boolean {
        return item.currentStage.equals("REJECTED", true) || item.status.equals("rejected", true)
    }
}

