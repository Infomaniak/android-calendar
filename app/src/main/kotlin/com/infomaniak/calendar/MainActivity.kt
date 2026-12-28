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
package com.infomaniak.calendar

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.os.Build.VERSION.SDK_INT
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.runtime.serialization.NavKeySerializer
import com.infomaniak.calendar.components.foundation.manager.AvatarFinder
import com.infomaniak.calendar.components.foundation.state.LocalAvatarFinder
import com.infomaniak.calendar.components.foundation.state.LocalTimeZone
import com.infomaniak.calendar.components.foundation.state.VisibleDayState
import com.infomaniak.calendar.components.foundation.state.rememberVisibleDayState
import com.infomaniak.calendar.extensions.appGraph
import com.infomaniak.calendar.manager.SyncEventsManager
import com.infomaniak.calendar.ui.navigation.MainNavHost
import com.infomaniak.calendar.ui.navigation.NavDestination
import com.infomaniak.calendar.ui.navigation.PendingDestination
import com.infomaniak.calendar.ui.navigation.addOnce
import com.infomaniak.calendar.ui.navigation.replaceRoot
import com.infomaniak.calendar.ui.navigation.state.LocalDrawerState
import com.infomaniak.calendar.ui.navigation.state.LocalSharedSnackbarHostState
import com.infomaniak.calendar.ui.navigation.state.LocalToolbarScrollableState
import com.infomaniak.calendar.ui.navigation.state.rememberCustomSnackbarHostState
import com.infomaniak.calendar.ui.navigation.state.rememberToolbarScrollableState
import com.infomaniak.calendar.ui.screen.eventDetail.creation.EventCreationMode
import com.infomaniak.calendar.ui.state.LocalVisibleDayState
import com.infomaniak.calendar.ui.state.LocalWeekNumbering
import com.infomaniak.calendar.ui.theme.CalendarTheme
import com.infomaniak.core.common.utils.today
import com.infomaniak.core.twofactorauth.back.TwoFactorAuthManager
import com.infomaniak.core.twofactorauth.front.TwoFactorAuthApprovalAutoManagedBottomSheet
import com.infomaniak.core.ui.compose.theme.LocalIsThemeDarkMode
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import com.infomaniak.core.common.R as RCore

// Copied from internal value inside enableEdgeToEdge()
private val DefaultLightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DefaultDarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

class MainActivity : AppCompatActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val contactViewModel: ContactViewModel by viewModels()
    private val pendingDestination = mutableStateOf<PendingDestination?>(null)

    override val defaultViewModelProviderFactory: ViewModelProvider.Factory
        get() = appGraph.metroViewModelFactory

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { !isReadyToShow() }
        super.onCreate(savedInstanceState)
        // Restore the visible date before onStart queues the first foreground synchronization.
        val restoredMainViewModel = mainViewModel
        if (savedInstanceState == null) {
            handleDestinationIntent(intent)
        } else {
            // On recreation, the already handled intent comes back: only restore a destination not navigated to yet
            pendingDestination.value = savedInstanceState.getString(KEY_PENDING_DESTINATION)?.let(PendingDestination::fromJson)
        }
        enableEdgeToEdge()
        if (SDK_INT >= 29) window.isNavigationBarContrastEnforced = false

        setContent {
            val isDarkTheme = isSystemInDarkTheme()
            LaunchedEffect(isDarkTheme) { adaptSystemBarsToTheme(isDarkTheme) }

            val currentUiState by restoredMainViewModel.uiState.collectAsStateWithLifecycle()

            when (val uiState = currentUiState) {
                MainUiState.Loading -> Unit // Covered by the splash screen
                is MainUiState.Loaded -> MainContent(
                    uiState = uiState,
                    visibleDayState = rememberVisibleDayState(mainViewModel.visibleDate),
                    avatarFinder = mainViewModel.avatarFinder,
                    loadingEventsError = mainViewModel.loadingEventsError,
                    savingEventError = mainViewModel.savingEventError,
                    twoFactorAuthManager = appGraph.twoFactorAuthManager,
                    pendingDestination = pendingDestination.value,
                    onClearPendingDestination = { pendingDestination.value = null },
                    onCalendarViewSelected = restoredMainViewModel::saveCalendarView,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        contactViewModel.syncContacts()
        mainViewModel.syncEvents()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pendingDestination.value?.let { outState.putString(KEY_PENDING_DESTINATION, it.toJson()) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDestinationIntent(intent)
    }

    // The theme is applied asynchronously by MainApplication: wait for it, so the first frame isn't drawn in the wrong mode
    private fun isReadyToShow(): Boolean {
        val uiState = mainViewModel.uiState.value as? MainUiState.Loaded ?: return false
        return AppCompatDelegate.getDefaultNightMode() == uiState.theme.nightMode
    }

    // The activity handles uiMode changes itself, so the system bars must follow the configuration's night mode
    private fun adaptSystemBarsToTheme(isDarkTheme: Boolean) {
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.isAppearanceLightStatusBars = !isDarkTheme
        windowInsetsController.isAppearanceLightNavigationBars = !isDarkTheme

        // 29+ has isNavigationBarContrastEnforced set to false
        if (SDK_INT < 29) {
            enableEdgeToEdge(SystemBarStyle.auto(DefaultLightScrim, DefaultDarkScrim, { isDarkTheme }))
        }
    }

    private fun handleDestinationIntent(intent: Intent) {
        // Reopening the app from recents replays the intent its task was created with, so a notification already handled
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return
        pendingDestination.value = PendingDestination.fromIntent(intent) ?: return
    }

    companion object {
        private const val KEY_PENDING_DESTINATION = "pendingDestination"
    }
}

@Composable
private fun MainContent(
    uiState: MainUiState.Loaded,
    visibleDayState: VisibleDayState,
    avatarFinder: AvatarFinder,
    loadingEventsError: ReceiveChannel<SyncEventsManager.SyncError>,
    savingEventError: ReceiveChannel<Unit>,
    twoFactorAuthManager: TwoFactorAuthManager,
    pendingDestination: PendingDestination?,
    onClearPendingDestination: () -> Unit,
    onCalendarViewSelected: (NavDestination.CalendarView) -> Unit,
) {
    val isUserConnected = uiState.isUserConnected
    val startDestination = if (isUserConnected) uiState.lastCalendarView else NavDestination.Onboarding.Login()
    val backStack = rememberNavDestinationBackStack(startDestination)

    // Connected users may still be importing their accounts or granting permissions: destinations wait for the calendar
    val isOnboardingDone by remember(backStack) { derivedStateOf { backStack.none { it is NavDestination.Onboarding } } }

    LaunchedEffect(pendingDestination, isUserConnected, isOnboardingDone) {
        val destination = pendingDestination ?: return@LaunchedEffect
        if (isUserConnected && isOnboardingDone) {
            backStack.navigateTo(destination, Clock.today(uiState.timeZone), visibleDayState, onCalendarViewSelected)
            onClearPendingDestination()
        }
    }

    CalendarTheme {
        Surface {
            CompositionLocalProvider(
                LocalVisibleDayState provides visibleDayState,
                LocalSharedSnackbarHostState provides rememberCustomSnackbarHostState(),
                LocalToolbarScrollableState provides rememberToolbarScrollableState(),
                LocalDrawerState provides rememberDrawerState(initialValue = DrawerValue.Closed),
                LocalAvatarFinder provides avatarFinder,
                LocalWeekNumbering provides uiState.weekNumbering,
                LocalTimeZone provides uiState.timeZone,
            ) {
                ObserveSyncError(loadingEventsError)
                ObserveSaveEventError(savingEventError)
                NavigateToOnboardingIfLastUserIsDisconnected(backStack, isUserLoaded = isUserConnected)
                MainNavHost(
                    backStack = backStack,
                    defaultCalendarView = uiState.lastCalendarView,
                    onCalendarViewSelected = onCalendarViewSelected,
                )
            }
        }
        TwoFactorAuthApprovalAutoManagedBottomSheet(
            twoFactorAuthManager = twoFactorAuthManager,
            isInDarkTheme = LocalIsThemeDarkMode.current,
        )
    }
}

private fun NavBackStack<NavDestination>.navigateTo(
    destination: PendingDestination,
    today: LocalDate,
    visibleDayState: VisibleDayState,
    onCalendarViewSelected: (NavDestination.CalendarView) -> Unit,
) {
    when (destination) {
        PendingDestination.Today -> {
            // A day view composed anew starts on the visible date, one already shown jumps to it
            visibleDayState.updateVisibleDate(today)
            visibleDayState.jumpTo(today)
            onCalendarViewSelected(NavDestination.CalendarView.Day)
            replaceRoot(NavDestination.CalendarView.Day)
        }
        PendingDestination.EventCreation -> addOnce(NavDestination.EventForm.EventCreation(EventCreationMode.Empty(today)))
        is PendingDestination.EventDetail -> addOnce(NavDestination.EventDetail(destination.occurrenceId))
    }
}

@Composable
private fun rememberNavDestinationBackStack(vararg elements: NavDestination): NavBackStack<NavDestination> {
    return rememberSerializable(
        serializer = NavBackStackSerializer(elementSerializer = NavKeySerializer()),
    ) {
        NavBackStack(*elements)
    }
}

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
private fun ObserveSyncError(loadingEventsError: ReceiveChannel<SyncEventsManager.SyncError>) {
    val snackbarHostState = LocalSharedSnackbarHostState.current ?: return
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        for (error in loadingEventsError) {
            snackbarHostState.showSnackbar(message = context.getString(error.errorRes))
        }
    }
}

@Composable
private fun ObserveSaveEventError(savingEventError: ReceiveChannel<Unit>) {
    val snackbarHostState = LocalSharedSnackbarHostState.current ?: return
    val errorText = stringResource(RCore.string.anErrorHasOccurred)

    LaunchedEffect(Unit) {
        for (error in savingEventError) snackbarHostState.showSnackbar(message = errorText)
    }
}

@Composable
private fun NavigateToOnboardingIfLastUserIsDisconnected(backStack: NavBackStack<NavDestination>, isUserLoaded: Boolean) {
    LaunchedEffect(isUserLoaded) {
        if (isUserLoaded.not()) {
            backStack.replaceRoot(NavDestination.Onboarding.Login())
        }
    }
}
