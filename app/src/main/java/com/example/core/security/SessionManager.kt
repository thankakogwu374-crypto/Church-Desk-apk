package com.example.core.security

import com.example.data.local.AppPreferences
import com.example.data.local.entity.AppUser
import com.example.data.local.entity.RoleEntity
import com.example.data.repository.AuthRepository
import com.example.domain.model.PermissionCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

data class SessionState(
  val isInitialized: Boolean = false,
  val needsInitialSetup: Boolean = false,
  val isLocked: Boolean = true,
  val currentUser: AppUser? = null,
  val currentRole: RoleEntity? = null,
  val permissions: Set<String> = emptySet(),
  val lastInteractionAt: Long = System.currentTimeMillis(),
) {
  fun hasPermission(code: PermissionCode): Boolean = permissions.contains(code.name)
}

class SessionManager(
  private val authRepository: AuthRepository,
  private val preferences: AppPreferences,
) {
  private val _state = MutableStateFlow(SessionState())
  val state: StateFlow<SessionState> = _state.asStateFlow()

  suspend fun initializeSession() {
    val hasUsers = authRepository.hasAnyUsers()
    _state.value = SessionState(
      isInitialized = true,
      needsInitialSetup = !hasUsers,
      isLocked = true,
      currentUser = null,
      currentRole = null,
      permissions = emptySet(),
      lastInteractionAt = System.currentTimeMillis(),
    )
  }

  suspend fun onUserAuthenticated(user: AppUser) {
    val role = authRepository.getRoleById(user.roleId)
    val perms = authRepository.getPermissionCodesForRole(user.roleId)
    preferences.setLastUserId(user.id)
    _state.value = SessionState(
      isInitialized = true,
      needsInitialSetup = false,
      isLocked = false,
      currentUser = user,
      currentRole = role,
      permissions = perms,
      lastInteractionAt = System.currentTimeMillis(),
    )
  }

  suspend fun refreshCurrentUserPermissions() {
    val user = _state.value.currentUser ?: return
    val freshUser = authRepository.getUserById(user.id) ?: return
    val role = authRepository.getRoleById(freshUser.roleId)
    val perms = authRepository.getPermissionCodesForRole(freshUser.roleId)
    _state.value = _state.value.copy(
      currentUser = freshUser,
      currentRole = role,
      permissions = perms,
    )
  }

  fun recordInteraction() {
    if (!_state.value.isLocked) {
      _state.value = _state.value.copy(lastInteractionAt = System.currentTimeMillis())
    }
  }

  suspend fun checkInactivityTimeout() {
    val current = _state.value
    if (current.isLocked || current.needsInitialSetup) return
    val timeoutMinutes = preferences.autoLockMinutes.first()
    if (timeoutMinutes <= 0) return
    val elapsedMs = System.currentTimeMillis() - current.lastInteractionAt
    if (elapsedMs >= timeoutMinutes * 60_000L) {
      lockSession()
    }
  }

  fun lockSession() {
    _state.value = _state.value.copy(
      isLocked = true,
      currentUser = null,
      currentRole = null,
      permissions = emptySet(),
    )
  }
}
