package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ChurchDeskDatabase
import com.example.data.local.entity.ActivityLog
import com.example.data.local.entity.Asset
import com.example.data.local.entity.FinancialTransaction
import com.example.data.local.entity.MaintenanceRecord
import com.example.data.local.entity.NotificationReminder
import kotlinx.coroutines.flow.Flow

class OperationsRepository(private val db: ChurchDeskDatabase) {
  private val operationsDao = db.operationsDao()
  private val coreDao = db.coreDao()

  val transactions: Flow<List<FinancialTransaction>> = operationsDao.observeTransactions()
  val assets: Flow<List<Asset>> = operationsDao.observeAssets()
  val maintenanceRecords: Flow<List<MaintenanceRecord>> = operationsDao.observeAllMaintenanceRecords()
  val recentActivities: Flow<List<ActivityLog>> = coreDao.observeRecentActivities(40)
  val reminders: Flow<List<NotificationReminder>> = coreDao.observeReminders()

  fun observeMaintenanceForAsset(assetId: Long): Flow<List<MaintenanceRecord>> =
    operationsDao.observeMaintenanceForAsset(assetId)

  // Finance
  suspend fun saveTransaction(tx: FinancialTransaction, actorName: String): Result<Long> = runCatching {
    require(tx.amountMinor > 0L) { "Amount must be greater than zero." }
    require(tx.category.isNotBlank()) { "Category is required." }
    val now = System.currentTimeMillis()
    db.withTransaction {
      if (tx.id == 0L) {
        val id = operationsDao.insertTransaction(tx.copy(createdAt = now, updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Recorded ${tx.type}",
            module = "Finance",
            entityType = "FinancialTransaction",
            entityId = id,
            details = "${tx.category} • ${tx.description}".trim(' ', '•'),
          )
        )
        id
      } else {
        operationsDao.updateTransaction(tx.copy(updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Updated ${tx.type}",
            module = "Finance",
            entityType = "FinancialTransaction",
            entityId = tx.id,
            details = tx.category,
          )
        )
        tx.id
      }
    }
  }

  suspend fun deleteTransaction(id: Long, actorName: String) {
    val tx = operationsDao.getTransactionById(id)
    operationsDao.deleteTransactionById(id)
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Deleted Transaction",
        module = "Finance",
        entityType = "FinancialTransaction",
        entityId = id,
        details = tx?.category.orEmpty(),
      )
    )
  }

  // Inventory & Assets
  suspend fun saveAsset(asset: Asset, actorName: String): Result<Long> = runCatching {
    require(asset.name.isNotBlank()) { "Asset name is required." }
    require(asset.quantity >= 1) { "Quantity must be at least 1." }
    val now = System.currentTimeMillis()
    db.withTransaction {
      if (asset.id == 0L) {
        val id = operationsDao.insertAsset(asset.copy(createdAt = now, updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Registered Asset",
            module = "Inventory",
            entityType = "Asset",
            entityId = id,
            details = "${asset.name} (x${asset.quantity})",
          )
        )
        id
      } else {
        operationsDao.updateAsset(asset.copy(updatedAt = now))
        coreDao.insertActivityLog(
          ActivityLog(
            actorName = actorName,
            action = "Updated Asset",
            module = "Inventory",
            entityType = "Asset",
            entityId = asset.id,
            details = asset.name,
          )
        )
        asset.id
      }
    }
  }

  suspend fun deleteAsset(assetId: Long, actorName: String) {
    val asset = operationsDao.getAssetById(assetId)
    operationsDao.deleteAssetById(assetId)
    coreDao.insertActivityLog(
      ActivityLog(
        actorName = actorName,
        action = "Deleted Asset",
        module = "Inventory",
        entityType = "Asset",
        entityId = assetId,
        details = asset?.name.orEmpty(),
      )
    )
  }

  suspend fun recordMaintenance(record: MaintenanceRecord, newAssetStatus: String?, actorName: String): Result<Long> = runCatching {
    require(record.description.isNotBlank()) { "Maintenance description is required." }
    val now = System.currentTimeMillis()
    db.withTransaction {
      val id = operationsDao.insertMaintenanceRecord(record.copy(createdAt = now, updatedAt = now))
      val asset = operationsDao.getAssetById(record.assetId)
      if (asset != null && newAssetStatus != null) {
        operationsDao.updateAsset(asset.copy(status = newAssetStatus, updatedAt = now))
      }
      coreDao.insertActivityLog(
        ActivityLog(
          actorName = actorName,
          action = "Recorded Asset Maintenance",
          module = "Inventory",
          entityType = "MaintenanceRecord",
          entityId = id,
          details = asset?.name ?: "Asset #${record.assetId}",
        )
      )
      id
    }
  }

  // Reminders
  suspend fun saveReminder(reminder: NotificationReminder): Result<Long> = runCatching {
    require(reminder.title.isNotBlank()) { "Reminder title is required." }
    val now = System.currentTimeMillis()
    coreDao.insertReminder(reminder.copy(createdAt = now, updatedAt = now))
  }

  suspend fun toggleReminderCompleted(id: Long, completed: Boolean) {
    coreDao.setReminderCompleted(id, completed)
  }

  suspend fun deleteReminder(id: Long) {
    coreDao.deleteReminderById(id)
  }
}
