package com.advancegaming.app.data.auth

import kotlinx.coroutines.flow.Flow

/** google-services.json না থাকলে Firebase চালু হয় না; তখন crash না করে এই error দেওয়া হয়। */
class FirebaseNotConfiguredException : IllegalStateException("Firebase is not configured (google-services.json missing)")

data class AuthUser(val uid: String, val email: String?, val displayName: String?, val isEmailVerified: Boolean)

interface AuthRepository {
    /** null = logged out */
    val authState: Flow<AuthUser?>
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signUp(fullName: String, email: String, password: String, joiningCode: String = "ADVANCE"): Result<Unit>
    suspend fun signInWithGoogle(idToken: String): Result<Unit>
    suspend fun sendPasswordReset(email: String): Result<Unit>
    suspend fun sendEmailVerification(): Result<Unit>
    /** সার্ভার থেকে নতুন অবস্থা এনে ইমেইল verified কি না জানায়। */
    suspend fun refreshEmailVerified(): Result<Boolean>
    /** শুধু Firebase identity মোছে। সার্ভারের ব্যক্তিগত তথ্য মোছা Phase 2-এ আসবে। */
    suspend fun deleteAccount(): Result<Unit>
    suspend fun signOut()
}
