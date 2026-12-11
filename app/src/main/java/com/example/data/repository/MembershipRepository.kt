package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ChurchDeskDatabase
import com.example.data.local.entity.ActivityLog
import com.example.data.local.entity.Department
import com.example.data.local.entity.DepartmentActivity
import com.example.data.local.entity.Member
import com.example.data.local.entity.MemberHistory
import com.example.data.local.entity.MembershipCategoryEntity
import com.example.data.local.entity.WorkerAssignment
import kotlinx.coroutines.flow.Flow

class MembershipRepository(private val db: ChurchDeskDatabase) {
  private val membershipDao = db.membershipDao()
  private val coreDao = db.coreDao()

  val allMembers: Flow<List<Member>> = membershipDao.observeAllMembers()
  val activeDirectoryMembers: Flow<List<Member>> = membershipDao.observeActiveDirectoryMembers()
  val categories: Flow<List<MembershipCategoryEntity>> = membershipDao.observeMembershipCategories()
  val departments: Flow<List<Department>> = membershipDao.observeDepartments()
  val workers: Flow<List<WorkerAssignment>> = membershipDao.observeWorkerAssignments()
  val departmentActivities: Flow<List<DepartmentActivity>> = membershipDao.observeAllDepartmentActivities()

  fun observeMember(id: Long): Flow<Member?> = membershipDao.observeMemberById(id)
  fun observeMemberHistory(memberId: Long): Flow<List<MemberHistory>> = membershipDao.observeMemberHistory(memberId)

  suspend fun saveMember(member: Member, actorName: String): Result<Long> = runCatching {
    require(member.fullName.isNotBlank()) { "Member full name is required." }
    require(member.phoneNumber.isNotBlank()) { "Phone number is required." }
    val now = System.currentTimeMillis()

    db.withTransaction {
      if (member.id == 0L) {
        val insertedId = membershipDao.insertMember(member.copy(createdAt = now, updatedAt = now))
        membershipDao.insertMemberHistory(
          MemberHistory(
            memberId = insertedId,
            changeTitle = "Registered",
            details = "Joined as ${member.category} (${member.status})",
            recordedAt = now,
          )
        )
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Registered Member",
            module = "Membership",
            entityType = "Member",
            entityId = insertedId,
            details = member.fullName.trim(),
          )
        )
        insertedId
      } else {
        val prev = membershipDao.getMemberById(member.id)
        membershipDao.updateMember(member.copy(updatedAt = now))
        val changes = buildList {
          if (prev != null && prev.status != member.status) add("Status: ${prev.status} -> ${member.status}")
          if (prev != null && prev.category != member.category) add("Category: ${prev.category} -> ${member.category}")
          if (prev != null && prev.departmentId != member.departmentId) add("Department updated")
        }.joinToString(", ").ifBlank { "Profile details updated" }
        membershipDao.insertMemberHistory(
          MemberHistory(
            memberId = member.id,
            changeTitle = "Profile Updated",
            details = changes,
            recordedAt = now,
          )
        )
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Updated Member",
            module = "Membership",
            entityType = "Member",
            entityId = member.id,
            details = member.fullName.trim(),
          )
        )
        member.id
      }
    }
  }

  suspend fun archiveMember(memberId: Long, archived: Boolean, actorName: String) {
    db.withTransaction {
      val member = membershipDao.getMemberById(memberId)
      membershipDao.setMemberArchived(memberId, archived)
      membershipDao.insertMemberHistory(
        MemberHistory(
          memberId = memberId,
          changeTitle = if (archived) "Archived" else "Restored from Archive",
          details = if (archived) "Moved to archived records" else "Restored to active directory",
        )
      )
      coreDao.insertActivityLog(
        ActivityLog(
          actorName = actorName,
          action = if (archived) "Archived Member" else "Restored Member",
          module = "Membership",
          entityType = "Member",
          entityId = memberId,
          details = member?.fullName.orEmpty(),
        )
      )
    }
  }

  suspend fun deleteMember(memberId: Long, actorName: String) {
    db.withTransaction {
      val member = membershipDao.getMemberById(memberId)
      membershipDao.deleteMemberById(memberId)
      coreDao.insertActivityLog(
        ActivityLog(
          actorName = actorName,
          action = "Deleted Member",
          module = "Membership",
          entityType = "Member",
          entityId = memberId,
          details = member?.fullName.orEmpty(),
        )
      )
    }
  }

  suspend fun addMembershipCategory(name: String, actorName: String): Result<Unit> = runCatching {
    val trimmed = name.trim()
    require(trimmed.isNotBlank()) { "Category name cannot be empty." }
    membershipDao.insertMembershipCategory(MembershipCategoryEntity(name = trimmed, isDefault = false))
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Added Membership Category",
        module = "Membership",
        entityType = "MembershipCategory",
        details = trimmed,
      )
    )
  }

  suspend fun deleteCustomCategory(categoryId: Long) {
    membershipDao.deleteCustomMembershipCategory(categoryId)
  }

  // Departments
  suspend fun saveDepartment(department: Department, actorName: String): Result<Long> = runCatching {
    require(department.name.isNotBlank()) { "Department name is required." }
    val now = System.currentTimeMillis()
    db.withTransaction {
      if (department.id == 0L) {
        val id = membershipDao.insertDepartment(department.copy(name = department.name.trim(), createdAt = now, updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Created Department",
            module = "Departments",
            entityType = "Department",
            entityId = id,
            details = department.name.trim(),
          )
        )
        id
      } else {
        membershipDao.updateDepartment(department.copy(name = department.name.trim(), updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Updated Department",
            module = "Departments",
            entityType = "Department",
            entityId = department.id,
            details = department.name.trim(),
          )
        )
        department.id
      }
    }
  }

  suspend fun deleteDepartment(departmentId: Long, actorName: String) {
    db.withTransaction {
      val dept = membershipDao.getDepartmentById(departmentId)
      membershipDao.deleteDepartmentById(departmentId)
      coreDao.insertActivityLog(
        ActivityLog(
          actorName = actorName,
          action = "Deleted Department",
          module = "Departments",
          entityType = "Department",
          entityId = departmentId,
          details = dept?.name.orEmpty(),
        )
      )
    }
  }

  // Workers
  suspend fun saveWorkerAssignment(worker: WorkerAssignment, actorName: String): Result<Long> = runCatching {
    val now = System.currentTimeMillis()
    db.withTransaction {
      val member = membershipDao.getMemberById(worker.memberId)
      val dept = membershipDao.getDepartmentById(worker.departmentId)
      if (worker.id == 0L) {
        val id = membershipDao.insertWorkerAssignment(worker.copy(createdAt = now, updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Added Department Worker",
            module = "Departments",
            entityType = "WorkerAssignment",
            entityId = id,
            details = "${member?.fullName ?: "Member"} -> ${dept?.name ?: "Department"}",
          )
        )
        id
      } else {
        membershipDao.updateWorkerAssignment(worker.copy(updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Updated Worker Assignment",
            module = "Departments",
            entityType = "WorkerAssignment",
            entityId = worker.id,
            details = "${member?.fullName ?: "Member"} (${worker.status})",
          )
        )
        worker.id
      }
    }
  }

  suspend fun markWorkerAttendance(workerId: Long, actorName: String) {
    db.withTransaction {
      membershipDao.incrementWorkerAttendance(workerId)
      val worker = membershipDao.getWorkerAssignmentById(workerId)
      val member = worker?.let { membershipDao.getMemberById(it.memberId) }
      coreDao.insertActivityLog(
        ActivityLog(
          actorName = actorName,
          action = "Recorded Worker Attendance",
          module = "Departments",
          entityType = "WorkerAssignment",
          entityId = workerId,
          details = member?.fullName.orEmpty(),
        )
      )
    }
  }

  suspend fun deleteWorkerAssignment(workerId: Long, actorName: String) {
    membershipDao.deleteWorkerAssignmentById(workerId)
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Removed Worker Assignment",
        module = "Departments",
        entityType = "WorkerAssignment",
        entityId = workerId,
      )
    )
  }

  // Department Activities
  suspend fun saveDepartmentActivity(activity: DepartmentActivity, actorName: String): Result<Long> = runCatching {
    require(activity.title.isNotBlank()) { "Activity title is required." }
    val now = System.currentTimeMillis()
    val id = if (activity.id == 0L) {
      membershipDao.insertDepartmentActivity(activity.copy(createdAt = now, updatedAt = now))
    } else {
      membershipDao.updateDepartmentActivity(activity.copy(updatedAt = now))
      activity.id
    }
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Saved Department Activity",
        module = "Departments",
        entityType = "DepartmentActivity",
        entityId = id,
        details = activity.title.trim(),
      )
    )
    id
  }

  suspend fun deleteDepartmentActivity(id: Long) {
    membershipDao.deleteDepartmentActivityById(id)
  }
}
