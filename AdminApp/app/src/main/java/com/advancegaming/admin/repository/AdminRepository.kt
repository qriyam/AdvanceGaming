package com.advancegaming.admin.repository

import java.util.Locale
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

data class UserData(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val balance: Double = 0.0,
    val totalMatches: Int = 0,
    val wins: Int = 0,
    val isBanned: Boolean = false,
    val isModerator: Boolean = false,
    val createdAt: Long = 0L,
    val profileImageUrl: String = ""
)

data class MatchData(
    val matchId: String = "",
    val title: String = "",
    val gameType: String = "",
    val entryFee: Double = 0.0,
    val prizePool: Double = 0.0,
    val maxPlayers: Int = 0,
    val currentPlayers: Int = 0,
    val status: String = "upcoming", // upcoming, ongoing, completed
    val scheduledTime: Long = 0L,
    val endTime: Long = 0L,
    val roomId: String = "",
    val roomPassword: String = "",
    val winnerId: String = "",
    val winnerName: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class NotificationData(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val topic: String = "users",
    val createdAt: Long = System.currentTimeMillis(),
    val sentBy: String = ""
)

data class WalletTransactionData(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val type: String = "deposit", // deposit or withdrawal
    val amount: Double = 0.0,
    val method: String = "bKash",
    val accountNumber: String = "",
    val transactionId: String = "",
    val status: String = "pending",
    val createdAt: Long = System.currentTimeMillis(),
    val rejectionReason: String? = null
)

data class CreatorApplicationData(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val channelLink: String = "",
    val subscriberCount: String = "",
    val requestedCode: String = "",
    val status: String = "pending",
    val createdAt: Long = System.currentTimeMillis()
)

data class SupportTicketData(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val freeFireUid: String = "",
    val category: String = "",
    val message: String = "",
    val status: String = "open",
    val createdAt: Long = System.currentTimeMillis(),
    val adminReply: String = "",
    val repliedAt: Long = 0L
)

data class ParticipantItem(
    val userId: String = "",
    val name: String = "",
    val inGameUid: String = ""
)

data class DashboardStats(
    val totalUsers: Int = 0,
    val activeMatches: Int = 0,
    val totalRevenue: Double = 0.0,
    val pendingMatches: Int = 0
)

class AdminRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val messaging = FirebaseMessaging.getInstance()

    val currentUser: FirebaseUser? get() = auth.currentUser

    // ==================== AUTH ====================

    suspend fun login(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val user = result.user ?: return Result.failure(Exception("Login failed"))
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkAdminClaim(): Boolean {
        return try {
            val user = auth.currentUser ?: return false
            val tokenResult = user.getIdToken(true).await()
            val claims = tokenResult.claims
            claims["admin"] == true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun checkAdminEmail(email: String): Boolean {
        return try {
            val doc = firestore.collection("adminSettings").document("config").get().await()
            val adminEmails = doc.get("adminEmails") as? List<*> ?: emptyList<Any>()
            val trimmedEmail = email.trim().lowercase()
            adminEmails.any { it.toString().trim().lowercase() == trimmedEmail }
        } catch (e: Exception) {
            android.util.Log.e("AdminRepository", "checkAdminEmail error: ${e.message}", e)
            false
        }
    }

    suspend fun checkModeratorAccess(uid: String): List<String>? {
        return try {
            val doc = firestore.collection("users").document(uid).get().await()
            val isModerator = doc.getBoolean("isModerator") ?: false
            if (!isModerator) return null
            @Suppress("UNCHECKED_CAST")
            val permissions = (doc.get("moderatorPermissions") as? List<*>)?.mapNotNull { it?.toString() }
                ?: listOf("matches", "notifications")
            permissions
        } catch (e: Exception) {
            android.util.Log.e("AdminRepository", "checkModeratorAccess error: ${e.message}", e)
            null
        }
    }

    fun logout() {
        auth.signOut()
    }

    fun isLoggedIn(): Boolean = auth.currentUser != null

    // ==================== DASHBOARD ====================

    suspend fun getDashboardStats(): Result<DashboardStats> {
        return try {
            val usersCount = firestore.collection("users").get().await().size()
            val activeMatches = firestore.collection("matches")
                .whereEqualTo("status", "ongoing").get().await().size()
            val pendingMatches = firestore.collection("matches")
                .whereEqualTo("status", "upcoming").get().await().size()

            // Revenue: sum of all match entry fees * players
            var totalRevenue = 0.0
            val completedMatches = firestore.collection("matches")
                .whereEqualTo("status", "completed").get().await()
            for (doc in completedMatches.documents) {
                val entryFee = (doc.get("entryFee") as? Number)?.toDouble() ?: 0.0
                val players = (doc.get("currentPlayers") as? Number)?.toInt() ?: 0
                totalRevenue += entryFee * players
            }

            Result.success(
                DashboardStats(
                    totalUsers = usersCount,
                    activeMatches = activeMatches,
                    totalRevenue = totalRevenue,
                    pendingMatches = pendingMatches
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== USERS ====================

    suspend fun getAllUsers(): Result<List<UserData>> {
        return try {
            val snapshot = firestore.collection("users").get().await()
            val users = snapshot.documents.mapNotNull { doc ->
                val uid = doc.id
                val name = doc.getString("name") ?: ""
                val email = doc.getString("email") ?: ""
                val phone = doc.getString("phone") ?: ""
                val balance = (doc.get("balance") as? Number)?.toDouble() ?: 0.0
                val totalMatches = (doc.get("totalMatches") as? Number)?.toInt() ?: 0
                val wins = (doc.get("wins") as? Number)?.toInt() ?: 0
                val isBanned = doc.getBoolean("isBanned") ?: false
                val isModerator = doc.getBoolean("isModerator") ?: false
                val createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L
                val profileImageUrl = doc.getString("profileImageUrl") ?: ""
                UserData(
                    uid = uid,
                    name = name,
                    email = email,
                    phone = phone,
                    balance = balance,
                    totalMatches = totalMatches,
                    wins = wins,
                    isBanned = isBanned,
                    isModerator = isModerator,
                    createdAt = createdAt,
                    profileImageUrl = profileImageUrl
                )
            }.sortedByDescending { it.createdAt }
            Result.success(users)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun banUser(uid: String, ban: Boolean): Result<Unit> {
        return try {
            firestore.collection("users").document(uid)
                .update("isBanned", ban).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setModerator(uid: String, isMod: Boolean, permissions: List<String> = emptyList()): Result<Unit> {
        return try {
            val updates = if (isMod) {
                mapOf("isModerator" to true, "moderatorPermissions" to permissions)
            } else {
                mapOf("isModerator" to false, "moderatorPermissions" to emptyList<String>())
            }
            firestore.collection("users").document(uid)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== MATCHES ====================

    suspend fun getAllMatches(): Result<List<MatchData>> {
        return try {
            val snapshot = firestore.collection("matches").get().await()
            val matches = snapshot.documents.mapNotNull { doc ->
                val matchId = doc.id
                val title = doc.getString("title") ?: return@mapNotNull null
                val gameType = doc.getString("gameType") ?: ""
                val entryFee = (doc.get("entryFee") as? Number)?.toDouble() ?: 0.0
                val prizePool = (doc.get("prizePool") as? Number)?.toDouble() ?: 0.0
                val maxPlayers = (doc.get("maxPlayers") as? Number)?.toInt() ?: 0
                val currentPlayers = (doc.get("currentPlayers") as? Number)?.toInt() ?: 0
                val status = doc.getString("status") ?: "upcoming"
                val scheduledTime = (doc.get("scheduledTime") as? Number)?.toLong() ?: 0L
                val endTime = (doc.get("endTime") as? Number)?.toLong() ?: 0L
                val roomId = doc.getString("roomId") ?: ""
                val roomPassword = doc.getString("roomPassword") ?: ""
                val winnerId = doc.getString("winnerId") ?: ""
                val winnerName = doc.getString("winnerName") ?: ""
                val createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L
                MatchData(
                    matchId = matchId,
                    title = title,
                    gameType = gameType,
                    entryFee = entryFee,
                    prizePool = prizePool,
                    maxPlayers = maxPlayers,
                    currentPlayers = currentPlayers,
                    status = status,
                    scheduledTime = scheduledTime,
                    endTime = endTime,
                    roomId = roomId,
                    roomPassword = roomPassword,
                    winnerId = winnerId,
                    winnerName = winnerName,
                    createdAt = createdAt
                )
            }.sortedByDescending { it.createdAt }
            Result.success(matches)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createMatch(match: MatchData): Result<String> {
        return try {
            val docRef = firestore.collection("matches").add(
                hashMapOf(
                    "title" to match.title,
                    "gameType" to match.gameType,
                    "entryFee" to match.entryFee,
                    "prizePool" to match.prizePool,
                    "maxPlayers" to match.maxPlayers,
                    "currentPlayers" to 0,
                    "participantUids" to emptyList<String>(),
                    "status" to "upcoming",
                    "scheduledTime" to match.scheduledTime,
                    "endTime" to match.endTime,
                    "roomId" to match.roomId,
                    "roomPassword" to match.roomPassword,
                    "winnerId" to "",
                    "winnerName" to "",
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMatch(matchId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            firestore.collection("matches").document(matchId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> {
        return try {
            firestore.collection("matches").document(matchId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelAndRefundMatch(match: MatchData): Result<Unit> {
        return try {
            val matchDoc = firestore.collection("matches").document(match.matchId).get().await()
            val entryFee = (matchDoc.get("entryFee") as? Number)?.toDouble() ?: match.entryFee
            val participantUids = matchDoc.get("participantUids") as? List<*> ?: emptyList<Any>()

            // Refund each participant if entry fee was paid
            if (entryFee > 0 && participantUids.isNotEmpty()) {
                for (uidObj in participantUids) {
                    val uid = uidObj.toString()
                    if (uid.isBlank()) continue
                    val userRef = firestore.collection("users").document(uid)
                    try {
                        firestore.runTransaction { tx ->
                            val userSnap = tx.get(userRef)
                            val currentBal = (userSnap.get("balance") as? Number)?.toDouble() ?: 0.0
                            tx.update(userRef, "balance", currentBal + entryFee)

                            val txRef = firestore.collection("walletTransactions").document()
                            tx.set(
                                txRef,
                                mapOf(
                                    "userId" to uid,
                                    "userName" to (userSnap.getString("name") ?: "Player"),
                                    "userEmail" to (userSnap.getString("email") ?: ""),
                                    "type" to "refund",
                                    "amount" to entryFee,
                                    "method" to "Match Refund",
                                    "accountNumber" to "Auto-Refund",
                                    "transactionId" to "REFUND-${match.matchId}",
                                    "status" to "approved",
                                    "createdAt" to System.currentTimeMillis()
                                )
                            )
                        }.await()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                // Send notification to users
                sendNotification(
                    title = "ম্যাচ বাতিল ও রিফান্ড",
                    body = "${match.title} ম্যাচটি বাতিল করা হয়েছে এবং ৳${String.format(Locale.US, "%.0f", entryFee)} আপনার ওয়ালেটে ফেরত দেওয়া হয়েছে।",
                    topic = "users"
                )
            }

            // Finally delete match document
            firestore.collection("matches").document(match.matchId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setMatchWinner(matchId: String, winnerId: String, winnerName: String): Result<Unit> {
        return try {
            val matchDoc = firestore.collection("matches").document(matchId).get().await()
            val prizePool = (matchDoc.get("prizePool") as? Number)?.toDouble() ?: 0.0
            val title = matchDoc.getString("title") ?: "Match"

            firestore.collection("matches").document(matchId).update(
                mapOf(
                    "winnerId" to winnerId,
                    "winnerName" to winnerName,
                    "status" to "completed"
                )
            ).await()

            // Credit prize to winner's balance if user matches
            if (prizePool > 0) {
                val usersSnap = firestore.collection("users").get().await()
                val matchedUser = usersSnap.documents.firstOrNull { doc ->
                    doc.id == winnerId ||
                    doc.getString("email")?.equals(winnerName, ignoreCase = true) == true ||
                    doc.getString("freeFireUid")?.equals(winnerName, ignoreCase = true) == true ||
                    doc.getString("name")?.equals(winnerName, ignoreCase = true) == true
                }
                if (matchedUser != null) {
                    val currentBal = (matchedUser.get("balance") as? Number)?.toDouble() ?: 0.0
                    val currentWins = (matchedUser.get("wins") as? Number)?.toInt() ?: 0
                    firestore.collection("users").document(matchedUser.id).update(
                        mapOf(
                            "balance" to currentBal + prizePool,
                            "wins" to currentWins + 1
                        )
                    ).await()

                    // Add a wallet record for the win
                    firestore.collection("walletTransactions").add(
                        mapOf(
                            "userId" to matchedUser.id,
                            "userName" to (matchedUser.getString("name") ?: winnerName),
                            "userEmail" to (matchedUser.getString("email") ?: ""),
                            "type" to "deposit",
                            "amount" to prizePool,
                            "method" to "Prize Reward",
                            "accountNumber" to "Match Win",
                            "transactionId" to "MATCH-$matchId",
                            "status" to "approved",
                            "createdAt" to System.currentTimeMillis()
                        )
                    ).await()
                }
            }

            // Send push notification about the winner
            sendNotification(
                title = "টুর্নামেন্ট রেজাল্ট ঘোষণা!",
                body = "$title ম্যাচে বিজয়ী হয়েছেন $winnerName! প্রাইজমানি ৳$prizePool প্রদান করা হয়েছে।",
                topic = "users"
            )

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== NOTIFICATIONS ====================

    suspend fun sendNotification(title: String, body: String, topic: String = "users"): Result<Unit> {
        return try {
            val adminEmail = auth.currentUser?.email ?: "admin"
            // Add to Firestore - Cloud Function will trigger FCM send
            firestore.collection("notifications").add(
                hashMapOf(
                    "title" to title,
                    "body" to body,
                    "topic" to topic,
                    "createdAt" to System.currentTimeMillis(),
                    "sentBy" to adminEmail,
                    "status" to "pending"
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getNotificationHistory(): Result<List<NotificationData>> {
        return try {
            val snapshot = runCatching {
                firestore.collection("notifications")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(50)
                    .get().await()
            }.getOrElse {
                firestore.collection("notifications")
                    .limit(50)
                    .get().await()
            }
            val list = snapshot.documents.mapNotNull { doc ->
                NotificationData(
                    id = doc.id,
                    title = doc.getString("title") ?: "",
                    body = doc.getString("body") ?: "",
                    topic = doc.getString("topic") ?: "users",
                    createdAt = doc.getLong("createdAt") ?: 0L,
                    sentBy = doc.getString("sentBy") ?: ""
                )
            }.sortedByDescending { it.createdAt }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== WALLET & TRANSACTIONS ====================

    suspend fun getPendingTransactions(): Result<List<WalletTransactionData>> {
        return try {
            val snapshot = firestore.collection("walletTransactions")
                .whereEqualTo("status", "pending")
                .get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                WalletTransactionData(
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
                    createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L,
                    rejectionReason = doc.getString("rejectionReason")
                )
            }.sortedByDescending { it.createdAt }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun approveTransaction(tx: WalletTransactionData): Result<Unit> {
        return try {
            firestore.collection("walletTransactions").document(tx.id)
                .update("status", "approved").await()
            if (tx.type == "deposit" && tx.userId.isNotBlank()) {
                val userRef = firestore.collection("users").document(tx.userId)
                firestore.runTransaction { transaction ->
                    val snap = transaction.get(userRef)
                    val currentBal = (snap.get("balance") as? Number)?.toDouble() ?: 0.0
                    transaction.update(userRef, "balance", currentBal + tx.amount)
                }.await()
                sendNotification(
                    title = "ডিপোজিট অনুমোদিত!",
                    body = "আপনার ৳${String.format(Locale.US, "%.0f", tx.amount)} ডিপোজিট সফল হয়েছে এবং ব্যালেন্সে যোগ হয়েছে।",
                    topic = "users"
                )
            } else if (tx.type == "withdrawal") {
                sendNotification(
                    title = "উইথড্র সম্পন্ন!",
                    body = "আপনার ৳${String.format(Locale.US, "%.0f", tx.amount)} উত্তোলন সফলভাবে ${tx.method} নম্বরে পাঠানো হয়েছে।",
                    topic = "users"
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rejectTransaction(tx: WalletTransactionData, reason: String = "বাতিল করা হয়েছে"): Result<Unit> {
        return try {
            firestore.collection("walletTransactions").document(tx.id).update(
                mapOf(
                    "status" to "rejected",
                    "rejectionReason" to reason
                )
            ).await()
            if (tx.type == "withdrawal" && tx.userId.isNotBlank()) {
                val userRef = firestore.collection("users").document(tx.userId)
                firestore.runTransaction { transaction ->
                    val snap = transaction.get(userRef)
                    val currentBal = (snap.get("balance") as? Number)?.toDouble() ?: 0.0
                    transaction.update(userRef, "balance", currentBal + tx.amount)
                }.await()
                sendNotification(
                    title = "উইথড্র রিকোয়েস্ট বাতিল",
                    body = "আপনার ৳${String.format(Locale.US, "%.0f", tx.amount)} উইথড্র রিকোয়েস্ট বাতিল করা হয়েছে এবং টাকা ওয়ালেটে ফেরত দেওয়া হয়েছে।",
                    topic = "users"
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== CREATOR APPLICATIONS ====================

    suspend fun getPendingCreatorApplications(): Result<List<CreatorApplicationData>> {
        return try {
            val snapshot = firestore.collection("creatorApplications")
                .whereEqualTo("status", "pending")
                .get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                CreatorApplicationData(
                    id = doc.id,
                    userId = doc.getString("userId").orEmpty(),
                    userName = doc.getString("userName").orEmpty(),
                    userEmail = doc.getString("userEmail").orEmpty(),
                    channelLink = doc.getString("channelLink").orEmpty(),
                    subscriberCount = doc.getString("subscriberCount").orEmpty(),
                    requestedCode = doc.getString("requestedCode").orEmpty(),
                    status = doc.getString("status") ?: "pending",
                    createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L
                )
            }.sortedByDescending { it.createdAt }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun approveCreatorApplication(app: CreatorApplicationData): Result<Unit> {
        return try {
            firestore.collection("creatorApplications").document(app.id)
                .update("status", "approved").await()
            if (app.userId.isNotBlank()) {
                firestore.collection("users").document(app.userId).update(
                    mapOf(
                        "isCreator" to true,
                        "creatorCode" to app.requestedCode.uppercase()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rejectCreatorApplication(appId: String): Result<Unit> {
        return try {
            firestore.collection("creatorApplications").document(appId)
                .update("status", "rejected").await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== SUPPORT TICKETS ====================

    suspend fun getOpenSupportTickets(): Result<List<SupportTicketData>> {
        return try {
            val snapshot = firestore.collection("supportTickets").get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                val status = doc.getString("status") ?: "open"
                if (status == "resolved") return@mapNotNull null
                SupportTicketData(
                    id = doc.id,
                    userId = doc.getString("userId").orEmpty(),
                    userName = doc.getString("userName").orEmpty(),
                    userEmail = doc.getString("userEmail").orEmpty(),
                    freeFireUid = doc.getString("freeFireUid").orEmpty(),
                    category = doc.getString("category").orEmpty(),
                    message = doc.getString("message").orEmpty(),
                    status = status,
                    createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L,
                    adminReply = doc.getString("adminReply").orEmpty(),
                    repliedAt = (doc.get("repliedAt") as? Number)?.toLong() ?: 0L
                )
            }.sortedByDescending { it.createdAt }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun listenToSupportTickets(onUpdate: (List<SupportTicketData>) -> Unit): com.google.firebase.firestore.ListenerRegistration {
        return firestore.collection("supportTickets")
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { doc ->
                    val status = doc.getString("status") ?: "open"
                    if (status == "resolved") return@mapNotNull null
                    SupportTicketData(
                        id = doc.id,
                        userId = doc.getString("userId").orEmpty(),
                        userName = doc.getString("userName").orEmpty(),
                        userEmail = doc.getString("userEmail").orEmpty(),
                        freeFireUid = doc.getString("freeFireUid").orEmpty(),
                        category = doc.getString("category").orEmpty(),
                        message = doc.getString("message").orEmpty(),
                        status = status,
                        createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L,
                        adminReply = doc.getString("adminReply").orEmpty(),
                        repliedAt = (doc.get("repliedAt") as? Number)?.toLong() ?: 0L
                    )
                }?.sortedByDescending { it.createdAt } ?: emptyList()
                onUpdate(list)
            }
    }

    suspend fun replyToSupportTicket(ticket: SupportTicketData, replyMessage: String): Result<Unit> {
        return try {
            val adminEmail = auth.currentUser?.email ?: "Admin"
            firestore.collection("supportTickets").document(ticket.id).update(
                mapOf(
                    "adminReply" to replyMessage.trim(),
                    "repliedAt" to System.currentTimeMillis(),
                    "status" to "replied"
                )
            ).await()

            // শুধুমাত্র সেই ইউজারের কাছে নোটিফিকেশন ব্যাক যাবে
            val notifData = hashMapOf(
                "title" to "সাপোর্ট মেসেজের উত্তর",
                "body" to "অ্যাডমিন: ${replyMessage.trim()}",
                "targetUserId" to ticket.userId,
                "topic" to "user_${ticket.userId}",
                "createdAt" to System.currentTimeMillis(),
                "sentBy" to adminEmail,
                "status" to "pending"
            )
            firestore.collection("notifications").add(notifData).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveSupportTicket(ticket: SupportTicketData): Result<Unit> {
        return try {
            val adminEmail = auth.currentUser?.email ?: "Admin"
            firestore.collection("supportTickets").document(ticket.id)
                .update(
                    mapOf(
                        "status" to "resolved",
                        "resolvedAt" to System.currentTimeMillis()
                    )
                ).await()

            // শুধুমাত্র সেই ইউজারের কাছে নোটিফিকেশন ব্যাক যাবে
            val notifData = hashMapOf(
                "title" to "সাপোর্ট সমস্যার সমাধান হয়েছে",
                "body" to "অ্যাডমিন আপনার সাপোর্ট রিকোয়েস্ট সমাধান করেছেন।",
                "targetUserId" to ticket.userId,
                "topic" to "user_${ticket.userId}",
                "createdAt" to System.currentTimeMillis(),
                "sentBy" to adminEmail,
                "status" to "pending"
            )
            firestore.collection("notifications").add(notifData).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== MATCH PARTICIPANTS FOR WINNER ====================

    suspend fun getMatchParticipants(matchId: String): Result<List<ParticipantItem>> {
        return try {
            val list = mutableListOf<ParticipantItem>()
            val participantsSnap = firestore.collection("matches").document(matchId)
                .collection("participants").get().await()

            for (doc in participantsSnap.documents) {
                list.add(
                    ParticipantItem(
                        userId = doc.getString("id") ?: doc.id,
                        name = doc.getString("name") ?: "Player",
                        inGameUid = doc.getString("inGameUid") ?: ""
                    )
                )
            }

            // Also load all registered users as fallback/complete list
            val usersSnap = firestore.collection("users").get().await()
            for (doc in usersSnap.documents) {
                val uid = doc.id
                if (list.none { it.userId == uid }) {
                    val name = doc.getString("name")?.ifBlank { null } ?: doc.getString("email") ?: "User"
                    val uidVal = doc.getString("freeFireUid") ?: ""
                    list.add(ParticipantItem(userId = uid, name = name, inGameUid = uidVal))
                }
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
