package com.advancegaming.app.feature.auth

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.advancegaming.app.core.designsystem.Spacing
import com.advancegaming.app.data.auth.PasswordResetRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordDialog(
    initialEmail: String = "",
    resetRepo: PasswordResetRepository,
    onDismiss: () -> Unit,
    onResetSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var email by remember { mutableStateOf(initialEmail) }
    var otp by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // 0 = Email Input, 1 = OTP Verification, 2 = New Password, 3 = Success
    var currentStep by remember { mutableIntStateOf(if (initialEmail.isNotBlank()) 0 else 0) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            when (currentStep) {
                0 -> {
                    // Step 1: Request OTP
                    Text(
                        "পাসওয়ার্ড ভুলে গেছেন?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "আপনার নিবন্ধিত ইমেইল অ্যাড্রেসটি লিখুন। আমরা একটি ৬ ডিজিটের গোপন ওটিপি (OTP) পাঠাব।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; errorMessage = null },
                        label = { Text("ইমেইল অ্যাড্রেস") },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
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
                                        Toast.makeText(context, "ওটিপি কোড ইমেইলে পাঠানো হয়েছে!", Toast.LENGTH_SHORT).show()
                                        currentStep = 1
                                    },
                                    onFailure = {
                                        errorMessage = it.message ?: "ইমেইল পাঠাতে ব্যর্থ হয়েছে"
                                    }
                                )
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("ওটিপি কোড পাঠান", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                1 -> {
                    // Step 2: Verify OTP
                    Text(
                        "ওটিপি কোড যাচাই",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "আমরা $email ঠিকানায় ৬ ডিজিটের একটি কোড পাঠিয়েছি। কোডটি নিচে লিখুন:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = otp,
                        onValueChange = {
                            if (it.length <= 6) {
                                otp = it.filter { char -> char.isDigit() }
                                errorMessage = null
                            }
                        },
                        label = { Text("৬ ডিজিটের ওটিপি") },
                        leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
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
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("যাচাই করুন", fontWeight = FontWeight.Bold)
                        }
                    }

                    TextButton(
                        onClick = {
                            isLoading = true
                            scope.launch {
                                resetRepo.sendPasswordResetOtp(email)
                                isLoading = false
                                Toast.makeText(context, "নতুন ওটিপি কোড পাঠানো হয়েছে!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("পুনরায় ওটিপি পাঠান")
                    }
                }

                2 -> {
                    // Step 3: Set New Password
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
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("পাসওয়ার্ড পরিবর্তন সম্পন্ন করুন", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                3 -> {
                    // Step 4: Success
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
                    Button(
                        onClick = {
                            onResetSuccess()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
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
