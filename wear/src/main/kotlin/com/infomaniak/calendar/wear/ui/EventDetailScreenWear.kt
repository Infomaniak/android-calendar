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
package com.infomaniak.calendar.wear.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.infomaniak.calendar.components.wear.eventdetail.EventDetailWear
import com.infomaniak.calendar.wear.R
import com.infomaniak.calendar.wear.planning.toPartialDetail
import com.infomaniak.calendar.wear.sync.WearDataRepository

/**
 * The event detail screen: shows the tapped planning row optimistically, then swaps in the full
 * detail when the phone answers — or an explicit "unavailable" state when the occurrence is gone
 * (e.g. deleted on the phone since the last planning push).
 */
@Composable
fun EventDetailScreenWear(repository: WearDataRepository, modifier: Modifier = Modifier) {
    val detailState by repository.detailState.collectAsState()

    when (val state = detailState) {
        is WearDataRepository.DetailState.Loading -> EventDetailWear(
            detail = state.event.toPartialDetail(),
            modifier = modifier,
        )

        is WearDataRepository.DetailState.Loaded -> EventDetailWear(detail = state.detail, modifier = modifier)

        WearDataRepository.DetailState.Idle -> Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        WearDataRepository.DetailState.Unavailable -> Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.eventDetailUnavailableLabel),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
