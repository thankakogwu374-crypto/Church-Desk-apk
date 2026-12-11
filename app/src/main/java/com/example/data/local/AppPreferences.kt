package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "churchdesk_prefs")

class AppPreferences(private val context: Context) {
  companion object {
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
    private val KEY_LAST_USER_ID = longPreferencesKey("last_user_id")
    private val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    private val KEY_REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
    private val KEY_LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
  }

  val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
    val raw = prefs[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name
    runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
  }

  val autoLockMinutes: Flow<Int> = context.dataStore.data.map { prefs ->
    prefs[KEY_AUTO_LOCK_MINUTES] ?: 15
  }

  val lastUserId: Flow<Long?> = context.dataStore.data.map { prefs ->
    prefs[KEY_LAST_USER_ID]
  }

  val biometricEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[KEY_BIOMETRIC_ENABLED] ?: false
  }

  val remindersEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[KEY_REMINDERS_ENABLED] ?: true
  }

  val lastBackupAt: Flow<Long?> = context.dataStore.data.map { prefs ->
    prefs[KEY_LAST_BACKUP_AT]
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
  }

  suspend fun setAutoLockMinutes(minutes: Int) {
    context.dataStore.edit { it[KEY_AUTO_LOCK_MINUTES] = minutes }
  }

  suspend fun setLastUserId(userId: Long?) {
    context.dataStore.edit { prefs ->
      if (userId == null) prefs.remove(KEY_LAST_USER_ID) else prefs[KEY_LAST_USER_ID] = userId
    }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    context.dataStore.edit { it[KEY_BIOMETRIC_ENABLED] = enabled }
  }

  suspend fun setRemindersEnabled(enabled: Boolean) {
    context.dataStore.edit { it[KEY_REMINDERS_ENABLED] = enabled }
  }

  suspend fun setLastBackupAt(timestamp: Long) {
    context.dataStore.edit { it[KEY_LAST_BACKUP_AT] = timestamp }
  }
}
