package com.advancegaming.app.feature.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.common.UiState
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.domain.model.ProfileRules
import com.advancegaming.app.domain.model.Region
import com.advancegaming.app.domain.model.UserProfile
import com.advancegaming.app.domain.repository.ProfileRepository
import com.advancegaming.app.feature.auth.AgPrimaryButton
import com.advancegaming.app.feature.auth.AgTextField
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditProfileViewModel @Inject constructor(private val repo: ProfileRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<UserProfile>>(UiState.Loading)
    val state: StateFlow<UiState<UserProfile>> = _state.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _events = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val events: SharedFlow<Int> = _events.asSharedFlow()

    fun load() {
        viewModelScope.launch {
            repo.getProfile().fold(
                onSuccess = { _state.value = UiState.Success(it) },
                onFailure = { _state.value = UiState.Error(R.string.error_load) },
            )
        }
    }

    fun save(name: String, country: Region?, uid: String, onDone: () -> Unit) {
        if (_busy.value) return
        if (!ProfileRules.validName(name)) { _events.tryEmit(R.string.err_profile_name); return }
        if (!ProfileRules.validUid(uid.trim())) { _events.tryEmit(R.string.err_uid); return }
        viewModelScope.launch {
            _busy.value = true
            val r = repo.updateProfile(name, country, uid.trim())
            _busy.value = false
            r.fold(onSuccess = { onDone() }, onFailure = { _events.tryEmit(R.string.err_generic) })
        }
    }
}

@Composable
fun EditProfileScreen(onSaved: () -> Unit, viewModel: EditProfileViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(Unit) { viewModel.events.collect { snackbar.showSnackbar(context.getString(it)) } }

    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorState(onRetry = viewModel::load)
                is UiState.Success -> {
                    val p = s.data
                    var name by remember(p) { mutableStateOf(p.name) }
                    var country by remember(p) { mutableStateOf(p.country) }
                    var uid by remember(p) { mutableStateOf(p.freeFireUid.orEmpty()) }
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        AgTextField(name, { name = it.take(40) }, stringResource(R.string.full_name))
                        Text(p.email, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.country), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Region.entries.forEach { c ->
                                FilterChip(selected = country == c, onClick = { country = c }, label = { Text(stringResource(c.labelRes())) })
                            }
                        }
                        AgTextField(uid, { uid = it.filter(Char::isDigit).take(12) }, stringResource(R.string.ff_uid), keyboardType = KeyboardType.Number)
                        Text(stringResource(R.string.ff_uid_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AgPrimaryButton(stringResource(R.string.save), busy) { viewModel.save(name, country, uid, onSaved) }
                    }
                }
            }
        }
    }
}
