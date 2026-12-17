package com.advancegaming.app

import com.advancegaming.app.data.tournaments.SampleRepository
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.ProfileRepository
import com.advancegaming.app.domain.repository.TeamRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

private class TestTeams(var team: Team? = null) : TeamRepository {
    override suspend fun getMyTeam() = Result.success(team)
    override suspend fun createTeam(name: String) = Result.failure<Team>(UnsupportedOperationException())
    override suspend fun invite(identifier: String) = Result.failure<Team>(UnsupportedOperationException())
    override suspend fun removeMember(memberId: String) = Result.failure<Team>(UnsupportedOperationException())
    override suspend fun makeCaptain(memberId: String) = Result.failure<Team>(UnsupportedOperationException())
}

private class TestProfile(private val uid: String? = "987654321") : ProfileRepository {
    override suspend fun getProfile() = Result.success(UserProfile("ProPlayer", "player@example.com", true, Region.BD, uid))
    override suspend fun updateProfile(name: String, country: Region?, freeFireUid: String) = getProfile()
}

class FrontendEnhancementsTest {

    private fun createRepo() = SampleRepository(TestTeams(), TestProfile())

    @Test
    fun getParticipantsReturnsList() = runTest {
        val repo = createRepo()
        val participants = repo.getParticipants("t1").getOrThrow()
        assertTrue(participants.isNotEmpty())
        assertFalse(participants.any { it.isMe }) // Not registered yet
    }

    @Test
    fun registeredTournamentIncludesMeInParticipants() = runTest {
        val repo = createRepo()
        assertTrue(repo.register("t1").isSuccess)
        val participants = repo.getParticipants("t1").getOrThrow()
        val me = participants.firstOrNull { it.isMe }
        assertNotNull(me)
        assertEquals("ProPlayer", me?.name)
        assertEquals("987654321", me?.inGameUid)
    }

    @Test
    fun disputeFlowSubmitsAndRetrieves() = runTest {
        val repo = createRepo()
        val matchId = "t6-m1"

        // Initially no dispute
        assertNull(repo.getDispute(matchId).getOrThrow())

        // Submission with short description fails
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking {
                repo.submitDispute(matchId, DisputeReason.ScoreMismatch, "too short", null)
            }
        }

        // Valid submission succeeds
        val dispute = repo.submitDispute(
            matchId = matchId,
            reason = DisputeReason.ScoreMismatch,
            description = "Kill score was counted as 2 instead of 5",
            proofUrl = "https://example.com/screenshot.png",
        ).getOrThrow()

        assertEquals(matchId, dispute.matchId)
        assertEquals(DisputeReason.ScoreMismatch, dispute.reason)
        assertEquals(DisputeStatus.UnderReview, dispute.status)
        assertEquals("https://example.com/screenshot.png", dispute.proofUrl)

        // Retrieved dispute matches
        val retrieved = repo.getDispute(matchId).getOrThrow()
        assertNotNull(retrieved)
        assertEquals(dispute.id, retrieved?.id)
    }

    @Test
    fun repositoryResetClearsRegistrationsAndDisputes() = runTest {
        val repo = createRepo()

        // Register and submit dispute
        assertTrue(repo.register("t1").isSuccess)
        assertTrue(repo.isRegistered("t1"))
        repo.submitDispute("t6-m1", DisputeReason.UnfairPlay, "Player was using speed hack", null)
        assertNotNull(repo.getDispute("t6-m1").getOrThrow())

        // Reset
        repo.reset()

        // t1 is no longer registered
        assertFalse(repo.isRegistered("t1"))
        // Clean default: no fake pre-registrations
        assertFalse(repo.isRegistered("t5"))
        assertFalse(repo.isRegistered("t6"))
        // Dispute is cleared
        assertNull(repo.getDispute("t6-m1").getOrThrow())
    }
}
