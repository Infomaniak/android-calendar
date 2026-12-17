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
package com.infomaniak.calendar.ui.navigation.decoratorStrategy.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.union
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldPaneScope
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldRole
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntryDecorator

/** Whether this content is drawn in the detail pane while the list pane is shown beside it. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun isDetailBesideList(): Boolean {
    val pane = currentListDetailPane() ?: return false
    val isInDetailPane = pane.paneRole == ListDetailPaneScaffoldRole.Detail
    val scaffoldValue = pane.scaffoldStateTransition.targetState
    return isInDetailPane && scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Expanded
}

/**
 * Consume the window insets a pane should never apply. When a list and a detail pane show side by side, they should not listen
 * to system window insets on the edge where both panes intersect.
 */
@Composable
fun <T : Any> rememberListDetailPaneInsetsNavEntryDecorator(): NavEntryDecorator<T> = remember {
    NavEntryDecorator { entry ->
        Box(Modifier.consumeWindowInsets(innerSidesInsets()), propagateMinConstraints = true) {
            entry.Content()
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun currentListDetailPane(): ThreePaneScaffoldPaneScope? {
    return LocalListDetailSceneScope.current?.scaffoldTransitionScope as? ThreePaneScaffoldPaneScope
}

/** Window insets of the sides where this pane meets another pane shown beside it, rather than a window edge. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun innerSidesInsets(): WindowInsets {
    val pane = currentListDetailPane() ?: return WindowInsets()
    val scaffoldValue = pane.scaffoldStateTransition.targetState
    val paneIndex = ListDetailPaneOrder.indexOf(pane.paneRole)
    val windowInsets = WindowInsets.safeContent

    fun insetsFacing(panes: List<ThreePaneScaffoldRole>, side: WindowInsetsSides): WindowInsets {
        val isFacingPane = panes.any { scaffoldValue[it] == PaneAdaptedValue.Expanded }
        return if (isFacingPane) windowInsets.only(side) else WindowInsets()
    }

    val startInsets = insetsFacing(ListDetailPaneOrder.subList(0, paneIndex), WindowInsetsSides.Start)
    val endInsets = insetsFacing(ListDetailPaneOrder.subList(paneIndex + 1, ListDetailPaneOrder.size), WindowInsetsSides.End)
    return startInsets.union(endInsets)
}

/** Panes of the list-detail scene from start to end, like the scene's internal `ListDetailPaneScaffoldDefaults.PaneOrder`. */
private val ListDetailPaneOrder = listOf(
    ListDetailPaneScaffoldRole.List,
    ListDetailPaneScaffoldRole.Detail,
    ListDetailPaneScaffoldRole.Extra,
)
