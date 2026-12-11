package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.screens.auth.InitialSetupScreen
import com.example.ui.screens.auth.LockLoginScreen
import com.example.ui.screens.auth.UsersAndRolesScreen
import com.example.ui.screens.attendance.AttendanceScreen
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.departments.DepartmentsScreen
import com.example.ui.screens.events.EventsScreen
import com.example.ui.screens.finance.FinanceScreen
import com.example.ui.screens.followup.FollowUpScreen
import com.example.ui.screens.inventory.InventoryScreen
import com.example.ui.screens.members.MembersScreen
import com.example.ui.screens.more.MoreHubScreen
import com.example.ui.screens.notifications.RemindersScreen
import com.example.ui.screens.reports.ReportsScreen
import com.example.ui.screens.search.GlobalSearchScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MinistryViewModel
import com.example.ui.viewmodel.OperationsViewModel
import kotlinx.coroutines.delay

private data class TopLevelNavItem(
  val label: String,
  val route: ChurchDeskRoute,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

@Composable
fun ChurchDeskRoot(
  mainViewModel: MainViewModel,
  ministryViewModel: MinistryViewModel,
  operationsViewModel: OperationsViewModel,
) {
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val mainMsg by mainViewModel.uiMessage.collectAsStateWithLifecycle()
  val ministryMsg by ministryViewModel.feedback.collectAsStateWithLifecycle()
  val opsMsg by operationsViewModel.feedback.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(mainMsg) {
    mainMsg?.let {
      snackbarHostState.showSnackbar(it)
      mainViewModel.clearMessage()
    }
  }
  LaunchedEffect(ministryMsg) {
    ministryMsg?.let {
      snackbarHostState.showSnackbar(it)
      ministryViewModel.clearFeedback()
    }
  }
  LaunchedEffect(opsMsg) {
    opsMsg?.let {
      snackbarHostState.showSnackbar(it)
      operationsViewModel.clearFeedback()
    }
  }

  // Periodic inactivity check for automatic session lock
  LaunchedEffect(session.isLocked) {
    while (!session.isLocked) {
      delay(30_000L)
      mainViewModel.sessionManager.checkInactivityTimeout()
    }
  }

  if (!session.isInitialized) {
    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
      androidx.compose.foundation.layout.Box(
        modifier = Modifier.padding(padding).fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
    }
    return
  }

  if (session.needsInitialSetup) {
    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
      InitialSetupScreen(
        viewModel = mainViewModel,
        modifier = Modifier.padding(padding),
      )
    }
    return
  }

  if (session.isLocked) {
    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
      LockLoginScreen(
        viewModel = mainViewModel,
        modifier = Modifier.padding(padding),
      )
    }
    return
  }

  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = backStackEntry?.destination

  val topItems = remember {
    listOf(
      TopLevelNavItem("Dashboard", ChurchDeskRoute.Dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
      TopLevelNavItem("Members", ChurchDeskRoute.Members(), Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_members"),
      TopLevelNavItem("Attendance", ChurchDeskRoute.Attendance(), Icons.Rounded.HowToReg, Icons.Outlined.HowToReg, "nav_attendance"),
      TopLevelNavItem("Finance", ChurchDeskRoute.Finance(), Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
      TopLevelNavItem("More", ChurchDeskRoute.MoreHub, Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_more"),
    )
  }

  fun navigateTopLevel(route: ChurchDeskRoute) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  fun isSelected(item: TopLevelNavItem): Boolean {
    return when (item.route) {
      is ChurchDeskRoute.Dashboard -> currentDest?.hasRoute<ChurchDeskRoute.Dashboard>() == true
      is ChurchDeskRoute.Members -> currentDest?.hasRoute<ChurchDeskRoute.Members>() == true
      is ChurchDeskRoute.Attendance -> currentDest?.hasRoute<ChurchDeskRoute.Attendance>() == true
      is ChurchDeskRoute.Finance -> currentDest?.hasRoute<ChurchDeskRoute.Finance>() == true
      is ChurchDeskRoute.MoreHub -> currentDest?.hasRoute<ChurchDeskRoute.MoreHub>() == true
      else -> false
    }
  }

  val showPrimaryChrome = topItems.any { isSelected(it) }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      bottomBar = {
        if (showPrimaryChrome && !useNavRail) {
          NavigationBar {
            topItems.forEach { item ->
              val selected = isSelected(item)
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTopLevel(item.route) },
                icon = { Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label) },
                label = { Text(item.label, maxLines = 1) },
                modifier = Modifier.testTag(item.tag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
        if (showPrimaryChrome && useNavRail) {
          NavigationRail {
            topItems.forEach { item ->
              val selected = isSelected(item)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(item.route) },
                icon = { Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label) },
                label = { Text(item.label) },
                modifier = Modifier.testTag(item.tag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = ChurchDeskRoute.Dashboard,
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
          composable<ChurchDeskRoute.Dashboard> {
            DashboardScreen(
              mainViewModel = mainViewModel,
              ministryViewModel = ministryViewModel,
              operationsViewModel = operationsViewModel,
              onOpenSearch = { navController.navigate(ChurchDeskRoute.GlobalSearch) },
              onOpenReminders = { navController.navigate(ChurchDeskRoute.Reminders) },
              onNavigateMembers = { openAdd -> navController.navigate(ChurchDeskRoute.Members(openAdd)) },
              onNavigateAttendance = { openAdd -> navController.navigate(ChurchDeskRoute.Attendance(openAdd)) },
              onNavigateDepartments = { openAddWorker -> navController.navigate(ChurchDeskRoute.Departments(openAddWorker)) },
              onNavigateFinance = { inc, exp -> navController.navigate(ChurchDeskRoute.Finance(inc, exp)) },
              onNavigateEvents = { openAdd -> navController.navigate(ChurchDeskRoute.Events(openAdd)) },
              onNavigateFollowUps = { navController.navigate(ChurchDeskRoute.FollowUps) },
            )
          }
          composable<ChurchDeskRoute.Members> { entry ->
            val args = entry.toRoute<ChurchDeskRoute.Members>()
            MembersScreen(
              mainViewModel = mainViewModel,
              ministryViewModel = ministryViewModel,
              initialOpenAdd = args.openAdd,
            )
          }
          composable<ChurchDeskRoute.Attendance> { entry ->
            val args = entry.toRoute<ChurchDeskRoute.Attendance>()
            AttendanceScreen(
              mainViewModel = mainViewModel,
              ministryViewModel = ministryViewModel,
              initialOpenAdd = args.openAdd,
            )
          }
          composable<ChurchDeskRoute.Finance> { entry ->
            val args = entry.toRoute<ChurchDeskRoute.Finance>()
            FinanceScreen(
              mainViewModel = mainViewModel,
              operationsViewModel = operationsViewModel,
              initialOpenIncome = args.openIncome,
              initialOpenExpense = args.openExpense,
            )
          }
          composable<ChurchDeskRoute.MoreHub> {
            MoreHubScreen(
              onOpenDepartments = { navController.navigate(ChurchDeskRoute.Departments()) },
              onOpenFollowUps = { navController.navigate(ChurchDeskRoute.FollowUps) },
              onOpenEvents = { navController.navigate(ChurchDeskRoute.Events()) },
              onOpenInventory = { navController.navigate(ChurchDeskRoute.Inventory) },
              onOpenReports = { navController.navigate(ChurchDeskRoute.Reports) },
              onOpenReminders = { navController.navigate(ChurchDeskRoute.Reminders) },
              onOpenSearch = { navController.navigate(ChurchDeskRoute.GlobalSearch) },
              onOpenUsersAndRoles = { navController.navigate(ChurchDeskRoute.UsersAndRoles) },
              onOpenSettings = { navController.navigate(ChurchDeskRoute.Settings) },
            )
          }
          composable<ChurchDeskRoute.Departments> { entry ->
            val args = entry.toRoute<ChurchDeskRoute.Departments>()
            DepartmentsScreen(
              mainViewModel = mainViewModel,
              ministryViewModel = ministryViewModel,
              initialOpenAddWorker = args.openAddWorker,
              onBack = { navController.popBackStack() },
            )
          }
          composable<ChurchDeskRoute.FollowUps> {
            FollowUpScreen(
              mainViewModel = mainViewModel,
              ministryViewModel = ministryViewModel,
              onBack = { navController.popBackStack() },
            )
          }
          composable<ChurchDeskRoute.Events> { entry ->
            val args = entry.toRoute<ChurchDeskRoute.Events>()
            EventsScreen(
              mainViewModel = mainViewModel,
              ministryViewModel = ministryViewModel,
              initialOpenAdd = args.openAdd,
              onBack = { navController.popBackStack() },
            )
          }
          composable<ChurchDeskRoute.Inventory> {
            InventoryScreen(
              mainViewModel = mainViewModel,
              ministryViewModel = ministryViewModel,
              operationsViewModel = operationsViewModel,
              onBack = { navController.popBackStack() },
            )
          }
          composable<ChurchDeskRoute.Reports> {
            ReportsScreen(
              mainViewModel = mainViewModel,
              ministryViewModel = ministryViewModel,
              operationsViewModel = operationsViewModel,
              onBack = { navController.popBackStack() },
            )
          }
          composable<ChurchDeskRoute.Reminders> {
            RemindersScreen(
              mainViewModel = mainViewModel,
              operationsViewModel = operationsViewModel,
              onBack = { navController.popBackStack() },
            )
          }
          composable<ChurchDeskRoute.GlobalSearch> {
            GlobalSearchScreen(
              mainViewModel = mainViewModel,
              onBack = { navController.popBackStack() },
              onOpenMembers = { navController.navigate(ChurchDeskRoute.Members()) },
              onOpenDepartments = { navController.navigate(ChurchDeskRoute.Departments()) },
              onOpenFinance = { navController.navigate(ChurchDeskRoute.Finance()) },
              onOpenEvents = { navController.navigate(ChurchDeskRoute.Events()) },
              onOpenFollowUps = { navController.navigate(ChurchDeskRoute.FollowUps) },
              onOpenInventory = { navController.navigate(ChurchDeskRoute.Inventory) },
            )
          }
          composable<ChurchDeskRoute.UsersAndRoles> {
            UsersAndRolesScreen(
              viewModel = mainViewModel,
              onBack = { navController.popBackStack() },
            )
          }
          composable<ChurchDeskRoute.Settings> {
            SettingsScreen(
              mainViewModel = mainViewModel,
              onOpenUsersAndRoles = { navController.navigate(ChurchDeskRoute.UsersAndRoles) },
              onOpenReports = { navController.navigate(ChurchDeskRoute.Reports) },
              onBack = { navController.popBackStack() },
            )
          }
        }
      }
    }
  }
}
