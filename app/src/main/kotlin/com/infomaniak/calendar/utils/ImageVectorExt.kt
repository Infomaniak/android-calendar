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
package com.infomaniak.calendar.utils

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * Renders a white notification silhouette on a transparent background, drawing the vector's paths itself since a
 * `VectorPainter` needs an attached Compose UI.
 */
internal fun ImageVector.toBitmap(density: Density): Bitmap {
    val bitmap = ImageBitmap(
        width = with(density) { defaultWidth.roundToPx() },
        height = with(density) { defaultHeight.roundToPx() },
    )
    val size = Size(bitmap.width.toFloat(), bitmap.height.toFloat())
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), size) {
        scale(size.width / viewportWidth, size.height / viewportHeight, pivot = Offset.Zero) {
            drawGroup(root)
        }
    }
    return bitmap.asAndroidBitmap()
}

private fun DrawScope.drawGroup(group: VectorGroup) {
    withTransform(
        transformBlock = {
            translate(group.translationX + group.pivotX, group.translationY + group.pivotY)
            rotate(group.rotation, pivot = Offset.Zero)
            scale(group.scaleX, group.scaleY, pivot = Offset.Zero)
            translate(-group.pivotX, -group.pivotY)
            if (group.clipPathData.isNotEmpty()) clipPath(group.clipPathData.toPath())
        },
    ) {
        group.forEach { node ->
            when (node) {
                is VectorGroup -> drawGroup(node)
                is VectorPath -> drawVectorPath(node)
            }
        }
    }
}

private fun DrawScope.drawVectorPath(vectorPath: VectorPath) {
    val path = vectorPath.pathData.toPath().apply { fillType = vectorPath.pathFillType }
    val tint = ColorFilter.tint(Color.White)

    vectorPath.fill?.let { drawPath(path, it, vectorPath.fillAlpha, colorFilter = tint) }
    vectorPath.stroke?.takeIf { vectorPath.strokeLineWidth > 0.0f }?.let { brush ->
        val stroke = Stroke(
            width = vectorPath.strokeLineWidth,
            miter = vectorPath.strokeLineMiter,
            cap = vectorPath.strokeLineCap,
            join = vectorPath.strokeLineJoin,
        )
        drawPath(path, brush, vectorPath.strokeAlpha, stroke, tint)
    }
}
