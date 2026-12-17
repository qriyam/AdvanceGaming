package com.advancegaming.app.data.sample

import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.LeaderboardRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Leaderboard Repository:
 * নতুন অ্যাপের ক্ষেত্রে ডিফল্ট কোনো ফেক প্লেয়ার বা স্কোর দেখাবে না।
 * টুর্নামেন্ট সমাপ্ত হলে বা অ্যাডমিন রেজাল্ট পাবলিশ করলে এখানে র‍্যাংকিং প্রদর্শিত হবে।
 */
@Singleton
class SampleLeaderboardRepository @Inject constructor() : LeaderboardRepository {
    private val tournaments = mutableListOf<LeaderboardTournament>()
    private val entriesMap = mutableMapOf<String, List<LeaderboardEntry>>()

    override suspend fun getTournaments(): Result<List<LeaderboardTournament>> {
        delay(150)
        return Result.success(tournaments.toList())
    }

    override suspend fun getEntries(tournamentId: String): Result<List<LeaderboardEntry>> {
        delay(150)
        return Result.success(entriesMap[tournamentId] ?: emptyList())
    }

    fun publishResults(tournament: LeaderboardTournament, entries: List<LeaderboardEntry>) {
        if (tournaments.none { it.id == tournament.id }) {
            tournaments.add(tournament)
        }
        entriesMap[tournament.id] = entries
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SampleLeaderboardModule {
    @Binds abstract fun leaderboard(impl: com.advancegaming.app.data.firestore.FirestoreLeaderboardRepository): LeaderboardRepository
}
