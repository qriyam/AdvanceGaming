package com.advancegaming.app.data.firestore

import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.domain.model.SupportCategory
import com.advancegaming.app.domain.repository.SupportRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreSupportRepository @Inject constructor(
    private val auth: AuthRepository,
    private val profiles: FirestoreProfileRepository,
) : SupportRepository {

    private val firestore get() = FirebaseFirestore.getInstance()

    override suspend fun submit(category: SupportCategory, message: String): Result<Unit> = runCatching {
        val user = auth.authState.first()
        val profile = profiles.getProfile().getOrNull()
        val userName = profile?.name?.ifBlank { user?.displayName ?: "User" } ?: (user?.displayName ?: "User")
        val userEmail = user?.email ?: FirebaseAuth.getInstance().currentUser?.email ?: ""
        val currentUid = user?.uid ?: FirebaseAuth.getInstance().currentUser?.uid ?: "guest"

        val ticket = hashMapOf(
            "userId" to currentUid,
            "userName" to userName,
            "userEmail" to userEmail,
            "freeFireUid" to (profile?.freeFireUid ?: ""),
            "category" to category.name,
            "message" to message.trim(),
            "status" to "open",
            "createdAt" to System.currentTimeMillis(),
            "adminReply" to "",
            "repliedAt" to 0L
        )

        firestore.collection("supportTickets").add(ticket).await()

        // অ্যাডমিন প্যানেলে পুশ ও ইন-অ্যাপ নোটিফিকেশন পাঠানোর রেকর্ড
        val adminNotif = hashMapOf(
            "title" to "নতুন সাপোর্ট মেসেজ: $userName",
            "body" to "${category.name}: ${message.trim().take(120)}",
            "topic" to "admin",
            "createdAt" to System.currentTimeMillis(),
            "sentBy" to userEmail,
            "status" to "pending"
        )
        runCatching { firestore.collection("notifications").add(adminNotif).await() }
        Unit
    }
}
