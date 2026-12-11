package com.example.di

import android.content.Context
import com.example.core.backup.BackupManager
import com.example.core.export.ReportExporter
import com.example.core.security.SessionManager
import com.example.data.local.AppPreferences
import com.example.data.local.ChurchDeskDatabase
import com.example.data.repository.AuthRepository
import com.example.data.repository.MembershipRepository
import com.example.data.repository.MinistryRepository
import com.example.data.repository.OperationsRepository

class AppContainer(context: Context) {
  val database: ChurchDeskDatabase = ChurchDeskDatabase.build(context)
  val preferences: AppPreferences = AppPreferences(context)

  val authRepository: AuthRepository = AuthRepository(database)
  val membershipRepository: MembershipRepository = MembershipRepository(database)
  val ministryRepository: MinistryRepository = MinistryRepository(database)
  val operationsRepository: OperationsRepository = OperationsRepository(database)

  val sessionManager: SessionManager = SessionManager(authRepository, preferences)
  val backupManager: BackupManager = BackupManager(context, database)
  val reportExporter: ReportExporter = ReportExporter(context)
}
