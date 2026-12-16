package com.workflow360.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workflow360.app.core.AppConstants
import com.workflow360.app.domain.model.ThemeMode
import com.workflow360.app.ui.navigation.AppNavHost
import com.workflow360.app.ui.theme.WorkFlowTheme

class MainActivity : ComponentActivity() {

    // Task id carried by a tapped notification; observed by Compose so a new tap while open also works.
    private var pendingTaskId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingTaskId = intent?.getStringExtra(AppConstants.EXTRA_TASK_ID)

        val container = (application as WorkFlowApp).container

        setContent {
            val themeMode by container.settingsRepository.themeMode
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val user by container.authRepository.currentUser.collectAsStateWithLifecycle(initialValue = null)

            // Android 13+ asks for notification permission at runtime; ask once after the first login.
            val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
            LaunchedEffect(user?.id) {
                if (user != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            WorkFlowTheme(themeMode) {
                AppNavHost(
                    container = container,
                    pendingTaskId = pendingTaskId,
                    onPendingTaskHandled = { pendingTaskId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingTaskId = intent.getStringExtra(AppConstants.EXTRA_TASK_ID)
    }
}
