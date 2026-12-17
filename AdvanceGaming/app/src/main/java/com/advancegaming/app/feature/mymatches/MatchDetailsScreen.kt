package com.advancegaming.app.feature.mymatches

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.core.utils.TimeFormat
import com.advancegaming.app.domain.model.DisputeReason
import com.advancegaming.app.domain.model.DisputeStatus
import com.advancegaming.app.domain.model.MyMatch
import com.advancegaming.app.domain.model.ResultDispute
import kotlinx.coroutines.launch

@Composable
fun MatchDetailsScreen(viewModel: MatchDetailsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val submitting by viewModel.submittingDispute.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showDisputeDialog by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbar.showSnackbar(context.getString(it)) }
    }

    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorState(onRetry = viewModel::load)
                is UiState.Success -> Content(
                    d = s.data,
                    onRefresh = viewModel::load,
                    onOpenDispute = { showDisputeDialog = true },
                    snackbar = snackbar,
                )
            }
        }
    }

    if (showDisputeDialog) {
        DisputeDialog(
            submitting = submitting,
            onDismiss = { showDisputeDialog = false },
            onSubmit = { reason, desc, proof ->
                viewModel.submitDispute(reason, desc, proof) {
                    showDisputeDialog = false
                }
            },
        )
    }
}

@Composable
private fun Content(
    d: MatchDetailsData,
    onRefresh: () -> Unit,
    onOpenDispute: () -> Unit,
    snackbar: SnackbarHostState,
) {
    val m = d.match
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                AgBadge(stringResource(m.status.labelRes()), m.status.color())
                if (m.isSample) SampleDataTag()
            }
            Text(m.tournamentTitle, style = MaterialTheme.typography.headlineMedium)
        }
        MatchInfo(m)
        if (m.resultPublished) {
            ResultAndDisputeCard(
                dispute = d.dispute,
                onOpenDispute = onOpenDispute,
            )
        }
        RoomCard(d.room, onRefresh, snackbar)
    }
}

@Composable
private fun MatchInfo(m: MyMatch) {
    AgCard {
        Info(stringResource(R.string.stage), m.stage)
        Info(stringResource(R.string.match_label), stringResource(R.string.match_number, m.matchNumber))
        Info(stringResource(R.string.match_time), TimeFormat.dateTime(m.startTime, m.region))
        Info(stringResource(R.string.result), stringResource(if (m.resultPublished) R.string.result_published else R.string.result_pending))
    }
}

@Composable
private fun Info(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.xs)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun RoomCard(room: RoomUi, onRefresh: () -> Unit, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val copiedMsg = stringResource(R.string.copied)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.room_title), style = MaterialTheme.typography.titleMedium)
        AgCard {
            when (room) {
                RoomUi.Locked -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.room_locked_title), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(Spacing.sm))
                    Text(stringResource(R.string.room_locked_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Spacing.md))
                    OutlinedButton(onClick = onRefresh, shape = MaterialTheme.shapes.medium) { Text(stringResource(R.string.check_again)) }
                }
                RoomUi.Failed -> {
                    Text(stringResource(R.string.room_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(Spacing.md))
                    OutlinedButton(onClick = onRefresh, shape = MaterialTheme.shapes.medium) { Text(stringResource(R.string.retry)) }
                }
                is RoomUi.Loaded -> {
                    var show by remember { mutableStateOf(false) }
                    val c = room.credentials
                    CredRow(stringResource(R.string.room_id), c.roomId, null) {
                        clipboard.setText(AnnotatedString(c.roomId)); scope.launch { snackbar.showSnackbar(copiedMsg) }
                    }
                    CredRow(
                        stringResource(R.string.room_password),
                        if (show) c.password else "••••••••",
                        stringResource(if (show) R.string.hide else R.string.show),
                        onToggle = { show = !show },
                    ) { clipboard.setText(AnnotatedString(c.password)); scope.launch { snackbar.showSnackbar(copiedMsg) } }
                    Spacer(Modifier.height(Spacing.sm))
                    Text(stringResource(R.string.room_warning), style = MaterialTheme.typography.bodyMedium, color = AgColors.Warning)
                }
            }
        }
    }
}

@Composable
private fun CredRow(label: String, value: String, toggleLabel: String?, onToggle: () -> Unit = {}, onCopy: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.xs)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (toggleLabel != null) TextButton(onClick = onToggle) { Text(toggleLabel) }
            TextButton(onClick = onCopy) { Text(stringResource(R.string.copy)) }
        }
    }
}

@Composable
private fun ResultAndDisputeCard(
    dispute: ResultDispute?,
    onOpenDispute: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.result), style = MaterialTheme.typography.titleMedium)
        AgCard {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.result_published), style = MaterialTheme.typography.titleMedium)
                AgBadge(stringResource(R.string.match_status_completed), AgColors.Success)
            }
            Spacer(Modifier.height(Spacing.xs))
            Text(
                stringResource(R.string.empty_leaderboard),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.sm))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(Spacing.sm))

            if (dispute != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Icon(
                        Icons.Filled.ReportProblem,
                        contentDescription = null,
                        tint = when (dispute.status) {
                            DisputeStatus.Resolved -> AgColors.Success
                            DisputeStatus.Rejected -> MaterialTheme.colorScheme.error
                            else -> AgColors.Warning
                        },
                    )
                    Column(Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            Text(
                                stringResource(R.string.dispute_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            AgBadge(
                                stringResource(dispute.status.labelRes()),
                                when (dispute.status) {
                                    DisputeStatus.Resolved -> AgColors.Success
                                    DisputeStatus.Rejected -> MaterialTheme.colorScheme.error
                                    else -> AgColors.Warning
                                },
                            )
                        }
                        Text(
                            stringResource(dispute.reason.labelRes()) + ": " + dispute.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        stringResource(R.string.dispute_action),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onOpenDispute,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(stringResource(R.string.dispute_action))
                    }
                }
            }
        }
    }
}

@Composable
private fun DisputeDialog(
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (DisputeReason, String, String?) -> Unit,
) {
    var selectedReason by remember { mutableStateOf(DisputeReason.ScoreMismatch) }
    var description by remember { mutableStateOf("") }
    var proofUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        title = { Text(stringResource(R.string.dispute_title)) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(stringResource(R.string.dispute_reason), style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DisputeReason.entries.forEach { r ->
                        FilterChip(
                            selected = selectedReason == r,
                            onClick = { selectedReason = r },
                            label = { Text(stringResource(r.labelRes())) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.xs))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.dispute_details)) },
                    placeholder = { Text(stringResource(R.string.dispute_details_hint)) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                )
                OutlinedTextField(
                    value = proofUrl,
                    onValueChange = { proofUrl = it },
                    label = { Text(stringResource(R.string.dispute_proof)) },
                    placeholder = { Text(stringResource(R.string.dispute_proof_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, description, proofUrl) },
                enabled = !submitting && description.trim().length >= 10,
                shape = MaterialTheme.shapes.medium,
            ) {
                if (submitting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(stringResource(R.string.dispute_submit))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private fun DisputeReason.labelRes(): Int = when (this) {
    DisputeReason.ScoreMismatch -> R.string.dispute_reason_score
    DisputeReason.WrongKillCount -> R.string.dispute_reason_kills
    DisputeReason.UnfairPlay -> R.string.dispute_reason_rules
    DisputeReason.Other -> R.string.dispute_reason_other
}

private fun DisputeStatus.labelRes(): Int = when (this) {
    DisputeStatus.Submitted, DisputeStatus.UnderReview -> R.string.dispute_status_under_review
    DisputeStatus.Resolved -> R.string.dispute_status_resolved
    DisputeStatus.Rejected -> R.string.dispute_status_rejected
}
