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
package com.infomaniak.calendar.components.foundation.utils.timeFormatter

import androidx.compose.runtime.Composable
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toJavaLocalDate
import java.time.format.TextStyle
import java.util.Locale

private const val FULL_DATE_SKELETON = "EEEEdMMMM"
private const val FULL_DATE_WITH_YEAR_SKELETON = "yEEEEdMMMM"
private const val SHORT_DATE_SKELETON = "dMMM"
private const val SHORT_DATE_WITH_YEAR_SKELETON = "ydMMM"
private const val SHORT_DATE_WITH_DAY_NAME_SKELETON = "EEEdMMM"

private const val SHORT_DAY_NAME_PATTERN = "EEE"
private const val DAY_WITH_SHORT_MONTH_PATTERN = "EEEE - d MMM"
private const val SHORT_DATE_WITH_YEAR_PATTERN = "d MMM y"

//region Exposed formatting methods
/** `W` */
@Composable
fun DayOfWeek.formatNarrowDayName(): String = toJavaDayOfWeek().getDisplayName(TextStyle.NARROW_STANDALONE, currentLocale())

/** `Wednesday` */
@Composable
fun DayOfWeek.formatFullDayName(): String {
    val locale = currentLocale()
    return toJavaDayOfWeek().getDisplayName(TextStyle.FULL_STANDALONE, locale).titlecaseFirstChar(locale)
}

/** `Wed` */
@Composable
fun LocalDate.formatShortDayName(locale: Locale = currentLocale()): String {
    return toJavaLocalDate().format(fixedFormatter(SHORT_DAY_NAME_PATTERN, locale))
}

/** `WED` */
@Composable
fun LocalDate.formatShortDayNameUppercase(): String = currentLocale().let { formatShortDayName(it).uppercase(it) }

/** `Wednesday - 20 May`, keeping the day view header's own layout in every language. */
@Composable
fun LocalDate.formatDayWithShortMonth(): String {
    val locale = currentLocale()

    return toJavaLocalDate().format(fixedFormatter(DAY_WITH_SHORT_MONTH_PATTERN, locale)).titlecaseFirstChar(locale)
}

/** `Wednesday, May 20, 2026`, for labels that have to stand on their own such as content descriptions. */
@Composable
fun LocalDate.formatFullDateWithYear(): String = formatFullDateWithYear(currentLocale())

/** `Wednesday, May 20, 2026`, outside of Compose too, e.g. a widget's content description. */
fun LocalDate.formatFullDateWithYear(locale: Locale): String = format(FULL_DATE_WITH_YEAR_SKELETON, locale)

/** `Wed, Dec 23`, outside of Compose too, e.g. in a widget. */
fun LocalDate.formatShortDateWithDayName(locale: Locale): String = format(SHORT_DATE_WITH_DAY_NAME_SKELETON, locale)

/** `Mon`, `Lun`: the abbreviated day name standing on its own, e.g. as a heading, outside of Compose too. */
fun LocalDate.formatStandaloneShortDayName(locale: Locale): String {
    return toJavaLocalDate().dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, locale).asStandaloneAbbreviation(locale)
}

/** `Dec`, `Déc`: the abbreviated month name standing on its own, e.g. as a heading, outside of Compose too. */
fun LocalDate.formatStandaloneShortMonthName(locale: Locale): String {
    return toJavaLocalDate().month.getDisplayName(TextStyle.SHORT_STANDALONE, locale).asStandaloneAbbreviation(locale)
}

/** `21 Dec 2026`, keeping this layout without any comma in every language. */
@Composable
fun LocalDate.formatShortDateWithYear(): String {
    return toJavaLocalDate().format(fixedFormatter(SHORT_DATE_WITH_YEAR_PATTERN, currentLocale()))
}
//endregion

//region Underlying testable logic
internal fun LocalDate.formatFullDate(locale: Locale, currentYear: Int): String {
    return format(if (year == currentYear) FULL_DATE_SKELETON else FULL_DATE_WITH_YEAR_SKELETON, locale)
}

/** `Nov 20`, or `Nov 20, 2027` outside of [currentYear]. */
internal fun LocalDate.formatShortDate(locale: Locale, currentYear: Int): String {
    return format(if (year == currentYear) SHORT_DATE_SKELETON else SHORT_DATE_WITH_YEAR_SKELETON, locale)
}

internal fun LocalDate.format(skeleton: String, locale: Locale): String {
    return toJavaLocalDate().format(localizedFormatter(skeleton, locale)).titlecaseFirstChar(locale)
}

// Standing alone as a heading, the word is capitalized and drops the dot some languages abbreviate with (`déc.`).
private fun String.asStandaloneAbbreviation(locale: Locale): String = removeSuffix(".").titlecaseFirstChar(locale)
//endregion
