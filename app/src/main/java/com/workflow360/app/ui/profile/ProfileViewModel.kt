package com.workflow360.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.core.UiState
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.SettingsRepository
import com.workflow360.app.data.repository.SyncRepository
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.SyncStatus
import com.workflow360.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileData(
    val user: Employee,
    val themeMode: ThemeMode,
    val notificationsEnabled: Boolean,
    val syncStatus: SyncStatus,
    val lastSync: Long?,
    val isOnline: Boolean
)

class ProfileViewModel(
    private val auth: AuthRepository,
    private val settings: SettingsRepository,
    private val sync: SyncRepository
) : ViewModel() {

    private val preferences = combine(settings.themeMode, settings.notificationsEnabled) { theme, notifications ->
        theme to notifications
    }
    private val syncInfo = combine(sync.status, sync.lastSyncTime, sync.isOnline) { status, last, online ->
        Triple(status, last, online)
    }

    val state: StateFlow<UiState<ProfileData>> = combine(auth.currentUser, preferences, syncInfo) { user, prefs, syncState ->
        if (user == null) {
            UiState.Loading
        } else {
            UiState.Success(
                ProfileData(user, prefs.first, prefs.second, syncState.first, syncState.second, syncState.third)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setNotificationsEnabled(enabled) }
    }

    fun syncNow() {
        viewModelScope.launch { sync.syncNow() }
    }

    fun logout() {
        viewModelScope.launch { auth.logout() }
    }
}
