package com.example.personalintraplassas.ui.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.personalintraplassas.data.remote.PortalType
import com.example.personalintraplassas.data.repository.AuthRepository
import com.example.personalintraplassas.data.repository.AuthResult
import kotlinx.coroutines.launch

sealed class LoginUiState {
    data object Idle : LoginUiState()
    data object Loading : LoginUiState()
    data object Success : LoginUiState()
    data class Error(val message: String) : LoginUiState()
}

class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableLiveData<LoginUiState>(LoginUiState.Idle)
    val uiState: LiveData<LoginUiState> = _uiState

    private val _selectedPortal = MutableLiveData(PortalType.COLABORADOR)
    val selectedPortal: LiveData<PortalType> = _selectedPortal

    fun selectPortal(portal: PortalType) {
        if (_selectedPortal.value != portal) {
            _selectedPortal.value = portal
            clearError()
        }
    }

    fun login(usuario: String, password: String) {
        val portal = _selectedPortal.value ?: PortalType.COLABORADOR
        _uiState.value = LoginUiState.Loading
        viewModelScope.launch {
            when (val result = authRepository.login(usuario.trim(), password, portal)) {
                is AuthResult.Success -> _uiState.value = LoginUiState.Success
                is AuthResult.Error -> _uiState.value = LoginUiState.Error(result.message)
            }
        }
    }

    fun clearError() {
        if (_uiState.value is LoginUiState.Error) {
            _uiState.value = LoginUiState.Idle
        }
    }
}

class LoginViewModelFactory(
    private val authRepository: AuthRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            return LoginViewModel(authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
