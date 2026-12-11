package com.example.ui.screens.departments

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.Formatters
import com.example.data.local.entity.Department
import com.example.data.local.entity.DepartmentActivity
import com.example.data.local.entity.Member
import com.example.data.local.entity.WorkerAssignment
import com.example.domain.model.PermissionCode
import com.example.domain.model.WorkerStatus
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.PermissionLockedCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MinistryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartmentsScreen(
  mainViewModel: MainViewModel,
  ministryViewModel: MinistryViewModel,
  initialOpenAddWorker: Boolean = false,
  onBack: (() -> Unit)? = null,
) {
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val departments by ministryViewModel.departments.collectAsStateWithLifecycle()
  val workers by ministryViewModel.workers.collectAsStateWithLifecycle()
  val members by ministryViewModel.allMembers.collectAsStateWithLifecycle()
  val activities by ministryViewModel.departmentActivities.collectAsStateWithLifecycle()

  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"
  val canView = session.hasPermission(PermissionCode.DEPARTMENTS_VIEW)
  val canManage = session.hasPermission(PermissionCode.DEPARTMENTS_MANAGE)

  val memberMap = remember(members) { members.associateBy { it.id } }
  val deptMap = remember(departments) { departments.associateBy { it.id } }

  var selectedTab by remember { mutableStateOf(if (initialOpenAddWorker) 1 else 0) }
  var selectedDepartmentId by remember { mutableStateOf<Long?>(null) }
  var showDeptDialog by remember { mutableStateOf(false) }
  var editingDept by remember { mutableStateOf<Department?>(null) }
  var deletingDept by remember { mutableStateOf<Department?>(null) }

  var showWorkerDialog by remember { mutableStateOf(initialOpenAddWorker && canManage) }
  var editingWorker by remember { mutableStateOf<WorkerAssignment?>(null) }
  var deletingWorker by remember { mutableStateOf<WorkerAssignment?>(null) }
  var viewingWorker by remember { mutableStateOf<WorkerAssignment?>(null) }

  LaunchedEffect(initialOpenAddWorker) {
    if (initialOpenAddWorker && canManage) {
      selectedTab = 1
      editingWorker = null
      showWorkerDialog = true
    }
  }

  val selectedDept = remember(departments, selectedDepartmentId) {
    departments.firstOrNull { it.id == selectedDepartmentId }
  }

  if (selectedDept != null) {
    DepartmentDetailView(
      department = selectedDept,
      workers = workers.filter { it.departmentId == selectedDept.id },
      activities = activities.filter { it.departmentId == selectedDept.id },
      memberMap = memberMap,
      datePattern = datePattern,
      canManage = canManage,
      ministryViewModel = ministryViewModel,
      onBack = { selectedDepartmentId = null },
      onEditDept = {
        editingDept = selectedDept
        showDeptDialog = true
      },
      onAddWorker = {
        editingWorker = WorkerAssignment(memberId = 0L, departmentId = selectedDept.id)
        showWorkerDialog = true
      },
    )
  } else {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text("Departments & Workers") },
          navigationIcon = {
            if (onBack != null) {
              IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
              }
            }
          },
        )
      },
      floatingActionButton = {
        if (canManage) {
          FloatingActionButton(
            onClick = {
              if (selectedTab == 0) {
                editingDept = null
                showDeptDialog = true
              } else {
                editingWorker = null
                showWorkerDialog = true
              }
            },
            modifier = Modifier.testTag("dept_worker_fab"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add")
          }
        }
      },
    ) { padding ->
      if (!canView) {
        PermissionLockedCard(
          title = "Department Access Restricted",
          description = "Your role cannot view church departments and workers.",
          modifier = Modifier.padding(padding).padding(16.dp),
        )
        return@Scaffold
      }

      Column(modifier = Modifier.padding(padding).fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
          Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Departments (${departments.size})") })
          Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Workers (${workers.size})") })
        }

        if (selectedTab == 0) {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(departments, key = { it.id }) { dept ->
              val deptWorkers = workers.count { it.departmentId == dept.id }
              val deptMembers = members.count { !it.isArchived && it.departmentId == dept.id }
              Card(
                modifier = Modifier.fillMaxWidth().clickable { selectedDepartmentId = dept.id },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
              ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(dept.name, style = MaterialTheme.typography.titleMedium)
                    if (dept.description.isNotBlank()) {
                      Text(dept.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                      "Leader: ${dept.leaderName.ifBlank { "Unassigned" }} • $deptWorkers workers • $deptMembers members",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.secondary,
                    )
                  }
                  if (canManage) {
                    IconButton(onClick = {
                      editingDept = dept
                      showDeptDialog = true
                    }) {
                      Icon(Icons.Rounded.Edit, contentDescription = "Edit Department")
                    }
                    if (!dept.isDefault) {
                      IconButton(onClick = { deletingDept = dept }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete Department", tint = MaterialTheme.colorScheme.error)
                      }
                    }
                  }
                }
              }
            }
          }
        } else {
          if (workers.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
              EmptyStateCard(
                icon = Icons.Rounded.Badge,
                title = "No Workers Assigned Yet",
                message = "Assign church members to departments with specific roles and responsibilities.",
                actionLabel = if (canManage) "Add Worker" else null,
                onAction = if (canManage) {
                  {
                    editingWorker = null
                    showWorkerDialog = true
                  }
                } else null,
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(workers, key = { it.id }) { worker ->
                val member = memberMap[worker.memberId]
                val dept = deptMap[worker.departmentId]
                Card(
                  modifier = Modifier.fillMaxWidth().clickable { viewingWorker = worker },
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                ) {
                  Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    AvatarBadge(name = member?.fullName ?: "Worker", photoPath = member?.photoUri)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(member?.fullName ?: "Member #${worker.memberId}", style = MaterialTheme.typography.titleMedium)
                      Text(
                        "${dept?.name ?: "Department"} • ${worker.roleTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        WorkerStatusPill(worker.status)
                        Text("Attended: ${worker.attendanceCount}x", style = MaterialTheme.typography.labelSmall)
                      }
                    }
                    if (canManage) {
                      IconButton(onClick = { ministryViewModel.markWorkerAttendance(worker.id) }) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Log Worker Attendance", tint = EmeraldSuccess)
                      }
                      IconButton(onClick = {
                        editingWorker = worker
                        showWorkerDialog = true
                      }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Worker")
                      }
                      IconButton(onClick = { deletingWorker = worker }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove Worker", tint = MaterialTheme.colorScheme.error)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showDeptDialog) {
    DepartmentFormDialog(
      existing = editingDept,
      members = members.filter { !it.isArchived },
      onDismiss = { showDeptDialog = false },
      onSave = { dept ->
        ministryViewModel.saveDepartment(dept) { showDeptDialog = false }
      },
    )
  }

  if (showWorkerDialog) {
    WorkerFormDialog(
      existing = editingWorker,
      members = members.filter { !it.isArchived },
      departments = departments,
      onDismiss = { showWorkerDialog = false },
      onSave = { worker ->
        ministryViewModel.saveWorker(worker) { showWorkerDialog = false }
      },
    )
  }

  viewingWorker?.let { w ->
    val m = memberMap[w.memberId]
    val d = deptMap[w.departmentId]
    AlertDialog(
      onDismissRequest = { viewingWorker = null },
      title = { Text(m?.fullName ?: "Worker Profile") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Department: ${d?.name ?: "-"}")
          Text("Role Title: ${w.roleTitle}")
          Text("Status: ${w.status}")
          Text("Responsibilities: ${w.responsibilities.ifBlank { "Not specified" }}")
          Text("Service Attendance Count: ${w.attendanceCount}")
          Text("Last Attended: ${w.lastAttendedAt?.let { Formatters.formatDate(it, datePattern) } ?: "Never"}")
          if (w.notes.isNotBlank()) Text("Notes: ${w.notes}")
        }
      },
      confirmButton = {
        TextButton(onClick = { viewingWorker = null }) { Text("Close") }
      },
    )
  }

  deletingDept?.let { d ->
    ConfirmActionDialog(
      title = "Delete Department",
      message = "Delete custom department '${d.name}'?",
      confirmLabel = "Delete",
      onConfirm = {
        ministryViewModel.deleteDepartment(d.id)
        deletingDept = null
      },
      onDismiss = { deletingDept = null },
    )
  }

  deletingWorker?.let { w ->
    ConfirmActionDialog(
      title = "Remove Worker",
      message = "Remove this worker assignment from ${deptMap[w.departmentId]?.name ?: "department"}?",
      confirmLabel = "Remove",
      onConfirm = {
        ministryViewModel.deleteWorker(w.id)
        deletingWorker = null
      },
      onDismiss = { deletingWorker = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DepartmentDetailView(
  department: Department,
  workers: List<WorkerAssignment>,
  activities: List<DepartmentActivity>,
  memberMap: Map<Long, Member>,
  datePattern: String,
  canManage: Boolean,
  ministryViewModel: MinistryViewModel,
  onBack: () -> Unit,
  onEditDept: () -> Unit,
  onAddWorker: () -> Unit,
) {
  var showActivityDialog by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(department.name) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (canManage) {
            IconButton(onClick = onEditDept) { Icon(Icons.Rounded.Edit, contentDescription = "Edit Department") }
          }
        },
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.padding(padding).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          KpiCard(
            title = "Active Workers",
            value = workers.count { it.status == "ACTIVE" }.toString(),
            subtitle = "${workers.size} total assigned",
            icon = Icons.Rounded.Badge,
            modifier = Modifier.weight(1f),
          )
          KpiCard(
            title = "Activities",
            value = activities.size.toString(),
            subtitle = "Logged programmes",
            icon = Icons.Rounded.Workspaces,
            accentColor = GoldAccent,
            modifier = Modifier.weight(1f),
          )
        }
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Department Report Summary", style = MaterialTheme.typography.titleMedium)
            Text("Leader: ${department.leaderName.ifBlank { "Unassigned" }}")
            Text("Meeting Schedule: ${department.meetingSchedule.ifBlank { "Not set" }}")
            Text("Description: ${department.description.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
          }
        }
      }

      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Assigned Workers (${workers.size})", style = MaterialTheme.typography.titleMedium)
          if (canManage) {
            TextButton(onClick = onAddWorker) { Text("+ Assign Worker") }
          }
        }
      }

      items(workers, key = { it.id }) { w ->
        val m = memberMap[w.memberId]
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(m?.fullName ?: "Member #${w.memberId}", style = MaterialTheme.typography.titleSmall)
              Text("${w.roleTitle} • ${w.responsibilities.ifBlank { "General duty" }}", style = MaterialTheme.typography.bodySmall)
            }
            WorkerStatusPill(w.status)
          }
        }
      }

      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Department Activities (${activities.size})", style = MaterialTheme.typography.titleMedium)
          if (canManage) {
            TextButton(onClick = { showActivityDialog = true }) { Text("+ Add Activity") }
          }
        }
      }

      items(activities, key = { it.id }) { act ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(act.title, style = MaterialTheme.typography.titleSmall)
              Text("${Formatters.formatDate(act.activityDate, datePattern)} • ${act.status}", style = MaterialTheme.typography.bodySmall)
              if (act.description.isNotBlank()) Text(act.description, style = MaterialTheme.typography.labelSmall)
            }
            if (canManage) {
              IconButton(onClick = { ministryViewModel.deleteDepartmentActivity(act.id) }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete activity", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }

  if (showActivityDialog) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(System.currentTimeMillis()) }
    AlertDialog(
      onDismissRequest = { showActivityDialog = false },
      title = { Text("Add Department Activity") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Activity Title *") }, singleLine = true)
          DatePickerField(label = "Activity Date", selectedMillis = date, datePattern = datePattern, onDateSelected = { date = it })
          OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Details") }, minLines = 2)
        }
      },
      confirmButton = {
        Button(onClick = {
          if (title.isNotBlank()) {
            ministryViewModel.saveDepartmentActivity(
              DepartmentActivity(departmentId = department.id, title = title.trim(), description = desc.trim(), activityDate = date)
            ) { showActivityDialog = false }
          }
        }) { Text("Save") }
      },
      dismissButton = { OutlinedButton(onClick = { showActivityDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun WorkerStatusPill(status: String) {
  when (status) {
    WorkerStatus.ACTIVE.name -> StatusPill("Active", EmeraldSuccessContainer, EmeraldSuccess)
    WorkerStatus.ON_LEAVE.name -> StatusPill("On Leave", AmberWarningContainer, AmberWarning)
    else -> StatusPill("Inactive", CrimsonErrorContainer, CrimsonError)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DepartmentFormDialog(
  existing: Department?,
  members: List<Member>,
  onDismiss: () -> Unit,
  onSave: (Department) -> Unit,
) {
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var description by remember { mutableStateOf(existing?.description ?: "") }
  var schedule by remember { mutableStateOf(existing?.meetingSchedule ?: "") }
  var leaderId by remember { mutableStateOf(existing?.leaderMemberId) }
  var leaderName by remember { mutableStateOf(existing?.leaderName ?: "") }
  var leaderExpanded by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Create Department" else "Edit Department") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Department Name *") }, singleLine = true)
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2)
        ExposedDropdownMenuBox(expanded = leaderExpanded, onExpandedChange = { leaderExpanded = it }) {
          OutlinedTextField(
            value = leaderName.ifBlank { "Select Leader (Optional)" },
            onValueChange = {},
            readOnly = true,
            label = { Text("Department Leader") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = leaderExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = leaderExpanded, onDismissRequest = { leaderExpanded = false }) {
            DropdownMenuItem(text = { Text("Unassigned") }, onClick = { leaderId = null; leaderName = ""; leaderExpanded = false })
            members.forEach { m ->
              DropdownMenuItem(
                text = { Text(m.fullName) },
                onClick = { leaderId = m.id; leaderName = m.fullName; leaderExpanded = false },
              )
            }
          }
        }
        OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Meeting Schedule") }, singleLine = true)
      }
    },
    confirmButton = {
      Button(onClick = {
        if (name.isNotBlank()) {
          onSave(
            (existing ?: Department(name = "")).copy(
              name = name.trim(),
              description = description.trim(),
              leaderMemberId = leaderId,
              leaderName = leaderName.trim(),
              meetingSchedule = schedule.trim(),
            )
          )
        }
      }) { Text("Save") }
    },
    dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkerFormDialog(
  existing: WorkerAssignment?,
  members: List<Member>,
  departments: List<Department>,
  onDismiss: () -> Unit,
  onSave: (WorkerAssignment) -> Unit,
) {
  var selectedMemberId by remember { mutableStateOf(existing?.memberId?.takeIf { it > 0L } ?: members.firstOrNull()?.id ?: 0L) }
  var selectedDeptId by remember { mutableStateOf(existing?.departmentId?.takeIf { it > 0L } ?: departments.firstOrNull()?.id ?: 0L) }
  var roleTitle by remember { mutableStateOf(existing?.roleTitle ?: "Worker") }
  var responsibilities by remember { mutableStateOf(existing?.responsibilities ?: "") }
  var status by remember { mutableStateOf(existing?.status ?: WorkerStatus.ACTIVE.name) }
  var notes by remember { mutableStateOf(existing?.notes ?: "") }
  var memberExpanded by remember { mutableStateOf(false) }
  var deptExpanded by remember { mutableStateOf(false) }
  var statusExpanded by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null || existing.id == 0L) "Assign Worker" else "Edit Worker") },
    text = {
      if (members.isEmpty()) {
        Text("Please register at least one church member first before assigning them as a worker.")
      } else {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          ExposedDropdownMenuBox(expanded = memberExpanded, onExpandedChange = { memberExpanded = it }) {
            OutlinedTextField(
              value = members.firstOrNull { it.id == selectedMemberId }?.fullName ?: "Select Member",
              onValueChange = {},
              readOnly = true,
              label = { Text("Member *") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberExpanded) },
              modifier = Modifier.menuAnchor().fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = memberExpanded, onDismissRequest = { memberExpanded = false }) {
              members.forEach { m ->
                DropdownMenuItem(text = { Text(m.fullName) }, onClick = { selectedMemberId = m.id; memberExpanded = false })
              }
            }
          }
          ExposedDropdownMenuBox(expanded = deptExpanded, onExpandedChange = { deptExpanded = it }) {
            OutlinedTextField(
              value = departments.firstOrNull { it.id == selectedDeptId }?.name ?: "Select Department",
              onValueChange = {},
              readOnly = true,
              label = { Text("Department *") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
              modifier = Modifier.menuAnchor().fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = deptExpanded, onDismissRequest = { deptExpanded = false }) {
              departments.forEach { d ->
                DropdownMenuItem(text = { Text(d.name) }, onClick = { selectedDeptId = d.id; deptExpanded = false })
              }
            }
          }
          OutlinedTextField(value = roleTitle, onValueChange = { roleTitle = it }, label = { Text("Role Title") }, singleLine = true)
          OutlinedTextField(value = responsibilities, onValueChange = { responsibilities = it }, label = { Text("Responsibilities") }, minLines = 2)
          ExposedDropdownMenuBox(expanded = statusExpanded, onExpandedChange = { statusExpanded = it }) {
            OutlinedTextField(
              value = WorkerStatus.entries.firstOrNull { it.name == status }?.label ?: status,
              onValueChange = {},
              readOnly = true,
              label = { Text("Worker Status") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
              modifier = Modifier.menuAnchor().fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
              WorkerStatus.entries.forEach { st ->
                DropdownMenuItem(text = { Text(st.label) }, onClick = { status = st.name; statusExpanded = false })
              }
            }
          }
          OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
        }
      }
    },
    confirmButton = {
      if (members.isNotEmpty() && selectedMemberId > 0L && selectedDeptId > 0L) {
        Button(onClick = {
          onSave(
            (existing ?: WorkerAssignment(memberId = selectedMemberId, departmentId = selectedDeptId)).copy(
              memberId = selectedMemberId,
              departmentId = selectedDeptId,
              roleTitle = roleTitle.trim().ifBlank { "Worker" },
              responsibilities = responsibilities.trim(),
              status = status,
              notes = notes.trim(),
            )
          )
        }) { Text("Save") }
      }
    },
    dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
