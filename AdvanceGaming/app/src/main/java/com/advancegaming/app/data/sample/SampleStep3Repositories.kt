package com.advancegaming.app.data.sample

import com.advancegaming.app.BuildConfig
import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.data.prefs.UserPrefsRepository
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.*
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/** ⚠️ নমুনা: আসল notification server-side event থেকে তৈরি হবে (Phase 5)। */
@Singleton
class SampleNotificationRepository @Inject constructor() : NotificationRepository {
    private val now = Instant.now()
    private fun n(id: String, type: NotificationType, title: String, body: String, minutesAgo: Long, read: Boolean, route: String?) =
        AppNotification(id, type, title, body, now.minus(minutesAgo, ChronoUnit.MINUTES), read, route, isSample = true)

    private fun initialNotifications() = listOf(
        n("n1", NotificationType.Announcement, "Advance Gaming-এ আপনাকে স্বাগতম!", "আপনার প্রোফাইলে সঠিক Free Fire UID যোগ করুন এবং টুর্নামেন্টে অংশ নিতে প্রস্তুত হন।", 5, false, "profile/edit"),
    )

    private val items = MutableStateFlow(initialNotifications())
    override val notifications: Flow<List<AppNotification>> = items
    override val unreadCount: Flow<Int> = items.map { l -> l.count { !it.isRead } }

    fun reset() {
        items.value = initialNotifications()
    }

    override suspend fun markRead(id: String): Result<Unit> = runCatching {
        items.update { l -> l.map { if (it.id == id) it.copy(isRead = true) else it } }
    }
    override suspend fun markAllRead(): Result<Unit> = runCatching {
        items.update { l -> l.map { it.copy(isRead = true) } }
    }
}

/** ⚠️ নমুনা: memory-তে। আসল সংস্করণে Supabase profiles টেবিল, server-side যাচাইসহ। */
@Singleton
class SampleProfileRepository @Inject constructor(
    private val auth: AuthRepository,
    private val prefs: UserPrefsRepository,
) : ProfileRepository {
    private data class Edits(val owner: String, val name: String, val country: Region?, val uid: String?)
    @Volatile private var edits: Edits? = null

    fun reset() {
        edits = null
    }

    override suspend fun getProfile(): Result<UserProfile> = runCatching {
        val user = auth.authState.first() ?: throw IllegalStateException("Not logged in")
        val e = edits?.takeIf { it.owner == user.uid }
        val pending = prefs.pendingCountry.first()?.let { c -> Region.entries.firstOrNull { it.name == c } }
        UserProfile(
            name = e?.name ?: user.displayName.orEmpty(),
            email = user.email.orEmpty(),
            emailVerified = user.isEmailVerified,
            country = e?.country ?: pending,
            freeFireUid = e?.uid,
        )
    }

    override suspend fun updateProfile(name: String, country: Region?, freeFireUid: String): Result<UserProfile> = runCatching {
        delay(300)
        require(ProfileRules.validName(name) && ProfileRules.validUid(freeFireUid))
        val user = auth.authState.first() ?: throw IllegalStateException("Not logged in")
        edits = Edits(user.uid, name.trim(), country, freeFireUid.ifBlank { null })
        getProfile().getOrThrow()
    }
}

/**
 * ⚠️ নমুনা। Release build-এ payout বন্ধ (server flag-এর অনুকরণ), তাই prize/method/request খালি।
 * Debug build-এ UI-র প্রিভিউয়ের জন্য চালু ও নমুনা prize থাকে। কোনো আসল টাকা বা আসল নম্বর জড়িত নয়।
 */
@Singleton
class SamplePayoutRepository @Inject constructor() : PayoutRepository {
    private val enabled = BuildConfig.DEBUG
    private val lock = Any()
    private val now = Instant.now()
    private fun initialPrizes() = emptyList<PrizeAllocation>()
    private var prizes = initialPrizes()
    private val methods = mutableListOf<PayoutMethod>()
    private val requests = mutableListOf<PayoutRequest>()

    fun reset() {
        synchronized(lock) {
            prizes = initialPrizes()
            methods.clear()
            requests.clear()
        }
    }

    override suspend fun isEnabled() = enabled

    override suspend fun getPrizes(): Result<List<PrizeAllocation>> {
        delay(200)
        return Result.success(if (enabled) synchronized(lock) { prizes } else emptyList())
    }

    override suspend fun getMethods(): Result<List<PayoutMethod>> = Result.success(synchronized(lock) { methods.toList() })
    override suspend fun getRequests(): Result<List<PayoutRequest>> = Result.success(synchronized(lock) { requests.toList() })

    override suspend fun addMethod(type: PayoutType, holderName: String, number: String): Result<PayoutMethod> = runCatching {
        delay(300)
        if (!enabled) throw PayoutDisabledException()
        require(PayoutRules.validHolder(holderName) && PayoutRules.validMobile(number))
        // পুরো নম্বর কোথাও সংরক্ষণ বা log করা হয় না; শুধু masked রূপ রাখা হয় (নমুনায়)।
        val m = PayoutMethod("pm${System.nanoTime()}", type, holderName.trim(), PayoutRules.mask(number))
        synchronized(lock) { methods += m }
        m
    }

    override suspend fun requestPayout(prizeId: String, methodId: String): Result<PayoutRequest> = runCatching {
        delay(400)
        if (!enabled) throw PayoutDisabledException()
        synchronized(lock) {
            val prize = prizes.firstOrNull { it.id == prizeId } ?: throw NoSuchElementException()
            if (prize.status != PrizeStatus.Awarded) throw PrizeAlreadyRequestedException()
            if (methods.none { it.id == methodId }) throw NoSuchElementException()
            val req = PayoutRequest(
                "r${System.nanoTime()}", prize.id, prize.tournamentTitle, prize.amountMinor, prize.currency,
                PayoutStatus.Pending, Instant.now(), isSample = true,
            )
            requests += req
            prizes = prizes.map { if (it.id == prizeId) it.copy(status = PrizeStatus.RequestPending) else it }
            req
        }
    }
}

@Singleton
class SampleSupportRepository @Inject constructor() : SupportRepository {
    override suspend fun submit(category: SupportCategory, message: String): Result<Unit> {
        delay(500)
        return Result.success(Unit)   // আসল সংস্করণে support টিকিট তৈরি হবে
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SampleStep3Module {
    @Binds abstract fun notifications(impl: com.advancegaming.app.data.firestore.FirestoreNotificationRepository): NotificationRepository
    @Binds abstract fun profile(impl: com.advancegaming.app.data.firestore.FirestoreProfileRepository): ProfileRepository
    @Binds abstract fun payout(impl: SamplePayoutRepository): PayoutRepository
    @Binds abstract fun support(impl: com.advancegaming.app.data.firestore.FirestoreSupportRepository): SupportRepository
}
