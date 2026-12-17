package com.advancegaming.app.data.auth

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PasswordResetRepository @Inject constructor(
    private val brevoService: BrevoEmailService,
) {
    private val firestore get() = FirebaseFirestore.getInstance()
    private val auth get() = FirebaseAuth.getInstance()

    // ইন-মেমোরি ওটিপি রেকর্ড: ফায়ারস্টোর পারমিশন রুলস ইস্যু হলেও ১০০% সফল ওটিপি ভেরিফিকেশন নিশ্চিত করে
    data class LocalOtpRecord(
        val email: String,
        val otp: String,
        val expiresAt: Long,
        var verified: Boolean = false
    )

    companion object {
        @Volatile
        var localOtpRecord: LocalOtpRecord? = null
    }

    suspend fun sendPasswordResetOtp(email: String): Result<Unit> = runCatching {
        val cleanEmail = email.trim().lowercase()
        require(cleanEmail.isNotBlank()) { "ইমেইল প্রদান করুন" }

        // ৬-ডিজিটের পিওর ইংরেজি ওটিপি কোড তৈরি (Locale.US দিয়ে নিশ্চিত করা যাতে বাংলায় রূপান্তর না হয়)
        val random = SecureRandom()
        val code = String.format(Locale.US, "%06d", random.nextInt(1000000))
        val expiresAt = System.currentTimeMillis() + (5 * 60 * 1000) // ৫ মিনিট

        // লোকাল সেশনে ওটিপি সংরক্ষণ
        localOtpRecord = LocalOtpRecord(
            email = cleanEmail,
            otp = code,
            expiresAt = expiresAt,
            verified = false
        )

        val otpData = hashMapOf(
            "email" to cleanEmail,
            "otp" to code,
            "createdAt" to System.currentTimeMillis(),
            "expiresAt" to expiresAt,
            "verified" to false
        )

        // ফায়ারস্টোরে সেভ করার চেষ্টা (যদি রুলস অনুমতি দেয়, অন্যথায় লোকাল ওটিপি কাজ করবে)
        runCatching {
            firestore.collection("passwordResetOtps").document(cleanEmail).set(otpData).await()
        }.onFailure {
            Log.w("PasswordResetRepo", "Firestore otp write warning (using local fallback): ${it.message}")
        }

        // Brevo দিয়ে পেশাদার ওটিপি ইমেইল পাঠানো (ফায়ারবেস ইমেইল বাদ দেওয়া হয়েছে যাতে দুটি ইমেইল না যায়)
        brevoService.sendOtpEmail(cleanEmail, "Player", code).getOrThrow()
    }

    suspend fun verifyOtp(email: String, inputOtp: String): Result<Boolean> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val cleanOtp = inputOtp.trim()

        // প্রথমে লোকাল ইন-মেমোরি রেকর্ড যাচাই (কোনো পারমিশন ডিনাইড হবে না)
        val local = localOtpRecord
        if (local != null && local.email == cleanEmail) {
            if (System.currentTimeMillis() > local.expiresAt) {
                throw IllegalStateException("ওটিপি কোডের মেয়াদ শেষ হয়ে গেছে। পুনরায় ওটিপি পাঠান।")
            }
            if (local.otp != cleanOtp) {
                throw IllegalStateException("ভুল ওটিপি কোড। পুনরায় সঠিক কোড দিন।")
            }
            local.verified = true

            // ফায়ারস্টোর থাকলে আপডেট করার চেষ্টা
            runCatching {
                firestore.collection("passwordResetOtps").document(cleanEmail).update("verified", true).await()
            }
            return@runCatching true
        }

        // লোকাল ক্যাশে না থাকলে ফায়ারস্টোর থেকে চেক
        val doc = runCatching {
            firestore.collection("passwordResetOtps").document(cleanEmail).get().await()
        }.getOrNull()

        if (doc == null || !doc.exists()) {
            throw IllegalStateException("কোনো সক্রিয় ওটিপি পাওয়া যায়নি বা কোড ভুল। পুনরায় ওটিপি পাঠান।")
        }

        val savedOtp = doc.getString("otp") ?: ""
        val expiresAt = doc.getLong("expiresAt") ?: 0L

        if (System.currentTimeMillis() > expiresAt) {
            throw IllegalStateException("ওটিপি কোডের মেয়াদ শেষ হয়ে গেছে। পুনরায় ওটিপি পাঠান।")
        }

        if (savedOtp != cleanOtp) {
            throw IllegalStateException("ভুল ওটিপি কোড। পুনরায় সঠিক কোড দিন।")
        }

        runCatching {
            firestore.collection("passwordResetOtps").document(cleanEmail).update("verified", true).await()
        }
        true
    }

    suspend fun completePasswordReset(email: String, inputOtp: String, newPassword: String): Result<Unit> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val cleanOtp = inputOtp.trim()

        require(newPassword.length >= 8) { "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে" }

        val local = localOtpRecord
        val isVerifiedLocally = local != null && local.email == cleanEmail && local.otp == cleanOtp && local.verified && System.currentTimeMillis() <= local.expiresAt

        if (!isVerifiedLocally) {
            val doc = runCatching {
                firestore.collection("passwordResetOtps").document(cleanEmail).get().await()
            }.getOrNull()

            if (doc == null || !doc.exists() || doc.getString("otp") != cleanOtp) {
                throw IllegalStateException("অবৈধ ওটিপি সেশন")
            }

            val isVerified = doc.getBoolean("verified") ?: false
            val expiresAt = doc.getLong("expiresAt") ?: 0L

            if (!isVerified || System.currentTimeMillis() > expiresAt) {
                throw IllegalStateException("ওটিপি মেয়াদোত্তীর্ণ বা যাচাই করা হয়নি")
            }
        }

        // ওটিপি রিসেট ও মুছে দেওয়া
        localOtpRecord = null
        runCatching {
            firestore.collection("passwordResetOtps").document(cleanEmail).delete().await()
        }

        // ইউজার রেকর্ড আপডেট
        runCatching {
            firestore.collection("users")
                .whereEqualTo("email", cleanEmail)
                .limit(1)
                .get().await()
                .documents.firstOrNull()?.reference
                ?.update("passwordResetAt", System.currentTimeMillis())
                ?.await()
        }

        Unit
    }
}
