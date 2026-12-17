package com.advancegaming.app.domain.model

import java.time.Instant

enum class MatchStatus { Scheduled, Live, Completed }

/** ⚠️ Room ID/password এই model-এ নেই। ওগুলো আলাদা API থেকে, শুধু publish হওয়ার পর পাওয়া যায়। */
data class MyMatch(
    val id: String,
    val tournamentId: String,
    val tournamentTitle: String,
    val stage: String,
    val matchNumber: Int,
    val startTime: Instant,
    val region: Region,
    val status: MatchStatus,
    val roomPublished: Boolean,
    val resultPublished: Boolean,
    val isSample: Boolean = false,
)

data class RoomCredentials(val roomId: String, val password: String)

enum class DisputeReason { ScoreMismatch, WrongKillCount, UnfairPlay, Other }
enum class DisputeStatus { Submitted, UnderReview, Resolved, Rejected }

data class ResultDispute(
    val id: String,
    val matchId: String,
    val reason: DisputeReason,
    val description: String,
    val proofUrl: String? = null,
    val status: DisputeStatus = DisputeStatus.UnderReview,
    val submittedAt: Instant = Instant.now(),
    val isSample: Boolean = false,
)

data class LeaderboardTournament(val id: String, val title: String, val format: TournamentFormat, val isLive: Boolean)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val placement: Int,
    val kills: Int,
    val totalPoints: Int,
    val isMine: Boolean = false,
    val isSample: Boolean = false,
)

enum class TeamRole { Captain, Member }
enum class MemberStatus { Active, Invited }

object RosterRules {
    const val MAX_MEMBERS = 5          // ৪ জন খেলোয়াড় + ১ জন বদলি
    const val NAME_MIN = 3
    const val NAME_MAX = 20
}

data class TeamMember(val id: String, val name: String, val role: TeamRole, val status: MemberStatus, val isMe: Boolean)
data class TeamHistoryItem(val tournamentTitle: String, val placement: Int?)

data class Team(
    val id: String,
    val name: String,
    val members: List<TeamMember>,
    val history: List<TeamHistoryItem> = emptyList(),
    val isSample: Boolean = false,
) {
    val activeCount: Int get() = members.count { it.status == MemberStatus.Active }
    val isCaptainMe: Boolean get() = members.any { it.isMe && it.role == TeamRole.Captain }
    /** UI-র জন্য। আসল eligibility যাচাই server-side (Phase 3)। */
    fun isEligibleFor(format: TournamentFormat): Boolean = activeCount >= format.teamSize
}
