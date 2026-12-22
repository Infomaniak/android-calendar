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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import com.infomaniak.calendar.components.foundation.component.DayCircle
import com.infomaniak.calendar.components.foundation.models.EventColorsUi
import com.infomaniak.calendar.components.foundation.preview.LocalEventColorsUiFactory
import com.infomaniak.calendar.components.foundation.state.DateState
import com.infomaniak.calendar.components.foundation.utils.dayContentDescription
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.core.common.utils.today
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Plus
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

private const val MAX_DOTS = 3
private val DOT_SIZE = 6.dp

@Composable
internal fun Day(
    date: LocalDate,
    dateState: DateState,
    onClick: () -> Unit,
    dotsFor: () -> List<EventColorsUi>,
    modifier: Modifier = Modifier,
    notMonthFraction: () -> Float = { 1f },
    band: VisibleBand? = null,
) {
    val dayDescription = dayContentDescription(date, eventCount = dotsFor().size)

    val stateDescriptionToday = if (dateState == DateState.Today) stringResource(R.string.contentDescriptionToday) else null
    val interactionSource = remember { MutableInteractionSource() }
    val bandColor = MaterialTheme.colorScheme.surfaceContainer
    val bandInset = EsdsTheme.spacing.xs
    val isInBand = band != null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(LocalViewConfiguration.current.minimumTouchTargetSize.height)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
            ) { onClick() }
            .clearAndSetSemantics {
                contentDescription = dayDescription
                selected = dateState.isSelected
                stateDescriptionToday?.let { stateDescription = it }
            }
            .then(if (band == null) Modifier else Modifier.drawBehind { drawBand(band, bandColor, bandInset.toPx()) })
            .padding(EsdsTheme.spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = dateState,
            transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) { state ->
            if (state == DateState.NotMonth) {
                DayCircleContent(
                    date = date,
                    dateState = DateState.NotMonth,
                    dotsFor = dotsFor,
                    isInBand = isInBand,
                    modifier = Modifier.graphicsLayer { alpha = notMonthFraction() },
                )
                DayCircleContent(
                    date = date,
                    dateState = DateState.None,
                    dotsFor = dotsFor,
                    isInBand = isInBand,
                    modifier = Modifier.graphicsLayer { alpha = 1f - notMonthFraction() },
                )
            } else {
                DayCircleContent(date = date, dateState = state, dotsFor = dotsFor, isInBand = isInBand)
            }
        }
    }
}

@Composable
private fun DayCircleContent(
    date: LocalDate,
    dateState: DateState,
    dotsFor: () -> List<EventColorsUi>,
    isInBand: Boolean,
    modifier: Modifier = Modifier,
) {
    val bandContentColor = when {
        !isInBand -> Color.Unspecified
        dateState == DateState.None -> MaterialTheme.colorScheme.onSecondaryContainer
        dateState == DateState.NotMonth -> MaterialTheme.colorScheme.onSecondaryContainer.copy(EsdsTheme.opacity.medium)
        else -> Color.Unspecified
    }

    DayCircle(
        state = dateState,
        modifier = modifier
            .fillMaxHeight()
            .then(
                if (dateState == DateState.Selected || dateState == DateState.SelectedNotToday || dateState == DateState.Today) {
                    Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true)
                } else {
                    Modifier
                },
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(modifier = Modifier.height(DOT_SIZE))
            Text(text = date.day.toString(), color = bandContentColor)

            if (dateState.showDots && !isInBand) {
                EventDots(
                    dots = dotsFor(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = EsdsTheme.spacing.xs),
                )
            } else {
                Spacer(modifier = Modifier.height(DOT_SIZE))
            }
        }
    }
}

/** Where a day sits in the band of the days visible in the calendar's view, rounded on the ends of each of its rows. */
internal enum class VisibleBand(val isStart: Boolean, val isEnd: Boolean) {
    Single(isStart = true, isEnd = true),
    Start(isStart = true, isEnd = false),
    Middle(isStart = false, isEnd = false),
    End(isStart = false, isEnd = true);

    companion object {
        fun of(isStart: Boolean, isEnd: Boolean): VisibleBand = entries.first { it.isStart == isStart && it.isEnd == isEnd }
    }
}

/** Draws [band] as high as the day's circle, its rounded ends hugging that circle. */
private fun DrawScope.drawBand(band: VisibleBand, color: Color, inset: Float) {
    val diameter = size.height - 2 * inset
    val radius = CornerRadius(diameter / 2)
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val isLeftRounded = if (isRtl) band.isEnd else band.isStart
    val isRightRounded = if (isRtl) band.isStart else band.isEnd
    val left = if (isLeftRounded) center.x - diameter / 2 else 0f
    val right = if (isRightRounded) center.x + diameter / 2 else size.width
    val path = Path().apply {
        addRoundRect(
            RoundRect(
                left = left,
                top = inset,
                right = right,
                bottom = size.height - inset,
                topLeftCornerRadius = if (isLeftRounded) radius else CornerRadius.Zero,
                bottomLeftCornerRadius = if (isLeftRounded) radius else CornerRadius.Zero,
                topRightCornerRadius = if (isRightRounded) radius else CornerRadius.Zero,
                bottomRightCornerRadius = if (isRightRounded) radius else CornerRadius.Zero,
            ),
        )
    }
    drawPath(path, color)
}

@Composable
private fun EventDots(dots: List<EventColorsUi>, modifier: Modifier = Modifier) {
    val hasOverflow = dots.size > MAX_DOTS
    val visibleDots = dots.take(if (hasOverflow) MAX_DOTS - 1 else MAX_DOTS)

    Row(
        modifier = modifier.height(DOT_SIZE),
        horizontalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visibleDots.forEach { eventColor ->
            EventDot(color = eventColor.sourceColor)
        }
        if (hasOverflow) {
            Icon(
                imageVector = EsdsIcons.Plus.ExtraSmall,
                contentDescription = null,
                modifier = Modifier.size(DOT_SIZE),
            )
        }
    }
}

@Composable
private fun EventDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(DOT_SIZE)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
@Preview
private fun DayPreview() {
    val today = Clock.today()
    val previewDaySize = 48.dp
    val eventColors = LocalEventColorsUiFactory.current.create(0xFF6750A4.toInt())

    Surface {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DateState.entries.forEach { dateState ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(dateState.name, style = MaterialTheme.typography.labelSmall)
                    Day(
                        dateState = dateState,
                        date = today,
                        onClick = {},
                        dotsFor = { listOf(eventColors, eventColors, eventColors) },
                        modifier = Modifier.size(previewDaySize),
                    )
                }
            }
        }
    }
}

@Composable
@Preview
private fun DayVisibleBandPreview() {
    val today = Clock.today()
    val eventColors = LocalEventColorsUiFactory.current.create(0xFF6750A4.toInt())
    val states = listOf(
        DateState.NotMonth,
        DateState.None,
        DateState.Today,
        DateState.None,
        DateState.SelectedNotToday,
        DateState.None,
        DateState.None,
    )

    Surface {
        Row {
            states.forEachIndexed { index, dateState ->
                Day(
                    date = today.plus(DatePeriod(days = index)),
                    dateState = dateState,
                    onClick = {},
                    dotsFor = { listOf(eventColors) },
                    band = VisibleBand.of(isStart = index == 0, isEnd = index == states.lastIndex),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
