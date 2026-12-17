package com.advancegaming.app.feature.tournamentdetails

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.core.utils.TimeFormat
import com.advancegaming.app.domain.model.EntryType
import com.advancegaming.app.domain.model.Team
import com.advancegaming.app.domain.model.Tournament
import com.advancegaming.app.domain.model.TournamentFormat
import com.advancegaming.app.domain.model.TournamentParticipant
import com.advancegaming.app.domain.model.TournamentStatus
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDetailsScreen(
    onOpenTeam: () -> Unit,
    onOpenEditProfile: () -> Unit = {},
    viewModel: TournamentDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val registering by viewModel.registering.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showIncompleteProfileDialog by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { resId ->
            if (resId == R.string.msg_profile_incomplete) {
                showIncompleteProfileDialog = true
            } else {
                snackbar.showSnackbar(context.getString(resId))
            }
        }
    }

    if (showIncompleteProfileDialog) {
        AlertDialog(
            onDismissRequest = { showIncompleteProfileDialog = false },
            title = {
                Text("Free Fire UID প্রয়োজন 🎮", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("টুর্নামেন্টে অংশগ্রহণ করতে এবং কাস্টম রুম আইডি ও পাসওয়ার্ড পেতে আপনার ফ্রি ফায়ার UID প্রোফাইলে যোগ করা আবশ্যক।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showIncompleteProfileDialog = false
                        onOpenEditProfile()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("এখনই UID যোগ করুন", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showIncompleteProfileDialog = false }) {
                    Text("পরে করব")
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            (state as? UiState.Success)?.data?.let { d ->
                BottomBar(
                    data = d,
                    registering = registering,
                    onRegister = viewModel::register,
                    onOpenTeam = onOpenTeam,
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorState(onRetry = viewModel::load)
                is UiState.Success -> Content(s.data)
            }
        }
    }
}

@Composable
private fun BottomBar(
    data: DetailsData,
    registering: Boolean,
    onRegister: () -> Unit,
    onOpenTeam: () -> Unit,
) {
    val t = data.tournament
    val format = t.format
    val team = data.team
    val canRegister = t.status == TournamentStatus.RegistrationOpen && t.slotsLeft > 0
    val teamReady = format == TournamentFormat.Solo || (team != null && team.isEligibleFor(format))

    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            currentTimeMillis = System.currentTimeMillis()
        }
    }

    val startMillis = t.startTime.toEpochMilli()
    val diff = startMillis - currentTimeMillis

    Surface(shadowElevation = 8.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            if (diff > 0) {
                val totalSecs = diff / 1000
                val days = totalSecs / 86400
                val hours = (totalSecs % 86400) / 3600
                val mins = (totalSecs % 3600) / 60
                val secs = totalSecs % 60
                val countdownFormatted = if (days > 0) {
                    String.format(Locale.US, "%dদিন %02dঘণ্টা %02dমি. %02dসে.", days, hours, mins, secs)
                } else {
                    String.format(Locale.US, "%02dঘণ্টা %02dমি. %02dসে.", hours, mins, secs)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Timer,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (data.isRegistered) "ম্যাচ শুরু হতে বাকি: $countdownFormatted" else "ম্যাচ শুরু হতে সময় বাকি: $countdownFormatted",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB)
                    )
                }
                Spacer(Modifier.height(2.dp))
            }

            when {
                data.isRegistered -> {
                    Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(Modifier.width(Spacing.xs))
                        Text(stringResource(R.string.status_registered))
                    }
                }
                format != TournamentFormat.Solo && !teamReady -> {
                    Button(onClick = onOpenTeam, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(stringResource(if (team == null) R.string.create_team_first else R.string.fill_team_first))
                    }
                }
                canRegister -> {
                    Button(
                        onClick = onRegister,
                        enabled = !registering,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        if (registering) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text(stringResource(R.string.register_now), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                t.slotsLeft <= 0 -> {
                    Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("স্লট পূর্ণ (Slots Full)")
                    }
                }
                diff > 0 -> {
                    val totalSecs = diff / 1000
                    val mins = totalSecs / 60
                    val secs = totalSecs % 60
                    Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("জয়েন শুরু হতে বাকি: ${mins}মি. ${secs}সে.", fontWeight = FontWeight.SemiBold)
                    }
                }
                else -> {
                    Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(stringResource(R.string.registration_closed))
                    }
                }
            }
        }
    }
}

@Composable
private fun Content(d: DetailsData) {
    val t = d.tournament
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        // Banner / Header Card
        Box(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(MaterialTheme.shapes.large)
                .background(AgColors.gradientHero(MaterialTheme.colorScheme.primary)),
        ) {
            if (!t.bannerUrl.isNullOrBlank()) {
                AsyncImage(
                    model = t.bannerUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Icon(
                Icons.Filled.EmojiEvents, contentDescription = null, tint = Color.White.copy(alpha = 0.16f),
                modifier = Modifier.size(170.dp).align(Alignment.CenterEnd).offset(x = 32.dp),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    AccentPill(stringResource(t.format.labelRes()))
                    AccentPill(stringResource(t.status.labelRes()))
                }
                Text(t.title, style = MaterialTheme.typography.headlineSmall, color = Color.White, modifier = Modifier.padding(end = 48.dp))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (t.isSample) SampleDataTag()
            Text(t.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StatTile(stringResource(R.string.stat_slots_left), t.slotsLeft.toString(), Modifier.weight(1f))
            StatTile(stringResource(R.string.stat_format), stringResource(t.format.labelRes()), Modifier.weight(1f))
            StatTile(
                stringResource(R.string.stat_entry),
                if (t.entryType == EntryType.Free) stringResource(R.string.entry_free) else t.entryFeeLabel ?: stringResource(R.string.entry_paid),
                Modifier.weight(1f),
            )
        }

        // Room ID & Password (Secure Player View)
        if (d.isRegistered) {
            AgCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    IconTile(Icons.Filled.VpnKey, size = 36.dp, tint = Color(0xFF2563EB))
                    Column(Modifier.weight(1f)) {
                        Text("কাস্টম রুম তথ্য", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (t.roomId.isNotBlank()) {
                            Text("ম্যাচে যোগ দিতে নিচের তথ্য ব্যবহার করুন", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Text("ম্যাচ শুরুর ১৫ মিনিট আগে রুম আইডি ও পাসওয়ার্ড প্রকাশ করা হবে", style = MaterialTheme.typography.bodySmall, color = Color(0xFFF59E0B))
                        }
                    }
                }

                if (t.roomId.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.sm))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("রুম আইডি: ${t.roomId}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Room ID", t.roomId))
                                    Toast.makeText(context, "রুম আইডি কপি হয়েছে", Toast.LENGTH_SHORT).show()
                                }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (t.roomPassword.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("পাসওয়ার্ড: ${t.roomPassword}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Password", t.roomPassword))
                                        Toast.makeText(context, "পাসওয়ার্ড কপি হয়েছে", Toast.LENGTH_SHORT).show()
                                    }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AgCard {
            DetailRow(Icons.Filled.Person, stringResource(R.string.organizer), t.organizer)
            DetailRow(Icons.Filled.Public, stringResource(R.string.region), stringResource(t.region.labelRes()))
            DetailRow(Icons.Filled.CalendarMonth, stringResource(R.string.schedule), TimeFormat.dateTime(t.startTime, t.region))
            DetailRow(Icons.Filled.Schedule, stringResource(R.string.reg_deadline), TimeFormat.dateTime(t.registrationDeadline, t.region))
            DetailRow(Icons.Filled.SportsEsports, stringResource(R.string.match_format), t.matchFormat)
        }

        AgCard {
            Text(stringResource(R.string.slots), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(Spacing.sm))
            SlotProgress(t.registeredParticipants, t.maxParticipants)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                stringResource(R.string.slots_format, t.registeredParticipants, t.maxParticipants),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Section(stringResource(R.string.section_prizes)) {
            t.prizeTiers.forEachIndexed { i, tier ->
                Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    IconTile(
                        Icons.Filled.EmojiEvents, size = 36.dp,
                        tint = when (i) { 0 -> Color(0xFFF59E0B); 1 -> Color(0xFF9CA3AF); else -> Color(0xFFB45309) },
                    )
                    Column {
                        Text(tier.place, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(tier.reward, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        Section(stringResource(R.string.section_rules)) { Bullets(t.rules) }
        Section(stringResource(R.string.section_scoring)) { Bullets(t.scoring) }
        Section(stringResource(R.string.section_participants)) {
            var showList by remember { mutableStateOf(false) }
            val count = d.participants.size
            AgCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("অংশগ্রহণকারী তালিকা", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("মোট $count জন খেলোয়াড় রেজিস্ট্রেশন করেছেন", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { showList = !showList }) {
                        Text(if (showList) "লুকান" else "দেখুন")
                    }
                }

                if (showList) {
                    Spacer(Modifier.height(Spacing.sm))
                    if (d.participants.isEmpty()) {
                        Text("এখনও কোনো খেলোয়াড় অংশগ্রহণ করেননি। প্রথম খেলোয়াড় হিসেবে জয়েন করুন!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            d.participants.forEachIndexed { idx, p ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${idx + 1}. ${p.name}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    p.inGameUid?.let { uid ->
                                        Text("UID: $uid", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (idx < d.participants.size - 1) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }
        }
        Section(stringResource(R.string.section_cancellation)) { Text(t.cancellationPolicy, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Section(stringResource(R.string.section_dispute)) { Text(t.disputePolicy, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        IconTile(icon, size = 36.dp, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun Bullets(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        items.forEach { r ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("•", color = MaterialTheme.colorScheme.primary)
                Text(r, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
