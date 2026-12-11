package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.security.PasswordHasher
import com.example.data.local.ChurchDeskDatabase
import com.example.data.local.entity.ActivityLog
import com.example.data.local.entity.AppUser
import com.example.data.local.entity.ChurchProfile
import com.example.data.local.entity.PermissionEntity
import com.example.data.local.entity.RoleEntity
import com.example.data.local.entity.RolePermissionCrossRef
import kotlinx.coroutines.flow.Flow

class AuthRepository(private val db: ChurchDeskDatabase) {
  private val coreDao = db.coreDao()

  val churchProfile: Flow<ChurchProfile?> = coreDao.observeChurchProfile()
  val roles: Flow<List<RoleEntity>> = coreDao.observeRoles()
  val permissions: Flow<List<PermissionEntity>> = coreDao.observePermissions()
  val users: Flow<List<AppUser>> = coreDao.observeUsers()

  suspend fun getChurchProfile(): ChurchProfile? = coreDao.getChurchProfile()

  suspend fun updateChurchProfile(profile: ChurchProfile, actorName: String) {
    val updated = profile.copy(id = 1L, updatedAt = System.currentTimeMillis())
    coreDao.upsertChurchProfile(updated)
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Updated Church Profile",
        module = "Settings",
        entityType = "ChurchProfile",
        entityId = 1L,
        details = updated.churchName,
      )
    )
  }

  suspend fun hasAnyUsers(): Boolean = coreDao.getUserCount() > 0

  suspend fun getAllUsers(): List<AppUser> = coreDao.getAllUsers()

  suspend fun getUserById(id: Long): AppUser? = coreDao.getUserById(id)

  suspend fun getRoleById(roleId: Long): RoleEntity? = coreDao.getRoleById(roleId)

  suspend fun getPermissionCodesForRole(roleId: Long): Set<String> =
    coreDao.getPermissionCodesForRole(roleId).toSet()

  fun observePermissionCodesForRole(roleId: Long): Flow<List<String>> =
    coreDao.observePermissionCodesForRole(roleId)

  suspend fun setupInitialChurchAndAdmin(
    churchName: String,
    pastorName: String,
    currencyCode: String,
    currencySymbol: String,
    adminFullName: String,
    adminUsername: String,
    adminPassword: String,
    enableBiometric: Boolean,
  ): Result<AppUser> = runCatching {
    require(churchName.isNotBlank()) { "Church name is required." }
    require(adminFullName.isNotBlank()) { "Administrator name is required." }
    require(adminUsername.isNotBlank()) { "Username is required." }
    require(adminPassword.length >= 4) { "PIN or password must be at least 4 characters." }

    db.withTransaction {
      ChurchDeskDatabase.ensureSeeded(db)
      val existingProfile = coreDao.getChurchProfile() ?: ChurchProfile(churchName = churchName.trim())
      coreDao.upsertChurchProfile(
        existingProfile.copy(
          id = 1L,
          churchName = churchName.trim(),
          pastorName = pastorName.trim(),
          currencyCode = currencyCode,
          currencySymbol = currencySymbol,
          updatedAt = System.currentTimeMillis(),
        )
      )
      val superAdminRole = coreDao.getAllRoles().firstOrNull { it.name == "Super Administrator" }
        ?: coreDao.getAllRoles().first()
      val hashed = PasswordHasher.hashPassword(adminPassword)
      val userId = coreDao.insertUser(
        AppUser(
          fullName = adminFullName.trim(),
          username = adminUsername.trim(),
          roleId = superAdminRole.id,
          passwordHash = hashed.hash,
          passwordSalt = hashed.salt,
          isBiometricEnabled = enableBiometric,
          isActive = true,
          lastLoginAt = System.currentTimeMillis(),
        )
      )
      val created = coreDao.getUserById(userId)!!
      coreDao.insertActivityLog(
        ActivityLog(
          userId = created.id,
          actorName = created.fullName,
          action = "Initialized ChurchDesk Offline Workspace",
          module = "Administration",
          entityType = "AppUser",
          entityId = created.id,
          details = churchName.trim(),
        )
      )
      created
    }
  }

  suspend fun authenticate(username: String, password: String): Result<AppUser> {
    val user = coreDao.getUserByUsername(username.trim())
      ?: return Result.failure(IllegalArgumentException("Account not found on this device."))
    if (!user.isActive) {
      return Result.failure(IllegalStateException("This user account has been deactivated."))
    }
    if (!PasswordHasher.verifyPassword(password, user.passwordHash, user.passwordSalt)) {
      return Result.failure(IllegalArgumentException("Incorrect password or PIN."))
    }
    val updated = user.copy(lastLoginAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
    coreDao.updateUser(updated)
    coreDao.insertActivityLog(
      ActivityLog(
        userId = updated.id,
        actorName = updated.fullName,
        action = "Signed In",
        module = "Security",
        entityType = "AppUser",
        entityId = updated.id,
      )
    )
    return Result.success(updated)
  }

  suspend fun createUser(
    fullName: String,
    username: String,
    email: String,
    roleId: Long,
    password: String,
    isBiometricEnabled: Boolean,
    actorName: String,
  ): Result<AppUser> = runCatching {
    require(fullName.isNotBlank()) { "Full name is required." }
    require(username.isNotBlank()) { "Username is required." }
    require(password.length >= 4) { "Password or PIN must be at least 4 characters." }
    require(coreDao.getUserByUsername(username.trim()) == null) { "Username already exists." }

    val hashed = PasswordHasher.hashPassword(password)
    val userId = coreDao.insertUser(
      AppUser(
        fullName = fullName.trim(),
        username = username.trim(),
        email = email.trim(),
        roleId = roleId,
        passwordHash = hashed.hash,
        passwordSalt = hashed.salt,
        isBiometricEnabled = isBiometricEnabled,
        isActive = true,
      )
    )
    val created = coreDao.getUserById(userId)!!
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Created User Account",
        module = "Administration",
        entityType = "AppUser",
        entityId = created.id,
        details = "${created.fullName} (@${created.username})",
      )
    )
    created
  }

  suspend fun updateUser(
    user: AppUser,
    newPassword: String?,
    actorName: String,
  ): Result<Unit> = runCatching {
    val updated = if (!newPassword.isNullOrBlank()) {
      require(newPassword.length >= 4) { "Password or PIN must be at least 4 characters." }
      val hashed = PasswordHasher.hashPassword(newPassword)
      user.copy(
        passwordHash = hashed.hash,
        passwordSalt = hashed.salt,
        updatedAt = System.currentTimeMillis(),
      )
    } else {
      user.copy(updatedAt = System.currentTimeMillis())
    }
    coreDao.updateUser(updated)
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Updated User Account",
        module = "Administration",
        entityType = "AppUser",
        entityId = updated.id,
        details = updated.fullName,
      )
    )
  }

  suspend fun deleteUser(userId: Long, currentUserId: Long, actorName: String): Result<Unit> = runCatching {
    require(userId != currentUserId) { "You cannot delete the currently signed-in account." }
    val target = coreDao.getUserById(userId) ?: error("User not found.")
    coreDao.deleteUserById(userId)
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Deleted User Account",
        module = "Administration",
        entityType = "AppUser",
        entityId = userId,
        details = target.fullName,
      )
    )
  }

  suspend fun updateRolePermissions(roleId: Long, permissionIds: Set<Long>, actorName: String) {
    db.withTransaction {
      coreDao.clearPermissionsForRole(roleId)
      permissionIds.forEach { pid ->
        coreDao.insertRolePermission(RolePermissionCrossRef(roleId = roleId, permissionId = pid))
      }
      val role = coreDao.getRoleById(roleId)
      coreDao.insertActivityLog(
        ActivityLog(
          actorName = actorName,
          action = "Updated Role Permissions",
          module = "Administration",
          entityType = "Role",
          entityId = roleId,
          details = "${role?.name ?: "Role"} (${permissionIds.size} permissions)",
        )
      )
    }
  }
}
