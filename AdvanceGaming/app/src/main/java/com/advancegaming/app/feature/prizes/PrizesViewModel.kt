package com.advancegaming.app.feature.prizes

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PrizesData(
    val enabled: Boolean,
    val prizes: List<PrizeAllocation>,
    val methods: List<PayoutMethod>,
    val requests: List<PayoutRequest>,
)

@HiltViewModel
class PrizesViewModel @Inject constructor(private val repo: PayoutRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<PrizesData>>(UiState.Loading)
    val state: StateFlow<UiState<PrizesData>> = _state.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _events = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val events: SharedFlow<Int> = _events.asSharedFlow()

    fun load() {
        viewModelScope.launch {
            val previous = _state.value
            if (previous !is UiState.Success) _state.value = UiState.Loading
            _state.value = try {
                UiState.Success(
                    PrizesData(
                        enabled = repo.isEnabled(),
                        prizes = repo.getPrizes().getOrThrow(),
                        methods = repo.getMethods().getOrThrow(),
                        requests = repo.getRequests().getOrThrow(),
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (previous is UiState.Success) previous else UiState.Error(R.string.error_load)
            }
        }
    }

    fun addMethod(type: PayoutType, holder: String, number: String, onDone: () -> Unit) {
        if (!PayoutRules.validHolder(holder)) { _events.tryEmit(R.string.err_payout_name); return }
        if (!PayoutRules.validMobile(number)) { _events.tryEmit(R.string.err_payout_number); return }
        act(R.string.method_added, onDone) { repo.addMethod(type, holder.trim(), number.trim()) }
    }

    fun requestPayout(prizeId: String, methodId: String) =
        act(R.string.request_sent) { repo.requestPayout(prizeId, methodId) }

    private fun <T> act(@StringRes ok: Int, onOk: () -> Unit = {}, block: suspend () -> Result<T>) {
        if (_busy.value) return          // duplicate tap আটকায়
        viewModelScope.launch {
            _busy.value = true
            val r = block()
            _busy.value = false
            r.fold(
                onSuccess = { _events.tryEmit(ok); onOk(); load() },
                onFailure = {
                    _events.tryEmit(
                        when (it) {
                            is PayoutDisabledException -> R.string.err_payout_disabled
                            is PrizeAlreadyRequestedException -> R.string.err_prize_requested
                            else -> R.string.err_generic
                        }
                    )
                },
            )
        }
    }
}
