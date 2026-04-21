package com.example.smart_internship.ui.common

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smart_internship.data.model.RecruiterProfile
import com.example.smart_internship.data.model.StudentProfile
import com.example.smart_internship.data.repository.AuthRepository
import com.example.smart_internship.data.repository.ProfileRepository
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _studentProfile = MutableLiveData<StudentProfile?>()
    val studentProfile: LiveData<StudentProfile?> = _studentProfile

    private val _recruiterProfile = MutableLiveData<RecruiterProfile?>()
    val recruiterProfile: LiveData<RecruiterProfile?> = _recruiterProfile

    fun loadStudent(uid: String) {
        viewModelScope.launch {
            _studentProfile.value = runCatching { profileRepository.getStudentProfile(uid) }
                .getOrNull()
        }
    }

    fun loadRecruiter(uid: String) {
        viewModelScope.launch {
            _recruiterProfile.value = runCatching { profileRepository.getRecruiterProfile(uid) }
                .getOrNull()
        }
    }

    fun logout() = authRepository.logout()
}

