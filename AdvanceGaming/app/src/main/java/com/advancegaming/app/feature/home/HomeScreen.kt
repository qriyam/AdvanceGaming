package com.advancegaming.app.feature.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import androidx.compose.runtime.saveable.rememberSaveable
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.core.utils.TimeFormat
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.feature.tournaments.TournamentCard
import kotlinx.coroutines.delay

private data class PromoCardInfo(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
    val action: () -> Unit,
)

@Composable
fun HomeScreen(
    onOpenTournament: (String) -> Unit,
    onOpenFormat: (TournamentFormat) -> Unit,
    onSeeAllTournaments: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenMatch: (String) -> Unit,
    onOpenGuide: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isRefreshing by remember { mutableStateOf(false) }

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
            is UiState.Success -> HomeContent(s.data, onOpenTournament, onOpenFormat, onSeeAllTournaments, onOpenLeaderboard, onOpenMatch, onOpenGuide, onOpenSupport)
        }
    }
}

@Composable
private fun HomeContent(
    d: HomeData,
    onOpenTournament: (String) -> Unit,
    onOpenFormat: (TournamentFormat) -> Unit,
    onSeeAll: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenMatch: (String) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSupport: () -> Unit,
) {
    var isPromoDismissed by rememberSaveable { mutableStateOf(false) }
    var promoIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(7000L)
            promoIndex = (promoIndex + 1) % 3
        }
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(28.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        d.userName?.firstOrNull()?.uppercase() ?: "P",
                        color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleLarge,
                    )
                }
                Column {
                    Text(
                        if (d.userName.isNullOrBlank()) stringResource(R.string.home_greeting_guest)
                        else stringResource(R.string.home_greeting, d.userName),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(stringResource(R.string.tagline), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (!isPromoDismissed) item {
            val promo = when (promoIndex) {
                1 -> PromoCardInfo(
                    Icons.Filled.SupportAgent,
                    "২৪/৭ লাইভ সাপোর্ট ও হেল্পলাইন",
                    "যেকোনো প্রশ্ন বা সমস্যায় সরাসরি অ্যাডমিনের সাথে যোগাযোগ করুন",
                    onOpenSupport
                )
                2 -> PromoCardInfo(
                    Icons.Filled.Campaign,
                    "ফেয়ার প্লে ও স্পেশাল টুর্নামেন্ট",
                    "নিয়ম মেনে খেলুন ও বন্ধুদের আমন্ত্রণ জানিয়ে বোনাস জিতুন",
                    onOpenGuide
                )
                else -> PromoCardInfo(
                    Icons.Filled.HelpOutline,
                    stringResource(R.string.app_guide_title),
                    stringResource(R.string.guide_header_subtitle),
                    onOpenGuide
                )
            }

            AgCard(
                onClick = promo.action,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Icon(
                        promo.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            promo.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            promo.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    IconButton(
                        onClick = { isPromoDismissed = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Dismiss",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (d.banners.isNotEmpty()) item {
            BannerCarousel(
                banners = d.banners,
                onBannerClick = { banner ->
                    val route = banner.targetRoute
                    if (!route.isNullOrBlank() && route.startsWith("tournament/")) {
                        onOpenTournament(route.removePrefix("tournament/"))
                    } else {
                        onSeeAll()
                    }
                }
            )
        }
        if (d.hasSample) item {
            AgCard(containerColor = AgColors.Warning.copy(alpha = 0.06f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SampleDataTag()
                    Text(stringResource(R.string.sample_data_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        d.featured?.let { f ->
            item { FeaturedCard(f) { onOpenTournament(f.id) } }
        }
        if (d.creatorSquads.isNotEmpty()) item {
            CreatorSquadsSection(
                creators = d.creatorSquads,
                onCreatorClick = { onSeeAll() }
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionHeader(stringResource(R.string.section_categories))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    TournamentFormat.entries.forEach { f ->
                        AgCard(modifier = Modifier.weight(1f), onClick = { onOpenFormat(f) }) {
                            IconTile(f.icon())
                            Spacer(Modifier.height(Spacing.sm))
                            Text(stringResource(f.labelRes()), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.team_size_label, f.teamSize),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (d.openRegistration.isNotEmpty()) item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionHeader(stringResource(R.string.section_open), stringResource(R.string.see_all), onSeeAll)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    items(d.openRegistration, key = { it.id }) { t ->
                        TournamentCard(t, onClick = { onOpenTournament(t.id) }, modifier = Modifier.width(300.dp))
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionHeader(stringResource(R.string.section_upcoming), stringResource(R.string.see_all), onSeeAll)
                d.upcoming.forEach { t -> TournamentCard(t, onClick = { onOpenTournament(t.id) }) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionHeader(stringResource(R.string.section_my_matches))
                if (d.matches.isEmpty()) EmptyState(stringResource(R.string.no_upcoming_matches))
                d.matches.forEach { m -> MatchRow(m, onClick = { onOpenMatch(m.id) }) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionHeader(stringResource(R.string.section_winners))
                if (d.winners.isEmpty()) EmptyState(stringResource(R.string.no_winners), icon = Icons.Filled.WorkspacePremium)
                d.winners.forEach { w ->
                    AgCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            IconTile(Icons.Filled.WorkspacePremium, tint = AgColors.Warning)
                            Column(Modifier.weight(1f)) {
                                Text(w.playerName, style = MaterialTheme.typography.titleMedium)
                                Text(w.tournamentTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            AgBadge(stringResource(w.format.labelRes()), AgColors.Accent)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionHeader(stringResource(R.string.section_announcements))
                if (d.announcements.isEmpty()) EmptyState(stringResource(R.string.no_announcements), icon = Icons.Filled.Campaign)
                d.announcements.forEach { a ->
                    AgCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            IconTile(Icons.Filled.Campaign)
                            Column(Modifier.weight(1f)) {
                                Text(a.title, style = MaterialTheme.typography.titleMedium)
                                Text(a.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        item {
            AgCard(onClick = onOpenLeaderboard) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    IconTile(Icons.Filled.Leaderboard)
                    Text(stringResource(R.string.leaderboard_shortcut), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun FeaturedCard(f: Tournament, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionHeader(stringResource(R.string.section_featured))
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Box {
                Icon(
                    Icons.Filled.EmojiEvents, contentDescription = null, tint = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.size(150.dp).align(Alignment.TopEnd).offset(x = 28.dp, y = (-8).dp),
                )
                Column(Modifier.padding(20.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        AccentPill(stringResource(R.string.featured_badge))
                        AccentPill(stringResource(f.format.labelRes()))
                    }
                    Spacer(Modifier.height(Spacing.md))
                    Text(f.title, style = MaterialTheme.typography.headlineSmall, color = Color.White, modifier = Modifier.padding(end = 56.dp))
                    Spacer(Modifier.height(Spacing.xs))
                    countdownText(f.startTime)?.let {
                        Text(it, style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                    Text(
                        TimeFormat.dateTime(f.startTime, f.region),
                        style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(Spacing.md))
                    SlotProgress(f.registeredParticipants, f.maxParticipants, color = Color.White, trackColor = Color.White.copy(alpha = 0.3f))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.slots_format, f.registeredParticipants, f.maxParticipants),
                        style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(Spacing.md))
                    Button(
                        onClick = onClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text(stringResource(R.string.view_details), style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@Composable
fun MatchRow(m: UpcomingMatch, onClick: () -> Unit) {
    AgCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
            DateTile(m.startTime, m.region)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(m.tournamentTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.match_number, m.matchNumber) + " · " + TimeFormat.dateTime(m.startTime, m.region),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                InfoLine(
                    if (m.roomPublished) Icons.Filled.LockOpen else Icons.Filled.Lock,
                    stringResource(if (m.roomPublished) R.string.room_published else R.string.room_locked),
                    tint = if (m.roomPublished) AgColors.Success else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun BannerCarousel(
    banners: List<HomeBanner>,
    onBannerClick: (HomeBanner) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (banners.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { banners.size })

    // Auto-scroll every 3 seconds if multiple banners
    LaunchedEffect(pagerState, banners.size) {
        if (banners.size > 1) {
            while (true) {
                delay(3000L)
                val nextPage = (pagerState.currentPage + 1) % banners.size
                pagerState.animateScrollToPage(
                    page = nextPage,
                    animationSpec = tween(durationMillis = 600)
                )
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth().height(150.dp),
        ) { page ->
            val banner = banners[page]
            Card(
                onClick = { onBannerClick(banner) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxSize(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1E3A8A),
                                    Color(0xFF2563EB),
                                    Color(0xFF4F46E5)
                                )
                            )
                        )
                ) {
                    if (!banner.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = banner.imageUrl,
                            contentDescription = banner.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.85f),
                                            Color.Black.copy(alpha = 0.35f)
                                        )
                                    )
                                )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            color = Color(0xFFE11D48),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = banner.badge,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = banner.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                            )
                            Text(
                                text = banner.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }

        if (banners.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(banners.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (isSelected) 24.dp else 8.dp,
                        animationSpec = tween(300),
                        label = "dot_width"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun CreatorSquadsSection(
    creators: List<CreatorSquad>,
    onCreatorClick: (CreatorSquad) -> Unit,
) {
    if (creators.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionHeader("কমিউনিটি ও ইউটিউবার স্কোয়াড", "সবগুলো")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(creators, key = { it.id }) { creator ->
                AgCard(
                    onClick = { onCreatorClick(creator) },
                    modifier = Modifier.width(220.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    creator.name.firstOrNull()?.uppercase() ?: "C",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        creator.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                    if (creator.verified) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.Filled.Verified,
                                            contentDescription = "Verified",
                                            tint = Color(0xFF2563EB),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    "টিম: ${creator.clanName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "সদস্য: ${creator.memberCount}+",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "জয়: ${creator.totalWins}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AgColors.Success,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
