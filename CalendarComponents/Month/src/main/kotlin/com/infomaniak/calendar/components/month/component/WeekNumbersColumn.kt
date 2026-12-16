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
package com.infomaniak.calendar.components.month.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.infomaniak.calendar.components.month.layout.MonthDefaults
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.core.theme.EsdsTheme

/**
 * The number of each week of a month page, beside the grid: each one as high as its row (from [rowHeight]) and level
 * with the day numbers of its days.
 */
@Composable
internal fun WeekNumbersColumn(
    weekNumbers: List<Int>,
    rowHeight: (index: Int) -> Dp,
    width: Dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier.width(width)) {
        weekNumbers.forEachIndexed { index, weekNumber ->
            Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxWidth().height(rowHeight(index))) {
                // Placed like a day's number in its cell, so both read on the same line.
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(top = MonthDefaults.DayNumberPadding.calculateTopPadding())
                        .height(MonthDefaults.DayNumberSize),
                ) {
                    Text(
                        text = stringResource(R.string.weekHeaderWeekNumber, weekNumber),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        // Centred on the day numbers' line even when taller than it.
                        modifier = Modifier.wrapContentHeight(unbounded = true),
                    )
                }
            }
        }
    }
}

/** The width of a [WeekNumbersColumn], wide enough for the widest week number at the current font size. */
@Composable
internal fun weekNumbersColumnWidth(): Dp {
    val textMeasurer = rememberTextMeasurer()
    val widestLabel = stringResource(R.string.weekHeaderWeekNumber, WIDEST_WEEK_NUMBER)
    val style = MaterialTheme.typography.bodyMedium
    val density = LocalDensity.current
    val labelWidth = remember(widestLabel, style, density) {
        with(density) { textMeasurer.measure(widestLabel, style).size.width.toDp() }
    }

    return max(MIN_WIDTH, labelWidth + EsdsTheme.spacing.sm * 2)
}

private const val WIDEST_WEEK_NUMBER = 53
private val MIN_WIDTH = 40.dp

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Surface {
            WeekNumbersColumn(weekNumbers = listOf(49, 50, 51, 52, 53), rowHeight = { 80.dp }, width = weekNumbersColumnWidth())
        }
    }
}

@Preview(name = "Large text", fontScale = 2f)
@Composable
private fun PreviewLargeText() {
    Preview()
}
