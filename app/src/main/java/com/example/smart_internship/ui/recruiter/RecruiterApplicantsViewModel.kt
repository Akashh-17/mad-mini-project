package com.example.smart_internship.ui.recruiter

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smart_internship.data.model.JobApplication
import com.example.smart_internship.data.repository.ApplicationRepository
import com.example.smart_internship.util.ResultState
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class RecruiterApplicantsViewModel(
    private val applicationRepository: ApplicationRepository
) : ViewModel() {
    companion object {
        private const val TAG = "RecruiterApplicants_DEBUG"
    }

    private val _applicants = MutableLiveData<List<JobApplication>>(emptyList())
    val applicants: LiveData<List<JobApplication>> = _applicants

    private val _updateState = MutableLiveData<ResultState<Unit>>(ResultState.Idle)
    val updateState: LiveData<ResultState<Unit>> = _updateState

    fun observe(recruiterId: String) {
        Log.d(TAG, "observe() called for recruiter: $recruiterId")
        viewModelScope.launch {
            applicationRepository.observeRecruiterApplicants(recruiterId)
                .catch { 
                    Log.e(TAG, "Error observing applicants: ${it.message}")
                    _applicants.postValue(emptyList()) 
                }
                .collect { 
                    Log.d(TAG, "Received ${it.size} applicants")
                    _applicants.postValue(it) 
                }
        }
    }

    fun updateStage(
        application: JobApplication,
        newStage: String,
        note: String = "",
        interviewDate: Long? = null,
        interviewMode: String? = null,
        interviewLocationOrLink: String? = null
    ) {
        Log.d(TAG, "updateStage() called: ${application.applicationId} -> $newStage")
        viewModelScope.launch {
            _updateState.value = ResultState.Loading
            applicationRepository.updateStage(
                application = application,
                newStage = newStage,
                note = note,
                interviewDate = interviewDate,
                interviewMode = interviewMode,
                interviewLocationOrLink = interviewLocationOrLink
            )
                .onSuccess { 
                    Log.d(TAG, "Stage updated successfully")
                    _updateState.value = ResultState.Success(Unit) 
                }
                .onFailure { 
                    Log.e(TAG, "Update failed: ${it.message}")
                    _updateState.value = ResultState.Error(it.message ?: "Update failed") 
                }
        }
    }
}

