package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "church_profile")
data class ChurchProfile(
  @PrimaryKey val id: Long = 1L,
  val churchName: String,
  val logoUri: String? = null,
  val address: String = "",
  val phone: String = "",
  val email: String = "",
  val pastorName: String = "",
  val currencyCode: String = "NGN",
  val currencySymbol: String = "₦",
  val dateFormat: String = "dd MMM yyyy",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "roles",
  indices = [Index(value = ["name"], unique = true)],
)
data class RoleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val description: String,
  val isSystemRole: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "permissions",
  indices = [Index(value = ["code"], unique = true)],
)
data class PermissionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val code: String,
  val label: String,
  val module: String,
  val description: String,
)

@Serializable
@Entity(
  tableName = "role_permissions",
  primaryKeys = ["roleId", "permissionId"],
  foreignKeys = [
    ForeignKey(
      entity = RoleEntity::class,
      parentColumns = ["id"],
      childColumns = ["roleId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PermissionEntity::class,
      parentColumns = ["id"],
      childColumns = ["permissionId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index("roleId"), Index("permissionId")],
)
data class RolePermissionCrossRef(
  val roleId: Long,
  val permissionId: Long,
)

@Serializable
@Entity(
  tableName = "app_users",
  foreignKeys = [
    ForeignKey(
      entity = RoleEntity::class,
      parentColumns = ["id"],
      childColumns = ["roleId"],
      onDelete = ForeignKey.RESTRICT,
    )
  ],
  indices = [Index(value = ["username"], unique = true), Index("roleId")],
)
data class AppUser(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val fullName: String,
  val username: String,
  val email: String = "",
  val roleId: Long,
  val passwordHash: String,
  val passwordSalt: String,
  val isBiometricEnabled: Boolean = false,
  val isActive: Boolean = true,
  val lastLoginAt: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "membership_categories",
  indices = [Index(value = ["name"], unique = true)],
)
data class MembershipCategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val isDefault: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "departments",
  indices = [Index(value = ["name"], unique = true)],
)
data class Department(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val description: String = "",
  val leaderMemberId: Long? = null,
  val leaderName: String = "",
  val meetingSchedule: String = "",
  val isDefault: Boolean = false,
  val isActive: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "department_activities",
  foreignKeys = [
    ForeignKey(
      entity = Department::class,
      parentColumns = ["id"],
      childColumns = ["departmentId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("departmentId"), Index("activityDate")],
)
data class DepartmentActivity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val departmentId: Long,
  val title: String,
  val description: String = "",
  val activityDate: Long,
  val status: String = "PLANNED",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "members",
  foreignKeys = [
    ForeignKey(
      entity = Department::class,
      parentColumns = ["id"],
      childColumns = ["departmentId"],
      onDelete = ForeignKey.SET_NULL,
    )
  ],
  indices = [
    Index("fullName"),
    Index("phoneNumber"),
    Index("departmentId"),
    Index("category"),
    Index("status"),
    Index("isArchived"),
  ],
)
data class Member(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val fullName: String,
  val photoUri: String? = null,
  val phoneNumber: String,
  val email: String = "",
  val gender: String = "MALE",
  val dateOfBirth: Long? = null,
  val address: String = "",
  val dateJoined: Long = System.currentTimeMillis(),
  val category: String = "Regular member",
  val departmentId: Long? = null,
  val status: String = "ACTIVE",
  val emergencyContact: String = "",
  val notes: String = "",
  val isArchived: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "member_history",
  foreignKeys = [
    ForeignKey(
      entity = Member::class,
      parentColumns = ["id"],
      childColumns = ["memberId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("memberId"), Index("recordedAt")],
)
data class MemberHistory(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val memberId: Long,
  val changeTitle: String,
  val details: String,
  val recordedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "worker_assignments",
  foreignKeys = [
    ForeignKey(
      entity = Member::class,
      parentColumns = ["id"],
      childColumns = ["memberId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = Department::class,
      parentColumns = ["id"],
      childColumns = ["departmentId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index("memberId"), Index("departmentId"), Index("status")],
)
data class WorkerAssignment(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val memberId: Long,
  val departmentId: Long,
  val roleTitle: String = "Worker",
  val responsibilities: String = "",
  val status: String = "ACTIVE",
  val attendanceCount: Int = 0,
  val lastAttendedAt: Long? = null,
  val assignedDate: Long = System.currentTimeMillis(),
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "attendance_sessions",
  indices = [Index("serviceDate"), Index("serviceType")],
)
data class AttendanceSession(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val serviceType: String = "SUNDAY_SERVICE",
  val customServiceType: String = "",
  val serviceDate: Long,
  val visitorCount: Int = 0,
  val menCount: Int = 0,
  val womenCount: Int = 0,
  val childrenCount: Int = 0,
  val notes: String = "",
  val createdByUserId: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "attendance_records",
  foreignKeys = [
    ForeignKey(
      entity = AttendanceSession::class,
      parentColumns = ["id"],
      childColumns = ["sessionId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = Member::class,
      parentColumns = ["id"],
      childColumns = ["memberId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["sessionId", "memberId"], unique = true),
    Index("memberId"),
    Index("status"),
  ],
)
data class AttendanceRecord(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val sessionId: Long,
  val memberId: Long,
  val status: String = "PRESENT",
  val remarks: String = "",
  val recordedAt: Long = System.currentTimeMillis(),
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "visitors",
  indices = [Index("fullName"), Index("visitDate"), Index("followUpStatus")],
)
data class Visitor(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val fullName: String,
  val phone: String,
  val email: String = "",
  val gender: String = "MALE",
  val address: String = "",
  val visitDate: Long = System.currentTimeMillis(),
  val serviceAttended: String = "Sunday Service",
  val invitedBy: String = "",
  val prayerRequest: String = "",
  val followUpStatus: String = "PENDING",
  val convertedMemberId: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "follow_ups",
  foreignKeys = [
    ForeignKey(
      entity = Visitor::class,
      parentColumns = ["id"],
      childColumns = ["visitorId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = Member::class,
      parentColumns = ["id"],
      childColumns = ["memberId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index("visitorId"), Index("memberId"), Index("status"), Index("nextFollowUpDate")],
)
data class FollowUp(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val visitorId: Long? = null,
  val memberId: Long? = null,
  val subjectName: String,
  val subjectPhone: String = "",
  val assignedToUserId: Long? = null,
  val assignedToName: String = "",
  val followUpDate: Long = System.currentTimeMillis(),
  val nextFollowUpDate: Long? = null,
  val contactMethod: String = "Phone Call",
  val contactAttempts: Int = 1,
  val status: String = "PENDING",
  val pastoralNotes: String = "",
  val outcomeSummary: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "financial_transactions",
  indices = [Index("type"), Index("category"), Index("transactionDate")],
)
data class FinancialTransaction(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val type: String,
  val category: String,
  val amountMinor: Long,
  val description: String = "",
  val transactionDate: Long = System.currentTimeMillis(),
  val paymentMethod: String = "CASH",
  val referenceNumber: String = "",
  val recordedByUserId: Long? = null,
  val recordedByName: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "events",
  foreignKeys = [
    ForeignKey(
      entity = Department::class,
      parentColumns = ["id"],
      childColumns = ["departmentId"],
      onDelete = ForeignKey.SET_NULL,
    )
  ],
  indices = [Index("title"), Index("startDateTime"), Index("status"), Index("departmentId")],
)
data class Event(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val description: String = "",
  val startDateTime: Long,
  val endDateTime: Long? = null,
  val venue: String = "Main Sanctuary",
  val category: String = "WORSHIP",
  val departmentId: Long? = null,
  val status: String = "UPCOMING",
  val expectedAttendance: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "event_attendance",
  foreignKeys = [
    ForeignKey(
      entity = Event::class,
      parentColumns = ["id"],
      childColumns = ["eventId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = Member::class,
      parentColumns = ["id"],
      childColumns = ["memberId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index("eventId"), Index("memberId")],
)
data class EventAttendance(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val eventId: Long,
  val memberId: Long? = null,
  val attendeeName: String,
  val phone: String = "",
  val isVisitor: Boolean = false,
  val checkedInAt: Long = System.currentTimeMillis(),
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "assets",
  foreignKeys = [
    ForeignKey(
      entity = Department::class,
      parentColumns = ["id"],
      childColumns = ["departmentId"],
      onDelete = ForeignKey.SET_NULL,
    )
  ],
  indices = [Index("name"), Index("category"), Index("status"), Index("departmentId")],
)
data class Asset(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val category: String = "OTHER",
  val quantity: Int = 1,
  val purchaseDate: Long? = null,
  val purchaseCostMinor: Long = 0L,
  val condition: String = "GOOD",
  val location: String = "Main Sanctuary",
  val departmentId: Long? = null,
  val status: String = "ACTIVE",
  val serialNumber: String = "",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "maintenance_records",
  foreignKeys = [
    ForeignKey(
      entity = Asset::class,
      parentColumns = ["id"],
      childColumns = ["assetId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("assetId"), Index("maintenanceDate")],
)
data class MaintenanceRecord(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val assetId: Long,
  val maintenanceDate: Long = System.currentTimeMillis(),
  val description: String,
  val costMinor: Long = 0L,
  val performedBy: String = "",
  val nextMaintenanceDate: Long? = null,
  val status: String = "COMPLETED",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "notification_reminders",
  indices = [Index("reminderType"), Index("triggerAt"), Index("isCompleted")],
)
data class NotificationReminder(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val message: String,
  val reminderType: String = "ADMIN_TASK",
  val relatedEntityId: Long? = null,
  val triggerAt: Long = System.currentTimeMillis(),
  val isCompleted: Boolean = false,
  val isTriggered: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "activity_logs",
  indices = [Index("timestamp"), Index("module")],
)
data class ActivityLog(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val userId: Long? = null,
  val actorName: String = "System",
  val action: String,
  val module: String,
  val entityType: String = "",
  val entityId: Long? = null,
  val details: String = "",
  val timestamp: Long = System.currentTimeMillis(),
)
