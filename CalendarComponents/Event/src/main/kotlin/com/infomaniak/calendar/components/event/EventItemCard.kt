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

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.event.component.cardStripes
import com.infomaniak.calendar.components.foundation.preview.LocalEventColorsUiFactory
import com.infomaniak.designsystem.core.theme.EsdsTheme

@Composable
fun EventItemCard(
    status: EventItemStatus,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    contentPadding: PaddingValues = EventItemCardDefaults.ContentPadding,
    shape: EventItemCardShape = EventItemCardDefaults.Shape,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardShape = shape.shape()

    val clickModifier = when {
        onClick == null -> Modifier
        else -> Modifier
            .clip(cardShape)
            .combinedClickable(
                onClick = onClick,
                onClickLabel = onClickLabel,
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel,
                role = Role.Button,
            )
    }

    // Handles clicks on the root, where the semantics of the given modifier merge with the click's. Otherwise, a long
    // click action set by that modifier, like a holdable card's, sits on its own element that TalkBack doesn't focus.
    Box(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .then(clickModifier),
        propagateMinConstraints = true,
    ) {
        Card(
            colors = status.cardColors(),
            border = status.cardBorder(),
            shape = cardShape,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .cardStripes(status)
                    .padding(contentPadding),
                content = content,
            )
        }

        AccentBar(
            color = status.eventColors.calendarSourceColor,
            shape = cardShape,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

object EventItemCardDefaults {
    val HorizontalPaddingValue: Dp @Composable get() = EsdsTheme.spacing.lg
    val VerticalPaddingValue: Dp @Composable get() = EsdsTheme.spacing.md

    val ContentPadding: PaddingValues
        @Composable get() = PaddingValues(horizontal = HorizontalPaddingValue, vertical = VerticalPaddingValue)

    val Shape = EventItemCardShape.Rounded
}

enum class EventItemCardShape(val shape: @Composable () -> Shape) {
    Rounded({ MaterialTheme.shapes.small }), // Every use in the app apart from exceptions
    Squared({ MaterialTheme.shapes.extraSmall }), // For small events only, right now only used by the month
}

@Preview
@Composable
private fun EventItemCardPreview() {
    val status = EventItemStatus.Default(LocalEventColorsUiFactory.current.create(0x0))

    MaterialTheme {
        Surface {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EventItemCard(
                    status = status,
                    onClick = {},
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Column {
                        Text(text = "Event Title", style = MaterialTheme.typography.titleMedium)
                        Text(text = "Event Details", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                EventItemCard(
                    status = status,
                    onClick = {},
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = EventItemCardShape.Squared,
                ) {
                    Text(text = "Event Title", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
