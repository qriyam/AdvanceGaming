package com.advancegaming.app.feature.teams

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.domain.model.RosterRules
import com.advancegaming.app.domain.model.Team
import com.advancegaming.app.domain.repository.NotCaptainException
import com.advancegaming.app.domain.repository.RosterFullException
import com.advancegaming.app.domain.repository.TeamRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TeamViewModel @Inject constructor(private val repo: TeamRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<Team?>>(UiState.Loading)
    val state: StateFlow<UiState<Team?>> = _state.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _events = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val events: SharedFlow<Int> = _events.asSharedFlow()

    fun load() {
        viewModelScope.launch {
            if (_state.value !is UiState.Success) _state.value = UiState.Loading
            repo.getMyTeam().fold(
                onSuccess = { _state.value = UiState.Success(it) },
                onFailure = { if (_state.value !is UiState.Success) _state.value = UiState.Error(R.string.error_load) },
            )
        }
    }

    fun create(name: String) {
        val n = name.trim()
        if (n.length !in RosterRules.NAME_MIN..RosterRules.NAME_MAX) { _events.tryEmit(R.string.err_team_name); return }
        act(R.string.msg_team_created) { repo.createTeam(n) }
    }

    fun invite(identifier: String) {
        if (identifier.isBlank()) { _events.tryEmit(R.string.err_invite_empty); return }
        act(R.string.msg_invite_sent) { repo.invite(identifier) }
    }

    fun remove(memberId: String) = act(R.string.msg_member_removed) { repo.removeMember(memberId) }
    fun makeCaptain(memberId: String) = act(R.string.msg_captain_changed) { repo.makeCaptain(memberId) }

    private fun act(@StringRes success: Int, block: suspend () -> Result<Team>) {
        if (_busy.value) return          // duplicate tap আটকায়
        viewModelScope.launch {
            _busy.value = true
            val r = block()
            _busy.value = false
            r.fold(
                onSuccess = { _state.value = UiState.Success(it); _events.tryEmit(success) },
                onFailure = {
                    _events.tryEmit(
                        when (it) {
                            is NotCaptainException -> R.string.msg_not_captain
                            is RosterFullException -> R.string.msg_roster_full
                            else -> R.string.err_generic
                        }
                    )
                },
            )
        }
    }
}
