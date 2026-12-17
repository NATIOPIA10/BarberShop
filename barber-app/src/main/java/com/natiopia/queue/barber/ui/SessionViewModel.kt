package com.natiopia.queue.barber.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.barber.data.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface Session {
    data object Loading : Session
    data object LoggedOut : Session
    data object Barber : Session
}

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val repo: AuthRepository,
) : ViewModel() {

    private val _session = MutableStateFlow<Session>(Session.Loading)
    val session: StateFlow<Session> = _session.asStateFlow()

    init {
        viewModelScope.launch { _session.value = resolve() }
    }

    private suspend fun resolve(): Session {
        if (!repo.isSignedIn) return Session.LoggedOut
        return try {
            if (repo.isBarber()) Session.Barber else { repo.signOut(); Session.LoggedOut }
        } catch (e: Exception) {
            // Offline at startup: keep the saved session. Security rules still protect the data.
            Session.Barber
        }
    }

    fun signOut() = repo.signOut()
}
