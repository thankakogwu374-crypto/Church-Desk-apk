package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.CoreDao
import com.example.data.local.dao.MembershipDao
import com.example.data.local.dao.MinistryDao
import com.example.data.local.dao.OperationsDao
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
import com.example.domain.model.PermissionCode

@Database(
  entities = [
    ChurchProfile::class,
    RoleEntity::class,
    PermissionEntity::class,
    RolePermissionCrossRef::class,
    AppUser::class,
    MembershipCategoryEntity::class,
    Department::class,
    DepartmentActivity::class,
    Member::class,
    MemberHistory::class,
    WorkerAssignment::class,
    AttendanceSession::class,
    AttendanceRecord::class,
    Visitor::class,
    FollowUp::class,
    FinancialTransaction::class,
    Event::class,
    EventAttendance::class,
    Asset::class,
    MaintenanceRecord::class,
    NotificationReminder::class,
    ActivityLog::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class ChurchDeskDatabase : RoomDatabase() {
  abstract fun coreDao(): CoreDao
  abstract fun membershipDao(): MembershipDao
  abstract fun ministryDao(): MinistryDao
  abstract fun operationsDao(): OperationsDao

  companion object {
    const val DB_NAME = "churchdesk.db"

    // Forward-compatible migration scaffold for future schema upgrades without data loss
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        // Reserved for v2 schema evolutions
      }
    }

    fun build(context: Context): ChurchDeskDatabase {
      return Room.databaseBuilder(
        context.applicationContext,
        ChurchDeskDatabase::class.java,
        DB_NAME,
      )
        .addMigrations(MIGRATION_1_2)
        .build()
    }

    suspend fun ensureSeeded(db: ChurchDeskDatabase) {
      val coreDao = db.coreDao()
      val membershipDao = db.membershipDao()

      if (coreDao.getChurchProfile() == null) {
        coreDao.upsertChurchProfile(
          ChurchProfile(
            id = 1L,
            churchName = "Grace Sanctuary Assembly",
            currencyCode = "NGN",
            currencySymbol = "₦",
            dateFormat = "dd MMM yyyy",
          )
        )
      }

      // Seed Permissions
      val existingPerms = coreDao.getAllPermissions().associateBy { it.code }.toMutableMap()
      PermissionCode.entries.forEach { perm ->
        if (!existingPerms.containsKey(perm.name)) {
          val id = coreDao.insertPermission(
            PermissionEntity(
              code = perm.name,
              label = perm.label,
              module = perm.module,
              description = perm.description,
            )
          )
          existingPerms[perm.name] = PermissionEntity(
            id = id,
            code = perm.name,
            label = perm.label,
            module = perm.module,
            description = perm.description,
          )
        }
      }

      // Seed Default Roles if empty
      if (coreDao.getAllRoles().isEmpty()) {
        val roleDefs = listOf(
          Triple("Super Administrator", "Full control over all church modules, finances, users, and backups", PermissionCode.entries.toList()),
          Triple(
            "Pastor",
            "Pastoral oversight, confidential notes, membership, attendance, follow-up, and financial review",
            listOf(
              PermissionCode.MEMBERS_VIEW, PermissionCode.MEMBERS_MANAGE,
              PermissionCode.ATTENDANCE_VIEW, PermissionCode.ATTENDANCE_MANAGE,
              PermissionCode.DEPARTMENTS_VIEW, PermissionCode.DEPARTMENTS_MANAGE,
              PermissionCode.FINANCE_VIEW,
              PermissionCode.FOLLOWUP_VIEW, PermissionCode.FOLLOWUP_MANAGE,
              PermissionCode.PASTORAL_NOTES_VIEW, PermissionCode.PASTORAL_NOTES_MANAGE,
              PermissionCode.EVENTS_VIEW, PermissionCode.EVENTS_MANAGE,
              PermissionCode.INVENTORY_VIEW, PermissionCode.REPORTS_EXPORT,
            ),
          ),
          Triple(
            "Church Administrator",
            "Day-to-day administration, operations, scheduling, inventory, and reporting",
            listOf(
              PermissionCode.MEMBERS_VIEW, PermissionCode.MEMBERS_MANAGE,
              PermissionCode.ATTENDANCE_VIEW, PermissionCode.ATTENDANCE_MANAGE,
              PermissionCode.DEPARTMENTS_VIEW, PermissionCode.DEPARTMENTS_MANAGE,
              PermissionCode.FINANCE_VIEW, PermissionCode.FINANCE_MANAGE,
              PermissionCode.FOLLOWUP_VIEW, PermissionCode.FOLLOWUP_MANAGE,
              PermissionCode.PASTORAL_NOTES_VIEW,
              PermissionCode.EVENTS_VIEW, PermissionCode.EVENTS_MANAGE,
              PermissionCode.INVENTORY_VIEW, PermissionCode.INVENTORY_MANAGE,
              PermissionCode.REPORTS_EXPORT, PermissionCode.ADMIN_BACKUP, PermissionCode.ADMIN_SETTINGS,
            ),
          ),
          Triple(
            "Financial Secretary",
            "Manage tithes, offerings, donations, expenses, and financial reports",
            listOf(
              PermissionCode.MEMBERS_VIEW,
              PermissionCode.FINANCE_VIEW, PermissionCode.FINANCE_MANAGE,
              PermissionCode.EVENTS_VIEW,
              PermissionCode.INVENTORY_VIEW,
              PermissionCode.REPORTS_EXPORT,
            ),
          ),
          Triple(
            "Department Leader",
            "Lead church departments, coordinate workers, record attendance, and plan events",
            listOf(
              PermissionCode.MEMBERS_VIEW,
              PermissionCode.ATTENDANCE_VIEW, PermissionCode.ATTENDANCE_MANAGE,
              PermissionCode.DEPARTMENTS_VIEW, PermissionCode.DEPARTMENTS_MANAGE,
              PermissionCode.FOLLOWUP_VIEW, PermissionCode.FOLLOWUP_MANAGE,
              PermissionCode.EVENTS_VIEW, PermissionCode.EVENTS_MANAGE,
              PermissionCode.INVENTORY_VIEW,
            ),
          ),
          Triple(
            "General Worker",
            "Record attendance, view directory, events, and basic follow-up assignments",
            listOf(
              PermissionCode.MEMBERS_VIEW,
              PermissionCode.ATTENDANCE_VIEW, PermissionCode.ATTENDANCE_MANAGE,
              PermissionCode.DEPARTMENTS_VIEW,
              PermissionCode.FOLLOWUP_VIEW, PermissionCode.FOLLOWUP_MANAGE,
              PermissionCode.EVENTS_VIEW,
            ),
          ),
        )

        roleDefs.forEach { (name, desc, perms) ->
          val roleId = coreDao.insertRole(RoleEntity(name = name, description = desc, isSystemRole = true))
          perms.forEach { p ->
            existingPerms[p.name]?.let { permEntity ->
              coreDao.insertRolePermission(RolePermissionCrossRef(roleId = roleId, permissionId = permEntity.id))
            }
          }
        }
      }

      // Seed Default Membership Categories
      if (membershipDao.getAllMembershipCategories().isEmpty()) {
        listOf("New convert", "First timer", "Regular member", "Worker", "Leader", "Pastor").forEach { cat ->
          membershipDao.insertMembershipCategory(MembershipCategoryEntity(name = cat, isDefault = true))
        }
      }

      // Seed Default Departments
      if (membershipDao.getAllDepartments().isEmpty()) {
        listOf(
          "Choir" to "Sanctuary music, worship leading, and choir rehearsals",
          "Ushering" to "Sanctuary hospitality, seating order, and offering collection",
          "Media" to "Projection, livestreaming, photography, and church announcements",
          "Protocol" to "Guest reception, pastoral care logistics, and VIP coordination",
          "Prayer" to "Intercessory ministry, vigils, and prayer chain coordination",
          "Technical" to "Sound engineering, lighting, power, and stage setup",
          "Welfare" to "Benevolence, hospital visits, and community support",
          "Evangelism" to "Outreach, soul winning, and community missions",
          "Follow-up" to "New convert assimilation and first-timer care",
          "Children's department" to "Sunday school, children church care, and safety",
        ).forEach { (name, desc) ->
          membershipDao.insertDepartment(
            Department(
              name = name,
              description = desc,
              isDefault = true,
              isActive = true,
            )
          )
        }
      }
    }
  }
}
