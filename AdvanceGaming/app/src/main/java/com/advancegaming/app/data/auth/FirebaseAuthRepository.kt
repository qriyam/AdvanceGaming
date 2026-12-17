package com.advancegaming.app.data.auth

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : AuthRepository {

    private val bgScope = CoroutineScope(Dispatchers.IO)

    // google-services.json না থাকলে FirebaseApp তৈরি হয় না; তখন getInstance() ছুঁড়লে অ্যাপ খোলার সাথে সাথেই crash করত।
    // null মানে Firebase সেট করা নেই: অ্যাপ logged-out অবস্থায় খোলে, auth কাজ error ফেরত দেয়।
    private val auth: FirebaseAuth? by lazy {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseAuth.getInstance()
        }.getOrNull()
    }

    private fun requireAuth(): FirebaseAuth = auth ?: throw FirebaseNotConfiguredException()

    override val authState: Flow<AuthUser?> = run {
        val a = auth
        if (a == null) flowOf(null) else callbackFlow<AuthUser?> {
            val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toAuthUser()) }
            a.addAuthStateListener(listener)
            awaitClose { a.removeAuthStateListener(listener) }
        }
    }

    override suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        val user = requireAuth().signInWithEmailAndPassword(email, password).await().user
        user?.let {
            bgScope.launch { syncUserToFirestore(it) }
        }
        Unit
    }

    override suspend fun signUp(fullName: String, email: String, password: String, joiningCode: String): Result<Unit> = runCatching {
        val user = requireAuth().createUserWithEmailAndPassword(email, password).await().user
            ?: error("Account creation failed")
        val cleanCode = joiningCode.trim().uppercase().ifBlank { "ADVANCE" }
        // ব্যাকগ্রাউন্ডে প্রোফাইল আপডেট, ফায়ারস্টোর সিঙ্ক এবং ভেরিফিকেশন ইমেইল পাঠানো হয়
        // যাতে সাইন আপ ইনস্ট্যান্ট সম্পন্ন হয়
        bgScope.launch {
            runCatching {
                user.updateProfile(userProfileChangeRequest { displayName = fullName }).await()
            }.onFailure { Log.e("FirebaseAuthRepo", "Failed to update profile name", it) }
            runCatching {
                syncUserToFirestore(user, fullName, cleanCode)
            }.onFailure { Log.e("FirebaseAuthRepo", "Failed to sync user to Firestore", it) }
            runCatching {
                user.sendEmailVerification().await()
            }.onFailure { Log.e("FirebaseAuthRepo", "Failed to send email verification", it) }
        }
        Unit
    }

    override suspend fun signInWithGoogle(idToken: String): Result<Unit> = runCatching {
        val user = requireAuth().signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user
        user?.let {
            bgScope.launch { syncUserToFirestore(it) }
        }
        Unit
    }

    private suspend fun syncUserToFirestore(user: FirebaseUser, fallbackName: String? = null, joiningCode: String? = null) {
        runCatching {
            val db = FirebaseFirestore.getInstance()
            val userRef = db.collection("users").document(user.uid)
            val doc = userRef.get().await()
            val code = (joiningCode ?: doc.getString("referredByCode") ?: "ADVANCE").trim().uppercase()
            if (!doc.exists()) {
                val data = hashMapOf(
                    "uid" to user.uid,
                    "name" to (user.displayName ?: fallbackName ?: user.email?.substringBefore("@") ?: "User"),
                    "email" to (user.email ?: ""),
                    "phone" to (user.phoneNumber ?: ""),
                    "balance" to 0.0,
                    "totalMatches" to 0,
                    "wins" to 0,
                    "isBanned" to false,
                    "isModerator" to false,
                    "isCreator" to false,
                    "creatorCode" to "",
                    "referredByCode" to code,
                    "referralCount" to 0,
                    "createdAt" to System.currentTimeMillis(),
                    "profileImageUrl" to (user.photoUrl?.toString() ?: "")
                )
                userRef.set(data).await()

                // ইউটিউবার / ক্রিয়েটর রেফারেল ট্র্যাকিং
                if (code.isNotEmpty()) {
                    runCatching {
                        val referral = hashMapOf(
                            "creatorCode" to code,
                            "referredUserId" to user.uid,
                            "referredUserName" to (user.displayName ?: fallbackName ?: "User"),
                            "referredUserEmail" to (user.email ?: ""),
                            "createdAt" to System.currentTimeMillis()
                        )
                        db.collection("creatorReferrals").add(referral).await()

                        // ক্রিয়েটরের referralCount এক বাড়ানো
                        val creatorUsers = db.collection("users").whereEqualTo("creatorCode", code).get().await()
                        for (cDoc in creatorUsers.documents) {
                            db.collection("users").document(cDoc.id).update(
                                "referralCount", FieldValue.increment(1)
                            ).await()
                        }
                    }.onFailure { Log.e("FirebaseAuthRepo", "Referral tracking failed", it) }
                }
            } else {
                // Keep name and email up to date
                val updates = hashMapOf<String, Any>()
                user.email?.let { updates["email"] = it }
                val name = user.displayName ?: fallbackName
                name?.let { updates["name"] = it }
                if (updates.isNotEmpty()) {
                    userRef.set(updates, SetOptions.merge()).await()
                }
            }
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        requireAuth().sendPasswordResetEmail(email).await()
        Unit
    }

    override suspend fun sendEmailVerification(): Result<Unit> = runCatching {
        val user = requireAuth().currentUser ?: error("Not logged in")
        user.sendEmailVerification().await()
        Unit
    }

    override suspend fun refreshEmailVerified(): Result<Boolean> = runCatching {
        val user = requireAuth().currentUser ?: error("Not logged in")
        user.reload().await()
        val verified = user.isEmailVerified
        if (verified) {
            runCatching {
                FirebaseFirestore.getInstance().collection("users").document(user.uid)
                    .update("emailVerified", true).await()
            }
        }
        verified
    }

    override suspend fun deleteAccount(): Result<Unit> = runCatching {
        val user = requireAuth().currentUser ?: error("Not logged in")
        user.delete().await()
        Unit
    }

    override suspend fun signOut() { auth?.signOut() }

    private fun FirebaseUser.toAuthUser() = AuthUser(uid, email, displayName, isEmailVerified)
}
