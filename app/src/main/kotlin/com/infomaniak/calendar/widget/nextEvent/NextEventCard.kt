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
package com.infomaniak.calendar.widget.nextEvent

import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.R
import com.infomaniak.calendar.widget.CalendarWidgetTheme
import com.infomaniak.calendar.widget.LocalWidgetSurfaceColors
import com.infomaniak.designsystem.core.theme.EsdsTheme
import androidx.glance.unit.ColorProvider as FixedColorProvider

// From Android 12, a rounded widget view clips its children, so the card is drawn like the calendar views' event cards.
private val isCardClipped = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

// Glance's cornerRadius takes a Dp, while the design system exposes its radii as Shapes — all RoundedCornerShapes of a
// Dp, read back here through a density round-trip.
private fun Shape.cornerRadius(context: Context): Dp {
    val density = Density(context.resources.displayMetrics.density)
    val cornerSize = (this as RoundedCornerShape).topStart
    return with(density) { cornerSize.toPx(Size.Unspecified, this).toDp() }
}

/**
 * The widget's event, drawn like the calendar views' event cards, under the [day] it happens when not today. The card
 * takes all the height it's given, its texts at the top and its quick [actions] at the bottom end, placed by [layout].
 * [isCompact] tightens it for the widget's smallest heights, and [hasSmallActions] draws its actions small.
 */
@Composable
fun NextEventCard(
    event: NextEventUi,
    day: String?,
    timing: String,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier,
    actions: Map<NextEventAction, Action> = emptyMap(),
    isCompact: Boolean = false,
    hasSmallActions: Boolean = isCompact,
    timingMaxLines: Int = NextEventTimingMaxLines,
    layout: NextEventCardLayout = NextEventCardLayout(
        titleMaxLines = 1,
        locationMaxLines = 1,
        actionsPlacement = if (actions.isEmpty()) NextEventActionsPlacement.None else NextEventActionsPlacement.OwnRow,
    ),
) {
    val accentBarWidth = EsdsTheme.spacing.xs
    val cardCornerRadius = EsdsTheme.radius.xl.cornerRadius(LocalContext.current)

    val accentColor = Color(event.colors.accentColor).let { ColorProvider(day = it, night = it) }

    Column(modifier = modifier) {
        day?.let {
            Text(
                text = it,
                modifier = GlanceModifier.padding(bottom = dayBottomPadding(isCompact)),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = NextEventDetailFontSize,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }

        // The accent bar is the card's own background, left uncovered by its content.
        Box(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxWidth()
                .cardBackground(accentColor, R.drawable.widget_event_card_accent)
                // Ignored before Android 12, where the drawables are rounded instead.
                .cornerRadius(cardCornerRadius)
                .padding(start = accentBarWidth)
                .clickable(onClick),
        ) {
            EventCardContent(event, timing, actions, isCompact, hasSmallActions, timingMaxLines, layout)
        }
    }
}

@Composable
private fun EventCardContent(
    event: NextEventUi,
    timing: String,
    actions: Map<NextEventAction, Action>,
    isCompact: Boolean,
    hasSmallActions: Boolean,
    timingMaxLines: Int,
    layout: NextEventCardLayout,
) {
    val contentColor = ColorProvider(
        day = Color(event.colors.onContainerLightColor),
        night = Color(event.colors.onContainerDarkColor),
    )
    val detailStyle = TextStyle(color = contentColor, fontSize = NextEventDetailFontSize)
    // The container is translucent, laid over the surface like in the calendar views: made opaque, it covers the accent.
    val containerColor = Color(event.colors.containerColor)
    val (lightSurface, darkSurface) = LocalWidgetSurfaceColors.current
    val opaqueContainerColor = ColorProvider(
        day = containerColor.compositeOver(lightSurface),
        night = containerColor.compositeOver(darkSurface),
    )

    val location = event.location?.takeIf { layout.showLocation }
    val placement = if (actions.isEmpty()) NextEventActionsPlacement.None else layout.actionsPlacement
    val verticalPadding = cardVerticalPadding(isCompact)
    // The texts leave the buttons' room, the buttons being laid over them to reach beyond it with their touch areas.
    val actionsRoom = nextEventActionsWidth(actions.size, hasSmallActions)
    val buttonSize = actionButtonSize(hasSmallActions)

    Box(
        modifier = GlanceModifier.fillMaxSize().cardBackground(opaqueContainerColor, R.drawable.widget_event_card_content),
        contentAlignment = Alignment.BottomEnd,
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = EsdsTheme.spacing.md, vertical = verticalPadding),
        ) {
            Text(
                text = event.title,
                style = TextStyle(color = contentColor, fontSize = NextEventTitleFontSize, fontWeight = FontWeight.Bold),
                maxLines = layout.titleMaxLines,
            )
            Text(text = timing, style = detailStyle, maxLines = timingMaxLines)
            location?.let {
                if (placement == NextEventActionsPlacement.BesideLocation) {
                    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = it,
                            modifier = GlanceModifier.defaultWeight(),
                            style = detailStyle,
                            maxLines = layout.locationMaxLines,
                        )
                        Spacer(GlanceModifier.size(width = actionsRoom, height = buttonSize))
                    }
                } else {
                    Text(text = it, style = detailStyle, maxLines = layout.locationMaxLines)
                }
            }
            if (placement == NextEventActionsPlacement.OwnRow) {
                Spacer(GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.height(buttonSize))
            }
        }

        if (placement != NextEventActionsPlacement.None) {
            ActionButtons(actions, Color(event.colors.accentColor), hasSmallActions, verticalPadding)
        }
    }
}

/**
 * Round buttons filled with the event's accent, side by side, ending where the texts do. Compact, they're barely higher
 * than a line, so they can share the location's; otherwise more than two lines high, the title being capped to leave
 * them room. Each is touched in
 * an area larger than it is, reaching beyond the card's padding and halfway to its neighbour.
 */
@Composable
private fun ActionButtons(
    actions: Map<NextEventAction, Action>,
    accentColor: Color,
    isSmall: Boolean,
    cardVerticalPadding: Dp,
) {
    val context = LocalContext.current
    val buttonSize = actionButtonSize(isSmall)
    val iconSize = actionIconSize(isSmall)
    val iconColor = FixedColorProvider(accentColor.contentColor())

    Row(verticalAlignment = Alignment.Bottom) {
        actions.entries.forEachIndexed { index, (action, onClick) ->
            Box(
                modifier = GlanceModifier
                    .padding(
                        start = if (index == 0) ActionTouchMargin else ActionGapMargin,
                        top = ActionTouchMargin,
                        end = if (index == actions.size - 1) ActionTouchMargin else ActionGapMargin,
                        bottom = cardVerticalPadding,
                    )
                    // Its touch area is wider than the button: the button draws its own round ripple instead.
                    .clickable(onClick, rippleOverride = R.drawable.widget_no_ripple),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(buttonSize)
                        .background(
                            imageProvider = ImageProvider(R.drawable.widget_circle),
                            colorFilter = ColorFilter.tint(FixedColorProvider(accentColor)),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(action.icon),
                        contentDescription = context.getString(action.label),
                        modifier = GlanceModifier.size(iconSize),
                        colorFilter = ColorFilter.tint(iconColor),
                    )
                    // Not clickable, so it's pressed with the touch area around it.
                    Image(
                        provider = ImageProvider(R.drawable.widget_circle_ripple),
                        contentDescription = null,
                        modifier = GlanceModifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

// The card's horizontal padding, so the last button's touch area reaches the card's end.
private val ActionTouchMargin @Composable get() = EsdsTheme.spacing.md

// Half the gap between two buttons, so their touch areas meet in the middle, 40dp wide with the regular ones.
private val ActionGapMargin @Composable get() = EsdsTheme.spacing.xs

internal val NextEventTitleFontSize @Composable get() = MaterialTheme.typography.labelLarge.fontSize
internal val NextEventDetailFontSize @Composable get() = MaterialTheme.typography.labelMedium.fontSize
internal const val NextEventTimingMaxLines = 2

@Composable
private fun dayBottomPadding(isCompact: Boolean) = if (isCompact) EsdsTheme.spacing.none else EsdsTheme.spacing.xs

@Composable
private fun cardVerticalPadding(isCompact: Boolean) = if (isCompact) EsdsTheme.spacing.twoXs else EsdsTheme.spacing.xs

@Composable
private fun actionIconSize(isSmall: Boolean) = if (isSmall) EsdsTheme.icon.sizeXs else EsdsTheme.icon.sizeMd

/** An action button's size: its icon with an even margin around it, 16dp in 20dp small, or 24dp in 32dp. */
@Composable
internal fun actionButtonSize(isSmall: Boolean): Dp {
    val iconMargin = if (isSmall) EsdsTheme.spacing.twoXs else EsdsTheme.spacing.xs
    return actionIconSize(isSmall) + iconMargin * 2
}

/** The width the card's texts have, in a card [cardWidth] wide: all but its accent bar and padding. */
@Composable
fun nextEventCardTextWidth(cardWidth: Dp): Dp = cardWidth - EsdsTheme.spacing.xs - EsdsTheme.spacing.md * 2

/**
 * The height the card's texts have in a card [height] high, the [day] it happens above it included (none for today):
 * all but the day's line and the card's padding.
 */
@Composable
fun nextEventCardTextHeight(height: Dp, day: String?, isCompact: Boolean): Dp {
    val dayHeight = when (day) {
        null -> 0.dp
        else -> textHeight(NextEventDetailFontSize.toScaledDp(), lines = 1) + dayBottomPadding(isCompact)
    }
    return height - dayHeight - cardVerticalPadding(isCompact) * 2
}

/**
 * The width [count] action buttons take from the card's texts: the buttons with the gaps between their touch areas,
 * and a gap before the text.
 */
@Composable
fun nextEventActionsWidth(count: Int, isSmall: Boolean): Dp = when (count) {
    0 -> 0.dp
    else -> ActionTouchMargin + actionButtonSize(isSmall) * count + ActionGapMargin * 2 * (count - 1)
}

/**
 * Whether [count] action buttons are drawn small: on a compact card, or when the regular ones would reach past the
 * start of texts [textWidth] wide, the last one's touch area taking the card's end padding.
 */
@Composable
fun nextEventHasSmallActions(count: Int, textWidth: Dp, isCompact: Boolean): Boolean =
    isCompact || nextEventActionsWidth(count, isSmall = false) > textWidth + ActionTouchMargin

/** Black or white, whichever contrasts the most with this color, by the WCAG contrast ratio. */
internal fun Color.contentColor(): Color {
    val luminance = luminance()
    val whiteContrast = (1f + ContrastOffset) / (luminance + ContrastOffset)
    val blackContrast = (luminance + ContrastOffset) / ContrastOffset
    return if (whiteContrast >= blackContrast) Color.White else Color.Black
}

// The flare WCAG adds to both relative luminances of a contrast ratio.
private const val ContrastOffset = 0.05f

/**
 * A plain [color] once the card clips it to its rounded corners, otherwise the rounded [drawable] tinted with it, the
 * content's corners next to the accent bar being tighter to follow the card's.
 */
private fun GlanceModifier.cardBackground(color: FixedColorProvider, @DrawableRes drawable: Int): GlanceModifier = when {
    isCardClipped -> background(color)
    else -> background(imageProvider = ImageProvider(drawable), colorFilter = ColorFilter.tint(color))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 100)
@Composable
private fun Preview() {
    CalendarWidgetTheme {
        NextEventCard(
            event = NextEventPreviewData.event(),
            day = "Tomorrow",
            timing = "08:00 - 09:00",
            onClick = actionStartActivity<MainActivity>(),
        )
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 140)
@Composable
private fun LongTextsPreview() {
    CalendarWidgetTheme {
        NextEventCard(
            event = NextEventPreviewData.event(
                title = "Quarterly planning with the whole product team",
                location = "Infomaniak, Rue Eugène-Marziano 25, 1227 Les Acacias",
            ),
            day = null,
            timing = "Nov 19, 10:30 - Nov 20, 11:30",
            onClick = actionStartActivity<MainActivity>(),
            layout = NextEventCardLayout(
                titleMaxLines = 2,
                locationMaxLines = 2,
                actionsPlacement = NextEventActionsPlacement.None,
            ),
        )
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 100)
@Composable
private fun ActionsPreview() {
    CalendarWidgetTheme {
        val event = NextEventPreviewData.eventWithActions()
        NextEventCard(
            event = event,
            day = null,
            timing = "08:00 - 09:00",
            onClick = actionStartActivity<MainActivity>(),
            actions = event.actions.associateWith { actionStartActivity<MainActivity>() },
        )
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 170)
@Composable
private fun LongTextsActionsPreview() {
    CalendarWidgetTheme {
        val event = NextEventPreviewData.eventWithActions(
            title = "Quarterly planning with the whole product team",
            location = "Infomaniak, Rue Eugène-Marziano 25, 1227 Les Acacias",
        )
        NextEventCard(
            event = event,
            day = null,
            timing = "08:00 - 09:00",
            onClick = actionStartActivity<MainActivity>(),
            actions = event.actions.associateWith { actionStartActivity<MainActivity>() },
            layout = NextEventCardLayout(
                titleMaxLines = 2,
                locationMaxLines = 2,
                actionsPlacement = NextEventActionsPlacement.OwnRow,
            ),
        )
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 98, heightDp = 72)
@Composable
private fun CompactActionsBesideLocationPreview() {
    CalendarWidgetTheme {
        val event = NextEventPreviewData.eventWithActions()
        NextEventCard(
            event = event,
            day = "Tomorrow",
            timing = "08:00 - 09:00",
            onClick = actionStartActivity<MainActivity>(),
            actions = event.actions.associateWith { actionStartActivity<MainActivity>() },
            isCompact = true,
            layout = NextEventCardLayout(
                titleMaxLines = 1,
                locationMaxLines = 1,
                actionsPlacement = NextEventActionsPlacement.BesideLocation,
            ),
        )
    }
}
