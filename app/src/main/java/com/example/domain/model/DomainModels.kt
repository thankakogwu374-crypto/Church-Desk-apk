package com.example.domain.model

import kotlinx.serialization.Serializable

enum class ThemeMode(val label: String) {
  SYSTEM("System Default"),
  LIGHT("Light Sanctuary"),
  DARK("Night Watch Dark"),
}

enum class Gender(val label: String) {
  MALE("Male"),
  FEMALE("Female"),
}

enum class MemberStatus(val label: String) {
  ACTIVE("Active"),
  INACTIVE("Inactive"),
  TRANSFERRED("Transferred"),
  DECEASED("Deceased"),
}

enum class ServiceType(val label: String) {
  SUNDAY_SERVICE("Sunday Service"),
  MIDWEEK_SERVICE("Midweek Service"),
  PRAYER_MEETING("Prayer Meeting"),
  BIBLE_STUDY("Bible Study"),
  SPECIAL_PROGRAMME("Special Programme"),
  OTHER("Other Custom Service"),
}

enum class AttendanceStatus(val label: String) {
  PRESENT("Present"),
  ABSENT("Absent"),
  EXCUSED("Excused"),
}

enum class WorkerStatus(val label: String) {
  ACTIVE("Active"),
  INACTIVE("Inactive"),
  ON_LEAVE("On Leave"),
}

enum class TransactionType(val label: String) {
  INCOME("Income"),
  EXPENSE("Expense"),
}

enum class IncomeCategory(val label: String) {
  TITHES("Tithes"),
  OFFERINGS("Offerings"),
  DONATIONS("Donations"),
  SPECIAL_SEED("Special Seed"),
  FUNDRAISING("Fundraising"),
  OTHER_INCOME("Other Income"),
}

enum class ExpenseCategory(val label: String) {
  WELFARE("Welfare"),
  TRANSPORTATION("Transportation"),
  UTILITIES("Utilities"),
  MAINTENANCE("Maintenance"),
  CHURCH_PROJECTS("Church Projects"),
  MEDIA("Media"),
  OUTREACH("Outreach"),
  ADMINISTRATIVE("Administrative Expenses"),
  OTHER_EXPENSES("Other Expenses"),
}

enum class PaymentMethod(val label: String) {
  CASH("Cash"),
  BANK_TRANSFER("Bank Transfer"),
  POS_CARD("POS / Card"),
  CHEQUE("Cheque"),
  MOBILE_MONEY("Mobile Money"),
}

enum class FollowUpStatus(val label: String) {
  PENDING("Pending"),
  CONTACTED("Contacted"),
  VISITED("Visited"),
  COMPLETED("Completed"),
  REQUIRES_FURTHER_ATTENTION("Requires Further Attention"),
}

enum class EventCategory(val label: String) {
  WORSHIP("Worship Service"),
  CONFERENCE("Conference / Convention"),
  OUTREACH("Outreach / Evangelism"),
  YOUTH_FELLOWSHIP("Youth / Campus Fellowship"),
  WORKERS_MEETING("Workers Meeting"),
  TRAINING("Training / Seminar"),
  COMMUNITY("Community / Welfare"),
}

enum class EventStatus(val label: String) {
  UPCOMING("Upcoming"),
  ONGOING("Ongoing"),
  COMPLETED("Completed"),
  CANCELLED("Cancelled"),
}

enum class AssetCategory(val label: String) {
  MUSICAL_INSTRUMENTS("Musical Instruments"),
  SOUND_EQUIPMENT("Sound Equipment"),
  PROJECTORS("Projectors & Displays"),
  COMPUTERS("Computers & IT"),
  CHAIRS("Chairs & Seating"),
  TABLES("Tables & Pulpits"),
  GENERATORS("Generators & Power"),
  MUSICAL_ACCESSORIES("Musical Accessories"),
  VEHICLES("Vehicles"),
  OTHER("Other Equipment"),
}

enum class AssetCondition(val label: String) {
  EXCELLENT("Excellent"),
  GOOD("Good"),
  FAIR("Fair"),
  POOR("Poor"),
  DAMAGED("Damaged"),
}

enum class AssetStatus(val label: String) {
  ACTIVE("Active"),
  IN_MAINTENANCE("In Maintenance"),
  RETIRED("Retired"),
  DISPOSED("Disposed"),
}

enum class ReminderType(val label: String) {
  EVENT("Upcoming Event"),
  FOLLOW_UP("Scheduled Follow-Up"),
  OVERDUE_FOLLOW_UP("Overdue Follow-Up"),
  BIRTHDAY("Member Birthday"),
  ADMIN_TASK("Administrative Task"),
}

enum class PermissionCode(val label: String, val module: String, val description: String) {
  MEMBERS_VIEW("View Members", "Membership", "View member directory and profiles"),
  MEMBERS_MANAGE("Manage Members", "Membership", "Register, edit, archive, and delete members"),
  ATTENDANCE_VIEW("View Attendance", "Attendance", "View attendance sessions and reports"),
  ATTENDANCE_MANAGE("Record Attendance", "Attendance", "Create sessions and mark attendance"),
  DEPARTMENTS_VIEW("View Departments", "Departments", "View departments and worker rosters"),
  DEPARTMENTS_MANAGE("Manage Departments", "Departments", "Create departments and assign workers"),
  FINANCE_VIEW("View Finance", "Finance", "View income, expenses, and financial balances"),
  FINANCE_MANAGE("Manage Finance", "Finance", "Record, edit, and delete financial transactions"),
  FOLLOWUP_VIEW("View Follow-Up", "Follow-Up", "View visitors and follow-up schedules"),
  FOLLOWUP_MANAGE("Manage Follow-Up", "Follow-Up", "Register visitors and record follow-up progress"),
  PASTORAL_NOTES_VIEW("View Pastoral Notes", "Pastoral", "View confidential pastoral and counseling notes"),
  PASTORAL_NOTES_MANAGE("Edit Pastoral Notes", "Pastoral", "Write and update confidential pastoral notes"),
  EVENTS_VIEW("View Events", "Events", "View church calendar and event programmes"),
  EVENTS_MANAGE("Manage Events", "Events", "Create, edit, delete events and event attendance"),
  INVENTORY_VIEW("View Inventory", "Inventory", "View church assets and maintenance logs"),
  INVENTORY_MANAGE("Manage Inventory", "Inventory", "Add assets and record maintenance"),
  REPORTS_EXPORT("Generate & Export Reports", "Reports", "Generate, preview, and export PDF/CSV reports"),
  ADMIN_USERS("Manage Users & Roles", "Administration", "Manage local accounts, roles, and permissions"),
  ADMIN_BACKUP("Backup & Restore", "Administration", "Create and restore full database backups"),
  ADMIN_SETTINGS("Church Settings", "Administration", "Edit church profile, currency, and security settings"),
}

data class CurrencyOption(val code: String, val symbol: String, val name: String)

object SupportedCurrencies {
  val all = listOf(
    CurrencyOption("NGN", "₦", "Nigerian Naira (₦)"),
    CurrencyOption("USD", "$", "US Dollar ($)"),
    CurrencyOption("GBP", "£", "British Pound (£)"),
    CurrencyOption("EUR", "€", "Euro (€)"),
    CurrencyOption("GHS", "₵", "Ghanaian Cedi (₵)"),
    CurrencyOption("KES", "KSh", "Kenyan Shilling (KSh)"),
    CurrencyOption("ZAR", "R", "South African Rand (R)"),
  )
}

object SupportedDateFormats {
  val all = listOf(
    "dd MMM yyyy" to "10 Dec 2026",
    "dd/MM/yyyy" to "10/12/2026",
    "MM/dd/yyyy" to "12/10/2026",
    "yyyy-MM-dd" to "2026-12-10",
  )
}

data class DashboardSummary(
  val totalMembers: Int = 0,
  val activeMembers: Int = 0,
  val newMembersThisMonth: Int = 0,
  val totalWorkers: Int = 0,
  val totalDepartments: Int = 0,
  val todaysAttendance: Int = 0,
  val upcomingEventsCount: Int = 0,
  val outstandingFollowUpsCount: Int = 0,
  val overdueFollowUpsCount: Int = 0,
  val monthlyIncomeMinor: Long = 0L,
  val monthlyExpensesMinor: Long = 0L,
  val totalIncomeMinor: Long = 0L,
  val totalExpensesMinor: Long = 0L,
) {
  val monthlyBalanceMinor: Long get() = monthlyIncomeMinor - monthlyExpensesMinor
  val overallBalanceMinor: Long get() = totalIncomeMinor - totalExpensesMinor
}

enum class ReportType(val label: String, val description: String) {
  MEMBERSHIP("Membership Report", "Full roster breakdown by category, status, and department"),
  ATTENDANCE("Attendance Report", "Service headcounts, member attendance rates, and visitor counts"),
  DEPARTMENTS("Department Report", "Department roster sizes, leaders, and activity logs"),
  WORKERS("Workers Report", "Active, inactive, and on-leave ministry workers"),
  VISITORS("Visitors Report", "First-time visitors, sources, and conversion status"),
  FOLLOW_UP("Follow-Up Report", "Follow-up outcomes, contact attempts, and overdue care"),
  INCOME("Income Report", "Tithes, offerings, donations, and seed breakdown"),
  EXPENSE("Expense Report", "Operational, welfare, project, and outreach disbursements"),
  MONTHLY_FINANCIAL_SUMMARY("Monthly Financial Summary", "Consolidated income, expenses, and net balance"),
  INVENTORY("Inventory & Assets Report", "Church equipment valuation, conditions, and maintenance"),
}

@Serializable
data class BackupValidationResult(
  val isValid: Boolean,
  val churchName: String = "",
  val formatVersion: Int = 0,
  val dbVersion: Int = 0,
  val createdAt: Long = 0L,
  val isEncrypted: Boolean = false,
  val memberCount: Int = 0,
  val transactionCount: Int = 0,
  val sessionCount: Int = 0,
  val departmentCount: Int = 0,
  val visitorCount: Int = 0,
  val eventCount: Int = 0,
  val assetCount: Int = 0,
  val errorMessage: String? = null,
)
