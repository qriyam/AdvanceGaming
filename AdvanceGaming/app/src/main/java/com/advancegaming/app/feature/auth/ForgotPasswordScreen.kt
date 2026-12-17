package com.advancegaming.app.feature.auth

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.Spacing
import com.advancegaming.app.data.auth.PasswordResetRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(
    initialEmail: String = "",
    resetRepo: PasswordResetRepository,
    onBack: () -> Unit,
    onResetSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var email by remember { mutableStateOf(initialEmail) }
    var otp by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // 0 = Email Input, 1 = OTP Verification, 2 = New Password, 3 = Success
    var currentStep by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var otpRemainingSeconds by remember { mutableIntStateOf(300) } // 5 minutes

    LaunchedEffect(currentStep) {
        if (currentStep == 1) {
            otpRemainingSeconds = 300
            while (otpRemainingSeconds > 0) {
                delay(1000L)
                otpRemainingSeconds--
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("পাসওয়ার্ড রিসেট", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            when (currentStep) {
                0 -> {
                    // Step 1: Request OTP
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Text(
                                "পাসওয়ার্ড ভুলে গেছেন?",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "আপনার নিবন্ধিত ইমেইল অ্যাড্রেসটি লিখুন। আমরা পাসওয়ার্ড রিসেট লিংক ও একটি ৬ ডিজিটের গোপন ওটিপি (OTP) পাঠাব।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    var isEmailFocused by remember { mutableStateOf(false) }
                    val isTriggered = isEmailFocused || email.isNotBlank()
                    val emailAnimComposition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.contact_email))
                    val emailAnimProgress by animateLottieCompositionAsState(
                        composition = emailAnimComposition,
                        isPlaying = isTriggered,
                        iterations = 1,
                        restartOnPlay = false
                    )

                    AnimatedVisibility(
                        visible = isTriggered,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .padding(vertical = Spacing.xs),
                            contentAlignment = Alignment.Center
                        ) {
                            LottieAnimation(
                                composition = emailAnimComposition,
                                progress = { emailAnimProgress },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; errorMessage = null },
                        label = { Text("ইমেইল অ্যাড্রেস") },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    isEmailFocused = true
                                }
                            },
                        shape = RoundedCornerShape(12.dp)
                    )

                    errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            if (email.isBlank() || !email.contains("@")) {
                                errorMessage = "সঠিক ইমেইল অ্যাড্রেস দিন"
                                return@Button
                            }
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                val result = resetRepo.sendPasswordResetOtp(email)
                                isLoading = false
                                result.fold(
                                    onSuccess = {
                                        Toast.makeText(context, "রিসেট লিংক ও ওটিপি কোড ইমেইলে পাঠানো হয়েছে!", Toast.LENGTH_LONG).show()
                                        currentStep = 1
                                    },
                                    onFailure = {
                                        errorMessage = it.message ?: "ইমেইল পাঠাতে ব্যর্থ হয়েছে"
                                    }
                                )
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Text("রিসেট কোড পাঠান", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                1 -> {
                    // Step 2: Verify OTP
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Text(
                                "ওটিপি কোড যাচাই",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "আমরা $email ঠিকানায় একটি কোড পাঠিয়েছি। ইমেইল চেক করে ৬ ডিজিটের কোডটি নিচে লিখুন:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val minutes = otpRemainingSeconds / 60
                            val seconds = otpRemainingSeconds % 60
                            val timerText = String.format(Locale.US, "%02d:%02d", minutes, seconds)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (otpRemainingSeconds > 0) Color(0xFFEFF6FF) else Color(0xFFFEF2F2),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (otpRemainingSeconds > 0) "ওটিপির মেয়াদ বাকি: $timerText" else "ওটিপির মেয়াদ শেষ হয়ে গেছে!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (otpRemainingSeconds > 0) Color(0xFF2563EB) else Color(0xFFDC2626)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = otp,
                        onValueChange = { input ->
                            // বাংলায় টাইপ করলেও স্বয়ংক্রিয়ভাবে ইংরেজি ডিজিট (0-9)-এ রূপান্তর হবে
                            val converted = input.map { char ->
                                when (char) {
                                    in '০'..'৯' -> '0' + (char - '০')
                                    else -> char
                                }
                            }.joinToString("").filter { it.isDigit() }
                            if (converted.length <= 6) {
                                otp = converted
                                errorMessage = null
                            }
                        },
                        label = { Text("৬ ডিজিটের গোপন ওটিপি (OTP)") },
                        leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            if (otp.length != 6) {
                                errorMessage = "৬ ডিজিটের সম্পূর্ণ ওটিপি দিন"
                                return@Button
                            }
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                val result = resetRepo.verifyOtp(email, otp)
                                isLoading = false
                                result.fold(
                                    onSuccess = {
                                        currentStep = 2
                                    },
                                    onFailure = {
                                        errorMessage = it.message ?: "ওটিপি ভুল হয়েছে"
                                    }
                                )
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Text("যাচাই করুন", fontWeight = FontWeight.Bold)
                        }
                    }

                    val minutes = otpRemainingSeconds / 60
                    val seconds = otpRemainingSeconds % 60
                    val timerText = String.format(Locale.US, "%02d:%02d", minutes, seconds)

                    TextButton(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                val res = resetRepo.sendPasswordResetOtp(email)
                                isLoading = false
                                res.fold(
                                    onSuccess = {
                                        otpRemainingSeconds = 300
                                        Toast.makeText(context, "নতুন ওটিপি কোড পাঠানো হয়েছে!", Toast.LENGTH_SHORT).show()
                                    },
                                    onFailure = {
                                        errorMessage = it.message ?: "ইমেইল পাঠাতে ব্যর্থ হয়েছে"
                                    }
                                )
                            }
                        },
                        enabled = !isLoading && otpRemainingSeconds == 0,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            if (otpRemainingSeconds > 0) "পুনরায় ওটিপি পাঠান ($timerText পর)" else "পুনরায় ওটিপি পাঠান"
                        )
                    }
                }

                2 -> {
                    // Step 3: Set New Password
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Text(
                                "নতুন পাসওয়ার্ড দিন",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "আপনার নতুন পাসওয়ার্ডটি লিখুন এবং মনে রাখুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AgTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it; errorMessage = null },
                        label = "নতুন পাসওয়ার্ড (কমপক্ষে ৮ অক্ষর)",
                        isPassword = true,
                        leadingIcon = Icons.Filled.Lock
                    )

                    AgTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; errorMessage = null },
                        label = "কনফার্ম পাসওয়ার্ড",
                        isPassword = true,
                        leadingIcon = Icons.Filled.Lock
                    )

                    errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            if (newPassword.length < 8) {
                                errorMessage = "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে"
                                return@Button
                            }
                            if (newPassword != confirmPassword) {
                                errorMessage = "পাসওয়ার্ড দুটি মিলছে না"
                                return@Button
                            }
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                val result = resetRepo.completePasswordReset(email, otp, newPassword)
                                isLoading = false
                                result.fold(
                                    onSuccess = {
                                        currentStep = 3
                                    },
                                    onFailure = {
                                        errorMessage = it.message ?: "পাসওয়ার্ড পরিবর্তন ব্যর্থ হয়েছে"
                                    }
                                )
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Text("পাসওয়ার্ড পরিবর্তন সম্পন্ন করুন", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                3 -> {
                    // Step 4: Success
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .background(Color(0xFF10B981).copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(48.dp))
                        }
                        Text(
                            "পাসওয়ার্ড সফলভাবে পরিবর্তন হয়েছে!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                        Text(
                            "আপনার অ্যাকাউন্টের পাসওয়ার্ড সফলভাবে রিসেট সম্পন্ন হয়েছে। এবার নতুন পাসওয়ার্ড দিয়ে লগইন করুন।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        Button(
                            onClick = {
                                onResetSuccess()
                                onBack()
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                        ) {
                            Text("লগইন পেইজে ফিরে যান", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
