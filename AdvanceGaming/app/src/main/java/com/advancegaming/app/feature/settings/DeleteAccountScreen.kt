package com.advancegaming.app.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.Spacing
import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.data.session.SessionManager
import com.advancegaming.app.feature.auth.AgTextField
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeleteUi(val busy: Boolean = false, @StringRes val error: Int? = null)

private const val CONFIRM_WORD = "DELETE"

@HiltViewModel
class DeleteAccountViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(DeleteUi())
    val state: StateFlow<DeleteUi> = _state.asStateFlow()

    fun delete(typed: String, onDone: () -> Unit) {
        if (_state.value.busy || typed.trim() != CONFIRM_WORD) return
        viewModelScope.launch {
            _state.update { DeleteUi(busy = true) }
            auth.deleteAccount().fold(
                onSuccess = {
                    sessionManager.onAccountDeleted()
                    _state.update { DeleteUi() }
                    onDone()
                },
                onFailure = {
                    _state.update { _ ->
                        DeleteUi(error = if (it is FirebaseAuthRecentLoginRequiredException) R.string.err_delete_recent else R.string.err_generic)
                    }
                },
            )
        }
    }
}

@Composable
fun DeleteAccountScreen(onDeleted: () -> Unit, viewModel: DeleteAccountViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var typed by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(stringResource(R.string.delete_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.delete_warning), color = MaterialTheme.colorScheme.error)
        listOf(R.string.delete_list_1, R.string.delete_list_2, R.string.delete_list_3).forEach {
            Text("•  " + stringResource(it), style = MaterialTheme.typography.bodyLarge)
        }
        Text(stringResource(R.string.delete_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        AgTextField(typed, { typed = it }, stringResource(R.string.delete_type_hint))
        ui.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        Button(
            onClick = { viewModel.delete(typed, onDeleted) },
            enabled = typed.trim() == CONFIRM_WORD && !ui.busy,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            if (ui.busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError)
            else Text(stringResource(R.string.delete_button))
        }
    }
}
