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

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.days.TimelineDefaults
import com.infomaniak.calendar.components.days.preview.previewDayEvents
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.core.theme.EsdsTheme.extendedColorScheme

private val FrameWidth = 2.dp
private val HandleRadius = 6.dp

/**
 * Frames an event being edited with a [color] border along its [shape] and two resize handles filled with [handleColor]:
 * one on its top edge [handleInset] from the end, one on its bottom edge [handleInset] from the start. The handles overflow
 * the bounds.
 */
internal fun Modifier.editingFrame(color: Color, handleColor: Color, shape: Shape, handleInset: Dp): Modifier {
    return drawWithContent {
        drawContent()
        val inset = handleInset.toPx().coerceAtMost(size.width / 4)
        val (topX, bottomX) = when (layoutDirection) {
            LayoutDirection.Ltr -> size.width - inset to inset
            LayoutDirection.Rtl -> inset to size.width - inset
        }
        val lineCenter = FrameWidth.toPx() / 2
        drawHandle(Offset(topX, lineCenter), color, handleColor)
        drawHandle(Offset(bottomX, size.height - lineCenter), color, handleColor)
    }.border(FrameWidth, color, shape)
}

private fun DrawScope.drawHandle(center: Offset, color: Color, fillColor: Color) {
    val strokeWidth = FrameWidth.toPx()
    val radius = HandleRadius.toPx()
    drawCircle(fillColor, radius, center)
    drawCircle(color, radius - strokeWidth / 2, center, style = Stroke(strokeWidth))
}

@Preview
@Composable
private fun EditingFramePreview() {
    Surface {
        val height = TimelineDefaults.HourHeight
        val heightPx = with(LocalDensity.current) { height.toPx() }

        ResizableEventItem(
            timedEvent = previewDayEvents.timed.first(),
            titleSizing = titleSizingFor(visibleHeight = height, width = 220.dp),
            visibleHeight = { heightPx },
            onClick = {},
            modifier = Modifier
                .padding(HandleRadius)
                .size(220.dp, height)
                .editingFrame(
                    color = MaterialTheme.extendedColorScheme.datavizPink,
                    handleColor = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.small,
                    handleInset = EsdsTheme.spacing.threeXl,
                ),
        )
    }
}
