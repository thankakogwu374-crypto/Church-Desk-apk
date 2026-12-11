package com.example.ui.screens.notifications

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.Formatters
import com.example.data.local.entity.NotificationReminder
import com.example.domain.model.ReminderType
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.OperationsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
  mainViewModel: MainViewModel,
  operationsViewModel: OperationsViewModel,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val reminders by operationsViewModel.reminders.collectAsStateWithLifecycle()
  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"

  var showAddDialog by remember { mutableStateOf(false) }
  var hasNotificationPermission by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    )
  }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotificationPermission = granted
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Reminders & Alerts") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = { operationsViewModel.runReminderScanNow(context) }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Scan Events, Birthdays & Follow-ups")
          }
        },
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddDialog = true },
        modifier = Modifier.testTag("add_reminder_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "Add Task Reminder")
      }
    },
  ) { padding ->
    Column(modifier = Modifier.padding(padding).fillMaxSize()) {
      if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          shape = MaterialTheme.shapes.medium,
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
              "Enable local notification alerts for upcoming church events, birthdays, and follow-ups.",
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
              Text("Allow")
            }
          }
        }
      }

      if (reminders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.Rounded.NotificationsActive,
            title = "No Reminders Yet",
            message = "Offline reminders automatically check upcoming events, birthdays, and overdue follow-ups, or you can add admin tasks.",
            actionLabel = "Scan Now",
            onAction = { operationsViewModel.runReminderScanNow(context) },
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(reminders, key = { it.id }) { rem ->
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = rem.isCompleted,
                  onCheckedChange = { operationsViewModel.toggleReminderCompleted(rem.id, it) },
                )
                Column(modifier = Modifier.weight(1f)) {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                      text = rem.reminderType.replace('_', ' '),
                      containerColor = when (rem.reminderType) {
                        ReminderType.OVERDUE_FOLLOW_UP.name -> CrimsonErrorContainer
                        ReminderType.BIRTHDAY.name -> EmeraldSuccessContainer
                        else -> AmberWarningContainer
                      },
                      contentColor = when (rem.reminderType) {
                        ReminderType.OVERDUE_FOLLOW_UP.name -> CrimsonError
                        ReminderType.BIRTHDAY.name -> EmeraldSuccess
                        else -> AmberWarning
                      },
                    )
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(rem.title, style = MaterialTheme.typography.titleSmall)
                  if (rem.message.isNotBlank()) {
                    Text(rem.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Text(
                    Formatters.formatDateTime(rem.triggerAt, datePattern),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(onClick = { operationsViewModel.deleteReminder(rem.id) }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(System.currentTimeMillis()) }

    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      title = { Text("Add Administrative Reminder") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title *") }, singleLine = true)
          OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Details") }, minLines = 2)
          DatePickerField(label = "Reminder Date", selectedMillis = date, datePattern = datePattern, onDateSelected = { date = it })
        }
      },
      confirmButton = {
        Button(onClick = {
          if (title.isNotBlank()) {
            operationsViewModel.saveReminder(
              NotificationReminder(
                title = title.trim(),
                message = message.trim(),
                reminderType = ReminderType.ADMIN_TASK.name,
                triggerAt = date,
              )
            ) { showAddDialog = false }
          }
        }) { Text("Save") }
      },
      dismissButton = { OutlinedButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
    )
  }
}
