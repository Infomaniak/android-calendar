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
import androidx.annotation.PluralsRes

/** Lists every label [units] can show, each unit labelling one quantity per plural category reachable in its range. */
internal fun Resources.allPluralForms(units: List<ScrollPickerUnitLabelProvider>): List<String> {
    val quantitiesByRange = mutableMapOf<IntRange, List<Int>>()

    return buildSet {
        units.forEach { unit ->
            val quantities = quantitiesByRange.getOrPut(unit.quantityRange) { pluralRepresentativesIn(unit.quantityRange) }
            quantities.forEach { quantity -> add(unit.getLabel(this@allPluralForms, quantity)) }
        }
    }.toList()
}

/** Lists every form the plural [id] takes over [quantityRange], one per plural category reachable in it. */
fun Resources.allPluralForms(@PluralsRes id: Int, quantityRange: IntRange): List<String> {
    return pluralRepresentativesIn(quantityRange).map { quantity -> getQuantityString(id, quantity) }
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

private fun Resources.pluralRepresentativesIn(range: IntRange): List<Int> {
    val pluralRules = PluralRules.forLocale(configuration.locales[0])
    // Counts only the categories some integer selects. Otherwise, the scan never finds Polish's "other", which only
    // fractions select, and goes through every quantity of the range.
    val integerCategoryCount = pluralRules.keywords.count { pluralRules.getSamples(it).isNotEmpty() }
    return range.representativesFor(integerCategoryCount) { pluralRules.select(it.toDouble()) }
}

interface ScrollPickerUnitLabelProvider {
    val quantityRange: IntRange

    fun getLabel(resources: Resources, unitQuantity: Int): String
}
