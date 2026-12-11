package com.example.ui.screens.followup

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FollowTheSigns
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneForwarded
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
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
import com.example.data.local.entity.FollowUp
import com.example.data.local.entity.Visitor
import com.example.domain.model.FollowUpStatus
import com.example.domain.model.Gender
import com.example.domain.model.PermissionCode
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PermissionLockedCard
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
fun FollowUpScreen(
  mainViewModel: MainViewModel,
  ministryViewModel: MinistryViewModel,
  onBack: () -> Unit,
) {
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val visitors by ministryViewModel.visitors.collectAsStateWithLifecycle()
  val followUps by ministryViewModel.followUps.collectAsStateWithLifecycle()
  val users by mainViewModel.users.collectAsStateWithLifecycle()

  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"
  val canView = session.hasPermission(PermissionCode.FOLLOWUP_VIEW)
  val canManage = session.hasPermission(PermissionCode.FOLLOWUP_MANAGE)
  val canViewPastoralNotes = session.hasPermission(PermissionCode.PASTORAL_NOTES_VIEW)
  val canEditPastoralNotes = session.hasPermission(PermissionCode.PASTORAL_NOTES_MANAGE)

  var selectedTab by remember { mutableStateOf(0) }
  var showVisitorDialog by remember { mutableStateOf(false) }
  var editingVisitor by remember { mutableStateOf<Visitor?>(null) }
  var deletingVisitor by remember { mutableStateOf<Visitor?>(null) }

  var showFollowUpDialog by remember { mutableStateOf(false) }
  var editingFollowUp by remember { mutableStateOf<FollowUp?>(null) }
  var deletingFollowUp by remember { mutableStateOf<FollowUp?>(null) }

  val todayStart = Formatters.startOfDay(System.currentTimeMillis())

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Follow-Up & Visitors") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
    floatingActionButton = {
      if (canManage) {
        FloatingActionButton(
          onClick = {
            if (selectedTab == 0) {
              editingFollowUp = null
              showFollowUpDialog = true
            } else {
              editingVisitor = null
              showVisitorDialog = true
            }
          },
          modifier = Modifier.testTag("add_followup_visitor_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Add")
        }
      }
    },
  ) { padding ->
    if (!canView) {
      PermissionLockedCard(
        title = "Follow-Up Access Restricted",
        description = "Your role does not have permission to view visitors and follow-up records.",
        modifier = Modifier.padding(padding).padding(16.dp),
      )
      return@Scaffold
    }

    Column(modifier = Modifier.padding(padding).fillMaxSize()) {
      TabRow(selectedTabIndex = selectedTab) {
        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Follow-Ups (${followUps.size})") })
        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Visitors (${visitors.size})") })
      }

      if (selectedTab == 0) {
        if (followUps.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
              icon = Icons.Rounded.FollowTheSigns,
              title = "No Follow-Up Cases",
              message = "Register visitors or create pastoral care follow-ups to track contact attempts and schedules.",
              actionLabel = if (canManage) "Create Follow-Up" else null,
              onAction = if (canManage) {
                {
                  editingFollowUp = null
                  showFollowUpDialog = true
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
            items(followUps, key = { it.id }) { fu ->
              val isOverdue = fu.status != "COMPLETED" && fu.nextFollowUpDate != null && fu.nextFollowUpDate < todayStart
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                  1.dp,
                  if (isOverdue) CrimsonError.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                ),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(fu.subjectName, style = MaterialTheme.typography.titleMedium)
                      Text(
                        "${fu.subjectPhone} • Assigned: ${fu.assignedToName.ifBlank { "Unassigned" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    StatusPill(
                      text = if (isOverdue) "OVERDUE" else fu.status.replace('_', ' '),
                      containerColor = when {
                        isOverdue -> CrimsonErrorContainer
                        fu.status == "COMPLETED" -> EmeraldSuccessContainer
                        else -> AmberWarningContainer
                      },
                      contentColor = when {
                        isOverdue -> CrimsonError
                        fu.status == "COMPLETED" -> EmeraldSuccess
                        else -> AmberWarning
                      },
                    )
                  }
                  Text(
                    "Attempts: ${fu.contactAttempts} • Next: ${fu.nextFollowUpDate?.let { Formatters.formatDate(it, datePattern) } ?: "Not scheduled"}",
                    style = MaterialTheme.typography.labelSmall,
                  )
                  if (fu.outcomeSummary.isNotBlank()) {
                    Text(fu.outcomeSummary, style = MaterialTheme.typography.bodySmall)
                  }
                  if (fu.pastoralNotes.isNotBlank()) {
                    if (canViewPastoralNotes) {
                      Text(
                        "Pastoral Note (Private): ${fu.pastoralNotes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    } else {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, null, modifier = Modifier.height(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                          "Private pastoral note restricted to Pastor/Admin",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                  }
                  if (canManage) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      TextButton(onClick = {
                        ministryViewModel.saveFollowUp(
                          fu.copy(
                            contactAttempts = fu.contactAttempts + 1,
                            followUpDate = System.currentTimeMillis(),
                            status = if (fu.status == "PENDING") FollowUpStatus.CONTACTED.name else fu.status,
                          )
                        )
                      }) {
                        Icon(Icons.Rounded.PhoneForwarded, null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+1 Attempt")
                      }
                      TextButton(onClick = {
                        editingFollowUp = fu
                        showFollowUpDialog = true
                      }) { Text("Update") }
                      TextButton(onClick = { deletingFollowUp = fu }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      } else {
        if (visitors.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
              icon = Icons.Rounded.PersonAdd,
              title = "No Visitors Registered",
              message = "Record first-time guests to welcome them and schedule automatic follow-up care.",
              actionLabel = if (canManage) "Register Visitor" else null,
              onAction = if (canManage) {
                {
                  editingVisitor = null
                  showVisitorDialog = true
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
            items(visitors, key = { it.id }) { v ->
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(v.fullName, style = MaterialTheme.typography.titleMedium)
                      Text("${v.phone} • ${v.serviceAttended}", style = MaterialTheme.typography.bodySmall)
                      Text(
                        "Visited ${Formatters.formatDate(v.visitDate, datePattern)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    StatusPill(
                      text = if (v.convertedMemberId != null) "Member" else v.followUpStatus.replace('_', ' '),
                      containerColor = if (v.convertedMemberId != null) EmeraldSuccessContainer else AmberWarningContainer,
                      contentColor = if (v.convertedMemberId != null) EmeraldSuccess else AmberWarning,
                    )
                  }
                  if (v.prayerRequest.isNotBlank()) {
                    Text("Prayer Request: ${v.prayerRequest}", style = MaterialTheme.typography.bodySmall)
                  }
                  if (canManage) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      if (v.convertedMemberId == null) {
                        OutlinedButton(onClick = {
                          ministryViewModel.convertVisitorToMember(v.id, "First timer", null)
                        }) {
                          Text("Convert to Member")
                        }
                      }
                      IconButton(onClick = {
                        editingVisitor = v
                        showVisitorDialog = true
                      }) { Icon(Icons.Rounded.Edit, "Edit Visitor") }
                      IconButton(onClick = { deletingVisitor = v }) {
                        Icon(Icons.Rounded.Delete, "Delete Visitor", tint = MaterialTheme.colorScheme.error)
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

  if (showVisitorDialog) {
    VisitorFormDialog(
      existing = editingVisitor,
      datePattern = datePattern,
      onDismiss = { showVisitorDialog = false },
      onSave = { visitor ->
        ministryViewModel.saveVisitor(visitor, autoCreateFollowUp = editingVisitor == null) {
          showVisitorDialog = false
        }
      },
    )
  }

  if (showFollowUpDialog) {
    FollowUpFormDialog(
      existing = editingFollowUp,
      staffNames = users.filter { it.isActive }.map { it.fullName },
      canEditPastoralNotes = canEditPastoralNotes,
      datePattern = datePattern,
      onDismiss = { showFollowUpDialog = false },
      onSave = { fu ->
        ministryViewModel.saveFollowUp(fu) { showFollowUpDialog = false }
      },
    )
  }

  deletingVisitor?.let { v ->
    ConfirmActionDialog(
      title = "Delete Visitor",
      message = "Delete visitor record for '${v.fullName}'?",
      confirmLabel = "Delete",
      onConfirm = {
        ministryViewModel.deleteVisitor(v.id)
        deletingVisitor = null
      },
      onDismiss = { deletingVisitor = null },
    )
  }

  deletingFollowUp?.let { f ->
    ConfirmActionDialog(
      title = "Delete Follow-Up",
      message = "Delete follow-up entry for '${f.subjectName}'?",
      confirmLabel = "Delete",
      onConfirm = {
        ministryViewModel.deleteFollowUp(f.id)
        deletingFollowUp = null
      },
      onDismiss = { deletingFollowUp = null },
    )
  }
}

@Composable
private fun VisitorFormDialog(
  existing: Visitor?,
  datePattern: String,
  onDismiss: () -> Unit,
  onSave: (Visitor) -> Unit,
) {
  var name by remember { mutableStateOf(existing?.fullName ?: "") }
  var phone by remember { mutableStateOf(existing?.phone ?: "") }
  var email by remember { mutableStateOf(existing?.email ?: "") }
  var gender by remember { mutableStateOf(existing?.gender ?: Gender.MALE.name) }
  var address by remember { mutableStateOf(existing?.address ?: "") }
  var visitDate by remember { mutableStateOf(existing?.visitDate ?: System.currentTimeMillis()) }
  var service by remember { mutableStateOf(existing?.serviceAttended ?: "Sunday Service") }
  var invitedBy by remember { mutableStateOf(existing?.invitedBy ?: "") }
  var prayerRequest by remember { mutableStateOf(existing?.prayerRequest ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Register Visitor" else "Edit Visitor") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true)
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Phone Number *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
        )
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (Optional)") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Gender.entries.forEach { g ->
            FilterChip(selected = gender == g.name, onClick = { gender = g.name }, label = { Text(g.label) })
          }
        }
        DatePickerField(label = "Visit Date", selectedMillis = visitDate, datePattern = datePattern, onDateSelected = { visitDate = it })
        OutlinedTextField(value = service, onValueChange = { service = it }, label = { Text("Service Attended") }, singleLine = true)
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") })
        OutlinedTextField(value = invitedBy, onValueChange = { invitedBy = it }, label = { Text("Invited By") }, singleLine = true)
        OutlinedTextField(value = prayerRequest, onValueChange = { prayerRequest = it }, label = { Text("Prayer Request") }, minLines = 2)
      }
    },
    confirmButton = {
      Button(onClick = {
        if (name.isNotBlank() && phone.isNotBlank()) {
          onSave(
            (existing ?: Visitor(fullName = "", phone = "")).copy(
              fullName = name.trim(),
              phone = phone.trim(),
              email = email.trim(),
              gender = gender,
              address = address.trim(),
              visitDate = visitDate,
              serviceAttended = service.trim(),
              invitedBy = invitedBy.trim(),
              prayerRequest = prayerRequest.trim(),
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
private fun FollowUpFormDialog(
  existing: FollowUp?,
  staffNames: List<String>,
  canEditPastoralNotes: Boolean,
  datePattern: String,
  onDismiss: () -> Unit,
  onSave: (FollowUp) -> Unit,
) {
  var name by remember { mutableStateOf(existing?.subjectName ?: "") }
  var phone by remember { mutableStateOf(existing?.subjectPhone ?: "") }
  var assignedTo by remember { mutableStateOf(existing?.assignedToName ?: staffNames.firstOrNull() ?: "") }
  var status by remember { mutableStateOf(existing?.status ?: FollowUpStatus.PENDING.name) }
  var nextDate by remember { mutableStateOf(existing?.nextFollowUpDate ?: (System.currentTimeMillis() + 3L * 24 * 60 * 60 * 1000)) }
  var method by remember { mutableStateOf(existing?.contactMethod ?: "Phone Call") }
  var attempts by remember { mutableStateOf((existing?.contactAttempts ?: 1).toString()) }
  var outcome by remember { mutableStateOf(existing?.outcomeSummary ?: "") }
  var pastoralNotes by remember { mutableStateOf(existing?.pastoralNotes ?: "") }
  var statusExpanded by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Create Follow-Up" else "Update Follow-Up") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Person's Name *") }, singleLine = true)
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
        OutlinedTextField(value = assignedTo, onValueChange = { assignedTo = it }, label = { Text("Assigned Personnel") }, singleLine = true)
        ExposedDropdownMenuBox(expanded = statusExpanded, onExpandedChange = { statusExpanded = it }) {
          OutlinedTextField(
            value = FollowUpStatus.entries.firstOrNull { it.name == status }?.label ?: status,
            onValueChange = {},
            readOnly = true,
            label = { Text("Follow-Up Status") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
            FollowUpStatus.entries.forEach { st ->
              DropdownMenuItem(text = { Text(st.label) }, onClick = { status = st.name; statusExpanded = false })
            }
          }
        }
        DatePickerField(label = "Next Follow-Up Date", selectedMillis = nextDate, datePattern = datePattern, onDateSelected = { nextDate = it })
        OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("Contact Method") }, singleLine = true)
        OutlinedTextField(
          value = attempts,
          onValueChange = { attempts = it.filter(Char::isDigit) },
          label = { Text("Contact Attempts") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
        )
        OutlinedTextField(value = outcome, onValueChange = { outcome = it }, label = { Text("Follow-Up Summary") }, minLines = 2)
        if (canEditPastoralNotes) {
          OutlinedTextField(
            value = pastoralNotes,
            onValueChange = { pastoralNotes = it },
            label = { Text("Private Pastoral Notes (Restricted)") },
            minLines = 2,
          )
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        if (name.isNotBlank()) {
          onSave(
            (existing ?: FollowUp(subjectName = "")).copy(
              subjectName = name.trim(),
              subjectPhone = phone.trim(),
              assignedToName = assignedTo.trim(),
              status = status,
              followUpDate = System.currentTimeMillis(),
              nextFollowUpDate = nextDate,
              contactMethod = method.trim(),
              contactAttempts = attempts.toIntOrNull() ?: 1,
              outcomeSummary = outcome.trim(),
              pastoralNotes = if (canEditPastoralNotes) pastoralNotes.trim() else existing?.pastoralNotes.orEmpty(),
            )
          )
        }
      }) { Text("Save") }
    },
    dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
