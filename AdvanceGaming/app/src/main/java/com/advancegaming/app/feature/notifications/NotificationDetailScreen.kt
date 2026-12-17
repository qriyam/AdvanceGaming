package com.advancegaming.app.feature.notifications

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.domain.model.NotificationType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationDetailScreen(
    notificationId: String,
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val notification = remember(state, notificationId) {
        (state as? UiState.Success)?.data?.firstOrNull { it.id == notificationId }
    }

    LaunchedEffect(notification) {
        if (notification != null && !notification.isRead) {
            viewModel.open(notification)
        }
    }

    if (notification == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (state is UiState.Loading) {
                CircularProgressIndicator()
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Text(
                        "নোটিফিকেশনটি পাওয়া যায়নি",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onBack) {
                        Text("ফিরে যান")
                    }
                }
            }
        }
    } else {
        val (icon, tint) = typeStyle(notification.type)
        val date = remember(notification.createdAt) {
            val sdf = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale("bn", "BD"))
            sdf.format(Date(notification.createdAt.toEpochMilli()))
        }
        val relativeTime = remember(notification.createdAt) {
            DateUtils.getRelativeTimeSpanString(
                notification.createdAt.toEpochMilli(),
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
            ).toString()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            // Header Card
            AgCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(tint.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(32.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tint.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = getCategoryLabel(notification.type),
                                style = MaterialTheme.typography.labelMedium,
                                color = tint,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = relativeTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Content Card
            AgCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = date,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        thickness = 1.dp
                    )

                    Text(
                        text = notification.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 26.sp
                    )
                }
            }

            // Action button if route is provided
            if (!notification.route.isNullOrBlank()) {
                Button(
                    onClick = { onOpenRoute(notification.route) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = getActionLabel(notification.route),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("তালিকায় ফিরে যান")
            }
        }
    }
}

private fun getCategoryLabel(t: NotificationType): String = when (t) {
    NotificationType.RegistrationConfirmed -> "রেজিস্ট্রেশন নিশ্চিত"
    NotificationType.ScheduleChanged -> "সময়সূচী পরিবর্তন"
    NotificationType.MatchReminder -> "ম্যাচ রিমাইন্ডার"
    NotificationType.RoomPublished -> "রুম বিবরণ"
    NotificationType.ResultPublished -> "ফলাফল ঘোষণা"
    NotificationType.DisputeUpdate -> "অভিযোগ আপডেট"
    NotificationType.PrizeAwarded -> "পুরস্কার বিতরণ"
    NotificationType.PayoutUpdate -> "পেআউট আপডেট"
    NotificationType.Announcement -> "অফিসিয়াল ঘোষণা"
}

private fun getActionLabel(route: String): String = when {
    route.startsWith("tournament") -> "টুর্নামেন্ট দেখুন"
    route.startsWith("match") -> "ম্যাচ বিস্তারিত দেখুন"
    route.contains("profile") -> "প্রোফাইল দেখুন"
    route.contains("leaderboard") -> "লিডারবোর্ড দেখুন"
    route.contains("team") -> "টিম দেখুন"
    else -> "বিস্তারিত দেখুন"
}
