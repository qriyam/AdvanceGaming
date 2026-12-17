package com.advancegaming.app.domain.repository

import com.advancegaming.app.domain.model.*

class RoomLockedException : Exception()
class TeamNotEligibleException : Exception()
class NotCaptainException : Exception()
class RosterFullException : Exception()

interface MatchRepository {
    suspend fun getMyMatches(): Result<List<MyMatch>>
    suspend fun getMatch(id: String): Result<MyMatch>
    /** শুধু publish হওয়া ম্যাচে, নিশ্চিত অংশগ্রহণকারীর জন্য। না হলে RoomLockedException। */
    suspend fun getRoomCredentials(matchId: String): Result<RoomCredentials>
    suspend fun getDispute(matchId: String): Result<ResultDispute?>
    suspend fun submitDispute(
        matchId: String,
        reason: DisputeReason,
        description: String,
        proofUrl: String? = null,
    ): Result<ResultDispute>
}

interface LeaderboardRepository {
    suspend fun getTournaments(): Result<List<LeaderboardTournament>>
    suspend fun getEntries(tournamentId: String): Result<List<LeaderboardEntry>>
}

interface TeamRepository {
    suspend fun getMyTeam(): Result<Team?>
    suspend fun createTeam(name: String): Result<Team>
    suspend fun invite(identifier: String): Result<Team>
    suspend fun removeMember(memberId: String): Result<Team>
    suspend fun makeCaptain(memberId: String): Result<Team>
}
