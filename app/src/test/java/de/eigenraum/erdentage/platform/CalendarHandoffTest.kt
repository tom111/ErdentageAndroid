// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.platform

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarHandoffTest {
    private val date = LocalDate.of(2027, 2, 11)

    private fun begin(date: LocalDate, zone: String): Instant =
        Instant.ofEpochMilli(allDayBeginMillis(date, ZoneId.of(zone)))

    @Test
    fun eastOfUtcTheBeginIsUtcMidnight() {
        assertEquals(Instant.parse("2027-02-11T00:00:00Z"), begin(date, "Europe/Berlin"))
        assertEquals(Instant.parse("2027-02-11T00:00:00Z"), begin(date, "Pacific/Auckland"))
    }

    @Test
    fun westOfUtcTheBeginIsLocalMidnight() {
        // UTC midnight is still 10 February in New York; Etar showed that day.
        assertEquals(Instant.parse("2027-02-11T05:00:00Z"), begin(date, "America/New_York"))
    }

    /**
     * Calendar apps differ in the zone they use to turn the instant into a
     * date. Whichever they take, the device's or UTC, it must be the same day:
     * in every zone, and on the days a zone changes its offset.
     */
    @Test
    fun beginLiesOnTheDateInDeviceZoneAndInUtc() {
        val days = generateSequence(LocalDate.of(2027, 1, 1)) { it.plusDays(1) }
            .takeWhile { it.year == 2027 }
            .toList()
        for (zoneId in ZoneId.getAvailableZoneIds().sorted()) {
            val zone = ZoneId.of(zoneId)
            for (day in days) {
                val instant = Instant.ofEpochMilli(allDayBeginMillis(day, zone))
                assertEquals("$zoneId, device zone", day, instant.atZone(zone).toLocalDate())
                assertEquals("$zoneId, UTC", day, instant.atZone(ZoneOffset.UTC).toLocalDate())
            }
        }
    }
}
