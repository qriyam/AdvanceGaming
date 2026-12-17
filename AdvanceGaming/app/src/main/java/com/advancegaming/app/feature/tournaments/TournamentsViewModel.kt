package com.advancegaming.app.feature.tournaments

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.domain.model.Tournament
import com.advancegaming.app.domain.model.TournamentFormat
import com.advancegaming.app.domain.repository.TournamentRepository
import com.advancegaming.app.domain.usecase.TournamentFilter
import com.advancegaming.app.domain.usecase.applyFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class TournamentsUi(val result: UiState<List<Tournament>>, val filter: TournamentFilter)

@HiltViewModel
class TournamentsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: TournamentRepository,
) : ViewModel() {
    private val all = MutableStateFlow<UiState<List<Tournament>>>(UiState.Loading)
    private val filter = MutableStateFlow(
        TournamentFilter(format = savedStateHandle.get<String>("format")?.let { runCatching { TournamentFormat.valueOf(it) }.getOrNull() })
    )

    val ui: StateFlow<TournamentsUi> = combine(all, filter) { a, f ->
        val result: UiState<List<Tournament>> = when (a) {
            is UiState.Success -> UiState.Success(a.data.applyFilter(f, Instant.now()))
            UiState.Loading -> UiState.Loading
            is UiState.Error -> a
        }
        TournamentsUi(result, f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TournamentsUi(UiState.Loading, filter.value))

    fun load() {
        viewModelScope.launch {
            if (all.value !is UiState.Success) all.value = UiState.Loading
            repo.getTournaments().fold(
                onSuccess = { all.value = UiState.Success(it) },
                onFailure = { if (all.value !is UiState.Success) all.value = UiState.Error(R.string.error_load) },
            )
        }
    }

    fun update(transform: (TournamentFilter) -> TournamentFilter) = filter.update(transform)
    fun clearFilters() { filter.value = TournamentFilter() }
}
