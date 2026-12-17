package com.advancegaming.app.data.firestore

import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreTournamentRepository @Inject constructor(
    private val auth: AuthRepository,
    private val profiles: ProfileRepository,
    private val teams: TeamRepository,
) : TournamentRepository, HomeRepository, MatchRepository {

    private val firestore get() = FirebaseFirestore.getInstance()

    private val commonRules = listOf(
        "ফেয়ার প্লে বাধ্যতামূলক। কোনো প্রকার হ্যাক, স্ক্রিপ্ট, এমুলেটর বা টিমিং সম্পূর্ণ নিষিদ্ধ।",
        "রুম আইডি ও পাসওয়ার্ড প্রকাশের ৫-১০ মিনিটের মধ্যে কাস্টম রুমে জয়েন করতে হবে।",
        "রেজিস্ট্রেশনের সময় দেওয়া Free Fire UID দিয়েই কাস্টম রুমে অংশ নিতে হবে।",
        "ইন্টারনেট বা ডিভাইসের সমস্যার দায়ভার প্লেয়ারের নিজের।"
    )

    private val commonScoring = listOf(
        "প্লেসমেন্ট পয়েন্ট: ১ম = ১২, ২য় = ৯, ৩য় = ৮, ৪র্থ = ৭, ৫ম = ৬ ... ১২শ = ১",
        "প্রতি কিলের জন্য = ১ পয়েন্ট",
        "টাই হলে মোট কিল এবং সেরা প্লেসমেন্ট দিয়ে বিজয়ী নির্ধারণ করা হবে।"
    )

    // ==================== TOURNAMENTS ====================

    override suspend fun getTournaments(): Result<List<Tournament>> = runCatching {
        val snapshot = firestore.collection("matches")
            .get().await()

        if (snapshot.isEmpty) {
            // Firestore-এ এখনও ম্যাচ না থাকলে ডিফল্ট টুর্নামেন্ট দেওয়া হবে
            return@runCatching getFallbackTournaments()
        }

        val tournaments = snapshot.documents
            .sortedByDescending { (it.get("createdAt") as? Number)?.toLong() ?: 0L }
            .mapNotNull { doc -> mapDocToTournament(doc) }

        if (tournaments.isEmpty()) getFallbackTournaments() else tournaments
    }

    override suspend fun getTournament(id: String): Result<Tournament> = runCatching {
        val doc = firestore.collection("matches").document(id).get().await()
        if (doc.exists()) {
            mapDocToTournament(doc) ?: throw NoSuchElementException("টুর্নামেন্ট পাওয়া যায়নি")
        } else {
            getFallbackTournaments().firstOrNull { it.id == id }
                ?: throw NoSuchElementException("টুর্নামেন্ট পাওয়া যায়নি")
        }
    }

    override suspend fun isRegistered(tournamentId: String): Boolean {
        return try {
            val uid = auth.authState.first()?.uid ?: return false
            val doc = firestore.collection("matches").document(tournamentId).get().await()
            if (doc.exists()) {
                val participantUids = doc.get("participantUids") as? List<*> ?: emptyList<Any>()
                if (participantUids.contains(uid)) return true
                val pDoc = firestore.collection("matches").document(tournamentId)
                    .collection("participants").document(uid).get().await()
                pDoc.exists()
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun register(tournamentId: String, teamId: String?): Result<Unit> = runCatching {
        val authUser = auth.authState.first() ?: throw IllegalStateException("লগইন করা নেই")
        val profile = profiles.getProfile().getOrThrow()

        // প্রোফাইলে Free Fire UID চেক
        if (profile.freeFireUid.isNullOrBlank()) {
            throw ProfileIncompleteException()
        }

        val matchRef = firestore.collection("matches").document(tournamentId)
        val userRef = firestore.collection("users").document(authUser.uid)

        firestore.runTransaction { tx ->
            val snapshot = tx.get(matchRef)
            if (!snapshot.exists()) {
                throw NoSuchElementException("টুর্নামেন্ট পাওয়া যায়নি")
            }

            val status = snapshot.getString("status") ?: "upcoming"
            val max = (snapshot.get("maxPlayers") as? Number)?.toInt() ?: 100
            val current = (snapshot.get("currentPlayers") as? Number)?.toInt() ?: 0
            val participantUids = snapshot.get("participantUids") as? List<*> ?: emptyList<Any>()

            if (participantUids.contains(authUser.uid)) {
                throw AlreadyRegisteredException()
            }

            val isClosed = status.equals("completed", ignoreCase = true) ||
                    status.equals("cancelled", ignoreCase = true) ||
                    status.equals("live", ignoreCase = true) ||
                    current >= max
            if (isClosed) {
                throw RegistrationClosedException()
            }

            // Check entry fee and wallet balance
            val entryFee = (snapshot.get("entryFee") as? Number)?.toDouble() ?: 0.0
            val userSnap = tx.get(userRef)
            val currentBalance = (userSnap.get("balance") as? Number)?.toDouble() ?: 0.0

            if (entryFee > 0) {
                if (currentBalance < entryFee) {
                    throw InsufficientBalanceException(entryFee)
                }
                // Deduct entry fee
                tx.update(userRef, "balance", currentBalance - entryFee)

                // Add entry fee transaction record
                val txRef = firestore.collection("walletTransactions").document()
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to authUser.uid,
                        "userName" to profile.name.ifBlank { authUser.displayName ?: "Player" },
                        "userEmail" to authUser.email.orEmpty(),
                        "type" to "entry_fee",
                        "amount" to entryFee,
                        "method" to "Match Entry",
                        "accountNumber" to "Tournament Entry",
                        "transactionId" to "FEE-$tournamentId",
                        "status" to "approved",
                        "createdAt" to System.currentTimeMillis()
                    )
                )
            }

            // Update match slot & participant list
            tx.update(
                matchRef,
                mapOf(
                    "currentPlayers" to FieldValue.increment(1),
                    "participantUids" to FieldValue.arrayUnion(authUser.uid)
                )
            )

            // Save in participants subcollection
            val participantRef = matchRef.collection("participants").document(authUser.uid)
            tx.set(
                participantRef,
                mapOf(
                    "id" to authUser.uid,
                    "name" to profile.name.ifBlank { authUser.displayName ?: "Player" },
                    "inGameUid" to profile.freeFireUid,
                    "registeredAt" to System.currentTimeMillis()
                )
            )

            // Increment user totalMatches
            tx.set(userRef, mapOf("totalMatches" to FieldValue.increment(1)), SetOptions.merge())
        }.await()
    }

    override suspend fun getParticipants(tournamentId: String): Result<List<TournamentParticipant>> = runCatching {
        val myUid = auth.authState.first()?.uid
        val snapshot = firestore.collection("matches").document(tournamentId)
            .collection("participants")
            .get().await()

        snapshot.documents.map { doc ->
            val id = doc.id
            val name = doc.getString("name") ?: "Player"
            val inGameUid = doc.getString("inGameUid")
            val teamName = doc.getString("teamName")
            val regTime = (doc.get("registeredAt") as? Number)?.toLong() ?: System.currentTimeMillis()
            TournamentParticipant(
                id = id,
                name = name,
                inGameUid = inGameUid,
                teamName = teamName,
                registeredAt = Instant.ofEpochMilli(regTime),
                isMe = (id == myUid)
            )
        }
    }

    // ==================== HOME ====================

    override suspend fun getAnnouncements(): Result<List<Announcement>> = runCatching {
        val snapshot = firestore.collection("notifications")
            .get().await()

        if (snapshot.isEmpty) {
            listOf(
                Announcement(
                    id = "welcome",
                    title = "Advance Gaming প্ল্যাটফর্মে স্বাগতম!",
                    body = "আমরা নিয়মিত ফ্রি ফায়ার টুর্নামেন্ট আয়োজন করে থাকি। নিয়ম মেনে রেজিস্টার করুন এবং সেরা পুরস্কার জিতুন।",
                    postedAt = Instant.now(),
                    isSample = false
                )
            )
        } else {
            snapshot.documents
                .sortedByDescending { (it.get("createdAt") as? Number)?.toLong() ?: 0L }
                .take(10)
                .mapNotNull { doc ->
                    val id = doc.id
                    val title = doc.getString("title") ?: return@mapNotNull null
                    val body = doc.getString("body") ?: ""
                    val createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: System.currentTimeMillis()
                    Announcement(
                        id = id,
                        title = title,
                        body = body,
                        postedAt = Instant.ofEpochMilli(createdAt),
                        isSample = false
                    )
                }
        }
    }

    override suspend fun getRecentWinners(): Result<List<Winner>> = runCatching {
        val snapshot = firestore.collection("matches")
            .whereEqualTo("status", "completed")
            .get().await()

        val docs = snapshot.documents
            .sortedByDescending { (it.get("createdAt") as? Number)?.toLong() ?: 0L }
            .take(10)

        docs.mapNotNull { doc ->
            val winnerName = doc.getString("winnerName")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val title = doc.getString("title") ?: "Free Fire Match"
            val gameType = doc.getString("gameType") ?: "Solo"
            val format = parseFormat(gameType, title)
            Winner(
                id = doc.id,
                playerName = winnerName,
                tournamentTitle = title,
                format = format,
                isSample = false
            )
        }
    }

    override suspend fun getMyUpcomingMatches(): Result<List<UpcomingMatch>> =
        getMyMatches().map { list ->
            list.filter { it.status != MatchStatus.Completed }.take(3).map {
                UpcomingMatch(
                    id = it.id,
                    tournamentId = it.tournamentId,
                    tournamentTitle = it.tournamentTitle,
                    matchNumber = it.matchNumber,
                    startTime = it.startTime,
                    region = it.region,
                    roomPublished = it.roomPublished
                )
            }
        }

    override suspend fun getBanners(): Result<List<HomeBanner>> = runCatching {
        val snapshot = firestore.collection("banners").get().await()
        if (!snapshot.isEmpty) {
            val list = snapshot.documents.mapNotNull { doc ->
                val active = doc.getBoolean("active") ?: true
                if (!active) return@mapNotNull null
                HomeBanner(
                    id = doc.id,
                    title = doc.getString("title") ?: "",
                    subtitle = doc.getString("subtitle") ?: "",
                    imageUrl = doc.getString("imageUrl"),
                    badge = doc.getString("badge") ?: "ইভেন্ট",
                    targetRoute = doc.getString("targetRoute"),
                    isSample = false,
                )
            }
            if (list.isNotEmpty()) return@runCatching list
        }
        getDefaultBanners()
    }

    override suspend fun getCreatorSquads(): Result<List<CreatorSquad>> = runCatching {
        val snapshot = firestore.collection("creators").get().await()
        if (!snapshot.isEmpty) {
            val list = snapshot.documents.mapNotNull { doc ->
                val active = doc.getBoolean("active") ?: true
                if (!active) return@mapNotNull null
                CreatorSquad(
                    id = doc.id,
                    name = doc.getString("name") ?: "",
                    ytChannel = doc.getString("ytChannel") ?: "",
                    clanName = doc.getString("clanName") ?: "",
                    bannerUrl = doc.getString("bannerUrl"),
                    logoUrl = doc.getString("logoUrl"),
                    memberCount = (doc.get("memberCount") as? Number)?.toInt() ?: 0,
                    totalWins = (doc.get("totalWins") as? Number)?.toInt() ?: 0,
                    verified = doc.getBoolean("verified") ?: true,
                    description = doc.getString("description") ?: "",
                )
            }
            if (list.isNotEmpty()) return@runCatching list
        }
        getDefaultCreatorSquads()
    }

    private fun getDefaultBanners(): List<HomeBanner> = listOf(
        HomeBanner(
            id = "b1",
            title = "ফ্রি ফায়ার মেগা কাপ ২০২৬",
            subtitle = "সেরা স্কোয়াড ফাইট! প্রাইজপুল ১,০০,০০০৳",
            badge = "মেগা টুর্নামেন্ট",
            isSample = false,
        ),
        HomeBanner(
            id = "b2",
            title = "ইউটিউবার ক্ল্যান ওয়ার",
            subtitle = "পছন্দের ইউটিউবার টিমে যোগ দাও ও সম্মান জেতো",
            badge = "কমিউনিটি ফেস্ট",
            isSample = false,
        ),
        HomeBanner(
            id = "b3",
            title = "ডেইলি ক্যাশ কাস্টম ম্যাচ",
            subtitle = "প্রতিদিন দুপুর ও রাতে আনলিমিটেড রুম ম্যাচ",
            badge = "ডেইলি ম্যাচ",
            isSample = false,
        ),
        HomeBanner(
            id = "b4",
            title = "ইনস্ট্যান্ট বিকাশ ও নগদ উইথড্র",
            subtitle = "ম্যাচ শেষে সঙ্গে সঙ্গে প্রাইজ মানি ওয়ালেটে গ্রহণ করো",
            badge = "পেমেন্ট গ্যারান্টি",
            isSample = false,
        )
    )

    private fun getDefaultCreatorSquads(): List<CreatorSquad> = listOf(
        CreatorSquad(
            id = "c1",
            name = "Gaming With Talha",
            ytChannel = "GamingWithTalha",
            clanName = "Talha Warriors",
            memberCount = 1420,
            totalWins = 185,
            verified = true,
            description = "বাংলাদেশের শীর্ষ ফ্রি ফায়ার ইউটিউবার স্কোয়াড"
        ),
        CreatorSquad(
            id = "c2",
            name = "Triple R",
            ytChannel = "TripleR",
            clanName = "Triple Army",
            memberCount = 1290,
            totalWins = 160,
            verified = true,
            description = "রাশ গেমপ্লে ও অফিশিয়াল এস্পোর্টস ফ্যান ক্লাব"
        ),
        CreatorSquad(
            id = "c3",
            name = "Mr. Triple R",
            ytChannel = "MrTripleR",
            clanName = "Rangers BD",
            memberCount = 980,
            totalWins = 112,
            verified = true,
            description = "বারমুডা ডমিনেশন ও চ্যাম্পিয়ন স্কোয়াড"
        ),
        CreatorSquad(
            id = "c4",
            name = "Advance Gaming",
            ytChannel = "AdvanceGamingBD",
            clanName = "Advance Titans",
            memberCount = 1850,
            totalWins = 240,
            verified = true,
            description = "Advance Gaming প্ল্যাটফর্ম অফিশিয়াল প্রো ক্ল্যান"
        )
    )

    // ==================== MATCHES ====================

    override suspend fun getMyMatches(): Result<List<MyMatch>> = runCatching {
        val myUid = auth.authState.first()?.uid ?: return@runCatching emptyList()

        val snapshot = firestore.collection("matches")
            .whereArrayContains("participantUids", myUid)
            .get().await()

        snapshot.documents.mapNotNull { doc ->
            mapDocToMyMatch(doc)
        }.sortedBy { it.startTime }
    }

    override suspend fun getMatch(id: String): Result<MyMatch> = runCatching {
        val doc = firestore.collection("matches").document(id).get().await()
        if (doc.exists()) {
            mapDocToMyMatch(doc) ?: throw NoSuchElementException("ম্যাচ পাওয়া যায়নি")
        } else {
            throw NoSuchElementException("ম্যাচ পাওয়া যায়নি")
        }
    }

    override suspend fun getRoomCredentials(matchId: String): Result<RoomCredentials> = runCatching {
        val doc = firestore.collection("matches").document(matchId).get().await()
        if (!doc.exists()) throw NoSuchElementException("ম্যাচ পাওয়া যায়নি")

        val status = doc.getString("status") ?: "upcoming"
        val roomId = doc.getString("roomId") ?: ""
        val roomPassword = doc.getString("roomPassword") ?: ""

        val roomPublished = status == "ongoing" || roomId.isNotBlank()
        if (!roomPublished) {
            throw RoomLockedException()
        }

        RoomCredentials(
            roomId = roomId.ifBlank { "রুম তৈরি হচ্ছে..." },
            password = roomPassword.ifBlank { "প্রতীক্ষা করুন" }
        )
    }

    override suspend fun getDispute(matchId: String): Result<ResultDispute?> = runCatching {
        val myUid = auth.authState.first()?.uid ?: return@runCatching null
        val snapshot = firestore.collection("disputes")
            .whereEqualTo("matchId", matchId)
            .whereEqualTo("userId", myUid)
            .limit(1)
            .get().await()

        val doc = snapshot.documents.firstOrNull() ?: return@runCatching null
        val reasonStr = doc.getString("reason") ?: "Other"
        val statusStr = doc.getString("status") ?: "UnderReview"
        val desc = doc.getString("description") ?: ""
        val proof = doc.getString("proofUrl")
        val submittedAt = (doc.get("submittedAt") as? Number)?.toLong() ?: System.currentTimeMillis()

        val reason = runCatching { DisputeReason.valueOf(reasonStr) }.getOrDefault(DisputeReason.Other)
        val status = runCatching { DisputeStatus.valueOf(statusStr) }.getOrDefault(DisputeStatus.UnderReview)

        ResultDispute(
            id = doc.id,
            matchId = matchId,
            reason = reason,
            description = desc,
            proofUrl = proof,
            status = status,
            submittedAt = Instant.ofEpochMilli(submittedAt),
            isSample = false
        )
    }

    override suspend fun submitDispute(
        matchId: String,
        reason: DisputeReason,
        description: String,
        proofUrl: String?,
    ): Result<ResultDispute> = runCatching {
        val authUser = auth.authState.first() ?: throw IllegalStateException("লগইন করা নেই")
        val profile = profiles.getProfile().getOrNull()

        val disputeData = hashMapOf(
            "matchId" to matchId,
            "userId" to authUser.uid,
            "userName" to (profile?.name ?: authUser.displayName ?: "Player"),
            "reason" to reason.name,
            "description" to description.trim(),
            "proofUrl" to (proofUrl?.trim()?.ifBlank { null } ?: ""),
            "status" to DisputeStatus.UnderReview.name,
            "submittedAt" to System.currentTimeMillis()
        )

        val docRef = firestore.collection("disputes").add(disputeData).await()

        ResultDispute(
            id = docRef.id,
            matchId = matchId,
            reason = reason,
            description = description.trim(),
            proofUrl = proofUrl?.trim()?.ifBlank { null },
            status = DisputeStatus.UnderReview,
            submittedAt = Instant.now(),
            isSample = false
        )
    }

    // ==================== HELPERS ====================

    private fun mapDocToTournament(doc: com.google.firebase.firestore.DocumentSnapshot): Tournament? {
        val id = doc.id
        val title = doc.getString("title") ?: return null
        val gameType = doc.getString("gameType") ?: "Free Fire"
        val entryFee = (doc.get("entryFee") as? Number)?.toDouble() ?: 0.0
        val prizePool = (doc.get("prizePool") as? Number)?.toDouble() ?: 0.0
        val maxPlayers = (doc.get("maxPlayers") as? Number)?.toInt() ?: 48
        val currentPlayers = (doc.get("currentPlayers") as? Number)?.toInt() ?: 0
        val statusStr = doc.getString("status") ?: "upcoming"
        val scheduledTime = (doc.get("scheduledTime") as? Number)?.toLong() ?: (System.currentTimeMillis() + 86400000L)
        val roomId = doc.getString("roomId").orEmpty()
        val roomPassword = doc.getString("roomPassword").orEmpty()

        val format = parseFormat(gameType, title)
        val status = when {
            statusStr == "completed" -> TournamentStatus.Completed
            statusStr == "ongoing" || statusStr == "live" -> TournamentStatus.Live
            statusStr == "cancelled" -> TournamentStatus.Cancelled
            currentPlayers >= maxPlayers -> TournamentStatus.Full
            else -> TournamentStatus.RegistrationOpen
        }

        val startTime = Instant.ofEpochMilli(scheduledTime)
        val regDeadline = Instant.ofEpochMilli((scheduledTime - 15 * 60 * 1000).coerceAtLeast(System.currentTimeMillis()))

        val prizeSummary = if (prizePool > 0) "৳ ${prizePool.toInt()} মোট পুরস্কার" else "নগদ পুরস্কার ও ট্রফি"
        val prizeTiers = if (prizePool > 0) listOf(
            PrizeTier("১ম স্থান", "৳ ${(prizePool * 0.5).toInt()} (চ্যাম্পিয়ন)"),
            PrizeTier("২য় স্থান", "৳ ${(prizePool * 0.3).toInt()} (রানার্স-আপ)"),
            PrizeTier("৩য় স্থান", "৳ ${(prizePool * 0.2).toInt()} (৩য় স্থান)"),
        ) else listOf(
            PrizeTier("১ম স্থান", "চ্যাম্পিয়ন ট্রফি ও ক্যাশ পুরস্কার"),
            PrizeTier("২য় স্থান", "রানার্স-আপ মেডেল"),
            PrizeTier("৩য় স্থান", "ফাইনালিস্ট সম্মাননা"),
        )

        return Tournament(
            id = id,
            title = title,
            region = Region.BD,
            format = format,
            status = status,
            startTime = startTime,
            registrationDeadline = regDeadline,
            maxParticipants = maxPlayers,
            registeredParticipants = currentPlayers,
            entryType = if (entryFee > 0) EntryType.Paid else EntryType.Free,
            entryFeeLabel = if (entryFee > 0) "৳ ${entryFee.toInt()}" else null,
            organizer = "Advance Gaming",
            description = "Advance Gaming অফিসিয়াল $gameType টুর্নামেন্ট। নিয়ম মেনে খেলুন ও আকর্ষণীয় পুরস্কার জিতে নিন।",
            prizeSummary = prizeSummary,
            prizeTiers = prizeTiers,
            matchFormat = "Battle Royale · $gameType",
            rules = commonRules,
            scoring = commonScoring,
            cancellationPolicy = "টুর্নামেন্ট বাতিল হলে খেলোয়াড়দের সরাসরি নোটিফিকেশন পাঠিয়ে জানানো হবে।",
            disputePolicy = "ম্যাচ শেষের ২৪ ঘণ্টার মধ্যে প্রমাণসহ অভিযোগ জানাতে হবে।",
            isFeatured = true,
            isSample = false,
            roomId = roomId,
            roomPassword = roomPassword,
        )
    }

    private fun mapDocToMyMatch(doc: com.google.firebase.firestore.DocumentSnapshot): MyMatch? {
        val id = doc.id
        val title = doc.getString("title") ?: return null
        val statusStr = doc.getString("status") ?: "upcoming"
        val scheduledTime = (doc.get("scheduledTime") as? Number)?.toLong() ?: System.currentTimeMillis()
        val roomId = doc.getString("roomId") ?: ""

        val matchStatus = when (statusStr) {
            "completed" -> MatchStatus.Completed
            "ongoing", "live" -> MatchStatus.Live
            else -> MatchStatus.Scheduled
        }

        val roomPublished = matchStatus == MatchStatus.Live || roomId.isNotBlank()

        return MyMatch(
            id = id,
            tournamentId = id,
            tournamentTitle = title,
            stage = "Main stage",
            matchNumber = 1,
            startTime = Instant.ofEpochMilli(scheduledTime),
            region = Region.BD,
            status = matchStatus,
            roomPublished = roomPublished,
            resultPublished = matchStatus == MatchStatus.Completed,
            isSample = false,
        )
    }

    private fun parseFormat(gameType: String, title: String): TournamentFormat {
        val combined = "$gameType $title".lowercase()
        return when {
            combined.contains("duo") -> TournamentFormat.Duo
            combined.contains("squad") -> TournamentFormat.Squad
            else -> TournamentFormat.Solo
        }
    }

    private fun getFallbackTournaments(): List<Tournament> {
        val now = Instant.now()
        return listOf(
            Tournament(
                id = "t-welcome-solo",
                title = "Free Fire Solo Battle Cup",
                region = Region.BD,
                format = TournamentFormat.Solo,
                status = TournamentStatus.RegistrationOpen,
                startTime = now.plus(12, ChronoUnit.HOURS),
                registrationDeadline = now.plus(10, ChronoUnit.HOURS),
                maxParticipants = 48,
                registeredParticipants = 0,
                entryType = EntryType.Free,
                entryFeeLabel = null,
                organizer = "Advance Gaming",
                description = "বাংলাদেশ রিজিয়নের সোলো ব্যাটল রয়্যাল। সেরা প্লেয়ারদের সাথে লড়াই করে জিতে নিন আকর্ষণীয় প্রাইজ!",
                prizeSummary = "নগদ পুরস্কার ও ট্রফি",
                prizeTiers = listOf(
                    PrizeTier("১ম স্থান", "চ্যাম্পিয়ন ট্রফি ও নগদ পুরস্কার"),
                    PrizeTier("২য় স্থান", "রানার্স-আপ মেডেল"),
                    PrizeTier("৩য় স্থান", "ফাইনালিস্ট সম্মাননা"),
                ),
                matchFormat = "Battle Royale · Bermuda",
                rules = commonRules,
                scoring = commonScoring,
                cancellationPolicy = "টুর্নামেন্ট বাতিল হলে নোটিফিকেশন পাঠিয়ে জানানো হবে।",
                disputePolicy = "২৪ ঘণ্টার মধ্যে অভিযোগ জানাতে হবে।",
                isFeatured = true,
                isSample = false,
            )
        )
    }
}
