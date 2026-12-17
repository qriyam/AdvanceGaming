package com.advancegaming.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.data.session.SessionManager
import com.advancegaming.app.data.firestore.FirestoreWalletRepository
import com.advancegaming.app.domain.model.UserProfile
import com.advancegaming.app.domain.model.WalletTransaction
import com.advancegaming.app.domain.repository.ProfileRepository
import com.advancegaming.app.feature.wallet.DepositBottomSheet
import com.advancegaming.app.feature.wallet.TransactionHistoryBottomSheet
import com.advancegaming.app.feature.wallet.WalletCard
import com.advancegaming.app.feature.wallet.WithdrawBottomSheet
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profiles: ProfileRepository,
    private val sessionManager: SessionManager,
    private val walletRepo: FirestoreWalletRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<UiState<UserProfile>>(UiState.Loading)
    val state: StateFlow<UiState<UserProfile>> = _state.asStateFlow()

    val transactions: StateFlow<List<WalletTransaction>> = walletRepo.getTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var adminPaymentNumbers by androidx.compose.runtime.mutableStateOf(Pair("01800000000", "01700000000"))
        private set

    init {
        viewModelScope.launch {
            adminPaymentNumbers = walletRepo.getAdminPaymentNumbers()
        }
    }

    fun load() {
        viewModelScope.launch {
            if (_state.value !is UiState.Success) _state.value = UiState.Loading
            profiles.getProfile().fold(
                onSuccess = { _state.value = UiState.Success(it) },
                onFailure = { if (_state.value !is UiState.Success) _state.value = UiState.Error(R.string.error_load) },
            )
            adminPaymentNumbers = walletRepo.getAdminPaymentNumbers()
        }
    }

    fun requestDeposit(amount: Double, method: String, senderNumber: String, trxId: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val res = walletRepo.requestDeposit(amount, method, senderNumber, trxId)
            res.fold(
                onSuccess = { onResult(true, "ডিপোজিট রিকোয়েস্ট সফল হয়েছে! অ্যাডমিন অনুমোদনের পর ব্যালেন্স যোগ হবে।") },
                onFailure = { onResult(false, "ব্যর্থ: ${it.message}") }
            )
        }
    }

    fun requestWithdrawal(amount: Double, method: String, receiverNumber: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val res = walletRepo.requestWithdrawal(amount, method, receiverNumber)
            res.fold(
                onSuccess = {
                    load()
                    onResult(true, "উইথড্র রিকোয়েস্ট সফল হয়েছে! অ্যাডমিন পর্যালোচনা শেষে টাকা পাঠিয়ে দেবেন।")
                },
                onFailure = { onResult(false, "ব্যর্থ: ${it.message}") }
            )
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            sessionManager.logout()
            onDone()
        }
    }
}

@Composable
fun ProfileScreen(
    onEditProfile: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenPrizes: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSupport: () -> Unit,
    onVerifyEmail: () -> Unit,
    onLoggedOut: () -> Unit,
    onOpenAdmin: () -> Unit = {},
    onOpenCreatorDashboard: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    var confirmLogout by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var showCreatorApplyDialog by remember { mutableStateOf(false) }
    var showDepositSheet by remember { mutableStateOf(false) }
    var showWithdrawSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    if (showCreatorApplyDialog) {
        com.advancegaming.app.feature.creator.CreatorApplyDialog(
            onDismiss = { showCreatorApplyDialog = false },
            onSuccess = { showCreatorApplyDialog = false }
        )
    }

    if (showDepositSheet) {
        DepositBottomSheet(
            adminBkash = viewModel.adminPaymentNumbers.first,
            adminNagad = viewModel.adminPaymentNumbers.second,
            onDismiss = { showDepositSheet = false },
            onSubmit = { amount, method, senderNumber, trxId ->
                viewModel.requestDeposit(amount, method, senderNumber, trxId) { success, msg ->
                    showDepositSheet = false
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    if (showWithdrawSheet) {
        WithdrawBottomSheet(
            currentBalance = (state as? UiState.Success)?.data?.balance ?: 0.0,
            onDismiss = { showWithdrawSheet = false },
            onSubmit = { amount, method, receiverNumber ->
                viewModel.requestWithdrawal(amount, method, receiverNumber) { success, msg ->
                    showWithdrawSheet = false
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    if (showHistorySheet) {
        TransactionHistoryBottomSheet(
            transactions = transactions,
            onDismiss = { showHistorySheet = false }
        )
    }

    LaunchedEffect(state) {
        if (state !is UiState.Loading) isRefreshing = false
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }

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
            val p = s.data
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                // Top Profile Card (Avatar, Name, Email, Country, UID + Pencil Edit Icon)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Left: Avatar / Photo
                        Box(
                            Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!p.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = p.avatarUrl,
                                    contentDescription = null,
                                    modifier = Modifier.matchParentSize().clip(CircleShape),
                                )
                            } else {
                                Text(
                                    p.name.firstOrNull()?.uppercase() ?: "P",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Center: Name, Email, Country, UID
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                p.name.ifBlank { stringResource(R.string.home_greeting_guest) },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                p.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Country & Badges Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                p.country?.let {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            stringResource(it.labelRes()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (p.isAdmin) {
                                    Surface(
                                        color = Color(0xFFFEF3C7),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            "Admin",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFB45309),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Free Fire UID
                            Text(
                                text = if (p.freeFireUid.isNullOrBlank()) "UID: যোগ করা হয়নি" else "UID: ${p.freeFireUid}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (p.freeFireUid.isNullOrBlank()) AgColors.Warning else MaterialTheme.colorScheme.primary
                            )
                        }

                        // Right: Pencil / Edit Icon
                        IconButton(
                            onClick = onEditProfile,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        ) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Edit Profile",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                WalletCard(
                    balance = p.balance,
                    onDepositClick = { showDepositSheet = true },
                    onWithdrawClick = { showWithdrawSheet = true },
                    onHistoryClick = { showHistorySheet = true }
                )

                if (p.isAdmin) {
                    AgCard(onClick = onOpenAdmin) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            modifier = Modifier.fillMaxWidth().padding(Spacing.xs),
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(28.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.admin_panel_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
                                Text("অ্যাডমিন প্যানেলে প্রবেশ করুন এবং রুম আইডি পাবলিশ করুন", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFFD97706))
                        }
                    }
                }

                if (!p.emailVerified) {
                    AgCard(onClick = onVerifyEmail) {
                        Text(stringResource(R.string.email_unverified), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.verify_email_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = onVerifyEmail) { Text(stringResource(R.string.verify_email)) }
                    }
                }

                if (p.isCreator) {
                    AgCard(onClick = onOpenCreatorDashboard) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            modifier = Modifier.fillMaxWidth().padding(Spacing.xs),
                        ) {
                            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(28.dp))
                            Column(Modifier.weight(1f)) {
                                Text("ক্রিয়েটর পার্টনার ড্যাশবোর্ড", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                                Text("কোড: ${p.creatorCode ?: "ACTIVE"} · কতজন রেজিস্ট্রেশন করেছে দেখুন", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF2563EB))
                        }
                    }
                }

                AgCard {
                    if (p.isAdmin) {
                        MenuRow(Icons.Filled.AdminPanelSettings, "Super Admin Control", onOpenAdmin, color = Color(0xFFD97706))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                    if (p.isCreator) {
                        MenuRow(Icons.Filled.WorkspacePremium, "ক্রিয়েটর ড্যাশবোর্ড", onOpenCreatorDashboard, color = Color(0xFF2563EB))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    } else {
                        MenuRow(Icons.Filled.Handshake, "ক্রিয়েটর পার্টনার আবেদন", { showCreatorApplyDialog = true })
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                    MenuRow(Icons.Filled.AccountBalanceWallet, "ওয়ালেট ও লেনদেন", { showHistorySheet = true }, Color(0xFF2563EB))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    MenuRow(Icons.Filled.Groups, stringResource(R.string.my_team), onOpenTeam)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    MenuRow(Icons.Filled.Redeem, stringResource(R.string.prizes_title), onOpenPrizes)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    MenuRow(Icons.Filled.Settings, stringResource(R.string.menu_settings), onOpenSettings)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    MenuRow(Icons.Filled.SupportAgent, stringResource(R.string.support_title), onOpenSupport)
                }

                AgCard {
                    MenuRow(Icons.AutoMirrored.Filled.ExitToApp, stringResource(R.string.log_out), { confirmLogout = true }, MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text(stringResource(R.string.logout_confirm_title)) },
            text = { Text(stringResource(R.string.logout_confirm_body)) },
            confirmButton = { TextButton(onClick = { confirmLogout = false; viewModel.logout(onLoggedOut) }) { Text(stringResource(R.string.log_out)) } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
fun MenuRow(icon: ImageVector, label: String, onClick: () -> Unit, color: Color = Color.Unspecified) {
    val destructive = color != Color.Unspecified
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        IconTile(icon, size = 40.dp, tint = if (destructive) color else MaterialTheme.colorScheme.primary)
        Text(
            label, style = MaterialTheme.typography.bodyLarge,
            color = if (destructive) color else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f),
        )
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
