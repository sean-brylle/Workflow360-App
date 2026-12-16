package com.workflow360.app.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.core.UiState
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.NotificationRepository
import com.workflow360.app.domain.model.AppNotification
import com.workflow360.app.domain.model.Employee
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModel(
    private val auth: AuthRepository,
    private val notifications: NotificationRepository
) : ViewModel() {

    val state: StateFlow<UiState<List<AppNotification>>> = auth.currentUser
        .flatMapLatest<Employee?, UiState<List<AppNotification>>> { user ->
            if (user == null) {
                flowOf(UiState.Loading)
            } else {
                notifications.observeForUser(user.id).map { list ->
                    if (list.isEmpty()) UiState.Empty else UiState.Success(list)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun markRead(id: String) {
        viewModelScope.launch { notifications.markAsRead(id) }
    }

    fun markAllRead() {
        viewModelScope.launch {
            val user = auth.currentUser.first() ?: return@launch
            notifications.markAllAsRead(user.id)
        }
    }
}
