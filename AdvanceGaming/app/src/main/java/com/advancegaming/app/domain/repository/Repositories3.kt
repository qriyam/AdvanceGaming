package com.advancegaming.app.domain.repository

import com.advancegaming.app.domain.model.*
import kotlinx.coroutines.flow.Flow

class ProfileIncompleteException : Exception()
class PayoutDisabledException : Exception()
class PrizeAlreadyRequestedException : Exception()

interface NotificationRepository {
    val notifications: Flow<List<AppNotification>>
    val unreadCount: Flow<Int>
    suspend fun markRead(id: String): Result<Unit>
    suspend fun markAllRead(): Result<Unit>
}

interface ProfileRepository {
    suspend fun getProfile(): Result<UserProfile>
    suspend fun updateProfile(name: String, country: Region?, freeFireUid: String): Result<UserProfile>
}

interface PayoutRepository {
    /** Server-side feature flag। বন্ধ থাকলে UI-র বাটন লুকানো যথেষ্ট নয়; server-ও অস্বীকার করবে। */
    suspend fun isEnabled(): Boolean
    suspend fun getPrizes(): Result<List<PrizeAllocation>>
    suspend fun getMethods(): Result<List<PayoutMethod>>
    suspend fun addMethod(type: PayoutType, holderName: String, number: String): Result<PayoutMethod>
    suspend fun getRequests(): Result<List<PayoutRequest>>
    /** শুধু id পাঠানো হয়। পরিমাণ client থেকে যায় না; server prize থেকে নির্ধারণ করে। */
    suspend fun requestPayout(prizeId: String, methodId: String): Result<PayoutRequest>
}

interface SupportRepository {
    suspend fun submit(category: SupportCategory, message: String): Result<Unit>
}
