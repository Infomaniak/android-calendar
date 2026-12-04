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

import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlinx.serialization.json.Json

/**
 * The single JSON configuration used on both sides of the wire, plus typed encode/decode helpers so
 * neither consumer needs to depend on kotlinx.serialization directly.
 */
object WearProtocolJson {

    private const val GZIP_FIRST_MAGIC_BYTE = 0x1F
    private const val GZIP_SECOND_MAGIC_BYTE = 0x8B.toByte()

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodePlanning(data: WearPlanningData): String = json.encodeToString(data)

    fun decodePlanning(raw: String): WearPlanningData = json.decodeFromString(raw)

    /**
     * Gzips [raw]. The planning DataItem grows past the ~100 KB DataItem cap on busy calendars
     * (`DATA_ITEM_TOO_LARGE`); the repetitive JSON compresses by an order of magnitude.
     */
    fun gzip(raw: ByteArray): ByteArray {
        val buffer = ByteArrayOutputStream(raw.size / 2)
        GZIPOutputStream(buffer).use { stream -> stream.write(raw) }
        return buffer.toByteArray()
    }

    /** Inverse of [gzip]. */
    fun gunzip(bytes: ByteArray): ByteArray = GZIPInputStream(bytes.inputStream()).use { it.readBytes() }

    /**
     * Decodes the planning from raw DataItem bytes, un-gzipping compressed payloads while still
     * accepting the plain JSON of items persisted by older phone builds (sniffed on the gzip magic
     * bytes: plain JSON starts with `{`, gzip with `1F 8B`).
     */
    fun decodePlanningBytes(bytes: ByteArray): WearPlanningData {
        val raw = if (bytes.size >= 2 && bytes[0] == GZIP_FIRST_MAGIC_BYTE.toByte() && bytes[1] == GZIP_SECOND_MAGIC_BYTE) {
            gunzip(bytes)
        } else {
            bytes
        }
        return json.decodeFromString(raw.decodeToString())
    }

    fun encodeDetail(detail: WearEventDetail): String = json.encodeToString(detail)

    fun decodeDetail(raw: String): WearEventDetail = json.decodeFromString(raw)
}
