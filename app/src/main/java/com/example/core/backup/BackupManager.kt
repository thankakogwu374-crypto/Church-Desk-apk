package com.example.core.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.core.security.BackupCrypto
import com.example.data.local.ChurchDeskDatabase
import com.example.domain.model.BackupValidationResult
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class BackupManager(
  private val context: Context,
  private val db: ChurchDeskDatabase,
) {
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = false
  }

  companion object {
    private const val CURRENT_FORMAT_VERSION = 1
    private const val SUPPORTED_DB_VERSION = 1
    private const val ENTRY_MANIFEST = "manifest.json"
    private const val ENTRY_DATA = "data.json"
    private const val ENTRY_DATA_ENC = "data.enc"
    private const val ATTACHMENTS_PREFIX = "attachments/"
  }

  fun listLocalBackups(): List<File> {
    val dir = File(context.filesDir, "backups").apply { mkdirs() }
    return dir.listFiles { f -> f.isFile && (f.name.endsWith(".cdbak") || f.name.endsWith(".zip")) }
      ?.sortedByDescending { it.lastModified() }
      ?: emptyList()
  }

  fun suggestedBackupFileName(churchName: String): String {
    val slug = churchName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "churchdesk" }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    return "${slug}_backup_$stamp.cdbak"
  }

  suspend fun createBackupToUri(uri: Uri, password: String?): Result<BackupManifest> = withContext(Dispatchers.IO) {
    runCatching {
      context.contentResolver.openOutputStream(uri)?.use { out ->
        writeBackupToStream(out, password)
      } ?: error("Unable to open destination file for backup.")
    }
  }

  suspend fun createLocalBackupFile(password: String?): Result<Pair<File, BackupManifest>> = withContext(Dispatchers.IO) {
    runCatching {
      val profile = db.coreDao().getChurchProfile()
      val dir = File(context.filesDir, "backups").apply { mkdirs() }
      val file = File(dir, suggestedBackupFileName(profile?.churchName ?: "churchdesk"))
      val manifest = file.outputStream().use { out -> writeBackupToStream(out, password) }
      file to manifest
    }
  }

  private suspend fun writeBackupToStream(outputStream: OutputStream, password: String?): BackupManifest {
    val coreDao = db.coreDao()
    val membershipDao = db.membershipDao()
    val ministryDao = db.ministryDao()
    val operationsDao = db.operationsDao()

    val profile = coreDao.getChurchProfile()
    val members = membershipDao.getAllMembers()
    val attachmentMap = mutableMapOf<String, String>()
    val attachmentFiles = mutableListOf<Pair<String, File>>()

    fun registerAttachment(path: String?) {
      if (path.isNullOrBlank()) return
      val file = File(path)
      if (file.exists() && file.isFile && !attachmentMap.containsKey(path)) {
        val entryName = "${ATTACHMENTS_PREFIX}${file.name}"
        attachmentMap[path] = entryName
        attachmentFiles.add(entryName to file)
      }
    }

    registerAttachment(profile?.logoUri)
    members.forEach { registerAttachment(it.photoUri) }

    val snapshot = BackupDataSnapshot(
      churchProfile = profile,
      roles = coreDao.getAllRoles(),
      permissions = coreDao.getAllPermissions(),
      rolePermissions = coreDao.getAllRolePermissions(),
      users = coreDao.getAllUsers(),
      membershipCategories = membershipDao.getAllMembershipCategories(),
      departments = membershipDao.getAllDepartments(),
      departmentActivities = membershipDao.getAllDepartmentActivities(),
      members = members,
      memberHistory = membershipDao.getAllMemberHistory(),
      workerAssignments = membershipDao.getAllWorkerAssignments(),
      attendanceSessions = ministryDao.getAllAttendanceSessions(),
      attendanceRecords = ministryDao.getAllAttendanceRecords(),
      visitors = ministryDao.getAllVisitors(),
      followUps = ministryDao.getAllFollowUps(),
      financialTransactions = operationsDao.getAllTransactions(),
      events = ministryDao.getAllEvents(),
      eventAttendance = ministryDao.getAllEventAttendance(),
      assets = operationsDao.getAllAssets(),
      maintenanceRecords = operationsDao.getAllMaintenanceRecords(),
      notificationReminders = coreDao.getAllReminders(),
      activityLogs = coreDao.getAllActivityLogs(),
      attachmentFileMap = attachmentMap,
    )

    val dataJsonBytes = json.encodeToString(snapshot).toByteArray(Charsets.UTF_8)
    val checksum = BackupCrypto.sha256Hex(dataJsonBytes)
    val isEncrypted = !password.isNullOrBlank()
    val payloadBytes = if (isEncrypted) BackupCrypto.encrypt(dataJsonBytes, password!!) else dataJsonBytes

    val manifest = BackupManifest(
      app = "ChurchDesk",
      formatVersion = CURRENT_FORMAT_VERSION,
      dbVersion = SUPPORTED_DB_VERSION,
      createdAt = System.currentTimeMillis(),
      churchName = profile?.churchName ?: "ChurchDesk",
      encrypted = isEncrypted,
      checksumSha256 = checksum,
      memberCount = snapshot.members.size,
      transactionCount = snapshot.financialTransactions.size,
      sessionCount = snapshot.attendanceSessions.size,
      departmentCount = snapshot.departments.size,
      visitorCount = snapshot.visitors.size,
      eventCount = snapshot.events.size,
      assetCount = snapshot.assets.size,
    )
    val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)

    ZipOutputStream(outputStream).use { zip ->
      zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
      zip.write(manifestBytes)
      zip.closeEntry()

      zip.putNextEntry(ZipEntry(if (isEncrypted) ENTRY_DATA_ENC else ENTRY_DATA))
      zip.write(payloadBytes)
      zip.closeEntry()

      attachmentFiles.forEach { (entryName, file) ->
        zip.putNextEntry(ZipEntry(entryName))
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
      }
    }
    return manifest
  }

  suspend fun validateBackupUri(uri: Uri): BackupValidationResult = withContext(Dispatchers.IO) {
    runCatching {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        validateBackupStream(stream)
      } ?: BackupValidationResult(isValid = false, errorMessage = "Unable to open selected backup file.")
    }.getOrElse {
      BackupValidationResult(isValid = false, errorMessage = it.message ?: "Corrupted or unreadable backup file.")
    }
  }

  suspend fun validateBackupFile(file: File): BackupValidationResult = withContext(Dispatchers.IO) {
    runCatching {
      file.inputStream().use { validateBackupStream(it) }
    }.getOrElse {
      BackupValidationResult(isValid = false, errorMessage = it.message ?: "Corrupted or unreadable backup file.")
    }
  }

  private fun validateBackupStream(inputStream: InputStream): BackupValidationResult {
    val entries = readZipEntries(inputStream)
    val manifestBytes = entries[ENTRY_MANIFEST]
      ?: return BackupValidationResult(isValid = false, errorMessage = "Missing backup manifest. This is not a valid ChurchDesk backup.")
    val manifest = runCatching {
      json.decodeFromString<BackupManifest>(manifestBytes.toString(Charsets.UTF_8))
    }.getOrElse {
      return BackupValidationResult(isValid = false, errorMessage = "Corrupted backup manifest.")
    }

    if (manifest.app != "ChurchDesk") {
      return BackupValidationResult(isValid = false, errorMessage = "Backup belongs to an unrecognized application.")
    }
    if (manifest.formatVersion > CURRENT_FORMAT_VERSION || manifest.dbVersion > SUPPORTED_DB_VERSION) {
      return BackupValidationResult(
        isValid = false,
        errorMessage = "Backup format v${manifest.formatVersion} requires a newer version of ChurchDesk.",
      )
    }

    if (manifest.encrypted) {
      if (!entries.containsKey(ENTRY_DATA_ENC)) {
        return BackupValidationResult(isValid = false, errorMessage = "Encrypted payload missing from backup archive.")
      }
    } else {
      val dataBytes = entries[ENTRY_DATA]
        ?: return BackupValidationResult(isValid = false, errorMessage = "Database payload missing from backup archive.")
      if (manifest.checksumSha256.isNotBlank() && BackupCrypto.sha256Hex(dataBytes) != manifest.checksumSha256) {
        return BackupValidationResult(isValid = false, errorMessage = "Backup checksum verification failed. File may be corrupted.")
      }
    }

    return BackupValidationResult(
      isValid = true,
      churchName = manifest.churchName,
      formatVersion = manifest.formatVersion,
      dbVersion = manifest.dbVersion,
      createdAt = manifest.createdAt,
      isEncrypted = manifest.encrypted,
      memberCount = manifest.memberCount,
      transactionCount = manifest.transactionCount,
      sessionCount = manifest.sessionCount,
      departmentCount = manifest.departmentCount,
      visitorCount = manifest.visitorCount,
      eventCount = manifest.eventCount,
      assetCount = manifest.assetCount,
    )
  }

  suspend fun restoreBackupFromUri(uri: Uri, password: String?): Result<BackupManifest> = withContext(Dispatchers.IO) {
    runCatching {
      val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: error("Unable to read selected backup file.")
      restoreFromZipBytes(bytes, password)
    }
  }

  suspend fun restoreBackupFromFile(file: File, password: String?): Result<BackupManifest> = withContext(Dispatchers.IO) {
    runCatching {
      restoreFromZipBytes(file.readBytes(), password)
    }
  }

  private suspend fun restoreFromZipBytes(zipBytes: ByteArray, password: String?): BackupManifest {
    val entries = readZipEntries(ByteArrayInputStream(zipBytes))
    val manifestBytes = entries[ENTRY_MANIFEST] ?: error("Invalid backup: missing manifest.")
    val manifest = json.decodeFromString<BackupManifest>(manifestBytes.toString(Charsets.UTF_8))
    require(manifest.app == "ChurchDesk") { "Not a valid ChurchDesk backup." }
    require(manifest.formatVersion <= CURRENT_FORMAT_VERSION && manifest.dbVersion <= SUPPORTED_DB_VERSION) {
      "Incompatible backup version."
    }

    val plainJsonBytes = if (manifest.encrypted) {
      val encBytes = entries[ENTRY_DATA_ENC] ?: error("Missing encrypted backup payload.")
      require(!password.isNullOrBlank()) { "This backup is password-protected. Please enter the backup password." }
      runCatching { BackupCrypto.decrypt(encBytes, password) }
        .getOrElse { error("Incorrect backup password or corrupted encrypted archive.") }
    } else {
      entries[ENTRY_DATA] ?: error("Missing backup database payload.")
    }

    if (manifest.checksumSha256.isNotBlank()) {
      require(BackupCrypto.sha256Hex(plainJsonBytes) == manifest.checksumSha256) {
        "Backup integrity checksum mismatch."
      }
    }

    val snapshot = json.decodeFromString<BackupDataSnapshot>(plainJsonBytes.toString(Charsets.UTF_8))

    // Restore attachments into app-internal media folder
    val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
    val restoredPathMap = mutableMapOf<String, String>()
    snapshot.attachmentFileMap.forEach { (oldPath, entryName) ->
      val content = entries[entryName]
      if (content != null) {
        val fileName = entryName.substringAfterLast('/')
        if (fileName.isNotBlank() && !fileName.contains("..")) {
          val dest = File(mediaDir, fileName)
          dest.writeBytes(content)
          restoredPathMap[oldPath] = dest.absolutePath
        }
      }
    }

    db.withTransaction {
      db.clearAllTables()

      val coreDao = db.coreDao()
      val membershipDao = db.membershipDao()
      val ministryDao = db.ministryDao()
      val operationsDao = db.operationsDao()

      snapshot.churchProfile?.let { profile ->
        coreDao.upsertChurchProfile(
          profile.copy(logoUri = profile.logoUri?.let { restoredPathMap[it] ?: it })
        )
      }
      snapshot.roles.forEach { coreDao.insertRole(it) }
      snapshot.permissions.forEach { coreDao.insertPermission(it) }
      snapshot.rolePermissions.forEach { coreDao.insertRolePermission(it) }
      snapshot.users.forEach { coreDao.insertUser(it) }
      snapshot.membershipCategories.forEach { membershipDao.insertMembershipCategory(it) }
      snapshot.departments.forEach { membershipDao.insertDepartment(it) }
      snapshot.departmentActivities.forEach { membershipDao.insertDepartmentActivity(it) }
      snapshot.members.forEach { member ->
        membershipDao.insertMember(
          member.copy(photoUri = member.photoUri?.let { restoredPathMap[it] ?: it })
        )
      }
      snapshot.memberHistory.forEach { membershipDao.insertMemberHistory(it) }
      snapshot.workerAssignments.forEach { membershipDao.insertWorkerAssignment(it) }
      snapshot.attendanceSessions.forEach { ministryDao.insertAttendanceSession(it) }
      snapshot.attendanceRecords.forEach { ministryDao.insertAttendanceRecord(it) }
      snapshot.visitors.forEach { ministryDao.insertVisitor(it) }
      snapshot.followUps.forEach { ministryDao.insertFollowUp(it) }
      snapshot.financialTransactions.forEach { operationsDao.insertTransaction(it) }
      snapshot.events.forEach { ministryDao.insertEvent(it) }
      snapshot.eventAttendance.forEach { ministryDao.insertEventAttendance(it) }
      snapshot.assets.forEach { operationsDao.insertAsset(it) }
      snapshot.maintenanceRecords.forEach { operationsDao.insertMaintenanceRecord(it) }
      snapshot.notificationReminders.forEach { coreDao.insertReminder(it) }
      snapshot.activityLogs.forEach { coreDao.insertActivityLog(it) }

      ChurchDeskDatabase.ensureSeeded(db)
    }

    return manifest
  }

  private fun readZipEntries(inputStream: InputStream): Map<String, ByteArray> {
    val result = mutableMapOf<String, ByteArray>()
    ZipInputStream(inputStream).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        if (!entry.isDirectory && !entry.name.contains("..")) {
          val buffer = ByteArrayOutputStream()
          zis.copyTo(buffer)
          result[entry.name] = buffer.toByteArray()
        }
        zis.closeEntry()
        entry = zis.nextEntry
      }
    }
    return result
  }
}
