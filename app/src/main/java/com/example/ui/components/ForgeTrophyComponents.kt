package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.TrophyEntity
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.forgePressFeedback
import com.example.ui.util.ForgeHaptics
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val TROPHY_TIERS = listOf("BRONZE", "SILVER", "GOLD", "PLATINUM")
private val TROPHY_FILTERS = listOf("ALL", "BRONZE", "SILVER", "GOLD", "PLATINUM")

/**
 * Trophy Room summary card showing overall unlocked ring + 4 metallic tier medal counts.
 */
@Composable
fun TrophySummaryHeaderCard(
    allTrophies: List<TrophyEntity>,
    isLoaded: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val unlockedCount = allTrophies.count { it.isUnlocked }
    val totalCount = allTrophies.size
    val progress = if (totalCount > 0) unlockedCount.toFloat() / totalCount.toFloat() else 0f

    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trophy_summary_header"),
        elevationLevel = ForgeElevationLevel.LEVEL_2
    ) {
        Column(modifier = Modifier.padding(ForgeTheme.spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SessionRingProgress(
                    cacheKey = "trophy_room_ring",
                    progress = progress,
                    isLoaded = isLoaded,
                    size = 64.dp,
                    strokeWidth = 7.dp
                ) {
                    SessionRollingNumber(
                        cacheKey = "trophy_room_unlocked_ring",
                        targetValue = unlockedCount,
                        isLoaded = isLoaded,
                        style = ForgeTheme.extendedTypography.numericMedium.copy(fontSize = 17.sp),
                        color = palette.textPrimary
                    )
                }

                Spacer(modifier = Modifier.width(ForgeTheme.spacing.md))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$unlockedCount / $totalCount unlocked",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (unlockedCount == totalCount && totalCount > 0) {
                            "Every mastery milestone completed!"
                        } else {
                            "Earn medals by building streaks, levels, and daily speed"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TROPHY_TIERS.forEach { tier ->
                    val tierTotal = allTrophies.count { it.tier.equals(tier, ignoreCase = true) }
                    val tierUnlocked = allTrophies.count {
                        it.isUnlocked && it.tier.equals(tier, ignoreCase = true)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(ForgeTheme.radii.small))
                            .background(palette.surfaceTinted)
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        ForgeTierBadge(
                            tier = tier,
                            size = 24.dp,
                            showLabel = false
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "$tierUnlocked/$tierTotal",
                            style = ForgeTheme.extendedTypography.numericSmall.copy(fontSize = 11.sp),
                            color = if (tierUnlocked > 0) palette.textPrimary else palette.textTertiary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single-row horizontally scrollable tier filter bar with theme-gradient selected chip.
 */
@Composable
fun TrophyTierFilterRow(
    selectedTier: String,
    onSelectTier: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .testTag("trophy_tier_filter_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TROPHY_FILTERS.forEach { tier ->
            val selected = selectedTier.equals(tier, ignoreCase = true)
            val label = tier.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
            val shape = RoundedCornerShape(ForgeTheme.radii.pill)

            val borderColor by animateColorAsState(
                targetValue = if (selected) Color.Transparent else palette.outline,
                animationSpec = ForgeMotion.snappySpring(),
                label = "TierFilterBorder_$tier"
            )

            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .forgePressFeedback(
                        onClick = {
                            ForgeHaptics.tick(view)
                            onSelectTier(tier)
                        }
                    )
                    .clip(shape)
                    .background(
                        if (selected) palette.accessibleHorizontalBrush
                        else Brush.horizontalGradient(listOf(palette.surfaceRaised, palette.surfaceRaised))
                    )
                    .border(width = 1.dp, color = borderColor, shape = shape)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("tier_filter_${tier.lowercase(Locale.US)}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) palette.onGradient else palette.textSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * 3-state Trophy item card:
 * 1) Unlocked (most celebratory): metallic ForgeTierBadge, soft tier glow border, green check + "Unlocked"
 * 2) In progress (!isUnlocked && currentValue > 0): subtle gradient outline, muted medal + padlock, theme-gradient progress bar
 * 3) Untouched locked (!isUnlocked && currentValue == 0): calm desaturated silhouette + padlock on quiet tinted card
 */
@Composable
fun DashboardTrophyCard(
    trophy: TrophyEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val isInProgress = !trophy.isUnlocked && trophy.currentValue > 0
    val progress = if (trophy.targetValue > 0) {
        (trophy.currentValue.toFloat() / trophy.targetValue.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val tierGlowColor = when (trophy.tier.uppercase()) {
        "PLATINUM" -> Color(0xFF818CF8)
        "GOLD" -> palette.xpGold
        "SILVER" -> Color(0xFF7DD3FC)
        else -> Color(0xFFCD7F32)
    }

    val stateLabel = when {
        trophy.isUnlocked -> "Unlocked"
        isInProgress -> "In progress"
        else -> "Locked"
    }

    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .forgePressFeedback(
                onClick = {
                    ForgeHaptics.tap(view)
                    onClick()
                }
            )
            .semantics { stateDescription = stateLabel }
            .testTag("trophy_card_${trophy.id}"),
        elevationLevel = when {
            trophy.isUnlocked -> ForgeElevationLevel.LEVEL_2
            isInProgress -> ForgeElevationLevel.LEVEL_1
            else -> ForgeElevationLevel.LEVEL_0
        },
        backgroundColor = when {
            trophy.isUnlocked -> palette.surfaceRaised
            isInProgress -> palette.surface
            else -> palette.surfaceTinted
        },
        borderBrush = when {
            trophy.isUnlocked -> Brush.linearGradient(
                listOf(tierGlowColor.copy(alpha = 0.72f), palette.gradientStart.copy(alpha = 0.45f))
            )
            isInProgress -> palette.hairlineBorderBrush
            else -> null
        },
        borderColor = if (!trophy.isUnlocked && !isInProgress) palette.outlineSubtle else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ForgeTheme.spacing.md, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                trophy.isUnlocked -> {
                    ForgeTierBadge(
                        tier = trophy.tier,
                        size = 54.dp,
                        showLabel = false
                    )
                }
                isInProgress -> {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(palette.primaryContainer.copy(alpha = 0.55f))
                                .border(1.5.dp, palette.accessibleLinearBrush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = palette.accentText.copy(alpha = 0.65f),
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceRaised)
                                .border(1.dp, palette.outline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(palette.surface.copy(alpha = 0.65f))
                            .border(1.dp, palette.outlineSubtle, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = palette.textTertiary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (!trophy.isUnlocked && !isInProgress) 0.78f else 1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = trophy.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    if (trophy.isUnlocked) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                                .background(palette.correctContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = palette.correct,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Unlocked",
                                style = ForgeTheme.extendedTypography.caption,
                                fontWeight = FontWeight.Bold,
                                color = palette.correct
                            )
                        }
                    } else {
                        Text(
                            text = trophy.tier.uppercase(Locale.US),
                            style = ForgeTheme.extendedTypography.caption.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = if (isInProgress) palette.accentText else palette.textTertiary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                                .background(
                                    if (isInProgress) palette.primaryContainer else palette.surface.copy(alpha = 0.8f)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = trophy.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!trophy.isUnlocked) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ForgeProgressBar(
                            progress = progress,
                            height = 7.dp,
                            shimmerEnabled = isInProgress,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${formatNumber(trophy.currentValue)} / ${formatNumber(trophy.targetValue)}",
                            style = ForgeTheme.extendedTypography.numericSmall.copy(fontSize = 11.sp),
                            color = if (isInProgress) palette.textPrimary else palette.textTertiary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Detail bottom sheet shown when tapping any trophy card.
 */
@Composable
fun TrophyDetailBottomSheet(
    trophy: TrophyEntity,
    onDismiss: () -> Unit
) {
    val palette = ForgeTheme.palette
    val progress = if (trophy.targetValue > 0) {
        (trophy.currentValue.toFloat() / trophy.targetValue.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    ForgeBottomSheetShell(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("trophy_detail_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ForgeTheme.spacing.xl)
                .padding(bottom = ForgeTheme.spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(modifier = Modifier.alpha(if (trophy.isUnlocked) 1f else 0.72f)) {
                    ForgeTierBadge(
                        tier = trophy.tier,
                        size = 96.dp,
                        showLabel = true
                    )
                }
                if (!trophy.isUnlocked) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 26.dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceRaised)
                            .border(1.5.dp, palette.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = trophy.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = trophy.description,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (trophy.isUnlocked) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ForgeTheme.radii.pill))
                        .background(palette.correctContainer)
                        .border(1.dp, palette.correct.copy(alpha = 0.35f), RoundedCornerShape(ForgeTheme.radii.pill))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = palette.correct,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val dateSuffix = trophy.unlockedAt?.let { ts ->
                        val formatted = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.US).format(Date(ts))
                        " • $formatted"
                    } ?: ""
                    Text(
                        text = "Unlocked$dateSuffix",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.correct
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ForgeTheme.radii.medium))
                        .background(palette.surfaceTinted)
                        .padding(ForgeTheme.spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Progress",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Text(
                            text = "${formatNumber(trophy.currentValue)} / ${formatNumber(trophy.targetValue)}",
                            style = ForgeTheme.extendedTypography.numericSmall,
                            color = palette.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ForgeProgressBar(
                        progress = progress,
                        height = 10.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
