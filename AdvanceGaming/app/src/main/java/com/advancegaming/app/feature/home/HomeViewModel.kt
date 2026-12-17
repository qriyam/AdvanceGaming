package com.advancegaming.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.HomeRepository
import com.advancegaming.app.domain.repository.TournamentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeData(
    val userName: String?,
    val featured: Tournament?,
    val openRegistration: List<Tournament>,
    val upcoming: List<Tournament>,
    val matches: List<UpcomingMatch>,
    val winners: List<Winner>,
    val announcements: List<Announcement>,
    val banners: List<HomeBanner> = emptyList(),
    val creatorSquads: List<CreatorSquad> = emptyList(),
) {
    val hasSample: Boolean
        get() = featured?.isSample == true || upcoming.any { it.isSample } || winners.any { it.isSample } || announcements.any { it.isSample }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val tournaments: TournamentRepository,
    private val home: HomeRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<UiState<HomeData>>(UiState.Loading)
    val state: StateFlow<UiState<HomeData>> = _state.asStateFlow()

    /** আগে data থাকলে Loading না দেখিয়ে নীরবে refresh করে। */
    fun load() {
        viewModelScope.launch {
            val previous = _state.value
            if (previous !is UiState.Success) _state.value = UiState.Loading
            _state.value = try {
                coroutineScope {
                    val t = async { tournaments.getTournaments().getOrDefault(emptyList()) }
                    val a = async { home.getAnnouncements().getOrDefault(emptyList()) }
                    val w = async { home.getRecentWinners().getOrDefault(emptyList()) }
                    val m = async { home.getMyUpcomingMatches().getOrDefault(emptyList()) }
                    val b = async { home.getBanners().getOrDefault(emptyList()) }
                    val c = async { home.getCreatorSquads().getOrDefault(emptyList()) }
                    val list = t.await()
                    val active = list.filter { it.status != TournamentStatus.Completed && it.status != TournamentStatus.Cancelled }
                    val featured = active.firstOrNull { it.isFeatured } ?: active.firstOrNull()
                    UiState.Success(
                        HomeData(
                            userName = auth.authState.first()?.displayName,
                            featured = featured,
                            openRegistration = active.filter { it.status == TournamentStatus.RegistrationOpen },
                            upcoming = active.filter { it.id != featured?.id }.sortedBy { it.startTime }.take(3),
                            matches = m.await(),
                            winners = w.await(),
                            announcements = a.await(),
                            banners = b.await(),
                            creatorSquads = c.await(),
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (previous is UiState.Success) previous else UiState.Error(R.string.error_load)
            }
        }
    }
}
