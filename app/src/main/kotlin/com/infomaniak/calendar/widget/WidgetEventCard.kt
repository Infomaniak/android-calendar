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
package com.infomaniak.calendar.widget

import android.content.Context
import android.os.Build
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.Text
import com.infomaniak.calendar.MainActivity
import com.infomaniak.calendar.R
import com.infomaniak.designsystem.core.theme.EsdsTheme
import androidx.glance.unit.ColorProvider as FixedColorProvider

// From Android 12, a rounded widget view clips its children, so the card is drawn like the calendar views' event cards.
internal val isWidgetCardClipped = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

// Glance's cornerRadius takes a Dp, while the design system exposes its radii as Shapes — all RoundedCornerShapes of a
// Dp, read back here through a density round-trip.
internal fun Shape.widgetCornerRadius(context: Context): Dp {
    val density = Density(context.resources.displayMetrics.density)
    val cornerSize = (this as RoundedCornerShape).topStart
    return with(density) { cornerSize.toPx(Size.Unspecified, this).toDp() }
}

/** An event card's rounded frame: its [accentColor] shows as a bar along its start, beside the [content]. */
@Composable
internal fun WidgetEventCardFrame(
    @ColorInt accentColor: Int,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable () -> Unit,
) = Box(
    modifier = modifier
        .eventCardBackground(Color(accentColor).let { ColorProvider(day = it, night = it) }, R.drawable.widget_event_card_accent)
        .cornerRadius(EsdsTheme.radius.xl.widgetCornerRadius(LocalContext.current))
        .padding(start = EsdsTheme.spacing.xs)
        .clickable(onClick),
    content = content,
)

/**
 * The translucent [containerColor] laid [layers] times over the widget's surface, as in the calendar views, so it
 * covers the accent bar. Two layers draw the hatching of a card one layer deep.
 */
@Composable
internal fun opaqueContainerColor(@ColorInt containerColor: Int, layers: Int = 1): FixedColorProvider {
    val container = Color(containerColor)
    val (lightSurface, darkSurface) = LocalWidgetSurfaceColors.current
    fun over(surface: Color) = (1..layers).fold(surface) { below, _ -> container.compositeOver(below) }
    return ColorProvider(day = over(lightSurface), night = over(darkSurface))
}

@Composable
internal fun cardVerticalPadding(isCompact: Boolean) =
    if (isCompact) EsdsTheme.spacing.twoXs else EsdsTheme.spacing.xs

/**
 * A plain [color] once the card clips it to its rounded corners, otherwise the rounded [drawable] tinted with it, the
 * content's corners next to the accent bar being tighter to follow the card's.
 */
internal fun GlanceModifier.eventCardBackground(
    color: FixedColorProvider,
    @DrawableRes drawable: Int,
): GlanceModifier = when {
    isWidgetCardClipped -> background(color)
    else -> background(imageProvider = ImageProvider(drawable), colorFilter = ColorFilter.tint(color))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 200, heightDp = 60)
@Composable
private fun WidgetEventCardFramePreview() {
    CalendarWidgetTheme {
        WidgetEventCardFrame(
            accentColor = 0xFF0098FF.toInt(),
            onClick = actionStartActivity<MainActivity>(),
            modifier = GlanceModifier.fillMaxSize(),
        ) {
            Box(
                modifier = GlanceModifier.fillMaxSize()
                    .eventCardBackground(FixedColorProvider(Color(0xFFD9EEFF)), R.drawable.widget_event_card_content)
                    .padding(horizontal = EsdsTheme.spacing.sm),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(text = "Product meeting", maxLines = 1)
            }
        }
    }
}
