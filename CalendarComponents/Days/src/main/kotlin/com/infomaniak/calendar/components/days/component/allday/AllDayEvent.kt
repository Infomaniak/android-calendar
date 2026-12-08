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
package com.infomaniak.calendar.components.days.component.allday

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import com.infomaniak.calendar.components.event.EventItem
import com.infomaniak.calendar.components.event.hold.EventHoldState
import com.infomaniak.calendar.components.event.hold.holdable
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi

/**
 * An all-day event's chip, its label [labelOffset] pixels from the start edge if given. With a [holdState], a long press holds it up to drag it, [holdKey]
 * telling apart the chips of an event shown more than once.
 */
@Composable
internal fun AllDayEvent(
    event: EventSummaryUi.Normal,
    onClick: () -> Unit,
    holdState: EventHoldState?,
    modifier: Modifier = Modifier,
    textOverflow: TextOverflow = TextOverflow.Ellipsis,
    holdKey: Any = event,
    labelOffset: (() -> Int)? = null,
) {
    EventItem(
        event = event,
        onClick = onClick,
        allDayTextOverflow = textOverflow,
        accentBarOffset = labelOffset?.let { { it().coerceAtLeast(0) } },
        allDayContentModifier = labelOffset?.let { Modifier.shiftedLabel(it) } ?: Modifier,
        modifier = modifier.then(
            holdState?.let {
                Modifier.holdable(it, event, key = holdKey) { draggedModifier ->
                    EventItem(event = event, onClick = {}, allDayTextOverflow = textOverflow, modifier = draggedModifier)
                }
            } ?: Modifier,
        ),
    )
}

/**
 * Places the content [offset] pixels from the start, read as it is placed so that it follows the chip in the same frame.
 * What goes past the end is cut by the chip.
 */
private fun Modifier.shiftedLabel(offset: () -> Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(constraints.maxWidth, placeable.height) {
        placeable.placeRelative(offset().coerceIn(0, constraints.maxWidth), 0)
    }
}
