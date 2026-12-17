package com.advancegaming.app.domain.model

import java.time.Instant

enum class Region { BD, MY }
enum class TournamentFormat(val teamSize: Int) { Solo(1), Duo(2), Squad(4) }
enum class TournamentStatus { Published, RegistrationOpen, Full, RegistrationClosed, Live, Completed, Cancelled }
enum class EntryType { Free, Paid }

data class PrizeTier(val place: String, val reward: String)

data class Tournament(
    val id: String,
    val title: String,
    val region: Region,
    val format: TournamentFormat,
    val status: TournamentStatus,
    val startTime: Instant,
    val registrationDeadline: Instant,
    val maxParticipants: Int,
    val registeredParticipants: Int,
    val entryType: EntryType = EntryType.Free,
    val entryFeeLabel: String? = null,
    val organizer: String = "",
    val description: String = "",
    val prizeSummary: String = "",
    val prizeTiers: List<PrizeTier> = emptyList(),
    val matchFormat: String = "",
    val rules: List<String> = emptyList(),
    val scoring: List<String> = emptyList(),
    val cancellationPolicy: String = "",
    val disputePolicy: String = "",
    val isFeatured: Boolean = false,
    val isSample: Boolean = false,
    val bannerUrl: String? = null,   // Phase 3: Supabase Storage URL
    val roomId: String = "",
    val roomPassword: String = "",
) {
    /** শুধু UI দেখানোর জন্য। আসল slot গণনা সবসময় server-এ (Phase 3)। */
    val slotsLeft: Int get() = (maxParticipants - registeredParticipants).coerceAtLeast(0)
}

data class Announcement(val id: String, val title: String, val body: String, val postedAt: Instant, val isSample: Boolean = false)
data class Winner(val id: String, val playerName: String, val tournamentTitle: String, val format: TournamentFormat, val isSample: Boolean = false)
data class UpcomingMatch(
    val id: String,
    val tournamentId: String,
    val tournamentTitle: String,
    val matchNumber: Int,
    val startTime: Instant,
    val region: Region,
    val roomPublished: Boolean,
)

data class TournamentParticipant(
    val id: String,
    val name: String,
    val inGameUid: String? = null,
    val teamName: String? = null,
    val registeredAt: Instant = Instant.now(),
    val isMe: Boolean = false,
)

data class HomeBanner(
    val id: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String? = null,
    val badge: String = "ইভেন্ট",
    val targetRoute: String? = null,
    val isSample: Boolean = false,
)

data class CreatorSquad(
    val id: String,
    val name: String,
    val ytChannel: String,
    val clanName: String,
    val bannerUrl: String? = null,
    val logoUrl: String? = null,
    val memberCount: Int = 0,
    val totalWins: Int = 0,
    val verified: Boolean = true,
    val description: String = "",
)
