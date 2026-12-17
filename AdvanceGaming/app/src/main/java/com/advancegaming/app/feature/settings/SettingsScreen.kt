package com.advancegaming.app.feature.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.BuildConfig
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.data.prefs.UserPrefsRepository
import com.advancegaming.app.domain.model.NotifPref
import com.advancegaming.app.domain.model.NotificationPrefs
import com.advancegaming.app.domain.model.UserProfile
import com.advancegaming.app.domain.repository.ProfileRepository
import com.advancegaming.app.feature.creator.CreatorApplyDialog
import com.advancegaming.app.feature.profile.MenuRow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: UserPrefsRepository,
    private val profiles: ProfileRepository,
) : ViewModel() {
    val notif: StateFlow<NotificationPrefs> =
        prefs.notificationPrefs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationPrefs())

    val themeMode: StateFlow<String> =
        prefs.themeMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "system")

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            profiles.getProfile().onSuccess { _userProfile.value = it }
        }
    }

    fun set(p: NotifPref, v: Boolean) { viewModelScope.launch { prefs.setNotificationPref(p, v) } }
    fun setTheme(mode: String) { viewModelScope.launch { prefs.setThemeMode(mode) } }
}

@Composable
fun SettingsScreen(
    onOpenLegal: (String) -> Unit,
    onOpenSupport: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onOpenCreatorDashboard: () -> Unit = {},
    onDeleteAccount: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val notif by viewModel.notif.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    var showCreatorApplyDialog by remember { mutableStateOf(false) }
    var langTag by remember { mutableStateOf(AppCompatDelegate.getApplicationLocales().toLanguageTags()) }

    if (showCreatorApplyDialog) {
        CreatorApplyDialog(
            onDismiss = { showCreatorApplyDialog = false },
            onSuccess = {
                showCreatorApplyDialog = false
                viewModel.loadProfile()
            }
        )
    }
    fun setLang(tag: String) {
        langTag = tag
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))   // খালি = সিস্টেমের ভাষা
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        // ── Creator Partner Section (Appears when approved or allows applying) ──
        if (profile?.isCreator == true) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("ক্রিয়েটর পার্টনার অপশন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                AgCard(onClick = onOpenCreatorDashboard) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(28.dp))
                        Column(Modifier.weight(1f)) {
                            Text("ক্রিয়েটর পার্টনার ড্যাশবোর্ড", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("কোড: ${profile?.creatorCode ?: ""} · সদস্য ও ট্র্যাকিং হিস্ট্রি", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF2563EB))
                    }
                }
            }
        } else {
            AgCard(onClick = { showCreatorApplyDialog = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Icon(Icons.Filled.Handshake, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Column(Modifier.weight(1f)) {
                        Text("ক্রিয়েটর পার্টনার আবেদন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("ইউটিউবাররা নিজস্ব জয়েনিং কোডের জন্য আবেদন করুন", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // ── Theme ──────────────────────────────────────────────
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(stringResource(R.string.theme_label), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                FilterChip(selected = themeMode == "system", onClick = { viewModel.setTheme("system") }, label = { Text(stringResource(R.string.theme_system)) })
                FilterChip(selected = themeMode == "light",  onClick = { viewModel.setTheme("light") },  label = { Text(stringResource(R.string.theme_light)) })
                FilterChip(selected = themeMode == "dark",   onClick = { viewModel.setTheme("dark") },   label = { Text(stringResource(R.string.theme_dark)) })
            }
        }

        // ── Language ───────────────────────────────────────────
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                FilterChip(selected = langTag.isEmpty(), onClick = { setLang("") }, label = { Text(stringResource(R.string.lang_system)) })
                FilterChip(selected = langTag.startsWith("en"), onClick = { setLang("en") }, label = { Text(stringResource(R.string.lang_en)) })
                FilterChip(selected = langTag.startsWith("bn"), onClick = { setLang("bn") }, label = { Text(stringResource(R.string.lang_bn)) })
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(stringResource(R.string.notif_prefs), style = MaterialTheme.typography.titleMedium)
            AgCard {
                PrefRow(stringResource(R.string.pref_matches), notif.matches) { viewModel.set(NotifPref.Matches, it) }
                PrefRow(stringResource(R.string.pref_results), notif.results) { viewModel.set(NotifPref.Results, it) }
                PrefRow(stringResource(R.string.pref_prizes), notif.prizes) { viewModel.set(NotifPref.Prizes, it) }
                PrefRow(stringResource(R.string.pref_announcements), notif.announcements) { viewModel.set(NotifPref.Announcements, it) }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(stringResource(R.string.about_legal), style = MaterialTheme.typography.titleMedium)
            AgCard {
                MenuRow(Icons.Filled.MenuBook, stringResource(R.string.app_guide_title), onOpenGuide)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                MenuRow(Icons.Filled.Shield, stringResource(R.string.privacy_policy), { onOpenLegal("privacy") })
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                MenuRow(Icons.Filled.Description, stringResource(R.string.terms_of_service), { onOpenLegal("terms") })
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                MenuRow(Icons.Filled.Gavel, stringResource(R.string.tournament_rules), { onOpenLegal("rules") })
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                MenuRow(Icons.Filled.SupportAgent, stringResource(R.string.support_title), onOpenSupport)
            }
            Text(
                stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AgCard {
            MenuRow(Icons.Filled.Delete, stringResource(R.string.delete_account), onDeleteAccount, MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun PrefRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
