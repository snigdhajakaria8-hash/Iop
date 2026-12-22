package com.example.ui.theme

import android.view.SoundEffectConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.util.LocalGlassSoundPlayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Frosted liquid-glass segmented bar with a continuous sliding droplet capsule.
 * When [scrollPosition] is provided (e.g., from a HorizontalPager), the glass capsule
 * tracks swipe progress 1:1 with realistic mid-flight liquid stretch and specular shimmer.
 */
@Composable
fun LiquidGlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    soundEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    scrollPosition: Float? = null,
    scrollPositionProvider: (() -> Float)? = null,
    height: Dp = 42.dp
) {
    if (options.isEmpty()) return
    val palette = LocalLiquidGlassPalette.current
    val performanceMode = LocalPerformanceMode.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val soundPlayer = LocalGlassSoundPlayer.current
    val density = LocalDensity.current

    val clampedSelected = selectedIndex.coerceIn(0, options.lastIndex)
    val animatedIndex = animateFloatAsState(
        targetValue = clampedSelected.toFloat(),
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "glass_slider_index"
    )
    fun currentPos(): Float = (scrollPositionProvider?.invoke() ?: scrollPosition ?: animatedIndex.value)
        .coerceIn(0f, options.lastIndex.toFloat())

    val pillGlowColor = Color(0xFF38BDF8)

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        contentPadding = 4.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val slotWidthPx = totalWidthPx / options.size.toFloat()
            val maxStretchPx = with(density) { 8.dp.toPx() }
            val pillBaseBrush = remember(palette) {
                Brush.horizontalGradient(listOf(palette.pillActiveTop, palette.pillActiveBottom))
            }
            val pillSheenBrush = remember {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.08f)
                    )
                )
            }
            val pillBorderBrush = remember {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.White.copy(alpha = 0.35f)
                    )
                )
            }

            // Sliding liquid-glass droplet indicator (deferred position reads for smooth 120fps swipe)
            Box(
                modifier = Modifier
                    .offset {
                        val pos = currentPos()
                        val frac = (pos - floor(pos)).coerceIn(0f, 1f)
                        val midFlight = sin(frac * PI).toFloat()
                        val stretch = maxStretchPx * midFlight
                        val pw = (slotWidthPx + stretch).coerceAtMost(totalWidthPx)
                        val x = (pos * slotWidthPx - (pw - slotWidthPx) * 0.5f)
                            .coerceIn(0f, (totalWidthPx - pw).coerceAtLeast(0f))
                        IntOffset(x.roundToInt(), 0)
                    }
                    .width(with(density) { slotWidthPx.toDp() })
                    .fillMaxHeight()
                    .drawBehind {
                        val pos = currentPos()
                        val frac = (pos - floor(pos)).coerceIn(0f, 1f)
                        val midFlight = sin(frac * PI).toFloat()
                        val glowSpread = (2.2f + midFlight * 2.5f).dp.toPx()
                        val cr = size.height / 2f
                        val rings = if (performanceMode) 1 else 2
                        val ringW = glowSpread / rings
                        for (i in 0 until rings) {
                            val t = if (rings == 1) 0.5f else (i + 0.5f) / rings
                            val off = t * glowSpread
                            val falloff = if (rings == 1) 0.6f else (1f - t) * (1f - t)
                            val alpha = ((0.22f + midFlight * 0.20f) * falloff).coerceIn(0f, 0.42f)
                            drawRoundRect(
                                color = pillGlowColor.copy(alpha = alpha),
                                topLeft = Offset(-off, -off),
                                size = Size(size.width + off * 2f, size.height + off * 2f),
                                cornerRadius = CornerRadius(cr + off, cr + off),
                                style = Stroke(width = ringW + 0.5f)
                            )
                        }
                    }
                    .clip(RoundedCornerShape(50))
                    .background(pillBaseBrush)
                    .background(pillSheenBrush)
                    .border(width = 1.15.dp, brush = pillBorderBrush, shape = RoundedCornerShape(50))
            )

            // Tab labels layered cleanly above the sliding glass droplet
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                options.forEachIndexed { index, title ->
                    val isSelected = index == clampedSelected
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White else palette.textSecondary,
                        animationSpec = tween(160),
                        label = "seg_lbl_col"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (soundEnabled) {
                                        if (soundPlayer?.isReady == true) {
                                            soundPlayer.playTap()
                                        } else {
                                            view.playSoundEffect(SoundEffectConstants.CLICK)
                                        }
                                    }
                                    if (hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelect(index)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Horizontally scrollable liquid-glass slider bar for longer category lists
 * (such as Unit Converter's 8 unit types). Measures each chip's exact bounds and
 * glides a single translucent glass droplet capsule with spring physics and auto-centering.
 */
@Composable
fun LiquidGlassScrollableSliderBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    soundEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    itemTagPrefix: String = "slider_cat_"
) {
    if (options.isEmpty()) return
    val palette = LocalLiquidGlassPalette.current
    val performanceMode = LocalPerformanceMode.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val soundPlayer = LocalGlassSoundPlayer.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()

    val itemBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val clampedIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val targetBounds = itemBounds[clampedIndex] ?: (0f to 0f)

    // Keep as State objects so sliding never recomposes all category chips
    val animatedX = animateFloatAsState(
        targetValue = targetBounds.first,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 430f),
        label = "scroll_slider_x"
    )
    val animatedW = animateFloatAsState(
        targetValue = targetBounds.second,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 430f),
        label = "scroll_slider_w"
    )

    // Smoothly auto-scroll bar so active tab stays centered in view
    LaunchedEffect(clampedIndex, targetBounds) {
        if (targetBounds.second > 0f && scrollState.maxValue > 0) {
            val desired = (targetBounds.first + targetBounds.second * 0.5f - 180f).toInt()
                .coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(
                value = desired,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f)
            )
        }
    }

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        contentPadding = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
        ) {
            val pillGlowColor = Color(0xFF38BDF8)
            val movingDistPx = remember(density) { with(density) { 48.dp.toPx() } }
            val pillBaseBrush = remember(palette) {
                Brush.horizontalGradient(listOf(palette.pillActiveTop, palette.pillActiveBottom))
            }
            val pillSheenBrush = remember {
                Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                )
            }
            val pillBorderBrush = remember {
                Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.35f))
                )
            }

            if (targetBounds.second > 1f) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(animatedX.value.roundToInt(), 0) }
                        .layout { measurable, constraints ->
                            val wPx = animatedW.value.roundToInt().coerceAtLeast(0)
                            val placeable = measurable.measure(
                                constraints.copy(minWidth = wPx, maxWidth = wPx)
                            )
                            layout(placeable.width, placeable.height) {
                                placeable.placeRelative(0, 0)
                            }
                        }
                        .height(38.dp)
                        .drawBehind {
                            if (size.width <= 1f) return@drawBehind
                            val distance = abs(targetBounds.first - animatedX.value)
                            val movingFactor = (distance / movingDistPx).coerceIn(0f, 1f)
                            val glowSpread = (2f + movingFactor * 2.5f).dp.toPx()
                            val cr = size.height / 2f
                            val rings = if (performanceMode) 1 else 2
                            val ringW = glowSpread / rings
                            for (i in 0 until rings) {
                                val t = if (rings == 1) 0.5f else (i + 0.5f) / rings
                                val off = t * glowSpread
                                val falloff = if (rings == 1) 0.6f else (1f - t) * (1f - t)
                                val alpha = ((0.22f + movingFactor * 0.20f) * falloff).coerceIn(0f, 0.45f)
                                drawRoundRect(
                                    color = pillGlowColor.copy(alpha = alpha),
                                    topLeft = Offset(-off, -off),
                                    size = Size(size.width + off * 2f, size.height + off * 2f),
                                    cornerRadius = CornerRadius(cr + off, cr + off),
                                    style = Stroke(width = ringW + 0.5f)
                                )
                            }
                        }
                        .clip(RoundedCornerShape(50))
                        .background(pillBaseBrush)
                        .background(pillSheenBrush)
                        .border(width = 1.1.dp, brush = pillBorderBrush, shape = RoundedCornerShape(50))
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                options.forEachIndexed { index, label ->
                    val isSelected = index == clampedIndex
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White else palette.textSecondary,
                        animationSpec = tween(200),
                        label = "scroll_slider_txt"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .onGloballyPositioned { coords ->
                                val x = coords.positionInParent().x
                                val w = coords.size.width.toFloat()
                                val prev = itemBounds[index]
                                if (prev == null || abs(prev.first - x) > 0.5f || abs(prev.second - w) > 0.5f) {
                                    itemBounds[index] = x to w
                                }
                            }
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (soundEnabled) {
                                        if (soundPlayer?.isReady == true) {
                                            soundPlayer.playTap()
                                        } else {
                                            view.playSoundEffect(SoundEffectConstants.CLICK)
                                        }
                                    }
                                    if (hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelect(index)
                                }
                            )
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
