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
package com.infomaniak.calendar.components.wear

import kotlinx.serialization.json.Json

/**
 * The single JSON configuration used on both sides of the wire, plus typed encode/decode helpers so
 * neither consumer needs to depend on kotlinx.serialization directly.
 */
object WearProtocolJson {

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodePlanning(data: WearPlanningData): String = json.encodeToString(data)

    fun decodePlanning(raw: String): WearPlanningData = json.decodeFromString(raw)

    fun encodeDetail(detail: WearEventDetail): String = json.encodeToString(detail)

    fun decodeDetail(raw: String): WearEventDetail = json.decodeFromString(raw)
}
