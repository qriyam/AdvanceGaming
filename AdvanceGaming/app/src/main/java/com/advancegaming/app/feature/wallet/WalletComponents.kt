package com.advancegaming.app.feature.wallet

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.advancegaming.app.core.designsystem.AgCard
import com.advancegaming.app.core.designsystem.Spacing
import com.advancegaming.app.domain.model.WalletTransaction
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WalletCard(
    balance: Double,
    onDepositClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AgCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    Icon(
                        Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        "আমার ওয়ালেট ব্যালেন্স",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onHistoryClick) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("হিস্ট্রি", fontSize = 13.sp)
                }
            }

            Text(
                "৳ ${String.format(Locale.US, "%.2f", balance)}",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF2563EB),
                modifier = Modifier.padding(vertical = Spacing.xs)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Button(
                    onClick = onDepositClick,
                    modifier = Modifier.weight(1f).height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("টাকা যোগ", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onWithdrawClick,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.ArrowOutward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("উইথড্র", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepositBottomSheet(
    adminBkash: String,
    adminNagad: String,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, method: String, senderNumber: String, trxId: String) -> Unit
) {
    val context = LocalContext.current
    var selectedMethod by remember { mutableStateOf("bKash") }
    var amountText by remember { mutableStateOf("") }
    var senderNumber by remember { mutableStateOf("") }
    var trxId by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    val currentNumber = if (selectedMethod == "bKash") adminBkash else adminNagad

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
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Text("টাকা যোগ করুন (Add Money)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "নিচের নম্বরে Send Money করে ট্রানজ্যাকশন আইডি ও প্রেরকের নম্বর দিন:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Method Selector
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                FilterChip(
                    selected = selectedMethod == "bKash",
                    onClick = { selectedMethod = "bKash" },
                    label = { Text("bKash (Send Money)") }
                )
                FilterChip(
                    selected = selectedMethod == "Nagad",
                    onClick = { selectedMethod = "Nagad" },
                    label = { Text("Nagad (Send Money)") }
                )
            }

            // Copy Number Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("$selectedMethod পার্সোনাল নম্বর:", style = MaterialTheme.typography.bodySmall)
                        Text(currentNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Number", currentNumber))
                        Toast.makeText(context, "নম্বর কপি করা হয়েছে", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy")
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { char -> char.isDigit() } },
                label = { Text("টাকার পরিমাণ (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = senderNumber,
                onValueChange = { senderNumber = it.filter { char -> char.isDigit() }.take(11) },
                label = { Text("যে নম্বর থেকে টাকা পাঠিয়েছেন (Sender No)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = trxId,
                onValueChange = { trxId = it.take(20) },
                label = { Text("ট্রানজ্যাকশন আইডি (TrxID)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt < 20.0) {
                        Toast.makeText(context, "সর্বনিম্ন ২০ টাকা যোগ করতে পারবেন", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (senderNumber.length < 11) {
                        Toast.makeText(context, "সঠিক ১১ ডিজিটের মোবাইল নম্বর দিন", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (trxId.isBlank()) {
                        Toast.makeText(context, "Transaction ID দিন", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isSubmitting = true
                    onSubmit(amt, selectedMethod, senderNumber, trxId)
                },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("রিকোয়েস্ট সাবমিট করুন", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawBottomSheet(
    currentBalance: Double,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, method: String, receiverNumber: String) -> Unit
) {
    val context = LocalContext.current
    var selectedMethod by remember { mutableStateOf("bKash") }
    var amountText by remember { mutableStateOf("") }
    var receiverNumber by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Text("টাকা উত্তোলন (Withdraw)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "বর্তমান ব্যালেন্স: ৳ ${String.format(Locale.US, "%.2f", currentBalance)} (সর্বনিম্ন ৫০ টাকা)",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF2563EB),
                fontWeight = FontWeight.SemiBold
            )

            // Method Selector
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                listOf("bKash", "Nagad", "Rocket").forEach { m ->
                    FilterChip(
                        selected = selectedMethod == m,
                        onClick = { selectedMethod = m },
                        label = { Text(m) }
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { char -> char.isDigit() } },
                label = { Text("উত্তোলনের পরিমাণ (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = receiverNumber,
                onValueChange = { receiverNumber = it.filter { char -> char.isDigit() }.take(11) },
                label = { Text("টাকা গ্রহণের $selectedMethod নম্বর") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt < 50.0) {
                        Toast.makeText(context, "সর্বনিম্ন ৫০ টাকা উইথড্র করা যাবে", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (amt > currentBalance) {
                        Toast.makeText(context, "আপনার অ্যাকাউন্টে পর্যাপ্ত ব্যালেন্স নেই", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (receiverNumber.length < 11) {
                        Toast.makeText(context, "সঠিক ১১ ডিজিটের মোবাইল নম্বর দিন", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isSubmitting = true
                    onSubmit(amt, selectedMethod, receiverNumber)
                },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("উইথড্র রিকোয়েস্ট পাঠান", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryBottomSheet(
    transactions: List<WalletTransaction>,
    onDismiss: () -> Unit
) {
    val sdf = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md)
                .padding(bottom = Spacing.xl)
        ) {
            Text(
                "লেনদেন হিস্ট্রি (Transactions)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = Spacing.sm)
            )

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("কোনো লেনদেন রেকর্ড পাওয়া যায়নি", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    items(transactions) { tx ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                ) {
                                    Icon(
                                        if (tx.type == "deposit") Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                        contentDescription = null,
                                        tint = if (tx.type == "deposit") Color(0xFF10B981) else Color(0xFFEF4444)
                                    )
                                    Column {
                                        Text(
                                            if (tx.type == "deposit") "টাকা যোগ (${tx.method})" else "উইথড্র (${tx.method})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            sdf.format(Date(tx.createdAt)),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (tx.transactionId.isNotBlank()) {
                                            Text("Trx: ${tx.transactionId}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${if (tx.type == "deposit") "+" else "-"}৳${String.format(Locale.US, "%.0f", tx.amount)}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = if (tx.type == "deposit") Color(0xFF10B981) else Color(0xFFEF4444)
                                    )
                                    val (statusText, statusColor) = when (tx.status) {
                                        "approved" -> Pair("অনুমোদিত", Color(0xFF10B981))
                                        "rejected" -> Pair("বাতিল", Color(0xFFEF4444))
                                        else -> Pair("অপেক্ষমান", Color(0xFFF59E0B))
                                    }
                                    Text(
                                        statusText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
