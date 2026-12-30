// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/**
 * The green check behind the date of a row that was sent to the calendar, as
 * on iOS. It means that the user chose „Zum Kalender hinzufügen“ for this row:
 * Android does not report whether the event was then saved, so the check also
 * stays after a cancelled draft (owner decision of 2026-12-30).
 *
 * Pass [contentDescription] where the row has no state description of its own.
 */
@Composable
fun CalendarAddedMark(
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = contentDescription,
        tint = CalendarAddedGreen,
        modifier = modifier.size(size),
    )
}

private val CalendarAddedGreen = Color(0xFF2E9E4F)
