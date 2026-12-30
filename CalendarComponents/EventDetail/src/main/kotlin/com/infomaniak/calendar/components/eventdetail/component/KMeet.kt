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
package com.infomaniak.calendar.components.eventdetail.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.eventdetail.component.items.ItemIcon
import com.infomaniak.calendar.components.eventdetail.detail.component.CompactTextField
import com.infomaniak.calendar.components.eventdetail.form.KMeetUrlState
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Cross
import com.infomaniak.designsystem.icons.symbols.ProductKmeet
import com.infomaniak.designsystem.icons.symbols.Share
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import com.infomaniak.core.common.R as RCommon

@Composable
internal fun KMeet(
    onJoin: () -> Unit,
    onShare: () -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        content = { Text(stringResource(id = R.string.kMeetMeeting)) },
        leadingContent = { KMeetIcon() },
        shapes = shapes,
        colors = CustomColors.EventFormItemColors,
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EsdsTheme.spacing.xl),
            ) {
                Button(onClick = onJoin) {
                    Text(stringResource(R.string.buttonJoin))
                }

                ShareButton(onClick = onShare)
            }
        },
        modifier = modifier,
    )
}

private val LOADING_INDICATOR_DELAY = 600.milliseconds

@Composable
internal fun KMeetEditable(
    state: () -> KMeetUrlState,
    isUrlInvalid: () -> Boolean,
    shapes: ListItemShapes,
    onGenerateKMeetUrl: () -> Unit,
    onClearKMeetUrl: () -> Unit,
    modifier: Modifier = Modifier,
    loadingIndicatorDelay: Duration = LOADING_INDICATOR_DELAY,
) {
    val text = stringResource(R.string.kMeetMeeting)
    val kMeetUrlState = state()
    val showLoadingIndicator by produceState(initialValue = false) {
        snapshotFlow { state() == KMeetUrlState.Loading }.collectLatest { isLoading ->
            value = false
            if (isLoading) {
                delay(loadingIndicatorDelay)
                value = true
            }
        }
    }

    SegmentedListItem(
        colors = CustomColors.EventFormItemColors,
        onClick = {
            if (kMeetUrlState == KMeetUrlState.Empty) {
                onGenerateKMeetUrl()
            }
        },
        content = {
            if (kMeetUrlState is KMeetUrlState.Filled) {
                KMeetTextField(
                    state = kMeetUrlState.textFieldState,
                    isInvalidLink = isUrlInvalid(),
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                ) {
                    Text(
                        text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = CustomColors.PlaceholderColor,
                    )
                }
            }
        },
        modifier = modifier,
        shapes = shapes,
        leadingContent = { KMeetIcon() },
        trailingContent = {
            if (showLoadingIndicator) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                )
            } else if (kMeetUrlState is KMeetUrlState.Filled) {
                IconButton(
                    onClick = onClearKMeetUrl,
                ) {
                    Icon(
                        EsdsIcons.Cross.Small,
                        contentDescription = stringResource(RCommon.string.contentDescriptionClear),
                    )
                }
            }
        },
    )
}

@Composable
private fun TrailingButtonIcon(imageVector: ImageVector, contentDescription: String, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Icon(imageVector, contentDescription = contentDescription)
    }
}

@Composable
private fun KMeetTextField(
    state: TextFieldState,
    isInvalidLink: Boolean,
    modifier: Modifier = Modifier,
) {
    CompactTextField(
        state = state,
        modifier = modifier,
        placeholder = {
            Text(text = stringResource(R.string.kMeetMeeting), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        isError = isInvalidLink,
        lineLimits = TextFieldLineLimits.SingleLine,
        errorText = {
            if (isInvalidLink) {
                Text(text = stringResource(R.string.invalidLinkError), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
    )
}

@Composable
private fun KMeetIcon() {
    ItemIcon(EsdsIcons.ProductKmeet)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareButton(onClick: () -> Unit) {
    val contentDescription = stringResource(R.string.shareLabel)

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        state = rememberTooltipState(),
        tooltip = { PlainTooltip { Text(contentDescription) } },
    ) {
        TrailingButtonIcon(EsdsIcons.Share.Small, contentDescription = contentDescription, onClick = onClick)
    }
}

@Preview
@Composable
private fun PreviewKMeet() {
    MaterialTheme {
        Surface {
            KMeet(onJoin = {}, onShare = {}, shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1))
        }
    }
}

@Preview
@Composable
private fun PreviewKMeetTextField() {
    MaterialTheme {
        Surface {
            KMeetEditable(
                state = { KMeetUrlState.Empty },
                isUrlInvalid = { false },
                onGenerateKMeetUrl = {},
                onClearKMeetUrl = {},
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}

@Preview
@Composable
private fun PreviewKMeetTextFieldLoading() {
    MaterialTheme {
        Surface {
            KMeetEditable(
                state = { KMeetUrlState.Loading },
                isUrlInvalid = { false },
                loadingIndicatorDelay = Duration.ZERO,
                onGenerateKMeetUrl = {},
                onClearKMeetUrl = {},
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}

@Preview
@Composable
private fun PreviewKMeetTextFieldWithUrl() {
    MaterialTheme {
        Surface {
            KMeetEditable(
                state = { KMeetUrlState.Filled(TextFieldState("https://kmeet.infomaniak.com/uid")) },
                isUrlInvalid = { false },
                onGenerateKMeetUrl = {},
                onClearKMeetUrl = {},
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}

@Preview
@Composable
private fun PreviewKMeetTextFieldWithInvalidUrl() {
    MaterialTheme {
        Surface {
            KMeetEditable(
                state = { KMeetUrlState.Filled(TextFieldState("https://meet.example.com/uid")) },
                isUrlInvalid = { true },
                onGenerateKMeetUrl = {},
                onClearKMeetUrl = {},
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            )
        }
    }
}
