package com.advancegaming.app.domain.model

import com.advancegaming.app.core.admin.AdminConfig
import java.time.Instant

// ---------- Notifications ----------
enum class NotificationType {
    RegistrationConfirmed, ScheduleChanged, MatchReminder, RoomPublished, ResultPublished,
    DisputeUpdate, PrizeAwarded, PayoutUpdate, Announcement,
}

data class AppNotification(
    val id: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    val createdAt: Instant,
    val isRead: Boolean,
    /** অ্যাপের ভেতরের গন্তব্য। ব্যবহারের আগে DeepLinks.isSafe দিয়ে যাচাই হয়। */
    val route: String? = null,
    val isSample: Boolean = false,
)

enum class NotifPref { Matches, Results, Prizes, Announcements }

data class NotificationPrefs(
    val matches: Boolean = true,
    val results: Boolean = true,
    val prizes: Boolean = true,
    val announcements: Boolean = true,
)

// ---------- Profile ----------
data class UserProfile(
    val name: String,
    val email: String,
    val emailVerified: Boolean,
    val country: Region?,
    val freeFireUid: String?,
    val avatarUrl: String? = null,   // Phase 3: Supabase Storage URL
    val isCreator: Boolean = false,
    val creatorCode: String? = null,
    val balance: Double = 0.0,
    val isBanned: Boolean = false,
) {
    val isComplete: Boolean get() = !freeFireUid.isNullOrBlank()
    val isAdmin: Boolean get() = AdminConfig.isAdmin(email)
}

// ---------- Wallet & Transactions ----------
data class WalletTransaction(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val type: String = "deposit", // "deposit" or "withdrawal"
    val amount: Double = 0.0,
    val method: String = "bKash", // "bKash", "Nagad", "Rocket"
    val accountNumber: String = "",
    val transactionId: String = "",
    val status: String = "pending", // "pending", "approved", "rejected"
    val createdAt: Long = System.currentTimeMillis(),
    val rejectionReason: String? = null
)

object ProfileRules {
    fun validName(n: String) = n.trim().length in 2..40
    /** খালি থাকতে পারে (পরে দেওয়া যায়), দিলে ৬–১৬ সংখ্যা। */
    fun validUid(u: String) = u.trim().isEmpty() || u.trim().matches(Regex("\\d{6,16}"))
}

// ---------- Prize / Payout (wallet নয়) ----------
enum class PayoutType(val label: String) { Bkash("bKash"), Nagad("Nagad") }
enum class PrizeStatus { Awarded, RequestPending, Paid }
enum class PayoutStatus { Pending, UnderReview, Approved, Processing, Paid, Rejected }

/** টাকা integer minor unit-এ (পয়সা/সেন)। float নয়। পরিমাণ সবসময় server ঠিক করে। */
data class PrizeAllocation(
    val id: String,
    val tournamentTitle: String,
    val amountMinor: Long,
    val currency: String,
    val status: PrizeStatus,
    val awardedAt: Instant,
    val isSample: Boolean = false,
)

data class PayoutMethod(val id: String, val type: PayoutType, val holderName: String, val maskedNumber: String)

data class PayoutRequest(
    val id: String,
    val prizeId: String,
    val tournamentTitle: String,
    val amountMinor: Long,
    val currency: String,
    val status: PayoutStatus,
    val createdAt: Instant,
    val rejectionReason: String? = null,
    val isSample: Boolean = false,
)

object PayoutRules {
    fun validHolder(n: String) = n.trim().length in 2..60
    fun validMobile(n: String) = n.trim().matches(Regex("01\\d{9}"))
    fun mask(n: String) = "•••••••" + n.trim().takeLast(4)
}

enum class SupportCategory { Account, Tournament, Payout, Other }
