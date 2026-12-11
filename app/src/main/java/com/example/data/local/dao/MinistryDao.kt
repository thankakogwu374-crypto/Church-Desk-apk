package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AttendanceRecord
import com.example.data.local.entity.AttendanceSession
import com.example.data.local.entity.Event
import com.example.data.local.entity.EventAttendance
import com.example.data.local.entity.FollowUp
import com.example.data.local.entity.Visitor
import kotlinx.coroutines.flow.Flow

@Dao
interface MinistryDao {
  // Attendance Sessions
  @Query("SELECT * FROM attendance_sessions ORDER BY serviceDate DESC, createdAt DESC")
  fun observeAttendanceSessions(): Flow<List<AttendanceSession>>

  @Query("SELECT * FROM attendance_sessions ORDER BY serviceDate DESC")
  suspend fun getAllAttendanceSessions(): List<AttendanceSession>

  @Query("SELECT * FROM attendance_sessions WHERE id = :id")
  suspend fun getAttendanceSessionById(id: Long): AttendanceSession?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAttendanceSession(session: AttendanceSession): Long

  @Update
  suspend fun updateAttendanceSession(session: AttendanceSession)

  @Query("DELETE FROM attendance_sessions WHERE id = :id")
  suspend fun deleteAttendanceSessionById(id: Long)

  // Attendance Records
  @Query("SELECT * FROM attendance_records ORDER BY recordedAt DESC")
  fun observeAllAttendanceRecords(): Flow<List<AttendanceRecord>>

  @Query("SELECT * FROM attendance_records WHERE sessionId = :sessionId ORDER BY recordedAt DESC")
  fun observeRecordsForSession(sessionId: Long): Flow<List<AttendanceRecord>>

  @Query("SELECT * FROM attendance_records WHERE memberId = :memberId ORDER BY recordedAt DESC")
  fun observeRecordsForMember(memberId: Long): Flow<List<AttendanceRecord>>

  @Query("SELECT * FROM attendance_records")
  suspend fun getAllAttendanceRecords(): List<AttendanceRecord>

  @Query("SELECT * FROM attendance_records WHERE sessionId = :sessionId AND memberId = :memberId LIMIT 1")
  suspend fun getAttendanceRecord(sessionId: Long, memberId: Long): AttendanceRecord?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAttendanceRecord(record: AttendanceRecord): Long

  @Update
  suspend fun updateAttendanceRecord(record: AttendanceRecord)

  @Query("DELETE FROM attendance_records WHERE id = :id")
  suspend fun deleteAttendanceRecordById(id: Long)

  // Visitors
  @Query("SELECT * FROM visitors ORDER BY visitDate DESC, createdAt DESC")
  fun observeVisitors(): Flow<List<Visitor>>

  @Query("SELECT * FROM visitors ORDER BY visitDate DESC")
  suspend fun getAllVisitors(): List<Visitor>

  @Query("SELECT * FROM visitors WHERE id = :id")
  suspend fun getVisitorById(id: Long): Visitor?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertVisitor(visitor: Visitor): Long

  @Update
  suspend fun updateVisitor(visitor: Visitor)

  @Query("DELETE FROM visitors WHERE id = :id")
  suspend fun deleteVisitorById(id: Long)

  // Follow-ups
  @Query("SELECT * FROM follow_ups ORDER BY followUpDate DESC")
  fun observeFollowUps(): Flow<List<FollowUp>>

  @Query("SELECT * FROM follow_ups ORDER BY followUpDate DESC")
  suspend fun getAllFollowUps(): List<FollowUp>

  @Query("SELECT * FROM follow_ups WHERE id = :id")
  suspend fun getFollowUpById(id: Long): FollowUp?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFollowUp(followUp: FollowUp): Long

  @Update
  suspend fun updateFollowUp(followUp: FollowUp)

  @Query("DELETE FROM follow_ups WHERE id = :id")
  suspend fun deleteFollowUpById(id: Long)

  // Events
  @Query("SELECT * FROM events ORDER BY startDateTime ASC")
  fun observeEvents(): Flow<List<Event>>

  @Query("SELECT * FROM events ORDER BY startDateTime ASC")
  suspend fun getAllEvents(): List<Event>

  @Query("SELECT * FROM events WHERE id = :id")
  suspend fun getEventById(id: Long): Event?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEvent(event: Event): Long

  @Update
  suspend fun updateEvent(event: Event)

  @Query("DELETE FROM events WHERE id = :id")
  suspend fun deleteEventById(id: Long)

  // Event Attendance
  @Query("SELECT * FROM event_attendance ORDER BY checkedInAt DESC")
  fun observeAllEventAttendance(): Flow<List<EventAttendance>>

  @Query("SELECT * FROM event_attendance WHERE eventId = :eventId ORDER BY checkedInAt DESC")
  fun observeAttendanceForEvent(eventId: Long): Flow<List<EventAttendance>>

  @Query("SELECT * FROM event_attendance")
  suspend fun getAllEventAttendance(): List<EventAttendance>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEventAttendance(attendance: EventAttendance): Long

  @Query("DELETE FROM event_attendance WHERE id = :id")
  suspend fun deleteEventAttendanceById(id: Long)
}
