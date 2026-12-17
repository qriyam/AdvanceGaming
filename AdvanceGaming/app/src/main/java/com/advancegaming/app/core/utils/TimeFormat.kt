package com.advancegaming.app.core.utils

import com.advancegaming.app.domain.model.Region
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** সময় UTC-তে সংরক্ষিত; দেখানোর সময় টুর্নামেন্টের অঞ্চলের timezone ব্যবহার হয়। */
object TimeFormat {
    private fun zone(region: Region) = ZoneId.of(if (region == Region.BD) "Asia/Dhaka" else "Asia/Kuala_Lumpur")
    private fun tz(region: Region) = if (region == Region.BD) "GMT+6" else "GMT+8"

    fun dateTime(instant: Instant, region: Region): String =
        DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.getDefault())
            .withZone(zone(region)).format(instant) + " (" + tz(region) + ")"

    /** (দিন, মাসের সংক্ষিপ্ত নাম) — Date tile-এর জন্য */
    fun dayMonth(instant: Instant, region: Region): Pair<String, String> {
        val z = zone(region)
        val day = DateTimeFormatter.ofPattern("d", Locale.getDefault()).withZone(z).format(instant)
        val month = DateTimeFormatter.ofPattern("MMM", Locale.getDefault()).withZone(z).format(instant).uppercase(Locale.getDefault())
        return day to month
    }

    /** শুরু হতে বাকি (দিন, ঘণ্টা, মিনিট)। শুরু হয়ে গেলে null। */
    fun untilStart(start: Instant, now: Instant = Instant.now()): Triple<Long, Long, Long>? {
        val mins = Duration.between(now, start).toMinutes()
        if (mins <= 0) return null
        return Triple(mins / 1440, (mins % 1440) / 60, mins % 60)
    }
}
