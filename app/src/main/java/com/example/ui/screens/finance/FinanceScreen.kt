package com.example.ui.screens.finance

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.local.entity.FinancialTransaction
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.IncomeCategory
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PermissionCode
import com.example.domain.model.TransactionType
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.PermissionLockedCard
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.OperationsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
  mainViewModel: MainViewModel,
  operationsViewModel: OperationsViewModel,
  initialOpenIncome: Boolean = false,
  initialOpenExpense: Boolean = false,
) {
  val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val transactions by operationsViewModel.transactions.collectAsStateWithLifecycle()

  val symbol = profile?.currencySymbol ?: "₦"
  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"
  val canView = session.hasPermission(PermissionCode.FINANCE_VIEW)
  val canManage = session.hasPermission(PermissionCode.FINANCE_MANAGE)

  var typeFilter by remember { mutableStateOf<String?>(null) }
  var periodFilter by remember { mutableStateOf("MONTHLY") } // DAILY, WEEKLY, MONTHLY, ALL
  var searchQuery by remember { mutableStateOf("") }

  var showTxDialog by remember { mutableStateOf((initialOpenIncome || initialOpenExpense) && canManage) }
  var defaultTxType by remember {
    mutableStateOf(if (initialOpenExpense) TransactionType.EXPENSE else TransactionType.INCOME)
  }
  var editingTx by remember { mutableStateOf<FinancialTransaction?>(null) }
  var deletingTx by remember { mutableStateOf<FinancialTransaction?>(null) }

  LaunchedEffect(initialOpenIncome, initialOpenExpense) {
    if ((initialOpenIncome || initialOpenExpense) && canManage) {
      editingTx = null
      defaultTxType = if (initialOpenExpense) TransactionType.EXPENSE else TransactionType.INCOME
      showTxDialog = true
    }
  }

  val periodStart = remember(periodFilter) {
    val now = System.currentTimeMillis()
    when (periodFilter) {
      "DAILY" -> Formatters.startOfDay(now)
      "WEEKLY" -> Formatters.startOfWeek(now)
      "MONTHLY" -> Formatters.startOfMonth(now)
      else -> 0L
    }
  }

  val periodTransactions = remember(transactions, periodStart) {
    transactions.filter { it.transactionDate >= periodStart }
  }
  val periodIncome = remember(periodTransactions) {
    periodTransactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountMinor }
  }
  val periodExpense = remember(periodTransactions) {
    periodTransactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountMinor }
  }
  val overallBalance = remember(transactions) {
    val inc = transactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountMinor }
    val exp = transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountMinor }
    inc - exp
  }

  val displayed = remember(periodTransactions, typeFilter, searchQuery) {
    val q = searchQuery.trim().lowercase()
    periodTransactions.filter { tx ->
      (typeFilter == null || tx.type == typeFilter) &&
        (q.isBlank() || tx.category.lowercase().contains(q) || tx.description.lowercase().contains(q) ||
          tx.referenceNumber.lowercase().contains(q))
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text("Financial Ledger")
            Text(
              "Offline record keeping (${profile?.currencyCode ?: "NGN"})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
      )
    },
    floatingActionButton = {
      if (canManage && canView) {
        FloatingActionButton(
          onClick = {
            editingTx = null
            defaultTxType = TransactionType.INCOME
            showTxDialog = true
          },
          modifier = Modifier.testTag("add_transaction_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Record Transaction")
        }
      }
    },
  ) { padding ->
    if (!canView) {
      PermissionLockedCard(
        title = "Financial Records Restricted",
        description = "Access to church income, expenses, and financial balances is restricted to authorized finance roles.",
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
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf("DAILY" to "Today", "WEEKLY" to "This Week", "MONTHLY" to "This Month", "ALL" to "All Time").forEach { (key, label) ->
            FilterChip(selected = periodFilter == key, onClick = { periodFilter = key }, label = { Text(label) })
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
              title = "Period Income",
              value = Formatters.formatCurrency(periodIncome, symbol),
              icon = Icons.Rounded.ArrowDownward,
              accentColor = EmeraldSuccess,
              isMonospace = true,
              modifier = Modifier.weight(1f),
            )
            KpiCard(
              title = "Period Expenses",
              value = Formatters.formatCurrency(periodExpense, symbol),
              icon = Icons.Rounded.ArrowUpward,
              accentColor = CrimsonError,
              isMonospace = true,
              modifier = Modifier.weight(1f),
            )
          }
          KpiCard(
            title = "Current Overall Church Balance",
            value = Formatters.formatCurrency(overallBalance, symbol),
            subtitle = "Period net: ${Formatters.formatCurrency(periodIncome - periodExpense, symbol)}",
            icon = Icons.Rounded.AccountBalanceWallet,
            accentColor = GoldAccent,
            isMonospace = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      if (canManage) {
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = {
                editingTx = null
                defaultTxType = TransactionType.INCOME
                showTxDialog = true
              },
              modifier = Modifier.weight(1f).testTag("record_income_button"),
            ) {
              Icon(Icons.Rounded.ArrowDownward, null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Record Income")
            }
            OutlinedButton(
              onClick = {
                editingTx = null
                defaultTxType = TransactionType.EXPENSE
                showTxDialog = true
              },
              modifier = Modifier.weight(1f).testTag("record_expense_button"),
            ) {
              Icon(Icons.Rounded.ArrowUpward, null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Record Expense")
            }
          }
        }
      }

      item {
        SearchField(
          query = searchQuery,
          onQueryChange = { searchQuery = it },
          placeholder = "Search category, description, or reference...",
          testTag = "finance_search_input",
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("All") })
          FilterChip(
            selected = typeFilter == TransactionType.INCOME.name,
            onClick = { typeFilter = TransactionType.INCOME.name },
            label = { Text("Income") },
          )
          FilterChip(
            selected = typeFilter == TransactionType.EXPENSE.name,
            onClick = { typeFilter = TransactionType.EXPENSE.name },
            label = { Text("Expenses") },
          )
        }
      }

      if (displayed.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.AccountBalanceWallet,
            title = "No Financial Transactions",
            message = "Record tithes, offerings, donations, and church expenses to maintain clear financial books.",
          )
        }
      } else {
        items(displayed, key = { it.id }) { tx ->
          val isIncome = tx.type == TransactionType.INCOME.name
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  StatusPill(
                    text = if (isIncome) "INCOME" else "EXPENSE",
                    containerColor = if (isIncome) EmeraldSuccessContainer else CrimsonErrorContainer,
                    contentColor = if (isIncome) EmeraldSuccess else CrimsonError,
                  )
                  Text(tx.category, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  Formatters.formatCurrency(tx.amountMinor, symbol),
                  style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                  color = if (isIncome) EmeraldSuccess else CrimsonError,
                )
                if (tx.description.isNotBlank()) {
                  Text(tx.description, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                  buildString {
                    append(Formatters.formatDate(tx.transactionDate, datePattern))
                    append(" • ")
                    append(tx.paymentMethod.replace('_', ' '))
                    if (tx.referenceNumber.isNotBlank()) append(" • Ref: ${tx.referenceNumber}")
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (canManage) {
                IconButton(onClick = {
                  editingTx = tx
                  showTxDialog = true
                }) {
                  Icon(Icons.Rounded.Edit, contentDescription = "Edit transaction")
                }
                IconButton(onClick = { deletingTx = tx }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "Delete transaction", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showTxDialog) {
    TransactionFormDialog(
      existing = editingTx,
      initialType = defaultTxType,
      currencySymbol = symbol,
      datePattern = datePattern,
      onDismiss = { showTxDialog = false },
      onSave = { tx ->
        operationsViewModel.saveTransaction(tx) { showTxDialog = false }
      },
    )
  }

  deletingTx?.let { target ->
    ConfirmActionDialog(
      title = "Delete Transaction",
      message = "Delete ${target.category} (${Formatters.formatCurrency(target.amountMinor, symbol)})?",
      confirmLabel = "Delete",
      onConfirm = {
        operationsViewModel.deleteTransaction(target.id)
        deletingTx = null
      },
      onDismiss = { deletingTx = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionFormDialog(
  existing: FinancialTransaction?,
  initialType: TransactionType,
  currencySymbol: String,
  datePattern: String,
  onDismiss: () -> Unit,
  onSave: (FinancialTransaction) -> Unit,
) {
  var txType by remember {
    mutableStateOf(
      existing?.let { runCatching { TransactionType.valueOf(it.type) }.getOrDefault(initialType) } ?: initialType
    )
  }
  val categoryOptions = if (txType == TransactionType.INCOME) {
    IncomeCategory.entries.map { it.label }
  } else {
    ExpenseCategory.entries.map { it.label }
  }
  var category by remember(txType) {
    mutableStateOf(
      existing?.category?.takeIf { it in categoryOptions } ?: categoryOptions.first()
    )
  }
  var amountText by remember {
    mutableStateOf(existing?.let { Formatters.formatMinorToEditable(it.amountMinor) } ?: "")
  }
  var description by remember { mutableStateOf(existing?.description ?: "") }
  var date by remember { mutableStateOf(existing?.transactionDate ?: System.currentTimeMillis()) }
  var paymentMethod by remember { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.CASH.name) }
  var reference by remember { mutableStateOf(existing?.referenceNumber ?: "") }
  var catExpanded by remember { mutableStateOf(false) }
  var methodExpanded by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Record Financial Transaction" else "Edit Transaction") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TransactionType.entries.forEach { t ->
            FilterChip(
              selected = txType == t,
              onClick = { txType = t },
              label = { Text(t.label) },
            )
          }
        }
        ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
          OutlinedTextField(
            value = category,
            onValueChange = {},
            readOnly = true,
            label = { Text("Category *") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
            categoryOptions.forEach { cat ->
              DropdownMenuItem(text = { Text(cat) }, onClick = { category = cat; catExpanded = false })
            }
          }
        }
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it; error = null },
          label = { Text("Amount ($currencySymbol) *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
        )
        DatePickerField(
          label = "Transaction Date",
          selectedMillis = date,
          datePattern = datePattern,
          onDateSelected = { date = it },
        )
        ExposedDropdownMenuBox(expanded = methodExpanded, onExpandedChange = { methodExpanded = it }) {
          OutlinedTextField(
            value = PaymentMethod.entries.firstOrNull { it.name == paymentMethod }?.label ?: paymentMethod,
            onValueChange = {},
            readOnly = true,
            label = { Text("Payment Method") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = methodExpanded, onDismissRequest = { methodExpanded = false }) {
            PaymentMethod.entries.forEach { m ->
              DropdownMenuItem(text = { Text(m.label) }, onClick = { paymentMethod = m.name; methodExpanded = false })
            }
          }
        }
        OutlinedTextField(
          value = reference,
          onValueChange = { reference = it },
          label = { Text("Reference Number (Optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description / Notes") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) {
          Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val minor = Formatters.parseAmountToMinor(amountText)
          if (minor == null || minor <= 0L) {
            error = "Enter a valid positive amount."
            return@Button
          }
          onSave(
            (existing ?: FinancialTransaction(type = txType.name, category = category, amountMinor = minor)).copy(
              type = txType.name,
              category = category,
              amountMinor = minor,
              description = description.trim(),
              transactionDate = date,
              paymentMethod = paymentMethod,
              referenceNumber = reference.trim(),
            )
          )
        },
        modifier = Modifier.testTag("save_tx_button"),
      ) { Text("Save") }
    },
    dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
