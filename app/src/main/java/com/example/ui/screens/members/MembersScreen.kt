package com.example.ui.screens.members

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Unarchive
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.Formatters
import com.example.data.local.entity.Department
import com.example.data.local.entity.Member
import com.example.data.local.entity.MembershipCategoryEntity
import com.example.domain.model.Gender
import com.example.domain.model.MemberStatus
import com.example.domain.model.PermissionCode
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PermissionLockedCard
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MinistryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersScreen(
  mainViewModel: MainViewModel,
  ministryViewModel: MinistryViewModel,
  initialOpenAdd: Boolean = false,
) {
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val members by ministryViewModel.allMembers.collectAsStateWithLifecycle()
  val departments by ministryViewModel.departments.collectAsStateWithLifecycle()
  val categories by ministryViewModel.categories.collectAsStateWithLifecycle()

  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"
  val canView = session.hasPermission(PermissionCode.MEMBERS_VIEW)
  val canManage = session.hasPermission(PermissionCode.MEMBERS_MANAGE)
  val deptMap = remember(departments) { departments.associateBy { it.id } }

  var searchQuery by remember { mutableStateOf("") }
  var selectedDeptId by remember { mutableStateOf<Long?>(null) }
  var selectedStatus by remember { mutableStateOf<String?>(null) }
  var selectedGender by remember { mutableStateOf<String?>(null) }
  var selectedCategory by remember { mutableStateOf<String?>(null) }
  var showArchived by remember { mutableStateOf(false) }

  var showAddEditForm by remember { mutableStateOf(initialOpenAdd && canManage) }
  var editingMember by remember { mutableStateOf<Member?>(null) }
  var selectedMemberDetail by remember { mutableStateOf<Member?>(null) }
  var showCategoryManager by remember { mutableStateOf(false) }

  LaunchedEffect(initialOpenAdd) {
    if (initialOpenAdd && canManage) {
      editingMember = null
      showAddEditForm = true
    }
  }

  val filteredMembers = remember(
    members, searchQuery, selectedDeptId, selectedStatus, selectedGender, selectedCategory, showArchived,
  ) {
    val q = searchQuery.trim().lowercase()
    members.filter { m ->
      (showArchived || !m.isArchived) &&
        (selectedDeptId == null || m.departmentId == selectedDeptId) &&
        (selectedStatus == null || m.status == selectedStatus) &&
        (selectedGender == null || m.gender == selectedGender) &&
        (selectedCategory == null || m.category == selectedCategory) &&
        (q.isBlank() || m.fullName.lowercase().contains(q) || m.phoneNumber.lowercase().contains(q) ||
          m.email.lowercase().contains(q) || m.category.lowercase().contains(q))
    }
  }

  if (selectedMemberDetail != null) {
    MemberDetailView(
      memberId = selectedMemberDetail!!.id,
      ministryViewModel = ministryViewModel,
      deptMap = deptMap,
      datePattern = datePattern,
      canManage = canManage,
      onBack = { selectedMemberDetail = null },
      onEdit = { member ->
        editingMember = member
        showAddEditForm = true
      },
    )
  } else {
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text("Members Directory")
              Text(
                text = "${filteredMembers.size} shown • ${members.count { !it.isArchived }} total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          actions = {
            if (canManage) {
              IconButton(onClick = { showCategoryManager = true }) {
                Icon(Icons.Rounded.Category, contentDescription = "Manage Membership Categories")
              }
            }
          },
        )
      },
      floatingActionButton = {
        if (canManage) {
          FloatingActionButton(
            onClick = {
              editingMember = null
              showAddEditForm = true
            },
            modifier = Modifier.testTag("add_member_fab"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Register Member")
          }
        }
      },
    ) { padding ->
      if (!canView) {
        PermissionLockedCard(
          title = "Membership Access Restricted",
          description = "Your current role does not have permission to view the member directory.",
          modifier = Modifier.padding(padding).padding(16.dp),
        )
        return@Scaffold
      }

      Column(modifier = Modifier.padding(padding).fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
          SearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search by name, phone, email, or category",
            testTag = "member_search_input",
          )
          Spacer(modifier = Modifier.height(8.dp))

          // Filter Chips Row
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = showArchived,
              onClick = { showArchived = !showArchived },
              label = { Text(if (showArchived) "Including Archived" else "Active Records") },
            )
            MemberStatus.entries.forEach { st ->
              FilterChip(
                selected = selectedStatus == st.name,
                onClick = { selectedStatus = if (selectedStatus == st.name) null else st.name },
                label = { Text(st.label) },
              )
            }
            Gender.entries.forEach { g ->
              FilterChip(
                selected = selectedGender == g.name,
                onClick = { selectedGender = if (selectedGender == g.name) null else g.name },
                label = { Text(g.label) },
              )
            }
            categories.forEach { cat ->
              FilterChip(
                selected = selectedCategory == cat.name,
                onClick = { selectedCategory = if (selectedCategory == cat.name) null else cat.name },
                label = { Text(cat.name) },
              )
            }
            departments.forEach { dept ->
              FilterChip(
                selected = selectedDeptId == dept.id,
                onClick = { selectedDeptId = if (selectedDeptId == dept.id) null else dept.id },
                label = { Text(dept.name) },
              )
            }
          }
        }

        if (filteredMembers.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
              icon = Icons.Rounded.Groups,
              title = if (members.isEmpty()) "No Members Registered Yet" else "No Matching Members",
              message = if (members.isEmpty()) {
                "Register church members, converts, workers, and leaders to track directory, attendance, and pastoral care."
              } else {
                "Try adjusting your search or filter selections."
              },
              actionLabel = if (members.isEmpty() && canManage) "Register First Member" else null,
              onAction = if (members.isEmpty() && canManage) {
                {
                  editingMember = null
                  showAddEditForm = true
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
            items(filteredMembers, key = { it.id }) { member ->
              val deptName = member.departmentId?.let { deptMap[it]?.name } ?: "No Department"
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { selectedMemberDetail = member }
                  .testTag("member_card_${member.id}"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  AvatarBadge(name = member.fullName, photoPath = member.photoUri, size = 48.dp)
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(member.fullName, style = MaterialTheme.typography.titleMedium)
                    Text(
                      "${member.category} • $deptName",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Rounded.Phone, null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(member.phoneNumber, style = MaterialTheme.typography.labelSmall)
                    }
                  }
                  StatusPill(
                    text = if (member.isArchived) "Archived" else member.status,
                    containerColor = when {
                      member.isArchived -> MaterialTheme.colorScheme.surfaceVariant
                      member.status == "ACTIVE" -> EmeraldSuccessContainer
                      else -> AmberWarningContainer
                    },
                    contentColor = when {
                      member.isArchived -> MaterialTheme.colorScheme.onSurfaceVariant
                      member.status == "ACTIVE" -> EmeraldSuccess
                      else -> AmberWarning
                    },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddEditForm) {
    MemberFormSheet(
      existing = editingMember,
      departments = departments,
      categories = categories,
      datePattern = datePattern,
      onDismiss = { showAddEditForm = false },
      onSave = { member ->
        ministryViewModel.saveMember(member) {
          showAddEditForm = false
        }
      },
    )
  }

  if (showCategoryManager) {
    var newCategory by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showCategoryManager = false },
      title = { Text("Membership Categories") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = newCategory,
              onValueChange = { newCategory = it },
              label = { Text("Custom Category") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            Button(
              onClick = {
                if (newCategory.isNotBlank()) {
                  ministryViewModel.addMembershipCategory(newCategory)
                  newCategory = ""
                }
              },
            ) {
              Text("Add")
            }
          }
          categories.forEach { cat ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(cat.name, style = MaterialTheme.typography.bodyMedium)
              if (!cat.isDefault) {
                IconButton(onClick = { ministryViewModel.deleteCustomCategory(cat.id) }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "Delete category", tint = MaterialTheme.colorScheme.error)
                }
              } else {
                Text("Default", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showCategoryManager = false }) { Text("Done") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberDetailView(
  memberId: Long,
  ministryViewModel: MinistryViewModel,
  deptMap: Map<Long, Department>,
  datePattern: String,
  canManage: Boolean,
  onBack: () -> Unit,
  onEdit: (Member) -> Unit,
) {
  val member by ministryViewModel.observeMember(memberId).collectAsStateWithLifecycle(initialValue = null)
  val history by ministryViewModel.observeMemberHistory(memberId).collectAsStateWithLifecycle(initialValue = emptyList())
  val attendance by ministryViewModel.observeRecordsForMember(memberId).collectAsStateWithLifecycle(initialValue = emptyList())
  var confirmDelete by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(member?.fullName ?: "Member Profile") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          val m = member
          if (m != null && canManage) {
            IconButton(onClick = { onEdit(m) }, modifier = Modifier.testTag("edit_member_button")) {
              Icon(Icons.Rounded.Edit, contentDescription = "Edit Member")
            }
            IconButton(onClick = { ministryViewModel.archiveMember(m.id, !m.isArchived) }) {
              Icon(
                if (m.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                contentDescription = if (m.isArchived) "Restore Member" else "Archive Member",
              )
            }
            IconButton(onClick = { confirmDelete = true }, modifier = Modifier.testTag("delete_member_button")) {
              Icon(Icons.Rounded.Delete, contentDescription = "Delete Member", tint = MaterialTheme.colorScheme.error)
            }
          }
        },
      )
    },
  ) { padding ->
    val m = member
    if (m == null) {
      Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Member record not found.")
      }
      return@Scaffold
    }

    Column(
      modifier = Modifier
        .padding(padding)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
      ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
          AvatarBadge(name = m.fullName, photoPath = m.photoUri, size = 68.dp)
          Spacer(modifier = Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(m.fullName, style = MaterialTheme.typography.headlineSmall)
            Text(
              "${m.category} • ${m.departmentId?.let { deptMap[it]?.name } ?: "Unassigned"}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            StatusPill(
              text = if (m.isArchived) "ARCHIVED" else m.status,
              containerColor = EmeraldSuccessContainer,
              contentColor = EmeraldSuccess,
            )
          }
        }
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Personal & Contact Information", style = MaterialTheme.typography.titleMedium)
          DetailRow("Phone", m.phoneNumber)
          DetailRow("Email", m.email.ifBlank { "-" })
          DetailRow("Gender", m.gender)
          DetailRow("Date of Birth", m.dateOfBirth?.let { Formatters.formatDate(it, datePattern) } ?: "-")
          DetailRow("Address", m.address.ifBlank { "-" })
          DetailRow("Date Joined", Formatters.formatDate(m.dateJoined, datePattern))
          DetailRow("Emergency Contact", m.emergencyContact.ifBlank { "-" })
          DetailRow("Notes", m.notes.ifBlank { "-" })
        }
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          val present = attendance.count { it.status == "PRESENT" }
          Text("Attendance Record", style = MaterialTheme.typography.titleMedium)
          Text(
            "Present in $present of ${attendance.size} recorded sessions",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Membership History", style = MaterialTheme.typography.titleMedium)
          }
          if (history.isEmpty()) {
            Text("No membership history entries yet.", style = MaterialTheme.typography.bodySmall)
          } else {
            history.forEach { item ->
              Column {
                Text(item.changeTitle, style = MaterialTheme.typography.titleSmall)
                Text(item.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                  Formatters.formatDateTime(item.recordedAt, datePattern),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }

  if (confirmDelete && member != null) {
    ConfirmActionDialog(
      title = "Delete Member Record",
      message = "Permanently delete '${member!!.fullName}' and their attendance history? This cannot be undone.",
      confirmLabel = "Delete",
      onConfirm = {
        ministryViewModel.deleteMember(member!!.id) {
          confirmDelete = false
          onBack()
        }
      },
      onDismiss = { confirmDelete = false },
    )
  }
}

@Composable
private fun DetailRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(modifier = Modifier.width(16.dp))
    Text(value, style = MaterialTheme.typography.bodyMedium)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberFormSheet(
  existing: Member?,
  departments: List<Department>,
  categories: List<MembershipCategoryEntity>,
  datePattern: String,
  onDismiss: () -> Unit,
  onSave: (Member) -> Unit,
) {
  val context = LocalContext.current
  var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
  var phone by remember { mutableStateOf(existing?.phoneNumber ?: "") }
  var email by remember { mutableStateOf(existing?.email ?: "") }
  var gender by remember { mutableStateOf(existing?.gender ?: Gender.MALE.name) }
  var dob by remember { mutableStateOf(existing?.dateOfBirth) }
  var address by remember { mutableStateOf(existing?.address ?: "") }
  var dateJoined by remember { mutableStateOf(existing?.dateJoined ?: System.currentTimeMillis()) }
  var category by remember { mutableStateOf(existing?.category ?: categories.firstOrNull()?.name ?: "Regular member") }
  var departmentId by remember { mutableStateOf(existing?.departmentId) }
  var status by remember { mutableStateOf(existing?.status ?: MemberStatus.ACTIVE.name) }
  var emergencyContact by remember { mutableStateOf(existing?.emergencyContact ?: "") }
  var notes by remember { mutableStateOf(existing?.notes ?: "") }
  var photoPath by remember { mutableStateOf(existing?.photoUri) }

  var catExpanded by remember { mutableStateOf(false) }
  var deptExpanded by remember { mutableStateOf(false) }
  var statusExpanded by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      Formatters.copyUriToInternalMedia(context, uri, "member")?.let { savedPath ->
        photoPath = savedPath
      }
    }
  }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (existing == null) "Register New Member" else "Edit Member Profile",
        style = MaterialTheme.typography.headlineSmall,
      )

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        AvatarBadge(name = fullName.ifBlank { "Member" }, photoPath = photoPath, size = 60.dp)
        OutlinedButton(
          onClick = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
        ) {
          Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(if (photoPath == null) "Add Photo (Optional)" else "Change Photo")
        }
      }

      OutlinedTextField(
        value = fullName,
        onValueChange = { fullName = it; validationError = null },
        label = { Text("Full Name *") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("member_name_input"),
      )
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it; validationError = null },
        label = { Text("Phone Number *") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("member_phone_input"),
      )
      OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text("Email Address (Optional)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Gender.entries.forEach { g ->
          FilterChip(
            selected = gender == g.name,
            onClick = { gender = g.name },
            label = { Text(g.label) },
          )
        }
      }

      DatePickerField(
        label = "Date of Birth (Optional)",
        selectedMillis = dob,
        datePattern = datePattern,
        onDateSelected = { dob = it },
      )

      OutlinedTextField(
        value = address,
        onValueChange = { address = it },
        label = { Text("Residential Address (Optional)") },
        modifier = Modifier.fillMaxWidth(),
      )

      DatePickerField(
        label = "Date of Joining",
        selectedMillis = dateJoined,
        datePattern = datePattern,
        onDateSelected = { dateJoined = it },
      )

      ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
        OutlinedTextField(
          value = category,
          onValueChange = {},
          readOnly = true,
          label = { Text("Membership Category") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
          modifier = Modifier.menuAnchor().fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
          categories.forEach { c ->
            DropdownMenuItem(
              text = { Text(c.name) },
              onClick = { category = c.name; catExpanded = false },
            )
          }
        }
      }

      ExposedDropdownMenuBox(expanded = deptExpanded, onExpandedChange = { deptExpanded = it }) {
        OutlinedTextField(
          value = departments.firstOrNull { it.id == departmentId }?.name ?: "None / Unassigned",
          onValueChange = {},
          readOnly = true,
          label = { Text("Department") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
          modifier = Modifier.menuAnchor().fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = deptExpanded, onDismissRequest = { deptExpanded = false }) {
          DropdownMenuItem(
            text = { Text("None / Unassigned") },
            onClick = { departmentId = null; deptExpanded = false },
          )
          departments.forEach { d ->
            DropdownMenuItem(
              text = { Text(d.name) },
              onClick = { departmentId = d.id; deptExpanded = false },
            )
          }
        }
      }

      ExposedDropdownMenuBox(expanded = statusExpanded, onExpandedChange = { statusExpanded = it }) {
        OutlinedTextField(
          value = status,
          onValueChange = {},
          readOnly = true,
          label = { Text("Member Status") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
          modifier = Modifier.menuAnchor().fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
          MemberStatus.entries.forEach { st ->
            DropdownMenuItem(
              text = { Text(st.label) },
              onClick = { status = st.name; statusExpanded = false },
            )
          }
        }
      }

      OutlinedTextField(
        value = emergencyContact,
        onValueChange = { emergencyContact = it },
        label = { Text("Emergency Contact (Optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Notes") },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )

      if (validationError != null) {
        Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }

      Button(
        onClick = {
          if (fullName.isBlank()) {
            validationError = "Please enter the member's full name."
            return@Button
          }
          if (phone.isBlank()) {
            validationError = "Please enter a phone number."
            return@Button
          }
          onSave(
            (existing ?: Member(fullName = "", phoneNumber = "")).copy(
              fullName = fullName.trim(),
              photoUri = photoPath,
              phoneNumber = phone.trim(),
              email = email.trim(),
              gender = gender,
              dateOfBirth = dob,
              address = address.trim(),
              dateJoined = dateJoined,
              category = category,
              departmentId = departmentId,
              status = status,
              emergencyContact = emergencyContact.trim(),
              notes = notes.trim(),
            )
          )
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_member_button"),
      ) {
        Text(if (existing == null) "Save Member" else "Update Member")
      }
      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}
