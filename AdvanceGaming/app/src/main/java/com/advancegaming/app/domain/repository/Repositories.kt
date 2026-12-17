package com.advancegaming.app.domain.repository

import com.advancegaming.app.domain.model.*

class AlreadyRegisteredException : Exception()
class RegistrationClosedException : Exception()
class InsufficientBalanceException(val requiredAmount: Double) : Exception()

interface TournamentRepository {
    suspend fun getTournaments(): Result<List<Tournament>>
    suspend fun getTournament(id: String): Result<Tournament>
    suspend fun isRegistered(tournamentId: String): Boolean
    /** আসল implementation-এ সব যাচাই ও slot reservation server-side transaction-এ হবে। */
    suspend fun register(tournamentId: String, teamId: String? = null): Result<Unit>
    suspend fun getParticipants(tournamentId: String): Result<List<TournamentParticipant>>
}

interface HomeRepository {
    suspend fun getAnnouncements(): Result<List<Announcement>>
    suspend fun getRecentWinners(): Result<List<Winner>>
    suspend fun getMyUpcomingMatches(): Result<List<UpcomingMatch>>
    suspend fun getBanners(): Result<List<HomeBanner>>
    suspend fun getCreatorSquads(): Result<List<CreatorSquad>>
}
