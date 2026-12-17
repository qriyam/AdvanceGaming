package com.advancegaming.app.data.firestore

import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.LeaderboardRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreLeaderboardRepository @Inject constructor(
    private val auth: AuthRepository
) : LeaderboardRepository {

    private val firestore get() = FirebaseFirestore.getInstance()

    override suspend fun getTournaments(): Result<List<LeaderboardTournament>> = runCatching {
        val list = mutableListOf<LeaderboardTournament>()

        // সার্বিক লিডারবোর্ড সবসময় প্রথমে থাকবে
        list.add(
            LeaderboardTournament(
                id = "overall",
                title = "সার্বিক লিডারবোর্ড (Overall)",
                format = TournamentFormat.Solo,
                isLive = false
            )
        )

        // Firestore-এর ম্যাচগুলো আনুন
        val matchesSnapshot = firestore.collection("matches")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .get().await()

        for (doc in matchesSnapshot.documents) {
            val title = doc.getString("title") ?: continue
            val gameType = doc.getString("gameType") ?: "Solo"
            val status = doc.getString("status") ?: "upcoming"
            val format = when {
                gameType.contains("duo", ignoreCase = true) || title.contains("duo", ignoreCase = true) -> TournamentFormat.Duo
                gameType.contains("squad", ignoreCase = true) || title.contains("squad", ignoreCase = true) -> TournamentFormat.Squad
                else -> TournamentFormat.Solo
            }
            list.add(
                LeaderboardTournament(
                    id = doc.id,
                    title = title,
                    format = format,
                    isLive = status == "ongoing" || status == "live"
                )
            )
        }

        list
    }

    override suspend fun getEntries(tournamentId: String): Result<List<LeaderboardEntry>> = runCatching {
        val myUid = auth.authState.first()?.uid

        if (tournamentId == "overall") {
            // সকল রেজিস্টার্ড ব্যবহারকারীদের তাদের উইন ও ম্যাচের ভিত্তিতে সাজানো
            val snapshot = firestore.collection("users")
                .orderBy("wins", Query.Direction.DESCENDING)
                .limit(50)
                .get().await()

            snapshot.documents.mapIndexed { index, doc ->
                val uid = doc.id
                val name = doc.getString("name") ?: "Player"
                val wins = (doc.get("wins") as? Number)?.toInt() ?: 0
                val totalMatches = (doc.get("totalMatches") as? Number)?.toInt() ?: 0
                val totalPoints = (wins * 10) + (totalMatches * 2)

                LeaderboardEntry(
                    rank = index + 1,
                    name = name,
                    placement = wins,
                    kills = totalMatches,
                    totalPoints = totalPoints,
                    isMine = (uid == myUid),
                    isSample = false
                )
            }
        } else {
            // নির্দিষ্ট কোনো ম্যাচের লিডারবোর্ড বা পার্টিসিপেন্টস
            val matchDoc = firestore.collection("matches").document(tournamentId).get().await()
            val winnerName = matchDoc.getString("winnerName")?.takeIf { it.isNotBlank() }
            val winnerId = matchDoc.getString("winnerId")

            val participantsSnapshot = firestore.collection("matches").document(tournamentId)
                .collection("participants")
                .get().await()

            val entries = mutableListOf<LeaderboardEntry>()
            var currentRank = 1

            if (winnerName != null) {
                entries.add(
                    LeaderboardEntry(
                        rank = currentRank++,
                        name = winnerName,
                        placement = 1,
                        kills = 5,
                        totalPoints = 17,
                        isMine = (winnerId == myUid),
                        isSample = false
                    )
                )
            }

            participantsSnapshot.documents.forEach { doc ->
                val pId = doc.id
                if (pId != winnerId) {
                    val name = doc.getString("name") ?: "Player"
                    entries.add(
                        LeaderboardEntry(
                            rank = currentRank++,
                            name = name,
                            placement = currentRank,
                            kills = 0,
                            totalPoints = 1,
                            isMine = (pId == myUid),
                            isSample = false
                        )
                    )
                }
            }

            entries
        }
    }
}
