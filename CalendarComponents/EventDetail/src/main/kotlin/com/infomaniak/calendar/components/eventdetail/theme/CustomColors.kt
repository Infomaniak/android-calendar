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
package com.infomaniak.calendar.components.eventdetail.theme

import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.infomaniak.calendar.components.foundation.theme.ComponentColors
import com.infomaniak.designsystem.core.theme.EsdsTheme

internal object CustomColors {
    val EventFormItemContainerColor @Composable get() = ComponentColors.SegmentedItemColor

    val EventFormItemColors @Composable get() = ListItemDefaults.segmentedColors(containerColor = EventFormItemContainerColor)

    val PlaceholderColor @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = EsdsTheme.opacity.strong)
}
