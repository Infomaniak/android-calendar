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
package com.infomaniak.calendar.di

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.infomaniak.calendar.BuildConfig
import com.infomaniak.calendar.MainApplication
import com.infomaniak.calendar.data.CalendarDataValues
import com.infomaniak.calendar.data.SettingsDataValues
import com.infomaniak.calendar.di.metroAndroidExtensions.AndroidComponentProvider
import com.infomaniak.calendar.manager.BackgroundEventComposer
import com.infomaniak.calendar.manager.CachedCalendarManager
import com.infomaniak.calendar.manager.SyncEventsManager
import com.infomaniak.calendar.manager.TimeZoneManager
import com.infomaniak.calendar.notification.AlarmScheduler
import com.infomaniak.calendar.notification.CalendarNotificationChannels
import com.infomaniak.calendar.notification.invitation.InvitationNotifier
import com.infomaniak.calendar.utils.ConfigUtils
import com.infomaniak.calendar.utils.account.AccountUtils
import com.infomaniak.calendar.widget.nextEvent.NextEventWidgetUpdater
import com.infomaniak.core.common.utils.buildUserAgent
import com.infomaniak.core.login.InfomaniakLogin
import com.infomaniak.core.network.ApiEnvironment
import com.infomaniak.core.network.LOGIN_ENDPOINT_URL
import com.infomaniak.core.twofactorauth.back.TwoFactorAuthManager
import com.infomaniak.multiplatform_calendar.core.managers.AccountManager
import com.infomaniak.multiplatform_core.appenvironment.AppEnvironment
import com.infomaniak.multiplatform_core.crashreport.AndroidCrashReport
import com.infomaniak.multiplatform_core.crashreport.CrashReport
import com.infomaniak.multiplatform_core.network.NetworkSettings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ViewModelGraph

val ComposeAppGraph: AppGraph
    @Composable get() {
        return (LocalContext.current.applicationContext as MainApplication).appGraph
    }

/**
 * Root dependency graph for the Android application, scoped to [AppScope].
 *
 * The application [Context] is supplied at construction time via the [Factory].
 *
 * `CalendarCoreGraph` (from multiplatform-calendar) is merged automatically via
 * `@ContributesTo(AppScope)` and exposes `accountManager` / `calendarManager`.
 *
 * ViewModels are auto-discovered via multibinding: any class annotated with
 * `@Inject @ContributesIntoMap(AppScope::class) @ViewModelKey` is automatically registered and
 * resolved by [dev.zacsweers.metrox.viewmodel.MetroViewModelFactory] (provided by [ViewModelGraph]).
 */
@DependencyGraph(AppScope::class)
interface AppGraph : AndroidComponentProvider, ViewModelGraph {

    val infomaniakLogin: InfomaniakLogin

    val twoFactorAuthManager: TwoFactorAuthManager

    val accountUtils: AccountUtils

    val accountManager: AccountManager

    val cachedCalendarManager: CachedCalendarManager

    val calendarDataValues: CalendarDataValues

    val settingsDataValues: SettingsDataValues

    val alarmScheduler: AlarmScheduler
    val syncEventsManager: SyncEventsManager
    val timeZoneManager: TimeZoneManager
    val networkSettings: NetworkSettings

    val calendarNotificationChannels: CalendarNotificationChannels

    val invitationNotifier: InvitationNotifier
    val backgroundEventComposer: BackgroundEventComposer

    val nextEventWidgetUpdater: NextEventWidgetUpdater

    @Provides
    @SingleIn(AppScope::class)
    fun providesInfomaniakLogin(applicationContext: Context): InfomaniakLogin = InfomaniakLogin(
        context = applicationContext,
        loginUrl = "$LOGIN_ENDPOINT_URL/",
        appUID = ConfigUtils.safePackage,
        clientID = BuildConfig.CLIENT_ID,
        accessType = null,
        sentryCallback = null,
    )

    @Provides
    @SingleIn(AppScope::class)
    fun provideTwoFactorAuthManager(accountUtils: AccountUtils): TwoFactorAuthManager {
        return TwoFactorAuthManager { userId -> accountUtils.getHttpClient(userId) }
    }

    @Provides
    @SingleIn(AppScope::class)
    fun provideCrashReportInterface(): CrashReport = AndroidCrashReport()

    @Provides
    @SingleIn(AppScope::class)
    fun provideNetworkSettings(): NetworkSettings = NetworkSettings(
        userAgent = buildUserAgent(
            appId = ConfigUtils.safePackage,
            appVersionCode = BuildConfig.VERSION_CODE,
            appVersionName = BuildConfig.VERSION_NAME,
        ),
    )

    @Provides
    fun provideAppEnvironment(): AppEnvironment = when (val apiEnvironment = ApiEnvironment.current) {
        ApiEnvironment.Prod -> AppEnvironment.Prod
        ApiEnvironment.PreProd -> AppEnvironment.Preprod
        is ApiEnvironment.Custom -> AppEnvironment.Custom(apiEnvironment.host)
    }

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides appContext: Context): AppGraph
    }
}
