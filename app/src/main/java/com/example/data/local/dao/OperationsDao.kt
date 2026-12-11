package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.Asset
import com.example.data.local.entity.FinancialTransaction
import com.example.data.local.entity.MaintenanceRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface OperationsDao {
  // Financial Transactions
  @Query("SELECT * FROM financial_transactions ORDER BY transactionDate DESC, createdAt DESC")
  fun observeTransactions(): Flow<List<FinancialTransaction>>

  @Query("SELECT * FROM financial_transactions ORDER BY transactionDate DESC")
  suspend fun getAllTransactions(): List<FinancialTransaction>

  @Query("SELECT * FROM financial_transactions WHERE id = :id")
  suspend fun getTransactionById(id: Long): FinancialTransaction?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransaction(tx: FinancialTransaction): Long

  @Update
  suspend fun updateTransaction(tx: FinancialTransaction)

  @Query("DELETE FROM financial_transactions WHERE id = :id")
  suspend fun deleteTransactionById(id: Long)

  // Assets
  @Query("SELECT * FROM assets ORDER BY name ASC")
  fun observeAssets(): Flow<List<Asset>>

  @Query("SELECT * FROM assets ORDER BY name ASC")
  suspend fun getAllAssets(): List<Asset>

  @Query("SELECT * FROM assets WHERE id = :id")
  suspend fun getAssetById(id: Long): Asset?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAsset(asset: Asset): Long

  @Update
  suspend fun updateAsset(asset: Asset)

  @Query("DELETE FROM assets WHERE id = :id")
  suspend fun deleteAssetById(id: Long)

  // Maintenance Records
  @Query("SELECT * FROM maintenance_records ORDER BY maintenanceDate DESC")
  fun observeAllMaintenanceRecords(): Flow<List<MaintenanceRecord>>

  @Query("SELECT * FROM maintenance_records WHERE assetId = :assetId ORDER BY maintenanceDate DESC")
  fun observeMaintenanceForAsset(assetId: Long): Flow<List<MaintenanceRecord>>

  @Query("SELECT * FROM maintenance_records")
  suspend fun getAllMaintenanceRecords(): List<MaintenanceRecord>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMaintenanceRecord(record: MaintenanceRecord): Long

  @Query("DELETE FROM maintenance_records WHERE id = :id")
  suspend fun deleteMaintenanceRecordById(id: Long)
}
