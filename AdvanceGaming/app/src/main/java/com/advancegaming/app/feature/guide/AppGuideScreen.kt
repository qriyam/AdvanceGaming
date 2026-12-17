package com.advancegaming.app.feature.guide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.AgCard
import com.advancegaming.app.core.designsystem.Spacing

data class GuideItem(
    val icon: ImageVector,
    val titleRes: Int,
    val summaryRes: Int,
    val detailsRes: Int,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppGuideScreen(onBack: () -> Unit) {
    val items = remember {
        listOf(
            GuideItem(
                icon = Icons.Filled.EmojiEvents,
                titleRes = R.string.guide_tournaments_title,
                summaryRes = R.string.guide_tournaments_summary,
                detailsRes = R.string.guide_tournaments_details,
            ),
            GuideItem(
                icon = Icons.Filled.Badge,
                titleRes = R.string.guide_uid_title,
                summaryRes = R.string.guide_uid_summary,
                detailsRes = R.string.guide_uid_details,
            ),
            GuideItem(
                icon = Icons.Filled.Groups,
                titleRes = R.string.guide_team_title,
                summaryRes = R.string.guide_team_summary,
                detailsRes = R.string.guide_team_details,
            ),
            GuideItem(
                icon = Icons.Filled.VpnKey,
                titleRes = R.string.guide_room_title,
                summaryRes = R.string.guide_room_summary,
                detailsRes = R.string.guide_room_details,
            ),
            GuideItem(
                icon = Icons.Filled.Leaderboard,
                titleRes = R.string.guide_score_title,
                summaryRes = R.string.guide_score_summary,
                detailsRes = R.string.guide_score_details,
            ),
            GuideItem(
                icon = Icons.Filled.Gavel,
                titleRes = R.string.guide_dispute_title,
                summaryRes = R.string.guide_dispute_summary,
                detailsRes = R.string.guide_dispute_details,
            ),
            GuideItem(
                icon = Icons.Filled.AccountBalanceWallet,
                titleRes = R.string.guide_prize_title,
                summaryRes = R.string.guide_prize_summary,
                detailsRes = R.string.guide_prize_details,
            ),
            GuideItem(
                icon = Icons.Filled.Security,
                titleRes = R.string.guide_fairplay_title,
                summaryRes = R.string.guide_fairplay_summary,
                detailsRes = R.string.guide_fairplay_details,
            ),
        )
    }

    var expandedIndex by remember { mutableStateOf<Int?>(0) } // প্রথমটি খোলা থাকবে

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        // ইন্ট্রো হেডার কার্ড
        AgCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Icon(
                    Icons.Filled.HelpOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                )
                Column {
                    Text(
                        stringResource(R.string.guide_header_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        stringResource(R.string.guide_header_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Text(
            stringResource(R.string.guide_section_features),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = Spacing.xs),
        )

        // গাইড কার্ড তালিকা
        items.forEachIndexed { index, item ->
            val isExpanded = expandedIndex == index
            AgCard(onClick = { expandedIndex = if (isExpanded) null else index }) {
                Column(Modifier.fillMaxWidth().padding(Spacing.xs)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isExpanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    item.icon,
                                    contentDescription = null,
                                    tint = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(item.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                stringResource(item.summaryRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(Modifier.padding(top = Spacing.sm)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(Modifier.height(Spacing.sm))
                            Text(
                                stringResource(item.detailsRes),
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
