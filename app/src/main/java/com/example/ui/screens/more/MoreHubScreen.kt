package com.example.ui.screens.more

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FollowTheSigns
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

private data class HubMenuItem(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val tag: String,
  val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreHubScreen(
  onOpenDepartments: () -> Unit,
  onOpenFollowUps: () -> Unit,
  onOpenEvents: () -> Unit,
  onOpenInventory: () -> Unit,
  onOpenReports: () -> Unit,
  onOpenReminders: () -> Unit,
  onOpenSearch: () -> Unit,
  onOpenUsersAndRoles: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val items = listOf(
    HubMenuItem("Departments & Workers", "Manage ministry units, leaders, workers & activities", Icons.Rounded.Workspaces, "hub_departments", onOpenDepartments),
    HubMenuItem("Follow-Up & Visitors", "First-timers, care assignments, overdue follow-ups & pastoral notes", Icons.Rounded.FollowTheSigns, "hub_followups", onOpenFollowUps),
    HubMenuItem("Events & Programmes", "Offline event calendar, programmes & event check-ins", Icons.Rounded.Event, "hub_events", onOpenEvents),
    HubMenuItem("Inventory & Assets", "Instruments, sound gear, equipment & maintenance logs", Icons.Rounded.Inventory2, "hub_inventory", onOpenInventory),
    HubMenuItem("Reports & Analytics", "Generate and export PDF & CSV reports offline", Icons.Rounded.Assessment, "hub_reports", onOpenReports),
    HubMenuItem("Reminders & Notifications", "Local event, birthday & follow-up alerts", Icons.Rounded.Notifications, "hub_reminders", onOpenReminders),
    HubMenuItem("Global Offline Search", "Search across all church records instantly", Icons.Rounded.Search, "hub_search", onOpenSearch),
    HubMenuItem("Users & Role Access", "Local staff accounts and permission controls", Icons.Rounded.AdminPanelSettings, "hub_users", onOpenUsersAndRoles),
    HubMenuItem("Settings & Backup", "Church profile, currency, theme, encrypted backup & restore", Icons.Rounded.Settings, "hub_settings", onOpenSettings),
  )

  Scaffold(
    topBar = {
      TopAppBar(title = { Text("Ministry & Administration") })
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.padding(padding).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(items) { item ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = item.onClick)
            .testTag(item.tag),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(item.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(item.title, style = MaterialTheme.typography.titleMedium)
              Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
              Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
