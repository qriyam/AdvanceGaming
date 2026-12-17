package com.advancegaming.app.feature.creator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.domain.repository.ProfileRepository
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class CreatorMember(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val freeFireUid: String = "",
    val joinedAt: Long = 0L,
)

data class CreatorDashboardData(
    val creatorCode: String = "",
    val clanName: String = "",
    val totalReferrals: Int = 0,
    val todayReferrals: Int = 0,
    val members: List<CreatorMember> = emptyList(),
)

@HiltViewModel
class CreatorDashboardViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val profiles: ProfileRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<UiState<CreatorDashboardData>>(UiState.Loading)
    val state: StateFlow<UiState<CreatorDashboardData>> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            try {
                val profile = profiles.getProfile().getOrThrow()
                var code = profile.creatorCode?.trim()?.uppercase() ?: ""
                val db = FirebaseFirestore.getInstance()
                val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid

                // If code is empty, check creatorApplications collection or auto-generate one
                if (code.isBlank() && currentUid != null) {
                    runCatching {
                        val appsSnap = db.collection("creatorApplications")
                            .whereEqualTo("userId", currentUid)
                            .get().await()
                        for (appDoc in appsSnap.documents) {
                            val desired = appDoc.getString("desiredCode")?.trim()?.uppercase().orEmpty()
                            if (desired.isNotBlank()) {
                                code = desired
                                break
                            }
                        }
                    }

                    if (code.isBlank()) {
                        val namePrefix = profile.name.filter { it.isLetterOrDigit() }.take(4).uppercase().ifBlank { "ADV" }
                        val randomSuffix = (1000..9999).random()
                        code = "$namePrefix$randomSuffix"
                    }

                    runCatching {
                        db.collection("users").document(currentUid).update(
                            mapOf("creatorCode" to code, "isCreator" to true)
                        ).await()
                    }
                }

                // Fetch referrals matching this code
                val referralsSnapshot = if (code.isNotBlank()) {
                    db.collection("creatorReferrals")
                        .whereEqualTo("creatorCode", code)
                        .get().await()
                } else null

                val now = Calendar.getInstance()
                val startOfToday = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                var todayCount = 0
                val membersList = referralsSnapshot?.documents?.mapNotNull { doc ->
                    val joinedAt = doc.getLong("createdAt") ?: 0L
                    if (joinedAt >= startOfToday) todayCount++
                    CreatorMember(
                        id = doc.id,
                        name = doc.getString("referredUserName") ?: "Player",
                        email = doc.getString("referredUserEmail") ?: "",
                        joinedAt = joinedAt,
                    )
                }?.sortedByDescending { it.joinedAt } ?: emptyList()

                val totalCount = membersList.size.coerceAtLeast(
                    referralsSnapshot?.size() ?: 0
                )

                _state.value = UiState.Success(
                    CreatorDashboardData(
                        creatorCode = code,
                        clanName = "${profile.name} Squad",
                        totalReferrals = totalCount,
                        todayReferrals = todayCount,
                        members = membersList,
                    )
                )
            } catch (e: Exception) {
                _state.value = UiState.Error(com.advancegaming.app.R.string.error_load)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorDashboardScreen(
    onBack: () -> Unit,
    viewModel: CreatorDashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.load()
    }

    LaunchedEffect(state) {
        if (state !is UiState.Loading) isRefreshing = false
    }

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
            is UiState.Success -> CreatorContent(s.data, context)
        }
    }
}

@Composable
private fun CreatorContent(
    data: CreatorDashboardData,
    context: Context,
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    fun copyCode(code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Creator Code", code))
        Toast.makeText(context, "কোড কপি করা হয়েছে: $code", Toast.LENGTH_SHORT).show()
    }

    fun shareCode(code: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Advance Gaming-এ ফ্রি ফায়ার টুর্নামেন্ট খেলো এবং নগদ পুরস্কার জেতো! অ্যাকাউন্ট তৈরির সময় আমার ক্রিয়েটর কোড '$code' ব্যবহার করো।"
            )
        }
        context.startActivity(Intent.createChooser(intent, "ক্রিয়েটর কোড শেয়ার করুন"))
    }

    LazyColumn(
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Creator Code Banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0F172A),
                                    Color(0xFF1E3A8A),
                                    Color(0xFF2563EB)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color(0xFFD97706),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text("অফিশিয়াল ক্রিয়েটর পার্টনার", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Text("আপনার ক্রিয়েটর জয়েনিং কোড:", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = data.creatorCode.ifBlank { "অপেক্ষমান" },
                                style = if (data.creatorCode.isNotBlank()) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = androidx.compose.ui.unit.TextUnit(2f, androidx.compose.ui.unit.TextUnitType.Sp)
                            )
                            if (data.creatorCode.isNotBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(onClick = { copyCode(data.creatorCode) }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = Color.White)
                                    }
                                    IconButton(onClick = { shareCode(data.creatorCode) }) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Stats Cards
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.fillMaxWidth()) {
                AgCard(modifier = Modifier.weight(1f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(24.dp))
                        Text("${data.totalReferrals}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                        Text("মোট রেজিস্ট্রেশন", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                AgCard(modifier = Modifier.weight(1f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Today, contentDescription = null, tint = AgColors.Success, modifier = Modifier.size(24.dp))
                        Text("${data.todayReferrals}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = AgColors.Success)
                        Text("আজকের জয়েনিং", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Section header for members list
        item {
            SectionHeader("আপনার কোড দিয়ে যুক্ত প্লেয়ারগণ (${data.members.size})")
        }

        if (data.members.isEmpty()) {
            item {
                EmptyState(
                    text = "এখনও কেউ আপনার কোড দিয়ে অ্যাকাউন্ট তৈরি করেনি। আপনার ইউটিউব চ্যানেল বা সোশ্যাল মিডিয়ায় কোডটি শেয়ার করুন!",
                    icon = Icons.Filled.PeopleOutline
                )
            }
        } else {
            items(data.members, key = { it.id }) { member ->
                AgCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                member.name.firstOrNull()?.uppercase() ?: "P",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (member.joinedAt > 0) {
                                Text(
                                    dateFormat.format(Date(member.joinedAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            color = AgColors.Success.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "যুক্ত হয়েছেন",
                                color = AgColors.Success,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
