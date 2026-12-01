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
package com.infomaniak.calendar.components.event

import androidx.collection.intListOf
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuPopupPositionProvider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.infomaniak.calendar.components.event.highlight.HighlightedEventOverlay
import com.infomaniak.calendar.components.foundation.component.QuickActionsBox
import com.infomaniak.calendar.components.foundation.component.QuickActionsMenuPopup
import com.infomaniak.designsystem.core.theme.EsdsTheme

/**
 * Opens the event quick actions menu above [content] when [content] calls the long click it is given.
 * Used by the Planning view where it's static.
 */
@Composable
fun EventQuickActionsBox(
    canEdit: Boolean,
    onQuickActionClick: (EventQuickAction) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ((onLongClick: (() -> Unit)?) -> Unit),
) {
    QuickActionsBox(
        actions = eventQuickActions(canEdit),
        onActionClick = onQuickActionClick,
        modifier = modifier,
        menuModifier = eventMenuModifier(),
        popupPositionProvider = rememberEventMenuPositionProvider(),
        content = content,
    )
}

/**
 * Shows the event quick actions menu above its parent layout, the way [EventQuickActionsBox] opens it.
 * Used by the [HighlightedEventOverlay] that moves around the screen.
 */
@Composable
internal fun EventQuickActionsMenuPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    canEdit: Boolean,
    onQuickActionClick: (EventQuickAction) -> Unit,
) {
    QuickActionsMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        actions = eventQuickActions(canEdit),
        onActionClick = onQuickActionClick,
        modifier = eventMenuModifier(),
        popupPositionProvider = rememberEventMenuPositionProvider(),
    )
}

private fun eventQuickActions(canEdit: Boolean) = listOfNotNull(
    EventQuickAction.Duplicate,
    EventQuickAction.Delete.takeIf { canEdit },
)

@Composable
private fun eventMenuModifier(): Modifier = Modifier.padding(bottom = EsdsTheme.spacing.md)

@Composable
private fun rememberEventMenuPositionProvider(): DropdownMenuPopupPositionProvider {
    return MenuDefaults.rememberDropdownMenuPopupPositionProvider(AboveEndAligned)
}

// Candidates are window coordinates, the first one fitting in the window wins
private val AboveEndAligned = MenuAnchorPosition.Custom(
    // Offers only the end-aligned position, which the menu shifts back inside the window when it overflows. Otherwise, the
    // menu flips to the card's start while the unfolding card's end crosses the window's margin.
    xCandidates = {
        intListOf(if (layoutDirection == LayoutDirection.Ltr) anchorBounds.right - menuSize.width else anchorBounds.left)
    },
    yCandidates = { intListOf(anchorBounds.top - menuSize.height, anchorBounds.bottom) },
)

@Preview
@Composable
private fun EventQuickActionsPreview() {
    MaterialTheme {
        Surface {
            EventQuickActionsBox(
                canEdit = true,
                onQuickActionClick = {},
                content = { ListItem { Text("Hello") } },
            )
        }
    }
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Surface {
            Box {
                ListItem { Text("Hello") }
                EventQuickActionsMenuPopup(expanded = true, onDismissRequest = {}, canEdit = false, onQuickActionClick = {})
            }
        }
    }
}
