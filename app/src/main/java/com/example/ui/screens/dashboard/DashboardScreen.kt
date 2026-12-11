package com.example.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FollowTheSigns
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.core.util.Formatters
import com.example.domain.model.PermissionCode
import com.example.domain.model.TransactionType
import com.example.ui.components.ChartBarItem
import com.example.ui.components.DualBarChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MinistryViewModel
import com.example.ui.viewmodel.OperationsViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
  mainViewModel: MainViewModel,
  ministryViewModel: MinistryViewModel,
  operationsViewModel: OperationsViewModel,
  onOpenSearch: () -> Unit,
  onOpenReminders: () -> Unit,
  onNavigateMembers: (openAdd: Boolean) -> Unit,
  onNavigateAttendance: (openAdd: Boolean) -> Unit,
  onNavigateDepartments: (openAddWorker: Boolean) -> Unit,
  onNavigateFinance: (openIncome: Boolean, openExpense: Boolean) -> Unit,
  onNavigateEvents: (openAdd: Boolean) -> Unit,
  onNavigateFollowUps: () -> Unit,
) {
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val summary by mainViewModel.dashboardSummary.collectAsStateWithLifecycle()
  val activities by mainViewModel.recentActivities.collectAsStateWithLifecycle()
  val sessions by ministryViewModel.attendanceSessions.collectAsStateWithLifecycle()
  val attendanceRecords by ministryViewModel.allAttendanceRecords.collectAsStateWithLifecycle()
  val events by ministryViewModel.events.collectAsStateWithLifecycle()
  val transactions by operationsViewModel.transactions.collectAsStateWithLifecycle()
  val reminders by operationsViewModel.reminders.collectAsStateWithLifecycle()

  val symbol = profile?.currencySymbol ?: "₦"
  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"
  val canViewFinance = session.hasPermission(PermissionCode.FINANCE_VIEW)
  val canManageFinance = session.hasPermission(PermissionCode.FINANCE_MANAGE)
  val canManageMembers = session.hasPermission(PermissionCode.MEMBERS_MANAGE)
  val canManageAttendance = session.hasPermission(PermissionCode.ATTENDANCE_MANAGE)
  val canManageDepts = session.hasPermission(PermissionCode.DEPARTMENTS_MANAGE)
  val canManageEvents = session.hasPermission(PermissionCode.EVENTS_MANAGE)

  val pendingReminderCount = remember(reminders) { reminders.count { !it.isCompleted } }

  // Monthly finance chart (last 4 months)
  val financeChartItems = remember(transactions) {
    val cal = Calendar.getInstance()
    val fmt = SimpleDateFormat("MMM", Locale.US)
    (3 downTo 0).map { offset ->
      val c = Calendar.getInstance().apply {
        timeInMillis = cal.timeInMillis
        add(Calendar.MONTH, -offset)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
      val start = c.timeInMillis
      val endCal = (c.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
      val end = endCal.timeInMillis
      val monthTx = transactions.filter { it.transactionDate in start until end }
      val inc = monthTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountMinor } / 100f
      val exp = monthTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountMinor } / 100f
      ChartBarItem(label = fmt.format(Date(start)), primaryValue = inc, secondaryValue = exp)
    }
  }

  // Recent attendance chart (last 5 sessions)
  val attendanceChartItems = remember(sessions, attendanceRecords) {
    sessions.take(5).reversed().map { s ->
      val recCount = attendanceRecords.count { it.sessionId == s.id && it.status == "PRESENT" }
      val manual = s.menCount + s.womenCount + s.childrenCount
      val total = maxOf(recCount, manual) + s.visitorCount
      ChartBarItem(label = Formatters.formatDate(s.serviceDate, "dd/MM"), primaryValue = total.toFloat())
    }
  }

  val upcomingEventsList = remember(events) {
    val today = Formatters.startOfDay(System.currentTimeMillis())
    events.filter { it.status == "UPCOMING" && it.startDateTime >= today }.take(3)
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = profile?.churchName ?: "ChurchDesk",
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${session.currentUser?.fullName ?: "Staff"} • ${session.currentRole?.name ?: ""}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
        },
        actions = {
          IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("dashboard_search_button")) {
            Icon(Icons.Rounded.Search, contentDescription = "Global Search")
          }
          IconButton(onClick = onOpenReminders, modifier = Modifier.testTag("dashboard_reminders_button")) {
            Box {
              Icon(Icons.Rounded.Notifications, contentDescription = "Reminders")
              if (pendingReminderCount > 0) {
                Box(
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(GoldAccent),
                )
              }
            }
          }
          IconButton(onClick = { mainViewModel.lockApp() }, modifier = Modifier.testTag("lock_app_button")) {
            Icon(Icons.Rounded.Lock, contentDescription = "Lock Workspace")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .padding(padding)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Sanctuary Banner
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(148.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_sanctuary_banner),
              contentDescription = "Sanctuary Header",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.58f))
                .padding(18.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  StatusPill(
                    text = "100% OFFLINE • LOCAL VAULT",
                    containerColor = GoldAccent.copy(alpha = 0.22f),
                    contentColor = GoldAccent,
                  )
                  Spacer(modifier = Modifier.height(10.dp))
                  Text(
                    text = profile?.pastorName?.takeIf { it.isNotBlank() }?.let { "Pastor: $it" }
                      ?: "Church Administration Hub",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                  )
                  Text(
                    text = Formatters.formatDate(System.currentTimeMillis(), "EEEE, $datePattern"),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                  )
                }
                val logoFile = remember(profile?.logoUri) {
                  profile?.logoUri?.let { File(it) }?.takeIf { it.exists() }
                }
                if (logoFile != null) {
                  Image(
                    painter = rememberAsyncImagePainter(logoFile),
                    contentDescription = "Church logo",
                    modifier = Modifier
                      .size(62.dp)
                      .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                  )
                } else {
                  Image(
                    painter = painterResource(id = R.drawable.img_church_emblem),
                    contentDescription = "Church emblem",
                    modifier = Modifier
                      .size(62.dp)
                      .clip(CircleShape),
                  )
                }
              }
            }
          }
        }
      }

      // Quick Actions
      item {
        SectionHeader(title = "Quick Actions", subtitle = "Frequent administrative tasks")
        Spacer(modifier = Modifier.height(10.dp))
        val quickActions = buildList {
          if (canManageMembers) add(Triple("Register Member", Icons.Rounded.PersonAdd) { onNavigateMembers(true) })
          if (canManageAttendance) add(Triple("Record Attendance", Icons.Rounded.HowToReg) { onNavigateAttendance(true) })
          if (canManageDepts) add(Triple("Add Worker", Icons.Rounded.Badge) { onNavigateDepartments(true) })
          if (canManageFinance) add(Triple("Record Income", Icons.Rounded.ArrowDownward) { onNavigateFinance(true, false) })
          if (canManageFinance) add(Triple("Record Expense", Icons.Rounded.ArrowUpward) { onNavigateFinance(false, true) })
          if (canManageEvents) add(Triple("Create Event", Icons.Rounded.Event) { onNavigateEvents(true) })
        }
        if (quickActions.isEmpty()) {
          Text(
            text = "View-only access active for your role.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(quickActions) { (label, icon, action) ->
              QuickActionChip(
                label = label,
                icon = icon,
                onClick = action,
                modifier = Modifier.testTag("quick_action_${label.lowercase().replace(' ', '_')}"),
              )
            }
          }
        }
      }

      // Membership & Ministry Metrics
      item {
        SectionHeader(title = "Church Overview", subtitle = "Live statistics from local SQLite database")
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
              title = "Total Members",
              value = summary.totalMembers.toString(),
              subtitle = "${summary.activeMembers} active",
              icon = Icons.Rounded.Groups,
              onClick = { onNavigateMembers(false) },
              modifier = Modifier.weight(1f),
            )
            KpiCard(
              title = "New This Month",
              value = summary.newMembersThisMonth.toString(),
              subtitle = "Recent joins",
              icon = Icons.Rounded.PersonAdd,
              accentColor = EmeraldSuccess,
              onClick = { onNavigateMembers(false) },
              modifier = Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
              title = "Active Workers",
              value = summary.totalWorkers.toString(),
              subtitle = "${summary.totalDepartments} departments",
              icon = Icons.Rounded.Workspaces,
              accentColor = GoldAccent,
              onClick = { onNavigateDepartments(false) },
              modifier = Modifier.weight(1f),
            )
            KpiCard(
              title = "Today's Attendance",
              value = summary.todaysAttendance.toString(),
              subtitle = "Members + visitors",
              icon = Icons.Rounded.HowToReg,
              onClick = { onNavigateAttendance(false) },
              modifier = Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
              title = "Upcoming Events",
              value = summary.upcomingEventsCount.toString(),
              subtitle = "Scheduled programmes",
              icon = Icons.Rounded.CalendarMonth,
              onClick = { onNavigateEvents(false) },
              modifier = Modifier.weight(1f),
            )
            KpiCard(
              title = "Follow-Ups",
              value = summary.outstandingFollowUpsCount.toString(),
              subtitle = if (summary.overdueFollowUpsCount > 0) "${summary.overdueFollowUpsCount} overdue" else "All on track",
              icon = Icons.Rounded.FollowTheSigns,
              accentColor = if (summary.overdueFollowUpsCount > 0) CrimsonError else AmberWarning,
              onClick = onNavigateFollowUps,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Financial Overview (Role Restricted)
      if (canViewFinance) {
        item {
          SectionHeader(
            title = "Financial Snapshot",
            subtitle = "This month & overall balance",
            actionLabel = "Open Ledger",
            onAction = { onNavigateFinance(false, false) },
          )
          Spacer(modifier = Modifier.height(10.dp))
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              KpiCard(
                title = "Monthly Income",
                value = Formatters.formatCurrency(summary.monthlyIncomeMinor, symbol),
                icon = Icons.Rounded.ArrowDownward,
                accentColor = EmeraldSuccess,
                isMonospace = true,
                onClick = { onNavigateFinance(false, false) },
                modifier = Modifier.weight(1f),
              )
              KpiCard(
                title = "Monthly Expenses",
                value = Formatters.formatCurrency(summary.monthlyExpensesMinor, symbol),
                icon = Icons.Rounded.ArrowUpward,
                accentColor = CrimsonError,
                isMonospace = true,
                onClick = { onNavigateFinance(false, false) },
                modifier = Modifier.weight(1f),
              )
            }
            KpiCard(
              title = "Overall Net Financial Balance",
              value = Formatters.formatCurrency(summary.overallBalanceMinor, symbol),
              subtitle = "Monthly net: ${Formatters.formatCurrency(summary.monthlyBalanceMinor, symbol)}",
              icon = Icons.Rounded.AccountBalanceWallet,
              accentColor = GoldAccent,
              isMonospace = true,
              onClick = { onNavigateFinance(false, false) },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("4-Month Income vs Expenses", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  LegendDot("Income", EmeraldSuccess)
                  LegendDot("Expense", CrimsonError)
                }
              }
              Spacer(modifier = Modifier.height(12.dp))
              DualBarChart(
                items = financeChartItems,
                primaryColor = EmeraldSuccess,
                secondaryColor = CrimsonError,
              )
            }
          }
        }
      }

      // Attendance Chart
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Recent Service Attendance Trend", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            if (attendanceChartItems.isEmpty()) {
              Text(
                text = "Record your first attendance session to view trends.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              DualBarChart(
                items = attendanceChartItems,
                primaryColor = MaterialTheme.colorScheme.primary,
                secondaryColor = GoldAccent,
              )
            }
          }
        }
      }

      // Upcoming Events Preview
      item {
        SectionHeader(
          title = "Upcoming Events",
          actionLabel = "View All",
          onAction = { onNavigateEvents(false) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (upcomingEventsList.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Rounded.Event,
            title = "No Upcoming Events",
            message = "Create church programmes, conferences, or outreach dates.",
            actionLabel = if (canManageEvents) "Create Event" else null,
            onAction = if (canManageEvents) ({ onNavigateEvents(true) }) else null,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            upcomingEventsList.forEach { ev ->
              Card(
                modifier = Modifier.fillMaxWidth().clickable { onNavigateEvents(false) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
              ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(42.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(GoldAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Rounded.Event, null, tint = GoldAccent)
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(ev.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                      "${Formatters.formatDateTime(ev.startDateTime, datePattern)} • ${ev.venue}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Recent Activities
      item {
        SectionHeader(title = "Recent Activity", subtitle = "Audit trail of church operations")
        Spacer(modifier = Modifier.height(8.dp))
        if (activities.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Rounded.OfflinePin,
            title = "Workspace Ready",
            message = "Actions across membership, finance, and ministry will appear here.",
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            activities.take(8).forEach { log ->
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text("${log.action}: ${log.details}".trimEnd(':', ' '), style = MaterialTheme.typography.bodyMedium)
                    Text(
                      "${log.actorName} • ${log.module} • ${Formatters.formatDateTime(log.timestamp, datePattern)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun QuickActionChip(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.clickable(onClick = onClick),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    tonalElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
  }
}

@Composable
private fun LegendDot(label: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Spacer(modifier = Modifier.width(4.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}
