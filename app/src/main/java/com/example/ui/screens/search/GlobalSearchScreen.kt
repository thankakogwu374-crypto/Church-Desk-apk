package com.example.ui.screens.search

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.Formatters
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SearchField
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
  mainViewModel: MainViewModel,
  onBack: () -> Unit,
  onOpenMembers: () -> Unit,
  onOpenDepartments: () -> Unit,
  onOpenFinance: () -> Unit,
  onOpenEvents: () -> Unit,
  onOpenFollowUps: () -> Unit,
  onOpenInventory: () -> Unit,
) {
  val query by mainViewModel.searchQuery.collectAsStateWithLifecycle()
  val results by mainViewModel.globalSearchResults.collectAsStateWithLifecycle()
  val profile by mainViewModel.churchProfile.collectAsStateWithLifecycle()
  val symbol = profile?.currencySymbol ?: "₦"
  val datePattern = profile?.dateFormat ?: "dd MMM yyyy"

  var scopeFilter by remember { mutableStateOf("ALL") }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Global Offline Search") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    Column(modifier = Modifier.padding(padding).fillMaxSize()) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        SearchField(
          query = query,
          onQueryChange = { mainViewModel.updateSearchQuery(it) },
          placeholder = "Search members, workers, departments, events, transactions, visitors, assets...",
          testTag = "global_search_input",
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            "ALL" to "All (${results.totalCount})",
            "MEMBERS" to "Members (${results.members.size})",
            "WORKERS" to "Workers (${results.workers.size})",
            "DEPTS" to "Depts (${results.departments.size})",
            "FINANCE" to "Finance (${results.transactions.size})",
            "EVENTS" to "Events (${results.events.size})",
            "VISITORS" to "Visitors (${results.visitors.size})",
            "ASSETS" to "Assets (${results.assets.size})",
          ).forEach { (key, label) ->
            FilterChip(selected = scopeFilter == key, onClick = { scopeFilter = key }, label = { Text(label) })
          }
        }
      }

      if (query.isBlank()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.Rounded.Search,
            title = "Search Entire Local Database",
            message = "Type any name, phone number, category, department, event venue, asset, or transaction reference.",
          )
        }
      } else if (results.totalCount == 0) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.Rounded.Search,
            title = "No Matches Found",
            message = "No local records matched \"$query\".",
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (scopeFilter == "ALL" || scopeFilter == "MEMBERS") {
            items(results.members, key = { "m_${it.id}" }) { m ->
              SearchResultCard("Member", m.fullName, "${m.category} • ${m.phoneNumber}", onOpenMembers)
            }
          }
          if (scopeFilter == "ALL" || scopeFilter == "WORKERS") {
            items(results.workers, key = { "w_${it.first.id}" }) { (w, m) ->
              SearchResultCard("Worker", m?.fullName ?: "Member #${w.memberId}", "${w.roleTitle} • ${w.status}", onOpenDepartments)
            }
          }
          if (scopeFilter == "ALL" || scopeFilter == "DEPTS") {
            items(results.departments, key = { "d_${it.id}" }) { d ->
              SearchResultCard("Department", d.name, "Leader: ${d.leaderName.ifBlank { "Unassigned" }}", onOpenDepartments)
            }
          }
          if (scopeFilter == "ALL" || scopeFilter == "FINANCE") {
            items(results.transactions, key = { "t_${it.id}" }) { t ->
              SearchResultCard(
                t.type,
                "${t.category} • ${Formatters.formatCurrency(t.amountMinor, symbol)}",
                "${Formatters.formatDate(t.transactionDate, datePattern)} • ${t.description.ifBlank { t.paymentMethod }}",
                onOpenFinance,
              )
            }
          }
          if (scopeFilter == "ALL" || scopeFilter == "EVENTS") {
            items(results.events, key = { "e_${it.id}" }) { e ->
              SearchResultCard("Event", e.title, "${Formatters.formatDateTime(e.startDateTime, datePattern)} • ${e.venue}", onOpenEvents)
            }
          }
          if (scopeFilter == "ALL" || scopeFilter == "VISITORS") {
            items(results.visitors, key = { "v_${it.id}" }) { v ->
              SearchResultCard("Visitor", v.fullName, "${v.phone} • ${v.serviceAttended}", onOpenFollowUps)
            }
          }
          if (scopeFilter == "ALL" || scopeFilter == "ASSETS") {
            items(results.assets, key = { "a_${it.id}" }) { a ->
              SearchResultCard("Asset", "${a.name} (x${a.quantity})", "${a.category.replace('_', ' ')} • ${a.location}", onOpenInventory)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SearchResultCard(
  badge: String,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(badge.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
      Text(title, style = MaterialTheme.typography.titleMedium)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
