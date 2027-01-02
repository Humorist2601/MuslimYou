package com.ay.muslimyou

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

/**
 * The press feel of Brief You's hero card (PressFeel.kt there): while held the card squeezes a little, its corners tighten and its cookie
 * turns by one bump; let go, it springs back a little past its size. Pass [interaction] to the card's clickable, use [corner] for its shape,
 * [squeeze] on the card and [turn] on the cookie (turned back the other way inside, so the arrow stays upright).
 */
@Stable
class PressFeel internal constructor(
    val interaction: MutableInteractionSource,
    private val cornerState: State<Dp>,
    private val turnState: State<Float>,
    private val scaleState: State<Float>,
    private val progressState: State<Float>,
) {
    val corner: Dp get() = cornerState.value
    val turn: Float get() = turnState.value
    /** 0 at rest, 1 while held (springing a little past on the way back). */
    val progress: Float get() = progressState.value
    val scale: Float get() = scaleState.value

    fun Modifier.squeeze(): Modifier = graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun rememberPressFeel(rest: Dp, held: Dp, bumps: Int = 0, squeezeTo: Float = 0.96f): PressFeel {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bounce = spring<Float>(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
    val scale = animateFloatAsState(if (pressed) squeezeTo else 1f, bounce, label = "press size")
    val corner = animateDpAsState(if (pressed) held else rest, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "press corner")
    val turn = animateFloatAsState(if (pressed && bumps > 0) 360f / bumps else 0f, bounce, label = "press turn")
    val progress = animateFloatAsState(if (pressed) 1f else 0f, bounce, label = "press progress")
    return remember(interaction) { PressFeel(interaction, corner, turn, scale, progress) }
}

/** A click with a press feel for bar buttons and list rows: it squeezes a little while held and springs back a little past its size. */
fun Modifier.pressClick(squeezeTo: Float = 0.97f, enabled: Boolean = true, tick: Boolean = false, shape: androidx.compose.ui.graphics.Shape? = null, onLongClick: (() -> Unit)? = null, onClick: () -> Unit): Modifier = composed {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) squeezeTo else 1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "press")
    this.graphicsLayer { scaleX = scale; scaleY = scale; if (shape != null) { this.shape = shape; clip = true } }
        .combinedClickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current, enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onLongClick = onLongClick, onClick = { if (tick) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); onClick() })
}
