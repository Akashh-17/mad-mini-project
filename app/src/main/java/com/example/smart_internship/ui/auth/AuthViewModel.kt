package com.example.smart_internship.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smart_internship.data.model.AuthRequest
import com.example.smart_internship.data.model.RoleType
import com.example.smart_internship.data.repository.AuthRepository
import com.example.smart_internship.util.ResultState
import com.google.firebase.auth.AuthCredential
import kotlinx.coroutines.launch

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _authState = MutableLiveData<ResultState<RoleType>>(ResultState.Idle)
    val authState: LiveData<ResultState<RoleType>> = _authState

    private val _selectedRole = MutableLiveData(RoleType.STUDENT)
    val selectedRole: LiveData<RoleType> = _selectedRole

    fun setRole(role: RoleType) {
        _selectedRole.value = role
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authState.value = ResultState.Loading
            authRepository.login(email, password)
                .onSuccess { uid ->
                    authRepository.fetchRole(uid)
                        .onSuccess { role -> _authState.value = ResultState.Success(role) }
                        .onFailure { _authState.value = ResultState.Error(it.message ?: "Role fetch failed") }
                }
                .onFailure { _authState.value = ResultState.Error(it.message ?: "Login failed") }
        }
    }

    fun signUp(request: AuthRequest) {
        viewModelScope.launch {
            _authState.value = ResultState.Loading
            authRepository.signUp(request)
                .onSuccess {
                    _authState.value = ResultState.Success(request.roleType)
                }
                .onFailure {
                    _authState.value = ResultState.Error(it.message ?: "Signup failed")
                }
        }
    }

    fun signInWithGoogle(credential: AuthCredential) {
        val role = _selectedRole.value ?: RoleType.STUDENT
        viewModelScope.launch {
            _authState.value = ResultState.Loading
            authRepository.signInWithGoogle(credential, role)
                .onSuccess { actualRole ->
                    _authState.value = ResultState.Success(actualRole)
                }
                .onFailure {
                    _authState.value = ResultState.Error(it.message ?: "Google Sign In failed")
                }
        }
    }
}
