package com.advancegaming.app.data.tournaments

import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.repository.*
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ⚠️ নমুনা তথ্য: শুধু frontend ডিজাইন দেখার জন্য। প্রতিটি আইটেমে isSample = true।
 * Phase 2-3-এ এই class বদলে Supabase repository বসবে; UI-তে কোনো পরিবর্তন লাগবে না।
 */
@Singleton
class SampleRepository @Inject constructor(
    private val teams: TeamRepository,
    private val profiles: ProfileRepository,
) : TournamentRepository, HomeRepository, MatchRepository {

    private val now = Instant.now()
    private fun later(hours: Long) = now.plus(hours, ChronoUnit.HOURS)

    private val commonRules = listOf(
        "ফেয়ার প্লে বাধ্যতামূলক। হ্যাক, স্ক্রিপ্ট, এমুলেটর বা টিমিং সম্পূর্ণ নিষিদ্ধ।",
        "রুম আইডি প্রকাশের ৫ মিনিটের মধ্যে কাস্টম রুমে জয়েন করতে হবে।",
        "রেজিস্ট্রেশনের সময় দেওয়া Free Fire UID দিয়ে ম্যাচে অংশ নিতে হবে।",
    )
    private val commonScoring = listOf(
        "প্লেসমেন্ট পয়েন্ট: ১ম = ১২, ২য় = ৯, ৩য় = ৮, ৪র্থ = ৭, ৫ম = ৬ ... ১২শ = ১",
        "প্রতি কিলের জন্য = ১ পয়েন্ট",
        "টাই হলে মোট কিল এবং তারপর সেরা প্লেসমেন্ট দিয়ে বিজয়ী নির্ধারণ হবে।",
    )
    private val tiers = listOf(
        PrizeTier("১ম স্থান", "চ্যাম্পিয়ন ট্রফি ও নগদ পুরস্কার"),
        PrizeTier("২য় স্থান", "রানার্স-আপ মেডেল"),
        PrizeTier("৩য় স্থান", "ফাইনালিস্ট সম্মাননা"),
    )

    private fun make(
        id: String, title: String, region: Region, format: TournamentFormat, status: TournamentStatus,
        startHours: Long, max: Int, joined: Int,
        entry: EntryType = EntryType.Free, fee: String? = null, featured: Boolean = false,
        desc: String = "", mapName: String = "Bermuda",
    ) = Tournament(
        id = id, title = title, region = region, format = format, status = status,
        startTime = later(startHours), registrationDeadline = later(startHours - 2),
        maxParticipants = max, registeredParticipants = joined,
        entryType = entry, entryFeeLabel = fee,
        organizer = "Advance Gaming Esports",
        description = desc.ifBlank { "Advance Gaming অফিসিয়াল ফ্রি ফায়ার টুর্নামেন্ট। নিয়ম মেনে খেলুন ও আকর্ষণীয় পুরস্কার জিতুন।" },
        prizeSummary = "নগদ পুরস্কার ও চ্যাম্পিয়ন ট্রফি",
        prizeTiers = tiers,
        matchFormat = "Battle Royale · $mapName · ৩টি ম্যাচ",
        rules = commonRules, scoring = commonScoring,
        cancellationPolicy = "টুর্নামেন্ট বাতিল হলে খেলোয়াড়দের সরাসরি নোটিফিকেশন পাঠিয়ে জানানো হবে।",
        disputePolicy = "ম্যাচ শেষের ২৪ ঘণ্টার মধ্যে প্রমাণসহ অভিযোগ জানাতে হবে। মডারেটররা রিভিউ করে চূড়ান্ত সিদ্ধান্ত দেবেন।",
        isFeatured = featured, isSample = false,
    )

    private fun initialItems() = listOf(
        make("t1", "Free Fire Solo Daily Battle", Region.BD, TournamentFormat.Solo, TournamentStatus.RegistrationOpen, 24, 100, 0, featured = true,
            desc = "বাংলাদেশ রিজিয়নের সোলো ব্যাটল রয়্যাল। সেরা প্লেয়ারদের সাথে লড়াই করে জিতে নিন আকর্ষণীয় প্রাইজ!", mapName = "Bermuda"),
        make("t2", "Duo Rush Cup · Purgatory", Region.BD, TournamentFormat.Duo, TournamentStatus.RegistrationOpen, 36, 50, 0,
            desc = "আপনার পার্টনারকে নিয়ে ডুও কাপে অংশ নিন। সমন্বিত টিমওয়ার্ক এবং নির্ভুল রাশ নিয়ে শিরোপা অর্জন করুন।", mapName = "Purgatory"),
        make("t3", "Squad Champions League", Region.BD, TournamentFormat.Squad, TournamentStatus.RegistrationOpen, 48, 12, 0,
            desc = "সেরা স্কোয়াডগুলোর মধ্যে হাড্ডাহাড্ডি লড়াই। স্ট্র্যাটেজি ও সঠিক কম্বিনেশনের সর্বোচ্চ পরীক্ষা।", mapName = "Bermuda"),
        make("t4", "Midnight Squad Clash", Region.MY, TournamentFormat.Squad, TournamentStatus.RegistrationOpen, 60, 12, 0,
            desc = "রাতের বিশেষ স্কোয়াড টুর্নামেন্ট। কালাহারি ম্যাপে তীব্র অ্যাকশন ও উত্তেজনা!", mapName = "Kalahari"),
        make("t5", "Solo Sprint Championship", Region.BD, TournamentFormat.Solo, TournamentStatus.RegistrationOpen, 72, 100, 0,
            desc = "সোলো স্প্রিন্ট চ্যাম্পিয়নশিপ। দ্রুত স্লট বুক করুন ও রিয়েল স্কিল প্রদর্শন করুন।", mapName = "Bermuda"),
        make("t6", "Duo Masters League", Region.MY, TournamentFormat.Duo, TournamentStatus.RegistrationOpen, 96, 50, 0,
            desc = "মালয়েশিয়া রিজিয়নের প্রিমিয়াম ডুও টুর্নামেন্ট। নিয়ম মেনে খেলুন ও বিজয়ী হোন।", mapName = "Purgatory"),
        make("t7", "Rookie Solo Cup BD", Region.BD, TournamentFormat.Solo, TournamentStatus.RegistrationOpen, 12, 48, 0,
            desc = "নতুন প্লেয়ারদের জন্য বিশেষ সোলো টুর্নামেন্ট। আজই রেজিস্ট্রেশন সম্পন্ন করুন।", mapName = "Bermuda"),
        make("t8", "Pro Squad Invitational", Region.MY, TournamentFormat.Squad, TournamentStatus.Published, 120, 16, 0,
            entry = EntryType.Paid, fee = "RM 10", desc = "আমন্ত্রিত সেরা পেশাদার স্কোয়াডগুলোর বিগ প্রাইজ পুল ম্যাচ।", mapName = "Bermuda"),
    )

    @Volatile private var items: List<Tournament> = initialItems()

    // ফ্রেশ অ্যাকাউন্টে ডিফল্টভাবে কোনো প্রি-রেজিস্টার্ড ফেক ম্যাচ থাকবে না
    private val registered = mutableSetOf<String>()
    private val disputes = mutableMapOf<String, ResultDispute>()
    private val publishedRooms = mutableMapOf<String, RoomCredentials>()
    private val announcementsList = mutableListOf(
        Announcement("a1", "Advance Gaming প্ল্যাটফর্মে স্বাগতম!", "আমরা বাংলাদেশে ও মালয়েশিয়ায় ফেয়ার প্লে ও পেশাদার ফ্রি ফায়ার টুর্নামেন্ট আয়োজনের অঙ্গীকার নিয়ে কাজ করছি। নিয়মাবলী পড়ে এখনই পছন্দের টুর্নামেন্টে যোগ দিন।", now, false),
        Announcement("a2", "নতুন ব্যবহার নির্দেশিকা যুক্ত করা হয়েছে", "অ্যাপসের কোন অপশন কীভাবে কাজ করে তা সহজে বোঝার জন্য 'অ্যাপ ব্যবহার নির্দেশিকা' পেজ চালু করা হয়েছে। সেটিংস বা সাপোর্ট মেনু থেকে এটি দেখুন।", now.minus(1, ChronoUnit.DAYS), false),
    )

    fun reset() {
        synchronized(registered) {
            registered.clear()
        }
        items = initialItems()
        synchronized(disputes) {
            disputes.clear()
        }
        synchronized(publishedRooms) {
            publishedRooms.clear()
        }
    }

    /** টেস্টিং বা স্পেশাল ডেমোর জন্য সরাসরি কোনো টুর্নামেন্ট রেজিস্টার্ড তালিকায় যুক্ত করার মেথড */
    fun registerDirect(tournamentId: String) {
        synchronized(registered) {
            registered += tournamentId
        }
    }

    /** অ্যাডমিন প্যানেল থেকে টুর্নামেন্ট স্ট্যাটাস আপডেট করার মেথড */
    fun setTournamentStatus(id: String, status: TournamentStatus) {
        items = items.map { if (it.id == id) it.copy(status = status) else it }
    }

    /** অ্যাডমিন প্যানেল থেকে লাইভ ম্যাচের রুম আইডি ও পাসওয়ার্ড প্রকাশ করার মেথড */
    fun publishRoom(matchId: String, roomId: String, pass: String) {
        synchronized(publishedRooms) {
            publishedRooms[matchId] = RoomCredentials(roomId, pass)
        }
        val tId = matchId.substringBefore("-m")
        setTournamentStatus(tId, TournamentStatus.Live)
    }

    /** অ্যাডমিন প্যানেল থেকে সমস্ত ডিসপিউট পাওয়ার মেথড */
    fun getAllDisputes(): List<ResultDispute> = synchronized(disputes) { disputes.values.toList() }

    /** অ্যাডমিন প্যানেল থেকে ডিসপিউট স্ট্যাটাস আপডেট করার মেথড */
    fun updateDisputeStatus(disputeId: String, newStatus: DisputeStatus) {
        synchronized(disputes) {
            val key = disputes.entries.firstOrNull { it.value.id == disputeId }?.key
            if (key != null) {
                disputes[key] = disputes[key]!!.copy(status = newStatus)
            }
        }
    }

    /** অ্যাডমিন প্যানেল থেকে নতুন অ্যানাউন্সমেন্ট পোস্ট করার মেথড */
    fun postAnnouncement(title: String, body: String) {
        synchronized(announcementsList) {
            announcementsList.add(0, Announcement("a-${System.currentTimeMillis()}", title, body, Instant.now(), false))
        }
    }

    // ---------- Tournaments ----------
    override suspend fun getTournaments(): Result<List<Tournament>> { delay(300); return Result.success(items) }

    override suspend fun getTournament(id: String): Result<Tournament> {
        delay(200)
        return items.firstOrNull { it.id == id }?.let { Result.success(it) }
            ?: Result.failure(NoSuchElementException())
    }

    override suspend fun isRegistered(tournamentId: String) = synchronized(registered) { tournamentId in registered }

    override suspend fun register(tournamentId: String, teamId: String?): Result<Unit> = runCatching {
        delay(600)
        val t0 = items.firstOrNull { it.id == tournamentId } ?: throw NoSuchElementException()
        // প্রোফাইলে Free Fire UID না থাকলে রেজিস্ট্রেশন নয় (আসলে server-ও যাচাই করবে)
        if (profiles.getProfile().getOrNull()?.isComplete != true) throw ProfileIncompleteException()
        if (t0.format != TournamentFormat.Solo) {
            val team = teams.getMyTeam().getOrNull()
            if (team == null || !team.isEligibleFor(t0.format)) throw TeamNotEligibleException()
        }
        synchronized(registered) {
            val t = items.firstOrNull { it.id == tournamentId } ?: throw NoSuchElementException()
            if (tournamentId in registered) throw AlreadyRegisteredException()
            if (t.entryType == EntryType.Paid || t.status != TournamentStatus.RegistrationOpen || t.slotsLeft == 0) {
                throw RegistrationClosedException()
            }
            registered += tournamentId
            items = items.map { if (it.id == tournamentId) it.copy(registeredParticipants = it.registeredParticipants + 1) else it }
        }
    }

    override suspend fun getParticipants(tournamentId: String): Result<List<TournamentParticipant>> {
        delay(200)
        val t = items.firstOrNull { it.id == tournamentId } ?: return Result.failure(NoSuchElementException())
        val isReg = isRegistered(tournamentId)
        val profile = profiles.getProfile().getOrNull()
        val list = mutableListOf<TournamentParticipant>()

        if (isReg) {
            list += TournamentParticipant(
                id = "p-me",
                name = profile?.name?.ifBlank { "You" } ?: "You",
                inGameUid = profile?.freeFireUid ?: "294810294",
                teamName = if (t.format != TournamentFormat.Solo) teams.getMyTeam().getOrNull()?.name else null,
                registeredAt = now.minus(2, ChronoUnit.HOURS),
                isMe = true,
            )
        }

        val sampleNames = when (t.format) {
            TournamentFormat.Solo -> listOf(
                Pair("Striker_BD", "928374829"),
                Pair("EagleEye99", "182930491"),
                Pair("GhostRider", "382910482"),
                Pair("ApexHunter", "582910394"),
                Pair("ThunderBolt", "492019385"),
                Pair("ShadowNinja", "718293019"),
                Pair("Viper_FF", "839201928"),
            )
            TournamentFormat.Duo -> listOf(
                Pair("Thunder Duo", null),
                Pair("Cyber Wolves", null),
                Pair("Falcon Pair", null),
                Pair("Rapid Fire", null),
                Pair("Shadow Duo", null),
            )
            TournamentFormat.Squad -> listOf(
                Pair("Alpha Esports", null),
                Pair("Phoenix Legion", null),
                Pair("Delta Force BD", null),
                Pair("Viper Squad", null),
                Pair("Titan Warriors", null),
            )
        }

        sampleNames.forEachIndexed { i, item ->
            list += TournamentParticipant(
                id = "p-$i",
                name = item.first,
                inGameUid = item.second,
                teamName = if (t.format != TournamentFormat.Solo) item.first else null,
                registeredAt = now.minus((i + 3).toLong() * 2, ChronoUnit.HOURS),
                isMe = false,
            )
        }
        return Result.success(list)
    }

    // ---------- Home ----------
    override suspend fun getAnnouncements() = Result.success(synchronized(announcementsList) { announcementsList.toList() })

    override suspend fun getRecentWinners() = Result.success(emptyList<Winner>())

    override suspend fun getMyUpcomingMatches(): Result<List<UpcomingMatch>> =
        getMyMatches().map { list ->
            list.filter { it.status != MatchStatus.Completed }.take(3).map {
                UpcomingMatch(it.id, it.tournamentId, it.tournamentTitle, it.matchNumber, it.startTime, it.region, it.roomPublished)
            }
        }

    override suspend fun getBanners(): Result<List<HomeBanner>> = Result.success(
        listOf(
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
            )
        )
    )

    override suspend fun getCreatorSquads(): Result<List<CreatorSquad>> = Result.success(
        listOf(
            CreatorSquad(
                id = "c1",
                name = "Gaming With Talha",
                ytChannel = "GamingWithTalha",
                clanName = "Talha Warriors",
                memberCount = 1420,
                totalWins = 185,
                verified = true,
                description = "বাংলাদেশের শীর্ষ ফ্রি ফায়ার ইউটিউবার স্কোয়াড"
            )
        )
    )

    // ---------- Matches ----------
    private fun matchesFor(t: Tournament): List<MyMatch> = (1..3).map { n ->
        val customRoom = synchronized(publishedRooms) { publishedRooms["${t.id}-m$n"] }
        val status = when {
            t.status == TournamentStatus.Completed -> MatchStatus.Completed
            t.status == TournamentStatus.Live && n == 1 -> MatchStatus.Live
            customRoom != null -> MatchStatus.Live
            else -> MatchStatus.Scheduled
        }
        val roomPublished = status == MatchStatus.Live || customRoom != null
        MyMatch(
            id = "${t.id}-m$n", tournamentId = t.id, tournamentTitle = t.title, stage = "Main stage",
            matchNumber = n, startTime = t.startTime.plus((n - 1).toLong(), ChronoUnit.HOURS), region = t.region,
            status = status, roomPublished = roomPublished,
            resultPublished = status == MatchStatus.Completed, isSample = false,
        )
    }

    override suspend fun getMyMatches(): Result<List<MyMatch>> {
        delay(250)
        val mine = synchronized(registered) { registered.toSet() }
        return Result.success(items.filter { it.id in mine }.flatMap { matchesFor(it) }.sortedBy { it.startTime })
    }

    override suspend fun getMatch(id: String): Result<MyMatch> =
        getMyMatches().mapCatching { l -> l.firstOrNull { it.id == id } ?: throw NoSuchElementException() }

    override suspend fun getRoomCredentials(matchId: String): Result<RoomCredentials> = runCatching {
        val m = getMatch(matchId).getOrThrow()
        if (!m.roomPublished) throw RoomLockedException()
        synchronized(publishedRooms) {
            publishedRooms[matchId] ?: RoomCredentials(roomId = "AG-${m.matchNumber}0482", password = "ag-pass")
        }
    }

    override suspend fun getDispute(matchId: String): Result<ResultDispute?> {
        delay(150)
        return Result.success(synchronized(disputes) { disputes[matchId] })
    }

    override suspend fun submitDispute(
        matchId: String,
        reason: DisputeReason,
        description: String,
        proofUrl: String?,
    ): Result<ResultDispute> {
        delay(300)
        require(description.trim().length >= 10) { "Description must be at least 10 characters" }
        val dispute = ResultDispute(
            id = "disp-${System.nanoTime()}",
            matchId = matchId,
            reason = reason,
            description = description.trim(),
            proofUrl = proofUrl?.trim()?.ifBlank { null },
            status = DisputeStatus.UnderReview,
            submittedAt = Instant.now(),
            isSample = true,
        )
        synchronized(disputes) {
            disputes[matchId] = dispute
        }
        return Result.success(dispute)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SampleDataModule {
    @Binds abstract fun tournaments(impl: com.advancegaming.app.data.firestore.FirestoreTournamentRepository): TournamentRepository
    @Binds abstract fun home(impl: com.advancegaming.app.data.firestore.FirestoreTournamentRepository): HomeRepository
    @Binds abstract fun matches(impl: com.advancegaming.app.data.firestore.FirestoreTournamentRepository): MatchRepository
}
