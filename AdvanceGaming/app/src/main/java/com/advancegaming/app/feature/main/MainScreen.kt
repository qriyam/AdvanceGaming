package com.advancegaming.app.feature.main

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.AgGlassNavigationBar
import com.advancegaming.app.core.designsystem.AgNavItem
import com.advancegaming.app.core.designsystem.OfflineBanner
import com.advancegaming.app.core.designsystem.labelRes
import com.advancegaming.app.core.navigation.DeepLinks
import com.advancegaming.app.core.network.NetworkMonitor
import com.advancegaming.app.domain.model.TournamentFormat
import com.advancegaming.app.domain.repository.NotificationRepository
import com.advancegaming.app.feature.admin.AdminPanelScreen
import com.advancegaming.app.feature.home.HomeScreen
import com.advancegaming.app.feature.creator.CreatorDashboardScreen
import com.advancegaming.app.feature.guide.AppGuideScreen
import com.advancegaming.app.feature.leaderboard.LeaderboardScreen
import com.advancegaming.app.feature.legal.LegalScreen
import com.advancegaming.app.feature.legal.legalTitle
import com.advancegaming.app.feature.mymatches.MatchDetailsScreen
import com.advancegaming.app.feature.mymatches.MyMatchesScreen
import com.advancegaming.app.feature.notifications.NotificationDetailScreen
import com.advancegaming.app.feature.notifications.NotificationsScreen
import com.advancegaming.app.feature.prizes.PrizesScreen
import com.advancegaming.app.feature.profile.EditProfileScreen
import com.advancegaming.app.feature.profile.ProfileScreen
import com.advancegaming.app.feature.profile.VerifyEmailScreen
import com.advancegaming.app.feature.settings.DeleteAccountScreen
import com.advancegaming.app.feature.settings.SettingsScreen
import com.advancegaming.app.feature.support.SupportScreen
import com.advancegaming.app.feature.teams.TeamScreen
import com.advancegaming.app.feature.tournamentdetails.TournamentDetailsScreen
import com.advancegaming.app.feature.tournaments.TournamentsScreen
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.advancegaming.app.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

private enum class Tab(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
    val iconOutlined: ImageVector,
) {
    Home("home", R.string.tab_home, Icons.Filled.Home, Icons.Outlined.Home),
    Tournaments("tournaments", R.string.tab_tournaments, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    MyMatches("my_matches", R.string.tab_my_matches, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    Leaderboard("leaderboard", R.string.tab_leaderboard, Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard),
    Profile("profile", R.string.tab_profile, Icons.Filled.Person, Icons.Outlined.Person),
}

private const val ROUTE_DETAILS = "tournament/{id}"
private const val ROUTE_BY_FORMAT = "tournaments_by_format/{format}"
private const val ROUTE_MATCH = "match/{id}"
private const val ROUTE_TEAM = "team"
private const val ROUTE_NOTIFICATIONS = "notifications"
private const val ROUTE_NOTIFICATION_DETAIL = "notification/{id}"
private const val ROUTE_EDIT_PROFILE = "profile/edit"
private const val ROUTE_VERIFY_EMAIL = "verify_email"
private const val ROUTE_PRIZES = "prizes"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_SUPPORT = "support"
private const val ROUTE_GUIDE = "guide"
private const val ROUTE_ADMIN = "admin_panel"
private const val ROUTE_CREATOR_DASHBOARD = "creator_dashboard"
private const val ROUTE_LEGAL = "legal/{doc}"
private const val ROUTE_DELETE = "delete_account"

@HiltViewModel
class MainViewModel @Inject constructor(
    notifications: NotificationRepository,
    networkMonitor: NetworkMonitor,
) : ViewModel() {
    val unreadCount: StateFlow<Int> =
        notifications.unreadCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** নেটওয়ার্ক অবস্থা — false হলে OfflineBanner দেখাবে */
    val isOnline: StateFlow<Boolean> =
        networkMonitor.isOnline.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private val _isBanned = MutableStateFlow(false)
    val isBanned: StateFlow<Boolean> = _isBanned.asStateFlow()

    private val _forceUpdateUrl = MutableStateFlow<String?>(null)
    val forceUpdateUrl: StateFlow<String?> = _forceUpdateUrl.asStateFlow()

    init {
        listenBanStatus()
        checkAppUpdate()
    }

    private fun listenBanStatus() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("users").document(uid)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    if (snap.getBoolean("isBanned") == true) {
                        _isBanned.value = true
                    }
                }
            }
    }

    private fun checkAppUpdate() {
        FirebaseFirestore.getInstance().collection("adminSettings").document("appConfig")
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    val force = snap.getBoolean("forceUpdate") ?: false
                    val minVersion = snap.getString("minVersion") ?: "1.0.0"
                    val updateUrl = snap.getString("updateUrl") ?: "https://advancegaming.com"
                    val currentVersion = BuildConfig.VERSION_NAME
                    if (force && minVersion > currentVersion) {
                        _forceUpdateUrl.value = updateUrl
                    } else {
                        _forceUpdateUrl.value = null
                    }
                }
            }
    }

    fun logout() {
        FirebaseAuth.getInstance().signOut()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(onLoggedOut: () -> Unit, viewModel: MainViewModel = hiltViewModel()) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val isTopLevel = Tab.entries.any { it.route == currentRoute }
    val unread by viewModel.unreadCount.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isBanned by viewModel.isBanned.collectAsStateWithLifecycle()
    val forceUpdateUrl by viewModel.forceUpdateUrl.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val title: String = when {
        isTopLevel -> stringResource(Tab.entries.first { it.route == currentRoute }.label)
        currentRoute == ROUTE_DETAILS -> stringResource(R.string.tournament_details_title)
        currentRoute == ROUTE_MATCH -> stringResource(R.string.match_details_title)
        currentRoute == ROUTE_TEAM -> stringResource(R.string.my_team)
        currentRoute == ROUTE_NOTIFICATIONS -> stringResource(R.string.notifications)
        currentRoute == ROUTE_NOTIFICATION_DETAIL -> "নোটিফিকেশন বিবরণ"
        currentRoute == ROUTE_EDIT_PROFILE -> stringResource(R.string.edit_profile)
        currentRoute == ROUTE_VERIFY_EMAIL -> stringResource(R.string.verify_email)
        currentRoute == ROUTE_PRIZES -> stringResource(R.string.prizes_title)
        currentRoute == ROUTE_SETTINGS -> stringResource(R.string.menu_settings)
        currentRoute == ROUTE_GUIDE -> stringResource(R.string.app_guide_title)
        currentRoute == ROUTE_ADMIN -> "Super Admin Dashboard"
        currentRoute == ROUTE_CREATOR_DASHBOARD -> "ক্রিয়েটর পার্টনার ড্যাশবোর্ড"
        currentRoute == ROUTE_SUPPORT -> stringResource(R.string.support_title)
        currentRoute == ROUTE_LEGAL -> stringResource(legalTitle(backStack?.arguments?.getString("doc")))
        currentRoute == ROUTE_DELETE -> stringResource(R.string.delete_account)
        currentRoute == ROUTE_BY_FORMAT ->
            backStack?.arguments?.getString("format")
                ?.let { runCatching { TournamentFormat.valueOf(it) }.getOrNull() }
                ?.let { stringResource(it.labelRes()) } ?: stringResource(R.string.tab_tournaments)
        else -> stringResource(R.string.app_name)
    }

    fun switchTab(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    /** Notification থেকে আসা route: আগে যাচাই, অনুমোদিত না হলে কিছুই হয় না। */
    fun openRoute(route: String) {
        if (!DeepLinks.isSafe(route)) return
        if (route == "leaderboard" || route == "my_matches") switchTab(route) else nav.navigate(route)
    }

    if (isBanned) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("অ্যাকাউন্ট স্থগিত করা হয়েছে", fontWeight = FontWeight.Bold) },
            text = { Text("নিয়ম লঙ্ঘনের কারণে আপনার অ্যাকাউন্ট সাময়িকভাবে স্থগিত (Ban) করা হয়েছে। কোনো ভুল বোঝাবুঝি থাকলে অ্যাডমিন সাপোর্টে যোগাযোগ করুন।") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.logout()
                        onLoggedOut()
                    }
                ) {
                    Text("লগআউট")
                }
            }
        )
    }

    forceUpdateUrl?.let { updateUrl ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("নতুন আপডেট উপলব্ধ!", fontWeight = FontWeight.Bold) },
            text = { Text("Advance Gaming অ্যাপের একটি নতুন ভার্সন এসেছে। খেলা চালিয়ে যেতে অনুগ্রহ করে এখনই আপডেট করুন।") },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl))
                        context.startActivity(intent)
                    }
                ) {
                    Text("আপডেট করুন")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    if (!isTopLevel) IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (isTopLevel) IconButton(onClick = { nav.navigate(ROUTE_NOTIFICATIONS) }) {
                        BadgedBox(badge = {
                            if (unread > 0) Badge { Text(if (unread > 9) "9+" else unread.toString()) }
                        }) {
                            Icon(Icons.Filled.Notifications, contentDescription = stringResource(R.string.notifications))
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (isTopLevel) {
                val navItems = Tab.entries.map { tab ->
                    AgNavItem(
                        route = tab.route,
                        title = stringResource(tab.label),
                        selectedIcon = tab.icon,
                        unselectedIcon = tab.iconOutlined,
                    )
                }
                AgGlassNavigationBar(
                    items = navItems,
                    currentRoute = currentRoute,
                    onItemSelected = { switchTab(it) },
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            OfflineBanner(isOffline = !isOnline)
            NavHost(nav, startDestination = Tab.Home.route) {
            composable(Tab.Home.route) {
                HomeScreen(
                    onOpenTournament = { nav.navigate("tournament/$it") },
                    onOpenFormat = { nav.navigate("tournaments_by_format/${it.name}") },
                    onSeeAllTournaments = { switchTab(Tab.Tournaments.route) },
                    onOpenLeaderboard = { switchTab(Tab.Leaderboard.route) },
                    onOpenMatch = { nav.navigate("match/$it") },
                    onOpenGuide = { nav.navigate(ROUTE_GUIDE) },
                    onOpenSupport = { nav.navigate(ROUTE_SUPPORT) },
                )
            }
            composable(Tab.Tournaments.route) { TournamentsScreen(onOpenTournament = { nav.navigate("tournament/$it") }) }
            composable(ROUTE_BY_FORMAT, arguments = listOf(navArgument("format") { type = NavType.StringType })) {
                TournamentsScreen(onOpenTournament = { nav.navigate("tournament/$it") })
            }
            composable(ROUTE_DETAILS, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                TournamentDetailsScreen(
                    onOpenTeam = { nav.navigate(ROUTE_TEAM) },
                    onOpenEditProfile = { nav.navigate(ROUTE_EDIT_PROFILE) }
                )
            }

            composable(Tab.MyMatches.route) { MyMatchesScreen(onOpenMatch = { nav.navigate("match/$it") }) }
            composable(ROUTE_MATCH, arguments = listOf(navArgument("id") { type = NavType.StringType })) { MatchDetailsScreen() }
            composable(Tab.Leaderboard.route) { LeaderboardScreen() }
            composable(ROUTE_TEAM) { TeamScreen() }

            composable(ROUTE_NOTIFICATIONS) {
                NotificationsScreen(
                    onOpenNotification = { id -> nav.navigate("notification/$id") },
                    onOpenRoute = ::openRoute
                )
            }
            composable(
                ROUTE_NOTIFICATION_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id").orEmpty()
                NotificationDetailScreen(
                    notificationId = id,
                    onBack = { nav.popBackStack() },
                    onOpenRoute = ::openRoute
                )
            }
            composable(Tab.Profile.route) {
                ProfileScreen(
                    onEditProfile = { nav.navigate(ROUTE_EDIT_PROFILE) },
                    onOpenTeam = { nav.navigate(ROUTE_TEAM) },
                    onOpenPrizes = { nav.navigate(ROUTE_PRIZES) },
                    onOpenSettings = { nav.navigate(ROUTE_SETTINGS) },
                    onOpenSupport = { nav.navigate(ROUTE_SUPPORT) },
                    onVerifyEmail = { nav.navigate(ROUTE_VERIFY_EMAIL) },
                    onLoggedOut = onLoggedOut,
                    onOpenAdmin = { nav.navigate(ROUTE_ADMIN) },
                    onOpenCreatorDashboard = { nav.navigate(ROUTE_CREATOR_DASHBOARD) },
                )
            }
            composable(ROUTE_CREATOR_DASHBOARD) {
                CreatorDashboardScreen(onBack = { nav.popBackStack() })
            }
            composable(ROUTE_ADMIN) {
                AdminPanelScreen(onBack = { nav.popBackStack() })
            }
            composable(ROUTE_EDIT_PROFILE) { EditProfileScreen(onSaved = { nav.popBackStack() }) }
            composable(ROUTE_VERIFY_EMAIL) { VerifyEmailScreen(onDone = { nav.popBackStack() }) }
            composable(ROUTE_PRIZES) { PrizesScreen() }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    onOpenLegal = { nav.navigate("legal/$it") },
                    onOpenSupport = { nav.navigate(ROUTE_SUPPORT) },
                    onOpenGuide = { nav.navigate(ROUTE_GUIDE) },
                    onOpenCreatorDashboard = { nav.navigate(ROUTE_CREATOR_DASHBOARD) },
                    onDeleteAccount = { nav.navigate(ROUTE_DELETE) },
                )
            }
            composable(ROUTE_GUIDE) { AppGuideScreen(onBack = { nav.popBackStack() }) }
            composable(ROUTE_SUPPORT) { SupportScreen(onOpenGuide = { nav.navigate(ROUTE_GUIDE) }) }
            composable(ROUTE_LEGAL, arguments = listOf(navArgument("doc") { type = NavType.StringType })) {
                LegalScreen(it.arguments?.getString("doc"))
            }
            composable(ROUTE_DELETE) { DeleteAccountScreen(onDeleted = onLoggedOut) }
        }
        }  // end Column
    }
}
