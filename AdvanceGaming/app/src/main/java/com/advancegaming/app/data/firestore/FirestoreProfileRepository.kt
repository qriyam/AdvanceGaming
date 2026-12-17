package com.advancegaming.app.data.firestore

import android.content.Context
import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.data.prefs.UserPrefsRepository
import com.advancegaming.app.domain.model.ProfileRules
import com.advancegaming.app.domain.model.Region
import com.advancegaming.app.domain.model.UserProfile
import com.advancegaming.app.domain.repository.ProfileRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreProfileRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val auth: AuthRepository,
    private val prefs: UserPrefsRepository,
) : ProfileRepository {

    private val firestore get() = FirebaseFirestore.getInstance()
    private val localPrefs = context.getSharedPreferences("user_profile_cache", Context.MODE_PRIVATE)

    override suspend fun getProfile(): Result<UserProfile> = runCatching {
        val user = auth.authState.first() ?: throw IllegalStateException("Not logged in")
        val pending = prefs.pendingCountry.first()?.let { c -> Region.entries.firstOrNull { it.name == c } }
        val cachedUid = localPrefs.getString("cached_ff_uid_${user.uid}", null)

        val doc = runCatching { firestore.collection("users").document(user.uid).get().await() }.getOrNull()

        // Firebase সার্ভার থেকে লেটেস্ট ইমেইল ভেরিফিকেশন স্ট্যাটাস রিফ্রেশ
        val firebaseUser = runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser }.getOrNull()
        runCatching { firebaseUser?.reload()?.await() }
        val isVerified = firebaseUser?.isEmailVerified == true || user.isEmailVerified || doc?.getBoolean("emailVerified") == true

        if (isVerified && doc?.getBoolean("emailVerified") != true) {
            runCatching {
                firestore.collection("users").document(user.uid).update("emailVerified", true).await()
            }
        }

        if (doc != null && doc.exists()) {
            val name = doc.getString("name") ?: user.displayName.orEmpty()
            val freeFireUid = doc.getString("freeFireUid") ?: cachedUid
            val countryStr = doc.getString("country")
            val country = countryStr?.let { c -> Region.entries.firstOrNull { it.name == c } } ?: pending
            if (!freeFireUid.isNullOrBlank()) {
                localPrefs.edit().putString("cached_ff_uid_${user.uid}", freeFireUid).apply()
            }
            val isCreator = doc.getBoolean("isCreator") ?: false
            val creatorCode = doc.getString("creatorCode")
            val balance = (doc.get("balance") as? Number)?.toDouble() ?: 0.0
            val isBanned = doc.getBoolean("isBanned") ?: false
            UserProfile(
                name = name,
                email = user.email.orEmpty(),
                emailVerified = isVerified,
                country = country,
                freeFireUid = freeFireUid,
                isCreator = isCreator,
                creatorCode = creatorCode,
                balance = balance,
                isBanned = isBanned,
            )
        } else {
            UserProfile(
                name = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                emailVerified = isVerified,
                country = pending,
                freeFireUid = cachedUid,
            )
        }
    }

    override suspend fun updateProfile(name: String, country: Region?, freeFireUid: String): Result<UserProfile> = runCatching {
        require(ProfileRules.validName(name) && ProfileRules.validUid(freeFireUid))
        val user = auth.authState.first() ?: throw IllegalStateException("Not logged in")

        val cleanUid = freeFireUid.trim()
        localPrefs.edit().putString("cached_ff_uid_${user.uid}", cleanUid).apply()

        val data = hashMapOf<String, Any>(
            "name" to name.trim(),
            "freeFireUid" to cleanUid,
            "updatedAt" to System.currentTimeMillis()
        )
        if (country != null) {
            data["country"] = country.name
        }

        firestore.collection("users").document(user.uid)
            .set(data, SetOptions.merge())
            .await()

        getProfile().getOrThrow()
    }
}
