package com.advancegaming.app.data.firestore

import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreTeamRepository @Inject constructor(
    private val auth: AuthRepository,
    private val profiles: ProfileRepository,
) : TeamRepository {

    private val firestore get() = FirebaseFirestore.getInstance()

    override suspend fun getMyTeam(): Result<Team?> = runCatching {
        val user = auth.authState.first() ?: return@runCatching null
        val userDoc = firestore.collection("users").document(user.uid).get().await()
        val teamId = userDoc.getString("teamId") ?: return@runCatching null

        val teamDoc = firestore.collection("teams").document(teamId).get().await()
        if (!teamDoc.exists()) return@runCatching null

        mapDocToTeam(teamDoc, user.uid)
    }

    override suspend fun createTeam(name: String): Result<Team> = runCatching {
        val user = auth.authState.first() ?: throw IllegalStateException("লগইন করা নেই")
        val profile = profiles.getProfile().getOrNull()
        val myName = profile?.name?.ifBlank { user.displayName ?: "Leader" } ?: "Leader"

        val teamId = "team-${user.uid}"
        val initialMembers = listOf(
            hashMapOf(
                "id" to user.uid,
                "name" to myName,
                "role" to TeamRole.Captain.name,
                "status" to MemberStatus.Active.name,
                "inGameUid" to (profile?.freeFireUid ?: "")
            )
        )

        val teamData = hashMapOf(
            "id" to teamId,
            "name" to name.trim(),
            "captainUid" to user.uid,
            "createdAt" to System.currentTimeMillis(),
            "members" to initialMembers
        )

        firestore.collection("teams").document(teamId).set(teamData).await()
        firestore.collection("users").document(user.uid).set(mapOf("teamId" to teamId), SetOptions.merge()).await()

        getMyTeam().getOrThrow() ?: throw IllegalStateException("টিম তৈরি ব্যর্থ হয়েছে")
    }

    override suspend fun invite(identifier: String): Result<Team> = runCatching {
        val user = auth.authState.first() ?: throw IllegalStateException("লগইন করা নেই")
        val currentTeam = getMyTeam().getOrThrow() ?: throw NoSuchElementException("কোনো টিম পাওয়া যায়নি")

        if (!currentTeam.isCaptainMe) throw NotCaptainException()
        if (currentTeam.members.size >= RosterRules.MAX_MEMBERS) throw RosterFullException()

        val newMember = hashMapOf(
            "id" to "m-${System.currentTimeMillis()}",
            "name" to identifier.trim(),
            "role" to TeamRole.Member.name,
            "status" to MemberStatus.Active.name,
            "inGameUid" to ""
        )

        val teamDoc = firestore.collection("teams").document(currentTeam.id).get().await()
        val membersList = mutableListOf<Any>()
        (teamDoc.get("members") as? List<*>)?.let { list ->
            membersList.addAll(list.filterNotNull())
        }
        membersList.add(newMember)

        firestore.collection("teams").document(currentTeam.id)
            .update("members", membersList).await()

        getMyTeam().getOrThrow() ?: currentTeam
    }

    override suspend fun removeMember(memberId: String): Result<Team> = runCatching {
        val user = auth.authState.first() ?: throw IllegalStateException("লগইন করা নেই")
        val currentTeam = getMyTeam().getOrThrow() ?: throw NoSuchElementException("কোনো টিম পাওয়া যায়নি")

        if (!currentTeam.isCaptainMe) throw NotCaptainException()

        val teamDoc = firestore.collection("teams").document(currentTeam.id).get().await()
        val membersList = (teamDoc.get("members") as? List<*>) ?: emptyList<Any>()

        val updatedList = membersList.filter { item ->
            val map = item as? Map<*, *> ?: return@filter true
            map["id"] != memberId
        }

        firestore.collection("teams").document(currentTeam.id)
            .update("members", updatedList).await()

        getMyTeam().getOrThrow() ?: currentTeam
    }

    override suspend fun makeCaptain(memberId: String): Result<Team> = runCatching {
        val user = auth.authState.first() ?: throw IllegalStateException("লগইন করা নেই")
        val currentTeam = getMyTeam().getOrThrow() ?: throw NoSuchElementException("কোনো টিম পাওয়া যায়নি")

        if (!currentTeam.isCaptainMe) throw NotCaptainException()

        val teamDoc = firestore.collection("teams").document(currentTeam.id).get().await()
        val membersList = (teamDoc.get("members") as? List<*>) ?: emptyList<Any>()

        val updatedList = membersList.map { item ->
            val map = (item as? Map<*, *>)?.toMutableMap() ?: return@map item
            val mId = map["id"]
            if (mId == memberId) {
                map["role"] = TeamRole.Captain.name
            } else if (map["role"] == TeamRole.Captain.name) {
                map["role"] = TeamRole.Member.name
            }
            map
        }

        firestore.collection("teams").document(currentTeam.id)
            .update("members", updatedList).await()

        getMyTeam().getOrThrow() ?: currentTeam
    }

    private fun mapDocToTeam(doc: com.google.firebase.firestore.DocumentSnapshot, myUid: String): Team {
        val id = doc.id
        val name = doc.getString("name") ?: "Team"
        val membersRaw = (doc.get("members") as? List<*>) ?: emptyList<Any>()

        val members = membersRaw.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val mId = map["id"] as? String ?: return@mapNotNull null
            val mName = map["name"] as? String ?: "Member"
            val mRoleStr = map["role"] as? String ?: TeamRole.Member.name
            val mStatusStr = map["status"] as? String ?: MemberStatus.Active.name

            val role = runCatching { TeamRole.valueOf(mRoleStr) }.getOrDefault(TeamRole.Member)
            val status = runCatching { MemberStatus.valueOf(mStatusStr) }.getOrDefault(MemberStatus.Active)

            TeamMember(
                id = mId,
                name = mName,
                role = role,
                status = status,
                isMe = (mId == myUid)
            )
        }

        return Team(
            id = id,
            name = name,
            members = members,
            isSample = false
        )
    }
}
