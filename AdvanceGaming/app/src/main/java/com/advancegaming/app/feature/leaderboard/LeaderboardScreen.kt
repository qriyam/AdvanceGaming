package com.advancegaming.app.feature.leaderboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.domain.model.LeaderboardEntry

@Composable
fun LeaderboardScreen(viewModel: LeaderboardViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state !is UiState.Loading) isRefreshing = false
    }

    LaunchedEffect(Unit) { viewModel.load() }

    AgPullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            viewModel.load()
        },
        modifier = Modifier.fillMaxSize()
    ) {
        when (val s = state) {
            UiState.Loading -> if (!isRefreshing) LoadingView()
            is UiState.Error -> ErrorState(onRetry = viewModel::load)
            is UiState.Success -> {
                val ui = s.data
                if (ui.tournaments.isEmpty()) {
                    EmptyState(stringResource(R.string.empty_leaderboard), Modifier.padding(top = Spacing.xl))
                } else Column(Modifier.fillMaxSize()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        items(ui.tournaments, key = { it.id }) { t ->
                            FilterChip(
                                selected = ui.selectedId == t.id,
                                onClick = { viewModel.select(t.id) },
                                label = { Text(t.title) },
                            )
                        }
                    }
                    when (val e = ui.entries) {
                        UiState.Loading -> LoadingView()
                        is UiState.Error -> ErrorState(onRetry = viewModel::reloadEntries)
                        is UiState.Success -> if (e.data.isEmpty()) {
                            EmptyState(stringResource(R.string.empty_leaderboard), Modifier.padding(top = Spacing.xl))
                        } else Table(e.data)
                    }
                }
            }
        }
    }
}

@Composable
private fun Table(rows: List<LeaderboardEntry>) {
    LazyColumn(contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm), modifier = Modifier.fillMaxSize()) {
        if (rows.any { it.isSample }) item {
            Row(Modifier.padding(bottom = Spacing.sm), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SampleDataTag()
                Text(stringResource(R.string.lb_tiebreak), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (rows.size >= 3) item { Podium(rows.take(3)) }
        item { HeaderRow() }
        items(if (rows.size >= 3) rows.drop(3) else rows, key = { it.rank }) { r -> EntryRow(r) }
    }
}

private const val W_RANK = 0.12f
private const val W_NAME = 0.40f
private const val W_PL = 0.14f
private const val W_KILLS = 0.16f
private const val W_PTS = 0.18f

@Composable
private fun HeaderRow() {
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.sm, vertical = Spacing.sm)) {
        HeaderCell(stringResource(R.string.lb_rank), W_RANK)
        HeaderCell(stringResource(R.string.lb_team), W_NAME, TextAlign.Start)
        HeaderCell(stringResource(R.string.lb_placement), W_PL)
        HeaderCell(stringResource(R.string.lb_kills), W_KILLS)
        HeaderCell(stringResource(R.string.lb_points), W_PTS)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
}

@Composable
private fun RowScope.HeaderCell(text: String, weight: Float, align: TextAlign = TextAlign.Center) {
    Text(text, Modifier.weight(weight), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = align)
}

@Composable
private fun EntryRow(r: LeaderboardEntry) {
    val bg = when {
        r.isMine -> AgColors.Accent.copy(alpha = 0.12f)
        r.rank <= 3 -> AgColors.Accent.copy(alpha = 0.05f)
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    Row(Modifier.fillMaxWidth().background(bg).padding(horizontal = Spacing.sm, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            r.rank.toString(), Modifier.weight(W_RANK), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium, color = if (r.rank <= 3) AgColors.Accent else MaterialTheme.colorScheme.onSurface,
        )
        Text(r.name, Modifier.weight(W_NAME), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
        Text(r.placement.toString(), Modifier.weight(W_PL), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        Text(r.kills.toString(), Modifier.weight(W_KILLS), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        Text(r.totalPoints.toString(), Modifier.weight(W_PTS), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
}

@Composable
private fun Podium(top: List<LeaderboardEntry>) {
    // দেখানোর ক্রম: ২য়, ১ম, ৩য়
    val order = listOf(top.getOrNull(1), top.getOrNull(0), top.getOrNull(2))
    val heights = listOf(96.dp, 124.dp, 80.dp)
    val medals = listOf(Color(0xFF9CA3AF), Color(0xFFF59E0B), Color(0xFFB45309))
    Row(
        Modifier.fillMaxWidth().padding(vertical = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.Bottom,
    ) {
        order.forEachIndexed { i, e ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (e != null) {
                    Text(e.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                    Text(
                        e.totalPoints.toString() + " " + stringResource(R.string.lb_points),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Box(
                        Modifier.fillMaxWidth().height(heights[i])
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                            .background(medals[i].copy(alpha = 0.16f)),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            Modifier.padding(top = Spacing.sm).size(32.dp).clip(CircleShape).background(medals[i]),
                            contentAlignment = Alignment.Center,
                        ) { Text(e.rank.toString(), color = Color.White, style = MaterialTheme.typography.titleSmall) }
                    }
                } else Spacer(Modifier.height(heights[i]))
            }
        }
    }
}
