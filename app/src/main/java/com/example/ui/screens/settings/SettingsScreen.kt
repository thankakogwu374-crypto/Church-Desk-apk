package com.example.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.core.util.Formatters
import com.example.data.local.entity.ChurchProfile
import com.example.domain.model.PermissionCode
import com.example.domain.model.SupportedCurrencies
import com.example.domain.model.SupportedDateFormats
import com.example.domain.model.ThemeMode
import com.example.ui.components.PermissionLockedCard
import com.example.ui.viewmodel.MainViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  mainViewModel: MainViewModel,
  onOpenUsersAndRoles: () -> Unit,
  onOpenReports: () -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
  val autoLockMinutes by mainViewModel.autoLockMinutes.collectAsStateWithLifecycle()
  val remindersEnabled by mainViewModel.remindersEnabled.collectAsStateWithLifecycle()
  val lastBackupAt by mainViewModel.lastBackupAt.collectAsStateWithLifecycle()
  val localBackups by mainViewModel.localBackups.collectAsStateWithLifecycle()
  val backupValidation by mainViewModel.backupValidation.collectAsStateWithLifecycle()

  val canEditSettings = session.hasPermission(PermissionCode.ADMIN_SETTINGS)
  val canBackup = session.hasPermission(PermissionCode.ADMIN_BACKUP)
  val canManageUsers = session.hasPermission(PermissionCode.ADMIN_USERS)

  var churchName by remember(profile?.churchName) { mutableStateOf(profile?.churchName ?: "") }
  var pastorName by remember(profile?.pastorName) { mutableStateOf(profile?.pastorName ?: "") }
  var phone by remember(profile?.phone) { mutableStateOf(profile?.phone ?: "") }
  var email by remember(profile?.email) { mutableStateOf(profile?.email ?: "") }
  var address by remember(profile?.address) { mutableStateOf(profile?.address ?: "") }
  var logoPath by remember(profile?.logoUri) { mutableStateOf(profile?.logoUri) }
  var selectedCurrency by remember(profile?.currencyCode) {
    mutableStateOf(SupportedCurrencies.all.firstOrNull { it.code == profile?.currencyCode } ?: SupportedCurrencies.all.first())
  }
  var selectedDateFormat by remember(profile?.dateFormat) {
    mutableStateOf(profile?.dateFormat ?: "dd MMM yyyy")
  }

  var currencyExpanded by remember { mutableStateOf(false) }
  var dateFmtExpanded by remember { mutableStateOf(false) }

  // Backup/Restore states
  var showCreateBackupDialog by remember { mutableStateOf(false) }
  var backupPassword by remember { mutableStateOf("") }
  var useBackupEncryption by remember { mutableStateOf(false) }
  var saveToExternalSaf by remember { mutableStateOf(true) }

  var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
  var pendingRestoreFile by remember { mutableStateOf<File?>(null) }
  var restorePassword by remember { mutableStateOf("") }

  val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    uri?.let {
      Formatters.copyUriToInternalMedia(context, it, "church_logo")?.let { path ->
        logoPath = path
      }
    }
  }

  val createBackupLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/octet-stream"),
  ) { uri ->
    uri?.let {
      mainViewModel.createBackupToUri(it, if (useBackupEncryption) backupPassword else null)
      backupPassword = ""
    }
  }

  val openRestoreLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument(),
  ) { uri ->
    uri?.let {
      pendingRestoreFile = null
      pendingRestoreUri = it
      restorePassword = ""
      mainViewModel.validateBackupUri(it)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Settings & Backup") },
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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Church Profile
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Church Profile", style = MaterialTheme.typography.titleLarge)
            if (!canEditSettings) {
              PermissionLockedCard(
                title = "Profile Editing Restricted",
                description = "Only Administrators can modify church profile and currency settings.",
              )
            } else {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val logoFile = remember(logoPath) { logoPath?.let { File(it) }?.takeIf { it.exists() } }
                if (logoFile != null) {
                  Image(
                    painter = rememberAsyncImagePainter(logoFile),
                    contentDescription = "Church logo",
                    modifier = Modifier.size(56.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop,
                  )
                } else {
                  Image(
                    painter = painterResource(R.drawable.img_church_emblem),
                    contentDescription = "Default church emblem",
                    modifier = Modifier.size(56.dp).clip(CircleShape),
                  )
                }
                OutlinedButton(onClick = {
                  logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                  Icon(Icons.Rounded.CameraAlt, null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Change Church Logo")
                }
              }

              OutlinedTextField(value = churchName, onValueChange = { churchName = it }, label = { Text("Church Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
              OutlinedTextField(value = pastorName, onValueChange = { pastorName = it }, label = { Text("Pastor's Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
              OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Church Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
              OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Church Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
              OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Church Address") }, modifier = Modifier.fillMaxWidth())

              ExposedDropdownMenuBox(expanded = currencyExpanded, onExpandedChange = { currencyExpanded = it }) {
                OutlinedTextField(
                  value = selectedCurrency.name,
                  onValueChange = {},
                  readOnly = true,
                  label = { Text("Default Currency") },
                  trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded) },
                  modifier = Modifier.menuAnchor().fillMaxWidth(),
                )
                ExposedDropdownMenu(expanded = currencyExpanded, onDismissRequest = { currencyExpanded = false }) {
                  SupportedCurrencies.all.forEach { c ->
                    DropdownMenuItem(text = { Text(c.name) }, onClick = { selectedCurrency = c; currencyExpanded = false })
                  }
                }
              }

              ExposedDropdownMenuBox(expanded = dateFmtExpanded, onExpandedChange = { dateFmtExpanded = it }) {
                OutlinedTextField(
                  value = SupportedDateFormats.all.firstOrNull { it.first == selectedDateFormat }?.second ?: selectedDateFormat,
                  onValueChange = {},
                  readOnly = true,
                  label = { Text("Date Format") },
                  trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dateFmtExpanded) },
                  modifier = Modifier.menuAnchor().fillMaxWidth(),
                )
                ExposedDropdownMenu(expanded = dateFmtExpanded, onDismissRequest = { dateFmtExpanded = false }) {
                  SupportedDateFormats.all.forEach { (fmt, example) ->
                    DropdownMenuItem(text = { Text("$example ($fmt)") }, onClick = { selectedDateFormat = fmt; dateFmtExpanded = false })
                  }
                }
              }

              Button(
                onClick = {
                  mainViewModel.saveChurchProfile(
                    (profile ?: ChurchProfile(churchName = churchName)).copy(
                      churchName = churchName.trim().ifBlank { "ChurchDesk" },
                      logoUri = logoPath,
                      pastorName = pastorName.trim(),
                      phone = phone.trim(),
                      email = email.trim(),
                      address = address.trim(),
                      currencyCode = selectedCurrency.code,
                      currencySymbol = selectedCurrency.symbol,
                      dateFormat = selectedDateFormat,
                    )
                  )
                },
                modifier = Modifier.fillMaxWidth().testTag("save_church_profile_button"),
              ) { Text("Save Church Profile") }
            }
          }
        }
      }

      // Theme & Reminders
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Appearance & Notifications", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ThemeMode.entries.forEach { m ->
                FilterChip(
                  selected = themeMode == m,
                  onClick = { mainViewModel.updateThemeMode(m) },
                  label = { Text(m.label.substringBefore(' ')) },
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Offline Event & Follow-Up Reminders", style = MaterialTheme.typography.titleSmall)
                Text("Background checks via Android WorkManager", style = MaterialTheme.typography.bodySmall)
              }
              Switch(checked = remindersEnabled, onCheckedChange = { mainViewModel.updateRemindersEnabled(it) })
            }
          }
        }
      }

      // Security & Access Control
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.secondary)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Security & Access Control", style = MaterialTheme.typography.titleLarge)
            }
            Text("Auto-Lock After Inactivity", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(5 to "5m", 15 to "15m", 30 to "30m", 0 to "Never").forEach { (mins, label) ->
                FilterChip(
                  selected = autoLockMinutes == mins,
                  onClick = { mainViewModel.updateAutoLockMinutes(mins) },
                  label = { Text(label) },
                )
              }
            }
            if (canManageUsers) {
              OutlinedButton(onClick = onOpenUsersAndRoles, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.AdminPanelSettings, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Manage Local Users & Role Permissions")
              }
            }
            OutlinedButton(onClick = { mainViewModel.lockApp() }, modifier = Modifier.fillMaxWidth()) {
              Icon(Icons.Rounded.Lock, null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Lock Session Now")
            }
          }
        }
      }

      // Database Backup, Restore & Data Export
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Offline Backup, Restore & Data", style = MaterialTheme.typography.titleLarge)
            Text(
              lastBackupAt?.let { "Last backup: ${Formatters.formatDateTime(it)}" } ?: "No backup created on this device yet.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!canBackup) {
              PermissionLockedCard(
                title = "Backup & Restore Restricted",
                description = "Only Administrators can create or restore full database backups.",
              )
            } else {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                  onClick = { showCreateBackupDialog = true },
                  modifier = Modifier.weight(1f).testTag("create_backup_button"),
                ) {
                  Icon(Icons.Rounded.Backup, null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Backup")
                }
                OutlinedButton(
                  onClick = { openRestoreLauncher.launch(arrayOf("*/*")) },
                  modifier = Modifier.weight(1f).testTag("restore_backup_button"),
                ) {
                  Icon(Icons.Rounded.Restore, null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Restore")
                }
              }
              OutlinedButton(onClick = onOpenReports, modifier = Modifier.fillMaxWidth()) {
                Text("Export Tabular Data (CSV / PDF Reports)")
              }

              if (localBackups.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Saved On-Device Backups", style = MaterialTheme.typography.titleSmall)
                localBackups.take(5).forEach { file ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(file.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                      Text("${file.length() / 1024} KB", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = {
                      pendingRestoreUri = null
                      pendingRestoreFile = file
                      restorePassword = ""
                      mainViewModel.validateBackupFile(file)
                    }) { Text("Restore") }
                  }
                }
              }
            }
          }
        }
      }

      // App Info
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(8.dp))
              Text("About ChurchDesk", style = MaterialTheme.typography.titleMedium)
            }
            Text("Version 1.0 • Offline SQLite (Room) Edition", style = MaterialTheme.typography.bodySmall)
            Text(
              "100% offline-first church administration system. No internet connection, cloud sync, or external servers are used. All data stays strictly on your device.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  // Create Backup Dialog
  if (showCreateBackupDialog) {
    AlertDialog(
      onDismissRequest = { showCreateBackupDialog = false },
      title = { Text("Create Full Backup") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Creates a validated archive containing all church records and member/logo attachments.",
            style = MaterialTheme.typography.bodySmall,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = saveToExternalSaf, onCheckedChange = { saveToExternalSaf = it })
            Text("Choose folder / external storage location", style = MaterialTheme.typography.bodySmall)
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = useBackupEncryption, onCheckedChange = { useBackupEncryption = it })
            Text("Password-protect backup (AES-256-GCM)", style = MaterialTheme.typography.bodySmall)
          }
          if (useBackupEncryption) {
            OutlinedTextField(
              value = backupPassword,
              onValueChange = { backupPassword = it },
              label = { Text("Backup Encryption Password *") },
              visualTransformation = PasswordVisualTransformation(),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          if (useBackupEncryption && backupPassword.length < 4) {
            mainViewModel.postMessage("Backup password must be at least 4 characters.")
            return@Button
          }
          showCreateBackupDialog = false
          if (saveToExternalSaf) {
            val filename = "churchdesk_backup.cdbak"
            createBackupLauncher.launch(filename)
          } else {
            mainViewModel.createLocalBackup(if (useBackupEncryption) backupPassword else null)
            backupPassword = ""
          }
        }) { Text("Create Backup") }
      },
      dismissButton = {
        OutlinedButton(onClick = { showCreateBackupDialog = false }) { Text("Cancel") }
      },
    )
  }

  // Validation & Restore Confirmation Dialog
  backupValidation?.let { validation ->
    AlertDialog(
      onDismissRequest = { mainViewModel.clearBackupValidation() },
      title = { Text(if (validation.isValid) "Confirm Database Restore" else "Invalid Backup File") },
      text = {
        if (!validation.isValid) {
          Text(validation.errorMessage ?: "The selected file cannot be restored.", color = MaterialTheme.colorScheme.error)
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Validated ChurchDesk Backup (v${validation.formatVersion})", fontWeight = FontWeight.SemiBold)
            Text("Church: ${validation.churchName}", style = MaterialTheme.typography.bodySmall)
            Text("Created: ${Formatters.formatDateTime(validation.createdAt)}", style = MaterialTheme.typography.bodySmall)
            Text(
              "Contains: ${validation.memberCount} members, ${validation.departmentCount} departments, ${validation.sessionCount} attendance sessions, ${validation.transactionCount} transactions, ${validation.eventCount} events, ${validation.assetCount} assets.",
              style = MaterialTheme.typography.bodySmall,
            )
            Text(
              "Warning: Restoring will replace all current records on this device.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
            if (validation.isEncrypted) {
              OutlinedTextField(
                value = restorePassword,
                onValueChange = { restorePassword = it },
                label = { Text("Enter Backup Password *") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      },
      confirmButton = {
        if (validation.isValid) {
          Button(
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            onClick = {
              val pwd = if (validation.isEncrypted) restorePassword else null
              pendingRestoreUri?.let { uri ->
                mainViewModel.restoreFromUri(uri, pwd) { restorePassword = "" }
              }
              pendingRestoreFile?.let { file ->
                mainViewModel.restoreFromFile(file, pwd) { restorePassword = "" }
              }
            },
          ) { Text("Replace & Restore") }
        } else {
          Button(onClick = { mainViewModel.clearBackupValidation() }) { Text("OK") }
        }
      },
      dismissButton = {
        if (validation.isValid) {
          OutlinedButton(onClick = { mainViewModel.clearBackupValidation() }) { Text("Cancel") }
        }
      },
    )
  }
}
