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
package com.infomaniak.calendar.widget.planning

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.infomaniak.calendar.components.event.component.CardStripes

// widget_event_card_content.xml's radii: tighter next to the accent bar, the card's own on the other side.
private val ContentInnerRadius = 8.dp
private val ContentOuterRadius = 12.dp

/**
 * A tentative card's hatching, drawn with the calendar views' geometry. It keeps only an alpha channel (ALPHA_8, 1 byte
 * per pixel), so a tint colours it in either theme. Before Android 12 nothing clips the card, so its corners are cleared.
 */
internal fun stripesBitmap(widthPx: Int, heightPx: Int, density: Float, isClipped: Boolean): Bitmap {
    val bitmap = createBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1), Bitmap.Config.ALPHA_8)
    val canvas = Canvas(bitmap)
    val stripeWidth = CardStripes.StripeWidth.value * density
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stripeWidth
    }
    CardStripes.forEachLine(
        bitmap.width.toFloat(),
        bitmap.height.toFloat(),
        stripeWidth,
        CardStripes.StripeSpacing.value * density,
    ) { startX, startY, endX, endY ->
        canvas.drawLine(startX, startY, endX, endY, paint)
    }

    if (!isClipped) {
        val inner = ContentInnerRadius.value * density
        val outer = ContentOuterRadius.value * density
        val outside = Path().apply {
            val bounds = RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
            addRoundRect(bounds, floatArrayOf(inner, inner, outer, outer, outer, outer, inner, inner), Path.Direction.CW)
            fillType = Path.FillType.INVERSE_EVEN_ODD
        }
        canvas.drawPath(
            outside,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) },
        )
    }
    return bitmap
}
