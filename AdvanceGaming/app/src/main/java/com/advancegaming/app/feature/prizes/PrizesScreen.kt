package com.advancegaming.app.feature.prizes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.core.utils.Money
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.feature.auth.AgPrimaryButton
import com.advancegaming.app.feature.auth.AgTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrizesScreen(viewModel: PrizesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var requestFor by remember { mutableStateOf<PrizeAllocation?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    LaunchedEffect(Unit) { viewModel.events.collect { snackbar.showSnackbar(context.getString(it)) } }

    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorState(onRetry = viewModel::load)
                is UiState.Success -> Content(s.data, busy, onAdd = { showAdd = true }, onRequest = { requestFor = it })
            }
        }
    }

    val data = (state as? UiState.Success)?.data
    if (showAdd) {
        ModalBottomSheet(onDismissRequest = { showAdd = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            var type by remember { mutableStateOf(PayoutType.Bkash) }
            var holder by remember { mutableStateOf("") }
            var number by remember { mutableStateOf("") }
            Column(
                Modifier.padding(horizontal = Spacing.lg).padding(bottom = Spacing.lg).imePadding(),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(stringResource(R.string.add_method), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.method_type), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    PayoutType.entries.forEach { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) }) }
                }
                AgTextField(holder, { holder = it.take(60) }, stringResource(R.string.holder_name))
                AgTextField(number, { number = it.filter(Char::isDigit).take(11) }, stringResource(R.string.account_number), keyboardType = KeyboardType.Phone)
                Text(stringResource(R.string.payout_privacy_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AgPrimaryButton(stringResource(R.string.save), busy) {
                    viewModel.addMethod(type, holder, number) { showAdd = false }
                }
            }
        }
    }

    requestFor?.let { prize ->
        var selected by remember { mutableStateOf<String?>(null) }
        val methods = data?.methods.orEmpty()
        AlertDialog(
            onDismissRequest = { requestFor = null },
            title = { Text(stringResource(R.string.request_payout)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(Money.format(prize.amountMinor, prize.currency), style = MaterialTheme.typography.titleMedium)
                    if (methods.isEmpty()) Text(stringResource(R.string.add_method_first))
                    else {
                        Text(stringResource(R.string.choose_method), style = MaterialTheme.typography.labelLarge)
                        methods.forEach { m ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = selected == m.id, onClick = { selected = m.id })
                                Text(m.type.label + " · " + m.maskedNumber)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selected != null && !busy,
                    onClick = { val id = selected ?: return@TextButton; requestFor = null; viewModel.requestPayout(prize.id, id) },
                ) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = { TextButton(onClick = { requestFor = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun Content(d: PrizesData, busy: Boolean, onAdd: () -> Unit, onRequest: (PrizeAllocation) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        AgCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                if (d.enabled) SampleDataTag() else AgBadge(stringResource(R.string.status_closed), AgColors.Warning)
                Text(
                    stringResource(if (d.enabled) R.string.payouts_preview else R.string.payouts_disabled),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Section(stringResource(R.string.prizes_section)) {
            if (d.prizes.isEmpty()) EmptyState(stringResource(R.string.no_prizes))
            d.prizes.forEach { p ->
                AgCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        AgBadge(stringResource(p.status.labelRes()), p.status.color())
                        if (p.isSample) SampleDataTag()
                    }
                    Spacer(Modifier.height(Spacing.sm))
                    Text(p.tournamentTitle, style = MaterialTheme.typography.titleMedium)
                    Text(Money.format(p.amountMinor, p.currency), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    if (d.enabled && p.status == PrizeStatus.Awarded) {
                        Spacer(Modifier.height(Spacing.sm))
                        Button(
                            onClick = { onRequest(p) }, enabled = !busy,
                            modifier = Modifier.fillMaxWidth().height(48.dp), shape = MaterialTheme.shapes.medium,
                        ) { Text(stringResource(R.string.request_payout)) }
                    }
                }
            }
        }

        Section(stringResource(R.string.methods_section)) {
            if (d.methods.isEmpty()) EmptyState(stringResource(R.string.no_methods))
            d.methods.forEach { m ->
                AgCard {
                    Text(m.type.label, style = MaterialTheme.typography.titleMedium)
                    Text(m.holderName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(m.maskedNumber, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (d.enabled) OutlinedButton(
                onClick = onAdd, modifier = Modifier.fillMaxWidth().height(48.dp), shape = MaterialTheme.shapes.medium,
            ) { Text(stringResource(R.string.add_method)) }
        }

        Section(stringResource(R.string.requests_section)) {
            if (d.requests.isEmpty()) EmptyState(stringResource(R.string.no_requests))
            d.requests.forEach { r ->
                AgCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        AgBadge(stringResource(r.status.labelRes()), r.status.color())
                        if (r.isSample) SampleDataTag()
                    }
                    Spacer(Modifier.height(Spacing.sm))
                    Text(r.tournamentTitle, style = MaterialTheme.typography.titleMedium)
                    Text(Money.format(r.amountMinor, r.currency), style = MaterialTheme.typography.bodyLarge)
                    if (r.status == PayoutStatus.Rejected) {
                        r.rejectionReason?.let { Text(stringResource(R.string.reason_label, it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                        Text(stringResource(R.string.rejection_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}
