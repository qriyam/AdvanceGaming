package com.advancegaming.app.data.firestore

import com.advancegaming.app.domain.model.WalletTransaction
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreWalletRepository @Inject constructor() {

    private val firestore get() = FirebaseFirestore.getInstance()
    private val auth get() = FirebaseAuth.getInstance()

    fun getTransactions(): Flow<List<WalletTransaction>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = firestore.collection("walletTransactions")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    WalletTransaction(
                        id = doc.id,
                        userId = doc.getString("userId").orEmpty(),
                        userName = doc.getString("userName").orEmpty(),
                        userEmail = doc.getString("userEmail").orEmpty(),
                        type = doc.getString("type") ?: "deposit",
                        amount = (doc.get("amount") as? Number)?.toDouble() ?: 0.0,
                        method = doc.getString("method") ?: "bKash",
                        accountNumber = doc.getString("accountNumber").orEmpty(),
                        transactionId = doc.getString("transactionId").orEmpty(),
                        status = doc.getString("status") ?: "pending",
                        createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: System.currentTimeMillis(),
                        rejectionReason = doc.getString("rejectionReason")
                    )
                }?.sortedByDescending { it.createdAt } ?: emptyList()
                trySend(list)
            }

        awaitClose { listener.remove() }
    }

    suspend fun requestDeposit(
        amount: Double,
        method: String,
        senderNumber: String,
        transactionId: String
    ): Result<Unit> = runCatching {
        val user = auth.currentUser ?: throw IllegalStateException("Not logged in")
        val userDoc = firestore.collection("users").document(user.uid).get().await()
        val userName = userDoc.getString("name") ?: user.displayName.orEmpty().ifBlank { "User" }

        val data = hashMapOf(
            "userId" to user.uid,
            "userName" to userName,
            "userEmail" to user.email.orEmpty(),
            "type" to "deposit",
            "amount" to amount,
            "method" to method,
            "accountNumber" to senderNumber.trim(),
            "transactionId" to transactionId.trim().uppercase(),
            "status" to "pending",
            "createdAt" to System.currentTimeMillis()
        )

        firestore.collection("walletTransactions").add(data).await()
    }

    suspend fun requestWithdrawal(
        amount: Double,
        method: String,
        receiverNumber: String
    ): Result<Unit> = runCatching {
        val user = auth.currentUser ?: throw IllegalStateException("Not logged in")
        val userRef = firestore.collection("users").document(user.uid)

        firestore.runTransaction { transaction ->
            val userSnap = transaction.get(userRef)
            val currentBalance = (userSnap.get("balance") as? Number)?.toDouble() ?: 0.0

            if (currentBalance < amount) {
                throw IllegalStateException("পর্যাপ্ত ব্যালেন্স নেই (বর্তমান ব্যালেন্স: ৳$currentBalance)")
            }

            // Deduct balance atomically
            val newBalance = currentBalance - amount
            transaction.update(userRef, "balance", newBalance)

            val userName = userSnap.getString("name") ?: user.displayName.orEmpty().ifBlank { "User" }
            val newTxRef = firestore.collection("walletTransactions").document()

            val txData = hashMapOf(
                "userId" to user.uid,
                "userName" to userName,
                "userEmail" to user.email.orEmpty(),
                "type" to "withdrawal",
                "amount" to amount,
                "method" to method,
                "accountNumber" to receiverNumber.trim(),
                "transactionId" to "",
                "status" to "pending",
                "createdAt" to System.currentTimeMillis()
            )
            transaction.set(newTxRef, txData)
        }.await()
    }

    suspend fun getAdminPaymentNumbers(): Pair<String, String> {
        return try {
            val doc = firestore.collection("adminSettings").document("appConfig").get().await()
            val contact = doc.getString("supportContact").orEmpty()
            val bkash = doc.getString("bkashNumber") ?: (if (contact.isNotBlank()) contact else "01800000000")
            val nagad = doc.getString("nagadNumber") ?: (if (contact.isNotBlank()) contact else "01800000000")
            Pair(bkash, nagad)
        } catch (e: Exception) {
            Pair("01800000000", "01700000000")
        }
    }
}
