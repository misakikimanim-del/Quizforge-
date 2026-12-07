package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.models.CardWithOptions
import com.example.domain.study.StudyFilterMode
import com.example.domain.study.StudySessionConfig
import com.example.ui.theme.ForgeTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyOptionsBottomSheet(
    title: String,
    availableCards: List<CardWithOptions>,
    initialConfig: StudySessionConfig,
    onDismiss: () -> Unit,
    onStartSession: (StudySessionConfig, Boolean) -> Unit,
    confirmLabel: String = "Start Session"
) {
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing

    var roundSize by remember(initialConfig) { mutableStateOf(initialConfig.roundSize) }
    var filterMode by remember(initialConfig) { mutableStateOf(initialConfig.filterMode) }
    var directAnswerMode by remember(initialConfig) { mutableStateOf(initialConfig.directAnswerMode) }
    var saveAsDefaults by remember { mutableStateOf(false) }

    val allCount = availableCards.size
    val dueCount = remember(availableCards) { availableCards.count { it.isDue } }
    val weakCount = remember(availableCards) { availableCards.count { it.totalLapses > 0 } }
    val flaggedCount = remember(availableCards) { availableCards.count { !it.card.isSuspended && it.card.isFlagged } }

    val matchingPoolCount = when (filterMode) {
        StudyFilterMode.ALL_DUE_FIRST -> allCount
        StudyFilterMode.DUE_ONLY -> dueCount
        StudyFilterMode.WEAK_LAPSES -> weakCount
        StudyFilterMode.FLAGGED -> flaggedCount
    }
    val effectiveCount = roundSize?.takeIf { it > 0 }?.let { minOf(it, matchingPoolCount) } ?: matchingPoolCount

    ForgeBottomSheetShell(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("study_options_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = spacing.lg, vertical = spacing.sm)
                .padding(bottom = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = palette.accentText,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(spacing.xs))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(spacing.xs))

                Surface(
                    shape = RoundedCornerShape(ForgeTheme.radii.pill),
                    color = if (matchingPoolCount > 0) palette.primaryContainer else palette.warningContainer,
                    border = BorderStroke(
                        1.dp,
                        if (matchingPoolCount > 0) palette.primarySolid.copy(alpha = 0.4f) else palette.warning.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.testTag("study_options_match_count")
                ) {
                    Text(
                        text = "$effectiveCount ready",
                        style = ForgeTheme.extendedTypography.numericSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (matchingPoolCount > 0) palette.onPrimaryContainer else palette.warning,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // 1. Round Length
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Round Length",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val sizeChoices = listOf(5 to "5", 10 to "10", 20 to "20", null to "All")
                    sizeChoices.forEach { (value, label) ->
                        val tag = if (value == null) "study_opt_size_all" else "study_opt_size_$value"
                        ForgeFilterChip(
                            text = label,
                            selected = roundSize == value,
                            onClick = { roundSize = value },
                            modifier = Modifier.weight(1f),
                            testTag = tag
                        )
                    }
                }
            }

            // 2. Card Filter
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Card Filter",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ForgeFilterChip(
                        text = "All ($allCount)",
                        selected = filterMode == StudyFilterMode.ALL_DUE_FIRST,
                        onClick = { filterMode = StudyFilterMode.ALL_DUE_FIRST },
                        testTag = "study_opt_filter_all"
                    )
                    ForgeFilterChip(
                        text = "Due ($dueCount)",
                        selected = filterMode == StudyFilterMode.DUE_ONLY,
                        onClick = { filterMode = StudyFilterMode.DUE_ONLY },
                        testTag = "study_opt_filter_due"
                    )
                    ForgeFilterChip(
                        text = "Needs Work ($weakCount)",
                        selected = filterMode == StudyFilterMode.WEAK_LAPSES,
                        onClick = { filterMode = StudyFilterMode.WEAK_LAPSES },
                        testTag = "study_opt_filter_weak"
                    )
                    ForgeFilterChip(
                        text = "Flagged ($flaggedCount)",
                        selected = filterMode == StudyFilterMode.FLAGGED,
                        onClick = { filterMode = StudyFilterMode.FLAGGED },
                        testTag = "study_opt_filter_flagged"
                    )
                }
            }

            // 3. Direct Answer Mode toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceTinted,
                border = BorderStroke(1.dp, palette.outlineSubtle)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = palette.accentText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Direct Answer Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Show answer choices immediately without Reveal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        ForgeSwitch(
                            checked = directAnswerMode,
                            onCheckedChange = { directAnswerMode = it },
                            modifier = Modifier.testTag("study_opt_direct_mode_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Save as my default preferences",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        ForgeSwitch(
                            checked = saveAsDefaults,
                            onCheckedChange = { saveAsDefaults = it },
                            modifier = Modifier.testTag("study_opt_save_defaults_switch")
                        )
                    }
                }
            }

            // 4. Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ForgeSecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    testTag = "study_opt_cancel_button"
                )
                ForgeGradientButton(
                    text = if (matchingPoolCount == 0) "No Matching Cards" else "$confirmLabel ($effectiveCount)",
                    enabled = matchingPoolCount > 0,
                    onClick = {
                        onStartSession(
                            StudySessionConfig(
                                roundSize = roundSize,
                                filterMode = filterMode,
                                directAnswerMode = directAnswerMode
                            ),
                            saveAsDefaults
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (matchingPoolCount > 0) palette.onGradient else palette.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "study_opt_start_button"
                )
            }
        }
    }
}
