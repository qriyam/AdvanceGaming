package com.advancegaming.app

import com.advancegaming.app.data.tournaments.SampleRepository
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

private class FakeTeams(var team: Team? = null) : TeamRepository {
    override suspend fun getMyTeam() = Result.success(team)
    override suspend fun createTeam(name: String) = Result.failure<Team>(UnsupportedOperationException())
    override suspend fun invite(identifier: String) = Result.failure<Team>(UnsupportedOperationException())
    override suspend fun removeMember(memberId: String) = Result.failure<Team>(UnsupportedOperationException())
    override suspend fun makeCaptain(memberId: String) = Result.failure<Team>(UnsupportedOperationException())
}

private class FakeProfile(private val uid: String? = "123456789") : ProfileRepository {
    override suspend fun getProfile() = Result.success(UserProfile("Tester", "t@example.com", true, Region.BD, uid))
    override suspend fun updateProfile(name: String, country: Region?, freeFireUid: String) = getProfile()
}

private fun team(active: Int) = Team(
    id = "tm", name = "T",
    members = (1..active).map { TeamMember("$it", "P$it", if (it == 1) TeamRole.Captain else TeamRole.Member, MemberStatus.Active, it == 1) },
)

private fun repo(team: Team? = null, uid: String? = "123456789") = SampleRepository(FakeTeams(team), FakeProfile(uid))

class Step2Test {
    @Test fun teamEligibilityFollowsFormatSize() {
        assertFalse(team(1).isEligibleFor(TournamentFormat.Duo))
        assertTrue(team(2).isEligibleFor(TournamentFormat.Duo))
        assertFalse(team(3).isEligibleFor(TournamentFormat.Squad))
        assertTrue(team(4).isEligibleFor(TournamentFormat.Squad))
    }

    @Test fun invitedMembersDoNotCountForEligibility() {
        val t = Team("x", "T", listOf(
            TeamMember("1", "A", TeamRole.Captain, MemberStatus.Active, true),
            TeamMember("2", "B", TeamRole.Member, MemberStatus.Invited, false),
        ))
        assertFalse(t.isEligibleFor(TournamentFormat.Duo))
    }

    @Test fun squadRegistrationNeedsEligibleTeam() = runTest {
        assertTrue(repo(team(2)).register("t4", "tm").exceptionOrNull() is TeamNotEligibleException)
        assertTrue(repo(team(4)).register("t4", "tm").isSuccess)
    }

    @Test fun registrationNeedsFreeFireUid() = runTest {
        assertTrue(repo(uid = null).register("t1").exceptionOrNull() is ProfileIncompleteException)
    }

    @Test fun registeringTwiceFailsAndIncrementsSlotsOnce() = runTest {
        val r = repo()
        assertEquals(0, r.getTournament("t1").getOrThrow().registeredParticipants)
        assertTrue(r.register("t1").isSuccess)
        assertTrue(r.register("t1").exceptionOrNull() is AlreadyRegisteredException)
        assertEquals(1, r.getTournament("t1").getOrThrow().registeredParticipants)
    }

    @Test fun paidTournamentCannotBeRegistered() = runTest {
        assertTrue(repo(team(4)).register("t8").exceptionOrNull() is RegistrationClosedException)
    }

    @Test fun lockedRoomIsNeverReturned() = runTest {
        val r = repo()
        r.register("t1")
        assertTrue(r.getRoomCredentials("t1-m1").exceptionOrNull() is RoomLockedException)
        r.setTournamentStatus("t5", TournamentStatus.Live)
        r.registerDirect("t5")
        assertTrue(r.getRoomCredentials("t5-m1").isSuccess)   // Live ম্যাচ: room published
    }

    @Test fun registeredTournamentCreatesMatches() = runTest {
        val r = repo()
        val before = r.getMyMatches().getOrThrow().size
        r.register("t1")
        assertEquals(before + 3, r.getMyMatches().getOrThrow().size)
    }
}
