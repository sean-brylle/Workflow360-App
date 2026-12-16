package com.workflow360.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.workflow360.app.WorkFlowApp
import com.workflow360.app.di.AppContainer
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.Role
import com.workflow360.app.ui.AppViewModelFactory
import com.workflow360.app.ui.MainViewModel
import com.workflow360.app.ui.SessionState
import com.workflow360.app.ui.analytics.AnalyticsScreen
import com.workflow360.app.ui.analytics.AnalyticsViewModel
import com.workflow360.app.ui.announcements.AnnouncementsScreen
import com.workflow360.app.ui.announcements.AnnouncementsViewModel
import com.workflow360.app.ui.approvals.ApprovalsScreen
import com.workflow360.app.ui.approvals.ApprovalsViewModel
import com.workflow360.app.ui.components.EmptyView
import com.workflow360.app.ui.components.LoadingView
import com.workflow360.app.ui.dashboard.DashboardScreen
import com.workflow360.app.ui.dashboard.DashboardViewModel
import com.workflow360.app.ui.login.LoginScreen
import com.workflow360.app.ui.login.LoginViewModel
import com.workflow360.app.ui.notifications.NotificationsScreen
import com.workflow360.app.ui.notifications.NotificationsViewModel
import com.workflow360.app.ui.profile.ProfileScreen
import com.workflow360.app.ui.profile.ProfileViewModel
import com.workflow360.app.ui.tasks.TaskDetailScreen
import com.workflow360.app.ui.tasks.TaskDetailViewModel
import com.workflow360.app.ui.tasks.TaskFormScreen
import com.workflow360.app.ui.tasks.TaskFormViewModel
import com.workflow360.app.ui.tasks.TaskListScreen
import com.workflow360.app.ui.tasks.TaskListViewModel

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

private val DASHBOARD_ITEM = NavItem(Routes.DASHBOARD, "Dashboard", Icons.Filled.Dashboard)
private val TASKS_ITEM = NavItem(Routes.TASKS, "Tasks", Icons.Filled.Checklist)
private val APPROVALS_ITEM = NavItem(Routes.APPROVALS, "Approvals", Icons.Filled.DoneAll)
private val NEWS_ITEM = NavItem(Routes.ANNOUNCEMENTS, "News", Icons.Filled.Campaign)
private val STATS_ITEM = NavItem(Routes.ANALYTICS, "Analytics", Icons.Filled.BarChart)

/** Role-based navigation: managers get Approvals; employees get the same screens minus approvals. */
private fun bottomItems(role: Role): List<NavItem> =
    if (role == Role.MANAGER) listOf(DASHBOARD_ITEM, TASKS_ITEM, APPROVALS_ITEM, NEWS_ITEM, STATS_ITEM)
    else listOf(DASHBOARD_ITEM, TASKS_ITEM, NEWS_ITEM, STATS_ITEM)

private val MAIN_ROUTES = setOf(
    Routes.DASHBOARD, Routes.TASKS, Routes.APPROVALS, Routes.ANNOUNCEMENTS,
    Routes.ANALYTICS, Routes.NOTIFICATIONS, Routes.PROFILE
)

private fun titleFor(route: String?): String = when (route) {
    Routes.DASHBOARD -> "Dashboard"
    Routes.TASKS -> "Tasks"
    Routes.APPROVALS -> "Approvals"
    Routes.ANNOUNCEMENTS -> "Announcements"
    Routes.ANALYTICS -> "Analytics"
    Routes.NOTIFICATIONS -> "Notifications"
    Routes.PROFILE -> "Profile & settings"
    Routes.TASK_DETAIL -> "Task details"
    Routes.TASK_FORM -> "Task"
    else -> "WorkFlow360"
}

/**
 * Root composable: decides between the login screen and the main app, draws the top and bottom
 * bars, and hosts every screen. [pendingTaskId] is set when the user opened the app by tapping a
 * notification; the host then jumps straight to that task.
 */
@Composable
fun AppNavHost(
    container: AppContainer,
    pendingTaskId: String?,
    onPendingTaskHandled: () -> Unit
) {
    val mainViewModel: MainViewModel = viewModel(factory = AppViewModelFactory(container))
    val session by mainViewModel.session.collectAsStateWithLifecycle()

    when (val s = session) {
        SessionState.Loading -> LoadingView()
        else -> {
            // The start destination is fixed once, at the first composition after the session is known.
            val startDestination = remember { if (s is SessionState.LoggedIn) Routes.DASHBOARD else Routes.LOGIN }
            MainScaffold(container, mainViewModel, s, startDestination, pendingTaskId, onPendingTaskHandled)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffold(
    container: AppContainer,
    mainViewModel: MainViewModel,
    session: SessionState,
    startDestination: String,
    pendingTaskId: String?,
    onPendingTaskHandled: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val user = (session as? SessionState.LoggedIn)?.employee
    val unread by mainViewModel.unreadCount.collectAsStateWithLifecycle()
    val pendingApprovals by mainViewModel.pendingApprovals.collectAsStateWithLifecycle()

    // React to logging in and out: send the user to the right place and clear the back stack.
    LaunchedEffect(user?.id) {
        val current = navController.currentBackStackEntry?.destination?.route
        if (user == null && current != null && current != Routes.LOGIN) {
            navController.navigate(Routes.LOGIN) { popUpTo(navController.graph.id) { inclusive = true } }
        } else if (user != null && current == Routes.LOGIN) {
            navController.navigate(Routes.DASHBOARD) { popUpTo(Routes.LOGIN) { inclusive = true } }
        }
    }

    // Opened from a notification: show that task once the user is signed in.
    LaunchedEffect(pendingTaskId, user?.id) {
        if (pendingTaskId != null && user != null) {
            navController.navigate(Routes.taskDetail(pendingTaskId))
            onPendingTaskHandled()
        }
    }

    val showBars = user != null && route != Routes.LOGIN
    val isMainDestination = route in MAIN_ROUTES

    Scaffold(
        topBar = {
            if (showBars) {
                TopAppBar(
                    title = { Text(titleFor(route)) },
                    navigationIcon = {
                        if (!isMainDestination) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    actions = {
                        if (isMainDestination) {
                            IconButton(onClick = { navController.navigate(Routes.NOTIFICATIONS) { launchSingleTop = true } }) {
                                BadgedBox(badge = { if (unread > 0) Badge { Text(unread.toString()) } }) {
                                    Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                                }
                            }
                            IconButton(onClick = { navController.navigate(Routes.PROFILE) { launchSingleTop = true } }) {
                                Icon(Icons.Filled.AccountCircle, contentDescription = "Profile and settings")
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showBars && user != null) {
                NavigationBar {
                    bottomItems(user.role).forEach { item ->
                        NavigationBarItem(
                            selected = route == item.route,
                            onClick = { navigateTopLevel(navController, item.route) },
                            icon = {
                                if (item.route == Routes.APPROVALS && pendingApprovals > 0) {
                                    BadgedBox(badge = { Badge { Text(pendingApprovals.toString()) } }) {
                                        Icon(item.icon, contentDescription = item.label)
                                    }
                                } else {
                                    Icon(item.icon, contentDescription = item.label)
                                }
                            },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(Modifier.padding(padding)) {
            NavHost(navController = navController, startDestination = startDestination) {

                composable(Routes.LOGIN) {
                    val vm: LoginViewModel = viewModel(factory = AppViewModelFactory(container))
                    LoginScreen(vm)
                }

                composable(Routes.DASHBOARD) {
                    val vm: DashboardViewModel = viewModel(factory = AppViewModelFactory(container))
                    DashboardScreen(
                        vm,
                        onOpenTask = { navController.navigate(Routes.taskDetail(it)) },
                        onOpenApprovals = { navigateTopLevel(navController, Routes.APPROVALS) },
                        onOpenAnnouncements = { navigateTopLevel(navController, Routes.ANNOUNCEMENTS) }
                    )
                }

                composable(Routes.TASKS) {
                    val vm: TaskListViewModel = viewModel(factory = AppViewModelFactory(container))
                    TaskListScreen(
                        vm,
                        onOpenTask = { navController.navigate(Routes.taskDetail(it)) },
                        onCreateTask = { navController.navigate(Routes.taskForm()) }
                    )
                }

                composable(
                    Routes.TASK_DETAIL,
                    arguments = listOf(navArgument(Routes.ARG_TASK_ID) { type = NavType.StringType })
                ) { entry ->
                    val taskId = entry.taskId()
                    val vm: TaskDetailViewModel = viewModel(factory = AppViewModelFactory(container, taskId))
                    TaskDetailScreen(
                        vm,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.taskForm(it)) }
                    )
                }

                composable(
                    Routes.TASK_FORM,
                    arguments = listOf(navArgument(Routes.ARG_TASK_ID) { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    RequireManager(user) {
                        val vm: TaskFormViewModel = viewModel(factory = AppViewModelFactory(container, entry.taskId()))
                        TaskFormScreen(vm, onDone = { navController.popBackStack() })
                    }
                }

                composable(Routes.APPROVALS) {
                    RequireManager(user) {
                        val vm: ApprovalsViewModel = viewModel(factory = AppViewModelFactory(container))
                        ApprovalsScreen(vm, onOpenTask = { navController.navigate(Routes.taskDetail(it)) })
                    }
                }

                composable(Routes.ANNOUNCEMENTS) {
                    val vm: AnnouncementsViewModel = viewModel(factory = AppViewModelFactory(container))
                    AnnouncementsScreen(vm)
                }

                composable(Routes.ANALYTICS) {
                    val vm: AnalyticsViewModel = viewModel(factory = AppViewModelFactory(container))
                    AnalyticsScreen(vm)
                }

                composable(Routes.NOTIFICATIONS) {
                    val vm: NotificationsViewModel = viewModel(factory = AppViewModelFactory(container))
                    NotificationsScreen(vm, onOpenTask = { navController.navigate(Routes.taskDetail(it)) })
                }

                composable(Routes.PROFILE) {
                    val vm: ProfileViewModel = viewModel(factory = AppViewModelFactory(container))
                    ProfileScreen(vm)
                }
            }
        }
    }
}

private fun NavBackStackEntry.taskId(): String? = arguments?.getString(Routes.ARG_TASK_ID)

/** Bottom-bar navigation: one copy of each top-level screen, state restored when returning. */
private fun navigateTopLevel(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Screen-level guard: employees who somehow reach a manager-only route see an explanation instead. */
@Composable
private fun RequireManager(user: Employee?, content: @Composable () -> Unit) {
    when {
        user == null -> LoadingView()
        user.role != Role.MANAGER ->
            EmptyView(Icons.Filled.Lock, "Managers only", "Your role does not have access to this screen.")
        else -> content()
    }
}

/** Convenience for previews/tests: the container held by the running application. */
@Composable
fun rememberAppContainer(): AppContainer {
    val context = LocalContext.current
    return remember { (context.applicationContext as WorkFlowApp).container }
}
