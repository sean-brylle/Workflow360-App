package com.workflow360.app.data.session

import com.workflow360.app.core.AppConstants
import kotlinx.coroutines.flow.Flow

/** Remembers which employee is logged in so the session survives app restarts. */
class SessionManager(private val store: PrefsStore) {

    val userId: Flow<String?> =
        store.observe(AppConstants.KEY_SESSION_USER_ID) { it.getString(AppConstants.KEY_SESSION_USER_ID, null) }

    fun currentUserId(): String? = store.getString(AppConstants.KEY_SESSION_USER_ID)

    fun setUser(id: String) = store.putString(AppConstants.KEY_SESSION_USER_ID, id)

    fun clear() = store.remove(AppConstants.KEY_SESSION_USER_ID)
}
