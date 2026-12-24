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
package com.infomaniak.calendar.components.eventdetail.component.animatedicon

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.pow

/**
 * An icon morphing between two shapes when [isToggled] changes, while it squashes and tilts before bouncing back.
 *
 * @param iconPath The icon's outline in a 24 x 24 viewport, untoggled at a `progress` of 0 and toggled at 1. The morph
 * overshoots, so `progress` briefly goes beyond these bounds.
 * @param modifier Sizes the icon, [DefaultSize] unless it sets one, like an [androidx.compose.material3.Icon].
 */
@Composable
internal fun BouncyIcon(
    isToggled: Boolean,
    iconPath: (progress: Float) -> Path,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    lineWidth: Dp = 1.6.dp,
) {
    val progress by animateFloatAsState(if (isToggled) 1f else 0f, MorphSpring, label = "BouncyIconProgress")
    val scale = remember { Animatable(1f) }
    val rotation = remember { Animatable(0f) }
    val currentIsToggled by rememberUpdatedState(isToggled)

    LaunchedEffect(Unit) {
        snapshotFlow { currentIsToggled }.drop(1).collectLatest { toggled ->
            coroutineScope {
                launch {
                    scale.animateTo(0.88f, tween(durationMillis = 100, easing = FastOutSlowInEasing))
                    scale.animateTo(1f, BounceSpring)
                }
                launch {
                    rotation.animateTo(if (toggled) -7f else 7f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
                    rotation.animateTo(0f, BounceSpring)
                }
            }
        }
    }

    Canvas(
        modifier
            .size(DefaultSize)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                rotationZ = rotation.value
            },
    ) {
        val factor = size.minDimension / ViewportSize
        translate(center.x - ViewportSize / 2f * factor, center.y - ViewportSize / 2f * factor) {
            scale(factor, pivot = Offset.Zero) {
                val stroke = Stroke(lineWidth.toPx() / factor, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(iconPath(progress), tint, style = stroke)
            }
        }
    }
}

/** A spring settling in about [durationSeconds], overshooting more the higher its [bounce] (0 doesn't overshoot). */
private fun springOf(durationSeconds: Float, bounce: Float): SpringSpec<Float> {
    return spring(dampingRatio = 1f - bounce, stiffness = (2f * PI.toFloat() / durationSeconds).pow(2))
}

private const val ViewportSize = 24f
private val DefaultSize = ViewportSize.dp
private val MorphSpring = springOf(durationSeconds = 0.52f, bounce = 0.42f)
private val BounceSpring = springOf(durationSeconds = 0.5f, bounce = 0.3f)
