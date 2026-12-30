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
package com.infomaniak.calendar.ui.screen.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.infomaniak.calendar.ui.screen.settings.components.SettingItemsDefault
import com.infomaniak.calendar.ui.screen.settings.components.SettingShape
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.calendar.ui.theme.CustomColors
import com.infomaniak.core.auth.models.user.User
import com.infomaniak.core.avatar.components.Avatar
import com.infomaniak.core.avatar.models.AvatarType
import com.infomaniak.core.ui.compose.preview.previewparameter.dummyUserOf
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.ChevronRight

@Composable
fun AccountItem(
    user: User,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    if (onClick != null) {
        AccountClickableItem(user = user, shapes = shapes, onClick = onClick, modifier = modifier)
    } else {
        AccountInformationItem(user = user, shapes = shapes, modifier = modifier)
    }
}

@Composable
fun AccountClickableItem(
    user: User,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        colors = SettingItemsDefault.colors(),
        leadingContent = { AccountAvatar(user) },
        supportingContent = { AccountEmail(user) },
        trailingContent = { Icon(imageVector = EsdsIcons.ChevronRight.Small, contentDescription = null) },
        content = { AccountName(user) },
    )
}

@Composable
fun AccountInformationItem(
    user: User,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    containerColor: Color = CustomColors.SettingItemColors.containerColor,
) {
    Surface(
        shape = shapes.shape,
        color = containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = { AccountAvatar(user) },
            supportingContent = { AccountEmail(user) },
            content = { AccountName(user) },
        )
    }
}

@Composable
fun AccountAvatar(user: User, modifier: Modifier = Modifier) {
    Avatar(avatarType = AvatarType.fromUser(user), modifier = modifier.size(EsdsTheme.icon.sizeXl))
}

@Composable
fun AccountName(user: User, modifier: Modifier = Modifier) {
    Text(
        text = user.displayName.toString(),
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun AccountEmail(user: User, modifier: Modifier = Modifier) {
    Text(
        text = user.email,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@PreviewLightDark
@Composable
private fun AccountItemsPreview() {
    CalendarThemeForPreview {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier.padding(EsdsTheme.spacing.md),
            ) {
                AccountItem(user = dummyUserOf(1, "John", "Doe"), shapes = SettingShape.Single)
                AccountItem(user = dummyUserOf(2, "Jane", "Doe"), shapes = SettingShape.First, onClick = {})
                AccountItem(user = dummyUserOf(3, "Team", "Studio"), shapes = SettingShape.Last, onClick = {})
            }
        }
    }
}
