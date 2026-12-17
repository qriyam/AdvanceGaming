package com.advancegaming.app.feature.tournamentdetails

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.domain.model.Team
import com.advancegaming.app.domain.model.Tournament
import com.advancegaming.app.domain.model.TournamentFormat
import com.advancegaming.app.domain.model.TournamentParticipant
import com.advancegaming.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailsData(
    val tournament: Tournament,
    val isRegistered: Boolean,
    val team: Team?,
    val participants: List<TournamentParticipant> = emptyList(),
)

@HiltViewModel
class TournamentDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: TournamentRepository,
    private val teams: TeamRepository,
) : ViewModel() {
    private val id: String = checkNotNull(savedStateHandle["id"])

    private val _state = MutableStateFlow<UiState<DetailsData>>(UiState.Loading)
    val state: StateFlow<UiState<DetailsData>> = _state.asStateFlow()

    private val _registering = MutableStateFlow(false)
    val registering: StateFlow<Boolean> = _registering.asStateFlow()

    private val _events = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val events: SharedFlow<Int> = _events.asSharedFlow()

    /** Team বদলে (My Team থেকে ফিরে এলে) আবার লোড করা হয়। */
    fun load() {
        viewModelScope.launch {
            if (_state.value !is UiState.Success) _state.value = UiState.Loading
            _state.value = repo.getTournament(id).fold(
                onSuccess = { t ->
                    val team = if (t.format != TournamentFormat.Solo) teams.getMyTeam().getOrNull() else null
                    val participants = repo.getParticipants(id).getOrDefault(emptyList())
                    UiState.Success(DetailsData(t, repo.isRegistered(id), team, participants))
                },
                onFailure = { UiState.Error(R.string.error_load) },
            )
        }
    }

    fun register() {
        if (_registering.value) return          // duplicate tap আটকায়
        val teamId = (_state.value as? UiState.Success)?.data?.team?.id
        viewModelScope.launch {
            _registering.value = true
            val result = repo.register(id, teamId)
            _registering.value = false
            @StringRes val msg = result.fold(
                onSuccess = { R.string.register_success },
                onFailure = {
                    when (it) {
                        is AlreadyRegisteredException -> R.string.msg_already_registered
                        is RegistrationClosedException -> R.string.msg_registration_closed
                        is InsufficientBalanceException -> R.string.msg_insufficient_balance
                        is TeamNotEligibleException -> R.string.msg_team_not_eligible
                        is ProfileIncompleteException -> R.string.msg_profile_incomplete
                        else -> R.string.err_generic
                    }
                },
            )
            _events.tryEmit(msg)
            load()   // server-ই চূড়ান্ত উৎস: সবসময় নতুন করে আনা হয়
        }
    }
}
