package com.example.smart_internship.ui.recruiter

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smart_internship.data.model.Job
import com.example.smart_internship.data.repository.JobRepository
import com.example.smart_internship.util.ResultState
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class RecruiterJobsViewModel(private val jobRepository: JobRepository) : ViewModel() {

    private val _jobs = MutableLiveData<List<Job>>(emptyList())
    val jobs: LiveData<List<Job>> = _jobs

    private val _postState = MutableLiveData<ResultState<String>>(ResultState.Idle)
    val postState: LiveData<ResultState<String>> = _postState

    fun observeJobs(recruiterId: String) {
        viewModelScope.launch {
            jobRepository.observeRecruiterJobs(recruiterId)
                .catch { _jobs.postValue(emptyList()) }
                .collect { _jobs.postValue(it) }
        }
    }

    fun postJob(job: Job) {
        viewModelScope.launch {
            _postState.value = ResultState.Loading
            jobRepository.postJob(job)
                .onSuccess { _postState.value = ResultState.Success(it) }
                .onFailure { _postState.value = ResultState.Error(it.message ?: "Unable to post job") }
        }
    }

    fun closeJob(jobId: String) {
        viewModelScope.launch { jobRepository.closeJob(jobId) }
    }

    fun updateJobStatus(jobId: String, status: String) {
        viewModelScope.launch { jobRepository.updateJobStatus(jobId, status) }
    }

    fun deleteJob(jobId: String) {
        viewModelScope.launch { jobRepository.deleteJob(jobId) }
    }
}

