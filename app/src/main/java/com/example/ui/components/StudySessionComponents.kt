package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.fsrs.AnkiRating
import com.example.domain.gamification.GamificationEngine
import com.example.domain.study.DisplayOption
import com.example.domain.study.QuestionPhase
import com.example.ui.theme.AntonioFontFamily
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalAppForeground
import com.example.ui.theme.LocalLowRamMode
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalStudyTextScale
import com.example.ui.theme.forgeElevation
import com.example.ui.theme.rememberAnimatedInt
import com.example.ui.util.ForgeHaptics
import com.example.ui.util.SoundEffects
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class StudyFeedbackTone {
    SUCCESS,
    TRY_AGAIN,
    MISSED,
    INFO
}

@Composable
private fun toneColors(tone: StudyFeedbackTone): Triple<Color, Color, Color> {
    val palette = ForgeTheme.palette
    return when (tone) {
        StudyFeedbackTone.SUCCESS -> Triple(palette.correct, palette.correctContainer, palette.onCorrect)
        StudyFeedbackTone.TRY_AGAIN -> Triple(palette.warning, palette.warningContainer, palette.onWarning)
        StudyFeedbackTone.MISSED -> Triple(palette.wrong, palette.wrongContainer, palette.onWrong)
        StudyFeedbackTone.INFO -> Triple(palette.accentText, palette.primaryContainer, palette.onPrimaryContainer)
    }
}

fun formatMultiplierLabel(multiplier: Double): String {
    return if (multiplier % 1.0 == 0.0) {
        "${multiplier.toInt()}x"
    } else {
        "${multiplier}x"
    }
}

/**
 * Compact streak & multiplier combo pill with tier-escalating flame glow,
 * bounce on increment, and gentle non-shaming flicker-out on break.
 */
@Composable
fun StudyComboStreakChip(
    streak: Int,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val multiplier = GamificationEngine.getStreakMultiplier(streak)
    val multiplierText = formatMultiplierLabel(multiplier)

    val tier = when {
        streak >= 10 -> 5
        streak >= 6 -> 4
        streak >= 4 -> 3
        streak >= 2 -> 2
        streak >= 1 -> 1
        else -> 0
    }

    var previousStreak by remember { mutableIntStateOf(streak) }
    val chipScale = remember { Animatable(1f) }
    val flameAlpha = remember { Animatable(1f) }
    val flameScale = remember { Animatable(1f) }

    LaunchedEffect(streak, reducedMotion) {
        if (reducedMotion) {
            chipScale.snapTo(1f)
            flameAlpha.snapTo(1f)
            flameScale.snapTo(1f)
            previousStreak = streak
            return@LaunchedEffect
        }
        if (streak > previousStreak) {
            launch {
                chipScale.snapTo(1f)
                chipScale.animateTo(1.16f, ForgeMotion.snappySpring())
                chipScale.animateTo(1f, ForgeMotion.bouncySpring())
            }
            launch {
                flameScale.snapTo(1f)
                flameScale.animateTo(1.3f, ForgeMotion.bouncySpring())
                flameScale.animateTo(1f, ForgeMotion.smoothSpring())
            }
            flameAlpha.snapTo(1f)
        } else if (streak == 0 && previousStreak > 0) {
            // Gentle flicker out without shaming
            launch {
                flameAlpha.snapTo(1f)
                flameAlpha.animateTo(0.35f, tween(90))
                flameAlpha.animateTo(0.82f, tween(80))
                flameAlpha.animateTo(0.22f, tween(130))
                flameAlpha.animateTo(1f, tween(180))
            }
            launch {
                flameScale.animateTo(0.82f, tween(160))
                flameScale.animateTo(1f, ForgeMotion.smoothSpring())
            }
        }
        previousStreak = streak
    }

    val tierGlowPulse = if (tier >= 3 && !reducedMotion && !LocalLowRamMode.current && LocalAppForeground.current) {
        val inf = rememberInfiniteTransition(label = "ComboGlow")
        val p by inf.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (tier >= 5) 950 else 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ComboGlowVal"
        )
        p
    } else {
        0.7f
    }

    val containerColor by animateColorAsState(
        targetValue = when (tier) {
            0 -> palette.surfaceRaised
            1 -> palette.streakFlameContainer.copy(alpha = 0.65f)
            2 -> palette.streakFlameContainer
            3 -> lerp(palette.streakFlameContainer, palette.xpGoldContainer, 0.28f)
            4 -> lerp(palette.streakFlameContainer, palette.xpGoldContainer, 0.52f)
            else -> palette.xpGoldContainer
        },
        animationSpec = ForgeMotion.snappySpring(),
        label = "ComboBg"
    )

    val accentColor by animateColorAsState(
        targetValue = when (tier) {
            0 -> palette.textTertiary
            1, 2 -> palette.streakFlame
            3 -> lerp(palette.streakFlame, palette.xpGold, 0.25f)
            else -> palette.xpGold
        },
        animationSpec = ForgeMotion.snappySpring(),
        label = "ComboAccent"
    )

    val borderAlpha = when (tier) {
        0 -> 0.65f
        1 -> 0.40f
        2 -> 0.60f
        3 -> 0.72f * tierGlowPulse
        else -> 0.90f * tierGlowPulse
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = chipScale.value
                scaleY = chipScale.value
            }
            .clip(RoundedCornerShape(ForgeTheme.radii.pill))
            .background(containerColor)
            .border(
                width = if (tier >= 3) 1.5.dp else 1.dp,
                color = if (tier == 0) palette.outline.copy(alpha = borderAlpha) else accentColor.copy(alpha = borderAlpha),
                shape = RoundedCornerShape(ForgeTheme.radii.pill)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("session_combo_chip"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val flameIntensity = when {
            tier >= 4 -> 3
            tier >= 2 -> 2
            tier >= 1 -> 1
            else -> 0
        }
        ForgeStreakFlame(
            size = ForgeFlameSize.SMALL,
            intensity = flameIntensity,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer {
                    scaleX = flameScale.value
                    scaleY = flameScale.value
                    alpha = flameAlpha.value
                }
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "$streak",
            style = ForgeTheme.extendedTypography.numericSmall,
            color = if (tier == 0) palette.textSecondary else accentColor
        )
        Text(
            text = " · $multiplierText",
            style = ForgeTheme.extendedTypography.numericSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (tier == 0) palette.textTertiary else accentColor.copy(alpha = 0.9f)
        )
    }
}

/**
 * Compact running session XP counter pill in the top bar that ticks up smoothly
 * and exposes its screen coordinates as the landing target for the flying +XP chip.
 */
@Composable
fun StudySessionXpChip(
    sessionXp: Int,
    onCenterPositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val animatedXp by rememberAnimatedInt(sessionXp, label = "SessionXpCounter")

    var prevXp by remember { mutableIntStateOf(sessionXp) }
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(sessionXp, reducedMotion) {
        if (sessionXp > prevXp && !reducedMotion) {
            popScale.snapTo(1f)
            popScale.animateTo(1.18f, ForgeMotion.bouncySpring())
            popScale.animateTo(1f, ForgeMotion.smoothSpring())
        }
        prevXp = sessionXp
    }

    Row(
        modifier = modifier
            .onGloballyPositioned { coords ->
                onCenterPositioned(coords.boundsInRoot().center)
            }
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .clip(RoundedCornerShape(ForgeTheme.radii.pill))
            .background(palette.xpGoldContainer)
            .border(
                width = 1.dp,
                color = palette.xpGold.copy(alpha = 0.42f),
                shape = RoundedCornerShape(ForgeTheme.radii.pill)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("session_xp_counter"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Bolt,
            contentDescription = null,
            tint = palette.xpGold,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = "$animatedXp XP",
            style = ForgeTheme.extendedTypography.numericSmall,
            color = palette.xpGold,
            maxLines = 1
        )
    }
}

/**
 * Pinned bottom Reveal Answers bar with quiet reminder hint and gently breathing gradient CTA.
 */
@Composable
fun StudyRevealBottomBar(
    onRevealClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val isForeground = LocalAppForeground.current
    val isLowRam = LocalLowRamMode.current

    val breathFraction = if (!reducedMotion && !isLowRam && isForeground) {
        val inf = rememberInfiniteTransition(label = "RevealBreath")
        val value by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = ForgeMotion.EasingStandard),
                repeatMode = RepeatMode.Reverse
            ),
            label = "RevealBreathVal"
        )
        value
    } else {
        0.5f
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.surface.copy(alpha = 0.96f),
        shadowElevation = 0.dp,
        border = BorderStroke(0.75.dp, palette.outline.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(topStart = ForgeTheme.radii.extraLarge, topEnd = ForgeTheme.radii.extraLarge)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = palette.accentText,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Think of your answer first",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Breathing glow aura wrapping the primary button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .drawBehind {
                        val glowAlpha = (0.14f + 0.18f * breathFraction)
                        val pad = (4.dp + 4.dp * breathFraction).toPx()
                        drawRoundRect(
                            brush = palette.accessibleHorizontalBrush,
                            topLeft = Offset(-pad * 0.4f, -pad * 0.25f),
                            size = Size(size.width + pad * 0.8f, size.height + pad * 0.5f),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            alpha = glowAlpha
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                ForgeGradientButton(
                    text = "Reveal Answers",
                    onClick = onRevealClick,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = palette.onGradient,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "reveal_answers_button"
                )
            }
        }
    }
}

/**
 * Tactile, individual answer option card supporting:
 * - Letter badge (A-J for 2-10 options), left-aligned clean wrapping text, >= 56dp height
 * - Press physics: 0.97 scale + shadow drop + tick haptic
 * - Correct pick: green fill sweep, badge overshoot pop to Check, 7 radial sparkles
 * - Wrong pick: 300ms damped horizontal shake, soft red tint, badge to X, reject haptic
 * - Completed reveal: missed true options highlight green with staggered sweep; distractors dim
 */
@Composable
fun StudyOptionCard(
    displayOption: DisplayOption,
    optionIndex: Int,
    isSelected: Boolean,
    isCompleted: Boolean,
    missedRevealRank: Int,
    staggerEnterIndex: Int,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current
    val textScale = LocalStudyTextScale.current.multiplier

    val isOptionCorrect = displayOption.isCorrect
    val isSelectedCorrect = isSelected && isOptionCorrect
    val isSelectedWrong = isSelected && !isOptionCorrect
    val isMissedCorrect = isCompleted && !isSelected && isOptionCorrect
    val isDimmedDistractor = isCompleted && !isSelected && !isOptionCorrect

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isEnabled = !isCompleted && !isSelected

    // Fire crisp haptic tick immediately on finger press down
    var wasPressed by remember { mutableStateOf(false) }
    LaunchedEffect(isPressed) {
        if (isPressed && !wasPressed && isEnabled) {
            ForgeHaptics.tick(view)
        }
        wasPressed = isPressed
    }

    // Staggered spring reveal (~40ms apart) when options appear
    val enterAlpha = remember(displayOption.id) { Animatable(if (reducedMotion) 1f else 0f) }
    val enterTranslationY = remember(displayOption.id) {
        Animatable(if (reducedMotion) 0f else with(density) { 18.dp.toPx() })
    }
    val enterScale = remember(displayOption.id) { Animatable(if (reducedMotion) 1f else 0.94f) }

    LaunchedEffect(displayOption.id, reducedMotion) {
        if (reducedMotion) {
            enterAlpha.snapTo(1f)
            enterTranslationY.snapTo(0f)
            enterScale.snapTo(1f)
        } else {
            delay((staggerEnterIndex.coerceIn(0, 10) * 40L))
            launch {
                enterAlpha.animateTo(1f, tween(durationMillis = 220, easing = ForgeMotion.EasingDecelerate))
            }
            launch {
                enterTranslationY.animateTo(0f, ForgeMotion.snappySpring())
            }
            launch {
                enterScale.animateTo(1f, ForgeMotion.snappySpring())
            }
        }
    }

    // Green fill sweep (immediate on correct tap; staggered on missed true option upon completion)
    val sweepProgress = remember(displayOption.id) { Animatable(0f) }
    val badgePopScale = remember(displayOption.id) { Animatable(1f) }
    val sparkleProgress = remember(displayOption.id) { Animatable(0f) }

    var hadSelectedCorrect by remember(displayOption.id) { mutableStateOf(isSelectedCorrect) }
    LaunchedEffect(isSelectedCorrect, reducedMotion) {
        if (isSelectedCorrect) {
            if (reducedMotion) {
                sweepProgress.snapTo(1f)
                badgePopScale.snapTo(1f)
                sparkleProgress.snapTo(0f)
            } else {
                launch {
                    sweepProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 320, easing = ForgeMotion.EasingDecelerate)
                    )
                }
                if (!hadSelectedCorrect) {
                    launch {
                        badgePopScale.snapTo(0.65f)
                        badgePopScale.animateTo(1.22f, ForgeMotion.bouncySpring())
                        badgePopScale.animateTo(1f, ForgeMotion.snappySpring())
                    }
                    launch {
                        sparkleProgress.snapTo(0.01f)
                        sparkleProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 480, easing = ForgeMotion.EasingDecelerate)
                        )
                        sparkleProgress.snapTo(0f)
                    }
                }
            }
            hadSelectedCorrect = true
        }
    }

    LaunchedEffect(isMissedCorrect, reducedMotion) {
        if (isMissedCorrect) {
            if (reducedMotion) {
                sweepProgress.snapTo(1f)
            } else {
                delay((missedRevealRank.coerceAtLeast(0) * 90L))
                launch {
                    sweepProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 340, easing = ForgeMotion.EasingDecelerate)
                    )
                }
                launch {
                    badgePopScale.snapTo(0.75f)
                    badgePopScale.animateTo(1.14f, ForgeMotion.bouncySpring())
                    badgePopScale.animateTo(1f, ForgeMotion.snappySpring())
                }
            }
        }
    }

    // Damped horizontal shake + reject haptic on wrong pick (~300ms)
    val shakeOffsetPx = remember(displayOption.id) { Animatable(0f) }
    var triggeredWrongFeedback by remember(displayOption.id) { mutableStateOf(false) }
    LaunchedEffect(isSelectedWrong, reducedMotion) {
        if (isSelectedWrong && !triggeredWrongFeedback) {
            triggeredWrongFeedback = true
            ForgeHaptics.reject(view)
            if (!reducedMotion) {
                val ampPx = with(density) { 10.dp.toPx() }
                val peaks = listOf(1f, -0.85f, 0.62f, -0.38f, 0.16f, 0f)
                peaks.forEach { factor ->
                    shakeOffsetPx.animateTo(
                        targetValue = ampPx * factor,
                        animationSpec = tween(durationMillis = 50, easing = LinearEasing)
                    )
                }
            } else {
                shakeOffsetPx.snapTo(0f)
            }
        }
    }

    // Press scale 0.97 + shadow drop
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && isEnabled && !reducedMotion) 0.97f else 1f,
        animationSpec = if (isPressed) ForgeMotion.snappySpring() else ForgeMotion.pressReleaseSpring(),
        label = "OptionPressScale"
    )
    val dimAlpha by animateFloatAsState(
        targetValue = if (isDimmedDistractor) 0.56f else 1f,
        animationSpec = tween(durationMillis = ForgeMotion.DurationMedium),
        label = "OptionDimAlpha"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isSelectedCorrect || isMissedCorrect -> palette.correct
            isSelectedWrong -> palette.wrong
            else -> palette.outline.copy(alpha = if (palette.isDark) 0.75f else 0.85f)
        },
        animationSpec = ForgeMotion.snappySpring(),
        label = "OptionBorderColor"
    )

    val cardBaseBg by animateColorAsState(
        targetValue = when {
            isSelectedWrong -> palette.wrongContainer
            else -> palette.surfaceRaised
        },
        animationSpec = tween(durationMillis = 200),
        label = "OptionBaseBg"
    )

    val badgeBgColor by animateColorAsState(
        targetValue = when {
            isSelectedCorrect || isMissedCorrect -> palette.correct
            isSelectedWrong -> palette.wrong
            else -> palette.surfaceTinted
        },
        animationSpec = ForgeMotion.snappySpring(),
        label = "BadgeBgColor"
    )

    val badgeFgColor by animateColorAsState(
        targetValue = when {
            isSelectedCorrect || isMissedCorrect -> palette.onCorrect
            isSelectedWrong -> palette.onWrong
            else -> palette.textPrimary
        },
        animationSpec = ForgeMotion.snappySpring(),
        label = "BadgeFgColor"
    )

    val optionTextColor by animateColorAsState(
        targetValue = when {
            isSelectedCorrect || isMissedCorrect -> palette.correct
            isSelectedWrong -> palette.wrong
            isDimmedDistractor -> palette.textSecondary
            else -> palette.textPrimary
        },
        animationSpec = tween(durationMillis = 200),
        label = "OptionTextColor"
    )

    val elevationDp by animateDpAsState(
        targetValue = when {
            !isEnabled -> 0.dp
            isPressed -> 1.dp
            else -> if (palette.isDark) 4.dp else 6.dp
        },
        animationSpec = ForgeMotion.snappySpring(),
        label = "OptionElevation"
    )

    val letterLabel = ('A' + optionIndex).toString()
    val shape = RoundedCornerShape(ForgeTheme.radii.large)
    val correctSweepColor = palette.correctContainer

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .graphicsLayer {
                alpha = enterAlpha.value * dimAlpha
                translationX = shakeOffsetPx.value
                translationY = enterTranslationY.value
                scaleX = enterScale.value * pressScale
                scaleY = enterScale.value * pressScale
            }
            .shadow(
                elevation = elevationDp,
                shape = shape,
                ambientColor = palette.glowColor.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                spotColor = palette.glowColor.copy(alpha = if (palette.isDark) 0.42f else 0.24f)
            )
            .clip(shape)
            .clickable(
                enabled = isEnabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null
            ) {
                if (displayOption.isCorrect) {
                    SoundEffects.triggerHapticPop(context)
                }
                onSelect()
            }
            .testTag("answer_option_card_$optionIndex"),
        shape = shape,
        color = cardBaseBg,
        border = BorderStroke(
            width = if (isSelected || isMissedCorrect) 1.75.dp else 1.dp,
            color = borderColor
        ),
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val sweep = sweepProgress.value
                    if (sweep > 0.005f) {
                        drawRect(
                            color = correctSweepColor,
                            size = Size(width = size.width * sweep, height = size.height)
                        )
                    }
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular letter / status badge + sparkle burst canvas
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (sparkleProgress.value > 0f && !reducedMotion) {
                        val sProg = sparkleProgress.value
                        val sparkleColor = palette.correct
                        val goldSpark = palette.xpGold
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxRadius = 26.dp.toPx()
                            val count = 7
                            for (i in 0 until count) {
                                val angle = (2.0 * PI * i / count) - (PI / 2.0)
                                val dist = (10.dp.toPx() + maxRadius * sProg)
                                val px = center.x + (dist * cos(angle)).toFloat()
                                val py = center.y + (dist * sin(angle)).toFloat()
                                val alpha = (1f - sProg).coerceIn(0f, 1f)
                                val radius = (3.4.dp.toPx() * (1f - sProg * 0.55f)).coerceAtLeast(1f)
                                drawCircle(
                                    color = (if (i % 2 == 0) sparkleColor else goldSpark).copy(alpha = alpha),
                                    radius = radius,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer {
                                scaleX = badgePopScale.value
                                scaleY = badgePopScale.value
                            }
                            .clip(CircleShape)
                            .background(badgeBgColor)
                            .border(
                                width = 1.dp,
                                color = if (isSelected || isMissedCorrect) Color.Transparent else palette.outline,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isSelectedCorrect || isMissedCorrect -> {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = if (isMissedCorrect) "Missed correct answer" else "Correct",
                                    tint = badgeFgColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            isSelectedWrong -> {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Incorrect",
                                    tint = badgeFgColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            else -> {
                                Text(
                                    text = letterLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = badgeFgColor
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = displayOption.text,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = (16f * textScale).sp,
                        lineHeight = (22f * textScale).sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = optionTextColor,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f)
                )

                // Always reinforce state with trailing icon/label so color is never the only signal
                if (isSelectedCorrect) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected correct",
                        tint = palette.correct,
                        modifier = Modifier.size(20.dp)
                    )
                } else if (isMissedCorrect) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Correct",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.correct,
                        modifier = Modifier
                            .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                            .background(palette.correct.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                } else if (isSelectedWrong) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Default.Cancel,
                        contentDescription = "Selected incorrect",
                        tint = palette.wrong,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Slim animated feedback strip displayed above options while answering:
 * - Four-tone palette support (success, try-again amber, missed rose, info)
 * - Shows 2 attempt pips after first mistake ("1 try left")
 * - Automatically disappears on question completion so no stale message lingers
 */
@Composable
fun StudyAnsweringFeedbackStrip(
    visible: Boolean,
    tone: StudyFeedbackTone,
    message: String,
    incorrectAttemptsCount: Int,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val (accent, container, _) = toneColors(tone)

    AnimatedVisibility(
        visible = visible && message.isNotBlank(),
        enter = if (reducedMotion) {
            fadeIn(tween(ForgeMotion.DurationReducedFade))
        } else {
            expandVertically(ForgeMotion.snappySpring()) + fadeIn(tween(200))
        },
        exit = if (reducedMotion) {
            fadeOut(tween(ForgeMotion.DurationReducedFade))
        } else {
            shrinkVertically(ForgeMotion.snappySpring()) + fadeOut(tween(150))
        },
        modifier = modifier
    ) {
        val icon = when (tone) {
            StudyFeedbackTone.SUCCESS -> Icons.Default.CheckCircle
            StudyFeedbackTone.TRY_AGAIN -> Icons.Default.Refresh
            StudyFeedbackTone.MISSED -> Icons.Default.Cancel
            StudyFeedbackTone.INFO -> Icons.Default.Info
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(ForgeTheme.radii.medium))
                .background(container)
                .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(ForgeTheme.radii.medium))
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("feedback_message_strip"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier.weight(1f)
            )
            if (incorrectAttemptsCount == 1) {
                Spacer(modifier = Modifier.width(10.dp))
                AttemptPipsIndicator(
                    remainingAttempts = 1,
                    accent = accent
                )
            }
        }
    }
}

@Composable
private fun AttemptPipsIndicator(
    remainingAttempts: Int,
    accent: Color
) {
    val palette = ForgeTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {}
    ) {
        // Attempt 1 (spent / dimmed)
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(palette.textTertiary.copy(alpha = 0.28f))
        )
        // Attempt 2 (active)
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(if (remainingAttempts > 0) accent else palette.textTertiary.copy(alpha = 0.28f))
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = "1 left",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

/**
 * Duolingo-inspired completion feedback dock that springs up from the bottom:
 * - State-derived result headline ("Correct!", "Got it on the second try", "Not quite, review the answers above")
 * - Animated XP count-up + sequential Base x Streak x Due multiplier chips
 * - Reports XP badge root center for flying "+XP" chip animation
 * - Pinned gradient "Next Question" button
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyCompletionFeedbackDock(
    visible: Boolean,
    phase: QuestionPhase,
    awardedXp: Int,
    streakAtAttempt: Int,
    isDueAtStart: Boolean,
    onNextQuestion: () -> Unit,
    onXpOriginPositioned: (Offset) -> Unit,
    onDockMeasuredHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isReviewingPastCard: Boolean = false,
    canGoNextToCurrent: Boolean = false,
    ratingPreviews: Map<AnkiRating, String> = emptyMap(),
    selectedAnkiRating: AnkiRating? = null,
    suggestedAnkiRating: AnkiRating? = null,
    autoRatingReason: String? = null,
    onRateCard: (AnkiRating) -> Unit = {},
    onJumpToCurrent: () -> Unit = {},
    isRateLocked: Boolean = false,
    onUnlockRating: () -> Unit = {}
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current

    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion) {
            fadeIn(tween(ForgeMotion.DurationReducedFade))
        } else {
            slideInVertically(
                animationSpec = ForgeMotion.smoothSpring(),
                initialOffsetY = { it }
            ) + fadeIn(tween(200))
        },
        exit = if (reducedMotion) {
            fadeOut(tween(ForgeMotion.DurationReducedFade))
        } else {
            slideOutVertically(
                animationSpec = ForgeMotion.snappySpring(),
                targetOffsetY = { it }
            ) + fadeOut(tween(150))
        },
        modifier = modifier.fillMaxWidth()
    ) {
        val tone = when (phase) {
            QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT -> StudyFeedbackTone.SUCCESS
            QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT -> StudyFeedbackTone.TRY_AGAIN
            else -> StudyFeedbackTone.MISSED
        }
        val (accent, container, _) = toneColors(tone)

        val headline = when (phase) {
            QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT -> "Correct!"
            QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT -> "Got it on the second try"
            else -> "Not quite, review the answers above"
        }
        val subtitle = when (phase) {
            QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT -> "Clean first-try recall"
            QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT -> "Nice recovery — keeps learning moving"
            else -> "Added to the end of this session for another pass"
        }
        val statusIcon = when (phase) {
            QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT -> Icons.Default.CheckCircle
            QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT -> Icons.Default.AutoAwesome
            else -> Icons.Default.Refresh
        }

        // Read-only call into GamificationEngine for multiplier breakdown
        val isFirstAttempt = phase == QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT
        val isSecondAttempt = phase == QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT
        val xpBreakdown = remember(phase, streakAtAttempt, isDueAtStart) {
            GamificationEngine.calculateXp(
                isFirstAttemptSuccess = isFirstAttempt,
                isSecondAttemptSuccess = isSecondAttempt,
                currentCorrectStreak = streakAtAttempt,
                isDueReview = isDueAtStart
            )
        }

        val animatedAwardedXp by rememberAnimatedInt(awardedXp, label = "DockXpCountUp")

        val dockBg = lerp(palette.surfaceRaised, container, if (palette.isDark) 0.42f else 0.55f)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { onDockMeasuredHeight(it.height) }
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("completion_feedback_dock"),
            shape = RoundedCornerShape(topStart = ForgeTheme.radii.extraLarge, topEnd = ForgeTheme.radii.extraLarge),
            color = dockBg,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = headline,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        if (awardedXp > 0) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Row(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        onXpOriginPositioned(coords.boundsInRoot().center)
                                    }
                                    .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                                    .background(palette.xpGoldContainer)
                                    .border(1.dp, palette.xpGold.copy(alpha = 0.5f), RoundedCornerShape(ForgeTheme.radii.pill))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = palette.xpGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "+$animatedAwardedXp XP",
                                    style = ForgeTheme.extendedTypography.numericMedium.copy(fontSize = 16.sp),
                                    color = palette.xpGold
                                )
                            }
                        }
                    }

                    // Staggered multiplier breakdown chips (Base x Streak x Due)
                    if (awardedXp > 0 && xpBreakdown.baseAward > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StaggeredMultiplierChip(
                                index = 0,
                                text = "${xpBreakdown.baseAward} base",
                                accent = palette.textPrimary,
                                container = palette.surface.copy(alpha = 0.72f)
                            )
                            StaggeredMultiplierChip(
                                index = 1,
                                text = "× ${formatMultiplierLabel(xpBreakdown.streakMultiplier)} streak",
                                accent = if (xpBreakdown.streakMultiplier > 1.0) palette.streakFlame else palette.textSecondary,
                                container = if (xpBreakdown.streakMultiplier > 1.0) {
                                    palette.streakFlameContainer
                                } else {
                                    palette.surface.copy(alpha = 0.72f)
                                }
                            )
                            if (xpBreakdown.isDueCardBonus) {
                                StaggeredMultiplierChip(
                                    index = 2,
                                    text = "× 2x due",
                                    accent = palette.xpGold,
                                    container = palette.xpGoldContainer
                                )
                            } else {
                                StaggeredMultiplierChip(
                                    index = 2,
                                    text = "× 1x standard",
                                    accent = palette.textSecondary,
                                    container = palette.surface.copy(alpha = 0.72f)
                                )
                            }
                        }
                    }

                    if (ratingPreviews.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val activeRating = selectedAnkiRating ?: suggestedAnkiRating
                        val isOverridden = selectedAnkiRating != null &&
                            suggestedAnkiRating != null &&
                            selectedAnkiRating != suggestedAnkiRating
                        if (activeRating != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("anki_auto_status_row"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isOverridden) {
                                        "Override: ${activeRating.label}"
                                    } else {
                                        val reasonSuffix = autoRatingReason?.let { " • $it" }.orEmpty()
                                        "Auto: ${activeRating.label}$reasonSuffix"
                                    },
                                    style = ForgeTheme.extendedTypography.caption,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isOverridden) palette.accentText else palette.textSecondary,
                                    modifier = Modifier.testTag("anki_auto_status_label")
                                )
                                if (isRateLocked) {
                                    Text(
                                        text = "Undo my rating",
                                        style = ForgeTheme.extendedTypography.caption.copy(fontSize = 11.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.accentText,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onUnlockRating() }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("unlock_past_rating_button")
                                    )
                                } else {
                                    Text(
                                        text = "1-tap override",
                                        style = ForgeTheme.extendedTypography.caption.copy(fontSize = 11.sp),
                                        color = palette.textTertiary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnkiRating.entries.forEach { rating ->
                                val isSelected = activeRating == rating
                                val ratingAccent = when (rating) {
                                    AnkiRating.AGAIN -> palette.wrong
                                    AnkiRating.HARD -> palette.warning
                                    AnkiRating.GOOD -> palette.correct
                                    AnkiRating.EASY -> palette.accentText
                                }
                                val ratingContainer = when (rating) {
                                    AnkiRating.AGAIN -> palette.wrongContainer
                                    AnkiRating.HARD -> palette.warningContainer
                                    AnkiRating.GOOD -> palette.correctContainer
                                    AnkiRating.EASY -> palette.primaryContainer
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) ratingContainer else palette.surface.copy(alpha = 0.78f),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.8.dp else 1.dp,
                                        color = if (isSelected) ratingAccent else palette.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !isRateLocked) { onRateCard(rating) }
                                        .alpha(if (isRateLocked && !isSelected) 0.55f else 1f)
                                        .testTag("anki_rate_${rating.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = rating.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                            color = if (isSelected) ratingAccent else palette.textPrimary,
                                            maxLines = 1
                                        )
                                        val intervalText = ratingPreviews[rating].orEmpty()
                                        if (intervalText.isNotEmpty()) {
                                            Text(
                                                text = intervalText,
                                                style = ForgeTheme.extendedTypography.caption.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) ratingAccent else palette.textSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canGoNextToCurrent) {
                            ForgeSecondaryButton(
                                text = "Current",
                                icon = Icons.Default.FastForward,
                                onClick = onJumpToCurrent,
                                testTag = "jump_to_current_button"
                            )
                        }
                        ForgeGradientButton(
                            text = if (isReviewingPastCard) "Forward" else "Next Question",
                            onClick = onNextQuestion,
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = palette.onGradient,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "next_question_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StaggeredMultiplierChip(
    index: Int,
    text: String,
    accent: Color,
    container: Color
) {
    val reducedMotion = LocalReducedMotion.current
    var shown by remember(text, index) { mutableStateOf(reducedMotion) }

    LaunchedEffect(index, reducedMotion) {
        if (!reducedMotion) {
            delay(65L + index * 85L)
            shown = true
        }
    }

    AnimatedVisibility(
        visible = shown,
        enter = if (reducedMotion) {
            fadeIn(tween(ForgeMotion.DurationReducedFade))
        } else {
            scaleIn(initialScale = 0.6f, animationSpec = ForgeMotion.bouncySpring()) +
                fadeIn(tween(150))
        },
        exit = scaleOut() + fadeOut()
    ) {
        Text(
            text = text,
            style = ForgeTheme.extendedTypography.numericSmall.copy(fontSize = 12.sp),
            color = accent,
            modifier = Modifier
                .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                .background(container)
                .border(0.75.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(ForgeTheme.radii.pill))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Brief (~300ms) subtle screen-edge glow on correct / wrong outcomes.
 */
@Composable
fun StudyEdgeGlowOverlay(
    triggerKey: Int,
    isSuccess: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val glowAlpha = remember { Animatable(0f) }

    LaunchedEffect(triggerKey, reducedMotion) {
        if (triggerKey <= 0 || reducedMotion) {
            glowAlpha.snapTo(0f)
            return@LaunchedEffect
        }
        val peakAlpha = if (palette.isDark) 0.22f else 0.14f
        glowAlpha.snapTo(0f)
        glowAlpha.animateTo(peakAlpha, tween(durationMillis = 70, easing = ForgeMotion.EasingDecelerate))
        glowAlpha.animateTo(0f, tween(durationMillis = 250, easing = ForgeMotion.EasingStandard))
    }

    val glowColor = if (isSuccess) palette.correct else palette.wrong

    if (glowAlpha.value > 0.002f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val a = glowAlpha.value
            val edgeSize = 36.dp.toPx()
            // Top edge
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(glowColor.copy(alpha = a), Color.Transparent),
                    startY = 0f,
                    endY = edgeSize
                ),
                size = Size(size.width, edgeSize)
            )
            // Bottom edge
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, glowColor.copy(alpha = a)),
                    startY = size.height - edgeSize,
                    endY = size.height
                ),
                topLeft = Offset(0f, size.height - edgeSize),
                size = Size(size.width, edgeSize)
            )
            // Left edge
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(glowColor.copy(alpha = a * 0.85f), Color.Transparent),
                    startX = 0f,
                    endX = edgeSize
                ),
                size = Size(edgeSize, size.height)
            )
            // Right edge
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, glowColor.copy(alpha = a * 0.85f)),
                    startX = size.width - edgeSize,
                    endX = size.width
                ),
                topLeft = Offset(size.width - edgeSize, 0f),
                size = Size(edgeSize, size.height)
            )
        }
    }
}

/**
 * Floating "+XP" chip that arcs smoothly from the feedback dock into the top-bar Session XP counter.
 */
@Composable
fun FlyingXpChipOverlay(
    flightId: Int,
    xpAmount: Int,
    startInRoot: Offset,
    endInRoot: Offset,
    rootOriginInRoot: Offset,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    var isFlying by remember { mutableStateOf(false) }

    LaunchedEffect(flightId, reducedMotion) {
        if (flightId <= 0 || xpAmount <= 0 || reducedMotion ||
            startInRoot == Offset.Zero || endInRoot == Offset.Zero
        ) {
            isFlying = false
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        isFlying = true
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = ForgeMotion.EasingDecelerate)
        )
        isFlying = false
    }

    if (isFlying) {
        val t = progress.value
        val localStart = startInRoot - rootOriginInRoot
        val localEnd = endInRoot - rootOriginInRoot
        val arcCurveX = with(density) { (-28.dp.toPx()) * sin(t * PI).toFloat() }
        val x = localStart.x + (localEnd.x - localStart.x) * t + arcCurveX
        val y = localStart.y + (localEnd.y - localStart.y) * t
        val scale = 1.08f - (0.38f * t)
        val alpha = if (t < 0.8f) 1f else ((1f - t) / 0.2f).coerceIn(0f, 1f)

        Box(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = x - with(density) { 36.dp.toPx() }
                        translationY = y - with(density) { 14.dp.toPx() }
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                    .background(palette.xpGoldContainer)
                    .border(1.5.dp, palette.xpGold, RoundedCornerShape(ForgeTheme.radii.pill))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = palette.xpGold,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "+$xpAmount XP",
                    style = ForgeTheme.extendedTypography.numericSmall,
                    color = palette.xpGold
                )
            }
        }
    }
}
