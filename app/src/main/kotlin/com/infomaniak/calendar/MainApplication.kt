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

import android.app.Application
import android.os.StrictMode
import androidx.appcompat.app.AppCompatDelegate
import com.infomaniak.calendar.crossAppLogin.DeviceInfoUpdateWorker
import com.infomaniak.calendar.di.AppGraph
import com.infomaniak.calendar.di.metroAndroidExtensions.MetroApplication
import com.infomaniak.calendar.utils.CaldavDebugConfig
import com.infomaniak.calendar.utils.ConfigUtils
import com.infomaniak.calendar.worker.SyncEventsWorker
import com.infomaniak.core.auth.AuthConfiguration
import com.infomaniak.core.common.AssociatedUserDataCleanable
import com.infomaniak.core.crossapplogin.back.internal.deviceinfo.DeviceInfoUpdateManager
import com.infomaniak.core.network.NetworkConfiguration
import com.infomaniak.core.sentry.SentryConfig.configureSentry
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.multiplatform_calendar.data.remote.caldav.CaldavClientConfig
import com.infomaniak.multiplatform_calendar.data.remote.caldav.configureCaldavClient
import dev.zacsweers.metro.createGraphFactory
import io.sentry.Sentry
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import io.sentry.protocol.User as SentryUser

open class MainApplication : Application(), MetroApplication {
    override val appGraph by lazy { createGraphFactory<AppGraph.Factory>().create(applicationContext) }
    internal open val userDataCleanableList: List<AssociatedUserDataCleanable> = listOf(DeviceInfoUpdateManager)
    protected val applicationScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineName(this::class.java.simpleName),
    )

    override fun onCreate() {
        super.onCreate()

        setupStrictModePolicies()

        NetworkConfiguration.init(
            appId = ConfigUtils.safePackage,
            appVersionCode = BuildConfig.VERSION_CODE,
            appVersionName = BuildConfig.VERSION_NAME,
        )
        AuthConfiguration.init(
            clientId = BuildConfig.CLIENT_ID,
            accessType = null,
            tokenInterceptorListener = null,
        )

        initCaldavClient()

        configureSentry()

        MatomoCalendar.addTrackingCallbackForDebugLog()
        initCrossAppLogin()

        appGraph.calendarNotificationChannels.startObserving(applicationScope)
        appGraph.alarmScheduler.startObserving(applicationScope)
        appGraph.nextEventWidgetUpdater.startObserving(applicationScope)

        // Account restoration only establishes the baseline; foreground requests and real additions drive event work.
        appGraph.syncEventsManager.startObserving(applicationScope)
        initStoredAccounts()
        SyncEventsWorker.schedule(this)
        appGraph.cachedCalendarManager // Start loading calendars now so they're ready before any screen needs them
        applySettingThemeToSystem()
    }

    // Resources (drawables, View-based activities like login) follow the configuration's night mode, not Compose's theme
    private fun applySettingThemeToSystem() {
        applicationScope.launch(Dispatchers.Main.immediate) {
            appGraph.settingsDataValues.theme.flow.collect { AppCompatDelegate.setDefaultNightMode(it.nightMode) }
        }
    }

    private fun initStoredAccounts() {
        applicationScope.launch {
            appGraph.accountUtils.awaitStoredAccountsInitialization().onFailure {
                SentryLog.e(TAG, "Failed to initialize stored accounts", it)
            }
        }
    }

    // Timeouts and connection pool are left to the library defaults, for lack of a measurement.
    private fun initCaldavClient() {
        val debugInterception = CaldavDebugConfig.interception(context = this)

        configureCaldavClient(
            networkSettings = appGraph.networkSettings,
            config = CaldavClientConfig(
                debugInterception = debugInterception,
            ),
        )
    }

    /**
     * Reasons to discard Sentry events :
     * - Application is in Debug mode
     * - The exception was a NetworkException or a CancellationException, and we don't want to send them to Sentry
     * - The user refused Sentry tracking in the "Data management" setting
     */
    private fun configureSentry() {
        // Starts Sentry once the stored choice is read, as its session tracking only reads that choice when it starts
        applicationScope.launch {
            val isSentryAuthorized = appGraph.settingsDataValues.isSentryAuthorized.flow.stateIn(applicationScope)
            configureSentry(isDebug = BuildConfig.DEBUG, isSentryTrackingEnabled = { isSentryAuthorized.value })
            attachAccountsToSentry() // After Sentry starts, as it ignores the user set while not started yet
        }
    }

    // The app has no single current account, so the first one is the Sentry user and every account id goes in a tag
    private fun attachAccountsToSentry() {
        applicationScope.launch {
            appGraph.accountUtils.users.collect { users ->
                Sentry.setUser(users.firstOrNull()?.let { user -> SentryUser().apply { id = user.id.toString() } })
                Sentry.setTag("AccountIds", users.joinToString(",") { it.id.toString() })
            }
        }
    }

    private fun setupStrictModePolicies() {
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectAll()
                    .penaltyLog()
                    .penaltyFlashScreen()
                    .build(),
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectAll()
                    .penaltyLog()
                    .build(),
            )
        }
    }

    private fun initCrossAppLogin() {
        applicationScope.launch {
            DeviceInfoUpdateManager.scheduleWorkerOnDeviceInfoUpdate<DeviceInfoUpdateWorker>()
        }
    }

    companion object {
        private const val TAG = "MainApplication"
    }
}
