package com.advancegaming.app.feature.notifications

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.advancegaming.app.domain.model.NotificationType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.domain.model.AppNotification
import com.advancegaming.app.domain.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(private val repo: NotificationRepository) : ViewModel() {
    val state: StateFlow<UiState<List<AppNotification>>> = repo.notifications
        .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun open(n: AppNotification) { viewModelScope.launch { if (!n.isRead) repo.markRead(n.id) } }
    fun markAllRead() { viewModelScope.launch { repo.markAllRead() } }
}

@Composable
fun NotificationsScreen(
    onOpenNotification: (String) -> Unit = {},
    onOpenRoute: (String) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state !is UiState.Loading) isRefreshing = false
    }

    AgPullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
        },
        modifier = Modifier.fillMaxSize()
    ) {
        when (val s = state) {
            UiState.Loading -> if (!isRefreshing) LoadingView()
            is UiState.Error -> ErrorState(onRetry = {})
            is UiState.Success -> if (s.data.isEmpty()) {
                EmptyState(stringResource(R.string.empty_notifications), Modifier.padding(top = Spacing.xl))
            } else Column(Modifier.fillMaxSize()) {
                if (s.data.any { !it.isRead }) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.sm), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = viewModel::markAllRead) { Text(stringResource(R.string.mark_all_read)) }
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(s.data, key = { it.id }) { n ->
                        NotificationRow(n) {
                            viewModel.open(n)
                            onOpenNotification(n.id)
                        }
                    }
                }
            }
        }
    }
}

internal fun typeStyle(t: NotificationType): Pair<ImageVector, Color> = when (t) {
    NotificationType.RegistrationConfirmed -> Icons.Filled.CheckCircle to AgColors.Success
    NotificationType.ScheduleChanged -> Icons.Filled.Schedule to AgColors.Warning
    NotificationType.MatchReminder -> Icons.Filled.Timer to AgColors.Accent
    NotificationType.RoomPublished -> Icons.Filled.LockOpen to AgColors.Success
    NotificationType.ResultPublished -> Icons.Filled.Leaderboard to AgColors.Accent
    NotificationType.DisputeUpdate -> Icons.Filled.Gavel to AgColors.Warning
    NotificationType.PrizeAwarded -> Icons.Filled.EmojiEvents to AgColors.Warning
    NotificationType.PayoutUpdate -> Icons.Filled.Payments to AgColors.Accent
    NotificationType.Announcement -> Icons.Filled.Campaign to AgColors.Accent
}

@Composable
private fun NotificationRow(n: AppNotification, onClick: () -> Unit) {
    val (icon, tint) = typeStyle(n.type)
    AgCard(
        onClick = onClick,
        containerColor = if (n.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.Top) {
            IconTile(icon, tint = tint)
            Column(Modifier.weight(1f)) {
                Text(
                    n.title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (n.isRead) FontWeight.Medium else FontWeight.Bold,
                )
                Text(n.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Spacing.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        DateUtils.getRelativeTimeSpanString(n.createdAt.toEpochMilli(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (n.isSample) SampleDataTag()
                }
            }
            if (!n.isRead) Box(Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        }
    }
}
