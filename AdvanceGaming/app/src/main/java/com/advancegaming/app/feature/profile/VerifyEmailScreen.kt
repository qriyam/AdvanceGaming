package com.advancegaming.app.feature.profile

import androidx.annotation.StringRes
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.AgCard
import com.advancegaming.app.core.designsystem.Spacing
import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.feature.auth.AgPrimaryButton
import com.advancegaming.app.feature.auth.AgSecondaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class EmailSendAnimStage { Idle, Flying, Done }

data class VerifyUi(
    val busy: Boolean = false,
    @StringRes val message: Int? = null,
    val verified: Boolean = false,
    val animStage: EmailSendAnimStage = EmailSendAnimStage.Idle
)

@HiltViewModel
class VerifyEmailViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(VerifyUi())
    val state: StateFlow<VerifyUi> = _state.asStateFlow()

    fun send() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null, animStage = EmailSendAnimStage.Flying) }
            val r = auth.sendEmailVerification()
            // রকেট উড্ডয়ন অ্যানিমেশনের জন্য কিছুটা সময়
            delay(1200)
            if (r.isSuccess) {
                _state.update { it.copy(busy = false, message = R.string.verification_sent, animStage = EmailSendAnimStage.Done) }
            } else {
                _state.update { it.copy(busy = false, message = R.string.err_generic, animStage = EmailSendAnimStage.Idle) }
            }
        }
    }

    fun check() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            val r = auth.refreshEmailVerified()
            val ok = r.getOrDefault(false)
            _state.update {
                it.copy(
                    busy = false,
                    verified = ok,
                    message = when {
                        r.isFailure -> R.string.err_generic
                        ok -> R.string.email_verified_ok
                        else -> R.string.not_verified_yet
                    },
                )
            }
        }
    }
}

@Composable
fun VerifyEmailScreen(onDone: () -> Unit, viewModel: VerifyEmailViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(ui.verified) { if (ui.verified) onDone() }

    Column(
        Modifier
            .fillMaxSize()
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Rocket / Email Sent Animation Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            when (ui.animStage) {
                EmailSendAnimStage.Idle -> {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Mail,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }
                EmailSendAnimStage.Flying -> {
                    // Smooth, modern pulse animation for sending email
                    val infiniteTransition = rememberInfiniteTransition(label = "pulse_transition")
                    val pulseScale by infiniteTransition.animateFloat(
                        initialValue = 0.95f,
                        targetValue = 1.12f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(600, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "pulse_scale"
                    )
                    val auraAlpha by infiniteTransition.animateFloat(
                        initialValue = 0.15f,
                        targetValue = 0.45f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(600, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "aura_alpha"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(Color(0xFF2563EB).copy(alpha = auraAlpha)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2563EB)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Mail,
                                    contentDescription = "Sending",
                                    tint = Color.White,
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "ভেরিফিকেশন ইমেইল পাঠানো হচ্ছে...",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF2563EB),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                EmailSendAnimStage.Done -> {
                    // Success checkmark animation
                    var scaleTarget by remember { mutableStateOf(0.3f) }
                    LaunchedEffect(Unit) {
                        scaleTarget = 1.0f
                    }
                    val scale by animateFloatAsState(
                        targetValue = scaleTarget,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                        label = "success_scale"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.scale(scale)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "Sent",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(64.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "ইমেইল পাঠানো সম্পন্ন!",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF10B981),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.verify_email_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.verify_email_body),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        ui.message?.let {
            AgCard(
                containerColor = if (ui.verified) Color(0xFF10B981).copy(alpha = 0.15f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Icon(
                        if (ui.verified) Icons.Filled.CheckCircle else Icons.Filled.MarkEmailRead,
                        contentDescription = null,
                        tint = if (ui.verified) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        stringResource(it),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        AgPrimaryButton(
            text = if (ui.animStage == EmailSendAnimStage.Done) "পুনরায় ভেরিফিকেশন পাঠান" else stringResource(R.string.send_verification),
            loading = ui.busy
        ) {
            viewModel.send()
        }

        AgSecondaryButton(
            text = stringResource(R.string.i_verified),
            enabled = !ui.busy
        ) {
            viewModel.check()
        }
    }
}
