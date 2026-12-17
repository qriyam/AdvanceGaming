package com.advancegaming.app.feature.mymatches

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.advancegaming.app.core.utils.TimeFormat
import com.advancegaming.app.domain.model.MatchStatus
import com.advancegaming.app.domain.model.MyMatch

@Composable
fun MyMatchesScreen(onOpenMatch: (String) -> Unit, viewModel: MyMatchesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state !is UiState.Loading) isRefreshing = false
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }

    AgPullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            viewModel.load()
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.match_upcoming)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.match_completed)) })
            }
            when (val s = state) {
                UiState.Loading -> if (!isRefreshing) LoadingView()
                is UiState.Error -> ErrorState(onRetry = viewModel::load)
                is UiState.Success -> {
                    val list = if (tab == 0) s.data.filter { it.status != MatchStatus.Completed }.sortedBy { it.startTime }
                    else s.data.filter { it.status == MatchStatus.Completed }.sortedByDescending { it.startTime }
                    if (list.isEmpty()) {
                        EmptyState(stringResource(if (tab == 0) R.string.empty_upcoming_matches else R.string.empty_completed_matches), Modifier.padding(top = Spacing.xl))
                    } else LazyColumn(
                        contentPadding = PaddingValues(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(list, key = { it.id }) { m -> MyMatchCard(m) { onOpenMatch(m.id) } }
                    }
                }
            }
        }
    }
}

@Composable
fun MyMatchCard(m: MyMatch, onClick: () -> Unit) {
    AgCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.Top) {
            DateTile(m.startTime, m.region)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AgBadge(stringResource(m.status.labelRes()), m.status.color())
                    if (m.isSample) SampleDataTag()
                }
                Spacer(Modifier.height(4.dp))
                Text(m.tournamentTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    m.stage + " · " + stringResource(R.string.match_number, m.matchNumber),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                InfoLine(Icons.Filled.Schedule, TimeFormat.dateTime(m.startTime, m.region))
            }
        }
        if (m.status != MatchStatus.Completed) {
            Spacer(Modifier.height(Spacing.md))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(Spacing.sm))
            InfoLine(
                if (m.roomPublished) Icons.Filled.LockOpen else Icons.Filled.Lock,
                stringResource(if (m.roomPublished) R.string.room_published else R.string.room_locked),
                tint = if (m.roomPublished) AgColors.Success else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
