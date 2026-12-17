package com.advancegaming.app.feature.teams

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.feature.auth.AgPrimaryButton
import com.advancegaming.app.feature.auth.AgTextField

@Composable
fun TeamScreen(viewModel: TeamViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(Unit) { viewModel.events.collect { snackbar.showSnackbar(context.getString(it)) } }

    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorState(onRetry = viewModel::load)
                is UiState.Success -> {
                    val team = s.data
                    if (team == null) CreateTeam(busy, viewModel::create)
                    else TeamContent(team, busy, viewModel)
                }
            }
        }
    }
}

@Composable
private fun CreateTeam(busy: Boolean, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Text(stringResource(R.string.team_create_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.team_create_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        AgTextField(name, { name = it.take(RosterRules.NAME_MAX) }, stringResource(R.string.team_name))
        AgPrimaryButton(stringResource(R.string.team_create), busy) { onCreate(name) }
    }
}

@Composable
private fun TeamContent(team: Team, busy: Boolean, vm: TeamViewModel) {
    var invite by remember { mutableStateOf("") }
    var removeTarget by remember { mutableStateOf<TeamMember?>(null) }
    var captainTarget by remember { mutableStateOf<TeamMember?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            // Team logo upload: Supabase Storage তৈরি হলে (Phase 3) যোগ হবে
            if (team.isSample) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SampleDataTag()
                    Text(stringResource(R.string.sample_team_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(team.name, style = MaterialTheme.typography.headlineMedium)
            if (!team.isCaptainMe) {
                Text(stringResource(R.string.captain_only_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                stringResource(R.string.roster) + " (" + team.members.size + "/" + RosterRules.MAX_MEMBERS + ")",
                style = MaterialTheme.typography.titleMedium,
            )
            team.members.forEach { m ->
                AgCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) { Text(m.name.firstOrNull()?.uppercase() ?: "?", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium) }
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (m.isMe) m.name + " " + stringResource(R.string.member_you) else m.name,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(Spacing.xs))
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                AgBadge(
                                    stringResource(if (m.role == TeamRole.Captain) R.string.role_captain else R.string.role_member),
                                    if (m.role == TeamRole.Captain) AgColors.Accent else AgColors.TextSecondary,
                                )
                                if (m.status == MemberStatus.Invited) AgBadge(stringResource(R.string.member_invited), AgColors.Warning)
                            }
                        }
                    }
                    if (team.isCaptainMe && !m.isMe) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { captainTarget = m }, enabled = !busy) { Text(stringResource(R.string.make_captain)) }
                            TextButton(onClick = { removeTarget = m }, enabled = !busy) {
                                Text(stringResource(R.string.remove), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        if (team.isCaptainMe) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(stringResource(R.string.invite_title), style = MaterialTheme.typography.titleMedium)
                if (team.members.size >= RosterRules.MAX_MEMBERS) {
                    Text(stringResource(R.string.roster_full, RosterRules.MAX_MEMBERS), color = AgColors.Warning, style = MaterialTheme.typography.bodyMedium)
                } else {
                    AgTextField(invite, { invite = it }, stringResource(R.string.invite_hint))
                    AgPrimaryButton(stringResource(R.string.invite_button), busy) { vm.invite(invite); invite = "" }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(stringResource(R.string.eligibility), style = MaterialTheme.typography.titleMedium)
            AgCard {
                listOf(TournamentFormat.Duo, TournamentFormat.Squad).forEach { f ->
                    val need = f.teamSize - team.activeCount
                    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.eligible_line, stringResource(f.labelRes()), f.teamSize), style = MaterialTheme.typography.bodyLarge)
                        if (need <= 0) AgBadge(stringResource(R.string.eligible_ready), AgColors.Success)
                        else AgBadge(stringResource(R.string.eligible_need_more, need), AgColors.Warning)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(stringResource(R.string.team_history), style = MaterialTheme.typography.titleMedium)
            if (team.history.isEmpty()) EmptyState(stringResource(R.string.no_team_history))
            team.history.forEach { h ->
                AgCard {
                    Text(h.tournamentTitle, style = MaterialTheme.typography.titleMedium)
                    h.placement?.let { Text("#$it", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }

    removeTarget?.let { m ->
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            title = { Text(stringResource(R.string.confirm_remove_title)) },
            text = { Text(stringResource(R.string.confirm_remove_body, m.name)) },
            confirmButton = { TextButton(onClick = { removeTarget = null; vm.remove(m.id) }) { Text(stringResource(R.string.remove)) } },
            dismissButton = { TextButton(onClick = { removeTarget = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    captainTarget?.let { m ->
        AlertDialog(
            onDismissRequest = { captainTarget = null },
            title = { Text(stringResource(R.string.confirm_captain_title, m.name)) },
            text = { Text(stringResource(R.string.confirm_captain_body)) },
            confirmButton = { TextButton(onClick = { captainTarget = null; vm.makeCaptain(m.id) }) { Text(stringResource(R.string.confirm)) } },
            dismissButton = { TextButton(onClick = { captainTarget = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
