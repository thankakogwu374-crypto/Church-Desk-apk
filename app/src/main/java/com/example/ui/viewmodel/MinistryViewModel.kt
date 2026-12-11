package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.AttendanceRecord
import com.example.data.local.entity.AttendanceSession
import com.example.data.local.entity.Department
import com.example.data.local.entity.DepartmentActivity
import com.example.data.local.entity.Event
import com.example.data.local.entity.EventAttendance
import com.example.data.local.entity.FollowUp
import com.example.data.local.entity.Member
import com.example.data.local.entity.MemberHistory
import com.example.data.local.entity.MembershipCategoryEntity
import com.example.data.local.entity.Visitor
import com.example.data.local.entity.WorkerAssignment
import com.example.di.AppContainer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DecliningAttendanceMember(
  val member: Member,
  val recentAbsences: Int,
  val attendanceRatePercent: Int,
)

class MinistryViewModel(private val container: AppContainer) : ViewModel() {
  private val membershipRepo = container.membershipRepository
  private val ministryRepo = container.ministryRepository
  private val sessionManager = container.sessionManager

  val allMembers: StateFlow<List<Member>> = membershipRepo.allMembers
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val categories: StateFlow<List<MembershipCategoryEntity>> = membershipRepo.categories
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val departments: StateFlow<List<Department>> = membershipRepo.departments
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val workers: StateFlow<List<WorkerAssignment>> = membershipRepo.workers
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val departmentActivities: StateFlow<List<DepartmentActivity>> = membershipRepo.departmentActivities
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val attendanceSessions: StateFlow<List<AttendanceSession>> = ministryRepo.attendanceSessions
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allAttendanceRecords: StateFlow<List<AttendanceRecord>> = ministryRepo.allAttendanceRecords
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val visitors: StateFlow<List<Visitor>> = ministryRepo.visitors
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val followUps: StateFlow<List<FollowUp>> = ministryRepo.followUps
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val events: StateFlow<List<Event>> = ministryRepo.events
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allEventAttendance: StateFlow<List<EventAttendance>> = ministryRepo.allEventAttendance
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val decliningAttendanceMembers: StateFlow<List<DecliningAttendanceMember>> = combine(
    allMembers,
    attendanceSessions,
    allAttendanceRecords,
  ) { members, sessions, records ->
    if (sessions.size < 2) {
      emptyList()
    } else {
      val recentSessionIds = sessions.take(4).map { it.id }.toSet()
      val activeMembers = members.filter { !it.isArchived && it.status == "ACTIVE" }
      activeMembers.mapNotNull { member ->
        val mRecords = records.filter { it.memberId == member.id && it.sessionId in recentSessionIds }
        if (mRecords.isEmpty()) return@mapNotNull null
        val present = mRecords.count { it.status == "PRESENT" }
        val absent = mRecords.count { it.status == "ABSENT" }
        val rate = (present * 100) / mRecords.size
        if (absent >= 2 || rate < 50) {
          DecliningAttendanceMember(member, absent, rate)
        } else {
          null
        }
      }.sortedBy { it.attendanceRatePercent }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _feedback = MutableStateFlow<String?>(null)
  val feedback: StateFlow<String?> = _feedback.asStateFlow()

  fun clearFeedback() {
    _feedback.value = null
  }

  private fun actor(): String = sessionManager.state.value.currentUser?.fullName ?: "Staff"

  fun observeMember(id: Long): Flow<Member?> = membershipRepo.observeMember(id)
  fun observeMemberHistory(id: Long): Flow<List<MemberHistory>> = membershipRepo.observeMemberHistory(id)
  fun observeRecordsForSession(sessionId: Long): Flow<List<AttendanceRecord>> =
    ministryRepo.observeRecordsForSession(sessionId)
  fun observeRecordsForMember(memberId: Long): Flow<List<AttendanceRecord>> =
    ministryRepo.observeRecordsForMember(memberId)
  fun observeAttendanceForEvent(eventId: Long): Flow<List<EventAttendance>> =
    ministryRepo.observeAttendanceForEvent(eventId)

  // Membership
  fun saveMember(member: Member, onSuccess: (Long) -> Unit = {}) {
    viewModelScope.launch {
      membershipRepo.saveMember(member, actor())
        .onSuccess { id ->
          _feedback.value = if (member.id == 0L) "Member registered successfully." else "Member profile updated."
          onSuccess(id)
        }
        .onFailure { _feedback.value = it.message ?: "Unable to save member." }
    }
  }

  fun archiveMember(memberId: Long, archived: Boolean) {
    viewModelScope.launch {
      membershipRepo.archiveMember(memberId, archived, actor())
      _feedback.value = if (archived) "Member archived." else "Member restored to directory."
    }
  }

  fun deleteMember(memberId: Long, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      membershipRepo.deleteMember(memberId, actor())
      _feedback.value = "Member record deleted."
      onDeleted()
    }
  }

  fun addMembershipCategory(name: String) {
    viewModelScope.launch {
      membershipRepo.addMembershipCategory(name, actor())
        .onSuccess { _feedback.value = "Category '$name' added." }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun deleteCustomCategory(categoryId: Long) {
    viewModelScope.launch {
      membershipRepo.deleteCustomCategory(categoryId)
      _feedback.value = "Custom category removed."
    }
  }

  // Departments & Workers
  fun saveDepartment(department: Department, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      membershipRepo.saveDepartment(department, actor())
        .onSuccess {
          _feedback.value = "Department saved."
          onSuccess()
        }
        .onFailure { _feedback.value = it.message ?: "Unable to save department (check duplicate name)." }
    }
  }

  fun deleteDepartment(departmentId: Long) {
    viewModelScope.launch {
      membershipRepo.deleteDepartment(departmentId, actor())
      _feedback.value = "Department removed."
    }
  }

  fun saveWorker(worker: WorkerAssignment, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      membershipRepo.saveWorkerAssignment(worker, actor())
        .onSuccess {
          _feedback.value = "Worker assignment saved."
          onSuccess()
        }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun markWorkerAttendance(workerId: Long) {
    viewModelScope.launch {
      membershipRepo.markWorkerAttendance(workerId, actor())
      _feedback.value = "Worker attendance logged."
    }
  }

  fun deleteWorker(workerId: Long) {
    viewModelScope.launch {
      membershipRepo.deleteWorkerAssignment(workerId, actor())
      _feedback.value = "Worker assignment removed."
    }
  }

  fun saveDepartmentActivity(activity: DepartmentActivity, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      membershipRepo.saveDepartmentActivity(activity, actor())
        .onSuccess {
          _feedback.value = "Department activity saved."
          onSuccess()
        }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun deleteDepartmentActivity(id: Long) {
    viewModelScope.launch {
      membershipRepo.deleteDepartmentActivity(id)
    }
  }

  // Attendance
  fun saveAttendanceSession(session: AttendanceSession, onSuccess: (Long) -> Unit = {}) {
    viewModelScope.launch {
      val uid = sessionManager.state.value.currentUser?.id
      ministryRepo.saveAttendanceSession(session.copy(createdByUserId = uid), actor())
        .onSuccess { id ->
          _feedback.value = "Attendance session saved."
          onSuccess(id)
        }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun deleteAttendanceSession(sessionId: Long) {
    viewModelScope.launch {
      ministryRepo.deleteAttendanceSession(sessionId, actor())
      _feedback.value = "Attendance session deleted."
    }
  }

  fun markMemberAttendance(sessionId: Long, memberId: Long, status: String, remarks: String = "") {
    viewModelScope.launch {
      ministryRepo.markMemberAttendance(sessionId, memberId, status, remarks, allowUpdateIfExists = true)
        .onFailure { _feedback.value = it.message }
    }
  }

  // Visitors & Follow-Up
  fun saveVisitor(visitor: Visitor, autoCreateFollowUp: Boolean = true, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      ministryRepo.saveVisitor(visitor, actor(), autoCreateFollowUp)
        .onSuccess {
          _feedback.value = "Visitor saved."
          onSuccess()
        }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun convertVisitorToMember(visitorId: Long, category: String, departmentId: Long?) {
    viewModelScope.launch {
      ministryRepo.convertVisitorToMember(visitorId, category, departmentId, actor())
        .onSuccess { _feedback.value = "Visitor converted to church member." }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun deleteVisitor(visitorId: Long) {
    viewModelScope.launch {
      ministryRepo.deleteVisitor(visitorId, actor())
      _feedback.value = "Visitor removed."
    }
  }

  fun saveFollowUp(followUp: FollowUp, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      ministryRepo.saveFollowUp(followUp, actor())
        .onSuccess {
          _feedback.value = "Follow-up updated."
          onSuccess()
        }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun deleteFollowUp(id: Long) {
    viewModelScope.launch {
      ministryRepo.deleteFollowUp(id)
      _feedback.value = "Follow-up entry deleted."
    }
  }

  // Events
  fun saveEvent(event: Event, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      ministryRepo.saveEvent(event, actor())
        .onSuccess {
          _feedback.value = "Event saved."
          onSuccess()
        }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun deleteEvent(eventId: Long) {
    viewModelScope.launch {
      ministryRepo.deleteEvent(eventId, actor())
      _feedback.value = "Event deleted."
    }
  }

  fun checkInEventAttendee(eventId: Long, memberId: Long?, name: String, phone: String, isVisitor: Boolean) {
    viewModelScope.launch {
      ministryRepo.recordEventCheckIn(eventId, memberId, name, phone, isVisitor)
        .onSuccess { _feedback.value = "$name checked in." }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun removeEventCheckIn(id: Long) {
    viewModelScope.launch {
      ministryRepo.removeEventCheckIn(id)
    }
  }
}
