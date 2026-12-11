package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.export.GeneratedReportData
import com.example.core.notifications.ReminderWorker
import com.example.core.util.Formatters
import com.example.data.local.entity.Asset
import com.example.data.local.entity.FinancialTransaction
import com.example.data.local.entity.MaintenanceRecord
import com.example.data.local.entity.NotificationReminder
import com.example.di.AppContainer
import com.example.domain.model.ReportType
import com.example.domain.model.TransactionType
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OperationsViewModel(private val container: AppContainer) : ViewModel() {
  private val opsRepo = container.operationsRepository
  private val authRepo = container.authRepository
  private val membershipRepo = container.membershipRepository
  private val ministryRepo = container.ministryRepository
  private val sessionManager = container.sessionManager

  val transactions: StateFlow<List<FinancialTransaction>> = opsRepo.transactions
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val assets: StateFlow<List<Asset>> = opsRepo.assets
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val maintenanceRecords: StateFlow<List<MaintenanceRecord>> = opsRepo.maintenanceRecords
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val reminders: StateFlow<List<NotificationReminder>> = opsRepo.reminders
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _feedback = MutableStateFlow<String?>(null)
  val feedback: StateFlow<String?> = _feedback.asStateFlow()

  private val _previewReport = MutableStateFlow<GeneratedReportData?>(null)
  val previewReport: StateFlow<GeneratedReportData?> = _previewReport.asStateFlow()

  fun clearFeedback() {
    _feedback.value = null
  }

  private fun actor(): String = sessionManager.state.value.currentUser?.fullName ?: "Staff"

  fun observeMaintenanceForAsset(assetId: Long): Flow<List<MaintenanceRecord>> =
    opsRepo.observeMaintenanceForAsset(assetId)

  // Finance
  fun saveTransaction(tx: FinancialTransaction, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      val user = sessionManager.state.value.currentUser
      opsRepo.saveTransaction(
        tx.copy(
          recordedByUserId = tx.recordedByUserId ?: user?.id,
          recordedByName = tx.recordedByName.ifBlank { user?.fullName ?: "Staff" },
        ),
        actor(),
      ).onSuccess {
        _feedback.value = "${tx.type.lowercase().replaceFirstChar { it.uppercase() }} saved."
        onSuccess()
      }.onFailure {
        _feedback.value = it.message ?: "Unable to save transaction."
      }
    }
  }

  fun deleteTransaction(id: Long) {
    viewModelScope.launch {
      opsRepo.deleteTransaction(id, actor())
      _feedback.value = "Transaction deleted."
    }
  }

  // Inventory
  fun saveAsset(asset: Asset, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      opsRepo.saveAsset(asset, actor())
        .onSuccess {
          _feedback.value = "Asset saved."
          onSuccess()
        }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun deleteAsset(id: Long) {
    viewModelScope.launch {
      opsRepo.deleteAsset(id, actor())
      _feedback.value = "Asset deleted."
    }
  }

  fun recordMaintenance(record: MaintenanceRecord, newAssetStatus: String?, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      opsRepo.recordMaintenance(record, newAssetStatus, actor())
        .onSuccess {
          _feedback.value = "Maintenance record logged."
          onSuccess()
        }
        .onFailure { _feedback.value = it.message }
    }
  }

  // Reminders
  fun saveReminder(reminder: NotificationReminder, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      opsRepo.saveReminder(reminder)
        .onSuccess {
          _feedback.value = "Reminder scheduled."
          onSuccess()
        }
        .onFailure { _feedback.value = it.message }
    }
  }

  fun toggleReminderCompleted(id: Long, completed: Boolean) {
    viewModelScope.launch {
      opsRepo.toggleReminderCompleted(id, completed)
    }
  }

  fun deleteReminder(id: Long) {
    viewModelScope.launch {
      opsRepo.deleteReminder(id)
    }
  }

  fun runReminderScanNow(context: Context) {
    ReminderWorker.runImmediateScan(context)
    _feedback.value = "Local reminder scan triggered."
  }

  // Reports Generation & Export
  fun generateReport(
    type: ReportType,
    startDateMillis: Long,
    endDateMillis: Long,
    departmentFilterId: Long? = null,
  ) {
    viewModelScope.launch {
      val profile = authRepo.getChurchProfile()
      val churchName = profile?.churchName ?: "ChurchDesk"
      val address = profile?.address ?: ""
      val symbol = profile?.currencySymbol ?: "₦"
      val datePattern = profile?.dateFormat ?: "dd MMM yyyy"
      val start = Formatters.startOfDay(startDateMillis)
      val end = Formatters.endOfDay(endDateMillis)
      val rangeLabel = "${Formatters.formatDate(start, datePattern)} – ${Formatters.formatDate(end, datePattern)}"

      val members = membershipRepo.allMembers.first().filter { !it.isArchived }
      val departments = membershipRepo.departments.first()
      val deptMap = departments.associateBy { it.id }
      val workers = membershipRepo.workers.first()
      val sessions = ministryRepo.attendanceSessions.first()
      val records = ministryRepo.allAttendanceRecords.first()
      val visitors = ministryRepo.visitors.first()
      val followUps = ministryRepo.followUps.first()
      val txs = opsRepo.transactions.first()
      val assets = opsRepo.assets.first()

      val report = when (type) {
        ReportType.MEMBERSHIP -> {
          val filtered = members.filter {
            (departmentFilterId == null || it.departmentId == departmentFilterId) &&
              it.dateJoined in start..end
          }
          val list = if (filtered.isEmpty() && members.isNotEmpty()) {
            // Show all matching department if joined filter returned empty? No, respect date range accurately!
            filtered
          } else {
            filtered
          }
          GeneratedReportData(
            title = "Membership Report",
            subtitle = "Registered members joined within selected range",
            churchName = churchName,
            churchAddress = address,
            dateRangeLabel = rangeLabel,
            summaryCards = listOf(
              "Matched Members" to list.size.toString(),
              "Total Directory" to members.size.toString(),
              "Active" to list.count { it.status == "ACTIVE" }.toString(),
              "New Converts" to list.count { it.category.equals("New convert", ignoreCase = true) }.toString(),
            ),
            headers = listOf("Full Name", "Phone", "Category", "Department", "Status", "Joined"),
            rows = list.map { m ->
              listOf(
                m.fullName,
                m.phoneNumber,
                m.category,
                m.departmentId?.let { deptMap[it]?.name } ?: "Unassigned",
                m.status,
                Formatters.formatDate(m.dateJoined, datePattern),
              )
            },
          )
        }

        ReportType.ATTENDANCE -> {
          val filtered = sessions.filter { it.serviceDate in start..end }
          val totalVisitors = filtered.sumOf { it.visitorCount }
          val totalHeadcount = filtered.sumOf { s ->
            val recPresent = records.count { it.sessionId == s.id && it.status == "PRESENT" }
            val manual = s.menCount + s.womenCount + s.childrenCount
            maxOf(recPresent, manual) + s.visitorCount
          }
          GeneratedReportData(
            title = "Attendance Report",
            subtitle = "Service attendance sessions and headcounts",
            churchName = churchName,
            churchAddress = address,
            dateRangeLabel = rangeLabel,
            summaryCards = listOf(
              "Sessions" to filtered.size.toString(),
              "Total Attendance" to totalHeadcount.toString(),
              "Visitors" to totalVisitors.toString(),
              "Avg / Service" to if (filtered.isEmpty()) "0" else (totalHeadcount / filtered.size).toString(),
            ),
            headers = listOf("Service Title", "Type", "Date", "Present", "Visitors", "Total"),
            rows = filtered.map { s ->
              val recPresent = records.count { it.sessionId == s.id && it.status == "PRESENT" }
              val manual = s.menCount + s.womenCount + s.childrenCount
              val base = maxOf(recPresent, manual)
              listOf(
                s.title,
                s.serviceType.replace('_', ' '),
                Formatters.formatDate(s.serviceDate, datePattern),
                base.toString(),
                s.visitorCount.toString(),
                (base + s.visitorCount).toString(),
              )
            },
          )
        }

        ReportType.DEPARTMENTS -> {
          val filtered = departments.filter { departmentFilterId == null || it.id == departmentFilterId }
          GeneratedReportData(
            title = "Departments Report",
            subtitle = "Ministry units, leaders, and workforce distribution",
            churchName = churchName,
            churchAddress = address,
            dateRangeLabel = rangeLabel,
            summaryCards = listOf(
              "Departments" to filtered.size.toString(),
              "Active Depts" to filtered.count { it.isActive }.toString(),
              "Total Workers" to workers.size.toString(),
              "Active Workers" to workers.count { it.status == "ACTIVE" }.toString(),
            ),
            headers = listOf("Department", "Leader", "Workers", "Members", "Schedule"),
            rows = filtered.map { d ->
              listOf(
                d.name,
                d.leaderName.ifBlank { "Unassigned" },
                workers.count { it.departmentId == d.id }.toString(),
                members.count { it.departmentId == d.id }.toString(),
                d.meetingSchedule.ifBlank { "-" },
              )
            },
          )
        }

        ReportType.WORKERS -> {
          val memberMap = members.associateBy { it.id }
          val filtered = workers.filter { departmentFilterId == null || it.departmentId == departmentFilterId }
          GeneratedReportData(
            title = "Workers Report",
            subtitle = "Ministry workforce assignments and attendance",
            churchName = churchName,
            churchAddress = address,
            dateRangeLabel = rangeLabel,
            summaryCards = listOf(
              "Total Workers" to filtered.size.toString(),
              "Active" to filtered.count { it.status == "ACTIVE" }.toString(),
              "On Leave" to filtered.count { it.status == "ON_LEAVE" }.toString(),
              "Inactive" to filtered.count { it.status == "INACTIVE" }.toString(),
            ),
            headers = listOf("Worker Name", "Department", "Role", "Status", "Attended"),
            rows = filtered.map { w ->
              listOf(
                memberMap[w.memberId]?.fullName ?: "Member #${w.memberId}",
                deptMap[w.departmentId]?.name ?: "-",
                w.roleTitle,
                w.status,
                w.attendanceCount.toString(),
              )
            },
          )
        }

        ReportType.VISITORS -> {
          val filtered = visitors.filter { it.visitDate in start..end }
          GeneratedReportData(
            title = "Visitors Report",
            subtitle = "First-time guests and assimilation progress",
            churchName = churchName,
            churchAddress = address,
            dateRangeLabel = rangeLabel,
            summaryCards = listOf(
              "Total Visitors" to filtered.size.toString(),
              "Converted" to filtered.count { it.convertedMemberId != null }.toString(),
              "Pending Care" to filtered.count { it.followUpStatus == "PENDING" }.toString(),
              "Completed" to filtered.count { it.followUpStatus == "COMPLETED" }.toString(),
            ),
            headers = listOf("Name", "Phone", "Service", "Visit Date", "Status", "Converted"),
            rows = filtered.map { v ->
              listOf(
                v.fullName,
                v.phone,
                v.serviceAttended,
                Formatters.formatDate(v.visitDate, datePattern),
                v.followUpStatus.replace('_', ' '),
                if (v.convertedMemberId != null) "Yes" else "No",
              )
            },
          )
        }

        ReportType.FOLLOW_UP -> {
          val filtered = followUps.filter { it.followUpDate in start..end }
          GeneratedReportData(
            title = "Follow-Up Report",
            subtitle = "Pastoral care outreach and contact tracking",
            churchName = churchName,
            churchAddress = address,
            dateRangeLabel = rangeLabel,
            summaryCards = listOf(
              "Total Cases" to filtered.size.toString(),
              "Completed" to filtered.count { it.status == "COMPLETED" }.toString(),
              "Needs Attention" to filtered.count { it.status == "REQUIRES_FURTHER_ATTENTION" }.toString(),
              "Attempts" to filtered.sumOf { it.contactAttempts }.toString(),
            ),
            headers = listOf("Person", "Phone", "Assigned To", "Attempts", "Status", "Next Date"),
            rows = filtered.map { f ->
              listOf(
                f.subjectName,
                f.subjectPhone,
                f.assignedToName.ifBlank { "-" },
                f.contactAttempts.toString(),
                f.status.replace('_', ' '),
                f.nextFollowUpDate?.let { Formatters.formatDate(it, datePattern) } ?: "-",
              )
            },
          )
        }

        ReportType.INCOME -> {
          val filtered = txs.filter { it.type == TransactionType.INCOME.name && it.transactionDate in start..end }
          val total = filtered.sumOf { it.amountMinor }
          GeneratedReportData(
            title = "Income Report",
            subtitle = "Tithes, offerings, donations, and special seed",
            churchName = churchName,
            churchAddress = address,
            dateRangeLabel = rangeLabel,
            summaryCards = listOf(
              "Total Income" to Formatters.formatCurrency(total, symbol),
              "Entries" to filtered.size.toString(),
              "Tithes" to Formatters.formatCurrency(filtered.filter { it.category.equals("Tithes", true) }.sumOf { it.amountMinor }, symbol),
              "Offerings" to Formatters.formatCurrency(filtered.filter { it.category.equals("Offerings", true) }.sumOf { it.amountMinor }, symbol),
            ),
            headers = listOf("Date", "Category", "Method", "Reference", "Amount"),
            rows = filtered.map { t ->
              listOf(
                Formatters.formatDate(t.transactionDate, datePattern),
                t.category,
                t.paymentMethod.replace('_', ' '),
                t.referenceNumber.ifBlank { "-" },
                Formatters.formatCurrency(t.amountMinor, symbol),
              )
            },
          )
        }

        ReportType.EXPENSE -> {
          val filtered = txs.filter { it.type == TransactionType.EXPENSE.name && it.transactionDate in start..end }
          val total = filtered.sumOf { it.amountMinor }
          GeneratedReportData(
            title = "Expense Report",
            subtitle = "Operational, welfare, project, and ministry disbursements",
            churchName = churchName,
            churchAddress = address,
            dateRangeLabel = rangeLabel,
            summaryCards = listOf(
              "Total Expenses" to Formatters.formatCurrency(total, symbol),
              "Entries" to filtered.size.toString(),
            ),
            headers = listOf("Date", "Category", "Description", "Method", "Amount"),
            rows = filtered.map { t ->
              listOf(
                Formatters.formatDate(t.transactionDate, datePattern),
                t.category,
                t.description.ifBlank { "-" },
                t.paymentMethod.replace('_', ' '),
                Formatters.formatCurrency(t.amountMinor, symbol),
              )
            },
          )
        }

        ReportType.MONTHLY_FINANCIAL_SUMMARY -> {
          val filtered = txs.filter { it.transactionDate in start..end }
          val income = filtered.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountMinor }
          val expense = filtered.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountMinor }
          val grouped = filtered.groupBy { "${it.type}|${it.category}" }
          GeneratedReportData(
            title = "Financial Summary Report",
            subtitle = "Consolidated income, expenses, and net balance by category",
            churchName = churchName,
            churchAddress = address,
            dateRangeLabel = rangeLabel,
            summaryCards = listOf(
              "Total Income" to Formatters.formatCurrency(income, symbol),
              "Total Expenses" to Formatters.formatCurrency(expense, symbol),
              "Net Balance" to Formatters.formatCurrency(income - expense, symbol),
              "Transactions" to filtered.size.toString(),
            ),
            headers = listOf("Type", "Category", "Entries", "Total Amount"),
            rows = grouped.entries.sortedBy { it.key }.map { (key, list) ->
              val parts = key.split('|')
              listOf(
                parts[0],
                parts[1],
                list.size.toString(),
                Formatters.formatCurrency(list.sumOf { it.amountMinor }, symbol),
              )
            },
          )
        }

        ReportType.INVENTORY -> {
          val filtered = assets.filter { departmentFilterId == null || it.departmentId == departmentFilterId }
          val totalValue = filtered.sumOf { it.purchaseCostMinor * it.quantity }
          GeneratedReportData(
            title = "Inventory & Assets Report",
            subtitle = "Church property register, quantities, and valuation",
            churchName = churchName,
            churchAddress = address,
            dateRangeLabel = rangeLabel,
            summaryCards = listOf(
              "Asset Types" to filtered.size.toString(),
              "Total Units" to filtered.sumOf { it.quantity }.toString(),
              "Total Value" to Formatters.formatCurrency(totalValue, symbol),
              "In Maintenance" to filtered.count { it.status == "IN_MAINTENANCE" }.toString(),
            ),
            headers = listOf("Asset Name", "Category", "Qty", "Condition", "Status", "Unit Cost"),
            rows = filtered.map { a ->
              listOf(
                a.name,
                a.category.replace('_', ' '),
                a.quantity.toString(),
                a.condition,
                a.status.replace('_', ' '),
                Formatters.formatCurrency(a.purchaseCostMinor, symbol),
              )
            },
          )
        }
      }

      _previewReport.value = report
    }
  }

  fun shareReportPdf(onReady: (File, String, String) -> Unit) {
    val report = _previewReport.value ?: return
    viewModelScope.launch {
      container.reportExporter.exportPdfToCache(report)
        .onSuccess { file -> onReady(file, "application/pdf", report.title) }
        .onFailure { _feedback.value = "PDF export failed: ${it.message}" }
    }
  }

  fun shareReportCsv(onReady: (File, String, String) -> Unit) {
    val report = _previewReport.value ?: return
    viewModelScope.launch {
      container.reportExporter.exportCsvToCache(report)
        .onSuccess { file -> onReady(file, "text/csv", report.title) }
        .onFailure { _feedback.value = "CSV export failed: ${it.message}" }
    }
  }

  fun saveReportPdfToUri(uri: Uri) {
    val report = _previewReport.value ?: return
    viewModelScope.launch {
      container.reportExporter.exportPdfToUri(report, uri)
        .onSuccess { _feedback.value = "PDF report saved to device." }
        .onFailure { _feedback.value = "Failed to save PDF: ${it.message}" }
    }
  }

  fun saveReportCsvToUri(uri: Uri) {
    val report = _previewReport.value ?: return
    viewModelScope.launch {
      container.reportExporter.exportCsvToUri(report, uri)
        .onSuccess { _feedback.value = "CSV report saved to device." }
        .onFailure { _feedback.value = "Failed to save CSV: ${it.message}" }
    }
  }
}
