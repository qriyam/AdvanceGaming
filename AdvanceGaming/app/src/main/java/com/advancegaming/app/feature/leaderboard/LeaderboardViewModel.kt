package com.advancegaming.app.feature.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.domain.model.LeaderboardEntry
import com.advancegaming.app.domain.model.LeaderboardTournament
import com.advancegaming.app.domain.repository.LeaderboardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LeaderboardUi(
    val tournaments: List<LeaderboardTournament>,
    val selectedId: String?,
    val entries: UiState<List<LeaderboardEntry>>,
)

@HiltViewModel
class LeaderboardViewModel @Inject constructor(private val repo: LeaderboardRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<LeaderboardUi>>(UiState.Loading)
    val state: StateFlow<UiState<LeaderboardUi>> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            repo.getTournaments().fold(
                onSuccess = { list ->
                    val first = list.firstOrNull()?.id
                    _state.value = UiState.Success(LeaderboardUi(list, first, if (first == null) UiState.Success(emptyList()) else UiState.Loading))
                    if (first != null) loadEntries(first)
                },
                onFailure = { _state.value = UiState.Error(R.string.error_load) },
            )
        }
    }

    fun select(id: String) {
        val cur = (_state.value as? UiState.Success)?.data ?: return
        if (cur.selectedId == id) return
        _state.value = UiState.Success(cur.copy(selectedId = id, entries = UiState.Loading))
        loadEntries(id)
    }

    fun reloadEntries() { (_state.value as? UiState.Success)?.data?.selectedId?.let { loadEntries(it) } }

    private fun loadEntries(id: String) {
        viewModelScope.launch {
            val result = repo.getEntries(id).fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(R.string.error_load) },
            )
            val cur = (_state.value as? UiState.Success)?.data ?: return@launch
            if (cur.selectedId == id) _state.value = UiState.Success(cur.copy(entries = result))
        }
    }
}
