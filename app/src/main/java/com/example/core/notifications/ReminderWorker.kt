package com.example.core.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.util.Formatters
import com.example.data.local.AppPreferences
import com.example.data.local.ChurchDeskDatabase
import com.example.data.local.entity.NotificationReminder
import com.example.domain.model.ReminderType
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

class ReminderWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val prefs = AppPreferences(applicationContext)
    if (!prefs.remindersEnabled.first()) return Result.success()

    val db = ChurchDeskDatabase.build(applicationContext)
    val now = System.currentTimeMillis()
    val next24Hours = now + 24L * 60 * 60 * 1000
    val coreDao = db.coreDao()
    val ministryDao = db.ministryDao()
    val membershipDao = db.membershipDao()

    val existingReminders = coreDao.getAllReminders()

    // 1. Upcoming events in the next 24 hours
    val events = ministryDao.getAllEvents().filter {
      it.status == "UPCOMING" && it.startDateTime in now..next24Hours
    }
    events.forEach { event ->
      val exists = existingReminders.any {
        it.reminderType == ReminderType.EVENT.name && it.relatedEntityId == event.id
      }
      if (!exists) {
        val reminder = NotificationReminder(
          title = "Upcoming Event: ${event.title}",
          message = "${Formatters.formatDateTime(event.startDateTime)} at ${event.venue}",
          reminderType = ReminderType.EVENT.name,
          relatedEntityId = event.id,
          triggerAt = event.startDateTime,
          isTriggered = true,
        )
        coreDao.insertReminder(reminder)
        NotificationHelper.postReminderNotification(
          applicationContext,
          10_000 + event.id.toInt(),
          reminder.title,
          reminder.message,
        )
      }
    }

    // 2. Due & Overdue follow-ups
    val followUps = ministryDao.getAllFollowUps().filter {
      it.status != "COMPLETED" && it.nextFollowUpDate != null && it.nextFollowUpDate <= next24Hours
    }
    followUps.forEach { fu ->
      val isOverdue = (fu.nextFollowUpDate ?: now) < Formatters.startOfDay(now)
      val type = if (isOverdue) ReminderType.OVERDUE_FOLLOW_UP else ReminderType.FOLLOW_UP
      val exists = existingReminders.any {
        (it.reminderType == ReminderType.FOLLOW_UP.name || it.reminderType == ReminderType.OVERDUE_FOLLOW_UP.name) &&
          it.relatedEntityId == fu.id && !it.isCompleted
      }
      if (!exists) {
        val reminder = NotificationReminder(
          title = if (isOverdue) "Overdue Follow-Up: ${fu.subjectName}" else "Scheduled Follow-Up: ${fu.subjectName}",
          message = "Assigned to ${fu.assignedToName.ifBlank { "Care Team" }} • ${fu.subjectPhone}",
          reminderType = type.name,
          relatedEntityId = fu.id,
          triggerAt = fu.nextFollowUpDate ?: now,
          isTriggered = true,
        )
        coreDao.insertReminder(reminder)
        NotificationHelper.postReminderNotification(
          applicationContext,
          20_000 + fu.id.toInt(),
          reminder.title,
          reminder.message,
        )
      }
    }

    // 3. Member birthdays today
    val members = membershipDao.getAllMembers().filter { !it.isArchived && it.dateOfBirth != null }
    members.filter { Formatters.isSameMonthAndDay(it.dateOfBirth!!, now) }.forEach { member ->
      val todayStart = Formatters.startOfDay(now)
      val exists = existingReminders.any {
        it.reminderType == ReminderType.BIRTHDAY.name &&
          it.relatedEntityId == member.id &&
          it.triggerAt >= todayStart
      }
      if (!exists) {
        val reminder = NotificationReminder(
          title = "Birthday Today: ${member.fullName}",
          message = "Send warm church greetings to ${member.fullName} (${member.phoneNumber}).",
          reminderType = ReminderType.BIRTHDAY.name,
          relatedEntityId = member.id,
          triggerAt = now,
          isTriggered = true,
        )
        coreDao.insertReminder(reminder)
        NotificationHelper.postReminderNotification(
          applicationContext,
          30_000 + member.id.toInt(),
          reminder.title,
          reminder.message,
        )
      }
    }

    // 4. Custom admin task reminders due now
    existingReminders
      .filter { !it.isCompleted && !it.isTriggered && it.triggerAt <= now }
      .forEach { due ->
        coreDao.markReminderTriggered(due.id)
        NotificationHelper.postReminderNotification(
          applicationContext,
          40_000 + due.id.toInt(),
          due.title,
          due.message,
        )
      }

    return Result.success()
  }

  companion object {
    private const val UNIQUE_WORK_NAME = "churchdesk_reminder_scan"

    fun schedulePeriodic(context: Context) {
      val request = PeriodicWorkRequestBuilder<ReminderWorker>(6, TimeUnit.HOURS).build()
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        UNIQUE_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }

    fun runImmediateScan(context: Context) {
      val request = OneTimeWorkRequestBuilder<ReminderWorker>().build()
      WorkManager.getInstance(context).enqueue(request)
    }
  }
}
