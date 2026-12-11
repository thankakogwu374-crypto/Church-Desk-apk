package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.security.SessionState
import com.example.core.util.Formatters
import com.example.data.local.entity.ActivityLog
import com.example.data.local.entity.AppUser
import com.example.data.local.entity.Asset
import com.example.data.local.entity.ChurchProfile
import com.example.data.local.entity.Department
import com.example.data.local.entity.Event
import com.example.data.local.entity.FinancialTransaction
import com.example.data.local.entity.Member
import com.example.data.local.entity.PermissionEntity
import com.example.data.local.entity.RoleEntity
import com.example.data.local.entity.Visitor
import com.example.data.local.entity.WorkerAssignment
import com.example.di.AppContainer
import com.example.domain.model.BackupValidationResult
import com.example.domain.model.DashboardSummary
import com.example.domain.model.ThemeMode
import com.example.domain.model.TransactionType
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GlobalSearchResults(
  val members: List<Member> = emptyList(),
  val workers: List<Pair<WorkerAssignment, Member?>> = emptyList(),
  val departments: List<Department> = emptyList(),
  val transactions: List<FinancialTransaction> = emptyList(),
  val events: List<Event> = emptyList(),
  val visitors: List<Visitor> = emptyList(),
  val assets: List<Asset> = emptyList(),
) {
  val totalCount: Int
    get() = members.size + workers.size + departments.size + transactions.size + events.size + visitors.size + assets.size
}

class MainViewModel(private val container: AppContainer) : ViewModel() {
  private val authRepo = container.authRepository
  private val membershipRepo = container.membershipRepository
  private val ministryRepo = container.ministryRepository
  private val opsRepo = container.operationsRepository
  private val prefs = container.preferences
  val sessionManager = container.sessionManager

  val sessionState: StateFlow<SessionState> = sessionManager.state

  val churchProfile: StateFlow<ChurchProfile?> = authRepo.churchProfile
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val themeMode: StateFlow<ThemeMode> = prefs.themeMode
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

  val autoLockMinutes: StateFlow<Int> = prefs.autoLockMinutes
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 15)

  val remindersEnabled: StateFlow<Boolean> = prefs.remindersEnabled
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

  val lastUserId: StateFlow<Long?> = prefs.lastUserId
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val lastBackupAt: StateFlow<Long?> = prefs.lastBackupAt
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val users: StateFlow<List<AppUser>> = authRepo.users
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val roles: StateFlow<List<RoleEntity>> = authRepo.roles
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val permissions: StateFlow<List<PermissionEntity>> = authRepo.permissions
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val recentActivities: StateFlow<List<ActivityLog>> = opsRepo.recentActivities
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _uiMessage = MutableStateFlow<String?>(null)
  val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

  private val _backupValidation = MutableStateFlow<BackupValidationResult?>(null)
  val backupValidation: StateFlow<BackupValidationResult?> = _backupValidation.asStateFlow()

  private val _localBackups = MutableStateFlow<List<File>>(emptyList())
  val localBackups: StateFlow<List<File>> = _localBackups.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  val dashboardSummary: StateFlow<DashboardSummary> = combine(
    membershipRepo.allMembers,
    membershipRepo.workers,
    membershipRepo.departments,
    ministryRepo.attendanceSessions,
    ministryRepo.allAttendanceRecords,
    ministryRepo.events,
    ministryRepo.followUps,
    opsRepo.transactions,
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    val members = values[0] as List<Member>
    @Suppress("UNCHECKED_CAST")
    val workers = values[1] as List<WorkerAssignment>
    @Suppress("UNCHECKED_CAST")
    val departments = values[2] as List<Department>
    @Suppress("UNCHECKED_CAST")
    val sessions = values[3] as List<com.example.data.local.entity.AttendanceSession>
    @Suppress("UNCHECKED_CAST")
    val records = values[4] as List<com.example.data.local.entity.AttendanceRecord>
    @Suppress("UNCHECKED_CAST")
    val events = values[5] as List<Event>
    @Suppress("UNCHECKED_CAST")
    val followUps = values[6] as List<com.example.data.local.entity.FollowUp>
    @Suppress("UNCHECKED_CAST")
    val transactions = values[7] as List<FinancialTransaction>

    val now = System.currentTimeMillis()
    val monthStart = Formatters.startOfMonth(now)
    val todayStart = Formatters.startOfDay(now)
    val todayEnd = Formatters.endOfDay(now)

    val activeDirMembers = members.filter { !it.isArchived }
    val todaySessions = sessions.filter { it.serviceDate in todayStart..todayEnd }
    val todaySessionIds = todaySessions.map { it.id }.toSet()
    val todayPresentCount = records.count { it.sessionId in todaySessionIds && it.status == "PRESENT" } +
      todaySessions.sumOf { it.visitorCount }
    val todayHeadcountSum = todaySessions.sumOf { it.menCount + it.womenCount + it.childrenCount + it.visitorCount }

    val monthlyTx = transactions.filter { it.transactionDate >= monthStart }
    DashboardSummary(
      totalMembers = activeDirMembers.size,
      activeMembers = activeDirMembers.count { it.status == "ACTIVE" },
      newMembersThisMonth = activeDirMembers.count { it.dateJoined >= monthStart },
      totalWorkers = workers.count { it.status == "ACTIVE" },
      totalDepartments = departments.count { it.isActive },
      todaysAttendance = maxOf(todayPresentCount, todayHeadcountSum),
      upcomingEventsCount = events.count { it.status == "UPCOMING" && it.startDateTime >= todayStart },
      outstandingFollowUpsCount = followUps.count { it.status != "COMPLETED" },
      overdueFollowUpsCount = followUps.count {
        it.status != "COMPLETED" && it.nextFollowUpDate != null && it.nextFollowUpDate < todayStart
      },
      monthlyIncomeMinor = monthlyTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountMinor },
      monthlyExpensesMinor = monthlyTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountMinor },
      totalIncomeMinor = transactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountMinor },
      totalExpensesMinor = transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountMinor },
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

  val globalSearchResults: StateFlow<GlobalSearchResults> = combine(
    _searchQuery,
    membershipRepo.allMembers,
    membershipRepo.workers,
    membershipRepo.departments,
    opsRepo.transactions,
    ministryRepo.events,
    ministryRepo.visitors,
    opsRepo.assets,
  ) { values ->
    val q = (values[0] as String).trim().lowercase()
    @Suppress("UNCHECKED_CAST")
    val members = values[1] as List<Member>
    @Suppress("UNCHECKED_CAST")
    val workers = values[2] as List<WorkerAssignment>
    @Suppress("UNCHECKED_CAST")
    val departments = values[3] as List<Department>
    @Suppress("UNCHECKED_CAST")
    val transactions = values[4] as List<FinancialTransaction>
    @Suppress("UNCHECKED_CAST")
    val events = values[5] as List<Event>
    @Suppress("UNCHECKED_CAST")
    val visitors = values[6] as List<Visitor>
    @Suppress("UNCHECKED_CAST")
    val assets = values[7] as List<Asset>

    if (q.isBlank()) {
      GlobalSearchResults()
    } else {
      val memberMap = members.associateBy { it.id }
      GlobalSearchResults(
        members = members.filter {
          !it.isArchived && (
            it.fullName.lowercase().contains(q) ||
              it.phoneNumber.lowercase().contains(q) ||
              it.email.lowercase().contains(q) ||
              it.category.lowercase().contains(q)
            )
        },
        workers = workers.mapNotNull { w ->
          val m = memberMap[w.memberId]
          val match = w.roleTitle.lowercase().contains(q) ||
            w.responsibilities.lowercase().contains(q) ||
            (m?.fullName?.lowercase()?.contains(q) == true)
          if (match) w to m else null
        },
        departments = departments.filter {
          it.name.lowercase().contains(q) || it.description.lowercase().contains(q) || it.leaderName.lowercase().contains(q)
        },
        transactions = if (sessionState.value.hasPermission(com.example.domain.model.PermissionCode.FINANCE_VIEW)) {
          transactions.filter {
            it.category.lowercase().contains(q) ||
              it.description.lowercase().contains(q) ||
              it.referenceNumber.lowercase().contains(q)
          }
        } else {
          emptyList()
        },
        events = events.filter {
          it.title.lowercase().contains(q) || it.venue.lowercase().contains(q) || it.description.lowercase().contains(q)
        },
        visitors = visitors.filter {
          it.fullName.lowercase().contains(q) || it.phone.lowercase().contains(q) || it.invitedBy.lowercase().contains(q)
        },
        assets = assets.filter {
          it.name.lowercase().contains(q) || it.category.lowercase().contains(q) || it.location.lowercase().contains(q)
        },
      )
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GlobalSearchResults())

  init {
    refreshLocalBackups()
  }

  fun clearMessage() {
    _uiMessage.value = null
  }

  fun postMessage(message: String) {
    _uiMessage.value = message
  }

  fun updateSearchQuery(q: String) {
    _searchQuery.value = q
  }

  fun setupInitialAdmin(
    churchName: String,
    pastorName: String,
    currencyCode: String,
    currencySymbol: String,
    adminFullName: String,
    adminUsername: String,
    adminPassword: String,
    enableBiometric: Boolean,
    onResult: (Result<AppUser>) -> Unit,
  ) {
    viewModelScope.launch {
      val result = authRepo.setupInitialChurchAndAdmin(
        churchName = churchName,
        pastorName = pastorName,
        currencyCode = currencyCode,
        currencySymbol = currencySymbol,
        adminFullName = adminFullName,
        adminUsername = adminUsername,
        adminPassword = adminPassword,
        enableBiometric = enableBiometric,
      )
      result.onSuccess { user ->
        prefs.setBiometricEnabled(enableBiometric)
        sessionManager.onUserAuthenticated(user)
      }
      onResult(result)
    }
  }

  fun signIn(username: String, password: String, onResult: (Result<AppUser>) -> Unit) {
    viewModelScope.launch {
      val res = authRepo.authenticate(username, password)
      res.onSuccess { user -> sessionManager.onUserAuthenticated(user) }
      onResult(res)
    }
  }

  fun signInWithBiometricUser(userId: Long) {
    viewModelScope.launch {
      val user = authRepo.getUserById(userId)
      if (user != null && user.isActive && user.isBiometricEnabled) {
        sessionManager.onUserAuthenticated(user)
      } else {
        _uiMessage.value = "Biometric sign-in is not enabled for this account."
      }
    }
  }

  fun lockApp() {
    sessionManager.lockSession()
  }

  fun updateThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefs.setThemeMode(mode) }
  }

  fun updateAutoLockMinutes(minutes: Int) {
    viewModelScope.launch { prefs.setAutoLockMinutes(minutes) }
  }

  fun updateRemindersEnabled(enabled: Boolean) {
    viewModelScope.launch { prefs.setRemindersEnabled(enabled) }
  }

  fun saveChurchProfile(profile: ChurchProfile) {
    viewModelScope.launch {
      val actor = sessionState.value.currentUser?.fullName ?: "Administrator"
      authRepo.updateChurchProfile(profile, actor)
      _uiMessage.value = "Church profile updated."
    }
  }

  fun createUser(
    fullName: String,
    username: String,
    email: String,
    roleId: Long,
    password: String,
    biometricEnabled: Boolean,
    onComplete: (Result<AppUser>) -> Unit,
  ) {
    viewModelScope.launch {
      val actor = sessionState.value.currentUser?.fullName ?: "Administrator"
      val res = authRepo.createUser(fullName, username, email, roleId, password, biometricEnabled, actor)
      res.onSuccess { _uiMessage.value = "User account created locally." }
      onComplete(res)
    }
  }

  fun updateUser(user: AppUser, newPassword: String?, onComplete: (Result<Unit>) -> Unit) {
    viewModelScope.launch {
      val actor = sessionState.value.currentUser?.fullName ?: "Administrator"
      val res = authRepo.updateUser(user, newPassword, actor)
      res.onSuccess {
        if (user.id == sessionState.value.currentUser?.id) {
          sessionManager.refreshCurrentUserPermissions()
        }
        _uiMessage.value = "User account updated."
      }
      onComplete(res)
    }
  }

  fun deleteUser(userId: Long) {
    viewModelScope.launch {
      val currentId = sessionState.value.currentUser?.id ?: -1L
      val actor = sessionState.value.currentUser?.fullName ?: "Administrator"
      authRepo.deleteUser(userId, currentId, actor)
        .onSuccess { _uiMessage.value = "User account deleted." }
        .onFailure { _uiMessage.value = it.message ?: "Could not delete user." }
    }
  }

  suspend fun getRolePermissionIds(roleId: Long): Set<Long> {
    val allPerms = authRepo.getPermissionCodesForRole(roleId)
    val entities = permissions.value
    return entities.filter { it.code in allPerms }.map { it.id }.toSet()
  }

  fun updateRolePermissions(roleId: Long, permissionIds: Set<Long>) {
    viewModelScope.launch {
      val actor = sessionState.value.currentUser?.fullName ?: "Administrator"
      authRepo.updateRolePermissions(roleId, permissionIds, actor)
      sessionManager.refreshCurrentUserPermissions()
      _uiMessage.value = "Role permissions updated."
    }
  }

  // Backup & Restore
  fun refreshLocalBackups() {
    _localBackups.value = container.backupManager.listLocalBackups()
  }

  fun createBackupToUri(uri: Uri, password: String?) {
    viewModelScope.launch {
      container.backupManager.createBackupToUri(uri, password)
        .onSuccess { manifest ->
          prefs.setLastBackupAt(manifest.createdAt)
          refreshLocalBackups()
          _uiMessage.value = "Backup saved (${manifest.memberCount} members, ${manifest.transactionCount} transactions)."
        }
        .onFailure {
          _uiMessage.value = "Backup failed: ${it.message}"
        }
    }
  }

  fun createLocalBackup(password: String?) {
    viewModelScope.launch {
      container.backupManager.createLocalBackupFile(password)
        .onSuccess { (file, manifest) ->
          prefs.setLastBackupAt(manifest.createdAt)
          refreshLocalBackups()
          _uiMessage.value = "Backup saved on device: ${file.name}"
        }
        .onFailure {
          _uiMessage.value = "Backup failed: ${it.message}"
        }
    }
  }

  fun validateBackupUri(uri: Uri) {
    viewModelScope.launch {
      _backupValidation.value = container.backupManager.validateBackupUri(uri)
    }
  }

  fun validateBackupFile(file: File) {
    viewModelScope.launch {
      _backupValidation.value = container.backupManager.validateBackupFile(file)
    }
  }

  fun clearBackupValidation() {
    _backupValidation.value = null
  }

  fun restoreFromUri(uri: Uri, password: String?, onSuccess: () -> Unit) {
    viewModelScope.launch {
      container.backupManager.restoreBackupFromUri(uri, password)
        .onSuccess { manifest ->
          _backupValidation.value = null
          sessionManager.refreshCurrentUserPermissions()
          _uiMessage.value = "Restored '${manifest.churchName}' (${manifest.memberCount} members)."
          onSuccess()
        }
        .onFailure {
          _uiMessage.value = it.message ?: "Restore failed."
        }
    }
  }

  fun restoreFromFile(file: File, password: String?, onSuccess: () -> Unit) {
    viewModelScope.launch {
      container.backupManager.restoreBackupFromFile(file, password)
        .onSuccess { manifest ->
          _backupValidation.value = null
          sessionManager.refreshCurrentUserPermissions()
          _uiMessage.value = "Restored '${manifest.churchName}' (${manifest.memberCount} members)."
          onSuccess()
        }
        .onFailure {
          _uiMessage.value = it.message ?: "Restore failed."
        }
    }
  }
}
