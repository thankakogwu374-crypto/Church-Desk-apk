package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ActivityLog
import com.example.data.local.entity.AppUser
import com.example.data.local.entity.ChurchProfile
import com.example.data.local.entity.NotificationReminder
import com.example.data.local.entity.PermissionEntity
import com.example.data.local.entity.RoleEntity
import com.example.data.local.entity.RolePermissionCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface CoreDao {
  // Church Profile
  @Query("SELECT * FROM church_profile WHERE id = 1")
  fun observeChurchProfile(): Flow<ChurchProfile?>

  @Query("SELECT * FROM church_profile WHERE id = 1")
  suspend fun getChurchProfile(): ChurchProfile?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertChurchProfile(profile: ChurchProfile)

  // Roles & Permissions
  @Query("SELECT * FROM roles ORDER BY id ASC")
  fun observeRoles(): Flow<List<RoleEntity>>

  @Query("SELECT * FROM roles ORDER BY id ASC")
  suspend fun getAllRoles(): List<RoleEntity>

  @Query("SELECT * FROM roles WHERE id = :roleId")
  suspend fun getRoleById(roleId: Long): RoleEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRole(role: RoleEntity): Long

  @Update
  suspend fun updateRole(role: RoleEntity)

  @Query("SELECT * FROM permissions ORDER BY module ASC, id ASC")
  fun observePermissions(): Flow<List<PermissionEntity>>

  @Query("SELECT * FROM permissions")
  suspend fun getAllPermissions(): List<PermissionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPermission(permission: PermissionEntity): Long

  @Query("SELECT * FROM role_permissions")
  suspend fun getAllRolePermissions(): List<RolePermissionCrossRef>

  @Query(
    """
    SELECT p.code FROM permissions p
    INNER JOIN role_permissions rp ON p.id = rp.permissionId
    WHERE rp.roleId = :roleId
    """
  )
  fun observePermissionCodesForRole(roleId: Long): Flow<List<String>>

  @Query(
    """
    SELECT p.code FROM permissions p
    INNER JOIN role_permissions rp ON p.id = rp.permissionId
    WHERE rp.roleId = :roleId
    """
  )
  suspend fun getPermissionCodesForRole(roleId: Long): List<String>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertRolePermission(crossRef: RolePermissionCrossRef)

  @Query("DELETE FROM role_permissions WHERE roleId = :roleId")
  suspend fun clearPermissionsForRole(roleId: Long)

  // Users
  @Query("SELECT * FROM app_users ORDER BY fullName ASC")
  fun observeUsers(): Flow<List<AppUser>>

  @Query("SELECT * FROM app_users ORDER BY id ASC")
  suspend fun getAllUsers(): List<AppUser>

  @Query("SELECT COUNT(*) FROM app_users")
  suspend fun getUserCount(): Int

  @Query("SELECT * FROM app_users WHERE username = :username COLLATE NOCASE LIMIT 1")
  suspend fun getUserByUsername(username: String): AppUser?

  @Query("SELECT * FROM app_users WHERE id = :id")
  suspend fun getUserById(id: Long): AppUser?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertUser(user: AppUser): Long

  @Update
  suspend fun updateUser(user: AppUser)

  @Query("DELETE FROM app_users WHERE id = :id")
  suspend fun deleteUserById(id: Long)

  // Activity Log
  @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT :limit")
  fun observeRecentActivities(limit: Int = 30): Flow<List<ActivityLog>>

  @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC")
  suspend fun getAllActivityLogs(): List<ActivityLog>

  @Insert
  suspend fun insertActivityLog(log: ActivityLog): Long

  // Notification Reminders
  @Query("SELECT * FROM notification_reminders ORDER BY isCompleted ASC, triggerAt ASC")
  fun observeReminders(): Flow<List<NotificationReminder>>

  @Query("SELECT * FROM notification_reminders")
  suspend fun getAllReminders(): List<NotificationReminder>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReminder(reminder: NotificationReminder): Long

  @Update
  suspend fun updateReminder(reminder: NotificationReminder)

  @Query("UPDATE notification_reminders SET isCompleted = :completed, updatedAt = :updatedAt WHERE id = :id")
  suspend fun setReminderCompleted(id: Long, completed: Boolean, updatedAt: Long = System.currentTimeMillis())

  @Query("UPDATE notification_reminders SET isTriggered = 1, updatedAt = :updatedAt WHERE id = :id")
  suspend fun markReminderTriggered(id: Long, updatedAt: Long = System.currentTimeMillis())

  @Query("DELETE FROM notification_reminders WHERE id = :id")
  suspend fun deleteReminderById(id: Long)
}
