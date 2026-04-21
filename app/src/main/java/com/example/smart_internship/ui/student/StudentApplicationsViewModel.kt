package com.example.smart_internship.ui.student

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smart_internship.data.model.JobApplication
import com.example.smart_internship.data.repository.ApplicationRepository
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class StudentApplicationsViewModel(
    private val applicationRepository: ApplicationRepository
) : ViewModel() {
    companion object {
        private const val TAG = "StudentApplications_DEBUG"
    }

    private val _applications = MutableLiveData<List<JobApplication>>(emptyList())
    val applications: LiveData<List<JobApplication>> = _applications

    fun observe(studentId: String) {
        Log.d(TAG, "observe() called for student: $studentId")
        viewModelScope.launch {
            applicationRepository.observeStudentApplications(studentId)
                .catch { 
                    Log.e(TAG, "Error: ${it.message}")
                    _applications.postValue(emptyList()) 
                }
                .collect { 
                    Log.d(TAG, "Received ${it.size} applications")
                    it.forEach { app ->
                        Log.d(TAG, "  - ${app.jobTitle} (${app.currentStage}/${app.status}, updated=${app.updatedAt})")
                    }
                    _applications.postValue(it) 
                }
        }
    }
}

