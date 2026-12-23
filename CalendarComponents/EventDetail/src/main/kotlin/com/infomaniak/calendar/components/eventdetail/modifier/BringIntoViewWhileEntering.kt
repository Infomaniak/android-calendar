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
package com.infomaniak.calendar.components.eventdetail.modifier

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.launch

/**
 * Scrolls along as the content expands, so it ends up entirely in view, above the system bars and the keyboard.
 *
 * A single request would stop at the end of the scrollable content, which is still growing with the expansion, so one is
 * made on every frame until the content is fully shown.
 */
@Composable
context(animatedVisibilityScope: AnimatedVisibilityScope)
fun Modifier.bringIntoViewWhileEntering(insets: WindowInsets = WindowInsets.safeDrawing): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    var size by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(Unit) {
        if (animatedVisibilityScope.transition.currentState == EnterExitState.Visible) return@LaunchedEffect // Shown from the start, nothing opened.
        while (animatedVisibilityScope.transition.targetState == EnterExitState.Visible) {
            // The scrolling container goes under the system bars, so the area below the content they cover is requested too.
            val area = Rect(0f, 0f, size.width.toFloat(), size.height.toFloat() + insets.getBottom(density))
            launch { requester.bringIntoView(area) }
            if (animatedVisibilityScope.transition.currentState == EnterExitState.Visible) break
            withFrameNanos {}
        }
    }

    return onSizeChanged { size = it }
        .bringIntoViewRequester(requester)
}
