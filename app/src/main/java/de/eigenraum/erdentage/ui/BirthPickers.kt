// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.ui

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.content.DialogInterface
import android.text.format.DateFormat
import android.widget.DatePicker
import android.widget.TimePicker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import de.eigenraum.erdentage.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * The platform date picker, held by the composition. Shown imperatively it
 * closed whenever the activity was recreated, for instance on rotation. Here
 * the caller keeps "the picker is open" in saved state, and the picker keeps
 * the date turned to so far, so it comes back as it was.
 *
 * [onDismiss] runs after every way of closing it, also after [onSelected].
 *
 * Call it after any Compose dialog that should stay underneath. Windows stack
 * in the order they are shown, and a recreated activity shows all of them in
 * one pass.
 */
@Composable
fun BirthDatePicker(
    initialDate: LocalDate,
    onSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    title: String? = null,
) {
    val context = LocalContext.current
    var shownDate by rememberSaveable { mutableStateOf(initialDate) }
    val currentOnSelected by rememberUpdatedState(onSelected)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    DisposableEffect(context) {
        val zone = ZoneId.systemDefault()
        val dialog = object : DatePickerDialog(
            context,
            R.style.ThemeOverlay_Erdentage_DatePicker,
            { _, year, month, day -> currentOnSelected(LocalDate.of(year, month + 1, day)) },
            shownDate.year,
            shownDate.monthValue - 1,
            shownDate.dayOfMonth,
        ) {
            override fun onDateChanged(view: DatePicker, year: Int, month: Int, dayOfMonth: Int) {
                super.onDateChanged(view, year, month, dayOfMonth)
                shownDate = LocalDate.of(year, month + 1, dayOfMonth)
            }
        }
        if (title != null) dialog.setTitle(title)
        // A birth date is today at the latest.
        dialog.datePicker.maxDate = LocalDate.now(zone)
            .plusDays(1)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli() - 1
        dialog.showWithGermanButtons { currentOnDismiss() }
        onDispose { dialog.dismissQuietly() }
    }
}

/** The platform time picker, held by the composition like [BirthDatePicker]. */
@Composable
fun BirthTimePicker(
    initialTime: LocalTime,
    onSelected: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var shownTime by rememberSaveable { mutableStateOf(initialTime) }
    val currentOnSelected by rememberUpdatedState(onSelected)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    DisposableEffect(context) {
        val dialog = object : TimePickerDialog(
            context,
            { _, hour, minute -> currentOnSelected(LocalTime.of(hour, minute)) },
            shownTime.hour,
            shownTime.minute,
            DateFormat.is24HourFormat(context),
        ) {
            override fun onTimeChanged(view: TimePicker, hourOfDay: Int, minute: Int) {
                super.onTimeChanged(view, hourOfDay, minute)
                shownTime = LocalTime.of(hourOfDay, minute)
            }
        }
        dialog.showWithGermanButtons { currentOnDismiss() }
        onDispose { dialog.dismissQuietly() }
    }
}

private fun android.app.AlertDialog.showWithGermanButtons(onDismiss: () -> Unit) {
    // The app is German on every device; the platform buttons are not.
    setOnShowListener {
        getButton(DialogInterface.BUTTON_NEGATIVE).setText(R.string.cancel)
        getButton(DialogInterface.BUTTON_POSITIVE).setText(R.string.apply)
    }
    setOnDismissListener { onDismiss() }
    show()
}

/**
 * Closes the dialog because its composition went away, not because the user
 * closed it: the caller's "open" state must stay as it is, so that a
 * recreated activity shows the picker again.
 */
private fun Dialog.dismissQuietly() {
    setOnDismissListener(null)
    dismiss()
}
