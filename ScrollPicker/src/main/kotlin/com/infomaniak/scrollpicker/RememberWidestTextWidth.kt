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

import android.content.res.Resources
import android.icu.text.PluralRules
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale

/**
 * Measures [texts] once per label/style/density change and returns the widest width in either style.
 *
 * The caller owns any deduplication and padding. Replacing the text list signals that it changed.
 */
@Composable
fun rememberWidestTextWidth(
    texts: List<String>,
    textStyle: TextStyle,
    secondaryTextStyle: TextStyle = textStyle,
): Dp {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    return remember(texts, textStyle, secondaryTextStyle, density, textMeasurer) {
        with(density) {
            texts.maxOfOrNull { text ->
                val width = textMeasurer.measure(text, textStyle, skipCache = true).size.width
                if (secondaryTextStyle == textStyle) {
                    width
                } else {
                    maxOf(width, textMeasurer.measure(text, secondaryTextStyle, skipCache = true).size.width)
                }
            }?.toDp() ?: 0.dp
        }
    }
}

internal fun Resources.allPluralForms(
    entries: List<ScrollPickerUnitLabelProvider>,
    range: IntRange,
    locale: Locale,
): List<String> {
    val representativeQuantities = range.representativesForPlural(locale)

    return buildSet(capacity = entries.size * representativeQuantities.size) {
        entries.forEach { entry ->
            representativeQuantities.forEach { quantity -> add(entry.getLabel(this@allPluralForms, quantity)) }
        }
    }.toList()
}


internal fun IntRange.representativesFor(categoryCount: Int, categoryOf: (Int) -> String): List<Int> {
    val categories = mutableSetOf<String>()
    val representatives = mutableListOf<Int>()
    for (quantity in this) {
        if (categories.add(categoryOf(quantity))) {
            representatives += quantity
            if (categories.size == categoryCount) break
        }
    }
    return representatives
}

private fun IntRange.representativesForPlural(locale: Locale): List<Int> {
    val pluralRules = PluralRules.forLocale(locale)
    return representativesFor(pluralRules.keywords.size) {
        pluralRules.select(it.toDouble())
    }
}

interface ScrollPickerUnitLabelProvider {
    fun getLabel(resources: Resources, unitQuantity: Int): String
}
