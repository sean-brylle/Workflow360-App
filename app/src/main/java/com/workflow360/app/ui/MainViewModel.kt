package com.workflow360.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.NotificationRepository
import com.workflow360.app.data.repository.TaskRepository
import com.workflow360.app.domain.model.Employee
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val employee: Employee) : SessionState
}

/** App-level state: who is logged in, the notification badge and the manager's approval badge. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    auth: AuthRepository,
    notifications: NotificationRepository,
    tasks: TaskRepository
) : ViewModel() {

    val session: StateFlow<SessionState> = auth.currentUser
        .map<Employee?, SessionState> { if (it == null) SessionState.LoggedOut else SessionState.LoggedIn(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    val unreadCount: StateFlow<Int> = auth.currentUser
        .flatMapLatest { user -> if (user == null) flowOf(0) else notifications.observeUnreadCount(user.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val pendingApprovals: StateFlow<Int> = tasks.observePendingApprovals()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
