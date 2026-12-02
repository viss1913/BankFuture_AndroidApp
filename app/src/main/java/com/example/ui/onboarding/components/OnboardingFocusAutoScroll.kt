package com.example.ui.onboarding.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Coordinates automatic top-docking scroll whenever any input field inside the onboarding
 * questionnaire receives focus (or the soft keyboard opens for an already-focused field),
 * so the tapped field glides toward the top of the viewport and the fields/buttons below it
 * remain clearly visible above the keyboard.
 */
@Stable
class OnboardingFocusAutoScrollController(
    val scrollState: ScrollState
) {
    var containerCoords by mutableStateOf<LayoutCoordinates?>(null)
    var activeTargetCoords by mutableStateOf<LayoutCoordinates?>(null)
        private set
    var activeTopMarginDp by mutableStateOf(12.dp)
        private set
    var requestToken by mutableIntStateOf(0)
        private set
    var isDockingActive by mutableStateOf(false)
        private set

    fun requestScrollTo(
        targetCoords: LayoutCoordinates?,
        topMarginDp: Dp = 12.dp
    ) {
        if (targetCoords == null || !targetCoords.isAttached) return
        activeTargetCoords = targetCoords
        activeTopMarginDp = topMarginDp
        isDockingActive = true
        requestToken++
    }

    fun onFieldFocusChanged(
        isFocused: Boolean,
        anchorCoords: LayoutCoordinates?,
        topMarginDp: Dp = 12.dp
    ) {
        if (isFocused) {
            requestScrollTo(anchorCoords, topMarginDp)
        } else {
            clearTargetIfMatches(anchorCoords)
        }
    }

    fun clearTargetIfMatches(anchorCoords: LayoutCoordinates?) {
        if (anchorCoords != null && activeTargetCoords == anchorCoords) {
            activeTargetCoords = null
            isDockingActive = false
        }
    }

    fun retriggerForActiveTarget() {
        val current = activeTargetCoords ?: return
        if (!current.isAttached) return
        isDockingActive = true
        requestToken++
    }

    fun releaseDocking() {
        isDockingActive = false
    }

    fun reset() {
        isDockingActive = false
        activeTargetCoords = null
    }
}

val LocalOnboardingFocusAutoScroll =
    compositionLocalOf<OnboardingFocusAutoScrollController?> { null }

internal fun computeTopDockScrollTarget(
    targetTopInContentPx: Float,
    topMarginPx: Float,
    maxScrollPx: Int
): Int {
    if (maxScrollPx <= 0) return 0
    return (targetTopInContentPx - topMarginPx)
        .roundToInt()
        .coerceIn(0, maxScrollPx)
}

@Composable
fun ProvideOnboardingFocusAutoScroll(
    scrollState: ScrollState,
    resetKey: Any? = Unit,
    content: @Composable (OnboardingFocusAutoScrollController) -> Unit
) {
    val controller = remember(scrollState) {
        OnboardingFocusAutoScrollController(scrollState)
    }
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isImeVisible = imeBottomPx > 0
    var wasImeVisible by remember { mutableStateOf(false) }

    LaunchedEffect(resetKey) {
        controller.reset()
    }

    // Re-dock if the keyboard reopens while an input field still holds focus
    LaunchedEffect(isImeVisible) {
        if (isImeVisible && !wasImeVisible) {
            controller.retriggerForActiveTarget()
        }
        wasImeVisible = isImeVisible
    }

    // Immediately yield scroll control if the user manually drags the list
    LaunchedEffect(scrollState) {
        scrollState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                controller.releaseDocking()
            }
        }
    }

    // Settle scroll to dock the focused field near the top whenever focus changes
    // or IME height / scroll maxValue updates while docking is active.
    LaunchedEffect(
        controller.requestToken,
        controller.isDockingActive,
        controller.activeTargetCoords,
        controller.containerCoords,
        imeBottomPx,
        scrollState.maxValue
    ) {
        if (!controller.isDockingActive) return@LaunchedEffect
        val root = controller.containerCoords ?: return@LaunchedEffect
        val target = controller.activeTargetCoords ?: return@LaunchedEffect
        if (!root.isAttached || !target.isAttached) return@LaunchedEffect

        val topMarginPx = with(density) { controller.activeTopMarginDp.toPx() }
        withFrameNanos { }
        // Wait briefly so BasicTextField's internal BringIntoView and IME frame resize settle first
        delay(105L)

        if (!root.isAttached || !target.isAttached) return@LaunchedEffect
        val rawTargetY = root.localPositionOf(target, Offset.Zero).y
        val desiredScroll = computeTopDockScrollTarget(
            targetTopInContentPx = rawTargetY,
            topMarginPx = topMarginPx,
            maxScrollPx = scrollState.maxValue
        )

        if (abs(scrollState.value - desiredScroll) > 4) {
            scrollState.animateScrollTo(
                value = desiredScroll,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
        }
    }

    // Release docking lock after IME animation settles so later layout changes do not jump
    LaunchedEffect(controller.requestToken, imeBottomPx) {
        if (controller.isDockingActive) {
            delay(950L)
            controller.releaseDocking()
        }
    }

    CompositionLocalProvider(LocalOnboardingFocusAutoScroll provides controller) {
        content(controller)
    }
}

/**
 * Automatically scrolls the enclosing onboarding scrollable container upwards when this
 * focusable input field gains focus, positioning it near the top so subsequent fields remain visible.
 */
fun Modifier.autoScrollToTopOnFocus(
    topMarginDp: Dp = 12.dp
): Modifier = composed {
    val controller = LocalOnboardingFocusAutoScroll.current
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var wasFocused by remember { mutableStateOf(false) }

    this
        .onGloballyPositioned { coords = it }
        .onFocusChanged { focusState ->
            val nowFocused = focusState.isFocused
            if (nowFocused != wasFocused) {
                wasFocused = nowFocused
                controller?.onFieldFocusChanged(
                    isFocused = nowFocused,
                    anchorCoords = coords,
                    topMarginDp = topMarginDp
                )
            }
        }
}
