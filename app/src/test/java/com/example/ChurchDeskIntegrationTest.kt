package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.backup.BackupManager
import com.example.core.export.GeneratedReportData
import com.example.core.export.ReportExporter
import com.example.core.security.PasswordHasher
import com.example.data.local.ChurchDeskDatabase
import com.example.data.local.entity.AttendanceSession
import com.example.data.local.entity.Event
import com.example.data.local.entity.FinancialTransaction
import com.example.data.local.entity.Member
import com.example.data.local.entity.Visitor
import com.example.data.repository.AuthRepository
import com.example.data.repository.MembershipRepository
import com.example.data.repository.MinistryRepository
import com.example.data.repository.OperationsRepository
import com.example.domain.model.PermissionCode
import com.example.domain.model.TransactionType
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChurchDeskIntegrationTest {
  private lateinit var context: Context
  private lateinit var db: ChurchDeskDatabase
  private lateinit var authRepo: AuthRepository
  private lateinit var membershipRepo: MembershipRepository
  private lateinit var ministryRepo: MinistryRepository
  private lateinit var opsRepo: OperationsRepository

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, ChurchDeskDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    runBlocking { ChurchDeskDatabase.ensureSeeded(db) }
    authRepo = AuthRepository(db)
    membershipRepo = MembershipRepository(db)
    ministryRepo = MinistryRepository(db)
    opsRepo = OperationsRepository(db)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `manifest does not declare unnecessary internet permission`() {
    val pkgInfo = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
    val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
    assertFalse("App must remain 100% offline without INTERNET permission", permissions.contains(Manifest.permission.INTERNET))
  }

  @Test
  fun `database seeds default roles departments and categories`() = runBlocking {
    val roles = db.coreDao().getAllRoles()
    val depts = db.membershipDao().getAllDepartments()
    val categories = db.membershipDao().getAllMembershipCategories()

    assertEquals(6, roles.size)
    assertEquals(10, depts.size)
    assertEquals(6, categories.size)
    assertTrue(depts.any { it.name == "Choir" })
    assertTrue(depts.any { it.name == "Children's department" })
  }

  @Test
  fun `pbkdf2 authentication and role based permissions work`() = runBlocking {
    val created = authRepo.setupInitialChurchAndAdmin(
      churchName = "Covenant Chapel",
      pastorName = "Pastor Ade",
      currencyCode = "NGN",
      currencySymbol = "₦",
      adminFullName = "John Admin",
      adminUsername = "jadmin",
      adminPassword = "secret123",
      enableBiometric = false,
    )
    assertTrue(created.isSuccess)
    val user = created.getOrThrow()
    assertFalse(user.passwordHash == "secret123")
    assertTrue(PasswordHasher.verifyPassword("secret123", user.passwordHash, user.passwordSalt))

    assertTrue(authRepo.authenticate("jadmin", "secret123").isSuccess)
    assertTrue(authRepo.authenticate("jadmin", "wrong").isFailure)

    val workerRole = db.coreDao().getAllRoles().first { it.name == "General Worker" }
    val workerPerms = authRepo.getPermissionCodesForRole(workerRole.id)
    assertFalse(workerPerms.contains(PermissionCode.FINANCE_VIEW.name))
    assertFalse(workerPerms.contains(PermissionCode.PASTORAL_NOTES_VIEW.name))
  }

  @Test
  fun `member persistence attendance duplicate prevention finance and visitor conversion`() = runBlocking {
    val memberId = membershipRepo.saveMember(
      Member(fullName = "Grace Okafor", phoneNumber = "08031234567", category = "Worker"),
      "Admin",
    ).getOrThrow()

    val saved = db.membershipDao().getMemberById(memberId)
    assertNotNull(saved)
    assertEquals("Grace Okafor", saved?.fullName)

    val sessionId = ministryRepo.saveAttendanceSession(
      AttendanceSession(title = "Sunday First Service", serviceDate = System.currentTimeMillis(), visitorCount = 3),
      "Admin",
    ).getOrThrow()

    val firstMark = ministryRepo.markMemberAttendance(sessionId, memberId, "PRESENT", allowUpdateIfExists = false)
    assertTrue(firstMark.isSuccess)

    val duplicateMark = ministryRepo.markMemberAttendance(sessionId, memberId, "PRESENT", allowUpdateIfExists = false)
    assertTrue(duplicateMark.isFailure)

    opsRepo.saveTransaction(
      FinancialTransaction(type = TransactionType.INCOME.name, category = "Tithes", amountMinor = 500_000L),
      "Admin",
    ).getOrThrow()
    opsRepo.saveTransaction(
      FinancialTransaction(type = TransactionType.EXPENSE.name, category = "Welfare", amountMinor = 150_000L),
      "Admin",
    ).getOrThrow()

    val txs = opsRepo.transactions.first()
    val balance = txs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountMinor } -
      txs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountMinor }
    assertEquals(350_000L, balance)

    val visitorId = ministryRepo.saveVisitor(
      Visitor(fullName = "Daniel Musa", phone = "08090001111"),
      "Admin",
      autoCreateFollowUp = true,
    ).getOrThrow()
    assertEquals(1, ministryRepo.followUps.first().size)

    val convertedId = ministryRepo.convertVisitorToMember(visitorId, "First timer", null, "Admin").getOrThrow()
    assertNotNull(db.membershipDao().getMemberById(convertedId))

    ministryRepo.saveEvent(
      Event(title = "Night of Worship", startDateTime = System.currentTimeMillis() + 3600_000L, venue = "Main Hall"),
      "Admin",
    ).getOrThrow()
    assertEquals(1, ministryRepo.events.first().size)
  }

  @Test
  fun `encrypted backup validation and full restore preserve records`() {
    runBlocking {
      membershipRepo.saveMember(Member(fullName = "Samuel Bello", phoneNumber = "08111112222"), "Admin").getOrThrow()
      opsRepo.saveTransaction(
        FinancialTransaction(type = TransactionType.INCOME.name, category = "Offerings", amountMinor = 250_000L),
        "Admin",
      ).getOrThrow()

      val backupMgr = BackupManager(context, db)
      val (backupFile, manifest) = backupMgr.createLocalBackupFile("StrongPass99").getOrThrow()
      assertTrue(manifest.encrypted)
      assertEquals(1, manifest.memberCount)

      val validation = backupMgr.validateBackupFile(backupFile)
      assertTrue(validation.isValid)
      assertTrue(validation.isEncrypted)
      assertEquals(1, validation.memberCount)

      // Wrong password must fail cleanly
      val wrongPwdRestore = backupMgr.restoreBackupFromFile(backupFile, "WrongPassword")
      assertTrue(wrongPwdRestore.isFailure)

      // Clear database, then restore with correct password
      db.clearAllTables()
      ChurchDeskDatabase.ensureSeeded(db)
      assertEquals(0, db.membershipDao().getAllMembers().size)

      val restored = backupMgr.restoreBackupFromFile(backupFile, "StrongPass99")
      assertTrue(restored.isSuccess)
      assertEquals(1, db.membershipDao().getAllMembers().size)
      assertEquals("Samuel Bello", db.membershipDao().getAllMembers().first().fullName)
      assertEquals(1, db.operationsDao().getAllTransactions().size)

      backupFile.delete()
    }
  }

  @Test
  fun `offline pdf and csv report exporter creates valid files`() {
    runBlocking {
      val exporter = ReportExporter(context)
      val report = GeneratedReportData(
        title = "Monthly Financial Summary",
        subtitle = "Offline verification report",
        churchName = "Grace Sanctuary",
        churchAddress = "12 Hope Avenue",
        dateRangeLabel = "01 Dec 2026 - 10 Dec 2026",
        summaryCards = listOf("Income" to "₦5,000.00", "Expense" to "₦1,500.00"),
        headers = listOf("Type", "Category", "Amount"),
        rows = listOf(listOf("INCOME", "Tithes", "₦5,000.00"), listOf("EXPENSE", "Welfare", "₦1,500.00")),
      )

      val pdfFile: File = exporter.exportPdfToCache(report).getOrThrow()
      val csvFile: File = exporter.exportCsvToCache(report).getOrThrow()

      assertTrue(pdfFile.exists() && pdfFile.length() > 100L)
      assertTrue(pdfFile.readText().startsWith("%PDF-"))
      assertTrue(csvFile.exists() && csvFile.readText().contains("Grace Sanctuary"))
      pdfFile.delete()
      csvFile.delete()
    }
  }
}
