package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.fsrs.CardMaturityBreakdown
import com.example.domain.fsrs.ForecastDayBucket
import com.example.domain.fsrs.RetentionStats
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardMaturityBreakdownCard(
    maturity: CardMaturityBreakdown,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val total = maturity.totalCount.coerceAtLeast(1)

    val segments = listOf(
        Triple("New", maturity.newCount, palette.primarySolid),
        Triple("Learning", maturity.learningCount, palette.warning),
        Triple("Young", maturity.youngCount, palette.xpGold),
        Triple("Mature", maturity.matureCount, palette.correct),
        Triple("Suspended", maturity.suspendedCount, palette.textTertiary)
    )

    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_maturity_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ForgeTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            tint = palette.onPrimaryContainer,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = "Card Maturity",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = "${formatNumber(maturity.totalCount)} total",
                    style = ForgeTheme.extendedTypography.numericSmall,
                    color = palette.accentText
                )
            }

            // Segmented distribution bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceTinted)
            ) {
                segments.forEach { (_, count, color) ->
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(count.toFloat() / total.toFloat())
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                segments.forEach { (label, count, color) ->
                    MaturityLegendPill(label = label, count = count, color = color)
                }
                if (maturity.leechCount > 0) {
                    MaturityLegendPill(label = "Leeches", count = maturity.leechCount, color = palette.wrong)
                }
            }
        }
    }
}

@Composable
private fun MaturityLegendPill(
    label: String,
    count: Int,
    color: Color
) {
    val palette = ForgeTheme.palette
    Surface(
        shape = RoundedCornerShape(ForgeTheme.radii.pill),
        color = palette.surfaceTinted,
        border = BorderStroke(0.75.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = "$label: ${formatNumber(count)}",
                style = ForgeTheme.extendedTypography.caption,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewForecastChartCard(
    forecast: List<ForecastDayBucket>,
    pausedDueCardsCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val totalProjected = forecast.sumOf { it.totalCount }
    val maxDay = forecast.maxOfOrNull { it.totalCount }?.coerceAtLeast(1) ?: 1
    var selectedDayOffset by remember { mutableStateOf<Int?>(null) }
    val selectedBucket = forecast.find { it.dayOffset == selectedDayOffset }

    val legendSegments = remember(forecast) {
        val map = linkedMapOf<String, String>()
        forecast.forEach { bucket ->
            bucket.folderSegments.forEach { seg ->
                if (!map.containsKey(seg.folderName)) {
                    map[seg.folderName] = seg.colorHex
                }
            }
        }
        map.entries.toList()
    }

    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_forecast_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ForgeTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.correctContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = palette.correct,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = "14-Day Review Forecast",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = "${formatNumber(totalProjected)} due",
                    style = ForgeTheme.extendedTypography.numericSmall,
                    color = palette.correct
                )
            }

            if (forecast.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    forecast.forEachIndexed { idx, bucket ->
                        val frac = (bucket.totalCount.toFloat() / maxDay.toFloat()).coerceIn(0f, 1f)
                        val isSelected = selectedDayOffset == bucket.dayOffset
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    selectedDayOffset = if (isSelected) null else bucket.dayOffset
                                }
                                .testTag("forecast_bar_${bucket.dayOffset}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(if (isSelected) 13.dp else 10.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (isSelected) palette.primaryContainer else palette.surfaceTinted
                                        )
                                )
                                if (bucket.totalCount > 0) {
                                    if (bucket.dayOffset == 0 && bucket.todayBacklogCount > 0) {
                                        Column(
                                            modifier = Modifier
                                                .width(if (isSelected) 13.dp else 10.dp)
                                                .fillMaxHeight(frac.coerceAtLeast(0.12f))
                                                .clip(RoundedCornerShape(6.dp))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(bucket.todayBacklogCount.toFloat())
                                                    .fillMaxWidth()
                                                    .background(palette.warning.copy(alpha = 0.42f))
                                            )
                                            if (bucket.todayQueueCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(bucket.todayQueueCount.toFloat())
                                                        .fillMaxWidth()
                                                        .background(palette.warning)
                                                )
                                            }
                                        }
                                    } else if (bucket.folderSegments.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .width(if (isSelected) 13.dp else 10.dp)
                                                .fillMaxHeight(frac.coerceAtLeast(0.10f))
                                                .clip(RoundedCornerShape(6.dp))
                                        ) {
                                            bucket.folderSegments.forEach { seg ->
                                                if (seg.count > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(seg.count.toFloat())
                                                            .fillMaxWidth()
                                                            .background(parseHexColor(seg.colorHex))
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .width(if (isSelected) 13.dp else 10.dp)
                                                .fillMaxHeight(frac.coerceAtLeast(0.10f))
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (idx == 0) palette.warning else palette.primarySolid
                                                )
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (idx == 0) "Now" else if (idx % 2 == 1) bucket.label else "",
                                style = ForgeTheme.extendedTypography.caption.copy(fontSize = 9.sp),
                                color = if (isSelected || idx == 0) palette.textPrimary else palette.textTertiary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (selectedBucket != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceTinted,
                    border = BorderStroke(1.dp, palette.outlineSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forecast_selected_day_detail")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val headerText = if (selectedBucket.dayOffset == 0) {
                            "Today: ${formatNumber(selectedBucket.totalCount)} total (${formatNumber(selectedBucket.todayQueueCount)} Queue + ${formatNumber(selectedBucket.todayBacklogCount)} Backlog)"
                        } else {
                            "Day +${selectedBucket.dayOffset} (${selectedBucket.label}): ${formatNumber(selectedBucket.totalCount)} due"
                        }
                        Text(
                            text = headerText,
                            style = ForgeTheme.extendedTypography.caption,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        if (selectedBucket.folderSegments.isNotEmpty()) {
                            Text(
                                text = selectedBucket.folderSegments.joinToString(" • ") {
                                    "${it.folderName}: ${it.count}"
                                },
                                style = ForgeTheme.extendedTypography.caption,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            if (legendSegments.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    legendSegments.take(6).forEach { (folderName, hex) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                            )
                            Text(
                                text = folderName,
                                style = ForgeTheme.extendedTypography.caption,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            val todayBucket = forecast.firstOrNull { it.dayOffset == 0 }
            if (todayBucket != null && todayBucket.todayBacklogCount > 0) {
                Text(
                    text = "Today bar: solid = Queue (${formatNumber(todayBucket.todayQueueCount)}), light = Backlog (${formatNumber(todayBucket.todayBacklogCount)}). Tap any bar for details.",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary
                )
            }

            if (pausedDueCardsCount > 0) {
                Text(
                    text = "${formatNumber(pausedDueCardsCount)} paused cards excluded",
                    style = ForgeTheme.extendedTypography.caption,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.warning,
                    modifier = Modifier.testTag("forecast_paused_excluded_note")
                )
            }
        }
    }
}

@Composable
fun TrueRetentionCard(
    stats: RetentionStats,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    ForgeElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_retention_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ForgeTheme.spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.correctContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = palette.correct,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = "True Retention",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${formatNumber(stats.totalPassed)} / ${formatNumber(stats.totalReviews)} reviews passed • ${formatNumber(stats.totalLapses)} lapses",
                        style = ForgeTheme.extendedTypography.caption,
                        color = palette.textSecondary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(ForgeTheme.radii.pill),
                color = palette.correctContainer,
                border = BorderStroke(1.dp, palette.correct.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "${stats.trueRetentionPercent}%",
                    style = ForgeTheme.extendedTypography.numericMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.correct,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}
