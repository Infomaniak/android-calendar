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
package com.infomaniak.calendar.components.foundation.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.DropdownMenuPopupPositionProvider
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.round
import com.infomaniak.calendar.components.foundation.models.QuickAction

/**
 * Opens a [QuickActionsMenuPopup] of [actions] around [content] when [content] calls the long click it is given.
 * With [anchorToPress], the menu is placed around the point last pressed in [content] rather than around all of it,
 * once something has been pressed.
 */
@Composable
fun <T : QuickAction> QuickActionsBox(
    actions: List<T>,
    onActionClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    menuModifier: Modifier = Modifier,
    anchorToPress: Boolean = false,
    popupPositionProvider: DropdownMenuPopupPositionProvider =
        MenuDefaults.rememberDropdownMenuPopupPositionProvider(MenuAnchorPosition.Below),
    content: @Composable (onLongClick: (() -> Unit)?) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var pressPosition by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = modifier.then(if (anchorToPress) Modifier.onEachPress { pressPosition = it } else Modifier),
        propagateMinConstraints = true,
    ) {
        content({ expanded = true }.takeIf { actions.isNotEmpty() })

        Box(
            modifier = Modifier
                .matchParentSize()
                .anchoredAt(pressPosition),
        ) {
            QuickActionsMenuPopup(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                actions = actions,
                onActionClick = onActionClick,
                modifier = menuModifier,
                popupPositionProvider = popupPositionProvider,
            )
        }
    }
}

/** Shrinks the menu's anchor to the given [position], or keeps the whole box when no press is known. */
private fun Modifier.anchoredAt(position: Offset?): Modifier = if (position == null) {
    this
} else {
    wrapContentSize(AbsoluteAlignment.TopLeft, unbounded = true).absoluteOffset { position.round() }
}

private fun Modifier.onEachPress(onPress: (Offset) -> Unit): Modifier = pointerInput(onPress) {
    // Reads the press even once consumed, in case the content's clickable consumes it before it reaches this box.
    awaitEachGesture { onPress(awaitFirstDown(requireUnconsumed = false).position) }
}

@Preview
@Composable
private fun QuickActionsBoxPreview() {
    MaterialTheme {
        Surface {
            QuickActionsBox(actions = PreviewQuickAction.entries, onActionClick = {}) { onLongClick ->
                SegmentedListItemClickable(
                    onClick = {},
                    onLongClick = onLongClick,
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                    content = { Text("Long press me") },
                )
            }
        }
    }
}
