package com.advancegaming.app.domain.usecase

import com.advancegaming.app.domain.model.*
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class DateFilter { Any, Today, Next7Days }
enum class SortOption { Soonest, MostSlots }

data class TournamentFilter(
    val query: String = "",
    val region: Region? = null,
    val format: TournamentFormat? = null,
    val status: TournamentStatus? = null,
    val date: DateFilter = DateFilter.Any,
    val freeOnly: Boolean = false,
    val sort: SortOption = SortOption.Soonest,
)

fun List<Tournament>.applyFilter(
    f: TournamentFilter,
    now: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
): List<Tournament> {
    val q = f.query.trim()
    val today = now.atZone(zone).toLocalDate()
    val filtered = filter { t ->
        (q.isEmpty() || t.title.contains(q, ignoreCase = true) || t.organizer.contains(q, ignoreCase = true)) &&
            (f.region == null || t.region == f.region) &&
            (f.format == null || t.format == f.format) &&
            (f.status == null || t.status == f.status) &&
            (!f.freeOnly || t.entryType == EntryType.Free) &&
            when (f.date) {
                DateFilter.Any -> true
                DateFilter.Today -> t.startTime.atZone(zone).toLocalDate() == today
                DateFilter.Next7Days -> !t.startTime.isBefore(now) && t.startTime.isBefore(now.plus(7, ChronoUnit.DAYS))
            }
    }
    return when (f.sort) {
        // চলমান/আসন্ন আগে, সমাপ্ত/বাতিল শেষে
        SortOption.Soonest -> filtered.sortedWith(
            compareBy<Tournament>({ it.status == TournamentStatus.Completed || it.status == TournamentStatus.Cancelled }, { it.startTime })
        )
        SortOption.MostSlots -> filtered.sortedByDescending { it.slotsLeft }
    }
}
