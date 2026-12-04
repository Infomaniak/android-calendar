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
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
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
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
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
 * [isCompact] tightens it for the widget's smallest heights.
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
    timingMaxLines: Int = 2,
    layout: NextEventCardLayout = NextEventCardLayout(
        showLocation = true,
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
                modifier = GlanceModifier.padding(bottom = if (isCompact) EsdsTheme.spacing.none else EsdsTheme.spacing.xs),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium),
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
            EventCardContent(event, timing, actions, isCompact, timingMaxLines, layout)
        }
    }
}

@Composable
private fun EventCardContent(
    event: NextEventUi,
    timing: String,
    actions: Map<NextEventAction, Action>,
    isCompact: Boolean,
    timingMaxLines: Int,
    layout: NextEventCardLayout,
) {
    val contentColor = ColorProvider(
        day = Color(event.colors.onContainerLightColor),
        night = Color(event.colors.onContainerDarkColor),
    )
    val detailStyle = TextStyle(color = contentColor, fontSize = 12.sp)
    // The container is translucent, laid over the surface like in the calendar views: made opaque, it covers the accent.
    val containerColor = Color(event.colors.containerColor)
    val (lightSurface, darkSurface) = LocalWidgetSurfaceColors.current
    val opaqueContainerColor = ColorProvider(
        day = containerColor.compositeOver(lightSurface),
        night = containerColor.compositeOver(darkSurface),
    )

    val location = event.location?.takeIf { layout.showLocation }
    val actionButtons: (@Composable () -> Unit)? = if (actions.isEmpty()) {
        null
    } else {
        { ActionButtons(actions, Color(event.colors.accentColor), isCompact) }
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cardBackground(opaqueContainerColor, R.drawable.widget_event_card_content)
            .padding(
                horizontal = EsdsTheme.spacing.md,
                vertical = if (isCompact) EsdsTheme.spacing.twoXs else EsdsTheme.spacing.sm,
            ),
    ) {
        Text(
            text = event.title,
            style = TextStyle(color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        val besideLastLine = actionButtons.takeIf { layout.actionsPlacement == NextEventActionsPlacement.BesideLastLine }
        if (location == null) {
            DetailLine(timing, detailStyle, timingMaxLines, trailing = besideLastLine)
        } else {
            Text(text = timing, style = detailStyle, maxLines = timingMaxLines)
            DetailLine(location, detailStyle, maxLines = 1, trailing = besideLastLine)
        }

        if (actionButtons != null && layout.actionsPlacement == NextEventActionsPlacement.OwnRow) {
            Spacer(GlanceModifier.defaultWeight())
            Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.End) { actionButtons() }
        }
    }
}

@Composable
private fun DetailLine(text: String, style: TextStyle, maxLines: Int, trailing: (@Composable () -> Unit)?) {
    if (trailing == null) {
        Text(text = text, style = style, maxLines = maxLines)
    } else {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(text = text, modifier = GlanceModifier.defaultWeight(), style = style, maxLines = maxLines)
            Spacer(GlanceModifier.width(EsdsTheme.spacing.xs))
            trailing()
        }
    }
}

/**
 * Round buttons filled with the event's accent, side by side. Compact, they're a line high, so they can share the
 * last one; otherwise a bit higher, which the regular layout has room for.
 */
@Composable
private fun ActionButtons(actions: Map<NextEventAction, Action>, accentColor: Color, isCompact: Boolean) {
    val context = LocalContext.current
    val buttonSize = if (isCompact) EsdsTheme.icon.sizeXs else EsdsTheme.icon.sizeMd
    // An even margin around the icon: 12dp in 16dp, or 16dp in 24dp.
    val iconSize = buttonSize - (if (isCompact) EsdsTheme.spacing.twoXs else EsdsTheme.spacing.xs) * 2
    val iconColor = if (accentColor.luminance() > 0.5f) Color.Black else Color.White

    actions.entries.forEachIndexed { index, (action, onClick) ->
        if (index > 0) Spacer(GlanceModifier.width(EsdsTheme.spacing.xs))
        Box(
            modifier = GlanceModifier
                .size(buttonSize)
                .background(
                    imageProvider = ImageProvider(R.drawable.widget_circle),
                    colorFilter = ColorFilter.tint(FixedColorProvider(accentColor)),
                )
                .clickable(onClick),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(action.icon),
                contentDescription = context.getString(action.label),
                modifier = GlanceModifier.size(iconSize),
                colorFilter = ColorFilter.tint(FixedColorProvider(iconColor)),
            )
        }
    }
}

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
@Preview(widthDp = 160, heightDp = 100)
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
@Preview(widthDp = 98, heightDp = 72)
@Composable
private fun CompactActionsBesideLastLinePreview() {
    CalendarWidgetTheme {
        val event = NextEventPreviewData.eventWithActions()
        NextEventCard(
            event = event,
            day = "Tomorrow",
            timing = "08:00 - 09:00",
            onClick = actionStartActivity<MainActivity>(),
            actions = event.actions.associateWith { actionStartActivity<MainActivity>() },
            isCompact = true,
            layout = NextEventCardLayout(showLocation = true, actionsPlacement = NextEventActionsPlacement.BesideLastLine),
        )
    }
}
