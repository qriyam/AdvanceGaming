package com.advancegaming.app.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.Spacing
import com.advancegaming.app.data.prefs.UserPrefsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val prefs: UserPrefsRepository) : ViewModel() {
    fun complete(onDone: () -> Unit) {
        viewModelScope.launch { prefs.setOnboardingDone(); onDone() }
    }
}

private data class Page(val icon: ImageVector, @StringRes val title: Int, @StringRes val body: Int)

private val pages = listOf(
    Page(Icons.Filled.EmojiEvents, R.string.onb_1_title, R.string.onb_1_body),
    Page(Icons.Filled.Groups, R.string.onb_2_title, R.string.onb_2_body),
    Page(Icons.Filled.Leaderboard, R.string.onb_3_title, R.string.onb_3_body),
)

@Composable
fun OnboardingScreen(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLast = pager.currentPage == pages.lastIndex

    Scaffold { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(Spacing.lg)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Image(painterResource(R.drawable.logo_advance_light), contentDescription = stringResource(R.string.logo_cd), modifier = Modifier.size(40.dp))
                TextButton(onClick = { viewModel.complete(onFinished) }) { Text(stringResource(R.string.skip)) }
            }
            HorizontalPager(pager, Modifier.weight(1f)) { i ->
                val page = pages[i]
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (i == 0) {
                        val controllerComposition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.controller))
                        val controllerProgress by animateLottieCompositionAsState(
                            composition = controllerComposition,
                            iterations = LottieConstants.IterateForever
                        )
                        Box(
                            Modifier.size(180.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LottieAnimation(
                                composition = controllerComposition,
                                progress = { controllerProgress },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Box(
                            Modifier.size(168.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(104.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) { Icon(page.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(52.dp)) }
                        }
                    }
                    Spacer(Modifier.height(Spacing.xl))
                    Text(stringResource(page.title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(Spacing.sm))
                    Text(
                        stringResource(page.body), textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = Spacing.md),
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.md), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                repeat(pages.size) { i ->
                    val active = i == pager.currentPage
                    Box(
                        Modifier.padding(4.dp).height(8.dp).width(if (active) 24.dp else 8.dp).clip(RoundedCornerShape(4.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    )
                }
            }
            Button(
                onClick = {
                    if (isLast) viewModel.complete(onFinished)
                    else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.medium,
            ) { Text(stringResource(if (isLast) R.string.get_started else R.string.next), style = MaterialTheme.typography.labelLarge) }
        }
    }
}
