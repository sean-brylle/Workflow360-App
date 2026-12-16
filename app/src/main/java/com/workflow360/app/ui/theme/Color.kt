package com.workflow360.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.TaskStatus

/*
 * Palette: a restrained "operations floor" scheme. Harbor blue carries actions and navigation,
 * teal marks positive/secondary emphasis, amber and red are reserved for waiting and late work.
 * Neutrals are cool slate rather than pure grey/black.
 */

// Light scheme
val HarborBlue = Color(0xFF1D4E89)
val HarborBlueContainer = Color(0xFFD6E4F7)
val DeepTeal = Color(0xFF0E7C7B)
val TealContainer = Color(0xFFCDEEED)
val Ink = Color(0xFF172033)
val Slate = Color(0xFF475467)
val Mist = Color(0xFFF3F5F8)
val Paper = Color(0xFFFFFFFF)
val Fog = Color(0xFFE4E8EE)
val SignalRed = Color(0xFFB42318)
val SignalRedContainer = Color(0xFFFDE4E1)

// Dark scheme
val NightBackground = Color(0xFF0E1522)
val NightSurface = Color(0xFF172033)
val NightSurfaceHigh = Color(0xFF1F2A40)
val SkyBlue = Color(0xFF9CC3F0)
val SkyBlueContainer = Color(0xFF1B3E6B)
val AquaTeal = Color(0xFF6CD3CF)
val NightText = Color(0xFFE6EAF2)
val NightMuted = Color(0xFFA7B1C4)
val NightRed = Color(0xFFFF9A8F)

// Semantic colours (light, dark)
private val TodoLight = Color(0xFF667085)
private val TodoDark = Color(0xFFA7B1C4)
private val ProgressLight = Color(0xFF1D6FD1)
private val ProgressDark = Color(0xFF7DB2F5)
private val PendingLight = Color(0xFFB7791F)
private val PendingDark = Color(0xFFF0B85A)
private val DoneLight = Color(0xFF1B7F4B)
private val DoneDark = Color(0xFF6FD39B)
private val OverdueLight = Color(0xFFB42318)
private val OverdueDark = Color(0xFFFF9A8F)

@Composable
private fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun statusColor(status: TaskStatus): Color {
    val dark = isDark()
    return when (status) {
        TaskStatus.TODO -> if (dark) TodoDark else TodoLight
        TaskStatus.IN_PROGRESS -> if (dark) ProgressDark else ProgressLight
        TaskStatus.PENDING_APPROVAL -> if (dark) PendingDark else PendingLight
        TaskStatus.COMPLETED -> if (dark) DoneDark else DoneLight
    }
}

@Composable
fun overdueColor(): Color = if (isDark()) OverdueDark else OverdueLight

@Composable
fun successColor(): Color = if (isDark()) DoneDark else DoneLight

@Composable
fun warningColor(): Color = if (isDark()) PendingDark else PendingLight

@Composable
fun priorityColor(priority: Priority): Color {
    val dark = isDark()
    return when (priority) {
        Priority.LOW -> if (dark) TodoDark else TodoLight
        Priority.MEDIUM -> if (dark) ProgressDark else ProgressLight
        Priority.HIGH -> if (dark) PendingDark else PendingLight
        Priority.CRITICAL -> if (dark) OverdueDark else OverdueLight
    }
}

val TealDarkContainer = Color(0xFF1B4F4E)
val RedDarkContainer = Color(0xFF5A1E19)
