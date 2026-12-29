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
package com.infomaniak.calendar.notification.invitation

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.ui.graphics.toArgb
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.transformations
import coil3.toBitmap
import coil3.transform.CircleCropTransformation
import com.infomaniak.calendar.components.foundation.models.AvatarData
import com.infomaniak.calendar.manager.AppAvatarFinder
import com.infomaniak.calendar.ui.theme.Bat
import com.infomaniak.core.avatar.computeInitials
import com.infomaniak.core.avatar.getBackgroundColorResBasedOnId
import com.infomaniak.core.avatar.theme.DarkAvatarColorsScheme
import com.infomaniak.core.avatar.theme.LightAvatarColorsScheme
import com.infomaniak.core.coil.generateInitialsAvatarBitmap
import com.infomaniak.core.coil.getBackgroundColorGradientDrawable
import com.infomaniak.core.common.cancellable
import dev.zacsweers.metro.Inject
import android.graphics.Color as AndroidColor

/** The round avatar of who an invitation notification is about: their contact photo, or their initials otherwise. */
@Inject
class InvitationAvatarLoader(private val appContext: Context, private val avatarFinder: AppAvatarFinder) {

    suspend fun load(name: String?, email: String, avatarData: AvatarData?): Bitmap {
        val size = appContext.resources.getDimensionPixelSize(android.R.dimen.notification_large_icon_width)
        val photo = (avatarData ?: avatarFinder.avatarOf(name, email))?.let { loadPhoto(it, size) }
        return photo ?: drawInitials((name ?: email).computeInitials(), email, size)
    }

    private suspend fun loadPhoto(avatarData: AvatarData, size: Int): Bitmap? {
        val request = ImageRequest.Builder(appContext)
            .data(avatarData.url)
            .size(size)
            .allowHardware(false)
            .transformations(CircleCropTransformation())
            .build()

        return runCatching { (avatarFinder.imageLoaderOf(avatarData.accountId).execute(request) as? SuccessResult)?.image }
            .cancellable()
            .getOrNull()
            ?.toBitmap(size, size)
    }

    private fun drawInitials(initials: String, email: String, size: Int): Bitmap {
        val isDarkTheme = appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val colors = if (isDarkTheme) DarkAvatarColorsScheme else LightAvatarColorsScheme
        val backgroundColor = getBackgroundColorResBasedOnId(email.hashCode(), colors.colorList).toArgb()

        return generateInitialsAvatarBitmap(
            size = size,
            initials = initials,
            background = getBackgroundColorGradientDrawable(backgroundColor),
            initialsColor = if (isDarkTheme) Bat.toArgb() else AndroidColor.WHITE,
        )
    }
}
