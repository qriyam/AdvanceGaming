package com.advancegaming.app

import com.advancegaming.app.domain.model.*
import com.advancegaming.app.domain.usecase.*
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

class TournamentFilterTest {
    private val now = Instant.parse("2026-10-23T06:00:00Z")

    private fun t(
        id: String,
        format: TournamentFormat = TournamentFormat.Solo,
        region: Region = Region.BD,
        status: TournamentStatus = TournamentStatus.RegistrationOpen,
        entry: EntryType = EntryType.Free,
        startHours: Long = 24,
        max: Int = 10,
        joined: Int = 0,
        title: String = id,
    ) = Tournament(
        id = id, title = title, region = region, format = format, status = status,
        startTime = now.plus(startHours, ChronoUnit.HOURS), registrationDeadline = now,
        maxParticipants = max, registeredParticipants = joined, entryType = entry,
    )

    private fun ids(l: List<Tournament>) = l.map { it.id }

    @Test fun filtersByFormatRegionAndFree() {
        val list = listOf(
            t("a", TournamentFormat.Solo, Region.BD),
            t("b", TournamentFormat.Duo, Region.BD),
            t("c", TournamentFormat.Duo, Region.MY),
            t("d", TournamentFormat.Duo, Region.BD, entry = EntryType.Paid),
        )
        val r = list.applyFilter(TournamentFilter(format = TournamentFormat.Duo, region = Region.BD, freeOnly = true), now, ZoneOffset.UTC)
        assertEquals(listOf("b"), ids(r))
    }

    @Test fun searchIsCaseInsensitive() {
        val list = listOf(t("a", title = "Weekend Solo Showdown"), t("b", title = "Duo Rush"))
        assertEquals(listOf("a"), ids(list.applyFilter(TournamentFilter(query = "  showdown "), now, ZoneOffset.UTC)))
    }

    @Test fun completedTournamentsSortLast() {
        val list = listOf(
            t("done", status = TournamentStatus.Completed, startHours = -100),
            t("soon", startHours = 2),
            t("later", startHours = 50),
        )
        assertEquals(listOf("soon", "later", "done"), ids(list.applyFilter(TournamentFilter(), now, ZoneOffset.UTC)))
    }

    @Test fun next7DaysExcludesPastAndFarFuture() {
        val list = listOf(t("past", startHours = -1), t("in", startHours = 24), t("far", startHours = 24 * 10))
        val r = list.applyFilter(TournamentFilter(date = DateFilter.Next7Days), now, ZoneOffset.UTC)
        assertEquals(listOf("in"), ids(r))
    }

    @Test fun mostSlotsSortsByRemainingSlots() {
        val list = listOf(t("few", max = 10, joined = 9), t("many", max = 10, joined = 1))
        val r = list.applyFilter(TournamentFilter(sort = SortOption.MostSlots), now, ZoneOffset.UTC)
        assertEquals(listOf("many", "few"), ids(r))
    }
}
