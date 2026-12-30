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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import com.infomaniak.calendar.components.foundation.state.rememberToday
import com.infomaniak.calendar.ui.component.CalendarFab
import com.infomaniak.calendar.ui.component.drawer.MenuDrawer
import com.infomaniak.calendar.ui.modifier.LocalSharedTransitionScope
import com.infomaniak.calendar.ui.navigation.component.CalendarHorizontalFloatingToolbar
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.DrawerDecoratorStrategy
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.MetadataSceneStrategy.DetailPane
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.MetadataSceneStrategy.Drawer
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.MetadataSceneStrategy.FloatingToolbarWithFab
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.MetadataSceneStrategy.ResponsiveDialog
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.MetadataSceneStrategy.SettingsListPane
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.NavigationDecoratorStrategy
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.ResponsiveDialogSceneStrategy
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.isDetailBesideList
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.isListBesideDetail
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.listDetailPaneScaffoldDirective
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.metaDataOf
import com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation.rememberListDetailPaneInsetsNavEntryDecorator
import com.infomaniak.calendar.ui.screen.accounts.AccountActionsScreen
import com.infomaniak.calendar.ui.screen.accounts.AccountsListScreen
import com.infomaniak.calendar.ui.screen.day.DayScreen
import com.infomaniak.calendar.ui.screen.eventDetail.attendeesSearch.AttendeesSearchScreen
import com.infomaniak.calendar.ui.screen.eventDetail.attendeesSearch.EditableAttendeesSearchScreen
import com.infomaniak.calendar.ui.screen.eventDetail.calendarPicker.CalendarPickerScreen
import com.infomaniak.calendar.ui.screen.eventDetail.creation.EventCreationMode
import com.infomaniak.calendar.ui.screen.eventDetail.creation.EventCreationScreen
import com.infomaniak.calendar.ui.screen.eventDetail.customRecurrence.CustomRecurrenceScreen
import com.infomaniak.calendar.ui.screen.eventDetail.customReminder.CustomReminderScreen
import com.infomaniak.calendar.ui.screen.eventDetail.detail.EventDetailScreen
import com.infomaniak.calendar.ui.screen.eventDetail.edit.EventEditScreen
import com.infomaniak.calendar.ui.screen.eventDetail.form.EventFormNavigation
import com.infomaniak.calendar.ui.screen.eventDetail.locationSearch.LocationSearchScreen
import com.infomaniak.calendar.ui.screen.eventDetail.timeZoneSearch.TimeZoneSearchScreen
import com.infomaniak.calendar.ui.screen.month.MonthScreen
import com.infomaniak.calendar.ui.screen.multiDays.MultiDaysScreen
import com.infomaniak.calendar.ui.screen.onboarding.login.LoginOnboardingScreen
import com.infomaniak.calendar.ui.screen.onboarding.permissions.PermissionsOnboardingPage
import com.infomaniak.calendar.ui.screen.onboarding.permissions.PermissionsOnboardingScreen
import com.infomaniak.calendar.ui.screen.planning.PlanningScreen
import com.infomaniak.calendar.ui.screen.settings.SettingsScreen
import com.infomaniak.calendar.ui.screen.settings.dataManagement.SettingDataManagementScreen
import com.infomaniak.calendar.ui.screen.settings.dataManagement.SettingTrackerScreen
import com.infomaniak.calendar.ui.screen.settings.defaultEventDuration.SettingDefaultEventDurationScreen
import com.infomaniak.calendar.ui.screen.settings.defaultReminders.DefaultCustomReminderScreen
import com.infomaniak.calendar.ui.screen.settings.defaultReminders.DefaultRemindersScreen
import com.infomaniak.calendar.ui.screen.settings.firstDayOfWeek.SettingFirstDayOfWeekScreen
import com.infomaniak.calendar.ui.screen.settings.theme.SettingThemeScreen
import com.infomaniak.calendar.ui.screen.settings.timezone.SettingTimeZoneScreen
import com.infomaniak.calendar.ui.state.LocalVisibleDayState
import com.infomaniak.calendar.utils.NavigationTransition
import com.infomaniak.multiplatform_calendar.core.domain.model.event.OccurrenceId

@Composable
fun MainNavHost(
    backStack: NavBackStack<NavDestination>,
    defaultCalendarView: NavDestination.CalendarView,
    onCalendarViewSelected: (NavDestination.CalendarView) -> Unit,
) {
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this@SharedTransitionLayout) {
            val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass

            NavDisplay(
                backStack = backStack,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberSharedViewModelStoreNavEntryDecorator(),
                    rememberListDetailPaneInsetsNavEntryDecorator(),
                ),
                entryProvider = baseEntryProvider(
                    backStack = backStack,
                    defaultCalendarView = defaultCalendarView,
                ),
                sceneDecoratorStrategies = sceneDecoratorStrategies(backStack, onCalendarViewSelected),
                sceneStrategies = sceneStrategies(windowSizeClass),
                sharedTransitionScope = this@SharedTransitionLayout,
                transitionSpec = { NavigationTransition.contentTransform },
                popTransitionSpec = { NavigationTransition.contentTransform },
            )
        }
    }
}

private fun baseEntryProvider(
    backStack: NavBackStack<NavDestination>,
    defaultCalendarView: NavDestination.CalendarView,
): (NavDestination) -> NavEntry<NavDestination> = { destination ->
    when (destination) {
        is NavDestination.CalendarView.Planning -> NavEntry(destination, metadata = metaDataOf(FloatingToolbarWithFab, Drawer)) {
            PlanningScreen(
                goToEventCreation = backStack::goToEventCreation,
                goToEventDetail = { backStack.addOnce(NavDestination.EventDetail(it)) },
            )
        }

        is NavDestination.CalendarView.Day -> NavEntry(destination, metadata = metaDataOf(FloatingToolbarWithFab, Drawer)) {
            DayScreen(
                goToEventCreation = backStack::goToEventCreation,
                goToEventDetail = { backStack.addOnce(NavDestination.EventDetail(it)) },
            )
        }

        // One branch (and content key) so the screen's composition is kept when switching between both.
        is NavDestination.CalendarView.ThreeDays, is NavDestination.CalendarView.Week -> NavEntry(
            key = destination,
            contentKey = MULTI_DAYS_CONTENT_KEY,
            metadata = metaDataOf(FloatingToolbarWithFab, Drawer),
        ) {
            MultiDaysScreen(
                dayCount = if (destination is NavDestination.CalendarView.Week) 7 else 3,
                goToEventCreation = backStack::goToEventCreation,
                goToEventDetail = { backStack.addOnce(NavDestination.EventDetail(it)) },
            )
        }

        is NavDestination.CalendarView.Month -> NavEntry(destination, metadata = metaDataOf(FloatingToolbarWithFab, Drawer)) {
            MonthScreen(
                goToEventDetail = { backStack.addOnce(NavDestination.EventDetail(it)) },
                // Above Month rather than replacing it, so back returns to Month.
                goToDay = { backStack.addOnce(NavDestination.CalendarView.Day) },
            )
        }

        is NavDestination.EventForm.EventCreation -> NavEntry(
            key = destination,
            contentKey = destination.toContentKey(),
            metadata = metaDataOf(ResponsiveDialog),
        ) {
            EventCreationScreen(
                mode = destination.mode,
                goBack = { backStack.popOrReplaceRoot(defaultCalendarView) },
                navigation = backStack.eventFormNavigation(form = destination, editedOccurrenceId = null),
            )
        }

        is NavDestination.EventDetail -> NavEntry(
            key = destination,
            contentKey = destination.toContentKey(),
            metadata = metaDataOf(ResponsiveDialog),
        ) {
            EventDetailScreen(
                occurrenceId = destination.occurrenceId,
                goBack = { backStack.popOrReplaceRoot(defaultCalendarView) },
                goToEdit = { backStack.addOnce(NavDestination.EventForm.EventEdit(destination.occurrenceId)) },
                goToEventAttendees = { config ->
                    backStack.addOnce(NavDestination.EventForm.EditableAttendeeSearch(parent = destination, config = config))
                },
            )
        }

        is NavDestination.EventForm.EventEdit -> NavEntry(
            key = destination,
            contentKey = destination.toContentKey(),
            metadata = metaDataOf(
                ResponsiveDialog,
                shareViewModelStoreWith(NavDestination.EventDetail(destination.occurrenceId)),
            ),
        ) {
            EventEditScreen(
                occurrenceId = destination.occurrenceId,
                goBack = { backStack.popOrReplaceRoot(defaultCalendarView) },
                goBackToCalendarView = { backStack.popUntilCalendarView(defaultCalendarView) },
                navigation = backStack.eventFormNavigation(form = destination, editedOccurrenceId = destination.occurrenceId),
            )
        }

        is NavDestination.AttendeeSearch -> NavEntry(
            key = destination,
            metadata = metaDataOf(ResponsiveDialog, shareViewModelStoreWith(destination.parent)),
        ) {
            AttendeesSearchScreen(
                goBack = { backStack.popOrReplaceRoot(defaultCalendarView) },
            )
        }

        is NavDestination.EventForm.EditableAttendeeSearch -> NavEntry(
            key = destination,
            metadata = metaDataOf(ResponsiveDialog, shareViewModelStoreWith(destination.parent)),
        ) {
            EditableAttendeesSearchScreen(
                config = destination.config,
                goBack = { backStack.popOrReplaceRoot(defaultCalendarView) },
            )
        }

        is NavDestination.EventForm.EventTimeZone -> NavEntry(
            key = destination,
            metadata = metaDataOf(ResponsiveDialog, shareViewModelStoreWith(destination.parent)),
        ) {
            TimeZoneSearchScreen(
                isStart = destination.isStart,
                goBack = { backStack.popOrReplaceRoot(defaultCalendarView) },
            )
        }

        is NavDestination.EventForm.EventCustomReminder -> NavEntry(
            key = destination,
            metadata = metaDataOf(ResponsiveDialog, shareViewModelStoreWith(destination.parent)),
        ) {
            CustomReminderScreen(
                initialType = destination.type,
                goBack = { backStack.popOrReplaceRoot(defaultCalendarView) },
            )
        }

        is NavDestination.EventForm.EventCustomRecurrence -> NavEntry(
            key = destination,
            metadata = metaDataOf(ResponsiveDialog, shareViewModelStoreWith(destination.parent)),
        ) {
            CustomRecurrenceScreen(goBack = { backStack.popOrReplaceRoot(defaultCalendarView) })
        }

        is NavDestination.EventForm.EventCalendarPicker -> NavEntry(
            key = destination,
            metadata = metaDataOf(ResponsiveDialog, shareViewModelStoreWith(destination.parent)),
        ) {
            CalendarPickerScreen(goBack = { backStack.popOnce(destination, defaultCalendarView) })
        }

        is NavDestination.EventForm.EventLocationSearch -> NavEntry(
            key = destination,
            metadata = metaDataOf(ResponsiveDialog, shareViewModelStoreWith(destination.parent)),
        ) {
            LocationSearchScreen(
                editedOccurrenceId = destination.occurrenceId,
                goBack = { backStack.popOrReplaceRoot(defaultCalendarView) },
            )
        }

        is NavDestination.Accounts.List -> NavEntry(destination) {
            AccountsListScreen(
                goBack = { backStack.popOrReplaceRoot(backStack.getLastCalendarView() ?: defaultCalendarView) },
                goToAddAccount = { backStack.addOnce(NavDestination.Onboarding.Login(onlyLogin = true)) },
                goToAccountActions = { userId -> backStack.addOnce(NavDestination.Accounts.Actions(userId)) },
            )
        }

        is NavDestination.Accounts.Actions -> NavEntry(destination) {
            AccountActionsScreen(
                userId = destination.userId,
                goBack = { backStack.popOrReplaceRoot(NavDestination.Accounts.List) },
            )
        }

        is NavDestination.Settings.Main -> NavEntry(destination, metadata = metaDataOf(SettingsListPane)) {
            val leaveSettings = { backStack.leaveSettings(fallback = backStack.getLastCalendarView() ?: defaultCalendarView) }
            // When a setting is shown beside this list, back leaves the settings instead of going back to the empty detail pane
            val isShowingItsSetting = isListBesideDetail() && backStack.getOrNull(backStack.lastIndex - 1) == destination
            BackHandler(enabled = isShowingItsSetting, onBack = leaveSettings)

            SettingsScreen(
                goBack = leaveSettings,
                goToTheme = { backStack.replaceAbove(destination, NavDestination.Settings.Theme) },
                goToFirstDayOfWeek = { backStack.replaceAbove(destination, NavDestination.Settings.FirstDayOfWeek) },
                goToDefaultEventDuration = { backStack.replaceAbove(destination, NavDestination.Settings.DefaultEventDuration) },
                goToDefaultReminders = { backStack.replaceAbove(destination, NavDestination.Settings.DefaultReminders) },
                goToTimeZone = { backStack.replaceAbove(destination, NavDestination.Settings.TimeZone) },
                goToDataManagement = { backStack.replaceAbove(destination, NavDestination.Settings.DataManagement) },
            )
        }

        is NavDestination.Settings.Theme -> backStack.settingsSubPageEntry(destination) { goBack ->
            SettingThemeScreen(goBack = goBack)
        }

        is NavDestination.Settings.FirstDayOfWeek -> backStack.settingsSubPageEntry(destination) { goBack ->
            SettingFirstDayOfWeekScreen(goBack = goBack)
        }

        is NavDestination.Settings.DefaultEventDuration -> backStack.settingsSubPageEntry(destination) { goBack ->
            SettingDefaultEventDurationScreen(goBack = goBack)
        }

        is NavDestination.Settings.TimeZone -> backStack.settingsSubPageEntry(destination) { goBack ->
            SettingTimeZoneScreen(goBack = goBack)
        }

        is NavDestination.Settings.DefaultReminders -> backStack.settingsSubPageEntry(destination) { goBack ->
            DefaultRemindersScreen(
                userId = null,
                goToAccount = { backStack.replaceAbove(destination, NavDestination.Settings.DefaultRemindersAccount(it)) },
                goToCustomReminder = { userId, isAllDay, type ->
                    backStack.addOnce(NavDestination.DefaultCustomReminder(destination, userId, isAllDay, type))
                },
                goBack = goBack,
            )
        }

        is NavDestination.Settings.DefaultRemindersAccount -> backStack.settingsSubPageEntry(destination) { goBack ->
            DefaultRemindersScreen(
                userId = destination.userId,
                goToAccount = {},
                goToCustomReminder = { userId, isAllDay, type ->
                    backStack.addOnce(NavDestination.DefaultCustomReminder(destination, userId, isAllDay, type))
                },
                goBack = goBack,
            )
        }

        is NavDestination.DefaultCustomReminder -> NavEntry(
            key = destination,
            metadata = metaDataOf(ResponsiveDialog, shareViewModelStoreWith(destination.parent)),
        ) {
            DefaultCustomReminderScreen(
                userId = destination.userId,
                isAllDay = destination.isAllDay,
                initialType = destination.type,
                goBack = { backStack.popOrReplaceRoot(NavDestination.Settings.Main) },
            )
        }

        is NavDestination.Settings.DataManagement -> backStack.settingsSubPageEntry(destination) { goBack ->
            SettingDataManagementScreen(
                goToTracker = { backStack.replaceAbove(destination, NavDestination.Settings.DataManagementTracker(it)) },
                goBack = goBack,
            )
        }

        is NavDestination.Settings.DataManagementTracker -> backStack.settingsSubPageEntry(destination) { goBack ->
            SettingTrackerScreen(tracker = destination.tracker, goBack = goBack)
        }

        is NavDestination.Onboarding.Login -> NavEntry(destination) {
            val context = LocalContext.current

            LoginOnboardingScreen(
                onlyLogin = destination.onlyLogin,
                onLoggedIn = {
                    val isPermissionMissing = PermissionsOnboardingPage.isAnyPermissionMissing(context)
                    backStack.replaceRoot(if (isPermissionMissing) NavDestination.Onboarding.Permissions else defaultCalendarView)
                },
                onPopBack = { backStack.popOrReplaceRoot(backStack.getLastCalendarView() ?: defaultCalendarView) },
            )
        }

        is NavDestination.Onboarding.Permissions -> NavEntry(destination) {
            PermissionsOnboardingScreen(goToCalendarView = { backStack.replaceRoot(defaultCalendarView) })
        }
    }
}

private fun NavBackStack<NavDestination>.eventFormNavigation(
    form: NavDestination.EventForm,
    editedOccurrenceId: OccurrenceId?,
) = EventFormNavigation(
    goToAttendees = { addOnce(NavDestination.AttendeeSearch(parent = form)) },
    goToTimeZoneSearch = { isStart -> addOnce(NavDestination.EventForm.EventTimeZone(form, isStart)) },
    goToCustomReminder = { type -> addOnce(NavDestination.EventForm.EventCustomReminder(parent = form, type = type)) },
    goToCustomRecurrence = { addOnce(NavDestination.EventForm.EventCustomRecurrence(parent = form)) },
    goToLocationSearch = { addOnce(NavDestination.EventForm.EventLocationSearch(editedOccurrenceId, form)) },
    goToCalendarPicker = { addOnce(NavDestination.EventForm.EventCalendarPicker(parent = form)) },
)

/**
 * Settings sub-pages pair up as list | detail at any depth: the last entry is the detail and the one before it the list, so
 * opening a deeper page shifts the panes. The back button is hidden on the detail pane while the list pane is beside it.
 */
private fun NavBackStack<NavDestination>.settingsSubPageEntry(
    destination: NavDestination,
    content: @Composable (goBack: (() -> Unit)?) -> Unit,
): NavEntry<NavDestination> {
    val isDetail = lastOrNull { it is NavDestination.Settings } == destination
    return NavEntry(destination, metadata = metaDataOf(if (isDetail) DetailPane else SettingsListPane)) {
        val goBack = { popOrReplaceRoot(NavDestination.Settings.Main) }
        content(goBack.takeUnless { isDetailBesideList() })
    }
}

private fun NavBackStack<NavDestination>.goToEventCreation(mode: EventCreationMode) {
    addOnce(NavDestination.EventForm.EventCreation(mode))
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun <T : NavKey> sceneStrategies(windowSizeClass: WindowSizeClass): List<SceneStrategy<T>> {
    // Roles shift with the depth, so each back must only pop the last entry.
    val listDetailStrategy = rememberListDetailSceneStrategy<T>(
        backNavigationBehavior = BackNavigationBehavior.PopLatest,
        directive = listDetailPaneScaffoldDirective(),
    )
    // ResponsiveDialogSceneStrategy holds the scene of the ongoing dialog, it must survive recompositions.
    return remember(windowSizeClass, listDetailStrategy) {
        listOf(ResponsiveDialogSceneStrategy(windowSizeClass), listDetailStrategy)
    }
}

private fun sceneDecoratorStrategies(
    backStack: NavBackStack<NavDestination>,
    onCalendarViewSelected: (NavDestination.CalendarView) -> Unit,
): List<SceneDecoratorStrategy<NavDestination>> {
    val navigationStrategy: NavigationDecoratorStrategy<NavDestination> =
        NavigationDecoratorStrategy(
            floatingToolbar = {
                val visibleDayState = LocalVisibleDayState.current
                val today by rememberToday()

                CalendarHorizontalFloatingToolbar(
                    onNavigationButtonClicked = { destination ->
                        onCalendarViewSelected(destination)
                        backStack.replaceRoot(destination)
                    },
                    onCurrentDayClicked = {
                        when (backStack.getLastCalendarView()) {
                            NavDestination.CalendarView.Day,
                            NavDestination.CalendarView.ThreeDays,
                            NavDestination.CalendarView.Week -> visibleDayState?.jumpToNow(today)
                            else -> visibleDayState?.jumpTo(today)
                        }
                    },
                    currentDestination = { backStack.getLastCalendarView() },
                    floatingActionButton = {
                        CalendarFab(
                            onClick = {
                                backStack.goToEventCreation(
                                    EventCreationMode.Empty(
                                        visibleDayState?.visibleDate ?: today,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                )
            },
        )

    val drawerStrategy = DrawerDecoratorStrategy<NavDestination>(
        drawer = { content ->
            MenuDrawer(
                content = content,
                onManageAccounts = {
                    backStack.addOnce(NavDestination.Accounts.List)
                },
                goToSettings = { backStack.addOnce(NavDestination.Settings.Main) },
            )
        },
    )

    return listOf(navigationStrategy, drawerStrategy)
}

private const val MULTI_DAYS_CONTENT_KEY = "multiDays"

private fun NavBackStack<NavDestination>.getLastCalendarView(): NavDestination.CalendarView? {
    return this.filterIsInstance<NavDestination.CalendarView>().lastOrNull()
}
