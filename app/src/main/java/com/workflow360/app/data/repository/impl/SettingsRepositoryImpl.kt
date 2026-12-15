package com.workflow360.app.data.repository.impl

import com.workflow360.app.core.AppConstants
import com.workflow360.app.data.repository.SettingsRepository
import com.workflow360.app.data.session.PrefsStore
import com.workflow360.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** Profile settings kept in SharedPreferences (small key-value data; no need for Room). */
class SettingsRepositoryImpl(private val store: PrefsStore) : SettingsRepository {

    override val themeMode: Flow<ThemeMode> = store.observe(AppConstants.KEY_THEME_MODE) { prefs ->
        runCatching { ThemeMode.valueOf(prefs.getString(AppConstants.KEY_THEME_MODE, ThemeMode.SYSTEM.name)!!) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    override val notificationsEnabled: Flow<Boolean> = store.observe(AppConstants.KEY_NOTIFICATIONS_ENABLED) {
        it.getBoolean(AppConstants.KEY_NOTIFICATIONS_ENABLED, true)
    }

    override suspend fun setThemeMode(mode: ThemeMode) = store.putString(AppConstants.KEY_THEME_MODE, mode.name)

    override suspend fun setNotificationsEnabled(enabled: Boolean) =
        store.putBoolean(AppConstants.KEY_NOTIFICATIONS_ENABLED, enabled)
}
