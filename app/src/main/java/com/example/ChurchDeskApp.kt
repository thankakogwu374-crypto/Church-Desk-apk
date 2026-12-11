package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.core.notifications.NotificationHelper
import com.example.core.notifications.ReminderWorker
import com.example.data.local.ChurchDeskDatabase
import com.example.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ChurchDeskApp : Application(), Configuration.Provider {
  lateinit var container: AppContainer
    private set

  private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override val workManagerConfiguration: Configuration
    get() = Configuration.Builder()
      .setMinimumLoggingLevel(android.util.Log.INFO)
      .build()

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    NotificationHelper.ensureChannels(this)
    runCatching { ReminderWorker.schedulePeriodic(this) }

    applicationScope.launch {
      ChurchDeskDatabase.ensureSeeded(container.database)
      container.sessionManager.initializeSession()
    }
  }
}
