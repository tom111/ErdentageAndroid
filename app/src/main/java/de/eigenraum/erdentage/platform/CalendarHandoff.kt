// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

sealed interface CalendarEventDraft {
    val title: String

    data class Timed(
        override val title: String,
        val startMillis: Long,
        val endMillis: Long,
    ) : CalendarEventDraft

    /** One whole day. The instant for the intent is derived when it is sent. */
    data class AllDay(
        override val title: String,
        val date: LocalDate,
    ) : CalendarEventDraft
}

/**
 * The begin time to send for an all-day event on [date].
 *
 * Android defines all-day events only for the calendar database (UTC
 * midnight). For the insert intent nothing says in which zone the calendar app
 * turns the instant into a date: Etar and the AOSP calendar use the device's
 * zone, others may use UTC. UTC midnight is therefore the day before for a
 * device west of UTC, and local midnight is the day before in UTC for a device
 * east of it. The later of the two lies on [date] in both readings.
 */
internal fun allDayBeginMillis(date: LocalDate, zone: ZoneId): Long = maxOf(
    date.atStartOfDay(zone).toInstant(),
    date.atStartOfDay(ZoneOffset.UTC).toInstant(),
).toEpochMilli()

fun launchCalendarHandoff(
    context: Context,
    event: CalendarEventDraft,
): Boolean {
    val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
        putExtra(CalendarContract.Events.TITLE, event.title)
        when (event) {
            is CalendarEventDraft.Timed -> {
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endMillis)
                putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, false)
            }
            is CalendarEventDraft.AllDay -> {
                // No end time: a calendar app that reads the instants in the
                // device's zone would count an end at the next UTC midnight
                // as a second day. Without one the event lasts its one day.
                putExtra(
                    CalendarContract.EXTRA_EVENT_BEGIN_TIME,
                    allDayBeginMillis(event.date, ZoneId.systemDefault()),
                )
                putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            }
        }
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
