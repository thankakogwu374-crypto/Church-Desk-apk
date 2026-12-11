package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ChurchDeskDatabase
import com.example.data.local.entity.ActivityLog
import com.example.data.local.entity.AttendanceRecord
import com.example.data.local.entity.AttendanceSession
import com.example.data.local.entity.Event
import com.example.data.local.entity.EventAttendance
import com.example.data.local.entity.FollowUp
import com.example.data.local.entity.Member
import com.example.data.local.entity.MemberHistory
import com.example.data.local.entity.Visitor
import kotlinx.coroutines.flow.Flow

class MinistryRepository(private val db: ChurchDeskDatabase) {
  private val ministryDao = db.ministryDao()
  private val membershipDao = db.membershipDao()
  private val coreDao = db.coreDao()

  val attendanceSessions: Flow<List<AttendanceSession>> = ministryDao.observeAttendanceSessions()
  val allAttendanceRecords: Flow<List<AttendanceRecord>> = ministryDao.observeAllAttendanceRecords()
  val visitors: Flow<List<Visitor>> = ministryDao.observeVisitors()
  val followUps: Flow<List<FollowUp>> = ministryDao.observeFollowUps()
  val events: Flow<List<Event>> = ministryDao.observeEvents()
  val allEventAttendance: Flow<List<EventAttendance>> = ministryDao.observeAllEventAttendance()

  fun observeRecordsForSession(sessionId: Long): Flow<List<AttendanceRecord>> =
    ministryDao.observeRecordsForSession(sessionId)

  fun observeRecordsForMember(memberId: Long): Flow<List<AttendanceRecord>> =
    ministryDao.observeRecordsForMember(memberId)

  fun observeAttendanceForEvent(eventId: Long): Flow<List<EventAttendance>> =
    ministryDao.observeAttendanceForEvent(eventId)

  // Attendance
  suspend fun saveAttendanceSession(session: AttendanceSession, actorName: String): Result<Long> = runCatching {
    require(session.title.isNotBlank()) { "Session title is required." }
    val now = System.currentTimeMillis()
    db.withTransaction {
      if (session.id == 0L) {
        val id = ministryDao.insertAttendanceSession(session.copy(createdAt = now, updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Created Attendance Session",
            module = "Attendance",
            entityType = "AttendanceSession",
            entityId = id,
            details = session.title.trim(),
          )
        )
        id
      } else {
        ministryDao.updateAttendanceSession(session.copy(updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Updated Attendance Session",
            module = "Attendance",
            entityType = "AttendanceSession",
            entityId = session.id,
            details = session.title.trim(),
          )
        )
        session.id
      }
    }
  }

  suspend fun deleteAttendanceSession(sessionId: Long, actorName: String) {
    val session = ministryDao.getAttendanceSessionById(sessionId)
    ministryDao.deleteAttendanceSessionById(sessionId)
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Deleted Attendance Session",
        module = "Attendance",
        entityType = "AttendanceSession",
        entityId = sessionId,
        details = session?.title.orEmpty(),
      )
    )
  }

  /**
   * Records or updates member attendance within a session while strictly preventing duplicate entries
   * via unique index and explicit lookup.
   */
  suspend fun markMemberAttendance(
    sessionId: Long,
    memberId: Long,
    status: String,
    remarks: String = "",
    allowUpdateIfExists: Boolean = true,
  ): Result<Boolean> = runCatching {
    val existing = ministryDao.getAttendanceRecord(sessionId, memberId)
    val now = System.currentTimeMillis()
    if (existing != null) {
      if (!allowUpdateIfExists) {
        error("Attendance already recorded for this member in this session.")
      }
      ministryDao.updateAttendanceRecord(
        existing.copy(status = status, remarks = remarks, recordedAt = now, updatedAt = now)
      )
      false
    } else {
      val inserted = ministryDao.insertAttendanceRecord(
        AttendanceRecord(
          sessionId = sessionId,
          memberId = memberId,
          status = status,
          remarks = remarks,
          recordedAt = now,
          createdAt = now,
          updatedAt = now,
        )
      )
      if (inserted == -1L) {
        error("Duplicate attendance entry prevented.")
      }
      true
    }
  }

  // Visitors & Follow-Up
  suspend fun saveVisitor(visitor: Visitor, actorName: String, autoCreateFollowUp: Boolean = true): Result<Long> = runCatching {
    require(visitor.fullName.isNotBlank()) { "Visitor name is required." }
    require(visitor.phone.isNotBlank()) { "Visitor phone number is required." }
    val now = System.currentTimeMillis()
    db.withTransaction {
      if (visitor.id == 0L) {
        val visitorId = ministryDao.insertVisitor(visitor.copy(createdAt = now, updatedAt = now))
        if (autoCreateFollowUp) {
          ministryDao.insertFollowUp(
            FollowUp(
              visitorId = visitorId,
              subjectName = visitor.fullName.trim(),
              subjectPhone = visitor.phone.trim(),
              assignedToName = actorName,
              followUpDate = now,
              nextFollowUpDate = now + 3L * 24 * 60 * 60 * 1000,
              status = visitor.followUpStatus,
              outcomeSummary = "Initial visitor registration from ${visitor.serviceAttended}",
              createdAt = now,
              updatedAt = now,
            )
          )
        }
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Registered Visitor",
            module = "Follow-Up",
            entityType = "Visitor",
            entityId = visitorId,
            details = visitor.fullName.trim(),
          )
        )
        visitorId
      } else {
        ministryDao.updateVisitor(visitor.copy(updatedAt = now))
        visitor.id
      }
    }
  }

  suspend fun convertVisitorToMember(visitorId: Long, category: String, departmentId: Long?, actorName: String): Result<Long> = runCatching {
    db.withTransaction {
      val visitor = ministryDao.getVisitorById(visitorId) ?: error("Visitor not found.")
      require(visitor.convertedMemberId == null) { "Visitor has already been converted to a member." }
      val now = System.currentTimeMillis()
      val memberId = membershipDao.insertMember(
        Member(
          fullName = visitor.fullName,
          phoneNumber = visitor.phone,
          email = visitor.email,
          gender = visitor.gender,
          address = visitor.address,
          dateJoined = now,
          category = category,
          departmentId = departmentId,
          status = "ACTIVE",
          notes = "Converted from first-time visitor (${visitor.serviceAttended})",
          createdAt = now,
          updatedAt = now,
        )
      )
      membershipDao.insertMemberHistory(
        MemberHistory(
          memberId = memberId,
          changeTitle = "Converted from Visitor",
          details = "Registered as $category",
          recordedAt = now,
        )
      )
      ministryDao.updateVisitor(
        visitor.copy(
          convertedMemberId = memberId,
          followUpStatus = "COMPLETED",
          updatedAt = now,
        )
      )
      coreDao.insertActivityLog(
        ActivityLog(
          actorName = actorName,
          action = "Converted Visitor to Member",
          module = "Follow-Up",
          entityType = "Member",
          entityId = memberId,
          details = visitor.fullName,
        )
      )
      memberId
    }
  }

  suspend fun deleteVisitor(visitorId: Long, actorName: String) {
    val visitor = ministryDao.getVisitorById(visitorId)
    ministryDao.deleteVisitorById(visitorId)
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Deleted Visitor",
        module = "Follow-Up",
        entityType = "Visitor",
        entityId = visitorId,
        details = visitor?.fullName.orEmpty(),
      )
    )
  }

  suspend fun saveFollowUp(followUp: FollowUp, actorName: String): Result<Long> = runCatching {
    require(followUp.subjectName.isNotBlank()) { "Person name is required." }
    val now = System.currentTimeMillis()
    db.withTransaction {
      val id = if (followUp.id == 0L) {
        ministryDao.insertFollowUp(followUp.copy(createdAt = now, updatedAt = now))
      } else {
        ministryDao.updateFollowUp(followUp.copy(updatedAt = now))
        followUp.id
      }
      if (followUp.visitorId != null) {
        ministryDao.getVisitorById(followUp.visitorId)?.let { v ->
          ministryDao.updateVisitor(v.copy(followUpStatus = followUp.status, updatedAt = now))
        }
      }
      coreDao.insertActivityLog(
        ActivityLog(
          actorName = actorName,
          action = "Updated Follow-Up",
          module = "Follow-Up",
          entityType = "FollowUp",
          entityId = id,
          details = "${followUp.subjectName} (${followUp.status})",
        )
      )
      id
    }
  }

  suspend fun deleteFollowUp(id: Long) {
    ministryDao.deleteFollowUpById(id)
  }

  // Events
  suspend fun saveEvent(event: Event, actorName: String): Result<Long> = runCatching {
    require(event.title.isNotBlank()) { "Event title is required." }
    val now = System.currentTimeMillis()
    db.withTransaction {
      if (event.id == 0L) {
        val id = ministryDao.insertEvent(event.copy(createdAt = now, updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Created Event",
            module = "Events",
            entityType = "Event",
            entityId = id,
            details = event.title.trim(),
          )
        )
        id
      } else {
        ministryDao.updateEvent(event.copy(updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Updated Event",
            module = "Events",
            entityType = "Event",
            entityId = event.id,
            details = event.title.trim(),
          )
        )
        event.id
      }
    }
  }

  suspend fun deleteEvent(eventId: Long, actorName: String) {
    val event = ministryDao.getEventById(eventId)
    ministryDao.deleteEventById(eventId)
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Deleted Event",
        module = "Events",
        entityType = "Event",
        entityId = eventId,
        details = event?.title.orEmpty(),
      )
    )
  }

  suspend fun recordEventCheckIn(
    eventId: Long,
    memberId: Long?,
    attendeeName: String,
    phone: String,
    isVisitor: Boolean,
  ): Result<Long> = runCatching {
    require(attendeeName.isNotBlank()) { "Attendee name is required." }
    ministryDao.insertEventAttendance(
      EventAttendance(
        eventId = eventId,
        memberId = memberId,
        attendeeName = attendeeName.trim(),
        phone = phone.trim(),
        isVisitor = isVisitor,
      )
    )
  }

  suspend fun removeEventCheckIn(id: Long) {
    ministryDao.deleteEventAttendanceById(id)
  }
}
