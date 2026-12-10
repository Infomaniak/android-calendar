/*
 * Infomaniak Calendar - Android
 * Copyright (C) 2026 Infomaniak Network SA
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.infomaniak.calendar.components.eventdetail.component

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@Composable
internal fun DateSelectionDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismissRequest: () -> Unit,
    isSelectableDate: (LocalDate) -> Boolean = { true },
) {
    // DatePicker works with UTC midnight millis
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = isSelectableDate(utcTimeMillis.toUtcDate())
        },
    )

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            ConfirmButton {
                state.selectedDateMillis?.let { onDateSelected(it.toUtcDate()) }
                onDismissRequest()
            }
        },
        dismissButton = { CancelButton(onDismissRequest) },
    ) {
        DatePicker(state)
    }
}

@Composable
private fun ConfirmButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(android.R.string.ok)) }
}

@Composable
private fun CancelButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(android.R.string.cancel)) }
}

private fun Long.toUtcDate(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date

@Preview(showSystemUi = true)
@Composable
private fun Preview() {
    MaterialTheme {
        DateSelectionDialog(
            initialDate = LocalDate(2026, 12, 8),
            onDateSelected = {},
            onDismissRequest = {},
        )
    }
}

@Preview(showSystemUi = true)
@Composable
private fun PreviewFromMinDate() {
    MaterialTheme {
        DateSelectionDialog(
            initialDate = LocalDate(2026, 12, 8),
            onDateSelected = {},
            onDismissRequest = {},
            isSelectableDate = { it >= LocalDate(2026, 12, 8) },
        )
    }
}
