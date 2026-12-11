package com.example.ui.screens.reports

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ChurchDeskApp
import com.example.core.util.Formatters
import com.example.domain.model.PermissionCode
import com.example.domain.model.ReportType
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PermissionLockedCard
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MinistryViewModel
import com.example.ui.viewmodel.OperationsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
  mainViewModel: MainViewModel,
  ministryViewModel: MinistryViewModel,
  operationsViewModel: OperationsViewModel,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val app = context.applicationContext as ChurchDeskApp
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val departments by ministryViewModel.departments.collectAsStateWithLifecycle()
  val previewReport by operationsViewModel.previewReport.collectAsStateWithLifecycle()

  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"
  val canExport = session.hasPermission(PermissionCode.REPORTS_EXPORT)
  val canViewFinance = session.hasPermission(PermissionCode.FINANCE_VIEW)

  val availableTypes = remember(canViewFinance) {
    ReportType.entries.filter { type ->
      val isFinancial = type == ReportType.INCOME || type == ReportType.EXPENSE || type == ReportType.MONTHLY_FINANCIAL_SUMMARY
      !isFinancial || canViewFinance
    }
  }

  var selectedType by remember { mutableStateOf(availableTypes.first()) }
  var startDate by remember { mutableStateOf(Formatters.startOfMonth()) }
  var endDate by remember { mutableStateOf(System.currentTimeMillis()) }
  var deptFilterId by remember { mutableStateOf<Long?>(null) }
  var deptExpanded by remember { mutableStateOf(false) }

  val savePdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
    uri?.let { operationsViewModel.saveReportPdfToUri(it) }
  }
  val saveCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
    uri?.let { operationsViewModel.saveReportCsvToUri(it) }
  }

  LaunchedEffect(selectedType, startDate, endDate, deptFilterId) {
    operationsViewModel.generateReport(selectedType, startDate, endDate, deptFilterId)
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Reports & Analytics") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    if (!canExport) {
      PermissionLockedCard(
        title = "Reports Access Restricted",
        description = "Your current role does not have permission to generate or export church reports.",
        modifier = Modifier.padding(padding).padding(16.dp),
      )
      return@Scaffold
    }

    LazyColumn(
      modifier = Modifier.padding(padding).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text("Select Report Type", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          availableTypes.forEach { t ->
            FilterChip(
              selected = selectedType == t,
              onClick = { selectedType = t },
              label = { Text(t.label) },
              modifier = Modifier.testTag("report_chip_${t.name.lowercase()}"),
            )
          }
        }
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Filters & Date Range", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              DatePickerField(
                label = "From Date",
                selectedMillis = startDate,
                datePattern = datePattern,
                onDateSelected = { startDate = it },
                modifier = Modifier.weight(1f),
              )
              DatePickerField(
                label = "To Date",
                selectedMillis = endDate,
                datePattern = datePattern,
                onDateSelected = { endDate = it },
                modifier = Modifier.weight(1f),
              )
            }
            ExposedDropdownMenuBox(expanded = deptExpanded, onExpandedChange = { deptExpanded = it }) {
              OutlinedTextField(
                value = departments.firstOrNull { it.id == deptFilterId }?.name ?: "All Departments",
                onValueChange = {},
                readOnly = true,
                label = { Text("Department Filter (Optional)") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
              )
              ExposedDropdownMenu(expanded = deptExpanded, onDismissRequest = { deptExpanded = false }) {
                DropdownMenuItem(text = { Text("All Departments") }, onClick = { deptFilterId = null; deptExpanded = false })
                departments.forEach { d ->
                  DropdownMenuItem(text = { Text(d.name) }, onClick = { deptFilterId = d.id; deptExpanded = false })
                }
              }
            }
          }
        }
      }

      val report = previewReport
      if (report != null) {
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = {
                operationsViewModel.shareReportPdf { file, mime, title ->
                  context.startActivity(app.container.reportExporter.createShareIntent(file, mime, title))
                }
              },
              modifier = Modifier.weight(1f).testTag("export_share_pdf_button"),
            ) {
              Icon(Icons.Rounded.PictureAsPdf, null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Share PDF")
            }
            OutlinedButton(
              onClick = {
                operationsViewModel.shareReportCsv { file, mime, title ->
                  context.startActivity(app.container.reportExporter.createShareIntent(file, mime, title))
                }
              },
              modifier = Modifier.weight(1f).testTag("export_share_csv_button"),
            ) {
              Icon(Icons.Rounded.Share, null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Share CSV")
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = { savePdfLauncher.launch("${selectedType.name.lowercase()}_report.pdf") },
              modifier = Modifier.weight(1f).testTag("save_pdf_button"),
            ) {
              Icon(Icons.Rounded.SaveAlt, null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save PDF")
            }
            OutlinedButton(
              onClick = { saveCsvLauncher.launch("${selectedType.name.lowercase()}_report.csv") },
              modifier = Modifier.weight(1f).testTag("save_csv_button"),
            ) {
              Icon(Icons.Rounded.TableChart, null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save CSV")
            }
          }
        }

        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(report.title, style = MaterialTheme.typography.titleLarge)
              Text("${report.churchName} • ${report.dateRangeLabel}", style = MaterialTheme.typography.bodySmall)
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                report.summaryCards.forEach { (k, v) ->
                  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                      Text(k, style = MaterialTheme.typography.labelSmall)
                      Text(v, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                  }
                }
              }
              HorizontalDivider()
              if (report.rows.isEmpty()) {
                EmptyStateCard(
                  icon = Icons.Rounded.Description,
                  title = "No Records in Selected Range",
                  message = "Adjust the date range or add records to populate this report.",
                )
              } else {
                Text(
                  text = report.headers.joinToString("  |  "),
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
                report.rows.take(25).forEach { row ->
                  Text(
                    text = row.joinToString("  •  "),
                    style = MaterialTheme.typography.bodySmall,
                  )
                  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }
                if (report.rows.size > 25) {
                  Text(
                    "Showing 25 of ${report.rows.size} rows. Export PDF or CSV for the complete table.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      } else {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.Assessment,
            title = "Generating Report",
            message = "Preparing offline report data...",
          )
        }
      }
    }
  }
}
