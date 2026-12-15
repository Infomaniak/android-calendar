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
package com.infomaniak.calendar.ui.screen.eventDetail.detail

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.infomaniak.calendar.components.eventdetail.detail.EventDetail
import com.infomaniak.calendar.components.eventdetail.detail.component.ParticipationStatusButtonsToolbar
import com.infomaniak.calendar.components.eventdetail.preview.previewEventDetailUi
import com.infomaniak.calendar.components.foundation.models.ParticipationStatus
import com.infomaniak.calendar.ui.component.topAppBar.TopAppBarButtons
import com.infomaniak.calendar.ui.modifier.LocalSharedTransitionScope
import com.infomaniak.calendar.ui.screen.eventDetail.EventDetailSharedDataViewModel
import com.infomaniak.calendar.ui.screen.eventDetail.EventDetailUiState
import com.infomaniak.calendar.ui.screen.eventDetail.delete.DeleteEventDialog
import com.infomaniak.calendar.ui.screen.eventDetail.model.EditAttendeesConfig
import com.infomaniak.calendar.ui.screen.eventDetail.scope.RecurrentEventScope
import com.infomaniak.calendar.ui.screen.eventDetail.scope.RecurrentEventThisOrAllEventsScope
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.calendar.ui.theme.Dimens
import com.infomaniak.calendar.utils.nestedScrollToolbar
import com.infomaniak.calendar.utils.rememberFloatingToolbarExitScrollBehavior
import com.infomaniak.core.common.extensions.safeStartActivity
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId

@Composable
fun EventDetailScreen(
    occurrenceId: OccurrenceId,
    goBack: () -> Unit,
    goToEdit: () -> Unit,
    goToEventAttendees: (EditAttendeesConfig) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EventDetailViewModel = viewModel(),
    eventDetailSharedDataViewModel: EventDetailSharedDataViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by eventDetailSharedDataViewModel.eventDetailUi.collectAsStateWithLifecycle()
    val participationStatus by viewModel.participationStatus.collectAsStateWithLifecycle()

    LaunchedEffect(occurrenceId) {
        eventDetailSharedDataViewModel.setOccurrenceId(occurrenceId)
    }

    LaunchedEffect(Unit) {
        for (request in eventDetailSharedDataViewModel.goBackRequests) goBack()
    }

    EventDetailScreen(
        uiState = { uiState },
        sharedTransitionScope = LocalSharedTransitionScope.current,
        animatedVisibilityScope = LocalNavAnimatedContentScope.current,
        goBack = goBack,
        goToEdit = goToEdit,
        onDelete = { scope -> if (viewModel.deleteEvent(occurrenceId, scope)) goBack() },
        onLocationClick = { location -> openLocationInMapApp(context, location) },
        onJoinKMeet = { url -> openUrl(context, url) },
        goToEventAttendees = { canEdit, isRecurring, calendarId ->
            goToEventAttendees(EditAttendeesConfig(occurrenceId, canEdit, isRecurring, calendarId))
        },
        participationStatus = { participationStatus },
        onParticipationStatusChange = { status, scope -> viewModel.updateParticipationStatus(occurrenceId, status, scope) },
        modifier = modifier,
    )
}

@Composable
private fun EventDetailScreen(
    uiState: () -> EventDetailUiState.Displayable,
    goBack: () -> Unit,
    goToEdit: () -> Unit,
    goToEventAttendees: (canEdit: Boolean, isRecurring: Boolean, calendarId: String) -> Unit,
    onDelete: (RecurrentEventScope) -> Unit,
    onLocationClick: (String) -> Unit,
    participationStatus: () -> ParticipationStatus?,
    onParticipationStatusChange: (ParticipationStatus, RecurrentEventThisOrAllEventsScope) -> Unit,
    onJoinKMeet: (String) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val context = LocalContext.current
    val state = uiState()
    val scrollState = rememberScrollState()
    val floatingToolbarScrollBehavior = rememberFloatingToolbarExitScrollBehavior(scrollState.canScrollForward)
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var statusToConfirm by rememberSaveable { mutableStateOf<ParticipationStatus?>(null) }

    val eventDetail = (state as? EventDetailUiState.Displayable.Success)?.eventDetail
    val me = eventDetail?.attendees?.me
    val currentParticipationStatus = rememberUpdatedState(participationStatus)
    val meStatus = rememberUpdatedState(me?.status)

    val displayedParticipationStatus by remember {
        derivedStateOf {
            currentParticipationStatus.value() ?: meStatus.value ?: ParticipationStatus.NeedsAction
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { TopAppBarButtons.BackButton(onClick = goBack) },
                title = {},
                actions = {
                    val canEdit = (state as? EventDetailUiState.Displayable.Success)?.eventDetail?.canEdit == true

                    Row(modifier = Modifier.padding(end = EsdsTheme.spacing.lg)) {
                        TopAppBarButtons.EditButton(onClick = goToEdit, enabled = canEdit)
                        TopAppBarButtons.EventDeleteButton(onClick = { showDeleteDialog = true }, enabled = canEdit)
                    }
                },
            )
        },
        bottomBar = {
            me?.let {
                ParticipationStatusButtonsToolbar(
                    participationStatus = { displayedParticipationStatus },
                    onParticipationStatusChange = { status ->
                        if (eventDetail.isRecurring) {
                            statusToConfirm = status
                        } else {
                            onParticipationStatusChange(status, RecurrentEventThisOrAllEventsScope.ThisEvent)
                        }
                    },
                    scrollBehavior = floatingToolbarScrollBehavior,
                    modifier = Modifier.padding(vertical = EsdsTheme.spacing.md),
                )
            }
        },
        modifier = modifier.nestedScrollToolbar(floatingToolbarScrollBehavior),
    ) { scaffoldContentPadding ->
        when (state) {
            // Loaded locally, always fast, no need for a specific progress indicator UI
            EventDetailUiState.Displayable.Loading -> Unit
            is EventDetailUiState.Displayable.Success -> {
                EventDetail(
                    eventDetail = state.eventDetail,
                    onJoinKMeet = { state.eventDetail.kMeetUrl?.let(onJoinKMeet) },
                    onShareKMeet = { state.eventDetail.kMeetUrl?.let { shareLink(context, it) } },
                    onLocationClick = { state.eventDetail.location?.mapsQuery?.let(onLocationClick) },
                    goToEventAttendees = {
                        with(state.eventDetail) {
                            goToEventAttendees(canEdit, isRecurring, calendar.id)
                        }
                    },
                    modifier = Modifier.verticalScroll(scrollState),
                    contentPadding = scaffoldContentPadding + Dimens.EventDetailScreensHorizontalPadding,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                )

                statusToConfirm?.let { status ->
                    ReplyRecurrentEventDialog(
                        onReply = { scope -> onParticipationStatusChange(status, scope) },
                        onDismissRequest = { statusToConfirm = null },
                    )
                }

                if (showDeleteDialog) {
                    DeleteEventDialog(
                        isRecurring = { state.eventDetail.isRecurring },
                        onDelete = onDelete,
                        onDismissRequest = { showDeleteDialog = false },
                    )
                }
            }
        }
    }
}

private fun openLocationInMapApp(context: Context, location: String) {
    val geoUri = "geo:0,0?q=${Uri.encode(location)}".toUri()
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)

    context.safeStartActivity(mapIntent)
}

private fun openUrl(context: Context, url: String) {
    context.safeStartActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
}

private fun shareLink(context: Context, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.safeStartActivity(Intent.createChooser(sendIntent, null))
}

@Preview
@Composable
private fun Preview() {
    CalendarThemeForPreview {
        Surface {
            EventDetailScreen(
                uiState = { EventDetailUiState.Displayable.Success(previewEventDetailUi) },
                goBack = {},
                goToEdit = {},
                goToEventAttendees = { _, _, _ -> },
                onDelete = {},
                onLocationClick = {},
                participationStatus = { null },
                onParticipationStatusChange = { _, _ -> },
                onJoinKMeet = {},
            )
        }
    }
}
