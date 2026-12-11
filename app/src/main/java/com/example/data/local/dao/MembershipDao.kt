package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.Department
import com.example.data.local.entity.DepartmentActivity
import com.example.data.local.entity.Member
import com.example.data.local.entity.MemberHistory
import com.example.data.local.entity.MembershipCategoryEntity
import com.example.data.local.entity.WorkerAssignment
import kotlinx.coroutines.flow.Flow

@Dao
interface MembershipDao {
  // Members
  @Query("SELECT * FROM members ORDER BY fullName ASC")
  fun observeAllMembers(): Flow<List<Member>>

  @Query("SELECT * FROM members WHERE isArchived = 0 ORDER BY fullName ASC")
  fun observeActiveDirectoryMembers(): Flow<List<Member>>

  @Query("SELECT * FROM members ORDER BY id ASC")
  suspend fun getAllMembers(): List<Member>

  @Query("SELECT * FROM members WHERE id = :id")
  fun observeMemberById(id: Long): Flow<Member?>

  @Query("SELECT * FROM members WHERE id = :id")
  suspend fun getMemberById(id: Long): Member?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMember(member: Member): Long

  @Update
  suspend fun updateMember(member: Member)

  @Query("UPDATE members SET isArchived = :archived, updatedAt = :updatedAt WHERE id = :id")
  suspend fun setMemberArchived(id: Long, archived: Boolean, updatedAt: Long = System.currentTimeMillis())

  @Query("DELETE FROM members WHERE id = :id")
  suspend fun deleteMemberById(id: Long)

  // Membership Categories
  @Query("SELECT * FROM membership_categories ORDER BY isDefault DESC, name ASC")
  fun observeMembershipCategories(): Flow<List<MembershipCategoryEntity>>

  @Query("SELECT * FROM membership_categories")
  suspend fun getAllMembershipCategories(): List<MembershipCategoryEntity>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertMembershipCategory(category: MembershipCategoryEntity): Long

  @Query("DELETE FROM membership_categories WHERE id = :id AND isDefault = 0")
  suspend fun deleteCustomMembershipCategory(id: Long)

  // Member History
  @Query("SELECT * FROM member_history WHERE memberId = :memberId ORDER BY recordedAt DESC")
  fun observeMemberHistory(memberId: Long): Flow<List<MemberHistory>>

  @Query("SELECT * FROM member_history")
  suspend fun getAllMemberHistory(): List<MemberHistory>

  @Insert
  suspend fun insertMemberHistory(history: MemberHistory): Long

  // Departments
  @Query("SELECT * FROM departments ORDER BY isDefault DESC, name ASC")
  fun observeDepartments(): Flow<List<Department>>

  @Query("SELECT * FROM departments ORDER BY name ASC")
  suspend fun getAllDepartments(): List<Department>

  @Query("SELECT * FROM departments WHERE id = :id")
  suspend fun getDepartmentById(id: Long): Department?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertDepartment(department: Department): Long

  @Update
  suspend fun updateDepartment(department: Department)

  @Query("DELETE FROM departments WHERE id = :id")
  suspend fun deleteDepartmentById(id: Long)

  // Department Activities
  @Query("SELECT * FROM department_activities WHERE departmentId = :departmentId ORDER BY activityDate DESC")
  fun observeDepartmentActivities(departmentId: Long): Flow<List<DepartmentActivity>>

  @Query("SELECT * FROM department_activities ORDER BY activityDate DESC")
  fun observeAllDepartmentActivities(): Flow<List<DepartmentActivity>>

  @Query("SELECT * FROM department_activities")
  suspend fun getAllDepartmentActivities(): List<DepartmentActivity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDepartmentActivity(activity: DepartmentActivity): Long

  @Update
  suspend fun updateDepartmentActivity(activity: DepartmentActivity)

  @Query("DELETE FROM department_activities WHERE id = :id")
  suspend fun deleteDepartmentActivityById(id: Long)

  // Worker Assignments
  @Query("SELECT * FROM worker_assignments ORDER BY assignedDate DESC")
  fun observeWorkerAssignments(): Flow<List<WorkerAssignment>>

  @Query("SELECT * FROM worker_assignments WHERE departmentId = :departmentId ORDER BY roleTitle ASC")
  fun observeWorkersByDepartment(departmentId: Long): Flow<List<WorkerAssignment>>

  @Query("SELECT * FROM worker_assignments")
  suspend fun getAllWorkerAssignments(): List<WorkerAssignment>

  @Query("SELECT * FROM worker_assignments WHERE id = :id")
  suspend fun getWorkerAssignmentById(id: Long): WorkerAssignment?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWorkerAssignment(worker: WorkerAssignment): Long

  @Update
  suspend fun updateWorkerAssignment(worker: WorkerAssignment)

  @Query(
    """
    UPDATE worker_assignments
    SET attendanceCount = attendanceCount + 1, lastAttendedAt = :timestamp, updatedAt = :timestamp
    WHERE id = :workerId
    """
  )
  suspend fun incrementWorkerAttendance(workerId: Long, timestamp: Long = System.currentTimeMillis())

  @Query("DELETE FROM worker_assignments WHERE id = :id")
  suspend fun deleteWorkerAssignmentById(id: Long)
}
