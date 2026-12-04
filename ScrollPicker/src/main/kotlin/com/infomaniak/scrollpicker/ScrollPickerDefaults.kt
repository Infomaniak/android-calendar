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
package com.infomaniak.scrollpicker

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infomaniak.designsystem.core.theme.EsdsTheme

object ScrollPickerDefaults {

    val ItemHeight: Dp = 48.dp

    val MinWheelWidth: Dp = 110.dp

    val textStyle: TextStyle
        @Composable get() = MaterialTheme.typography.headlineMediumEmphasized

    val inactiveTextStyle: TextStyle
        @Composable get() = textStyle.copy(fontWeight = FontWeight.Normal)

    /**
     * "inactive" refers to text that's outside the center row.
     */
    @Composable
    fun colors(
        textColor: Color = MaterialTheme.colorScheme.onSurface,
        inactiveTextColor: Color = textColor.copy(alpha = InactiveAlpha),
        pressedTextColor: Color = MaterialTheme.colorScheme.primary,
        inactivePressedTextColor: Color = pressedTextColor.copy(alpha = InactiveAlpha),
        disabledTextColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA),
        cursorColor: Color = MaterialTheme.colorScheme.primary,
    ): ScrollPickerColors = ScrollPickerColors(
        textColor = textColor,
        inactiveTextColor = inactiveTextColor,
        pressedTextColor = pressedTextColor,
        inactivePressedTextColor = inactivePressedTextColor,
        disabledTextColor = disabledTextColor,
        cursorColor = cursorColor,
    )

    internal fun List<String>.indexOfMatchingLabel(text: String): Int? {
        if (text.isEmpty()) return null

        val exactMatch = indices.singleOrNull { get(it).equals(text, ignoreCase = true) }
        return exactMatch ?: indices.singleOrNull { get(it).startsWith(text, ignoreCase = true) }
    }

    internal fun List<String>.isAmbiguousInput(text: String): Boolean {
        return text.isNotEmpty() && count { it.startsWith(text, ignoreCase = true) } > 1
    }

    val InactiveAlpha @Composable get() = EsdsTheme.opacity.medium
    private const val DISABLED_ALPHA = 0.38f
}
