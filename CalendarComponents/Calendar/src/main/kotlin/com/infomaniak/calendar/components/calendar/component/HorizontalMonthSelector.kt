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
package com.infomaniak.calendar.components.calendar.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.foundation.state.DateState
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import com.infomaniak.calendar.components.foundation.state.rememberCurrentDateTime
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatMonthAndOptionalYear
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatShortMonth
import com.infomaniak.core.common.utils.today
import com.infomaniak.designsystem.core.theme.EsdsTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.yearMonth
import kotlin.time.Clock

private const val CENTER_INDEX = Int.MAX_VALUE / 2
private const val ITEMS_PER_YEAR = 13

private sealed interface SelectorItem {
    @JvmInline
    value class Year(val year: Int) : SelectorItem
    @JvmInline
    value class Month(val yearMonth: YearMonth) : SelectorItem
}

private fun yearSeparatorIndex(anchorYear: Int, year: Int): Int =
    CENTER_INDEX + (year - anchorYear) * ITEMS_PER_YEAR

private fun monthIndex(anchorYear: Int, month: YearMonth): Int =
    yearSeparatorIndex(anchorYear, month.year) + month.month.number

private fun selectorItemAt(anchorYear: Int, index: Int): SelectorItem {
    val offset = index - CENTER_INDEX
    val year = anchorYear + offset.floorDiv(ITEMS_PER_YEAR)

    return when (val positionInYear = offset.mod(ITEMS_PER_YEAR)) {
        0 -> SelectorItem.Year(year)
        else -> SelectorItem.Month(YearMonth(year, positionInYear))
    }
}

@Composable
fun HorizontalMonthSelector(
    selectedMonth: () -> YearMonth,
    onMonthSelected: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val anchorMonth = remember { selectedMonth() }
    val anchorYear = anchorMonth.year
    val timeZone = LocalTimeZone.current
    val currentMonth = rememberCurrentDateTime(timeZone).value.date.yearMonth
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = monthIndex(anchorYear, anchorMonth),
    )

    LaunchedEffect(anchorMonth) {
        snapshotFlow { selectedMonth() }
            .drop(1)
            .distinctUntilChanged()
            .collectLatest { month ->
                val target = monthIndex(anchorYear, month)
                val layoutInfo = listState.layoutInfo
                val targetItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }

                val isFullyVisible = targetItem != null &&
                        targetItem.offset >= layoutInfo.viewportStartOffset &&
                        targetItem.offset + targetItem.size <= layoutInfo.viewportEndOffset

                if (!isFullyVisible) listState.animateScrollToItem(target)
            }
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(
            start = EsdsTheme.spacing.threeXl,
            end = EsdsTheme.spacing.threeXl,
            top = EsdsTheme.spacing.md,
            bottom = EsdsTheme.spacing.xs,
        ),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        items(
            count = Int.MAX_VALUE,
            contentType = { index -> selectorItemAt(anchorYear, index)::class },
            key = { index -> selectorItemAt(anchorYear, index).toString() },
        ) { index ->
            when (val item = selectorItemAt(anchorYear, index)) {
                is SelectorItem.Year -> YearSeparator(
                    year = item.year,
                    modifier = Modifier.padding(horizontal = EsdsTheme.spacing.lg),
                )
                is SelectorItem.Month -> MonthButton(
                    month = item.yearMonth,
                    state = DateState.of(
                        isSelected = item.yearMonth == selectedMonth(),
                        isToday = item.yearMonth == currentMonth,
                    ),
                    onMonthClick = { onMonthSelected(item.yearMonth) },
                    modifier = Modifier.padding(horizontal = EsdsTheme.spacing.md),
                )
            }
        }
    }
}

/** Colored like a [Day], the current month standing for today. Unmarked months keep a neutral background. */
@Composable
private fun MonthButton(
    month: YearMonth,
    state: DateState,
    onMonthClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val monthName = month.formatShortMonth()
    val monthDescription = month.formatMonthAndOptionalYear()

    val backgroundColor = if (state == DateState.None) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    } else {
        state.containerColor()
    }
    val contentColor = state.contentColor()

    TextButton(
        onClick = onMonthClick,
        shape = EsdsTheme.radius.full,
        modifier = modifier
            .clearAndSetSemantics {
                contentDescription = monthDescription
                selected = state.isSelected
            },
        contentPadding = PaddingValues(0.dp),
        border = BorderStroke(width = 1.dp, color = state.borderColor()),
        colors = ButtonDefaults.textButtonColors(
            containerColor = backgroundColor,
            contentColor = contentColor,
        ),
    ) {
        Text(
            text = monthName,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            color = contentColor,
        )
    }
}

@Composable
private fun YearSeparator(year: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
@Preview
private fun HorizontalMonthSelectorPreview() {
    Surface {
        HorizontalMonthSelector(
            selectedMonth = { Clock.today().yearMonth },
            onMonthSelected = {},
        )
    }
}

@Composable
@Preview
private fun HorizontalMonthSelectorOtherMonthPreview() {
    Surface {
        HorizontalMonthSelector(
            selectedMonth = { Clock.today().minus(DatePeriod(months = 1)).yearMonth },
            onMonthSelected = {},
        )
    }
}
