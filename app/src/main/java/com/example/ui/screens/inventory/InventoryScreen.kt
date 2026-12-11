package com.example.ui.screens.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.Formatters
import com.example.data.local.entity.Asset
import com.example.data.local.entity.Department
import com.example.data.local.entity.MaintenanceRecord
import com.example.domain.model.AssetCategory
import com.example.domain.model.AssetCondition
import com.example.domain.model.AssetStatus
import com.example.domain.model.PermissionCode
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.PermissionLockedCard
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MinistryViewModel
import com.example.ui.viewmodel.OperationsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
  mainViewModel: MainViewModel,
  ministryViewModel: MinistryViewModel,
  operationsViewModel: OperationsViewModel,
  onBack: () -> Unit,
) {
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val assets by operationsViewModel.assets.collectAsStateWithLifecycle()
  val departments by ministryViewModel.departments.collectAsStateWithLifecycle()
  val maintenance by operationsViewModel.maintenanceRecords.collectAsStateWithLifecycle()

  val symbol = profile?.currencySymbol ?: "₦"
  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"
  val deptMap = remember(departments) { departments.associateBy { it.id } }
  val canView = session.hasPermission(PermissionCode.INVENTORY_VIEW)
  val canManage = session.hasPermission(PermissionCode.INVENTORY_MANAGE)

  var search by remember { mutableStateOf("") }
  var selectedStatus by remember { mutableStateOf<String?>(null) }
  var showAssetDialog by remember { mutableStateOf(false) }
  var editingAsset by remember { mutableStateOf<Asset?>(null) }
  var deletingAsset by remember { mutableStateOf<Asset?>(null) }
  var maintenanceAsset by remember { mutableStateOf<Asset?>(null) }

  val filtered = remember(assets, search, selectedStatus) {
    val q = search.trim().lowercase()
    assets.filter { a ->
      (selectedStatus == null || a.status == selectedStatus) &&
        (q.isBlank() || a.name.lowercase().contains(q) || a.category.lowercase().contains(q) || a.location.lowercase().contains(q))
    }
  }

  val totalUnits = remember(assets) { assets.sumOf { it.quantity } }
  val totalValue = remember(assets) { assets.sumOf { it.purchaseCostMinor * it.quantity } }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Inventory & Church Assets") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
    floatingActionButton = {
      if (canManage) {
        FloatingActionButton(
          onClick = {
            editingAsset = null
            showAssetDialog = true
          },
          modifier = Modifier.testTag("add_asset_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Register Asset")
        }
      }
    },
  ) { padding ->
    if (!canView) {
      PermissionLockedCard(
        title = "Inventory Access Restricted",
        description = "Your role cannot view church property and inventory.",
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
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          KpiCard(
            title = "Total Units",
            value = totalUnits.toString(),
            subtitle = "${assets.size} asset items",
            icon = Icons.Rounded.Inventory2,
            modifier = Modifier.weight(1f),
          )
          KpiCard(
            title = "Asset Value",
            value = Formatters.formatCurrency(totalValue, symbol),
            icon = Icons.Rounded.Inventory2,
            accentColor = GoldAccent,
            isMonospace = true,
            modifier = Modifier.weight(1f),
          )
        }
      }

      item {
        SearchField(
          query = search,
          onQueryChange = { search = it },
          placeholder = "Search instruments, sound gear, chairs, location...",
          testTag = "inventory_search_input",
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(selected = selectedStatus == null, onClick = { selectedStatus = null }, label = { Text("All") })
          AssetStatus.entries.forEach { st ->
            FilterChip(
              selected = selectedStatus == st.name,
              onClick = { selectedStatus = if (selectedStatus == st.name) null else st.name },
              label = { Text(st.label) },
            )
          }
        }
      }

      if (filtered.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.Inventory2,
            title = "No Assets Registered",
            message = "Track musical instruments, sound equipment, generators, chairs, and maintenance logs.",
            actionLabel = if (canManage) "Register First Asset" else null,
            onAction = if (canManage) {
              {
                editingAsset = null
                showAssetDialog = true
              }
            } else null,
          )
        }
      } else {
        items(filtered, key = { it.id }) { asset ->
          val maintCount = maintenance.count { it.assetId == asset.id }
          Card(
            modifier = Modifier.fillMaxWidth().clickable { maintenanceAsset = asset },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${asset.name} (x${asset.quantity})", style = MaterialTheme.typography.titleMedium)
                  Text(
                    "${asset.category.replace('_', ' ')} • ${asset.location}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    "Condition: ${asset.condition} • Dept: ${asset.departmentId?.let { deptMap[it]?.name } ?: "General"} • Unit: ${Formatters.formatCurrency(asset.purchaseCostMinor, symbol)}",
                    style = MaterialTheme.typography.labelSmall,
                  )
                }
                StatusPill(
                  text = asset.status.replace('_', ' '),
                  containerColor = if (asset.status == "ACTIVE") EmeraldSuccessContainer else AmberWarningContainer,
                  contentColor = if (asset.status == "ACTIVE") EmeraldSuccess else AmberWarning,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(onClick = { maintenanceAsset = asset }) {
                  Icon(Icons.Rounded.Build, null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Maintenance ($maintCount)")
                }
                if (canManage) {
                  Row {
                    IconButton(onClick = {
                      editingAsset = asset
                      showAssetDialog = true
                    }) { Icon(Icons.Rounded.Edit, "Edit Asset") }
                    IconButton(onClick = { deletingAsset = asset }) {
                      Icon(Icons.Rounded.Delete, "Delete Asset", tint = MaterialTheme.colorScheme.error)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAssetDialog) {
    AssetFormDialog(
      existing = editingAsset,
      departments = departments,
      currencySymbol = symbol,
      datePattern = datePattern,
      onDismiss = { showAssetDialog = false },
      onSave = { asset ->
        operationsViewModel.saveAsset(asset) { showAssetDialog = false }
      },
    )
  }

  maintenanceAsset?.let { asset ->
    MaintenanceHistoryDialog(
      asset = asset,
      records = maintenance.filter { it.assetId == asset.id },
      currencySymbol = symbol,
      datePattern = datePattern,
      canManage = canManage,
      onDismiss = { maintenanceAsset = null },
      onAddRecord = { record, newStatus ->
        operationsViewModel.recordMaintenance(record, newStatus) { }
      },
    )
  }

  deletingAsset?.let { asset ->
    ConfirmActionDialog(
      title = "Delete Asset",
      message = "Remove '${asset.name}' and its maintenance history?",
      confirmLabel = "Delete",
      onConfirm = {
        operationsViewModel.deleteAsset(asset.id)
        deletingAsset = null
      },
      onDismiss = { deletingAsset = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssetFormDialog(
  existing: Asset?,
  departments: List<Department>,
  currencySymbol: String,
  datePattern: String,
  onDismiss: () -> Unit,
  onSave: (Asset) -> Unit,
) {
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var category by remember { mutableStateOf(existing?.category ?: AssetCategory.SOUND_EQUIPMENT.name) }
  var quantity by remember { mutableStateOf((existing?.quantity ?: 1).toString()) }
  var purchaseDate by remember { mutableStateOf(existing?.purchaseDate ?: System.currentTimeMillis()) }
  var costText by remember { mutableStateOf(existing?.let { Formatters.formatMinorToEditable(it.purchaseCostMinor) } ?: "0") }
  var condition by remember { mutableStateOf(existing?.condition ?: AssetCondition.GOOD.name) }
  var location by remember { mutableStateOf(existing?.location ?: "Main Sanctuary") }
  var departmentId by remember { mutableStateOf(existing?.departmentId) }
  var status by remember { mutableStateOf(existing?.status ?: AssetStatus.ACTIVE.name) }
  var notes by remember { mutableStateOf(existing?.notes ?: "") }

  var catExpanded by remember { mutableStateOf(false) }
  var condExpanded by remember { mutableStateOf(false) }
  var deptExpanded by remember { mutableStateOf(false) }
  var statusExpanded by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Register Asset" else "Edit Asset") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Asset Name *") }, singleLine = true)
        ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
          OutlinedTextField(
            value = AssetCategory.entries.firstOrNull { it.name == category }?.label ?: category,
            onValueChange = {},
            readOnly = true,
            label = { Text("Category") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
            AssetCategory.entries.forEach { c ->
              DropdownMenuItem(text = { Text(c.label) }, onClick = { category = c.name; catExpanded = false })
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = quantity,
            onValueChange = { quantity = it.filter(Char::isDigit) },
            label = { Text("Qty") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = costText,
            onValueChange = { costText = it },
            label = { Text("Unit Cost ($currencySymbol)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1.5f),
          )
        }
        DatePickerField(label = "Purchase Date", selectedMillis = purchaseDate, datePattern = datePattern, onDateSelected = { purchaseDate = it })
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, singleLine = true)
        ExposedDropdownMenuBox(expanded = condExpanded, onExpandedChange = { condExpanded = it }) {
          OutlinedTextField(
            value = AssetCondition.entries.firstOrNull { it.name == condition }?.label ?: condition,
            onValueChange = {},
            readOnly = true,
            label = { Text("Condition") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = condExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = condExpanded, onDismissRequest = { condExpanded = false }) {
            AssetCondition.entries.forEach { c ->
              DropdownMenuItem(text = { Text(c.label) }, onClick = { condition = c.name; condExpanded = false })
            }
          }
        }
        ExposedDropdownMenuBox(expanded = deptExpanded, onExpandedChange = { deptExpanded = it }) {
          OutlinedTextField(
            value = departments.firstOrNull { it.id == departmentId }?.name ?: "General Church",
            onValueChange = {},
            readOnly = true,
            label = { Text("Assigned Department") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = deptExpanded, onDismissRequest = { deptExpanded = false }) {
            DropdownMenuItem(text = { Text("General Church") }, onClick = { departmentId = null; deptExpanded = false })
            departments.forEach { d ->
              DropdownMenuItem(text = { Text(d.name) }, onClick = { departmentId = d.id; deptExpanded = false })
            }
          }
        }
        ExposedDropdownMenuBox(expanded = statusExpanded, onExpandedChange = { statusExpanded = it }) {
          OutlinedTextField(
            value = AssetStatus.entries.firstOrNull { it.name == status }?.label ?: status,
            onValueChange = {},
            readOnly = true,
            label = { Text("Asset Status") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
            AssetStatus.entries.forEach { s ->
              DropdownMenuItem(text = { Text(s.label) }, onClick = { status = s.name; statusExpanded = false })
            }
          }
        }
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
      }
    },
    confirmButton = {
      Button(onClick = {
        if (name.isNotBlank()) {
          onSave(
            (existing ?: Asset(name = "")).copy(
              name = name.trim(),
              category = category,
              quantity = (quantity.toIntOrNull() ?: 1).coerceAtLeast(1),
              purchaseDate = purchaseDate,
              purchaseCostMinor = Formatters.parseAmountToMinor(costText) ?: 0L,
              condition = condition,
              location = location.trim().ifBlank { "Main Sanctuary" },
              departmentId = departmentId,
              status = status,
              notes = notes.trim(),
            )
          )
        }
      }) { Text("Save") }
    },
    dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun MaintenanceHistoryDialog(
  asset: Asset,
  records: List<MaintenanceRecord>,
  currencySymbol: String,
  datePattern: String,
  canManage: Boolean,
  onDismiss: () -> Unit,
  onAddRecord: (MaintenanceRecord, String?) -> Unit,
) {
  var desc by remember { mutableStateOf("") }
  var costText by remember { mutableStateOf("0") }
  var tech by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${asset.name} • Maintenance") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (canManage) {
          OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Work Done / Issue *") })
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = costText,
              onValueChange = { costText = it },
              label = { Text("Cost ($currencySymbol)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = tech,
              onValueChange = { tech = it },
              label = { Text("Performed By") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          Button(
            onClick = {
              if (desc.isNotBlank()) {
                onAddRecord(
                  MaintenanceRecord(
                    assetId = asset.id,
                    description = desc.trim(),
                    costMinor = Formatters.parseAmountToMinor(costText) ?: 0L,
                    performedBy = tech.trim(),
                  ),
                  AssetStatus.ACTIVE.name,
                )
                desc = ""
                costText = "0"
                tech = ""
              }
            },
            modifier = Modifier.fillMaxWidth(),
          ) { Text("Log Maintenance") }
        }
        Text("History (${records.size})", style = MaterialTheme.typography.titleSmall)
        if (records.isEmpty()) {
          Text("No maintenance history recorded yet.", style = MaterialTheme.typography.bodySmall)
        } else {
          records.forEach { r ->
            Column {
              Text(r.description, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
              Text(
                "${Formatters.formatDate(r.maintenanceDate, datePattern)} • ${Formatters.formatCurrency(r.costMinor, currencySymbol)} • ${r.performedBy.ifBlank { "Staff" }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}
