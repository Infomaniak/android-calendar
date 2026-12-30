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
package com.infomaniak.calendar.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

fun <T : NavKey> NavBackStack<T>.replaceRoot(destination: T) {
    if (isEmpty()) {
        add(destination)
        return
    }

    this[lastIndex] = destination
    while (size > 1) removeAt(0)
}

fun <T : NavKey> NavBackStack<T>.popOrReplaceRoot(fallback: T) {
    if (size <= 1) replaceRoot(fallback) else removeLastOrNull()
}

fun NavBackStack<NavDestination>.popUntilCalendarView(fallback: NavDestination.CalendarView) {
    val calendarViewIndex = indexOfLast { it is NavDestination.CalendarView }
    if (calendarViewIndex == -1) replaceRoot(fallback) else subList(calendarViewIndex + 1, size).clear()
}

/** Closes every settings page at once, going back to what they were opened from, or to [fallback] if they're the root. */
fun NavBackStack<NavDestination>.leaveSettings(fallback: NavDestination) {
    when (val settingsIndex = indexOfFirst { it is NavDestination.Settings }) {
        -1 -> Unit // Already left
        0 -> replaceRoot(fallback) // Nothing below the settings to go back to
        else -> subList(settingsIndex, size).clear() // Settings opened from the drawer, above a calendar view
    }
}

fun <T : NavKey> NavBackStack<T>.addOnce(destination: T) {
    if (lastOrNull() != destination) add(destination)
}

/**
 * Pops [destination] only while it's still on top: a screen stays composed while it animates out, so a second callback reaching
 * it after the first pop must not pop what's below it.
 */
fun <T : NavKey> NavBackStack<T>.popOnce(destination: T, fallback: T) {
    if (lastOrNull() == destination) popOrReplaceRoot(fallback)
}

/** Opens [destination] in place of whatever is above [anchor], e.g. to replace the shown detail of a list/detail layout. */
fun <T : NavKey> NavBackStack<T>.replaceAbove(anchor: T, destination: T) {
    val anchorIndex = lastIndexOf(anchor)
    if (anchorIndex != -1) subList(anchorIndex + 1, size).clear()
    addOnce(destination)
}
