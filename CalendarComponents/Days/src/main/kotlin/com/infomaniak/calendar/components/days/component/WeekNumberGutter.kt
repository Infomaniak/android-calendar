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
package com.infomaniak.calendar.components.days.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.resources.R

/**
 * The hour gutter's slot in a header row: the [weekNumber] centred like the hour labels below it, or
 * empty when `null`, so what follows it still begins where the events do.
 */
@Composable
internal fun WeekNumberGutter(weekNumber: Int?, modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.width(TimelineDefaults.HourGutterWidth)) {
        if (weekNumber != null) {
            Text(
                text = stringResource(R.string.weekHeaderWeekNumber, weekNumber),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Preview
@Composable
private fun WeekNumberGutterPreview() {
    Surface {
        WeekNumberGutter(weekNumber = 52)
    }
}
