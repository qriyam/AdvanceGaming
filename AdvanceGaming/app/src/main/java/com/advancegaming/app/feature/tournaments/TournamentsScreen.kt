package com.advancegaming.app.feature.tournaments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.usecase.DateFilter
import com.advancegaming.app.domain.usecase.SortOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentsScreen(
    onOpenTournament: (String) -> Unit,
    viewModel: TournamentsViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var showSheet by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }

    var isRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(ui.result) {
        if (ui.result !is UiState.Loading) isRefreshing = false
    }

    AgPullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            viewModel.load()
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.padding(horizontal = Spacing.md).padding(top = Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                OutlinedTextField(
                    value = ui.filter.query,
                    onValueChange = { q -> viewModel.update { it.copy(query = q) } },
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    keyboardOptions = KeyboardOptions.Default,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    item {
                        AssistChip(
                            onClick = { showSheet = true },
                            label = { Text(stringResource(R.string.filters)) },
                            leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        )
                    }
                    item { Choice(ui.filter.format == null, stringResource(R.string.all)) { viewModel.update { it.copy(format = null) } } }
                    items(TournamentFormat.entries) { f ->
                        Choice(ui.filter.format == f, stringResource(f.labelRes())) { viewModel.update { it.copy(format = f) } }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    item { Choice(ui.filter.status == null, stringResource(R.string.all)) { viewModel.update { it.copy(status = null) } } }
                    items(listOf(TournamentStatus.RegistrationOpen, TournamentStatus.Live, TournamentStatus.Completed)) { s ->
                        Choice(ui.filter.status == s, stringResource(s.labelRes())) { viewModel.update { it.copy(status = s) } }
                    }
                }
            }
            when (val r = ui.result) {
                UiState.Loading -> if (!isRefreshing) LoadingView()
                is UiState.Error -> ErrorState(onRetry = viewModel::load)
                is UiState.Success -> if (r.data.isEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), horizontalAlignment = Alignment.CenterHorizontally) {
                        EmptyState(stringResource(R.string.no_results))
                        TextButton(onClick = viewModel::clearFilters) { Text(stringResource(R.string.clear_filters)) }
                    }
                } else LazyColumn(
                    contentPadding = PaddingValues(Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(r.data, key = { it.id }) { t -> TournamentCard(t, onClick = { onOpenTournament(t.id) }) }
                }
            }
        }
    }

    if (showSheet) {
        ModalBottomSheet(onDismissRequest = { showSheet = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.padding(horizontal = Spacing.lg).padding(bottom = Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(stringResource(R.string.filters), style = MaterialTheme.typography.titleLarge)

                Text(stringResource(R.string.filter_country), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Choice(ui.filter.region == null, stringResource(R.string.all)) { viewModel.update { it.copy(region = null) } }
                    Region.entries.forEach { c ->
                        Choice(ui.filter.region == c, stringResource(c.labelRes())) { viewModel.update { it.copy(region = c) } }
                    }
                }

                Text(stringResource(R.string.filter_date), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Choice(ui.filter.date == DateFilter.Any, stringResource(R.string.date_any)) { viewModel.update { it.copy(date = DateFilter.Any) } }
                    Choice(ui.filter.date == DateFilter.Today, stringResource(R.string.date_today)) { viewModel.update { it.copy(date = DateFilter.Today) } }
                    Choice(ui.filter.date == DateFilter.Next7Days, stringResource(R.string.date_week)) { viewModel.update { it.copy(date = DateFilter.Next7Days) } }
                }

                Text(stringResource(R.string.filter_sort), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Choice(ui.filter.sort == SortOption.Soonest, stringResource(R.string.sort_soonest)) { viewModel.update { it.copy(sort = SortOption.Soonest) } }
                    Choice(ui.filter.sort == SortOption.MostSlots, stringResource(R.string.sort_slots)) { viewModel.update { it.copy(sort = SortOption.MostSlots) } }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.free_only), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = ui.filter.freeOnly, onCheckedChange = { c -> viewModel.update { it.copy(freeOnly = c) } })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = viewModel::clearFilters, modifier = Modifier.weight(1f).height(48.dp), shape = MaterialTheme.shapes.medium) {
                        Text(stringResource(R.string.reset))
                    }
                    Button(onClick = { showSheet = false }, modifier = Modifier.weight(1f).height(48.dp), shape = MaterialTheme.shapes.medium) {
                        Text(stringResource(R.string.done))
                    }
                }
            }
        }
    }
}

@Composable
private fun Choice(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}
