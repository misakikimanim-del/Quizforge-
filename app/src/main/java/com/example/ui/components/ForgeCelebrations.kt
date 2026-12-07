package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeGold
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalAppForeground
import com.example.ui.theme.LocalLowRamMode
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeElevation
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import java.text.NumberFormat
import java.util.Locale

enum class ForgeFlameSize(val dp: Dp) {
    SMALL(22.dp),
    MEDIUM(40.dp),
    LARGE(64.dp)
}

/**
 * Pure Canvas-drawn animated flame with idle flicker and 3 size / intensity levels.
 * intensity: 0 = dormant, 1 = ember, 2 = bright streak, 3 = radiant gold inferno.
 */
@Composable
fun ForgeStreakFlame(
    size: ForgeFlameSize = ForgeFlameSize.MEDIUM,
    intensity: Int = 2,
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val isForeground = LocalAppForeground.current
    val isLowRam = LocalLowRamMode.current
    val clampedIntensity = intensity.coerceIn(0, 3)
    val shouldAnimate = animated && !reducedMotion && !isLowRam && isForeground && clampedIntensity > 0

    val flickerPhase = if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "FlameFlicker")
        val phase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (clampedIntensity) {
                        3 -> 950
                        2 -> 1250
                        else -> 1600
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "FlameWave"
        )
        phase
    } else {
        0f
    }

    val outerColor = when (clampedIntensity) {
        0 -> palette.textTertiary.copy(alpha = 0.35f)
        1 -> palette.streakFlame.copy(alpha = 0.85f)
        2 -> palette.streakFlame
        else -> lerp(palette.streakFlame, palette.xpGold, 0.35f)
    }
    val innerColor = when (clampedIntensity) {
        0 -> palette.surfaceTinted.copy(alpha = 0.7f)
        1 -> lerp(palette.streakFlame, Color(0xFFFFD54F), 0.55f)
        2 -> Color(0xFFFFD54F)
        else -> Color(0xFFFFF59D)
    }

    val outerPath = remember { Path() }
    val innerPath = remember { Path() }

    Canvas(
        modifier = modifier
            .size(size.dp)
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f

        val sway = if (shouldAnimate) {
            sin(flickerPhase) * w * (0.04f + clampedIntensity * 0.015f)
        } else {
            0f
        }
        val breath = if (shouldAnimate) {
            1f + cos(flickerPhase * 2f) * 0.045f
        } else {
            1f
        }

        // Soft aura behind bright flames
        if (clampedIntensity >= 2) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        outerColor.copy(alpha = if (clampedIntensity == 3) 0.36f else 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(cx, h * 0.58f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(cx, h * 0.58f)
            )
        }

        // Outer teardrop + side lick path
        val tipY = (h * (0.14f - clampedIntensity * 0.025f)).coerceAtLeast(h * 0.04f) / breath
        outerPath.reset()
        outerPath.apply {
            moveTo(cx + sway, tipY)
            cubicTo(
                cx + w * 0.18f + sway * 0.4f, h * 0.28f,
                w * 0.86f, h * 0.48f,
                w * 0.80f, h * 0.72f
            )
            cubicTo(
                w * 0.76f, h * 0.89f,
                w * 0.62f, h * 0.96f,
                cx, h * 0.96f
            )
            cubicTo(
                w * 0.36f, h * 0.96f,
                w * 0.22f, h * 0.88f,
                w * 0.20f, h * 0.70f
            )
            cubicTo(
                w * 0.16f, h * 0.47f,
                cx - w * 0.14f + sway * 0.3f, h * 0.30f,
                cx + sway, tipY
            )
            close()
        }

        drawPath(
            path = outerPath,
            brush = Brush.verticalGradient(
                colors = if (clampedIntensity == 0) {
                    listOf(outerColor, outerColor.copy(alpha = 0.65f))
                } else {
                    listOf(
                        lerp(outerColor, Color(0xFFFFB300), 0.25f),
                        outerColor
                    )
                },
                startY = tipY,
                endY = h * 0.96f
            )
        )

        // Inner bright core tongue
        if (clampedIntensity > 0) {
            val innerTipY = h * 0.40f - sway.let { kotlin.math.abs(it) * 0.15f }
            innerPath.reset()
            innerPath.apply {
                moveTo(cx - sway * 0.35f, innerTipY)
                cubicTo(
                    cx + w * 0.14f, h * 0.54f,
                    w * 0.68f, h * 0.67f,
                    w * 0.64f, h * 0.81f
                )
                cubicTo(
                    w * 0.60f, h * 0.91f,
                    w * 0.48f, h * 0.93f,
                    cx, h * 0.93f
                )
                cubicTo(
                    w * 0.50f, h * 0.93f,
                    w * 0.38f, h * 0.90f,
                    w * 0.36f, h * 0.80f
                )
                cubicTo(
                    w * 0.33f, h * 0.66f,
                    cx - w * 0.12f, h * 0.53f,
                    cx - sway * 0.35f, innerTipY
                )
                close()
            }
            drawPath(
                path = innerPath,
                brush = Brush.verticalGradient(
                    colors = listOf(innerColor, lerp(innerColor, outerColor, 0.25f)),
                    startY = innerTipY,
                    endY = h * 0.93f
                )
            )
        }
    }
}

/**
 * Tabular-figure rolling counter for XP, levels, accuracy %, and streaks.
 * Snaps cleanly when [instant] is true or reduced motion is enabled.
 */
@Composable
fun ForgeRollingNumber(
    targetValue: Int,
    modifier: Modifier = Modifier,
    startValue: Int = 0,
    durationMs: Int = 700,
    instant: Boolean = false,
    prefix: String = "",
    suffix: String = "",
    useThousandsSeparator: Boolean = true,
    style: TextStyle = ForgeTheme.extendedTypography.numericLarge,
    color: Color = ForgeTheme.palette.textPrimary
) {
    val reducedMotion = LocalReducedMotion.current
    val anim = remember(startValue) {
        Animatable(if (instant || reducedMotion) targetValue.toFloat() else startValue.toFloat())
    }

    LaunchedEffect(targetValue, instant, reducedMotion) {
        if (instant || reducedMotion) {
            anim.snapTo(targetValue.toFloat())
        } else {
            anim.animateTo(
                targetValue = targetValue.toFloat(),
                animationSpec = tween(durationMillis = durationMs, easing = ForgeMotion.EasingDecelerate)
            )
        }
    }

    val currentInt = anim.value.roundToInt()
    val formatted = if (useThousandsSeparator) {
        NumberFormat.getIntegerInstance(Locale.US).format(currentInt)
    } else {
        currentInt.toString()
    }
    Text(
        text = "$prefix$formatted$suffix",
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        modifier = modifier
    )
}

@Composable
fun ForgeRollingNumberLong(
    targetValue: Long,
    modifier: Modifier = Modifier,
    startValue: Long = 0L,
    durationMs: Int = 700,
    instant: Boolean = false,
    prefix: String = "",
    suffix: String = "",
    useThousandsSeparator: Boolean = true,
    style: TextStyle = ForgeTheme.extendedTypography.numericLarge,
    color: Color = ForgeTheme.palette.textPrimary,
    maxLines: Int = 1
) {
    val reducedMotion = LocalReducedMotion.current
    val anim = remember(startValue) {
        Animatable(if (instant || reducedMotion) 1f else 0f)
    }

    LaunchedEffect(targetValue, instant, reducedMotion) {
        if (instant || reducedMotion) {
            anim.snapTo(1f)
        } else {
            anim.snapTo(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = ForgeMotion.EasingDecelerate)
            )
        }
    }

    val delta = targetValue - startValue
    val currentLong = startValue + (delta.toDouble() * anim.value.toDouble()).toLong()
    val formatted = if (useThousandsSeparator) {
        NumberFormat.getIntegerInstance(Locale.US).format(currentLong)
    } else {
        currentLong.toString()
    }
    Text(
        text = "$prefix$formatted$suffix",
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        maxLines = maxLines,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Animated circular progress ring with gradient stroke, optional glow tip, and custom center slot.
 */
@Composable
fun ForgeRingProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    strokeWidth: Dp = 12.dp,
    sweepColors: List<Color>? = null,
    trackColor: Color? = null,
    instant: Boolean = false,
    centerContent: @Composable BoxScope.() -> Unit
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val clamped = progress.coerceIn(0f, 1f)

    val anim = remember { Animatable(if (instant || reducedMotion) clamped else 0f) }

    LaunchedEffect(clamped, instant, reducedMotion) {
        if (instant || reducedMotion) {
            anim.snapTo(clamped)
        } else {
            anim.animateTo(
                targetValue = clamped,
                animationSpec = tween(durationMillis = 820, easing = ForgeMotion.EasingDecelerate)
            )
        }
    }

    val resolvedTrack = trackColor ?: palette.surfaceTinted
    val resolvedColors = sweepColors ?: palette.accessibleGradientColors
    val safeGradientColors = if (resolvedColors.size >= 2) {
        resolvedColors + resolvedColors.first()
    } else {
        listOf(palette.primarySolid, palette.gradientEnd, palette.primarySolid)
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Track ring
            drawArc(
                color = resolvedTrack,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val sweepAngle = 360f * anim.value
            if (sweepAngle > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = safeGradientColors,
                        center = Offset(this.size.width / 2f, this.size.height / 2f)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

private enum class ConfettiShape {
    RECTANGLE,
    CIRCLE,
    DIAMOND
}

private data class ConfettiParticle(
    val startXNorm: Float,
    val startYNorm: Float,
    val vx: Float,
    val vy: Float,
    val gravity: Float,
    val drag: Float,
    val flutterFreq: Float,
    val flutterAmp: Float,
    val flutterPhase: Float,
    val flipSpeed: Float,
    val color: Color,
    val sizeW: Float,
    val sizeH: Float,
    val shape: ConfettiShape,
    val initialRotation: Float,
    val spinSpeed: Float
)

/**
 * Physics-based confetti (gravity, drag, horizontal drift, 3D flip rotation, mixed shapes)
 * using the active gradient's colors + gold, capped at 80 particles (~2.5s).
 * Under reduced motion, shows a gentle calming sparkle instead.
 */
@Composable
fun ForgeConfetti(
    modifier: Modifier = Modifier,
    particleCount: Int = 80,
    durationMs: Int = 2500,
    originYFraction: Float = 0.26f,
    triggerKey: Any = Unit
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val isLowRam = LocalLowRamMode.current
    val currentForeground by rememberUpdatedState(LocalAppForeground.current)
    val safeCount = particleCount.coerceIn(12, 80)

    if (reducedMotion || isLowRam) {
        // Calm sparkle substitute for reduced motion
        val sparkleAlpha = remember(triggerKey) { Animatable(0f) }
        LaunchedEffect(triggerKey) {
            sparkleAlpha.snapTo(0f)
            sparkleAlpha.animateTo(1f, tween(350, easing = ForgeMotion.EasingDecelerate))
            sparkleAlpha.animateTo(0f, tween(950, easing = ForgeMotion.EasingStandard))
        }
        val glints = remember(triggerKey) {
            listOf(
                Offset(0.24f, 0.20f),
                Offset(0.76f, 0.19f),
                Offset(0.18f, 0.34f),
                Offset(0.82f, 0.33f),
                Offset(0.36f, 0.14f),
                Offset(0.64f, 0.14f),
                Offset(0.50f, 0.11f)
            )
        }
        if (sparkleAlpha.value > 0.01f) {
            Canvas(modifier = modifier.fillMaxSize()) {
                val a = sparkleAlpha.value
                glints.forEachIndexed { idx, pt ->
                    val center = Offset(size.width * pt.x, size.height * pt.y)
                    val r = (7.dp.toPx() + (idx % 3) * 3.dp.toPx()) * (0.7f + 0.3f * a)
                    val c = if (idx % 2 == 0) palette.xpGold else palette.gradientStart
                    drawCircle(color = c.copy(alpha = 0.45f * a), radius = r * 1.4f, center = center)
                    drawCircle(color = c.copy(alpha = 0.85f * a), radius = r * 0.45f, center = center)
                }
            }
        }
        return
    }

    val confettiColors = remember(palette.theme, palette.isDark) {
        listOf(
            palette.gradientStart,
            palette.gradientMid,
            palette.gradientEnd,
            palette.xpGold,
            ForgeGold,
            lerp(palette.gradientStart, ForgeGold, 0.5f)
        )
    }

    val particles = remember(triggerKey, safeCount, confettiColors) {
        val rng = Random(triggerKey.hashCode() + safeCount)
        List(safeCount) { idx ->
            val angle = (-158f + rng.nextFloat() * 136f) * (PI.toFloat() / 180f)
            val speed = 320f + rng.nextFloat() * 580f
            ConfettiParticle(
                startXNorm = 0.5f + (rng.nextFloat() - 0.5f) * 0.14f,
                startYNorm = originYFraction + (rng.nextFloat() - 0.5f) * 0.05f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                gravity = 620f + rng.nextFloat() * 240f,
                drag = 0.45f + rng.nextFloat() * 0.35f,
                flutterFreq = 4f + rng.nextFloat() * 5f,
                flutterAmp = 28f + rng.nextFloat() * 38f,
                flutterPhase = rng.nextFloat() * (2f * PI.toFloat()),
                flipSpeed = 3.5f + rng.nextFloat() * 6f,
                color = confettiColors[idx % confettiColors.size],
                sizeW = 10f + rng.nextFloat() * 10f,
                sizeH = 6f + rng.nextFloat() * 7f,
                shape = ConfettiShape.entries[idx % ConfettiShape.entries.size],
                initialRotation = rng.nextFloat() * 360f,
                spinSpeed = (rng.nextFloat() - 0.5f) * 440f
            )
        }
    }

    var elapsedNanos by remember(triggerKey) { mutableLongStateOf(0L) }
    val durationNanos = durationMs * 1_000_000L
    val diamondPath = remember { Path() }

    LaunchedEffect(triggerKey, durationMs) {
        elapsedNanos = 0L
        var lastFrameNanos = -1L
        while (elapsedNanos < durationNanos) {
            if (!currentForeground) {
                lastFrameNanos = -1L
                snapshotFlow { currentForeground }.first { it }
            }
            withFrameNanos { frameTime ->
                if (lastFrameNanos >= 0L) {
                    val delta = (frameTime - lastFrameNanos).coerceIn(0L, 50_000_000L)
                    elapsedNanos = (elapsedNanos + delta).coerceAtMost(durationNanos)
                }
                lastFrameNanos = frameTime
            }
        }
    }

    val progress = (elapsedNanos.toFloat() / durationNanos.toFloat()).coerceIn(0f, 1f)
    if (progress < 1f) {
        val t = (elapsedNanos / 1_000_000_000f)
        val alpha = if (progress > 0.72f) ((1f - progress) / 0.28f).coerceIn(0f, 1f) else 1f

        Canvas(modifier = modifier.fillMaxSize()) {
            particles.forEach { p ->
                val decay = (1f / (1f + p.drag * t))
                val driftX = sin(t * p.flutterFreq + p.flutterPhase) * p.flutterAmp * t
                val px = size.width * p.startXNorm + p.vx * t * decay + driftX
                val py = size.height * p.startYNorm + p.vy * t * decay + 0.5f * p.gravity * t * t

                if (py <= size.height + 40f) {
                    val rot = p.initialRotation + p.spinSpeed * t
                    val flip = kotlin.math.abs(cos(t * p.flipSpeed)).coerceAtLeast(0.28f)
                    val drawColor = p.color.copy(alpha = alpha)

                    rotate(degrees = rot, pivot = Offset(px, py)) {
                        when (p.shape) {
                            ConfettiShape.CIRCLE -> {
                                drawCircle(
                                    color = drawColor,
                                    radius = (p.sizeW * 0.42f),
                                    center = Offset(px, py)
                                )
                            }
                            ConfettiShape.RECTANGLE -> {
                                val w = p.sizeW * flip
                                val h = p.sizeH
                                drawRect(
                                    color = drawColor,
                                    topLeft = Offset(px - w / 2f, py - h / 2f),
                                    size = Size(w, h)
                                )
                            }
                            ConfettiShape.DIAMOND -> {
                                val hw = p.sizeW * 0.55f * flip
                                val hh = p.sizeH * 0.75f
                                diamondPath.reset()
                                diamondPath.moveTo(px, py - hh)
                                diamondPath.lineTo(px + hw, py)
                                diamondPath.lineTo(px, py + hh)
                                diamondPath.lineTo(px - hw, py)
                                diamondPath.close()
                                drawPath(path = diamondPath, color = drawColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Metallic tier badge for BRONZE, SILVER, GOLD, PLATINUM trophies with slow diagonal shine sweep.
 */
@Composable
fun ForgeTierBadge(
    tier: String,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    showLabel: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    val isForeground = LocalAppForeground.current
    val isLowRam = LocalLowRamMode.current
    val normalizedTier = tier.trim().uppercase()

    val (rimColors, coreColors, iconTint, labelText) = remember(normalizedTier) {
        when (normalizedTier) {
            "PLATINUM" -> Quad(
                listOf(Color(0xFFFFFFFF), Color(0xFF93C5FD), Color(0xFF6366F1), Color(0xFFE0F2FE)),
                listOf(Color(0xFFF8FAFC), Color(0xFFBAE6FD), Color(0xFF818CF8)),
                Color(0xFF1E1B4B),
                "PLATINUM"
            )
            "GOLD" -> Quad(
                listOf(Color(0xFFFFF3B0), Color(0xFFFFB300), Color(0xFF9A5B00), Color(0xFFFFD54F)),
                listOf(Color(0xFFFFE57F), Color(0xFFFFB300), Color(0xFFD97706)),
                Color(0xFF451A03),
                "GOLD"
            )
            "SILVER" -> Quad(
                listOf(Color(0xFFFFFFFF), Color(0xFFE0F2FE), Color(0xFF475569), Color(0xFFF8FAFC)),
                listOf(Color(0xFFFFFFFF), Color(0xFFBAE6FD), Color(0xFF64748B)),
                Color(0xFF0F172A),
                "SILVER"
            )
            else -> Quad( // BRONZE
                listOf(Color(0xFFFED7AA), Color(0xFFCD7F32), Color(0xFF7C2D12), Color(0xFFE5A464)),
                listOf(Color(0xFFFDBA74), Color(0xFFD97706), Color(0xFF9A3412)),
                Color(0xFF3B1306),
                "BRONZE"
            )
        }
    }

    val shineOffset = if (!reducedMotion && !isLowRam && isForeground) {
        val infinite = rememberInfiniteTransition(label = "TierShineSweep")
        val anim by infinite.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "TierShinePhase"
        )
        anim
    } else {
        -2f
    }

    val icon = when (normalizedTier) {
        "PLATINUM" -> Icons.Default.WorkspacePremium
        "GOLD" -> Icons.Default.EmojiEvents
        "SILVER" -> Icons.Default.MilitaryTech
        else -> Icons.Default.EmojiEvents
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(rimColors))
                .padding(4.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(coreColors)),
            contentAlignment = Alignment.Center
        ) {
            if (shineOffset > -1.5f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bandX = this.size.width * shineOffset
                    val bandW = this.size.width * 0.42f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            start = Offset(bandX - bandW, 0f),
                            end = Offset(bandX + bandW, this.size.height)
                        )
                    )
                }
            }

            Icon(
                imageVector = icon,
                contentDescription = "$labelText tier badge",
                tint = iconTint,
                modifier = Modifier.size(size * 0.52f)
            )
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                color = iconTint,
                modifier = Modifier
                    .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                    .background(Brush.horizontalGradient(listOf(coreColors.first(), coreColors[1])))
                    .border(1.dp, coreColors[1], RoundedCornerShape(ForgeTheme.radii.pill))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * Shared celebratory modal overlay host:
 * - Dimmed backdrop
 * - Spring scale-in with overshoot
 * - Tap outside to dismiss (optional) + system BackHandler dismissal
 */
@Composable
fun ForgeOverlayHost(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnTapOutside: Boolean = true,
    backdropOverlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current

    BackHandler(enabled = visible) {
        onDismiss()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(if (reducedMotion) ForgeMotion.DurationReducedFade else 220)),
        exit = fadeOut(tween(if (reducedMotion) ForgeMotion.DurationReducedFade else 180)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // Sibling dimmed backdrop handles outside-dismiss taps without merging content semantics
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (dismissOnTapOutside) onDismiss()
                    }
            )

            backdropOverlay()

            val enterScale = remember { Animatable(if (reducedMotion) 1f else 0.78f) }
            LaunchedEffect(visible, reducedMotion) {
                if (visible) {
                    if (reducedMotion) {
                        enterScale.snapTo(1f)
                    } else {
                        enterScale.snapTo(0.78f)
                        enterScale.animateTo(1f, ForgeMotion.bouncySpring())
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 460.dp)
                    .graphicsLayer {
                        scaleX = enterScale.value
                        scaleY = enterScale.value
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { /* absorb taps inside card bounds */ }
                    },
                contentAlignment = Alignment.Center,
                content = content
            )
        }
    }
}

/**
 * Non-blocking Anton drop-down banner when in-session streak multiplier tier rises (1.5x / 2x / 3x / 6x).
 * Touch passes straight through underneath so answering is never blocked.
 */
@Composable
fun InSessionComboBanner(
    visible: Boolean,
    title: String,
    subtitle: String,
    multiplier: Double,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val shape = RoundedCornerShape(ForgeTheme.radii.pill)

    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion) {
            fadeIn(tween(ForgeMotion.DurationReducedFade))
        } else {
            slideInVertically(
                animationSpec = ForgeMotion.bouncySpring(),
                initialOffsetY = { -it - 40 }
            ) + fadeIn(tween(150))
        },
        exit = if (reducedMotion) {
            fadeOut(tween(ForgeMotion.DurationReducedFade))
        } else {
            slideOutVertically(
                animationSpec = ForgeMotion.snappySpring(),
                targetOffsetY = { -it - 40 }
            ) + fadeOut(tween(180))
        },
        modifier = modifier
    ) {
        val intensity = when {
            multiplier >= 6.0 -> 3
            multiplier >= 3.0 -> 3
            multiplier >= 2.0 -> 2
            else -> 1
        }
        val accent = if (multiplier >= 3.0) palette.xpGold else palette.streakFlame

        Surface(
            modifier = Modifier
                .forgeElevation(ForgeElevationLevel.LEVEL_3, shape, palette)
                .testTag("combo_tier_banner"),
            shape = shape,
            color = palette.surfaceRaised,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                ForgeStreakFlame(
                    size = ForgeFlameSize.SMALL,
                    intensity = intensity
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontFamily = com.example.ui.theme.AntonFontFamily,
                    fontSize = 22.sp,
                    letterSpacing = 0.8.sp,
                    color = accent
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

/**
 * Full-screen Level Up takeover modal with rotating radial rays, Anton "LEVEL UP!" headline,
 * morphing old -> new level number, confetti burst, and Continue button.
 */
@Composable
fun LevelUpTakeoverModal(
    visible: Boolean,
    oldLevel: Int,
    newLevel: Int,
    onContinue: () -> Unit
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val isForeground = LocalAppForeground.current
    val isLowRam = LocalLowRamMode.current

    val rayRotation = if (visible && !reducedMotion && !isLowRam && isForeground) {
        val inf = rememberInfiniteTransition(label = "LevelUpRays")
        val deg by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "LevelUpRayDeg"
        )
        deg
    } else {
        0f
    }

    var morphToNew by remember(visible, newLevel) { mutableStateOf(reducedMotion) }
    LaunchedEffect(visible, newLevel, reducedMotion) {
        if (visible && !reducedMotion) {
            morphToNew = false
            kotlinx.coroutines.delay(380L)
            morphToNew = true
        } else if (visible) {
            morphToNew = true
        }
    }

    ForgeOverlayHost(
        visible = visible,
        onDismiss = onContinue,
        dismissOnTapOutside = true,
        backdropOverlay = {
            if (visible) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height * 0.44f
                    val maxRadius = size.maxDimension * 0.75f
                    val rayCount = 12
                    val stepDeg = 360f / rayCount
                    rotate(degrees = rayRotation, pivot = Offset(cx, cy)) {
                        for (i in 0 until rayCount) {
                            val startDeg = i * stepDeg
                            val color = if (i % 2 == 0) {
                                palette.xpGold.copy(alpha = 0.14f)
                            } else {
                                palette.gradientStart.copy(alpha = 0.10f)
                            }
                            drawArc(
                                color = color,
                                startAngle = startDeg,
                                sweepAngle = stepDeg * 0.46f,
                                useCenter = true,
                                topLeft = Offset(cx - maxRadius, cy - maxRadius),
                                size = Size(maxRadius * 2f, maxRadius * 2f)
                            )
                        }
                    }
                }
                ForgeConfetti(
                    particleCount = 80,
                    durationMs = 2600,
                    originYFraction = 0.34f,
                    triggerKey = "level_up_$newLevel"
                )
            }
        }
    ) {
        ForgeElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("level_up_overlay"),
            elevationLevel = ForgeElevationLevel.LEVEL_3,
            shape = RoundedCornerShape(ForgeTheme.radii.extraLarge),
            borderBrush = palette.accessibleLinearBrush
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "LEVEL UP!",
                    fontFamily = com.example.ui.theme.AntonFontFamily,
                    fontSize = 40.sp,
                    letterSpacing = 1.5.sp,
                    color = palette.xpGold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Your active recall momentum is paying off",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Level number morphing old -> new inside glowing badge
                val levelFontSize = when {
                    newLevel >= 1000 || oldLevel >= 1000 -> 28.sp
                    newLevel >= 100 || oldLevel >= 100 -> 32.sp
                    newLevel >= 10 || oldLevel >= 10 -> 38.sp
                    else -> 44.sp
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 122.dp, minHeight = 122.dp)
                        .clip(CircleShape)
                        .background(palette.accessibleLinearBrush)
                        .border(3.dp, palette.xpGold.copy(alpha = 0.75f), CircleShape)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = if (morphToNew) newLevel else oldLevel,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                            } else {
                                (scaleIn(initialScale = 0.55f, animationSpec = ForgeMotion.bouncySpring()) +
                                    fadeIn(tween(220))) togetherWith
                                    (scaleOut(targetScale = 1.35f, animationSpec = tween(180)) +
                                        fadeOut(tween(160)))
                            }
                        },
                        label = "LevelNumberMorph"
                    ) { levelNum ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "LVL",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.5.sp,
                                color = palette.onGradientMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "$levelNum",
                                fontFamily = com.example.ui.theme.AntonFontFamily,
                                fontSize = levelFontSize,
                                lineHeight = (levelFontSize.value + 4f).sp,
                                color = palette.onGradient,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                ForgeGradientButton(
                    text = "Continue",
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "level_up_continue_button"
                )
            }
        }
    }
}

/**
 * Modal Trophy Unlock card shown one at a time at round end with metallic tier badge,
 * overshoot scale, shine sweep, trophy details, and tap-to-continue action.
 */
@Composable
fun TrophyUnlockModal(
    visible: Boolean,
    title: String,
    description: String,
    tier: String,
    remainingInQueue: Int,
    onContinue: () -> Unit
) {
    val palette = ForgeTheme.palette

    ForgeOverlayHost(
        visible = visible,
        onDismiss = onContinue,
        dismissOnTapOutside = true
    ) {
        ForgeElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onContinue
                )
                .testTag("trophy_unlock_overlay"),
            elevationLevel = ForgeElevationLevel.LEVEL_3,
            shape = RoundedCornerShape(ForgeTheme.radii.extraLarge),
            borderColor = palette.xpGold.copy(alpha = 0.55f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TROPHY UNLOCKED",
                    fontFamily = com.example.ui.theme.AntonFontFamily,
                    fontSize = 28.sp,
                    letterSpacing = 1.sp,
                    color = palette.accentText,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                ForgeTierBadge(
                    tier = tier,
                    size = 96.dp,
                    showLabel = true
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                ForgeGradientButton(
                    text = if (remainingInQueue > 0) "Next Trophy ($remainingInQueue left)" else "Continue",
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "trophy_continue_button"
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Tap anywhere to continue",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textTertiary
                )
            }
        }
    }
}
