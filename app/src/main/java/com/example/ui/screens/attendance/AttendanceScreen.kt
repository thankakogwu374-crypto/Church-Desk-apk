package com.example.ui.screens.attendance

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.Formatters
import com.example.data.local.entity.AttendanceSession
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.PermissionCode
import com.example.domain.model.ServiceType
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.PermissionLockedCard
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MinistryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
  mainViewModel: MainViewModel,
  ministryViewModel: MinistryViewModel,
  initialOpenAdd: Boolean = false,
) {
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val sessions by ministryViewModel.attendanceSessions.collectAsStateWithLifecycle()
  val allRecords by ministryViewModel.allAttendanceRecords.collectAsStateWithLifecycle()
  val declining by ministryViewModel.decliningAttendanceMembers.collectAsStateWithLifecycle()

  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"
  val canView = session.hasPermission(PermissionCode.ATTENDANCE_VIEW)
  val canManage = session.hasPermission(PermissionCode.ATTENDANCE_MANAGE)

  var selectedTab by remember { mutableStateOf(0) }
  var activeSessionId by remember { mutableStateOf<Long?>(null) }
  var showCreateDialog by remember { mutableStateOf(initialOpenAdd && canManage) }
  var deletingSession by remember { mutableStateOf<AttendanceSession?>(null) }

  LaunchedEffect(initialOpenAdd) {
    if (initialOpenAdd && canManage) showCreateDialog = true
  }

  val activeSession = remember(sessions, activeSessionId) {
    sessions.firstOrNull { it.id == activeSessionId }
  }

  if (activeSession != null) {
    AttendanceRollCallView(
      session = activeSession,
      ministryViewModel = ministryViewModel,
      datePattern = datePattern,
      canManage = canManage,
      onBack = { activeSessionId = null },
    )
  } else {
    Scaffold(
      topBar = {
        TopAppBar(title = { Text("Attendance Management") })
      },
      floatingActionButton = {
        if (canManage && selectedTab == 0) {
          FloatingActionButton(
            onClick = { showCreateDialog = true },
            modifier = Modifier.testTag("add_attendance_session_fab"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "New Attendance Session")
          }
        }
      },
    ) { padding ->
      if (!canView) {
        PermissionLockedCard(
          title = "Attendance Access Restricted",
          description = "Your current role cannot view attendance records.",
          modifier = Modifier.padding(padding).padding(16.dp),
        )
        return@Scaffold
      }

      Column(modifier = Modifier.padding(padding).fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
          Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Sessions (${sessions.size})") })
          Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Reports & Alerts") })
        }

        if (selectedTab == 0) {
          if (sessions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
              EmptyStateCard(
                icon = Icons.Rounded.HowToReg,
                title = "No Attendance Sessions",
                message = "Create a Sunday, Midweek, or Prayer service session to record member and visitor attendance.",
                actionLabel = if (canManage) "Create Attendance Session" else null,
                onAction = if (canManage) ({ showCreateDialog = true }) else null,
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(sessions, key = { it.id }) { s ->
                val recs = allRecords.filter { it.sessionId == s.id }
                val present = recs.count { it.status == "PRESENT" }
                val manual = s.menCount + s.womenCount + s.childrenCount
                val total = maxOf(present, manual) + s.visitorCount
                Card(
                  modifier = Modifier.fillMaxWidth().clickable { activeSessionId = s.id },
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                ) {
                  Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(s.title, style = MaterialTheme.typography.titleMedium)
                      Text(
                        "${s.customServiceType.ifBlank { s.serviceType.replace('_', ' ') }} • ${Formatters.formatDate(s.serviceDate, datePattern)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(modifier = Modifier.height(6.dp))
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill("Total: $total", EmeraldSuccessContainer, EmeraldSuccess)
                        StatusPill("Visitors: ${s.visitorCount}", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                      }
                    }
                    if (canManage) {
                      IconButton(onClick = { deletingSession = s }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete session", tint = MaterialTheme.colorScheme.error)
                      }
                    }
                  }
                }
              }
            }
          }
        } else {
          // Weekly & Monthly Reports + Declining Attendance
          val now = System.currentTimeMillis()
          val weekStart = Formatters.startOfWeek(now)
          val monthStart = Formatters.startOfMonth(now)
          val weekSessions = sessions.filter { it.serviceDate >= weekStart }
          val monthSessions = sessions.filter { it.serviceDate >= monthStart }

          fun totalFor(list: List<AttendanceSession>): Int = list.sumOf { s ->
            val p = allRecords.count { it.sessionId == s.id && it.status == "PRESENT" }
            val m = s.menCount + s.womenCount + s.childrenCount
            maxOf(p, m) + s.visitorCount
          }

          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                  title = "This Week",
                  value = totalFor(weekSessions).toString(),
                  subtitle = "${weekSessions.size} services",
                  icon = Icons.Rounded.HowToReg,
                  modifier = Modifier.weight(1f),
                )
                KpiCard(
                  title = "This Month",
                  value = totalFor(monthSessions).toString(),
                  subtitle = "${monthSessions.size} services",
                  icon = Icons.Rounded.HowToReg,
                  accentColor = EmeraldSuccess,
                  modifier = Modifier.weight(1f),
                )
              }
            }

            item {
              Text("Declining Attendance Alerts", style = MaterialTheme.typography.titleLarge)
              Text(
                "Active members absent in 2+ recent sessions or below 50% attendance",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            if (declining.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Rounded.TrendingDown,
                  title = "No Declining Attendance Detected",
                  message = "Members with repeated absences across recent sessions will be flagged here for pastoral care.",
                )
              }
            } else {
              items(declining, key = { it.member.id }) { alert ->
                Card(
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.35f)),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(alert.member.fullName, style = MaterialTheme.typography.titleMedium)
                      Text(
                        "${alert.member.phoneNumber} • ${alert.recentAbsences} recent absences",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    StatusPill(
                      text = "${alert.attendanceRatePercent}% rate",
                      containerColor = CrimsonErrorContainer,
                      contentColor = CrimsonError,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    CreateSessionDialog(
      datePattern = datePattern,
      onDismiss = { showCreateDialog = false },
      onSave = { newSession ->
        ministryViewModel.saveAttendanceSession(newSession) { createdId ->
          showCreateDialog = false
          activeSessionId = createdId
        }
      },
    )
  }

  deletingSession?.let { target ->
    ConfirmActionDialog(
      title = "Delete Attendance Session",
      message = "Remove '${target.title}' and all its recorded attendance entries?",
      confirmLabel = "Delete",
      onConfirm = {
        ministryViewModel.deleteAttendanceSession(target.id)
        deletingSession = null
      },
      onDismiss = { deletingSession = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttendanceRollCallView(
  session: AttendanceSession,
  ministryViewModel: MinistryViewModel,
  datePattern: String,
  canManage: Boolean,
  onBack: () -> Unit,
) {
  val members by ministryViewModel.allMembers.collectAsStateWithLifecycle()
  val records by ministryViewModel.observeRecordsForSession(session.id).collectAsStateWithLifecycle(initialValue = emptyList())
  val activeMembers = remember(members) { members.filter { !it.isArchived } }
  val recordMap = remember(records) { records.associateBy { it.memberId } }

  var search by remember { mutableStateOf("") }
  var visitorCountInput by remember(session.visitorCount) { mutableStateOf(session.visitorCount.toString()) }
  var menInput by remember(session.menCount) { mutableStateOf(session.menCount.toString()) }
  var womenInput by remember(session.womenCount) { mutableStateOf(session.womenCount.toString()) }
  var childrenInput by remember(session.childrenCount) { mutableStateOf(session.childrenCount.toString()) }

  val filteredMembers = remember(activeMembers, search) {
    val q = search.trim().lowercase()
    if (q.isBlank()) activeMembers else activeMembers.filter {
      it.fullName.lowercase().contains(q) || it.phoneNumber.lowercase().contains(q)
    }
  }

  val presentCount = records.count { it.status == AttendanceStatus.PRESENT.name }
  val absentCount = records.count { it.status == AttendanceStatus.ABSENT.name }
  val excusedCount = records.count { it.status == AttendanceStatus.EXCUSED.name }
  val manualBase = (menInput.toIntOrNull() ?: 0) + (womenInput.toIntOrNull() ?: 0) + (childrenInput.toIntOrNull() ?: 0)
  val totalWithVisitors = maxOf(presentCount, manualBase) + (visitorCountInput.toIntOrNull() ?: 0)

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(session.title)
            Text(
              Formatters.formatDate(session.serviceDate, datePattern),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.padding(padding).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              StatusPill("Present: $presentCount", EmeraldSuccessContainer, EmeraldSuccess)
              StatusPill("Absent: $absentCount", CrimsonErrorContainer, CrimsonError)
              StatusPill("Excused: $excusedCount", AmberWarningContainer, AmberWarning)
            }
            Text("Total Service Attendance: $totalWithVisitors", style = MaterialTheme.typography.titleMedium)

            if (canManage) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = visitorCountInput,
                  onValueChange = { visitorCountInput = it.filter(Char::isDigit) },
                  label = { Text("Visitors") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                  value = menInput,
                  onValueChange = { menInput = it.filter(Char::isDigit) },
                  label = { Text("Men") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                  value = womenInput,
                  onValueChange = { womenInput = it.filter(Char::isDigit) },
                  label = { Text("Women") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                  value = childrenInput,
                  onValueChange = { childrenInput = it.filter(Char::isDigit) },
                  label = { Text("Children") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
              }
              Button(
                onClick = {
                  ministryViewModel.saveAttendanceSession(
                    session.copy(
                      visitorCount = visitorCountInput.toIntOrNull() ?: 0,
                      menCount = menInput.toIntOrNull() ?: 0,
                      womenCount = womenInput.toIntOrNull() ?: 0,
                      childrenCount = childrenInput.toIntOrNull() ?: 0,
                    )
                  )
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Save Headcounts & Visitors")
              }
            }
          }
        }
      }

      item {
        SearchField(
          query = search,
          onQueryChange = { search = it },
          placeholder = "Search registered members to mark...",
          testTag = "attendance_member_search",
        )
      }

      if (filteredMembers.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.HowToReg,
            title = "No Members Found",
            message = "Register members in the Members directory to mark individual roll-call attendance.",
          )
        }
      } else {
        items(filteredMembers, key = { it.id }) { member ->
          val currentStatus = recordMap[member.id]?.status
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(member.fullName, style = MaterialTheme.typography.titleMedium)
              Text(member.phoneNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Spacer(modifier = Modifier.height(8.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AttendanceStatus.entries.forEach { st ->
                  val selected = currentStatus == st.name
                  FilterChip(
                    selected = selected,
                    enabled = canManage,
                    onClick = {
                      ministryViewModel.markMemberAttendance(session.id, member.id, st.name)
                    },
                    label = { Text(st.label) },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = when (st) {
                        AttendanceStatus.PRESENT -> EmeraldSuccessContainer
                        AttendanceStatus.ABSENT -> CrimsonErrorContainer
                        AttendanceStatus.EXCUSED -> AmberWarningContainer
                      },
                      selectedLabelColor = when (st) {
                        AttendanceStatus.PRESENT -> EmeraldSuccess
                        AttendanceStatus.ABSENT -> CrimsonError
                        AttendanceStatus.EXCUSED -> AmberWarning
                      },
                    ),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateSessionDialog(
  datePattern: String,
  onDismiss: () -> Unit,
  onSave: (AttendanceSession) -> Unit,
) {
  var title by remember { mutableStateOf("Sunday Worship Service") }
  var serviceType by remember { mutableStateOf(ServiceType.SUNDAY_SERVICE) }
  var customType by remember { mutableStateOf("") }
  var serviceDate by remember { mutableStateOf(System.currentTimeMillis()) }
  var visitorCount by remember { mutableStateOf("0") }
  var notes by remember { mutableStateOf("") }
  var expanded by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Attendance Session") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Session Title *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("session_title_input"),
        )
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
          OutlinedTextField(
            value = serviceType.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Service Category") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ServiceType.entries.forEach { st ->
              DropdownMenuItem(
                text = { Text(st.label) },
                onClick = {
                  serviceType = st
                  if (st != ServiceType.OTHER) title = st.label
                  expanded = false
                },
              )
            }
          }
        }
        if (serviceType == ServiceType.OTHER) {
          OutlinedTextField(
            value = customType,
            onValueChange = { customType = it },
            label = { Text("Custom Service Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        DatePickerField(
          label = "Service Date",
          selectedMillis = serviceDate,
          datePattern = datePattern,
          onDateSelected = { serviceDate = it },
        )
        OutlinedTextField(
          value = visitorCount,
          onValueChange = { visitorCount = it.filter(Char::isDigit) },
          label = { Text("Initial Visitor Count") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes (Optional)") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isNotBlank()) {
            onSave(
              AttendanceSession(
                title = title.trim(),
                serviceType = serviceType.name,
                customServiceType = customType.trim(),
                serviceDate = serviceDate,
                visitorCount = visitorCount.toIntOrNull() ?: 0,
                notes = notes.trim(),
              )
            )
          }
        },
        modifier = Modifier.testTag("save_session_button"),
      ) {
        Text("Create Session")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
