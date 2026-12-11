package com.example.core.backup

import com.example.data.local.entity.ActivityLog
import com.example.data.local.entity.AppUser
import com.example.data.local.entity.Asset
import com.example.data.local.entity.AttendanceRecord
import com.example.data.local.entity.AttendanceSession
import com.example.data.local.entity.ChurchProfile
import com.example.data.local.entity.Department
import com.example.data.local.entity.DepartmentActivity
import com.example.data.local.entity.Event
import com.example.data.local.entity.EventAttendance
import com.example.data.local.entity.FinancialTransaction
import com.example.data.local.entity.FollowUp
import com.example.data.local.entity.MaintenanceRecord
import com.example.data.local.entity.Member
import com.example.data.local.entity.MemberHistory
import com.example.data.local.entity.MembershipCategoryEntity
import com.example.data.local.entity.NotificationReminder
import com.example.data.local.entity.PermissionEntity
import com.example.data.local.entity.RoleEntity
import com.example.data.local.entity.RolePermissionCrossRef
import com.example.data.local.entity.Visitor
import com.example.data.local.entity.WorkerAssignment
import kotlinx.serialization.Serializable

@Serializable
data class BackupManifest(
  val app: String = "ChurchDesk",
  val formatVersion: Int = 1,
  val dbVersion: Int = 1,
  val createdAt: Long = System.currentTimeMillis(),
  val churchName: String = "",
  val encrypted: Boolean = false,
  val checksumSha256: String = "",
  val memberCount: Int = 0,
  val transactionCount: Int = 0,
  val sessionCount: Int = 0,
  val departmentCount: Int = 0,
  val visitorCount: Int = 0,
  val eventCount: Int = 0,
  val assetCount: Int = 0,
)

@Serializable
data class BackupDataSnapshot(
  val churchProfile: ChurchProfile? = null,
  val roles: List<RoleEntity> = emptyList(),
  val permissions: List<PermissionEntity> = emptyList(),
  val rolePermissions: List<RolePermissionCrossRef> = emptyList(),
  val users: List<AppUser> = emptyList(),
  val membershipCategories: List<MembershipCategoryEntity> = emptyList(),
  val departments: List<Department> = emptyList(),
  val departmentActivities: List<DepartmentActivity> = emptyList(),
  val members: List<Member> = emptyList(),
  val memberHistory: List<MemberHistory> = emptyList(),
  val workerAssignments: List<WorkerAssignment> = emptyList(),
  val attendanceSessions: List<AttendanceSession> = emptyList(),
  val attendanceRecords: List<AttendanceRecord> = emptyList(),
  val visitors: List<Visitor> = emptyList(),
  val followUps: List<FollowUp> = emptyList(),
  val financialTransactions: List<FinancialTransaction> = emptyList(),
  val events: List<Event> = emptyList(),
  val eventAttendance: List<EventAttendance> = emptyList(),
  val assets: List<Asset> = emptyList(),
  val maintenanceRecords: List<MaintenanceRecord> = emptyList(),
  val notificationReminders: List<NotificationReminder> = emptyList(),
  val activityLogs: List<ActivityLog> = emptyList(),
  val attachmentFileMap: Map<String, String> = emptyMap(),
)
