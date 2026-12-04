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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import com.infomaniak.calendar.components.event.EventQuickAction
import com.infomaniak.calendar.components.event.VerticalSide
import com.infomaniak.calendar.components.foundation.models.EventSummaryUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.sqrt

private const val HIGHLIGHT_DAMPING_RATIO = 0.8f
private const val BOUNCE_DAMPING_RATIO = 0.45f

/** How much of the finger's way the unfolded card follows before it comes loose. */
private const val HELD_RESISTANCE = 0.35f

/**
 * @param onEventDropped Called when a held event is dragged and dropped on an [eventDropTarget]. Without it,
 * held events can't be dragged.
 * @param onEventQuickAction Called with the quick action picked in the menu a held event opens next to its card.
 * Without it, held events open no menu.
 */
@Composable
fun rememberEventHighlightState(
    onEventDropped: ((EventSummaryUi.Normal, EventDrop) -> Unit)? = null,
    onEventQuickAction: ((EventSummaryUi.Normal, EventQuickAction) -> Unit)? = null,
): EventHighlightState {
    val scope = rememberCoroutineScope()
    val currentOnEventDropped = rememberUpdatedState(onEventDropped)
    val currentOnEventQuickAction = rememberUpdatedState(onEventQuickAction)
    return remember(scope) {
        EventHighlightState(scope, onEventDropped = currentOnEventDropped, onEventQuickAction = currentOnEventQuickAction)
    }
}

/**
 * The [EventHighlight] a long press holds up, unfolded as [progress] goes from 0 to 1 and folded back once released.
 *
 * Moving the finger first pulls the unfolded card along with some resistance, springing after it. Pulled far
 * enough, it comes loose: it folds back to the size its [DraggedCardPlacement] gives it and follows the finger,
 * shifted by [dragOffset], until it is dropped on the [eventDropTarget] under the finger.
 *
 * The quick actions menu opens next to the card as soon as it is held, on the side the card unfolds on, follows it
 * while it is pulled and back to its place once released, and closes when the card comes loose.
 */
@Stable
class EventHighlightState internal constructor(
    private val scope: CoroutineScope,
    initialHighlight: EventHighlight? = null,
    initialProgress: Float = 0f,
    private val onEventDropped: State<((EventSummaryUi.Normal, EventDrop) -> Unit)?> = mutableStateOf(null),
    private val onEventQuickAction: State<((EventSummaryUi.Normal, EventQuickAction) -> Unit)?> = mutableStateOf(null),
) {

    private val highlightState = mutableStateOf(initialHighlight)
    internal val highlight: EventHighlight? by highlightState

    private val isHeldState = mutableStateOf(initialHighlight != null)
    /** Whether the finger still holds the event up: the timeline stays put until it lifts. */
    val isHeld: Boolean by isHeldState

    private val isDraggingState = mutableStateOf(false)
    /** Whether the held card came loose and follows the finger. */
    val isDragging: Boolean by isDraggingState

    internal val canDrag: Boolean get() = onEventDropped.value != null

    private val quickActionsCardState = mutableStateOf<QuickActionsCard?>(null)
    // Keeps the card once its menu closes, because the menu fades out next to the card.
    private val quickActionsCard: QuickActionsCard? by quickActionsCardState
    internal val quickActionsEvent: EventSummaryUi.Normal? get() = quickActionsCard?.event

    private val quickActionsAnchorState = mutableStateOf(Rect.Zero)
    /** Where the card the menu opened next to sits in its place, followed by the menu once the card is back in it. */
    internal val quickActionsAnchor: Rect by quickActionsAnchorState

    /** Which side of the card the menu opens on, the side [HighlightedEventOverlay] unfolds the held card on. */
    internal var quickActionsSide by mutableStateOf(VerticalSide.Above)

    private val showsQuickActionsState = mutableStateOf(false)
    internal val showsQuickActions: Boolean get() = showsQuickActionsState.value && hasQuickActions
    internal val hasQuickActions: Boolean get() = onEventQuickAction.value != null

    /** Set while laid out, and only read once a long press needs to know where its card is. */
    internal var overlayCoordinates: LayoutCoordinates? = null

    /** Where an event can be dropped, each knowing its date. */
    internal val dropTargets = mutableSetOf<EventDropTargetNode>()

    private val progressAnimatable = Animatable(initialProgress)
    internal val progress: Float get() = progressAnimatable.value

    private val dragOffsetAnimatable = Animatable(Offset.Zero, Offset.VectorConverter)
    internal val dragOffset: Offset get() = dragOffsetAnimatable.value

    private val returningFromState = mutableStateOf<Rect?>(null)
    /** Where a dropped card was let go, while it goes back to its place, [startBounds][EventHighlight.startBounds]. */
    internal val returningFrom: Rect? by returningFromState

    private val returnAnimatable = Animatable(0f)
    internal val returnProgress: Float get() = returnAnimatable.value

    private var fingerTarget = Offset.Zero
    // Snaps the offset every frame, so it is cancelled by hand before any other animation of the offset.
    private var fingerFollowing: Job? = null

    // Each animation cancels the running one, so a cancelled fold-back never clears the highlight.
    internal fun show(highlight: EventHighlight) {
        val isAnotherEvent = this.highlight?.key != highlight.key
        highlightState.value = highlight
        isHeldState.value = true
        isDraggingState.value = false
        openQuickActions(highlight.event, highlight.key, anchor = highlight.startBounds)

        fingerFollowing?.cancel()
        fingerTarget = Offset.Zero
        scope.launch {
            // The same event, pressed again while it folds back, unfolds from where it is.
            if (isAnotherEvent) progressAnimatable.snapTo(0f)
            progressAnimatable.animateTo(1f, highlightSpring())
        }
        scope.launch { dragOffsetAnimatable.snapTo(Offset.Zero) }
        returningFromState.value = null
        scope.launch { returnAnimatable.snapTo(0f) }
    }

    /** The finger moved by [delta] from where it pressed, while the card is still unfolded. */
    internal fun pull(delta: Offset) {
        if (isHeld && !isDragging) followFinger(delta * HELD_RESISTANCE)
    }

    /** The card comes loose: it folds back to its own size and catches up with the finger. */
    internal fun startDrag(delta: Offset) {
        if (!isHeld || isDragging) return
        isDraggingState.value = true
        closeQuickActions()

        scope.launch { progressAnimatable.animateTo(0f, highlightSpring()) }
        followFinger(delta)
    }

    /** The finger moved by [delta] from where it pressed, while the card follows it. */
    internal fun dragTo(delta: Offset) {
        if (isDragging) followFinger(delta)
    }

    /** Lets go of the card under [finger] and reports where its start lands. The card then goes back to its place. */
    internal fun drop(finger: Offset) {
        val highlight = highlight?.takeIf { isHeld && isDragging } ?: return
        val overlay = overlayCoordinates?.takeIf { it.isAttached }
        val target = dropTargetAt(finger)
        if (overlay != null && target != null) {
            val cardTop = finger.y + highlight.draggedBounds.top - highlight.fingerY
            val drop = EventDrop(date = target.date, time = target.timeAt(overlay, cardTop))
            onEventDropped.value?.invoke(highlight.event, drop)
        }
        release()
    }

    internal fun hide() {
        if (!isHeld) return
        closeQuickActions()
        release()
    }

    internal fun release() {
        if (!isHeld) return
        isHeldState.value = false

        fingerFollowing?.cancel()
        // A dragged card goes back to where it sat, growing back to its own size and content.
        val returningFrom = highlight?.takeIf { isDragging }?.draggedBounds?.translate(dragOffset)
        returningFromState.value = returningFrom
        isDraggingState.value = false
        scope.launch {
            val goingBack = launch {
                returnAnimatable.snapTo(0f)
                if (returningFrom != null) returnAnimatable.animateTo(1f, highlightSpring())
            }
            // Springs the pull back to zero. Otherwise, the card and its menu jump by the pull once the card is in its place.
            val settling = launch { dragOffsetAnimatable.animateTo(Offset.Zero, highlightSpring()) }
            progressAnimatable.animateTo(0f, highlightSpring())
            goingBack.join()
            settling.join()
            // Pressed again meanwhile, the card is held anew.
            if (isHeld) return@launch
            returningFromState.value = null
            highlightState.value = null
        }
    }

    /**
     * Opens the quick actions menu of [event] above the card [key] identifies, which sits at [anchor]. A held card then
     * moves the menu to the side it unfolds on.
     */
    internal fun openQuickActions(event: EventSummaryUi.Normal, key: Any, anchor: Rect) {
        quickActionsCardState.value = QuickActionsCard(event, key)
        quickActionsAnchorState.value = anchor
        quickActionsSide = VerticalSide.Above
        showsQuickActionsState.value = true
    }

    internal fun closeQuickActions() {
        showsQuickActionsState.value = false
    }

    /** Closes the quick actions menu if it opened next to the card [key] identifies. */
    internal fun closeQuickActionsOf(key: Any) {
        if (quickActionsCard?.key == key) closeQuickActions()
    }

    /** Moves the menu's anchor to where the card [key] identifies sits, closing the menu once the card is out of sight. */
    internal fun placeQuickActionsCard(key: Any, card: LayoutCoordinates) {
        if (quickActionsCard?.key != key) return
        val overlay = overlayCoordinates?.takeIf { it.isAttached } ?: return
        val bounds = overlay.localBoundingBoxOf(card, clipBounds = true)
        if (bounds.isEmpty) closeQuickActions() else quickActionsAnchorState.value = bounds
    }

    internal fun pickQuickAction(action: EventQuickAction) {
        quickActionsCard?.let { onEventQuickAction.value?.invoke(it.event, action) }
    }

    /** Whether the card [key] identifies is the one held up, which the overlay draws in its place. */
    fun isHighlighting(key: Any): Boolean = highlight?.key == key

    /** Whether [event] is dragged, from any of its pieces: all of them move with it. */
    internal fun isDragging(event: EventSummaryUi.Normal): Boolean = isDragging && highlight?.event?.eventId == event.eventId

    /**
     * The drop target under [finger], or the nearest one: the finger can stray off them, like over a timeline's gutter.
     * Of the targets under it, the smallest is the one laid over the others, like an all-day band over a timeline.
     */
    private fun dropTargetAt(finger: Offset): EventDropTargetNode? {
        val overlay = overlayCoordinates?.takeIf { it.isAttached } ?: return null
        return dropTargets
            .mapNotNull { target -> target.visibleBounds(overlay)?.let { target to it } }
            .minWithOrNull(compareBy({ (_, bounds) -> bounds.distanceTo(finger) }, { (_, bounds) -> bounds.width * bounds.height }))
            ?.first
    }

    private fun Rect.distanceTo(point: Offset): Float {
        return (point - Offset(point.x.coerceIn(left, right), point.y.coerceIn(top, bottom))).getDistance()
    }

    /**
     * Springs [dragOffset] toward [target]. The finger moves every frame, faster than an animation restarted on
     * each move could ever get going, so a single spring keeps chasing the latest target instead.
     */
    private fun followFinger(target: Offset) {
        fingerTarget = target
        if (fingerFollowing?.isActive == true) return
        fingerFollowing = scope.launch {
            var velocity = Offset.Zero
            var lastFrame = withFrameNanos { it }
            while (true) {
                val frame = withFrameNanos { it }
                var remaining = ((frame - lastFrame) / NANOS_PER_SECOND).coerceAtMost(MAX_FRAME_SECONDS)
                lastFrame = frame
                var offset = dragOffsetAnimatable.value
                while (remaining > 0f) {
                    val step = remaining.coerceAtMost(SPRING_STEP_SECONDS)
                    val acceleration = (fingerTarget - offset) * BOUNCE_STIFFNESS - velocity * bounceDamping
                    velocity += acceleration * step
                    offset += velocity * step
                    remaining -= step
                }
                val isSettled = (fingerTarget - offset).getDistance() < SETTLED_DISTANCE &&
                    velocity.getDistance() < SETTLED_DISTANCE
                dragOffsetAnimatable.snapTo(if (isSettled) fingerTarget else offset)
                if (isSettled) break
            }
        }
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000f
        const val MAX_FRAME_SECONDS = 1f / 30f
        const val SPRING_STEP_SECONDS = 1f / 240f
        const val SETTLED_DISTANCE = 0.5f
        const val BOUNCE_STIFFNESS = Spring.StiffnessMedium
        val bounceDamping = 2f * BOUNCE_DAMPING_RATIO * sqrt(BOUNCE_STIFFNESS)
        fun <T> highlightSpring() = spring<T>(dampingRatio = HIGHLIGHT_DAMPING_RATIO, stiffness = Spring.StiffnessMediumLow)
    }
}

private data class QuickActionsCard(val event: EventSummaryUi.Normal, val key: Any)
