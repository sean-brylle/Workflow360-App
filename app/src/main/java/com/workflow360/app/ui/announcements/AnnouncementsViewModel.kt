package com.workflow360.app.ui.announcements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.core.DataResult
import com.workflow360.app.core.UiState
import com.workflow360.app.data.repository.AnnouncementRepository
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.domain.model.Announcement
import com.workflow360.app.domain.model.Role
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AnnouncementUi(val announcement: Announcement, val authorName: String)

data class AnnouncementsData(val isManager: Boolean, val items: List<AnnouncementUi>)

class AnnouncementsViewModel(
    private val auth: AuthRepository,
    private val announcements: AnnouncementRepository,
    employees: EmployeeRepository
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val state: StateFlow<UiState<AnnouncementsData>> = combine(
        auth.currentUser, announcements.observeAnnouncements(), employees.observeEmployees()
    ) { user, list, staff ->
        if (user == null) {
            UiState.Loading
        } else {
            val names = staff.associate { it.id to it.fullName }
            UiState.Success(
                AnnouncementsData(
                    isManager = user.role == Role.MANAGER,
                    items = list.map { AnnouncementUi(it, names[it.authorId] ?: "Unknown") }
                )
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** [onPublished] lets the dialog close itself only when publishing succeeded. */
    fun publish(title: String, body: String, important: Boolean, onPublished: () -> Unit) {
        viewModelScope.launch {
            val actor = auth.currentUser.first() ?: return@launch
            when (val result = announcements.publish(title, body, important, actor)) {
                is DataResult.Success -> { _messages.emit("Announcement published."); onPublished() }
                is DataResult.Error -> _messages.emit(result.message)
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            val actor = auth.currentUser.first() ?: return@launch
            when (val result = announcements.delete(id, actor)) {
                is DataResult.Success -> _messages.emit("Announcement deleted.")
                is DataResult.Error -> _messages.emit(result.message)
            }
        }
    }
}
