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
package com.infomaniak.calendar.utils

import com.infomaniak.calendar.components.foundation.models.LocationUi
import com.infomaniak.multiplatform_calendar.bookable_resources.domain.model.BookableResourceUuid
import com.infomaniak.multiplatform_calendar.core.domain.model.event.EventSummary
import com.infomaniak.multiplatform_calendar.core.domain.model.event.Location

fun Location.toLocationUi(): LocationUi? = when (this) {
    is Location.Place -> toPlaceUi()
    is Location.BookableRoom -> resource?.let {
        LocationUi.Room(
            id = it.uuid.value,
            name = it.name,
            seats = it.capacity,
            floor = it.floor,
            address = it.location,
            availability = null,
        )
    }
}

/** Searched as the event detail does, only for a place: a bookable room isn't found by its name. */
fun EventSummary.mapsQuery(): String? {
    val place = location?.takeIf { hasPlace && it.isNotBlank() } ?: return null
    return Location.Place(place).toLocationUi()?.mapsQuery
}

/** [current] is only read for a room unknown locally: the form can't show it, so saving would otherwise drop its booking. */
fun LocationUi?.toLocation(current: Location?): Location? = when (this) {
    is LocationUi.Place -> Location.Place(toLocationText())
    is LocationUi.Room -> Location.BookableRoom(BookableResourceUuid(id), resource = null)
    null -> current.takeIf { it is Location.BookableRoom && it.resource == null }
}

// TODO: Wait for the KMP decision on how a place's name and address are stored, it only holds the `LOCATION` text for now
private fun Location.Place.toPlaceUi(): LocationUi.Place {
    val lines = text.lines()
    return LocationUi.Place(name = lines.first(), address = lines.drop(1).joinToString("\n").ifBlank { null })
}

// TODO: Wait for the KMP decision on how a place's name and address are stored, it only holds the `LOCATION` text for now
private fun LocationUi.Place.toLocationText(): String = listOfNotNull(name, address).joinToString("\n")
