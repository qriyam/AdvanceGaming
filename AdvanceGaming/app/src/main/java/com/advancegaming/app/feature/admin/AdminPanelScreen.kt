package com.advancegaming.app.feature.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.admin.AdminConfig
import com.advancegaming.app.core.designsystem.AgCard
import com.advancegaming.app.core.designsystem.Spacing
import com.advancegaming.app.data.tournaments.SampleRepository
import com.advancegaming.app.domain.model.ResultDispute
import com.advancegaming.app.domain.model.Tournament
import com.advancegaming.app.domain.model.TournamentStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AdminUiState(
    val tournaments: List<Tournament> = emptyList(),
    val disputes: List<ResultDispute> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val repo: SampleRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            val list = repo.getTournaments().getOrDefault(emptyList())
            val dList = repo.getAllDisputes()
            _state.value = AdminUiState(tournaments = list, disputes = dList)
        }
    }

    fun publishRoom(matchId: String, roomId: String, pass: String) {
        if (roomId.isBlank() || pass.isBlank()) {
            _state.value = _state.value.copy(message = "রুম আইডি এবং পাসওয়ার্ড উভয়ই পূরণ করুন")
            return
        }
        repo.publishRoom(matchId, roomId.trim(), pass.trim())
        loadData()
        _state.value = _state.value.copy(message = "ম্যাচ $matchId-এর জন্য রুম আইডি সফলভাবে প্রকাশিত হয়েছে!")
    }

    fun updateStatus(tournamentId: String, status: TournamentStatus) {
        repo.setTournamentStatus(tournamentId, status)
        loadData()
        _state.value = _state.value.copy(message = "টুর্নামেন্টের স্ট্যাটাস আপডেট করা হয়েছে: ${status.name}")
    }

    fun postNotice(title: String, body: String) {
        if (title.isBlank() || body.isBlank()) {
            _state.value = _state.value.copy(message = "বিজ্ঞপ্তির শিরোনাম ও বিবরণ লিখুন")
            return
        }
        repo.postAnnouncement(title.trim(), body.trim())
        _state.value = _state.value.copy(message = "নতুন ঘোষণা হোম পেজে প্রকাশিত হয়েছে!")
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    onBack: () -> Unit,
    viewModel: AdminViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            // Super Admin Verified Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Column {
                        Text("সুপার অ্যাডমিন নিয়ন্ত্রণ কেন্দ্র", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text("ম্যাচের কাস্টম রুম আইডি ও পাসওয়ার্ড প্রকাশ, স্ট্যাটাস পরিবর্তন এবং নোটিশ নিয়ন্ত্রণ করুন।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Quick Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                AdminStatCard("মোট টুর্নামেন্ট", "${state.tournaments.size}", Icons.Filled.EmojiEvents, Modifier.weight(1f))
                AdminStatCard("সক্রিয় ডিসপিউট", "${state.disputes.size}", Icons.Filled.Gavel, Modifier.weight(1f))
            }

            // Tab Selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                ) {
                    Text("রুম আইডি", fontSize = 12.sp)
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                ) {
                    Text("টুর্নামেন্ট", fontSize = 12.sp)
                }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                ) {
                    Text("নোটিশ", fontSize = 12.sp)
                }
            }

            when (selectedTab) {
                0 -> RoomPublishSection(
                    tournaments = state.tournaments,
                    onPublish = viewModel::publishRoom,
                )
                1 -> TournamentStatusSection(
                    tournaments = state.tournaments,
                    onUpdateStatus = viewModel::updateStatus,
                )
                2 -> AnnouncementSection(
                    onPostNotice = viewModel::postNotice,
                )
            }
        }
    }
}

@Composable
private fun AdminStatCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    AgCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RoomPublishSection(
    tournaments: List<Tournament>,
    onPublish: (String, String, String) -> Unit,
) {
    var selectedTournamentId by remember { mutableStateOf(tournaments.firstOrNull()?.id ?: "t1") }
    var matchNumber by remember { mutableIntStateOf(1) }
    var roomId by remember { mutableStateOf("") }
    var roomPassword by remember { mutableStateOf("") }

    AgCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text("লাইভ ম্যাচের রুম আইডি প্রকাশ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "খেলোয়াড়দের ম্যাচে প্রবেশের জন্য ফ্রি ফায়ার কাস্টম রুম আইডি এবং পাসওয়ার্ড এখানে প্রবেশ করান। প্রকাশের পর এটি রেজিস্ট্রেশনকারী প্লেয়ারদের স্ক্রিনে লাইভ হবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider()

            Text("টুর্নামেন্ট সিলেক্ট করুন:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                tournaments.take(5).forEach { t ->
                    FilterChip(
                        selected = selectedTournamentId == t.id,
                        onClick = { selectedTournamentId = t.id },
                        label = { Text("${t.title} (${t.id})") },
                    )
                }
            }

            Text("ম্যাচ নম্বর:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                (1..3).forEach { n ->
                    FilterChip(
                        selected = matchNumber == n,
                        onClick = { matchNumber = n },
                        label = { Text("ম্যাচ $n") },
                    )
                }
            }

            OutlinedTextField(
                value = roomId,
                onValueChange = { roomId = it },
                label = { Text("Custom Room ID") },
                placeholder = { Text("যেমন: 89472910") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = roomPassword,
                onValueChange = { roomPassword = it },
                label = { Text("Room Password") },
                placeholder = { Text("যেমন: 1234") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            val matchId = "$selectedTournamentId-m$matchNumber"

            Button(
                onClick = { onPublish(matchId, roomId, roomPassword) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Filled.Publish, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("রুম আইডি ও পাসওয়ার্ড প্রকাশ করুন ($matchId)")
            }
        }
    }
}

@Composable
private fun TournamentStatusSection(
    tournaments: List<Tournament>,
    onUpdateStatus: (String, TournamentStatus) -> Unit,
) {
    AgCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text("টুর্নামেন্ট স্ট্যাটাস নিয়ন্ত্রণ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("যে কোনো টুর্নামেন্টের অবস্থা পরিবর্তন করে লাইভ বা সমাপ্ত করুন।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            tournaments.forEach { t ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(Spacing.sm), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(t.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            SuggestionChip(
                                onClick = {},
                                label = { Text(t.status.name, fontSize = 11.sp) },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Button(
                                onClick = { onUpdateStatus(t.id, TournamentStatus.RegistrationOpen) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                            ) {
                                Text("Open", fontSize = 11.sp)
                            }
                            Button(
                                onClick = { onUpdateStatus(t.id, TournamentStatus.Live) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                            ) {
                                Text("Live", fontSize = 11.sp)
                            }
                            Button(
                                onClick = { onUpdateStatus(t.id, TournamentStatus.Completed) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            ) {
                                Text("Finish", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementSection(
    onPostNotice: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AgCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text("নোটিশ ও ঘোষণা প্রকাশ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("সকল খেলোয়াড়দের জন্য হোম পেজে বিশেষ নোটিশ প্রদর্শন করুন।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("ঘোষণার শিরোনাম") },
                placeholder = { Text("যেমন: আজকের বিশেষ ম্যাচ শুরু হচ্ছে") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("ঘোষণার বিবরণ") },
                placeholder = { Text("বিস্তারিত নিয়ম ও সময়সূচি...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    onPostNotice(title, body)
                    title = ""
                    body = ""
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Filled.Campaign, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("ঘোষণা পোস্ট করুন")
            }
        }
    }
}
