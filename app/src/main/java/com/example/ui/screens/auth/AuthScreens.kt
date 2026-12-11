package com.example.ui.screens.auth

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.entity.AppUser
import com.example.data.local.entity.RoleEntity
import com.example.domain.model.PermissionCode
import com.example.domain.model.SupportedCurrencies
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PermissionLockedCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InitialSetupScreen(
  viewModel: MainViewModel,
  modifier: Modifier = Modifier,
) {
  var churchName by remember { mutableStateOf("") }
  var pastorName by remember { mutableStateOf("") }
  var selectedCurrency by remember { mutableStateOf(SupportedCurrencies.all.first()) }
  var currencyExpanded by remember { mutableStateOf(false) }

  var adminFullName by remember { mutableStateOf("") }
  var adminUsername by remember { mutableStateOf("admin") }
  var adminPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var enableBiometric by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 560.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState()),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(190.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_sanctuary_banner),
          contentDescription = "ChurchDesk sanctuary banner",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            .padding(24.dp),
          contentAlignment = Alignment.BottomStart,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              painter = painterResource(id = R.drawable.img_church_emblem),
              contentDescription = "ChurchDesk Emblem",
              modifier = Modifier
                .size(56.dp)
                .clip(CircleShape),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text(
                text = "Welcome to ChurchDesk",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Text(
                text = "100% Offline Church Administration Setup",
                style = MaterialTheme.typography.bodyMedium,
                color = GoldAccent,
              )
            }
          }
        }
      }

      Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
          shape = RoundedCornerShape(12.dp),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.OfflineBolt, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "Accounts, church records, and backups stay securely on this device only. No internet or cloud account is required.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Text("1. Church Details", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
          value = churchName,
          onValueChange = { churchName = it },
          label = { Text("Church / Ministry Name *") },
          placeholder = { Text("e.g. Grace Covenant Assembly") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("setup_church_name"),
        )

        OutlinedTextField(
          value = pastorName,
          onValueChange = { pastorName = it },
          label = { Text("Senior Pastor's Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("setup_pastor_name"),
        )

        ExposedDropdownMenuBox(
          expanded = currencyExpanded,
          onExpandedChange = { currencyExpanded = it },
        ) {
          OutlinedTextField(
            value = selectedCurrency.name,
            onValueChange = {},
            readOnly = true,
            label = { Text("Default Currency") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(
            expanded = currencyExpanded,
            onDismissRequest = { currencyExpanded = false },
          ) {
            SupportedCurrencies.all.forEach { option ->
              DropdownMenuItem(
                text = { Text(option.name) },
                onClick = {
                  selectedCurrency = option
                  currencyExpanded = false
                },
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text("2. Local Super Administrator Account", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
          value = adminFullName,
          onValueChange = { adminFullName = it },
          label = { Text("Administrator Full Name *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("setup_admin_name"),
        )

        OutlinedTextField(
          value = adminUsername,
          onValueChange = { adminUsername = it },
          label = { Text("Username *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("setup_admin_username"),
        )

        OutlinedTextField(
          value = adminPassword,
          onValueChange = { adminPassword = it },
          label = { Text("Password or PIN (min 4 characters) *") },
          singleLine = true,
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
              Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Toggle visibility")
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("setup_admin_password"),
        )

        OutlinedTextField(
          value = confirmPassword,
          onValueChange = { confirmPassword = it },
          label = { Text("Confirm Password / PIN *") },
          singleLine = true,
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          modifier = Modifier.fillMaxWidth().testTag("setup_admin_confirm_password"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Enable Biometric Unlock", style = MaterialTheme.typography.titleSmall)
            Text(
              "Allow fingerprint/face unlock when returning to the app",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = enableBiometric, onCheckedChange = { enableBiometric = it })
        }

        if (errorMsg != null) {
          Text(
            text = errorMsg!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }

        Button(
          onClick = {
            if (adminPassword != confirmPassword) {
              errorMsg = "Passwords do not match."
              return@Button
            }
            viewModel.setupInitialAdmin(
              churchName = churchName,
              pastorName = pastorName,
              currencyCode = selectedCurrency.code,
              currencySymbol = selectedCurrency.symbol,
              adminFullName = adminFullName,
              adminUsername = adminUsername,
              adminPassword = adminPassword,
              enableBiometric = enableBiometric,
            ) { result ->
              errorMsg = result.exceptionOrNull()?.message
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("setup_complete_button"),
        ) {
          Text("Create Offline Workspace")
        }
        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockLoginScreen(
  viewModel: MainViewModel,
  modifier: Modifier = Modifier,
) {
  val users by viewModel.users.collectAsStateWithLifecycle()
  val roles by viewModel.roles.collectAsStateWithLifecycle()
  val profile by viewModel.churchProfile.collectAsStateWithLifecycle()
  val lastUserId by viewModel.lastUserId.collectAsStateWithLifecycle()

  val activeUsers = remember(users) { users.filter { it.isActive } }
  val roleMap = remember(roles) { roles.associateBy { it.id } }

  var selectedUser by remember(activeUsers, lastUserId) {
    mutableStateOf(
      activeUsers.firstOrNull { it.id == lastUserId } ?: activeUsers.firstOrNull(),
    )
  }
  var usernameInput by remember(selectedUser) { mutableStateOf(selectedUser?.username ?: "") }
  var passwordInput by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var dropdownExpanded by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val context = LocalContext.current
  val canUseBiometric = remember(context, selectedUser) {
    val bm = BiometricManager.from(context)
    val hwReady = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
      BiometricManager.BIOMETRIC_SUCCESS
    hwReady && selectedUser?.isBiometricEnabled == true
  }

  fun launchBiometric() {
    val activity = context as? FragmentActivity ?: return
    val target = selectedUser ?: return
    val executor = ContextCompat.getMainExecutor(context)
    val prompt = BiometricPrompt(
      activity,
      executor,
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          viewModel.signInWithBiometricUser(target.id)
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON && errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
            errorText = errString.toString()
          }
        }
      },
    )
    val promptInfo = BiometricPrompt.PromptInfo.Builder()
      .setTitle("Unlock ChurchDesk")
      .setSubtitle("Authenticate as ${target.fullName}")
      .setNegativeButtonText("Use Password / PIN")
      .build()
    prompt.authenticate(promptInfo)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 460.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_church_emblem),
        contentDescription = "Church emblem",
        modifier = Modifier
          .size(78.dp)
          .clip(CircleShape),
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = profile?.churchName ?: "ChurchDesk",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = "Local Offline Workspace Sign In",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(24.dp))

      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
      ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          if (activeUsers.isNotEmpty()) {
            ExposedDropdownMenuBox(
              expanded = dropdownExpanded,
              onExpandedChange = { dropdownExpanded = it },
            ) {
              OutlinedTextField(
                value = selectedUser?.let { "${it.fullName} (${roleMap[it.roleId]?.name ?: "Staff"})" } ?: usernameInput,
                onValueChange = {},
                readOnly = true,
                label = { Text("Select Local Account") },
                leadingIcon = { Icon(Icons.Rounded.Person, null) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
              )
              ExposedDropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
              ) {
                activeUsers.forEach { user ->
                  DropdownMenuItem(
                    text = {
                      Column {
                        Text(user.fullName, fontWeight = FontWeight.SemiBold)
                        Text(
                          "@${user.username} • ${roleMap[user.roleId]?.name ?: "Role"}",
                          style = MaterialTheme.typography.labelSmall,
                        )
                      }
                    },
                    onClick = {
                      selectedUser = user
                      usernameInput = user.username
                      dropdownExpanded = false
                      errorText = null
                    },
                  )
                }
              }
            }
          } else {
            OutlinedTextField(
              value = usernameInput,
              onValueChange = { usernameInput = it },
              label = { Text("Username") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("login_username"),
            )
          }

          OutlinedTextField(
            value = passwordInput,
            onValueChange = {
              passwordInput = it
              errorText = null
            },
            label = { Text("Password or PIN") },
            leadingIcon = { Icon(Icons.Rounded.Lock, null) },
            trailingIcon = {
              IconButton(onClick = { showPassword = !showPassword }) {
                Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Toggle password")
              }
            },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("login_password"),
          )

          if (errorText != null) {
            Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }

          Button(
            onClick = {
              val uname = selectedUser?.username ?: usernameInput
              viewModel.signIn(uname, passwordInput) { res ->
                res.onFailure { errorText = it.message ?: "Authentication failed." }
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("login_button"),
          ) {
            Text("Unlock ChurchDesk")
          }

          if (canUseBiometric) {
            OutlinedButton(
              onClick = { launchBiometric() },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("biometric_unlock_button"),
            ) {
              Icon(Icons.Rounded.Fingerprint, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Unlock with Biometrics")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = "Accounts and permissions are local to this device only.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersAndRolesScreen(
  viewModel: MainViewModel,
  onBack: () -> Unit,
) {
  val session by viewModel.sessionState.collectAsStateWithLifecycle()
  val users by viewModel.users.collectAsStateWithLifecycle()
  val roles by viewModel.roles.collectAsStateWithLifecycle()
  val permissions by viewModel.permissions.collectAsStateWithLifecycle()
  val roleMap = remember(roles) { roles.associateBy { it.id } }

  var selectedTab by remember { mutableStateOf(0) }
  var showUserDialog by remember { mutableStateOf(false) }
  var editingUser by remember { mutableStateOf<AppUser?>(null) }
  var deletingUser by remember { mutableStateOf<AppUser?>(null) }
  var editingRole by remember { mutableStateOf<RoleEntity?>(null) }

  val canManage = session.hasPermission(PermissionCode.ADMIN_USERS)

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Users & Role Access") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
    floatingActionButton = {
      if (canManage && selectedTab == 0) {
        FloatingActionButton(
          onClick = {
            editingUser = null
            showUserDialog = true
          },
          modifier = Modifier.testTag("add_user_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Add User")
        }
      }
    },
  ) { padding ->
    Column(modifier = Modifier.padding(padding).fillMaxSize()) {
      if (!canManage) {
        PermissionLockedCard(
          title = "Administrator Access Required",
          description = "Only authorized administrators can manage local accounts and role permissions.",
          modifier = Modifier.padding(16.dp),
        )
        return@Column
      }

      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.secondary)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "All user accounts and role permissions are local to this device.",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }

      TabRow(selectedTabIndex = selectedTab) {
        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Accounts (${users.size})") })
        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Roles (${roles.size})") })
      }

      if (selectedTab == 0) {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(users, key = { it.id }) { user ->
            val roleName = roleMap[user.roleId]?.name ?: "Unknown"
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(user.fullName, style = MaterialTheme.typography.titleMedium)
                  Text(
                    "@${user.username} • $roleName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  StatusPill(
                    text = if (user.isActive) "Active" else "Inactive",
                    containerColor = if (user.isActive) EmeraldSuccessContainer else MaterialTheme.colorScheme.errorContainer,
                    contentColor = if (user.isActive) EmeraldSuccess else MaterialTheme.colorScheme.error,
                  )
                }
                IconButton(onClick = {
                  editingUser = user
                  showUserDialog = true
                }) {
                  Icon(Icons.Rounded.Edit, contentDescription = "Edit user")
                }
                if (user.id != session.currentUser?.id) {
                  IconButton(onClick = { deletingUser = user }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete user", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(roles, key = { it.id }) { role ->
            Card(
              modifier = Modifier.clickable { editingRole = role },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(role.name, style = MaterialTheme.typography.titleMedium)
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(role.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { editingRole = role }) {
                  Text("Permissions")
                }
              }
            }
          }
        }
      }
    }
  }

  if (showUserDialog) {
    UserFormDialog(
      existingUser = editingUser,
      roles = roles,
      onDismiss = { showUserDialog = false },
      onSave = { fullName, username, email, roleId, password, active, biometric, onError ->
        if (editingUser == null) {
          viewModel.createUser(fullName, username, email, roleId, password, biometric) { res ->
            res.onSuccess { showUserDialog = false }
              .onFailure { onError(it.message ?: "Failed to create user.") }
          }
        } else {
          val updated = editingUser!!.copy(
            fullName = fullName,
            username = username,
            email = email,
            roleId = roleId,
            isActive = active,
            isBiometricEnabled = biometric,
          )
          viewModel.updateUser(updated, password.ifBlank { null }) { res ->
            res.onSuccess { showUserDialog = false }
              .onFailure { onError(it.message ?: "Failed to update user.") }
          }
        }
      },
    )
  }

  deletingUser?.let { target ->
    ConfirmActionDialog(
      title = "Delete User Account",
      message = "Remove '${target.fullName}' (@${target.username}) from this device?",
      confirmLabel = "Delete",
      onConfirm = {
        viewModel.deleteUser(target.id)
        deletingUser = null
      },
      onDismiss = { deletingUser = null },
    )
  }

  editingRole?.let { role ->
    val scope = rememberCoroutineScope()
    var selectedPermIds by remember(role.id) { mutableStateOf<Set<Long>>(emptySet()) }
    LaunchedEffect(role.id) {
      selectedPermIds = viewModel.getRolePermissionIds(role.id)
    }
    AlertDialog(
      onDismissRequest = { editingRole = null },
      title = { Text("${role.name} Permissions") },
      text = {
        LazyColumn(modifier = Modifier.height(360.dp)) {
          items(permissions, key = { it.id }) { perm ->
            val checked = selectedPermIds.contains(perm.id)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  selectedPermIds = if (checked) selectedPermIds - perm.id else selectedPermIds + perm.id
                }
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(
                checked = checked,
                onCheckedChange = { isChecked ->
                  selectedPermIds = if (isChecked) selectedPermIds + perm.id else selectedPermIds - perm.id
                },
              )
              Column {
                Text(perm.label, style = MaterialTheme.typography.titleSmall)
                Text("${perm.module} • ${perm.description}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          scope.launch {
            viewModel.updateRolePermissions(role.id, selectedPermIds)
            editingRole = null
          }
        }) {
          Text("Save Permissions")
        }
      },
      dismissButton = {
        OutlinedButton(onClick = { editingRole = null }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserFormDialog(
  existingUser: AppUser?,
  roles: List<RoleEntity>,
  onDismiss: () -> Unit,
  onSave: (String, String, String, Long, String, Boolean, Boolean, (String) -> Unit) -> Unit,
) {
  var fullName by remember { mutableStateOf(existingUser?.fullName ?: "") }
  var username by remember { mutableStateOf(existingUser?.username ?: "") }
  var email by remember { mutableStateOf(existingUser?.email ?: "") }
  var selectedRoleId by remember { mutableStateOf(existingUser?.roleId ?: roles.firstOrNull()?.id ?: 1L) }
  var password by remember { mutableStateOf("") }
  var isActive by remember { mutableStateOf(existingUser?.isActive ?: true) }
  var biometric by remember { mutableStateOf(existingUser?.isBiometricEnabled ?: false) }
  var roleExpanded by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existingUser == null) "Create Local Account" else "Edit User Account") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Full Name *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text("Username *") },
          enabled = existingUser == null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("Email (Optional)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        ExposedDropdownMenuBox(expanded = roleExpanded, onExpandedChange = { roleExpanded = it }) {
          OutlinedTextField(
            value = roles.firstOrNull { it.id == selectedRoleId }?.name ?: "Select Role",
            onValueChange = {},
            readOnly = true,
            label = { Text("Role *") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
            roles.forEach { role ->
              DropdownMenuItem(
                text = { Text(role.name) },
                onClick = {
                  selectedRoleId = role.id
                  roleExpanded = false
                },
              )
            }
          }
        }
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text(if (existingUser == null) "Password / PIN *" else "New Password (leave blank to keep)") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Account Active")
          Switch(checked = isActive, onCheckedChange = { isActive = it })
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Biometric Unlock")
          Switch(checked = biometric, onCheckedChange = { biometric = it })
        }
        if (error != null) {
          Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        onSave(fullName, username, email, selectedRoleId, password, isActive, biometric) { error = it }
      }) {
        Text("Save")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
