package com.advancegaming.app.data.sample

import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.*
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ⚠️ নমুনা (শুধু memory-তে, app বন্ধ করলে মুছে যায়)।
 * নমুনা সুবিধা: invite করা খেলোয়াড় সঙ্গে সঙ্গে Active হয়, যাতে roster flow পরীক্ষা করা যায়।
 * আসল সিস্টেমে invite-এ Invited অবস্থা থাকবে এবং ওই খেলোয়াড় accept করলে Active হবে।
 */
@Singleton
class SampleTeamRepository @Inject constructor(private val auth: AuthRepository) : TeamRepository {
    private val lock = Any()
    private var team: Team? = null

    fun reset() {
        synchronized(lock) { team = null }
    }

    override suspend fun getMyTeam(): Result<Team?> {
        delay(200)
        return Result.success(synchronized(lock) { team })
    }

    override suspend fun createTeam(name: String): Result<Team> = runCatching {
        delay(300)
        val me = auth.authState.first()?.displayName?.takeIf { it.isNotBlank() } ?: "Me"
        val created = Team(
            id = "team-1", name = name.trim(),
            members = listOf(TeamMember("me", me, TeamRole.Captain, MemberStatus.Active, isMe = true)),
            isSample = true,
        )
        synchronized(lock) { team = created }
        created
    }

    override suspend fun invite(identifier: String): Result<Team> = mutate { t ->
        if (t.members.size >= RosterRules.MAX_MEMBERS) throw RosterFullException()
        val m = TeamMember("m${System.nanoTime()}", identifier.trim(), TeamRole.Member, MemberStatus.Active, isMe = false)
        t.copy(members = t.members + m)
    }

    override suspend fun removeMember(memberId: String): Result<Team> = mutate { t ->
        t.copy(members = t.members.filterNot { it.id == memberId && !it.isMe })
    }

    override suspend fun makeCaptain(memberId: String): Result<Team> = mutate { t ->
        t.copy(members = t.members.map {
            when {
                it.id == memberId -> it.copy(role = TeamRole.Captain)
                it.role == TeamRole.Captain -> it.copy(role = TeamRole.Member)
                else -> it
            }
        })
    }

    /** শুধু captain roster বদলাতে পারে (আসল সিস্টেমে এটি server/RLS-এ নিশ্চিত হবে)। */
    private suspend fun mutate(change: (Team) -> Team): Result<Team> = runCatching {
        delay(300)
        synchronized(lock) {
            val t = team ?: throw NoSuchElementException()
            if (!t.isCaptainMe) throw NotCaptainException()
            change(t).also { team = it }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SampleTeamModule {
    @Binds abstract fun team(impl: com.advancegaming.app.data.firestore.FirestoreTeamRepository): TeamRepository
}
