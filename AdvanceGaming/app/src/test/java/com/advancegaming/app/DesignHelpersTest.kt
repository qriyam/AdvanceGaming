package com.advancegaming.app

import com.advancegaming.app.core.utils.TimeFormat
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class DesignHelpersTest {
    private val now = Instant.parse("2026-10-23T06:00:00Z")

    @Test fun untilStartSplitsDaysHoursMinutes() {
        val r = TimeFormat.untilStart(now.plus(2, ChronoUnit.DAYS).plus(3, ChronoUnit.HOURS).plus(5, ChronoUnit.MINUTES), now)
        assertEquals(Triple(2L, 3L, 5L), r)
    }

    @Test fun untilStartIsNullWhenStarted() {
        assertNull(TimeFormat.untilStart(now.minus(1, ChronoUnit.MINUTES), now))
        assertNull(TimeFormat.untilStart(now, now))
    }
}
