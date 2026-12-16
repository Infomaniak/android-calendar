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
package com.infomaniak.calendar.components.foundation.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.resources.R

/** A week number, `W52`, styled alike in every view showing it. */
@Composable
fun WeekNumberText(weekNumber: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.weekHeaderWeekNumber, weekNumber),
        style = WeekNumberTextStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}

/** The style of a [WeekNumberText], for measuring the room it takes. */
val WeekNumberTextStyle: TextStyle @Composable @ReadOnlyComposable get() = MaterialTheme.typography.bodyMedium

@Preview
@Composable
private fun WeekNumberTextPreview() {
    Surface {
        WeekNumberText(weekNumber = 52)
    }
}
