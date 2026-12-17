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
package com.infomaniak.calendar.manager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.core.content.ContextCompat
import com.infomaniak.calendar.data.SettingsDataValues
import com.infomaniak.calendar.model.settings.SettingTimeZone
import com.infomaniak.calendar.model.settings.toTimeZone
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.TimeZone

private val TIME_ZONE_EXTRA = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Intent.EXTRA_TIMEZONE else "time-zone"

/**
 * The time zone the whole app shows dates in, following the time zone setting, and the device's time zone changes while
 * the setting follows the device.
 */
@Inject
@SingleIn(AppScope::class)
class TimeZoneManager(private val appContext: Context, settingsDataValues: SettingsDataValues) {

    @OptIn(ExperimentalCoroutinesApi::class)
    val timeZone: Flow<TimeZone> = settingsDataValues.timeZone.flow
        .flatMapLatest { setting ->
            if (setting is SettingTimeZone.Custom) flowOf(setting.toTimeZone()) else observeDeviceTimeZone()
        }
        .distinctUntilChanged()

    private fun observeDeviceTimeZone(): Flow<TimeZone> = callbackFlow {
        val initializationLock = Any()
        var receivedBroadcast = false
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                // The broadcast names the new zone: the process' default zone may not be updated yet when it's received
                val zoneId = intent.getStringExtra(TIME_ZONE_EXTRA)
                synchronized(initializationLock) {
                    receivedBroadcast = true
                    trySend(zoneId?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: TimeZone.currentSystemDefault())
                }
            }
        }
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(Intent.ACTION_TIMEZONE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // Read once registered, so that no change can be missed in between
        synchronized(initializationLock) {
            if (!receivedBroadcast) trySend(SettingTimeZone.Automatic.toTimeZone())
        }
        awaitClose { appContext.unregisterReceiver(receiver) }
    }.conflate()
}
