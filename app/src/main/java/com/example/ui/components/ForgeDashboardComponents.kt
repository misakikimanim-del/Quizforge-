package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.DailyStatEntity
import com.example.data.local.entities.DeckEntity
import com.example.domain.gamification.GamificationEngine
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalAppForeground
import com.example.ui.theme.LocalLowRamMode
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeElevation
import com.example.ui.theme.forgePressFeedback
import com.example.ui.util.ForgeHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Process-lifetime display cache so dashboard counters and progress rings roll on first reveal
 * after app launch or when their underlying value changes, without re-rolling on every tab revisit.
 */
object ForgeSessionDisplayCache {
    private val lastInts = mutableStateMapOf<String, Int>()
    private val lastLongs = mutableStateMapOf<String, Long>()
    private val lastFloats = mutableStateMapOf<String, Float>()

    fun getLastInt(key: String): Int? = lastInts[key]
    fun setLastInt(key: String, value: Int) {
        lastInts[key] = value
    }

    fun getLastLong(key: String): Long? = lastLongs[key]
    fun setLastLong(key: String, value: Long) {
        lastLongs[key] = value
    }

    fun getLastFloat(key: String): Float? = lastFloats[key]
    fun setLastFloat(key: String, value: Float) {
        lastFloats[key] = value
    }

    fun reset() {
        lastInts.clear()
        lastLongs.clear()
        lastFloats.clear()
    }
}

fun formatNumber(value: Int): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

fun formatNumber(value: Long): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

private fun formatDashboardMultiplier(multiplier: Double): String {
    return when {
        multiplier == 1.0 -> "1.0x"
        multiplier % 1.0 == 0.0 -> "${multiplier.toInt()}x"
        else -> "${multiplier}x"
    }
}

/**
 * Rolling counter integrated with [ForgeSessionDisplayCache].
 */
@Composable
fun SessionRollingNumber(
    cacheKey: String,
    targetValue: Int,
    modifier: Modifier = Modifier,
    isLoaded: Boolean = true,
    durationMs: Int = 650,
    prefix: String = "",
    suffix: String = "",
    useThousandsSeparator: Boolean = true,
    style: TextStyle = ForgeTheme.extendedTypography.numericLarge,
    color: Color = ForgeTheme.palette.textPrimary
) {
    val cachedAtEntry = remember(cacheKey, isLoaded) {
        if (!isLoaded) null else ForgeSessionDisplayCache.getLastInt(cacheKey)
    }
    val startVal = if (!isLoaded) 0 else (cachedAtEntry ?: 0)
    val shouldSkip = !isLoaded || (cachedAtEntry != null && cachedAtEntry == targetValue)

    LaunchedEffect(cacheKey, targetValue, isLoaded) {
        if (isLoaded) {
            ForgeSessionDisplayCache.setLastInt(cacheKey, targetValue)
        }
    }

    ForgeRollingNumber(
        targetValue = targetValue,
        startValue = startVal,
        durationMs = durationMs,
        instant = shouldSkip,
        prefix = prefix,
        suffix = suffix,
        useThousandsSeparator = useThousandsSeparator,
        style = style,
        color = color,
        modifier = modifier
    )
}

@Composable
fun SessionRollingNumberLong(
    cacheKey: String,
    targetValue: Long,
    modifier: Modifier = Modifier,
    isLoaded: Boolean = true,
    durationMs: Int = 650,
    prefix: String = "",
    suffix: String = "",
    useThousandsSeparator: Boolean = true,
    style: TextStyle = ForgeTheme.extendedTypography.numericLarge,
    color: Color = ForgeTheme.palette.textPrimary
) {
    val cachedAtEntry = remember(cacheKey, isLoaded) {
        if (!isLoaded) null else ForgeSessionDisplayCache.getLastLong(cacheKey)
    }
    val startVal = if (!isLoaded) 0L else (cachedAtEntry ?: 0L)
    val shouldSkip = !isLoaded || (cachedAtEntry != null && cachedAtEntry == targetValue)

    LaunchedEffect(cacheKey, targetValue, isLoaded) {
        if (isLoaded) {
            ForgeSessionDisplayCache.setLastLong(cacheKey, targetValue)
        }
    }

    ForgeRollingNumberLong(
        targetValue = targetValue,
        startValue = startVal,
        durationMs = durationMs,
        instant = shouldSkip,
        prefix = prefix,
        suffix = suffix,
        useThousandsSeparator = useThousandsSeparator,
        style = style,
        color = color,
        modifier = modifier
    )
}

/**
 * Progress ring integrated with [ForgeSessionDisplayCache] so it animates on first launch or value change.
 */
@Composable
fun SessionRingProgress(
    cacheKey: String,
    progress: Float,
    modifier: Modifier = Modifier,
    isLoaded: Boolean = true,
    size: Dp = 128.dp,
    strokeWidth: Dp = 12.dp,
    sweepColors: List<Color>? = null,
    trackColor: Color? = null,
    centerContent: @Composable BoxScope.() -> Unit
) {
    val clamped = progress.coerceIn(0f, 1f)
    val cachedAtEntry = remember(cacheKey, isLoaded) {
        if (!isLoaded) null else ForgeSessionDisplayCache.getLastFloat(cacheKey)
    }
    val shouldSkip = !isLoaded || (cachedAtEntry != null && kotlin.math.abs(cachedAtEntry - clamped) < 0.002f)

    LaunchedEffect(cacheKey, clamped, isLoaded) {
        if (isLoaded) {
            ForgeSessionDisplayCache.setLastFloat(cacheKey, clamped)
        }
    }

    ForgeRingProgress(
        progress = clamped,
        modifier = modifier,
        size = size,
        strokeWidth = strokeWidth,
        sweepColors = sweepColors,
        trackColor = trackColor,
        instant = shouldSkip,
        centerContent = centerContent
    )
}

/**
 * Short ~250ms total staggered entrance for dashboard screens. Uses graphicsLayer only.
 */
fun Modifier.forgeDashboardEntrance(
    index: Int,
    visible: Boolean = true
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val alphaAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val translationAnim = remember { Animatable(if (reducedMotion) 0f else 18f) }

    LaunchedEffect(visible, reducedMotion) {
        if (!visible) return@LaunchedEffect
        if (reducedMotion) {
            alphaAnim.snapTo(1f)
            translationAnim.snapTo(0f)
        } else {
            val staggerMs = (index.coerceIn(0, 6) * 24).toLong()
            if (staggerMs > 0L) delay(staggerMs)
            launch {
                alphaAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 150, easing = ForgeMotion.EasingDecelerate)
                )
            }
            launch {
                translationAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = ForgeMotion.snappySpring()
                )
            }
        }
    }

    this.graphicsLayer {
        alpha = alphaAnim.value
        translationY = translationAnim.value
    }
}

/**
 * 7-day streak strip showing the last min(streak, 7) active days ending today when [questionsToday] > 0,
 * or ending yesterday with Today as a pulsing empty circle when [questionsToday] == 0.
 */
@Composable
fun StreakSevenDayStrip(
    dailyStreak: Int,
    questionsToday: Int,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val isForeground = LocalAppForeground.current
    val isLowRam = LocalLowRamMode.current
    val studiedToday = questionsToday > 0

    val pulseAlpha = if (!studiedToday && !reducedMotion && !isLowRam && isForeground) {
        val infinite = rememberInfiniteTransition(label = "TodayStreakPulse")
        val anim by infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050),
                repeatMode = RepeatMode.Reverse
            ),
            label = "TodayPulseAlpha"
        )
        anim
    } else {
        1f
    }

    val dayLabels = remember {
        val fmt = SimpleDateFormat("EEEEE", Locale.US)
        val cal = Calendar.getInstance()
        (0..6).map { slot ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -(6 - slot)) }
            fmt.format(c.time).uppercase(Locale.US)
        }
    }

    val litSlots = remember(dailyStreak, studiedToday) {
        if (dailyStreak <= 0) {
            emptySet()
        } else if (studiedToday) {
            val count = dailyStreak.coerceIn(1, 7)
            ((7 - count)..6).toSet()
        } else {
            val count = dailyStreak.coerceIn(1, 6)
            ((6 - count)..5).toSet()
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (slot in 0..6) {
            val isToday = slot == 6
            val isLit = slot in litSlots
            val stateDesc = when {
                isLit && isToday -> "Today, streak active"
                isToday && !studiedToday -> "Today, pending study"
                isLit -> "Past day, streak active"
                else -> "Past day, inactive"
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = "${dayLabels[slot]}: $stateDesc" }
                    .testTag("streak_day_$slot")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isLit -> palette.streakFlameContainer
                                isToday && dailyStreak > 0 -> palette.warningContainer.copy(alpha = 0.55f)
                                else -> palette.surfaceTinted
                            }
                        )
                        .then(
                            if (isToday && !studiedToday) {
                                val ringColor = if (dailyStreak > 0) palette.warning else palette.primarySolid
                                Modifier.border(
                                    width = 1.8.dp,
                                    color = ringColor.copy(alpha = pulseAlpha),
                                    shape = CircleShape
                                )
                            } else if (isLit) {
                                Modifier.border(
                                    width = 1.dp,
                                    color = palette.streakFlame.copy(alpha = 0.45f),
                                    shape = CircleShape
                                )
                            } else {
                                Modifier.border(
                                    width = 0.8.dp,
                                    color = palette.outlineSubtle,
                                    shape = CircleShape
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLit) {
                        ForgeStreakFlame(
                            size = ForgeFlameSize.SMALL,
                            intensity = if (dailyStreak >= 7) 3 else 2,
                            animated = isToday
                        )
                    } else if (isToday) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .graphicsLayer { alpha = pulseAlpha }
                                .clip(CircleShape)
                                .border(
                                    width = 1.5.dp,
                                    color = if (dailyStreak > 0) palette.warning else palette.textTertiary,
                                    shape = CircleShape
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(palette.outline.copy(alpha = 0.55f))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = if (isToday) "Today" else dayLabels[slot],
                    style = ForgeTheme.extendedTypography.caption,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    color = if (isToday) palette.textPrimary else palette.textTertiary,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Compact Combo & Streak Multiplier tile with dynamic tier meter derived purely from [GamificationEngine].
 */
@Composable
fun ComboMultiplierTile(
    correctStreak: Int,
    isLoaded: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette

    val tierValues = remember {
        (0..25).map { GamificationEngine.getStreakMultiplier(it) }.distinct()
    }
    val currentMult = GamificationEngine.getStreakMultiplier(correctStreak)
    val nextThreshold = remember(correctStreak, currentMult) {
        ((correctStreak + 1)..(correctStreak + 100)).firstOrNull {
            GamificationEngine.getStreakMultiplier(it) > currentMult
        }
    }
    val remainingForNext = nextThreshold?.let { it - correctStreak }
    val nextMult = nextThreshold?.let { GamificationEngine.getStreakMultiplier(it) }
    val isMaxTier = nextThreshold == null

    ForgeElevatedCard(
        modifier = modifier.testTag("home_combo_tile"),
        elevationLevel = ForgeElevationLevel.LEVEL_1,
        borderColor = if (isMaxTier) palette.xpGold.copy(alpha = 0.55f) else null
    ) {
        Column(modifier = Modifier.padding(ForgeTheme.spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Combo",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (isMaxTier) palette.xpGoldContainer else palette.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (isMaxTier) {
                        ForgeStreakFlame(size = ForgeFlameSize.SMALL, intensity = 3)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = palette.accentText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SessionRollingNumber(
                    cacheKey = "home_correct_streak",
                    targetValue = correctStreak,
                    isLoaded = isLoaded,
                    suffix = " in a row",
                    style = ForgeTheme.extendedTypography.numericMedium.copy(fontSize = 17.sp),
                    color = palette.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tier meter pills (1.0x, 1.5x, 2x, 3x, 6x)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tierValues.forEach { tierMult ->
                    val lit = currentMult >= tierMult
                    val isCurrent = currentMult == tierMult
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when {
                                    isCurrent && isMaxTier -> Brush.horizontalGradient(
                                        listOf(palette.xpGold, palette.streakFlame)
                                    )
                                    isCurrent -> palette.accessibleHorizontalBrush
                                    lit -> Brush.horizontalGradient(
                                        listOf(palette.primaryContainer, palette.primaryContainer)
                                    )
                                    else -> Brush.horizontalGradient(
                                        listOf(palette.surfaceTinted, palette.surfaceTinted)
                                    )
                                }
                            )
                            .padding(vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatDashboardMultiplier(tierMult),
                            fontSize = 9.5.sp,
                            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = when {
                                isCurrent -> palette.onGradient
                                lit -> palette.onPrimaryContainer
                                else -> palette.textTertiary
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (remainingForNext != null && nextMult != null) {
                    "$remainingForNext more for ${formatDashboardMultiplier(nextMult)}"
                } else {
                    "Max ${formatDashboardMultiplier(currentMult)} combo!"
                },
                style = ForgeTheme.extendedTypography.caption,
                fontWeight = if (isMaxTier) FontWeight.Bold else FontWeight.Medium,
                color = if (isMaxTier) palette.xpGold else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("combo_next_tier_hint")
            )
        }
    }
}

/**
 * Quick-launch deck card for Home's top-3 Study Decks section.
 */
@Composable
fun HomeQuickDeckCard(
    deck: DeckEntity,
    cardCount: Int,
    duePercentage: Int?,
    onCardClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val deckColor = rememberUserColorPalette(deck.colorHex).capsuleColor

    ForgeTappableCard(
        onClick = onCardClick,
        elevationLevel = ForgeElevationLevel.LEVEL_1,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_deck_card_${deck.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = ForgeTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(66.dp)
                    .clip(
                        RoundedCornerShape(
                            topEnd = 10.dp,
                            bottomEnd = 10.dp,
                            topStart = 14.dp,
                            bottomStart = 14.dp
                        )
                    )
                    .background(deckColor)
            )

            Spacer(modifier = Modifier.width(ForgeTheme.spacing.md))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = deck.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(5.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${formatNumber(cardCount)} cards",
                        style = ForgeTheme.extendedTypography.numericSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.textSecondary
                    )

                    if (duePercentage != null) {
                        if (duePercentage == 0) {
                            ForgeGoldTrophyBadge(
                                modifier = Modifier.testTag("home_deck_trophy_${deck.id}")
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                                    .background(palette.warningContainer)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = palette.warning,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$duePercentage% due",
                                    style = ForgeTheme.extendedTypography.caption,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.warning,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Gradient circular Play button with spring press & haptic
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .forgeElevation(ForgeElevationLevel.LEVEL_2, CircleShape, palette)
                    .forgePressFeedback(
                        pressedScale = 0.90f,
                        onClick = {
                            ForgeHaptics.tap(view)
                            onPlayClick()
                        }
                    )
                    .clip(CircleShape)
                    .background(palette.accessibleLinearBrush)
                    .testTag("home_deck_play_${deck.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Start ${deck.name}",
                    tint = palette.onGradient,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * Custom Canvas crown vector icon for Profile personal records.
 */
@Composable
fun CrownRecordIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    val path = remember { Path() }
    Canvas(modifier = modifier.size(14.dp)) {
        val w = size.width
        val h = size.height
        path.reset()
        path.apply {
            moveTo(w * 0.10f, h * 0.78f)
            lineTo(w * 0.08f, h * 0.28f)
            lineTo(w * 0.34f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.66f, h * 0.52f)
            lineTo(w * 0.92f, h * 0.28f)
            lineTo(w * 0.90f, h * 0.78f)
            close()
        }
        drawPath(path = path, color = tint, style = Fill)
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.82f),
            size = androidx.compose.ui.geometry.Size(w * 0.80f, h * 0.12f)
        )
    }
}

@Composable
fun PersonalBestBadge(
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(ForgeTheme.radii.pill))
            .background(palette.xpGoldContainer)
            .border(0.75.dp, palette.xpGold.copy(alpha = 0.55f), RoundedCornerShape(ForgeTheme.radii.pill))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = palette.xpGold,
            modifier = Modifier.size(10.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = "Personal best!",
            style = ForgeTheme.extendedTypography.caption.copy(fontSize = 10.sp),
            fontWeight = FontWeight.ExtraBold,
            color = palette.xpGold,
            maxLines = 1
        )
    }
}

/**
 * Proportional correct vs wrong mini split bar inside Questions Answered card.
 */
@Composable
fun CorrectWrongSplitBar(
    correctCount: Int,
    wrongCount: Int,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val total = (correctCount + wrongCount).coerceAtLeast(1)
    val correctFraction = (correctCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(palette.wrongContainer)
    ) {
        if (correctFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(correctFraction)
                    .background(palette.correct)
            )
        }
    }
}

/**
 * 7-day study activity bar chart driven by existing [DailyStatEntity] history.
 */
@Composable
fun SevenDayActivityChart(
    dailyStats: List<DailyStatEntity>,
    modifier: Modifier = Modifier,
    todayEpochDay: Long = System.currentTimeMillis() / (24L * 60 * 60 * 1000)
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val statMap = remember(dailyStats) { dailyStats.associateBy { it.dateEpochDay } }

    val bars = remember(statMap, todayEpochDay) {
        val fmt = SimpleDateFormat("EEEEE", Locale.US)
        val cal = Calendar.getInstance()
        (0..6).map { slot ->
            val offset = 6 - slot
            val day = todayEpochDay - offset
            val stat = statMap[day]
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            DayBarData(
                label = if (slot == 6) "Today" else fmt.format(c.time).uppercase(Locale.US),
                questions = stat?.questionsCompleted ?: 0,
                xp = stat?.xpEarned ?: 0,
                isToday = slot == 6
            )
        }
    }

    val maxQuestions = bars.maxOf { it.questions }.coerceAtLeast(1)
    val weekQuestions = bars.sumOf { it.questions }
    val weekXp = bars.sumOf { it.xp }

    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_7day_chart"),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(modifier = Modifier.padding(ForgeTheme.spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "7-Day Activity",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = "${formatNumber(weekQuestions)} Qs • ${formatNumber(weekXp)} XP",
                    style = ForgeTheme.extendedTypography.numericSmall,
                    color = palette.accentText
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEach { bar ->
                    val targetFraction = (bar.questions.toFloat() / maxQuestions.toFloat()).coerceIn(0f, 1f)
                    val animFraction by animateFloatAsState(
                        targetValue = targetFraction,
                        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
                        label = "BarHeight_${bar.label}"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (bar.questions > 0) {
                            Text(
                                text = "${bar.questions}",
                                style = ForgeTheme.extendedTypography.caption.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (bar.isToday) palette.accentText else palette.textSecondary,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.surfaceTinted)
                            )
                            if (animFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .fillMaxHeight(animFraction.coerceAtLeast(0.10f))
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (bar.isToday) palette.verticalBrush else palette.accessibleLinearBrush
                                        )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = bar.label,
                            style = ForgeTheme.extendedTypography.caption.copy(fontSize = 10.sp),
                            fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (bar.isToday) palette.textPrimary else palette.textTertiary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private data class DayBarData(
    val label: String,
    val questions: Int,
    val xp: Int,
    val isToday: Boolean
)
