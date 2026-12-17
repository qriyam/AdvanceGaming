package com.advancegaming.app.feature.mymatches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.domain.model.MyMatch
import com.advancegaming.app.domain.repository.MatchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MyMatchesViewModel @Inject constructor(private val repo: MatchRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<MyMatch>>>(UiState.Loading)
    val state: StateFlow<UiState<List<MyMatch>>> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            if (_state.value !is UiState.Success) _state.value = UiState.Loading
            repo.getMyMatches().fold(
                onSuccess = { _state.value = UiState.Success(it) },
                onFailure = { if (_state.value !is UiState.Success) _state.value = UiState.Error(R.string.error_load) },
            )
        }
    }
}
