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
package com.infomaniak.calendar.components.event.highlight

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.node.invalidateSemantics
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.node.requireLayoutDirection
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi

/** How far the finger pulls the held card before it comes loose and can be dropped elsewhere. */
private val DetachDistance = 40.dp

/**
 * Holds [event] up in [state] for as long as a long press on its card, which [key] identifies, lasts.
 *
 * Until the long press is recognised, the gesture belongs to whoever claims it: a tap still opens the
 * event, and a scroll, a swipe or a pinch that starts first cancels the long press. Once recognised,
 * the gesture is the highlight's own: every change is consumed, ahead of the card's click and the
 * timeline's scrolling, until the finger lifts or [releaseHighlightOnSecondPointer] lets the event go.
 *
 * When [state] takes drops, moving the finger pulls the card, until it comes loose and is dragged, drawn by
 * [draggedCard] where [draggedCardPlacement] puts it, to be dropped where the finger lifts. Lifted without
 * having dragged the card, the card is released, its quick actions menu left open.
 */
internal fun Modifier.highlightOnLongPress(
    state: EventHighlightState,
    event: EventSummaryUi.Normal,
    key: Any,
    draggedCardPlacement: DraggedCardPlacement,
    draggedCard: (@Composable (Modifier) -> Unit)?,
): Modifier {
    return this then LongPressHighlightElement(state, event, key, draggedCardPlacement, draggedCard)
}

private data class LongPressHighlightElement(
    val state: EventHighlightState,
    val event: EventSummaryUi.Normal,
    val key: Any,
    val draggedCardPlacement: DraggedCardPlacement,
    val draggedCard: (@Composable (Modifier) -> Unit)?,
) : ModifierNodeElement<LongPressHighlightNode>() {
    override fun create() = LongPressHighlightNode(state, event, key, draggedCardPlacement, draggedCard)
    override fun update(node: LongPressHighlightNode) = node.update(state, event, key, draggedCardPlacement, draggedCard)

    override fun InspectorInfo.inspectableProperties() {
        name = "highlightOnLongPress"
        properties["state"] = state
        properties["event"] = event
        properties["key"] = key
        properties["draggedCardPlacement"] = draggedCardPlacement
        properties["draggedCard"] = draggedCard
    }
}

private class LongPressHighlightNode(
    private var state: EventHighlightState,
    private var event: EventSummaryUi.Normal,
    private var key: Any,
    // Only read once held, so a new lambda on every recomposition doesn't restart the gesture.
    private var draggedCardPlacement: DraggedCardPlacement,
    private var draggedCard: (@Composable (Modifier) -> Unit)?,
) : DelegatingNode(), CompositionLocalConsumerModifierNode, GlobalPositionAwareModifierNode, SemanticsModifierNode {

    private val pointerInput = delegate(SuspendingPointerInputModifierNode { highlightOnLongPress() })

    fun update(
        state: EventHighlightState,
        event: EventSummaryUi.Normal,
        key: Any,
        draggedCardPlacement: DraggedCardPlacement,
        draggedCard: (@Composable (Modifier) -> Unit)?,
    ) {
        this.draggedCardPlacement = draggedCardPlacement
        this.draggedCard = draggedCard
        if (state == this.state && event == this.event && key == this.key) return
        // Closes the card's quick actions menu once the card shows another event. Otherwise, the menu acts on an outdated copy of the event.
        this.state.closeQuickActionsOf(this.key)
        this.state = state
        this.event = event
        this.key = key
        pointerInput.resetPointerInputHandler()
        invalidateSemantics()
    }

    // Closes the card's quick actions menu once the card leaves. Otherwise, the menu stays open above an event that is gone.
    override fun onDetach() = state.closeQuickActionsOf(key)

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) = state.placeQuickActionsCard(key, coordinates)

    // Exposes the quick actions menu as a long click action. Otherwise, TalkBack and Switch Access can't open the menu,
    // because they don't perform the long press gesture.
    override fun SemanticsPropertyReceiver.applySemantics() {
        if (state.hasQuickActions) onLongClick { openQuickActions() }
    }

    private fun openQuickActions(): Boolean {
        val overlay = state.overlayCoordinates?.takeIf { it.isAttached } ?: return false
        state.openQuickActions(event, key, anchor = overlay.localBoundingBoxOf(requireLayoutCoordinates(), clipBounds = true))
        return true
    }

    private suspend fun PointerInputScope.highlightOnLongPress() = awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture

        val overlay = state.overlayCoordinates?.takeIf { it.isAttached } ?: return@awaitEachGesture
        val area = findNearestAncestor(EventHighlightAreaNode.TraverseKey) as? EventHighlightAreaNode ?: return@awaitEachGesture
        val areaBounds = area.inset(
            bounds = overlay.localBoundingBoxOf(area.requireLayoutCoordinates(), clipBounds = true),
            density = this,
            layoutDirection = requireLayoutDirection(),
        )

        currentValueOf(LocalHapticFeedback).performHapticFeedback(HapticFeedbackType.LongPress)
        val card = requireLayoutCoordinates()
        val pressedAt = overlay.localPositionOf(card, longPress.position)
        val cardSize = card.size.toSize()
        val draggedBounds = draggedCardPlacement
            .bounds(cardSize, grab = longPress.position, layoutDirection = currentValueOf(LocalLayoutDirection))
            .translate(pressedAt)
        state.show(
            EventHighlight(
                event = event,
                key = key,
                startBounds = overlay.localBoundingBoxOf(card, clipBounds = true),
                areaBounds = areaBounds,
                fingerY = pressedAt.y,
                draggedCard = draggedCard,
                draggedBounds = draggedBounds,
            ),
        )
        longPress.consume()

        try {
            followHeldCard(longPress.id, card, overlay, pressedAt)
        } finally {
            // Lets go of the card and closes its menu in case the gesture is cancelled while the card is held.
            state.hide()
        }
    }

    /** Moves the held card with the finger until the gesture ends, then drops or releases it where the finger lifts. */
    private suspend fun AwaitPointerEventScope.followHeldCard(
        pointer: PointerId,
        card: LayoutCoordinates,
        overlay: LayoutCoordinates,
        pressedAt: Offset,
    ) {
        val detachDistance = DetachDistance.toPx()
        var finger = pressedAt
        while (true) {
            // On the initial pass, ahead of the card's click, which would otherwise open the event on release.
            val event = awaitPointerEvent(PointerEventPass.Initial)
            // Let go by a second finger (see releaseHighlightOnSecondPointer): the gesture is the pinch's now.
            if (!state.isHeld) return
            event.changes.firstOrNull { it.id == pointer }?.let { change ->
                if (card.isAttached && overlay.isAttached) finger = overlay.localPositionOf(card, change.position)
            }
            event.changes.forEach { it.consume() }

            val delta = finger - pressedAt
            if (event.changes.none { it.pressed }) {
                if (state.isDragging) state.drop(finger) else state.release()
                return
            }
            when {
                !state.canDrag -> Unit
                state.isDragging -> state.dragTo(delta)
                delta.getDistance() > detachDistance -> {
                    currentValueOf(LocalHapticFeedback).performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    state.startDrag(delta)
                }
                else -> state.pull(delta)
            }
        }
    }
}
