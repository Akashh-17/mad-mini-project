package com.example.smart_internship.ui.student

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smart_internship.data.model.JobRecommendation
import com.example.smart_internship.data.model.StudentProfile
import com.example.smart_internship.data.repository.ApplicationRepository
import com.example.smart_internship.data.repository.JobRepository
import com.example.smart_internship.data.repository.ProfileRepository
import com.example.smart_internship.data.repository.RecommendationRepository
import com.example.smart_internship.util.ResultState
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class StudentJobsViewModel(
    private val jobRepository: JobRepository,
    private val applicationRepository: ApplicationRepository,
    private val profileRepository: ProfileRepository,
    private val recommendationRepository: RecommendationRepository
) : ViewModel() {
    companion object {
        private const val TAG = "StudentJobsVM_DEBUG"
    }

    private val _jobs = MutableLiveData<List<com.example.smart_internship.data.model.Job>>(emptyList())
    val jobs: LiveData<List<com.example.smart_internship.data.model.Job>> = _jobs

    private val _applyState = MutableLiveData<ResultState<String>>(ResultState.Idle)
    val applyState: LiveData<ResultState<String>> = _applyState

    private val _recommendedJobs = MutableLiveData<List<JobRecommendation>>(emptyList())
    val recommendedJobs: LiveData<List<JobRecommendation>> = _recommendedJobs

    private var observeJob: kotlinx.coroutines.Job? = null

    fun observeJobs(studentId: String, query: String = "") {
        Log.d(TAG, "observeJobs() called with query: '$query'")
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            jobRepository.observeActiveJobs(query)
                .catch { throwable ->
                    Log.e(TAG, "Flow error: ${throwable.message}", throwable)
                    _jobs.postValue(emptyList())
                    _recommendedJobs.postValue(emptyList())
                }
                .collect { jobList ->
                    Log.d(TAG, "Flow emitted: ${jobList.size} jobs")
                    jobList.forEach { job ->
                        Log.d(TAG, "  -> ${job.title} (${job.jobId})")
                    }
                    _jobs.postValue(jobList)
                    val profile = profileRepository.getStudentProfile(studentId)
                    if (profile != null && isAnalysisReady(profile)) {
                        refreshRecommendations(studentId, jobList, query)
                    } else {
                        _recommendedJobs.postValue(emptyList())
                    }
                    Log.d(TAG, "LiveData updated with ${jobList.size} jobs")
                }
        }
    }

    private fun isAnalysisReady(profile: StudentProfile): Boolean {
        return profile.resumeUrl.isNotBlank() &&
            profile.resumeAnalyzed &&
            profile.recommendationsReady &&
            profile.resumeAnalysisUpdatedAt > 0L &&
            profile.resumeAnalysisUpdatedAt >= profile.resumeUploadedAt
    }

    private suspend fun refreshRecommendations(studentId: String, jobs: List<com.example.smart_internship.data.model.Job>, query: String) {
        runCatching {
            recommendationRepository.refreshRecommendations(studentId, jobs)
        }.onSuccess { recommendations ->
            val filtered = if (query.isBlank()) {
                recommendations
            } else {
                recommendations.filter {
                    it.jobTitle.contains(query, ignoreCase = true) ||
                        it.companyName.contains(query, ignoreCase = true) ||
                        it.location.contains(query, ignoreCase = true)
                }
            }
            _recommendedJobs.postValue(filtered.take(8))
        }.onFailure {
            Log.e(TAG, "Recommendation refresh failed: ${it.message}", it)
            _recommendedJobs.postValue(emptyList())
        }
    }

    fun apply(job: com.example.smart_internship.data.model.Job, studentId: String) {
        viewModelScope.launch {
            _applyState.value = ResultState.Loading
            val profile = profileRepository.getStudentProfile(studentId)
            if (profile == null) {
                _applyState.value = ResultState.Error("Student profile missing")
                return@launch
            }
            applicationRepository.applyToJob(job, profile)
                .onSuccess { _applyState.value = ResultState.Success(it) }
                .onFailure { _applyState.value = ResultState.Error(it.message ?: "Apply failed") }
        }
    }

    fun cacheJob(job: com.example.smart_internship.data.model.Job) {
        viewModelScope.launch { jobRepository.cacheViewedJob(job) }
    }
}

