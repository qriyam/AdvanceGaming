package com.advancegaming.app.feature.mymatches

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.domain.model.DisputeReason
import com.advancegaming.app.domain.model.MyMatch
import com.advancegaming.app.domain.model.ResultDispute
import com.advancegaming.app.domain.model.RoomCredentials
import com.advancegaming.app.domain.repository.MatchRepository
import com.advancegaming.app.domain.repository.RoomLockedException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface RoomUi {
    data object Locked : RoomUi
    data object Failed : RoomUi
    data class Loaded(val credentials: RoomCredentials) : RoomUi
}

data class MatchDetailsData(val match: MyMatch, val room: RoomUi, val dispute: ResultDispute? = null)

@HiltViewModel
class MatchDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: MatchRepository,
) : ViewModel() {
    private val id: String = checkNotNull(savedStateHandle["id"])
    private val _state = MutableStateFlow<UiState<MatchDetailsData>>(UiState.Loading)
    val state: StateFlow<UiState<MatchDetailsData>> = _state.asStateFlow()

    private val _submittingDispute = MutableStateFlow(false)
    val submittingDispute: StateFlow<Boolean> = _submittingDispute.asStateFlow()

    private val _events = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val events: SharedFlow<Int> = _events.asSharedFlow()

    fun load() {
        viewModelScope.launch {
            if (_state.value !is UiState.Success) _state.value = UiState.Loading
            val match = repo.getMatch(id).getOrNull()
            if (match == null) { _state.value = UiState.Error(R.string.error_load); return@launch }
            // Room তথ্য শুধু publish হওয়ার পর আনা হয়; আগে client-এ আসেই না।
            val room = if (!match.roomPublished) RoomUi.Locked else repo.getRoomCredentials(id).fold(
                onSuccess = { RoomUi.Loaded(it) },
                onFailure = { if (it is RoomLockedException) RoomUi.Locked else RoomUi.Failed },
            )
            val dispute = repo.getDispute(id).getOrNull()
            _state.value = UiState.Success(MatchDetailsData(match, room, dispute))
        }
    }

    fun submitDispute(reason: DisputeReason, description: String, proofUrl: String?, onDone: () -> Unit) {
        if (_submittingDispute.value) return
        if (description.trim().length < 10) {
            _events.tryEmit(R.string.dispute_err_details)
            return
        }
        viewModelScope.launch {
            _submittingDispute.value = true
            val res = repo.submitDispute(id, reason, description, proofUrl)
            _submittingDispute.value = false
            res.fold(
                onSuccess = {
                    _events.tryEmit(R.string.dispute_submitted)
                    load()
                    onDone()
                },
                onFailure = {
                    _events.tryEmit(R.string.err_generic)
                },
            )
        }
    }
}
