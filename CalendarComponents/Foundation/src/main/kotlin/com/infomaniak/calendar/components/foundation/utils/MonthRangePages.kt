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
package com.infomaniak.calendar.components.foundation.utils

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.YearMonth
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.plus

/** How many pages a pager showing one month of this range per page holds, both ends included. */
val ClosedRange<YearMonth>.monthCount: Int get() = start.monthsUntil(endInclusive) + 1

/** The page showing [month] in a pager paging through this range one month at a time. */
fun ClosedRange<YearMonth>.pageOf(month: YearMonth): Int = start.monthsUntil(month)

/** The month shown on [page] in a pager paging through this range one month at a time. */
fun ClosedRange<YearMonth>.monthAt(page: Int): YearMonth = start.plus(page, DateTimeUnit.MONTH)
