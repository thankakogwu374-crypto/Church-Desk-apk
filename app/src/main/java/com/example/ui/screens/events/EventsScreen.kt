package com.example.ui.screens.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.HowToReg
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.Formatters
import com.example.data.local.entity.Department
import com.example.data.local.entity.Event
import com.example.domain.model.EventCategory
import com.example.domain.model.EventStatus
import com.example.domain.model.PermissionCode
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PermissionLockedCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MinistryViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
  mainViewModel: MainViewModel,
  ministryViewModel: MinistryViewModel,
  initialOpenAdd: Boolean = false,
  onBack: () -> Unit,
) {
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val events by ministryViewModel.events.collectAsStateWithLifecycle()
  val departments by ministryViewModel.departments.collectAsStateWithLifecycle()
  val allCheckIns by ministryViewModel.allEventAttendance.collectAsStateWithLifecycle()

  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"
  val deptMap = remember(departments) { departments.associateBy { it.id } }
  val canView = session.hasPermission(PermissionCode.EVENTS_VIEW)
  val canManage = session.hasPermission(PermissionCode.EVENTS_MANAGE)

  var selectedTab by remember { mutableStateOf(0) }
  var showEventDialog by remember { mutableStateOf(initialOpenAdd && canManage) }
  var editingEvent by remember { mutableStateOf<Event?>(null) }
  var deletingEvent by remember { mutableStateOf<Event?>(null) }
  var attendanceEventId by remember { mutableStateOf<Long?>(null) }

  LaunchedEffect(initialOpenAdd) {
    if (initialOpenAdd && canManage) {
      editingEvent = null
      showEventDialog = true
    }
  }

  val attendanceEvent = remember(events, attendanceEventId) {
    events.firstOrNull { it.id == attendanceEventId }
  }

  if (attendanceEvent != null) {
    EventAttendanceView(
      event = attendanceEvent,
      ministryViewModel = ministryViewModel,
      canManage = canManage,
      onBack = { attendanceEventId = null },
    )
  } else {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text("Events & Programmes") },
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
              editingEvent = null
              showEventDialog = true
            },
            modifier = Modifier.testTag("add_event_fab"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create Event")
          }
        }
      },
    ) { padding ->
      if (!canView) {
        PermissionLockedCard(
          title = "Events Access Restricted",
          description = "Your role cannot view church events and programmes.",
          modifier = Modifier.padding(padding).padding(16.dp),
        )
        return@Scaffold
      }

      Column(modifier = Modifier.padding(padding).fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
          Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("List (${events.size})") })
          Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Calendar") })
        }

        if (selectedTab == 0) {
          if (events.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
              EmptyStateCard(
                icon = Icons.Rounded.Event,
                title = "No Events Scheduled",
                message = "Plan conferences, crusades, trainings, and fellowship programmes offline.",
                actionLabel = if (canManage) "Create Event" else null,
                onAction = if (canManage) {
                  {
                    editingEvent = null
                    showEventDialog = true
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
              items(events, key = { it.id }) { ev ->
                val checkInCount = allCheckIns.count { it.eventId == ev.id }
                Card(
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                ) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(ev.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                          "${Formatters.formatDateTime(ev.startDateTime, datePattern)} • ${ev.venue}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                          "${ev.category.replace('_', ' ')} • ${ev.departmentId?.let { deptMap[it]?.name } ?: "All Church"}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.secondary,
                        )
                      }
                      StatusPill(
                        text = ev.status,
                        containerColor = if (ev.status == "COMPLETED") EmeraldSuccessContainer else AmberWarningContainer,
                        contentColor = if (ev.status == "COMPLETED") EmeraldSuccess else AmberWarning,
                      )
                    }
                    if (ev.description.isNotBlank()) {
                      Text(ev.description, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      TextButton(onClick = { attendanceEventId = ev.id }) {
                        Icon(Icons.Rounded.HowToReg, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check-Ins ($checkInCount)")
                      }
                      if (canManage) {
                        Row {
                          IconButton(onClick = {
                            editingEvent = ev
                            showEventDialog = true
                          }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit Event") }
                          IconButton(onClick = { deletingEvent = ev }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Event", tint = MaterialTheme.colorScheme.error)
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        } else {
          OfflineEventCalendarView(
            events = events,
            datePattern = datePattern,
            onOpenAttendance = { attendanceEventId = it.id },
          )
        }
      }
    }
  }

  if (showEventDialog) {
    EventFormDialog(
      existing = editingEvent,
      departments = departments,
      datePattern = datePattern,
      onDismiss = { showEventDialog = false },
      onSave = { ev ->
        ministryViewModel.saveEvent(ev) { showEventDialog = false }
      },
    )
  }

  deletingEvent?.let { ev ->
    ConfirmActionDialog(
      title = "Delete Event",
      message = "Delete '${ev.title}' and its event attendance records?",
      confirmLabel = "Delete",
      onConfirm = {
        ministryViewModel.deleteEvent(ev.id)
        deletingEvent = null
      },
      onDismiss = { deletingEvent = null },
    )
  }
}

@Composable
private fun OfflineEventCalendarView(
  events: List<Event>,
  datePattern: String,
  onOpenAttendance: (Event) -> Unit,
) {
  var monthOffset by remember { mutableStateOf(0) }
  var selectedDay by remember { mutableStateOf<Int?>(null) }

  val cal = remember(monthOffset) {
    Calendar.getInstance().apply {
      set(Calendar.DAY_OF_MONTH, 1)
      add(Calendar.MONTH, monthOffset)
    }
  }
  val monthTitle = remember(cal.timeInMillis) {
    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
  }
  val year = cal.get(Calendar.YEAR)
  val month = cal.get(Calendar.MONTH)
  val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  val firstDayOffset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceAtLeast(0)

  val eventsByDay = remember(events, year, month) {
    events.groupBy { ev ->
      val c = Calendar.getInstance().apply { timeInMillis = ev.startDateTime }
      if (c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month) c.get(Calendar.DAY_OF_MONTH) else -1
    }.filterKeys { it > 0 }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = { monthOffset--; selectedDay = null }) {
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous Month")
      }
      Text(monthTitle, style = MaterialTheme.typography.titleLarge)
      IconButton(onClick = { monthOffset++; selectedDay = null }) {
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next Month")
      }
    }

    Row(modifier = Modifier.fillMaxWidth()) {
      listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
        Text(
          text = d,
          modifier = Modifier.weight(1f),
          textAlign = TextAlign.Center,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    val totalCells = firstDayOffset + daysInMonth
    val rows = (totalCells + 6) / 7
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      for (r in 0 until rows) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          for (c in 0..6) {
            val cellIndex = r * 7 + c
            val day = cellIndex - firstDayOffset + 1
            if (day in 1..daysInMonth) {
              val hasEvents = eventsByDay.containsKey(day)
              val isSelected = selectedDay == day
              Box(
                modifier = Modifier
                  .weight(1f)
                  .aspectRatio(1f)
                  .clip(CircleShape)
                  .background(
                    when {
                      isSelected -> MaterialTheme.colorScheme.primary
                      hasEvents -> GoldAccent.copy(alpha = 0.22f)
                      else -> MaterialTheme.colorScheme.surface
                    }
                  )
                  .clickable { selectedDay = if (isSelected) null else day },
                contentAlignment = Alignment.Center,
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = day.toString(),
                    style = MaterialTheme.typography.bodySmall.copy(
                      fontWeight = if (hasEvents || isSelected) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  )
                  if (hasEvents) {
                    Box(
                      modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) GoldAccent else MaterialTheme.colorScheme.primary),
                    )
                  }
                }
              }
            } else {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }

    val shownEvents = if (selectedDay != null) {
      eventsByDay[selectedDay].orEmpty()
    } else {
      eventsByDay.values.flatten().sortedBy { it.startDateTime }
    }

    Text(
      text = if (selectedDay != null) "Events on Day $selectedDay" else "Events in $monthTitle",
      style = MaterialTheme.typography.titleMedium,
    )
    if (shownEvents.isEmpty()) {
      Text("No events scheduled for this selection.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
      shownEvents.forEach { ev ->
        Card(
          modifier = Modifier.fillMaxWidth().clickable { onOpenAttendance(ev) },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(ev.title, style = MaterialTheme.typography.titleSmall)
            Text("${Formatters.formatDateTime(ev.startDateTime, datePattern)} • ${ev.venue}", style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventAttendanceView(
  event: Event,
  ministryViewModel: MinistryViewModel,
  canManage: Boolean,
  onBack: () -> Unit,
) {
  val members by ministryViewModel.allMembers.collectAsStateWithLifecycle()
  val checkIns by ministryViewModel.observeAttendanceForEvent(event.id).collectAsStateWithLifecycle(initialValue = emptyList())
  var guestName by remember { mutableStateOf("") }
  var guestPhone by remember { mutableStateOf("") }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(event.title)
            Text("Event Attendance (${checkIns.size})", style = MaterialTheme.typography.labelSmall)
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
        },
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.padding(padding).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (canManage) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Check In Visitor / Guest", style = MaterialTheme.typography.titleSmall)
              OutlinedTextField(value = guestName, onValueChange = { guestName = it }, label = { Text("Guest Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
              OutlinedTextField(value = guestPhone, onValueChange = { guestPhone = it }, label = { Text("Phone (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
              Button(
                onClick = {
                  if (guestName.isNotBlank()) {
                    ministryViewModel.checkInEventAttendee(event.id, null, guestName, guestPhone, isVisitor = true)
                    guestName = ""
                    guestPhone = ""
                  }
                },
                modifier = Modifier.fillMaxWidth(),
              ) { Text("Check In Guest") }
            }
          }
        }

        item {
          Text("Quick Check-In Registered Members", style = MaterialTheme.typography.titleSmall)
        }
        val checkedMemberIds = checkIns.mapNotNull { it.memberId }.toSet()
        items(members.filter { !it.isArchived && it.id !in checkedMemberIds }.take(10), key = { "m_${it.id}" }) { m ->
          Card(
            modifier = Modifier.fillMaxWidth().clickable {
              ministryViewModel.checkInEventAttendee(event.id, m.id, m.fullName, m.phoneNumber, isVisitor = false)
            },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          ) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(m.fullName, style = MaterialTheme.typography.bodyMedium)
              Text("+ Check In", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      item {
        Text("Checked-In Attendees (${checkIns.size})", style = MaterialTheme.typography.titleMedium)
      }
      items(checkIns, key = { it.id }) { ci ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(ci.attendeeName, style = MaterialTheme.typography.titleSmall)
              Text(if (ci.isVisitor) "Visitor • ${ci.phone}" else "Member • ${ci.phone}", style = MaterialTheme.typography.labelSmall)
            }
            if (canManage) {
              IconButton(onClick = { ministryViewModel.removeEventCheckIn(ci.id) }) {
                Icon(Icons.Rounded.Delete, "Remove", tint = MaterialTheme.colorScheme.error)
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
private fun EventFormDialog(
  existing: Event?,
  departments: List<Department>,
  datePattern: String,
  onDismiss: () -> Unit,
  onSave: (Event) -> Unit,
) {
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var description by remember { mutableStateOf(existing?.description ?: "") }
  var startDate by remember { mutableStateOf(existing?.startDateTime ?: System.currentTimeMillis()) }
  var timeHour by remember { mutableStateOf("09:00") }
  var venue by remember { mutableStateOf(existing?.venue ?: "Main Sanctuary") }
  var category by remember { mutableStateOf(existing?.category ?: EventCategory.WORSHIP.name) }
  var departmentId by remember { mutableStateOf(existing?.departmentId) }
  var status by remember { mutableStateOf(existing?.status ?: EventStatus.UPCOMING.name) }
  var expected by remember { mutableStateOf((existing?.expectedAttendance ?: 100).toString()) }

  var catExpanded by remember { mutableStateOf(false) }
  var deptExpanded by remember { mutableStateOf(false) }
  var statusExpanded by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Create Event" else "Edit Event") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title *") }, singleLine = true, modifier = Modifier.testTag("event_title_input"))
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2)
        DatePickerField(label = "Event Date", selectedMillis = startDate, datePattern = datePattern, onDateSelected = { startDate = it })
        OutlinedTextField(value = timeHour, onValueChange = { timeHour = it }, label = { Text("Time (HH:mm, 24h)") }, singleLine = true)
        OutlinedTextField(value = venue, onValueChange = { venue = it }, label = { Text("Venue") }, singleLine = true)
        ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
          OutlinedTextField(
            value = EventCategory.entries.firstOrNull { it.name == category }?.label ?: category,
            onValueChange = {},
            readOnly = true,
            label = { Text("Category") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
            EventCategory.entries.forEach { c ->
              DropdownMenuItem(text = { Text(c.label) }, onClick = { category = c.name; catExpanded = false })
            }
          }
        }
        ExposedDropdownMenuBox(expanded = deptExpanded, onExpandedChange = { deptExpanded = it }) {
          OutlinedTextField(
            value = departments.firstOrNull { it.id == departmentId }?.name ?: "All Church",
            onValueChange = {},
            readOnly = true,
            label = { Text("Responsible Department") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = deptExpanded, onDismissRequest = { deptExpanded = false }) {
            DropdownMenuItem(text = { Text("All Church") }, onClick = { departmentId = null; deptExpanded = false })
            departments.forEach { d ->
              DropdownMenuItem(text = { Text(d.name) }, onClick = { departmentId = d.id; deptExpanded = false })
            }
          }
        }
        ExposedDropdownMenuBox(expanded = statusExpanded, onExpandedChange = { statusExpanded = it }) {
          OutlinedTextField(
            value = EventStatus.entries.firstOrNull { it.name == status }?.label ?: status,
            onValueChange = {},
            readOnly = true,
            label = { Text("Status") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
            EventStatus.entries.forEach { s ->
              DropdownMenuItem(text = { Text(s.label) }, onClick = { status = s.name; statusExpanded = false })
            }
          }
        }
        OutlinedTextField(
          value = expected,
          onValueChange = { expected = it.filter(Char::isDigit) },
          label = { Text("Expected Attendance") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isNotBlank()) {
            val parts = timeHour.split(":")
            val hh = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
            val mm = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            val combinedMillis = Calendar.getInstance().apply {
              timeInMillis = startDate
              set(Calendar.HOUR_OF_DAY, hh)
              set(Calendar.MINUTE, mm)
              set(Calendar.SECOND, 0)
            }.timeInMillis

            onSave(
              (existing ?: Event(title = "", startDateTime = combinedMillis)).copy(
                title = title.trim(),
                description = description.trim(),
                startDateTime = combinedMillis,
                venue = venue.trim().ifBlank { "Main Sanctuary" },
                category = category,
                departmentId = departmentId,
                status = status,
                expectedAttendance = expected.toIntOrNull() ?: 0,
              )
            )
          }
        },
        modifier = Modifier.testTag("save_event_button"),
      ) { Text("Save") }
    },
    dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
