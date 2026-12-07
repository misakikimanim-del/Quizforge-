package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.FolderEntity
import com.example.domain.csv.CardCsvMultiImportPreview
import com.example.domain.csv.CsvFileMatchKind
import com.example.domain.csv.ImportResult
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.toHierarchyFolder
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeStaggeredEntrance
import com.example.ui.util.ForgeHaptics

private enum class ImportHeaderOutcome {
    SUCCESS,
    WARNING,
    ERROR
}

/**
 * Polished Stage 6C CSV Import Summary Dialog:
 * - Animated self-drawing ring header with popping status icon & outcome haptic
 * - 3 count-up hero tiles (Decks created, Cards imported, Rows skipped)
 * - Staggered per-deck breakdown cards (auto-expanded when errors exist, max 65% list height)
 * - Pinned footer ("Done" + optional "Open Library")
 */
@Composable
fun CsvImportSummaryDialog(
    results: List<ImportResult>,
    onDismiss: () -> Unit,
    onOpenLibrary: (() -> Unit)? = null,
    deckColorsByName: Map<String, String> = emptyMap()
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current

    val decksCreated = remember(results) { results.count { it.importedCardsCount > 0 } }
    val totalImported = remember(results) { results.sumOf { it.importedCardsCount } }
    val totalSkipped = remember(results) { results.sumOf { it.skippedCardsCount } }
    val totalRows = remember(results) { results.sumOf { it.totalRowsProcessed } }
    val hasAnyErrors = remember(results) { results.any { it.errors.isNotEmpty() } }

    val outcome = remember(totalImported, totalSkipped, hasAnyErrors) {
        when {
            totalImported == 0 -> ImportHeaderOutcome.ERROR
            totalSkipped > 0 || hasAnyErrors -> ImportHeaderOutcome.WARNING
            else -> ImportHeaderOutcome.SUCCESS
        }
    }

    LaunchedEffect(results) {
        if (outcome == ImportHeaderOutcome.SUCCESS) {
            ForgeHaptics.confirm(view)
        } else {
            ForgeHaptics.tap(view)
        }
    }

    val ringColors = when (outcome) {
        ImportHeaderOutcome.SUCCESS -> listOf(palette.correct, Color(0xFF10B981))
        ImportHeaderOutcome.WARNING -> listOf(palette.warning, palette.streakFlame)
        ImportHeaderOutcome.ERROR -> listOf(palette.wrong, Color(0xFFEF4444))
    }
    val statusColor = when (outcome) {
        ImportHeaderOutcome.SUCCESS -> palette.correct
        ImportHeaderOutcome.WARNING -> palette.warning
        ImportHeaderOutcome.ERROR -> palette.wrong
    }
    val statusBg = when (outcome) {
        ImportHeaderOutcome.SUCCESS -> palette.correctContainer
        ImportHeaderOutcome.WARNING -> palette.warningContainer
        ImportHeaderOutcome.ERROR -> palette.wrongContainer
    }
    val statusIcon = when (outcome) {
        ImportHeaderOutcome.SUCCESS -> Icons.Default.Check
        ImportHeaderOutcome.WARNING -> Icons.Default.WarningAmber
        ImportHeaderOutcome.ERROR -> Icons.Default.ErrorOutline
    }
    val ringProgress = if (totalRows <= 0) {
        1f
    } else {
        (totalImported.toFloat() / totalRows.toFloat()).coerceIn(0.10f, 1f)
    }

    val iconPop = remember { Animatable(if (reducedMotion) 1f else 0.45f) }
    LaunchedEffect(results, reducedMotion) {
        if (reducedMotion) {
            iconPop.snapTo(1f)
        } else {
            iconPop.snapTo(0.45f)
            iconPop.animateTo(1f, ForgeMotion.bouncySpring())
        }
    }

    val titleText = if (outcome == ImportHeaderOutcome.SUCCESS) {
        "Import complete"
    } else {
        "Import finished with warnings"
    }
    val subtitleText = when {
        results.size == 1 -> results.first().sourceFilename
        else -> "${results.size} CSV files processed"
    }

    ForgeDialogShell(
        title = titleText,
        subtitle = subtitleText,
        onDismissRequest = onDismiss,
        icon = {
            ForgeRingProgress(
                progress = ringProgress,
                size = 50.dp,
                strokeWidth = 4.5.dp,
                sweepColors = ringColors,
                trackColor = statusBg
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer {
                            scaleX = iconPop.value
                            scaleY = iconPop.value
                        }
                        .clip(CircleShape)
                        .background(statusBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = titleText,
                        tint = statusColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        },
        dismissButton = if (onOpenLibrary != null) {
            {
                ForgeSecondaryButton(
                    text = "Open Library",
                    onClick = onOpenLibrary,
                    icon = Icons.Default.FolderOpen,
                    testTag = "csv_summary_open_library_button"
                )
            }
        } else null,
        confirmButton = {
            ForgeGradientButton(
                text = "Done",
                onClick = onDismiss,
                testTag = "csv_summary_done_button"
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3 Hero Summary Tiles with count-up numbers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ImportHeroStatTile(
                    label = "Decks created",
                    value = decksCreated,
                    accentColor = palette.accentText,
                    containerColor = palette.primaryContainer,
                    modifier = Modifier.weight(1f),
                    testTag = "csv_hero_decks_created"
                )
                ImportHeroStatTile(
                    label = "Cards imported",
                    value = totalImported,
                    accentColor = palette.correct,
                    containerColor = palette.correctContainer,
                    modifier = Modifier.weight(1f),
                    testTag = "csv_hero_cards_imported"
                )
                ImportHeroStatTile(
                    label = "Rows skipped",
                    value = totalSkipped,
                    accentColor = if (totalSkipped > 0) palette.warning else palette.textTertiary,
                    containerColor = if (totalSkipped > 0) palette.warningContainer else palette.surfaceTinted,
                    modifier = Modifier.weight(1f),
                    testTag = "csv_hero_rows_skipped"
                )
            }

            // Per-deck breakdown (bounded <= 65% available height; shrinks cleanly for 1 file)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val maxListHeight = (maxHeight * 0.65f).coerceIn(220.dp, 420.dp)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxListHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(results, key = { idx, item -> "${idx}_${item.sourceFilename}" }) { index, res ->
                        val fallbackColor = CURATED_DECK_COLORS[index % CURATED_DECK_COLORS.size]
                        val deckColorHex = deckColorsByName[res.deckName] ?: fallbackColor
                        ImportDeckBreakdownCard(
                            index = index,
                            result = res,
                            colorHex = deckColorHex
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportHeroStatTile(
    label: String,
    value: Int,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val palette = ForgeTheme.palette
    Surface(
        modifier = modifier.then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            ForgeRollingNumber(
                targetValue = value,
                style = ForgeTheme.extendedTypography.numericLarge.copy(fontSize = 20.sp),
                color = if (value == 0 && accentColor == palette.textTertiary) palette.textSecondary else accentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ImportDeckBreakdownCard(
    index: Int,
    result: ImportResult,
    colorHex: String
) {
    val palette = ForgeTheme.palette
    val userPalette = rememberUserColorPalette(colorHex)
    val view = LocalView.current
    val hasIssues = result.errors.isNotEmpty() || result.skippedCardsCount > 0 || result.importedCardsCount == 0
    var expanded by remember(index, result.errors.isNotEmpty()) {
        mutableStateOf(result.errors.isNotEmpty())
    }

    val progressFraction = if (result.totalRowsProcessed > 0) {
        (result.importedCardsCount.toFloat() / result.totalRowsProcessed.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val progressTint = when {
        result.importedCardsCount == 0 -> palette.wrong
        hasIssues -> palette.warning
        else -> userPalette.capsuleColor
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (result.errors.isNotEmpty()) palette.warning.copy(alpha = 0.45f) else palette.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .forgeStaggeredEntrance(index = index)
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                ForgeHaptics.tick(view)
                expanded = !expanded
            }
            .testTag("toggle_csv_errors_$index")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(userPalette.capsuleColor)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.deckName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${result.importedCardsCount} of ${result.totalRowsProcessed} imported",
                        style = ForgeTheme.extendedTypography.caption,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    // Thin progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceTinted)
                    ) {
                        if (progressFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(progressTint)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Icon(
                    imageVector = if (hasIssues) Icons.Default.WarningAmber else Icons.Default.CheckCircle,
                    contentDescription = if (hasIssues) "Import warnings" else "Imported cleanly",
                    tint = if (hasIssues) palette.warning else palette.correct,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse details" else "Expand details",
                    tint = palette.textTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Exact 3 numbers per file
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surfaceTinted)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DeckDetailMiniStat(
                            label = "Processed",
                            value = result.totalRowsProcessed.toString(),
                            color = palette.textPrimary
                        )
                        DeckDetailMiniStat(
                            label = "Imported",
                            value = result.importedCardsCount.toString(),
                            color = palette.correct
                        )
                        DeckDetailMiniStat(
                            label = "Skipped",
                            value = result.skippedCardsCount.toString(),
                            color = if (result.skippedCardsCount > 0) palette.warning else palette.textSecondary
                        )
                    }

                    if (result.errors.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            result.errors.forEach { err ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.wrongContainer,
                                    border = BorderStroke(1.dp, palette.wrong.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Row ${err.rowNumber}: ${err.errorMessage}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.5.sp
                                        ),
                                        color = palette.wrong,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckDetailMiniStat(
    label: String,
    value: String,
    color: Color
) {
    val palette = ForgeTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label: ",
            style = ForgeTheme.extendedTypography.caption,
            color = palette.textSecondary
        )
        Text(
            text = value,
            style = ForgeTheme.extendedTypography.caption.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = color
        )
    }
}

/**
 * Dry-run Multi-CSV Preview Dialog for card imports.
 * Lets the user review exact decks, in-place updates, subfolders, skipped rows, failed files,
 * and change the destination folder before writing anything to Room.
 */
@Composable
fun CardCsvImportPreviewDialog(
    preview: CardCsvMultiImportPreview,
    allFolders: List<FolderEntity>,
    onChangeDestination: (Long?) -> Unit,
    onConfirmImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = ForgeTheme.palette
    var showDestPicker by remember { mutableStateOf(false) }

    val hFolders = remember(allFolders) { allFolders.map { it.toHierarchyFolder() } }
    val hById = remember(hFolders) { FolderHierarchyHelper.byId(hFolders) }
    val destPathLabel = remember(preview.destinationFolderId, hById) {
        val path = FolderHierarchyHelper.pathString(preview.destinationFolderId, hById)
        if (path.isBlank()) "Library Root" else path
    }
    val canCommit = preview.totalNewCards > 0

    ForgeDialogShell(
        title = "Review Card CSV Import",
        subtitle = "${preview.files.size} file${if (preview.files.size == 1) "" else "s"} ready to review before saving",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.FolderOpen,
        confirmButton = {
            ForgeGradientButton(
                text = if (canCommit) "Import ${preview.totalNewCards} Cards" else "Nothing to Import",
                enabled = canCommit,
                onClick = onConfirmImport,
                testTag = "confirm_card_csv_preview_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(
                text = "Cancel",
                onClick = onDismiss,
                testTag = "cancel_card_csv_preview_button"
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceTinted,
                border = BorderStroke(1.dp, palette.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDestPicker = true }
                    .testTag("card_csv_preview_destination_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DESTINATION FOLDER",
                            style = ForgeTheme.extendedTypography.caption.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textTertiary
                        )
                        Text(
                            text = destPathLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.primarySolid
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ImportHeroStatTile(
                    label = "New decks",
                    value = preview.totalNewDecks,
                    accentColor = palette.accentText,
                    containerColor = palette.primaryContainer,
                    modifier = Modifier.weight(1f)
                )
                ImportHeroStatTile(
                    label = "Updated",
                    value = preview.totalUpdatedDecks,
                    accentColor = palette.correct,
                    containerColor = palette.correctContainer,
                    modifier = Modifier.weight(1f)
                )
                ImportHeroStatTile(
                    label = "Subfolders",
                    value = preview.totalNewSubFolders,
                    accentColor = palette.textPrimary,
                    containerColor = palette.surfaceTinted,
                    modifier = Modifier.weight(1f)
                )
            }

            if (preview.failedFilesCount > 0 || preview.totalSkippedRows > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.warningContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildString {
                            if (preview.failedFilesCount > 0) {
                                append("${preview.failedFilesCount} file(s) failed and will be skipped cleanly. ")
                            }
                            if (preview.totalSkippedRows > 0) {
                                append("${preview.totalSkippedRows} malformed row(s) skipped.")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.warning,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(preview.files, key = { idx, f -> "${idx}_${f.filename}" }) { _, file ->
                    val statusColor = when (file.matchKind) {
                        CsvFileMatchKind.NEW_DECK -> palette.accentText
                        CsvFileMatchKind.UPDATE_EXISTING_IN_PLACE -> palette.correct
                        CsvFileMatchKind.FAILED -> palette.wrong
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = file.resolvedDeckName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = when (file.matchKind) {
                                        CsvFileMatchKind.NEW_DECK -> "NEW"
                                        CsvFileMatchKind.UPDATE_EXISTING_IN_PLACE -> "UPDATE"
                                        CsvFileMatchKind.FAILED -> "FAILED"
                                    },
                                    style = ForgeTheme.extendedTypography.caption,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = statusColor
                                )
                            }
                            if (file.fileError != null) {
                                Text(
                                    text = file.fileError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.wrong
                                )
                            } else {
                                Text(
                                    text = "${file.validCardsCount} cards • ${file.skippedRowsCount} skipped" +
                                        (file.targetFolderPath?.let { " • Folder: $it" } ?: ""),
                                    style = ForgeTheme.extendedTypography.caption,
                                    color = palette.textSecondary
                                )
                                file.warnings.forEach { warn ->
                                    Text(
                                        text = warn,
                                        style = ForgeTheme.extendedTypography.caption,
                                        color = palette.warning
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDestPicker) {
        HierarchyFolderPickerDialog(
            title = "Select Import Destination",
            folders = hFolders,
            currentParentId = preview.destinationFolderId,
            allowRootSelection = true,
            rootLabel = "Library Root",
            onDismiss = { showDestPicker = false },
            onSelectFolderId = { chosen ->
                showDestPicker = false
                onChangeDestination(chosen)
            }
        )
    }
}

