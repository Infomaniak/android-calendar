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
package com.infomaniak.calendar.ui.screen.eventDetail.calendarPicker

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infomaniak.calendar.components.eventdetail.component.calendar.CalendarDot
import com.infomaniak.calendar.ui.component.CalendarSectionTitle
import com.infomaniak.calendar.ui.component.drawer.CalendarKey
import com.infomaniak.calendar.ui.component.drawer.DrawerColors
import com.infomaniak.calendar.ui.component.drawer.DrawerPreviewProvider
import com.infomaniak.calendar.ui.component.drawer.SegmentCorner
import com.infomaniak.calendar.ui.component.drawer.manuallyAnimatedSegmentedShapes
import com.infomaniak.calendar.ui.component.topAppBar.TopAppBarButtons
import com.infomaniak.calendar.ui.model.CalendarSectionUi
import com.infomaniak.calendar.ui.model.CalendarUi
import com.infomaniak.calendar.ui.model.UserCalendarsUi
import com.infomaniak.calendar.ui.navigation.LocalSharedViewModelStoreOwner
import com.infomaniak.calendar.ui.screen.accounts.AccountAvatar
import com.infomaniak.calendar.ui.screen.accounts.AccountEmail
import com.infomaniak.calendar.ui.screen.accounts.AccountName
import com.infomaniak.calendar.ui.screen.eventDetail.form.EventFormViewModel
import com.infomaniak.calendar.ui.theme.CalendarThemeForPreview
import com.infomaniak.calendar.ui.theme.Dimens
import com.infomaniak.core.auth.models.user.User
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Check
import com.infomaniak.multiplatform_calendar.core.domain.model.calendar.CalendarId
import com.infomaniak.calendar.components.resources.R as RComponents

/** Picks the calendar of the event being edited or created, among the ones it can be put in, laid out like the drawer. */
@Composable
fun CalendarPickerScreen(
    goBack: () -> Unit,
    modifier: Modifier = Modifier,
    calendarPickerViewModel: CalendarPickerViewModel = viewModel(),
    eventFormViewModel: EventFormViewModel = viewModel(LocalSharedViewModelStoreOwner.current), // shared from parent
) {
    val formState = eventFormViewModel.formState
    val usersCalendars by calendarPickerViewModel.usersCalendars.collectAsStateWithLifecycle()
    val pickableCalendars = remember(formState?.calendars) {
        formState?.calendars.orEmpty().flatMap { it.calendars }.associateBy { it.id }
    }
    val pickableUsersCalendars = remember(usersCalendars, pickableCalendars) { usersCalendars.keepOnly(pickableCalendars.keys) }

    CalendarPickerScreen(
        usersCalendars = pickableUsersCalendars,
        selectedCalendarId = formState?.calendar?.id,
        onCalendarClick = { calendarId ->
            pickableCalendars[calendarId.url]?.let { formState?.selectCalendar(it) }
            goBack()
        },
        goBack = goBack,
        modifier = modifier,
    )
}

@Composable
private fun CalendarPickerScreen(
    usersCalendars: List<UserCalendarsUi>,
    selectedCalendarId: String?,
    onCalendarClick: (CalendarId) -> Unit,
    goBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { TopAppBarButtons.BackButton(onClick = goBack) },
                title = { Text(stringResource(RComponents.string.sectionCalendarHeader)) },
            )
        },
        modifier = modifier,
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .selectableGroup(),
            contentPadding = contentPadding + Dimens.EventDetailScreensHorizontalPadding +
                    PaddingValues(bottom = EsdsTheme.spacing.md),
        ) {
            usersCalendars.forEachIndexed { index, userCalendars ->
                accountItems(userCalendars, isFirstAccount = index == 0, selectedCalendarId, onCalendarClick)
            }
        }
    }
}

private fun LazyListScope.accountItems(
    userCalendars: UserCalendarsUi,
    isFirstAccount: Boolean,
    selectedCalendarId: String?,
    onCalendarClick: (CalendarId) -> Unit,
) {
    val userId = userCalendars.user.id

    item(key = "account/$userId", contentType = "account") {
        AccountHeader(
            user = userCalendars.user,
            modifier = Modifier.padding(top = if (isFirstAccount) EsdsTheme.spacing.md else EsdsTheme.spacing.xl),
        )
    }

    userCalendars.sections.forEachIndexed { sectionIndex, section ->
        val isLastSection = sectionIndex == userCalendars.sections.lastIndex
        sectionItems(userId, section, isLastSection, selectedCalendarId, onCalendarClick)
    }
}

private fun LazyListScope.sectionItems(
    userId: Int,
    section: CalendarSectionUi,
    isLastSection: Boolean,
    selectedCalendarId: String?,
    onCalendarClick: (CalendarId) -> Unit,
) {
    val lastCorner = if (isLastSection) SegmentCorner.Outer else SegmentCorner.Inner

    item(key = "gap/${section.key}", contentType = "gap") {
        Spacer(Modifier.height(ListItemDefaults.SegmentedGap))
    }

    item(key = "section/${section.key}", contentType = "section") {
        SegmentedListItem(
            shapes = manuallyAnimatedSegmentedShapes(top = SegmentCorner.Inner, bottom = SegmentCorner.None),
            modifier = Modifier.semantics { heading() },
            colors = ListItemDefaults.DrawerColors,
        ) {
            CalendarSectionTitle(section.organisationName)
        }
    }

    section.calendars.forEachIndexed { calendarIndex, calendar ->
        item(key = CalendarKey(userId, calendar.id.url), contentType = "calendar") {
            CalendarPickerItem(
                calendar = calendar,
                isSelected = calendar.id.url == selectedCalendarId,
                onClick = { onCalendarClick(calendar.id) },
                shapes = manuallyAnimatedSegmentedShapes(
                    top = SegmentCorner.None,
                    bottom = if (calendarIndex == section.calendars.lastIndex) lastCorner else SegmentCorner.None,
                ),
            )
        }
    }
}

@Composable
private fun AccountHeader(user: User, modifier: Modifier = Modifier) {
    SegmentedListItem(
        shapes = manuallyAnimatedSegmentedShapes(top = SegmentCorner.Outer, bottom = SegmentCorner.Inner),
        modifier = modifier.semantics { heading() },
        leadingContent = { AccountAvatar(user) },
        supportingContent = { AccountEmail(user) },
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.DrawerColors,
    ) {
        AccountName(user)
    }
}

@Composable
private fun CalendarPickerItem(calendar: CalendarUi, isSelected: Boolean, onClick: () -> Unit, shapes: ListItemShapes) {
    SegmentedListItem(
        selected = isSelected,
        onClick = onClick,
        shapes = shapes,
        leadingContent = { CalendarDot(calendar.colors.sourceColor) },
        trailingContent = { if (isSelected) Icon(EsdsIcons.Check.Small, contentDescription = null) },
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.DrawerColors,
    ) {
        Text(calendar.displayName)
    }
}

@Preview
@Composable
private fun Preview() {
    CalendarThemeForPreview {
        CalendarPickerScreen(
            usersCalendars = DrawerPreviewProvider().values.first(),
            selectedCalendarId = "2",
            onCalendarClick = {},
            goBack = {},
        )
    }
}

@Preview(fontScale = 1.5f)
@Composable
private fun LongNamesPreview() {
    val usersCalendars = DrawerPreviewProvider().values.first().map { userCalendars ->
        userCalendars.copy(
            sections = userCalendars.sections.map { section ->
                section.copy(
                    calendars = section.calendars.map { it.copy(displayName = "Infomaniak team calendar ${it.displayName}") },
                )
            },
        )
    }

    CalendarThemeForPreview {
        CalendarPickerScreen(
            usersCalendars = usersCalendars,
            selectedCalendarId = "2",
            onCalendarClick = {},
            goBack = {},
        )
    }
}
