package com.natiopia.queue.barber.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.natiopia.queue.barber.data.AuthRepository
import com.natiopia.queue.barber.data.NotBarberException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LoginError { EMPTY_FIELDS, WRONG_CREDENTIALS, NO_INTERNET, NOT_BARBER, UNKNOWN }

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: LoginError? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repo: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(v: String) = _state.update { it.copy(email = v, error = null) }
    fun onPasswordChange(v: String) = _state.update { it.copy(password = v, error = null) }

    fun login(onSuccess: () -> Unit) {
        val s = _state.value
        if (s.loading) return
        if (s.email.isBlank() || s.password.isEmpty()) {
            _state.update { it.copy(error = LoginError.EMPTY_FIELDS) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val result = repo.signIn(s.email, s.password)
            _state.update { it.copy(loading = false) }
            result.onSuccess { onSuccess() }
                .onFailure { e -> _state.update { it.copy(error = e.toLoginError()) } }
        }
    }

    private fun Throwable.toLoginError(): LoginError = when (this) {
        is NotBarberException -> LoginError.NOT_BARBER
        is FirebaseNetworkException -> LoginError.NO_INTERNET
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> LoginError.WRONG_CREDENTIALS
        else -> LoginError.UNKNOWN
    }
}
