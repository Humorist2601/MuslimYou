package com.ay.muslimyou

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * The floating bar, the way Brief You's filter bar works: a solid pill with the three pages. The chosen page is an accent pill with its
 * name; it slides to a tapped page with a little wobble, follows the pages while you swipe them, and can be dragged along the bar with a
 * finger, ticking at each page. Each button's name is as wide as the pill is near it, and the icon turns from outline to filled as the pill
 * arrives. The row is drawn twice, once in the bar's colours and once, clipped to the pill, in the pill's colours. Ported from
 * BriefFilterBar.kt (see NavPill.kt for where the movement maths comes from).
 */
val BAR_TABS = listOf(Tab.Home, Tab.Quran, Tab.Hadith, Tab.Dua)

private val BarHeight = 64.dp

private val Tab.mIcon: MIcon get() = when (this) { Tab.Home -> MIcon.MOSQUE; Tab.Quran -> MIcon.MENU_BOOK; Tab.Dua -> MIcon.VOLUNTEER_ACTIVISM; else -> MIcon.ARTICLE }

/** One place on a bar: its name and its icon (drawn outline, and filled when the pill is on it). */
class BarItem(val label: String, val icon: MIcon)

private val APP_ITEMS = BAR_TABS.map { BarItem(it.label, it.mIcon) }

@Composable
fun FloatingBar(p: Pal, pagerState: PagerState, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) =
    PillBar(p, APP_ITEMS, pagerState.currentPage, pagerState, onSelect, modifier, onReselect = { ToTop.ask(it) })

/**
 * The bar itself, for any set of places. With a [pagerState] the pill also follows the pages while they are swiped; without one (the
 * Quran sheet's bar) the pill only moves by tap or drag, and [chosen] is the place showing.
 */
@Composable
fun PillBar(p: Pal, items: List<BarItem>, chosen: Int, pagerState: PagerState?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, container: Boolean = true, onReselect: (Int) -> Unit = {}) {
    val view = LocalView.current
    val count = items.size
    val selected = chosen.coerceIn(0, count - 1)
    val geometry = remember { BarGeometry(count) }
    val interactions = remember { List(count) { MutableInteractionSource() } }
    val scope = rememberCoroutineScope()
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnReselect by rememberUpdatedState(onReselect)
    var dragging by remember { mutableStateOf(false) }
    // a page chosen on the bar (a tap, or a drag let go) moves the pill by itself and the pages then slide to it; only a swipe of the pages drives the pill
    var chosenOnBar by remember { mutableStateOf(false) }
    val pagerDragged = pagerState?.interactionSource?.collectIsDraggedAsState()?.value ?: false
    val pagerScrolling = pagerState?.isScrollInProgress ?: false
    LaunchedEffect(pagerDragged) { if (pagerDragged) chosenOnBar = false }
    LaunchedEffect(pagerScrolling) { if (!pagerScrolling) chosenOnBar = false }
    var dragPosition by remember { mutableFloatStateOf(selected.toFloat()) }
    val settle = remember { Animatable(selected.toFloat()) }
    fun pagerPosition(): Float =
        if (pagerState == null) selected.toFloat() else (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, (count - 1).toFloat())
    fun followsPages(): Boolean = pagerState != null && pagerState.isScrollInProgress && !chosenOnBar && !dragging
    val following = followsPages()
    // the pill's three sources (a finger, the pages, the settling spring) must agree at every hand-over, or the pill jumps
    LaunchedEffect(following) {
        if (following) snapshotFlow { pagerPosition() }.collect { settle.snapTo(it) }
    }
    LaunchedEffect(selected, following) {
        if (!following) settle.animateTo(selected.toFloat(), spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
    }
    fun position(): Float = when {
        dragging -> dragPosition
        followsPages() -> pagerPosition()
        else -> settle.value
    }
    val jiggle = rememberNavPillJiggle { position() }
    val shownIndex by remember { derivedStateOf { NavPillMath.nearestIndex(position(), count) } }

    fun centreOf(i: Int) = geometry.lefts[i] + geometry.widths[i] / 2f
    fun pillCentre(pos: Float): Float {
        val q = pos.coerceIn(0f, (count - 1).toFloat())
        val i0 = q.toInt().coerceIn(0, count - 1)
        val i1 = (i0 + 1).coerceAtMost(count - 1)
        return centreOf(i0) + (centreOf(i1) - centreOf(i0)) * (q - i0)
    }
    // the buttons change width with the position, so the position under the finger is walked towards from where it was, a step at a time
    fun positionForCentre(x: Float, from: Float): Float {
        var pos = from.coerceIn(0f, (count - 1).toFloat())
        repeat(3) {
            val i0 = pos.toInt().coerceIn(0, (count - 2).coerceAtLeast(0))
            val pitch = (centreOf((i0 + 1).coerceAtMost(count - 1)) - centreOf(i0)).coerceAtLeast(1f)
            pos = (pos + (x - pillCentre(pos)) / pitch).coerceIn(0f, (count - 1).toFloat())
        }
        return pos
    }

    val barColor = Color(p.card)
    Box(
        modifier = modifier
            .then(if (container) Modifier.shadow(6.dp, CircleShape) else Modifier)
            .clip(CircleShape)
            .then(if (container) Modifier.background(barColor) else Modifier)
            .height(BarHeight)
            .selectableGroup()
            .pointerInput(count) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // a tap is handled by the button itself; only a sideways drag moves the pill
                    val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: return@awaitEachGesture
                    val from = position()
                    val grab = start.position.x - pillCentre(from)
                    val held = abs(grab) <= geometry.widths[NavPillMath.nearestIndex(from, count)] / 2f
                    val grabOffset = if (held) grab else 0f
                    dragPosition = from
                    dragging = true
                    dragPosition = positionForCentre(start.position.x - grabOffset, from)
                    var tick = NavPillMath.nearestIndex(dragPosition, count)
                    val finished = horizontalDrag(start.id) { change ->
                        dragPosition = positionForCentre(change.position.x - grabOffset, dragPosition)
                        change.consume()
                        val index = NavPillMath.closestIndexWithHysteresis(tick, dragPosition, count)
                        if (index != tick) {
                            tick = index
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    }
                    val target = NavPillMath.nearestIndex(dragPosition, count)
                    val current = currentSelected
                    val dropped = dragPosition
                    // the pill is handed over to the settling spring from where it was dropped
                    scope.launch {
                        settle.snapTo(dropped)
                        dragging = false
                        if (!finished || target == current) {
                            settle.animateTo(current.toFloat(), spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
                        }
                    }
                    if (finished && target != current) {
                        chosenOnBar = true
                        currentOnSelect(target)
                    } else if (finished && target == current) currentOnReselect(target)
                }
            },
    ) {
        BarRow(geometry = geometry) {
            items.forEachIndexed { index, item ->
                BarButton(
                    item = item, p = p, selected = index == shownIndex, onPill = false,
                    amount = { NavPillMath.proximity(position(), index) }, interaction = interactions[index],
                ) {
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    if (index != selected) chosenOnBar = true // the page only moves for a different page
                    if (index == selected) currentOnReselect(index)
                    onSelect(index)
                }
            }
        }
        BarRow(
            geometry = null,
            modifier = Modifier.clearAndSetSemantics {}.drawWithContent {
                // the pill, between the two buttons the position is between, with the wobble: it fills itself with its colour and shows
                // the pill-coloured copy of the row inside it
                val pos = position().coerceIn(0f, (count - 1).toFloat())
                val i0 = pos.toInt().coerceIn(0, count - 1)
                val i1 = (i0 + 1).coerceAtMost(count - 1)
                val f = pos - i0
                val w = geometry.widths[i0] + (geometry.widths[i1] - geometry.widths[i0]) * f
                if (w > 0f) {
                    val x = geometry.lefts[i0] + (geometry.lefts[i1] - geometry.lefts[i0]) * f
                    val h = 48.dp.toPx()
                    val hw = w / 2f * jiggle.scaleX
                    val hh = h / 2f * jiggle.scaleY
                    val cx = x + w / 2f
                    val cy = size.height / 2f
                    val pill = Path().apply { addRoundRect(RoundRect(cx - hw, cy - hh, cx + hw, cy + hh, CornerRadius(minOf(hw, hh)))) }
                    clipPath(pill) {
                        drawRect(Color(p.cont))
                        this@drawWithContent.drawContent()
                    }
                }
            },
        ) {
            items.forEachIndexed { index, item ->
                BarButton(
                    item = item, p = p, selected = false, onPill = true,
                    amount = { NavPillMath.proximity(position(), index) }, interaction = interactions[index], onClick = null,
                )
            }
        }
    }
}

/** Where the buttons are in the row, written during its layout (see [BarRow]). */
private class BarGeometry(count: Int) {
    val lefts = FloatArray(count)
    val widths = FloatArray(count)
}

/** The row of buttons, 8 dp in from the bar's ends and 4 dp apart; it writes where each button is into [geometry] as it places them. */
@Composable
private fun BarRow(geometry: BarGeometry?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val pad = 8.dp.roundToPx()
        val gap = 4.dp.roundToPx()
        val placeables = measurables.map { it.measure(Constraints()) }
        val width = pad * 2 + placeables.sumOf { it.width } + gap * (placeables.size - 1).coerceAtLeast(0)
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else BarHeight.roundToPx()
        layout(width.coerceIn(constraints.minWidth, constraints.maxWidth), height) {
            var x = pad
            placeables.forEachIndexed { i, placeable ->
                placeable.placeRelative(x, (height - placeable.height) / 2)
                geometry?.let { it.lefts[i] = x.toFloat(); it.widths[i] = placeable.width.toFloat() }
                x += placeable.width + gap
            }
        }
    }
}

@Composable
private fun BarButton(
    item: BarItem,
    p: Pal,
    selected: Boolean,
    onPill: Boolean,
    amount: () -> Float,
    interaction: MutableInteractionSource,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?,
) {
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.6f, stiffness = 800f), label = "tab press")
    // the bar's own colours, or the pill's in the copy that shows inside the pill
    val content = if (onPill) Color(p.onCont) else Color(p.mut)
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .height(48.dp)
            .clip(CircleShape)
            .then(
                if (onClick != null) Modifier.selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
                else Modifier,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // outline into filled as the pill comes (the same blend in both copies of the row, so the pill's edge never cuts an icon)
        Box(Modifier.size(24.dp).semantics { if (!onPill) contentDescription = item.label }) {
            Canvas(Modifier.size(24.dp).graphicsLayer { alpha = 1f - amount() }) { drawMIcon(item.icon, content, filled = false) }
            Canvas(Modifier.size(24.dp).graphicsLayer { alpha = amount() }) { drawMIcon(item.icon, content, filled = true) }
        }
        // the name is as wide as the pill is near this button, and is only drawn in the pill's copy of the row
        Text(
            text = item.label,
            color = content,
            style = TextStyle(fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, fontFamily = Sans),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints())
                    val w = (placeable.width * amount()).roundToInt()
                    layout(w, placeable.height) { placeable.placeRelative(0, 0) }
                }
                .clipToBounds()
                .graphicsLayer { alpha = if (onPill) amount() else 0f }
                .padding(start = 8.dp, end = 4.dp),
        )
    }
}
