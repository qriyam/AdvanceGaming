package com.advancegaming.app.feature.support

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.domain.model.SupportCategory
import com.advancegaming.app.domain.repository.SupportRepository
import com.advancegaming.app.feature.auth.AgPrimaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SupportViewModel @Inject constructor(private val repo: SupportRepository) : ViewModel() {
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _events = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val events: SharedFlow<Int> = _events.asSharedFlow()

    fun submit(category: SupportCategory, message: String, onDone: () -> Unit) {
        if (_busy.value) return
        if (message.trim().length < 10) { _events.tryEmit(R.string.err_support_message); return }
        viewModelScope.launch {
            _busy.value = true
            val r = repo.submit(category, message.trim())
            _busy.value = false
            r.fold(
                onSuccess = { _events.tryEmit(R.string.support_sent); onDone() },
                onFailure = { _events.tryEmit(R.string.err_generic) },
            )
        }
    }
}

private val faqs = listOf(
    R.string.faq_q1 to R.string.faq_a1,
    R.string.faq_q2 to R.string.faq_a2,
    R.string.faq_q3 to R.string.faq_a3,
    R.string.faq_q4 to R.string.faq_a4,
)

private fun SupportCategory.label(): Int = when (this) {
    SupportCategory.Account -> R.string.cat_account
    SupportCategory.Tournament -> R.string.cat_tournament
    SupportCategory.Payout -> R.string.cat_payout
    SupportCategory.Other -> R.string.cat_other
}

@Composable
fun SupportScreen(onOpenGuide: () -> Unit = {}, viewModel: SupportViewModel = hiltViewModel()) {
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var category by remember { mutableStateOf(SupportCategory.Other) }
    var message by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) { viewModel.events.collect { snackbar.showSnackbar(context.getString(it)) } }

    Scaffold(contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            AgCard(onClick = onOpenGuide) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.app_guide_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.guide_header_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(stringResource(R.string.faq), style = MaterialTheme.typography.titleMedium)
                faqs.forEach { (q, a) ->
                    AgCard(onClick = { open = if (open == q) null else q }) {
                        Text(stringResource(q), style = MaterialTheme.typography.titleMedium)
                        if (open == q) {
                            Spacer(Modifier.height(Spacing.sm))
                            Text(stringResource(a), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(stringResource(R.string.contact_us), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.support_category), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SupportCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(stringResource(c.label())) })
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(1000) },
                    label = { Text(stringResource(R.string.support_message)) },
                    minLines = 4,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )
                AgPrimaryButton(stringResource(R.string.send), busy) {
                    viewModel.submit(category, message) { message = "" }
                }
            }
        }
    }
}
