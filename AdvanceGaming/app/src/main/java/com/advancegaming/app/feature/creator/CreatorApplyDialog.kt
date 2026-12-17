package com.advancegaming.app.feature.creator

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.advancegaming.app.core.designsystem.Spacing
import com.advancegaming.app.feature.auth.AgPrimaryButton
import com.advancegaming.app.feature.auth.AgTextField
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun CreatorApplyDialog(
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var channelName by remember { mutableStateOf("") }
    var channelUrl by remember { mutableStateOf("") }
    var desiredCode by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text("ক্রিয়েটর পার্টনারশিপ আবেদন", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    "আপনি কি ফ্রি ফায়ার কন্টেন্ট ক্রিয়েটর বা ইউটিউবার? আমাদের পার্টনার হয়ে নিজস্ব জয়েনিং কোড নিন এবং প্লেয়ার যুক্ত করে রিওয়ার্ড পান।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AgTextField(
                    value = channelName,
                    onValueChange = { channelName = it },
                    label = "ইউটিউব / ফেসবুক পেজের নাম",
                    leadingIcon = Icons.Filled.SmartDisplay
                )
                AgTextField(
                    value = channelUrl,
                    onValueChange = { channelUrl = it },
                    label = "চ্যানেল লিংক",
                    leadingIcon = Icons.Filled.Link
                )
                AgTextField(
                    value = desiredCode,
                    onValueChange = { input -> desiredCode = input.uppercase().filter { ch: Char -> ch.isLetterOrDigit() } },
                    label = "পছন্দের ক্রিয়েটর কোড (যেমন: TALHA)",
                    leadingIcon = Icons.Filled.CardGiftcard
                )
                AgTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = "হোয়াটসঅ্যাপ / মোবাইল নম্বর",
                    leadingIcon = Icons.Filled.Phone
                )

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            AgPrimaryButton(
                text = if (isSubmitting) "জমা হচ্ছে..." else "আবেদন জমা দিন",
                loading = isSubmitting,
            ) {
                if (channelName.trim().length < 2) {
                    errorText = "চ্যানেলের নাম সঠিকভাবে দিন"
                    return@AgPrimaryButton
                }
                if (desiredCode.trim().length < 3) {
                    errorText = "পছন্দের কোড কমপক্ষে ৩ অক্ষরের হতে হবে"
                    return@AgPrimaryButton
                }
                if (contactPhone.trim().length < 6) {
                    errorText = "মোবাইল নম্বর সঠিকভাবে দিন"
                    return@AgPrimaryButton
                }
                errorText = null
                isSubmitting = true
                scope.launch {
                    try {
                        val auth = FirebaseAuth.getInstance()
                        val user = auth.currentUser
                        val db = FirebaseFirestore.getInstance()
                        val appData = hashMapOf(
                            "userId" to (user?.uid ?: ""),
                            "userEmail" to (user?.email ?: ""),
                            "userName" to (user?.displayName ?: ""),
                            "channelName" to channelName.trim(),
                            "channelUrl" to channelUrl.trim(),
                            "desiredCode" to desiredCode.trim().uppercase(),
                            "contactPhone" to contactPhone.trim(),
                            "status" to "pending",
                            "appliedAt" to System.currentTimeMillis()
                        )
                        db.collection("creatorApplications").add(appData).await()

                        // অ্যাডমিনকে নোটিফিকেশন জানানো
                        val notifData = hashMapOf(
                            "title" to "নতুন ক্রিয়েটর আবেদন: ${channelName.trim()}",
                            "body" to "কোড চাওয়া হয়েছে: ${desiredCode.trim().uppercase()} (ফোন: ${contactPhone.trim()})",
                            "topic" to "admin",
                            "createdAt" to System.currentTimeMillis(),
                            "sentBy" to (user?.email ?: "user"),
                            "status" to "pending"
                        )
                        runCatching { db.collection("notifications").add(notifData).await() }

                        Toast.makeText(context, "আবেদন সফলভাবে জমা হয়েছে! অ্যাডমিন রিভিউ করে অনুমোদন দেবেন।", Toast.LENGTH_LONG).show()
                        onSuccess()
                    } catch (e: Exception) {
                        errorText = "আবেদন ব্যর্থ হয়েছে: ${e.message}"
                        isSubmitting = false
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("বাতিল")
            }
        }
    )
}
