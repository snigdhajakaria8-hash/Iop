package com.example.ui.theme

import android.view.SoundEffectConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.util.LocalGlassSoundPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiquidGlassAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val performanceMode = LocalPerformanceMode.current

    // In Performance Mode skip the infinite transition completely (0% idle GPU/CPU)
    val phaseState = if (!performanceMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "aurora_motion")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase"
        )
    } else {
        null
    }

    val bgBrush = remember(palette) {
        Brush.verticalGradient(colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom))
    }
    val orbCyanAlpha = if (palette.isDark) 0.42f else 0.36f
    val orbBlueAlpha = if (palette.isDark) 0.48f else 0.34f
    val orbVioletAlpha = if (palette.isDark) 0.44f else 0.34f
    val ribbonPath = remember { Path() }
    val ribbonBrush = remember(palette) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.40f),
                palette.orbCyan.copy(alpha = if (palette.isDark) 0.16f else 0.30f),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val orb1Radius = w * 0.80f
                val orb2Radius = w * 0.82f
                val orb3Radius = w * 0.80f
                // Pre-build radial gradient brushes once per size/palette (ZERO allocations per frame)
                val orb1Brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to palette.orbCyan.copy(alpha = orbCyanAlpha),
                        0.45f to palette.orbCyan.copy(alpha = orbCyanAlpha * 0.38f),
                        1f to Color.Transparent
                    ),
                    center = Offset.Zero,
                    radius = orb1Radius
                )
                val orb2Brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to palette.orbBlue.copy(alpha = orbBlueAlpha),
                        0.45f to palette.orbBlue.copy(alpha = orbBlueAlpha * 0.38f),
                        1f to Color.Transparent
                    ),
                    center = Offset.Zero,
                    radius = orb2Radius
                )
                val orb3Brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to palette.orbViolet.copy(alpha = orbVioletAlpha),
                        0.45f to palette.orbViolet.copy(alpha = orbVioletAlpha * 0.38f),
                        1f to Color.Transparent
                    ),
                    center = Offset.Zero,
                    radius = orb3Radius
                )
                val ribbonStroke = Stroke(width = 2.5.dp.toPx())

                onDrawBehind {
                    val phase = phaseState?.value ?: 0.6f
                    val cosP = cos(phase)
                    val sinP = sin(phase)

                    withTransform({
                        translate(
                            left = w * (0.22f + 0.08f * cosP),
                            top = h * (0.16f + 0.05f * sinP)
                        )
                    }) {
                        drawCircle(brush = orb1Brush, radius = orb1Radius, center = Offset.Zero)
                    }

                    withTransform({
                        translate(
                            left = w * (0.82f - 0.07f * sinP),
                            top = h * (0.42f + 0.06f * cosP)
                        )
                    }) {
                        drawCircle(brush = orb2Brush, radius = orb2Radius, center = Offset.Zero)
                    }

                    withTransform({
                        translate(
                            left = w * (0.68f + 0.09f * cos(phase + 1.4f)),
                            top = h * (0.86f - 0.05f * sin(phase + 1.4f))
                        )
                    }) {
                        drawCircle(brush = orb3Brush, radius = orb3Radius, center = Offset.Zero)
                    }

                    if (!performanceMode) {
                        ribbonPath.reset()
                        ribbonPath.moveTo(0f, h * 0.24f)
                        ribbonPath.cubicTo(
                            w * 0.35f, h * (0.09f + 0.02f * sinP),
                            w * 0.65f, h * (0.34f - 0.02f * cosP),
                            w, h * 0.14f
                        )
                        drawPath(
                            path = ribbonPath,
                            brush = ribbonBrush,
                            style = ribbonStroke
                        )
                    }
                }
            }
    ) {
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    accentGradient: Pair<Color, Color>? = null,
    borderColorOverride: Color? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val fillBrush = remember(palette, elevated, accentGradient) {
        if (accentGradient != null) {
            Brush.linearGradient(colors = listOf(accentGradient.first, accentGradient.second))
        } else if (elevated) {
            Brush.linearGradient(
                colors = listOf(palette.glassElevatedTop, palette.glassElevatedBottom),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(palette.glassFillTop, palette.glassFillBottom),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    val borderBrush = remember(palette, borderColorOverride) {
        if (borderColorOverride != null) {
            Brush.linearGradient(listOf(borderColorOverride, borderColorOverride.copy(alpha = 0.35f)))
        } else {
            Brush.linearGradient(
                colors = listOf(
                    palette.glassBorderTop,
                    palette.glassBorderTop.copy(alpha = 0.25f),
                    palette.glassBorderBottom
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    val specularAlpha = if (palette.isDark) 0.40f else 0.75f

    Box(
        modifier = modifier
            .then(
                if (elevated) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.28f),
                        spotColor = palette.orbBlue.copy(alpha = 0.28f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(fillBrush)
            .drawWithCache {
                val highlightBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = specularAlpha),
                        Color.Transparent
                    ),
                    startX = size.width * 0.1f,
                    endX = size.width * 0.9f
                )
                val y = 1.5.dp.toPx()
                val strokeW = 1.8.dp.toPx()
                onDrawBehind {
                    drawLine(
                        brush = highlightBrush,
                        start = Offset(size.width * 0.1f, y),
                        end = Offset(size.width * 0.9f, y),
                        strokeWidth = strokeW
                    )
                }
            }
            .border(width = 1.15.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

enum class GlassButtonStyle {
    DIGIT,
    FUNCTION,
    OPERATOR,
    EQUALS,
    EMERALD
}

private class BounceJobHolder(
    var job: Job? = null,
    var handledByPointer: Boolean = false,
    var sideSign: Float = 1f
)

/**
 * Reusable zero-delay press-into-underside + elastic bouncy rebound modifier for compact pills
 * and icon buttons. Observes raw pointer events on [PointerEventPass.Initial] without consuming
 * them, so even ultra-fast, light taps inside HorizontalPager/scroll containers always bounce.
 */
@Composable
fun Modifier.bouncyPress(
    @Suppress("UNUSED_PARAMETER") interactionSource: MutableInteractionSource,
    pressDepthDp: Float = 6.5f,
    pressScaleX: Float = 0.88f,
    pressScaleY: Float = 0.78f
): Modifier {
    val scope = rememberCoroutineScope()
    val scaleX = remember { Animatable(1f) }
    val scaleY = remember { Animatable(1f) }
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val tilt = remember { Animatable(0f) }
    val jobHolder = remember { BounceJobHolder() }

    return this
        .pointerInput(pressDepthDp, pressScaleX, pressScaleY) {
            val slop = viewConfiguration.touchSlop * 1.4f
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                val startPos = down.position
                var cancelled = false

                // Instant press down at t = 0ms (bypasses Compose's 100ms scroll-container delay)
                jobHolder.job?.cancel()
                jobHolder.job = scope.launch {
                    launch {
                        scaleX.animateTo(
                            targetValue = pressScaleX,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 1350f)
                        )
                    }
                    launch {
                        scaleY.animateTo(
                            targetValue = pressScaleY,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 1350f)
                        )
                    }
                    launch {
                        offsetY.animateTo(
                            targetValue = pressDepthDp,
                            animationSpec = spring(dampingRatio = 0.68f, stiffness = 1400f)
                        )
                    }
                    launch {
                        offsetX.animateTo(0f, tween(45))
                    }
                    launch {
                        tilt.animateTo(0f, tween(45))
                    }
                }

                // Track until finger lifts or user clearly drags/swipes past touchSlop
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val active = event.changes.firstOrNull { it.pressed }
                    if (active == null) break
                    if ((active.position - startPos).getDistance() > slop) {
                        cancelled = true
                        break
                    }
                }

                jobHolder.job?.cancel()
                if (cancelled) {
                    jobHolder.job = scope.launch {
                        launch { scaleX.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 620f)) }
                        launch { scaleY.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 620f)) }
                        launch { offsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 620f)) }
                        launch { offsetY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 620f)) }
                        launch { tilt.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 620f)) }
                    }
                } else {
                    // Alternate left/right spring swing each tap simultaneously with vertical hop
                    val dir = jobHolder.sideSign
                    jobHolder.sideSign = -dir
                    jobHolder.job = scope.launch {
                        if (offsetY.value < pressDepthDp * 0.72f) {
                            val dipX = launch { scaleX.animateTo(pressScaleX, tween(34)) }
                            val dipY = launch { scaleY.animateTo(pressScaleY, tween(34)) }
                            val dipO = launch { offsetY.animateTo(pressDepthDp, tween(34)) }
                            dipX.join(); dipY.join(); dipO.join()
                        }
                        launch {
                            scaleY.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.21f, stiffness = 270f),
                                initialVelocity = 10.5f
                            )
                        }
                        launch {
                            scaleX.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.25f, stiffness = 240f),
                                initialVelocity = -3.8f
                            )
                        }
                        launch {
                            offsetY.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.22f, stiffness = 280f),
                                initialVelocity = -175f
                            )
                        }
                        launch {
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.20f, stiffness = 310f),
                                initialVelocity = dir * 145f
                            )
                        }
                        launch {
                            tilt.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.22f, stiffness = 290f),
                                initialVelocity = dir * 85f
                            )
                        }
                    }
                }
            }
        }
        .graphicsLayer {
            this.scaleX = scaleX.value
            this.scaleY = scaleY.value
            this.translationX = offsetX.value * density
            this.translationY = offsetY.value * density
            this.rotationZ = tilt.value
        }
}

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassButtonStyle = GlassButtonStyle.DIGIT,
    shape: Shape = CircleShape,
    soundEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    enabled: Boolean = true,
    transparent: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val performanceMode = LocalPerformanceMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()

    val scaleX = remember { Animatable(1f) }
    val scaleY = remember { Animatable(1f) }
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val tilt = remember { Animatable(0f) }
    val pressDepth = remember { Animatable(0f) }
    val glowBurst = remember { Animatable(0f) }
    val jobHolder = remember { BounceJobHolder() }

    fun launchSinkDown() {
        jobHolder.job?.cancel()
        jobHolder.job = scope.launch {
            launch {
                scaleX.animateTo(
                    targetValue = 0.88f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 1350f)
                )
            }
            launch {
                scaleY.animateTo(
                    targetValue = 0.74f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 1350f)
                )
            }
            launch {
                offsetY.animateTo(
                    targetValue = 9.5f,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 1400f)
                )
            }
            launch {
                offsetX.animateTo(0f, tween(45))
            }
            launch {
                tilt.animateTo(0f, tween(45))
            }
            launch {
                pressDepth.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 48))
            }
            launch {
                glowBurst.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 48))
            }
        }
    }

    fun launchBounceHop() {
        val dir = jobHolder.sideSign
        jobHolder.sideSign = -dir
        jobHolder.job?.cancel()
        jobHolder.job = scope.launch {
            // Even a feather-light 1ms tap always sinks cleanly inward before hopping up & side-to-side!
            if (offsetY.value < 6.8f) {
                val dipX = launch { scaleX.animateTo(0.88f, tween(36)) }
                val dipY = launch { scaleY.animateTo(0.74f, tween(36)) }
                val dipO = launch { offsetY.animateTo(9.5f, tween(36)) }
                val dipP = launch { pressDepth.animateTo(1f, tween(36)) }
                val dipG = launch { glowBurst.animateTo(1f, tween(36)) }
                dipX.join(); dipY.join(); dipO.join(); dipP.join(); dipG.join()
            }
            launch {
                scaleY.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.20f, stiffness = 260f),
                    initialVelocity = 11.5f
                )
            }
            launch {
                scaleX.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.24f, stiffness = 230f),
                    initialVelocity = -4.2f
                )
            }
            launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.21f, stiffness = 260f),
                    initialVelocity = -255f
                )
            }
            // Simultaneous left-right spring swing + subtle jelly tilt
            launch {
                offsetX.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.19f, stiffness = 310f),
                    initialVelocity = dir * 195f
                )
            }
            launch {
                tilt.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.21f, stiffness = 290f),
                    initialVelocity = dir * 110f
                )
            }
            launch {
                pressDepth.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.42f, stiffness = 340f)
                )
            }
            launch {
                glowBurst.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.58f, stiffness = 190f)
                )
            }
        }
    }

    fun launchCancelSettle() {
        jobHolder.job?.cancel()
        jobHolder.job = scope.launch {
            launch { scaleX.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 620f)) }
            launch { scaleY.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 620f)) }
            launch { offsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 620f)) }
            launch { offsetY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 620f)) }
            launch { tilt.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 620f)) }
            launch { pressDepth.animateTo(0f, tween(110)) }
            launch { glowBurst.animateTo(0f, tween(120)) }
        }
    }

    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val soundPlayer = LocalGlassSoundPlayer.current

    val (topColor, bottomColor, borderTop) = if (transparent) {
        when (style) {
            GlassButtonStyle.DIGIT -> Triple(
                Color.Transparent,
                Color.White.copy(alpha = if (palette.isDark) 0.04f else 0.06f),
                Color.White.copy(alpha = if (palette.isDark) 0.72f else 0.88f)
            )
            GlassButtonStyle.FUNCTION -> Triple(
                Color.Transparent,
                Color.White.copy(alpha = if (palette.isDark) 0.07f else 0.10f),
                Color.White.copy(alpha = if (palette.isDark) 0.78f else 0.90f)
            )
            GlassButtonStyle.OPERATOR -> Triple(
                palette.operatorTop.copy(alpha = 0.14f),
                palette.operatorBottom.copy(alpha = 0.05f),
                palette.operatorTop.copy(alpha = 0.85f)
            )
            GlassButtonStyle.EQUALS -> Triple(
                palette.equalsTop.copy(alpha = 0.18f),
                palette.equalsBottom.copy(alpha = 0.07f),
                palette.equalsTop.copy(alpha = 0.90f)
            )
            GlassButtonStyle.EMERALD -> Triple(
                palette.emeraldTop.copy(alpha = 0.16f),
                palette.emeraldBottom.copy(alpha = 0.06f),
                palette.emeraldTop.copy(alpha = 0.88f)
            )
        }
    } else {
        when (style) {
            GlassButtonStyle.DIGIT -> Triple(
                palette.glassFillTop,
                palette.glassFillBottom,
                Color.White.copy(alpha = 0.90f)
            )
            GlassButtonStyle.FUNCTION -> Triple(
                palette.glassElevatedTop,
                palette.glassElevatedBottom,
                Color.White.copy(alpha = 0.92f)
            )
            GlassButtonStyle.OPERATOR -> Triple(
                palette.operatorTop,
                palette.operatorBottom,
                Color.White.copy(alpha = 0.95f)
            )
            GlassButtonStyle.EQUALS -> Triple(
                palette.equalsTop,
                palette.equalsBottom,
                Color.White.copy(alpha = 0.98f)
            )
            GlassButtonStyle.EMERALD -> Triple(
                palette.emeraldTop,
                palette.emeraldBottom,
                Color.White.copy(alpha = 0.95f)
            )
        }
    }

    val glowColor = when (style) {
        GlassButtonStyle.DIGIT -> palette.orbCyan
        GlassButtonStyle.FUNCTION -> palette.orbBlue
        GlassButtonStyle.OPERATOR -> palette.operatorTop.copy(alpha = 1f)
        GlassButtonStyle.EQUALS -> palette.equalsTop.copy(alpha = 1f)
        GlassButtonStyle.EMERALD -> palette.emeraldTop.copy(alpha = 1f)
    }

    val undersideColor = if (transparent) {
        if (palette.isDark) Color.Black.copy(alpha = 0.14f) else palette.textPrimary.copy(alpha = 0.06f)
    } else {
        if (palette.isDark) Color.Black.copy(alpha = 0.36f) else palette.textPrimary.copy(alpha = 0.16f)
    }

    val idleGlowAlpha = when (style) {
        GlassButtonStyle.OPERATOR, GlassButtonStyle.EQUALS, GlassButtonStyle.EMERALD -> 0.65f
        GlassButtonStyle.FUNCTION -> 0.44f
        GlassButtonStyle.DIGIT -> 0.40f
    }

    val fillBrush = remember(topColor, bottomColor) {
        Brush.linearGradient(
            colors = listOf(topColor, bottomColor),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }
    val borderBrush = remember(borderTop, glowColor) {
        Brush.linearGradient(
            colors = listOf(
                borderTop,
                glowColor.copy(alpha = 0.65f),
                Color.White.copy(alpha = 0.45f)
            )
        )
    }

    // Outer Box stays anchored so touch hit-area never shifts during bounce
    Box(
        modifier = modifier
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val slop = viewConfiguration.touchSlop * 1.4f
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    val startPos = down.position
                    var cancelled = false
                    jobHolder.handledByPointer = true

                    // Zero-delay inward sink right when finger touches (works inside HorizontalPager!)
                    launchSinkDown()

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val active = event.changes.firstOrNull { it.pressed }
                        if (active == null) break
                        if ((active.position - startPos).getDistance() > slop) {
                            cancelled = true
                            break
                        }
                    }

                    if (cancelled) {
                        jobHolder.handledByPointer = false
                        launchCancelSettle()
                    } else {
                        launchBounceHop()
                    }
                }
            }
            .drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                val baseRadius = when (outline) {
                    is Outline.Rounded -> outline.roundRect.topLeftCornerRadius
                    else -> CornerRadius.Zero
                }
                val lipDepthPx = 4.6.dp.toPx()
                onDrawBehind {
                    // 3D underside socket/lip visible beneath the key so pressing sinks into it
                    drawRoundRect(
                        color = undersideColor,
                        topLeft = Offset(0f, lipDepthPx),
                        size = size,
                        cornerRadius = baseRadius
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    if (soundEnabled) {
                        if (soundPlayer?.isReady == true) {
                            soundPlayer.playTap(isActionKey = style != GlassButtonStyle.DIGIT)
                        } else {
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                        }
                    }
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    // Fallback bounce for accessibility / keyboard / automated clicks
                    if (!jobHolder.handledByPointer) {
                        launchBounceHop()
                    } else {
                        jobHolder.handledByPointer = false
                    }
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Animated inner key cap that sinks underneath on press and pops/bounces back up on release
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    this.scaleX = scaleX.value
                    this.scaleY = scaleY.value
                    this.translationX = offsetX.value * density
                    this.translationY = offsetY.value * density
                    this.rotationZ = tilt.value
                    alpha = if (enabled) 1f else 0.5f
                }
                .drawWithCache {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val baseRadius = when (outline) {
                        is Outline.Rounded -> outline.roundRect.topLeftCornerRadius
                        else -> CornerRadius.Zero
                    }
                    val glowStrokeBase = 4.2.dp.toPx()
                    val burstExtra = 5.4.dp.toPx()
                    val flashBrush = Brush.linearGradient(
                        colors = listOf(Color.White, glowColor),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                    onDrawBehind {
                        val currentBurst = glowBurst.value
                        val maxSpread = glowStrokeBase + currentBurst * burstExtra
                        val rings = if (performanceMode) 1 else 2
                        val ringWidth = maxSpread / rings
                        for (i in 0 until rings) {
                            val t = if (rings == 1) 0.5f else (i + 0.5f) / rings
                            val offset = t * maxSpread
                            val falloff = if (rings == 1) 0.55f else (1f - t) * (1f - t)
                            val ringAlpha = ((idleGlowAlpha * 0.42f + currentBurst * 0.52f) * falloff)
                                .coerceIn(0f, 0.76f)
                            drawRoundRect(
                                color = glowColor.copy(alpha = ringAlpha),
                                topLeft = Offset(-offset, -offset),
                                size = Size(size.width + offset * 2f, size.height + offset * 2f),
                                cornerRadius = CornerRadius(baseRadius.x + offset, baseRadius.y + offset),
                                style = Stroke(width = ringWidth + 0.5f)
                            )
                        }
                        if (!performanceMode && currentBurst > 0.01f) {
                            drawRoundRect(
                                brush = flashBrush,
                                cornerRadius = baseRadius,
                                alpha = currentBurst * 0.28f
                            )
                        }
                    }
                }
                .clip(shape)
                .background(fillBrush)
                .drawWithCache {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val baseRadius = when (outline) {
                        is Outline.Rounded -> outline.roundRect.topLeftCornerRadius
                        else -> CornerRadius.Zero
                    }
                    onDrawBehind {
                        // Subtle underside recess shading as the key is pressed deep down
                        val depth = pressDepth.value
                        if (depth > 0.02f) {
                            drawRoundRect(
                                color = Color.Black.copy(alpha = depth * 0.14f),
                                cornerRadius = baseRadius
                            )
                        }
                    }
                }
                .border(width = 1.35.dp, brush = borderBrush, shape = shape),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun LiquidGlassTopBar(
    title: String?,
    onLeadingClick: () -> Unit,
    isMenuLeading: Boolean = false,
    modifier: Modifier = Modifier,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val palette = LocalLiquidGlassPalette.current
    val leadingInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onLeadingClick,
            interactionSource = leadingInteraction,
            modifier = Modifier
                .bouncyPress(leadingInteraction)
                .clip(CircleShape)
                .background(palette.glassFillBottom)
                .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), CircleShape)
        ) {
            Icon(
                imageVector = if (isMenuLeading) Icons.Rounded.Menu else Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(
                    if (isMenuLeading) R.string.cd_open_menu else R.string.cd_back
                ),
                tint = palette.textPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        if (trailingContent != null) {
            trailingContent()
        } else {
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}

@Composable
fun GlassAppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val tileCorner = size * 0.22f
    val tileGap = size * 0.08f
    val outerCorner = size * 0.28f

    Box(
        modifier = modifier
            .size(size)
            .shadow(10.dp, RoundedCornerShape(outerCorner), ambientColor = Color(0xFF38BDF8), spotColor = Color(0xFF7C3AED))
            .clip(RoundedCornerShape(outerCorner))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF142D7A), Color(0xFF4C24A8))
                )
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(outerCorner))
            .padding(size * 0.12f)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(tileGap)
        ) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tileGap)
            ) {
                LogoTile("+", Color(0x88FFFFFF), Color(0x4438BDF8), tileCorner, Modifier.weight(1f))
                LogoTile("−", Color(0xCC38BDF8), Color(0xEE2563EB), tileCorner, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tileGap)
            ) {
                LogoTile("×", Color(0x88FFFFFF), Color(0x4460A5FA), tileCorner, Modifier.weight(1f))
                LogoTile("=", Color(0xEE8B5CF6), Color(0xFF6D28D9), tileCorner, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LogoTile(
    symbol: String,
    topColor: Color,
    bottomColor: Color,
    corner: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(topColor, bottomColor)))
            .border(0.8.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

