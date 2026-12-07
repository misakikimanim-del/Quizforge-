package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationEntity
import com.example.data.local.entities.StationFolderEntity
import com.example.data.local.models.StationWithConcepts
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.toHierarchyFolder
import com.example.domain.station.CsvIssueSeverity
import com.example.domain.station.StationCsvImportReport
import com.example.domain.station.StationCsvMultiPreview
import com.example.domain.station.StationCsvParser
import com.example.domain.station.StationType
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.ForgeWidthClass
import com.example.ui.theme.LocalForgeWidthClass
import com.example.ui.util.ForgeHaptics
import java.util.UUID

@Composable
fun StationCsvImportReportDialog(
    report: StationCsvImportReport,
    onDismiss: () -> Unit
) {
    val palette = ForgeTheme.palette
    val errorCount = report.issues.count { it.severity == CsvIssueSeverity.ERROR }
    val warningCount = report.issues.count { it.severity == CsvIssueSeverity.WARNING }

    ForgeDialogShell(
        title = "Station CSV Import",
        subtitle = "${report.stationsImported} new • ${report.stationsUpdated} updated • ${report.conceptsImported} concepts",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.UploadFile,
        headerIconTint = if (errorCount > 0) palette.warning else palette.correct,
        headerIconBg = if (errorCount > 0) palette.warningContainer else palette.correctContainer,
        confirmButton = {
            ForgeGradientButton(
                text = "Done",
                onClick = onDismiss,
                testTag = "station_csv_report_done_button"
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.primaryContainer
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${report.stationsImported + report.stationsUpdated}",
                            style = ForgeTheme.extendedTypography.numericLarge,
                            color = palette.onPrimaryContainer
                        )
                        Text(
                            text = "Stations",
                            style = ForgeTheme.extendedTypography.caption,
                            color = palette.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceTinted
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${report.conceptsImported}",
                            style = ForgeTheme.extendedTypography.numericLarge,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Concepts",
                            style = ForgeTheme.extendedTypography.caption,
                            color = palette.textSecondary
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = if (errorCount > 0) palette.wrongContainer else palette.warningContainer.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${errorCount + warningCount}",
                            style = ForgeTheme.extendedTypography.numericLarge,
                            color = if (errorCount > 0) palette.wrong else palette.warning
                        )
                        Text(
                            text = "Issues",
                            style = ForgeTheme.extendedTypography.caption,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            if (report.issues.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.correctContainer.copy(alpha = 0.55f))
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = palette.correct,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "All rows validated cleanly with no schema or coverage warnings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
            } else {
                Text(
                    text = "ROW VALIDATION DETAILS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textTertiary
                )
                report.issues.take(40).forEach { issue ->
                    val isErr = issue.severity == CsvIssueSeverity.ERROR
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isErr) palette.wrongContainer.copy(alpha = 0.45f) else palette.warningContainer.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (isErr) palette.wrong.copy(alpha = 0.35f) else palette.warning.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${issue.severity.name} • ${issue.fileLabel} (Row ${issue.rowNumber})",
                                style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isErr) palette.wrong else palette.warning
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = issue.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dry-run preview dialog for multi-file Station CSV imports before committing to Room.
 */
@Composable
fun StationCsvImportPreviewDialog(
    preview: StationCsvMultiPreview,
    allStationFolders: List<StationFolderEntity>,
    onChangeDestination: (Long?) -> Unit,
    onConfirmImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = ForgeTheme.palette
    var showDestPicker by remember { mutableStateOf(false) }

    val hFolders = remember(allStationFolders) { allStationFolders.map { it.toHierarchyFolder() } }
    val hById = remember(hFolders) { FolderHierarchyHelper.byId(hFolders) }
    val destPathLabel = remember(preview.destinationFolderId, hById) {
        val path = FolderHierarchyHelper.pathString(preview.destinationFolderId, hById)
        if (path.isBlank()) "Stations Root" else path
    }
    val report = preview.combinedReport
    val canImport = report.parsedStations.isNotEmpty() || report.parsedConcepts.isNotEmpty()

    ForgeDialogShell(
        title = "Review Station CSV Import",
        subtitle = "${report.stationsImported} new • ${report.stationsUpdated} update • ${report.conceptsImported} concepts",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.UploadFile,
        confirmButton = {
            ForgeGradientButton(
                text = if (canImport) "Import Stations" else "Nothing Valid",
                enabled = canImport,
                onClick = onConfirmImport,
                testTag = "confirm_station_csv_preview_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(
                text = "Cancel",
                onClick = onDismiss,
                testTag = "cancel_station_csv_preview_button"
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
                    .testTag("station_csv_preview_destination_button")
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
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = palette.primaryContainer) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${report.stationsImported + report.stationsUpdated}", style = ForgeTheme.extendedTypography.numericLarge, color = palette.onPrimaryContainer)
                        Text("Stations", style = ForgeTheme.extendedTypography.caption, color = palette.onPrimaryContainer.copy(alpha = 0.85f))
                    }
                }
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = palette.surfaceTinted) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${report.conceptsImported}", style = ForgeTheme.extendedTypography.numericLarge, color = palette.textPrimary)
                        Text("Concepts", style = ForgeTheme.extendedTypography.caption, color = palette.textSecondary)
                    }
                }
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = palette.surfaceTinted) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${preview.newSubFoldersCount}", style = ForgeTheme.extendedTypography.numericLarge, color = palette.textPrimary)
                        Text("Subfolders", style = ForgeTheme.extendedTypography.caption, color = palette.textSecondary)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(preview.fileStatuses, key = { it.filename + it.roleLabel }) { fs ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(
                            1.dp,
                            if (fs.fileError != null) palette.wrong.copy(alpha = 0.45f) else palette.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${fs.filename} • ${fs.roleLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = fs.fileError ?: "${fs.rowsAccepted} rows • ${fs.errorCount} issues",
                                style = ForgeTheme.extendedTypography.caption,
                                color = if (fs.fileError != null) palette.wrong else palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDestPicker) {
        HierarchyFolderPickerDialog(
            title = "Select Station Destination",
            folders = hFolders,
            currentParentId = preview.destinationFolderId,
            allowRootSelection = true,
            rootLabel = "Stations Root",
            onDismiss = { showDestPicker = false },
            onSelectFolderId = { chosen ->
                showDestPicker = false
                onChangeDestination(chosen)
            }
        )
    }
}

@Composable
fun StationExitDraftDialog(
    canSaveDraft: Boolean,
    onSaveDraftAndExit: () -> Unit,
    onDiscardAndExit: () -> Unit,
    onStay: () -> Unit
) {
    val palette = ForgeTheme.palette
    val amberBrush = remember(palette.warning) {
        Brush.horizontalGradient(listOf(palette.warning, palette.streakFlame))
    }

    ForgeDialogShell(
        title = "Leave Station?",
        subtitle = if (canSaveDraft) "Your typed fragments are auto-saved locally." else "Your confirmation progress will be lost.",
        onDismissRequest = onStay,
        headerIconVector = Icons.Default.WarningAmber,
        headerIconTint = palette.warning,
        headerIconBg = palette.warningContainer,
        confirmButton = {
            if (canSaveDraft) {
                ForgeGradientButton(
                    text = "Save Draft & Exit",
                    onClick = onSaveDraftAndExit,
                    testTag = "station_exit_save_draft_button"
                )
            } else {
                ForgeGradientButton(
                    text = "Exit Station",
                    onClick = onDiscardAndExit,
                    brush = amberBrush,
                    testTag = "station_exit_discard_button"
                )
            }
        },
        dismissButton = {
            ForgeQuietTextButton(
                text = "Stay",
                onClick = onStay,
                testTag = "station_exit_stay_button"
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (canSaveDraft) {
                    "You can save your draft and resume right where you left off from the Station Hub, or discard this run."
                } else {
                    "Leave now without completing debrief? No station score or cards will be recorded."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            if (canSaveDraft) {
                ForgeSecondaryButton(
                    text = "Discard Draft & Exit",
                    onClick = onDiscardAndExit,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "station_exit_discard_button"
                )
            }
        }
    }
}

private data class ConceptDraftItem(
    val uid: Long,
    val existingId: Long,
    val conceptId: String,
    val section: String,
    val concept: String,
    val synonyms: String,
    val critical: Boolean,
    val negationProne: Boolean,
    val value: String,
    val whyItMatters: String,
    val commonMistake: String,
    val alternatives: String,
    val linkedNodeId: String
)

@Composable
fun StationEditorModal(
    initialStation: StationWithConcepts?,
    onDismiss: () -> Unit,
    onSave: (StationEntity, List<StationConceptEntity>) -> Unit,
    availableFolders: List<StationFolderEntity> = emptyList(),
    defaultFolderId: Long? = null
) {
    val palette = ForgeTheme.palette
    val widthClass = LocalForgeWidthClass.current
    val isPhoneSheet = widthClass == ForgeWidthClass.COMPACT
    val view = LocalView.current

    val isEditing = initialStation != null
    val initialEntity = initialStation?.station
    var caseId by remember(initialStation) {
        mutableStateOf(
            initialEntity?.caseId ?: "stn_${UUID.randomUUID().toString().take(8)}"
        )
    }
    var title by remember(initialStation) { mutableStateOf(initialEntity?.title.orEmpty()) }
    var stationType by remember(initialStation) {
        mutableStateOf(StationType.fromString(initialEntity?.stationType).id)
    }
    var level by remember(initialStation) { mutableIntStateOf(initialEntity?.level ?: 1) }
    var topicGroup by remember(initialStation) { mutableStateOf(initialEntity?.topicGroup ?: "Acute Care") }
    var selectedFolderId by remember(initialStation, defaultFolderId) {
        mutableStateOf(initialEntity?.folderId ?: defaultFolderId)
    }
    var showFolderPicker by remember { mutableStateOf(false) }
    var tagsText by remember(initialStation) { mutableStateOf(initialEntity?.tags.orEmpty()) }
    var timeLimitMin by remember(initialStation) {
        mutableIntStateOf(initialEntity?.timeLimitMin ?: 5)
    }
    var stem by remember(initialStation) { mutableStateOf(initialEntity?.stem.orEmpty()) }
    var candidateInstructions by remember(initialStation) {
        mutableStateOf(initialEntity?.candidateInstructions ?: "Assess, prioritise, and state immediate management.")
    }
    var modelAnswer by remember(initialStation) { mutableStateOf(initialEntity?.modelAnswer.orEmpty()) }
    var guidedHint by remember(initialStation) { mutableStateOf(initialEntity?.guidedHint.orEmpty()) }
    var twistText by remember(initialStation) { mutableStateOf(initialEntity?.twistText.orEmpty()) }
    var verified by remember(initialStation) { mutableStateOf(initialEntity?.verified ?: true) }

    val availableSections = remember(stationType) { StationType.fromString(stationType).sections }
    var nextConceptUid by remember(initialStation) {
        mutableLongStateOf((initialStation?.concepts?.size ?: 1).toLong() + 10L)
    }
    var concepts by remember(initialStation) {
        val initialList = initialStation?.orderedConcepts().orEmpty()
        mutableStateOf(
            if (initialList.isNotEmpty()) {
                initialList.mapIndexed { idx, c ->
                    ConceptDraftItem(
                        uid = idx.toLong() + 1L,
                        existingId = c.id,
                        conceptId = c.conceptId,
                        section = c.section,
                        concept = c.concept,
                        synonyms = c.synonyms,
                        critical = c.critical,
                        negationProne = c.negationProne,
                        value = c.value,
                        whyItMatters = c.whyItMatters,
                        commonMistake = c.commonMistake,
                        alternatives = c.alternatives,
                        linkedNodeId = c.linkedNodeId
                    )
                }
            } else {
                listOf(
                    ConceptDraftItem(
                        uid = 1L,
                        existingId = 0L,
                        conceptId = "c_1",
                        section = StationType.fromString(stationType).sections.first(),
                        concept = "",
                        synonyms = "",
                        critical = false,
                        negationProne = false,
                        value = "",
                        whyItMatters = "",
                        commonMistake = "",
                        alternatives = "",
                        linkedNodeId = ""
                    )
                )
            }
        )
    }

    val validConcepts = concepts.filter { it.concept.trim().isNotBlank() }
    val validationError = when {
        caseId.trim().isBlank() -> "Case ID is required"
        title.trim().isBlank() -> "Station title is required"
        stem.trim().isBlank() -> "Clinical stem is required"
        modelAnswer.trim().isBlank() -> "Model answer is required"
        validConcepts.isEmpty() -> "Add at least 1 concept to mark"
        else -> null
    }
    val canSave = validationError == null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = true
        )
    ) {
        ApplyDialogWindowBlur()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = if (palette.isDark) 0.72f else 0.50f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onDismiss() }
            )

            val cardShape = RoundedCornerShape(24.dp)
            val maxCardHeight = (maxHeight * 0.90f).coerceAtLeast(340.dp)

            Surface(
                modifier = Modifier
                    .padding(horizontal = if (isPhoneSheet) 12.dp else 24.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .heightIn(max = maxCardHeight)
                    .border(1.dp, palette.hairlineBorderBrush, cardShape)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .testTag("station_editor_modal"),
                shape = cardShape,
                color = palette.surfaceRaised
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Compact Top Bar with Cancel (left) + Title + Save (right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("station_editor_cancel_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textSecondary
                            )
                        }

                        Text(
                            text = if (isEditing) "Edit Station" else "New Station",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                        )

                        Button(
                            onClick = {
                                if (canSave) {
                                    ForgeHaptics.confirm(view)
                                    val now = System.currentTimeMillis()
                                    val trimmedCaseId = caseId.trim()
                                    val normalizedTags = StationCsvParser.normalizeTags(tagsText)
                                    val entity = (initialEntity ?: StationEntity(
                                        caseId = trimmedCaseId,
                                        title = title.trim(),
                                        stationType = stationType,
                                        level = level,
                                        topicGroup = topicGroup.trim(),
                                        stem = stem.trim(),
                                        candidateInstructions = candidateInstructions.trim(),
                                        timeLimitMin = timeLimitMin,
                                        modelAnswer = modelAnswer.trim(),
                                        source = "Custom",
                                        verified = verified,
                                        twistText = twistText.trim().takeIf { it.isNotBlank() },
                                        guidedHint = guidedHint.trim().takeIf { it.isNotBlank() },
                                        folderId = selectedFolderId,
                                        tags = normalizedTags,
                                        createdAt = now,
                                        updatedAt = now
                                    )).copy(
                                        caseId = trimmedCaseId,
                                        title = title.trim(),
                                        stationType = stationType,
                                        level = level,
                                        topicGroup = topicGroup.trim().ifBlank { stationType },
                                        stem = stem.trim(),
                                        candidateInstructions = candidateInstructions.trim(),
                                        timeLimitMin = timeLimitMin,
                                        modelAnswer = modelAnswer.trim(),
                                        verified = verified,
                                        twistText = twistText.trim().takeIf { it.isNotBlank() },
                                        guidedHint = guidedHint.trim().takeIf { it.isNotBlank() },
                                        folderId = selectedFolderId,
                                        tags = normalizedTags,
                                        updatedAt = now
                                    )
                                    val conceptEntities = validConcepts.mapIndexed { idx, draft ->
                                        StationConceptEntity(
                                            id = draft.existingId,
                                            caseId = trimmedCaseId,
                                            conceptId = draft.conceptId.ifBlank { "c_${idx + 1}" },
                                            seq = idx + 1,
                                            section = if (draft.section in availableSections) draft.section else availableSections.first(),
                                            concept = draft.concept.trim(),
                                            synonyms = draft.synonyms.trim(),
                                            critical = draft.critical,
                                            negationProne = draft.negationProne,
                                            value = draft.value.trim(),
                                            whyItMatters = draft.whyItMatters.trim(),
                                            commonMistake = draft.commonMistake.trim(),
                                            alternatives = draft.alternatives.trim(),
                                            linkedNodeId = draft.linkedNodeId.trim()
                                        )
                                    }
                                    onSave(entity, conceptEntities)
                                }
                            },
                            enabled = canSave,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primarySolid,
                                contentColor = palette.onGradient,
                                disabledContainerColor = palette.surfaceTinted,
                                disabledContentColor = palette.textTertiary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("station_editor_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = palette.outlineSubtle)

                    AnimatedVisibility(
                        visible = !canSave && validationError != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        validationError?.let { reason ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.wrongContainer.copy(alpha = 0.72f))
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = palette.wrong,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = reason,
                                    style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.wrong
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .background(palette.background.copy(alpha = 0.35f))
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ForgeFilledTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = "Station Title",
                            placeholder = "e.g. Paediatric Anaphylaxis",
                            inputTestTag = "station_editor_title_input"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ForgeFilledTextField(
                                value = caseId,
                                onValueChange = { if (!isEditing) caseId = it },
                                label = "Case ID",
                                enabled = !isEditing,
                                showClearButton = !isEditing,
                                modifier = Modifier.weight(1f)
                            )
                            ForgeFilledTextField(
                                value = topicGroup,
                                onValueChange = { topicGroup = it },
                                label = "Topic Group",
                                placeholder = "e.g. Resus",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (availableFolders.isNotEmpty() || selectedFolderId != null) {
                            val hFolders = remember(availableFolders) { availableFolders.map { it.toHierarchyFolder() } }
                            val hById = remember(hFolders) { FolderHierarchyHelper.byId(hFolders) }
                            val folderLabel = remember(selectedFolderId, hById) {
                                FolderHierarchyHelper.pathString(selectedFolderId, hById).ifBlank { "Stations Root" }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showFolderPicker = true }
                                    .testTag("station_editor_folder_picker")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Folder: $folderLabel",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Change",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentText
                                    )
                                }
                            }
                        }

                        ForgeFilledTextField(
                            value = tagsText,
                            onValueChange = { tagsText = it },
                            label = "Tags (optional, comma-separated)",
                            placeholder = "e.g. acute, airway, paediatric",
                            inputTestTag = "station_editor_tags_input"
                        )

                        Text(
                            text = "STATION TYPE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textTertiary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StationType.entries.forEach { t ->
                                ForgeFilterChip(
                                    text = t.label,
                                    selected = stationType.equals(t.id, ignoreCase = true),
                                    onClick = { stationType = t.id }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "CONTENT LEVEL",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textTertiary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (1..4).forEach { lvl ->
                                        ForgeFilterChip(
                                            text = "L$lvl",
                                            selected = level == lvl,
                                            onClick = { level = lvl }
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Verified",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                ForgeSwitch(
                                    checked = verified,
                                    onCheckedChange = { verified = it }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Base Timer:",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary
                            )
                            listOf(3, 5, 7, 10).forEach { mins ->
                                ForgeFilterChip(
                                    text = "${mins}m",
                                    selected = timeLimitMin == mins,
                                    onClick = { timeLimitMin = mins }
                                )
                            }
                        }

                        ForgeFilledTextField(
                            value = stem,
                            onValueChange = { stem = it },
                            label = "Clinical Stem (Door Info)",
                            singleLine = false,
                            minLines = 2,
                            maxLines = 5,
                            inputTestTag = "station_editor_stem_input"
                        )

                        ForgeFilledTextField(
                            value = candidateInstructions,
                            onValueChange = { candidateInstructions = it },
                            label = "Candidate Instructions",
                            singleLine = false,
                            minLines = 2,
                            maxLines = 4
                        )

                        ForgeFilledTextField(
                            value = modelAnswer,
                            onValueChange = { modelAnswer = it },
                            label = "Model Answer (Exam Order)",
                            singleLine = false,
                            minLines = 3,
                            maxLines = 7,
                            inputTestTag = "station_editor_model_input"
                        )

                        ForgeFilledTextField(
                            value = guidedHint,
                            onValueChange = { guidedHint = it },
                            label = "Guided Mode Hint (Optional)",
                            singleLine = false,
                            minLines = 1,
                            maxLines = 3
                        )

                        ForgeFilledTextField(
                            value = twistText,
                            onValueChange = { twistText = it },
                            label = "Pressure Mode Twist (Optional)",
                            placeholder = "Triggered mid-station during Pressure mode",
                            singleLine = false,
                            minLines = 1,
                            maxLines = 3
                        )

                        HorizontalDivider(color = palette.outlineSubtle)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MARKING CONCEPTS (${concepts.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textTertiary
                            )
                        }

                        concepts.forEachIndexed { idx, item ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Concept #${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accentText
                                        )
                                        if (concepts.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    concepts = concepts.filterNot { it.uid == item.uid }
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Remove concept",
                                                    tint = palette.wrong,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        availableSections.forEach { sec ->
                                            ForgeFilterChip(
                                                text = sec,
                                                selected = item.section == sec,
                                                onClick = {
                                                    concepts = concepts.map { c ->
                                                        if (c.uid == item.uid) c.copy(section = sec) else c
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    ForgeFilledTextField(
                                        value = item.concept,
                                        onValueChange = { txt ->
                                            concepts = concepts.map { c ->
                                                if (c.uid == item.uid) c.copy(concept = txt) else c
                                            }
                                        },
                                        label = "Concept Phrase",
                                        placeholder = "e.g. Check capillary glucose",
                                        inputTestTag = "station_editor_concept_input_$idx"
                                    )

                                    ForgeFilledTextField(
                                        value = item.synonyms,
                                        onValueChange = { txt ->
                                            concepts = concepts.map { c ->
                                                if (c.uid == item.uid) c.copy(synonyms = txt) else c
                                            }
                                        },
                                        label = "Synonyms (| separated)",
                                        placeholder = "bm|fingerprick|blood sugar"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ForgeFilledTextField(
                                            value = item.value,
                                            onValueChange = { txt ->
                                                concepts = concepts.map { c ->
                                                    if (c.uid == item.uid) c.copy(value = txt) else c
                                                }
                                            },
                                            label = "Dose / Value",
                                            modifier = Modifier.weight(1f)
                                        )
                                        ForgeFilledTextField(
                                            value = item.linkedNodeId,
                                            onValueChange = { txt ->
                                                concepts = concepts.map { c ->
                                                    if (c.uid == item.uid) c.copy(linkedNodeId = txt) else c
                                                }
                                            },
                                            label = "Linked Keyword",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    ForgeFilledTextField(
                                        value = item.whyItMatters,
                                        onValueChange = { txt ->
                                            concepts = concepts.map { c ->
                                                if (c.uid == item.uid) c.copy(whyItMatters = txt) else c
                                            }
                                        },
                                        label = "Why It Matters (1 line)"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Critical",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (item.critical) palette.wrong else palette.textSecondary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            ForgeSwitch(
                                                checked = item.critical,
                                                onCheckedChange = { chk ->
                                                    concepts = concepts.map { c ->
                                                        if (c.uid == item.uid) c.copy(critical = chk) else c
                                                    }
                                                }
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Negation-prone",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textSecondary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            ForgeSwitch(
                                                checked = item.negationProne,
                                                onCheckedChange = { chk ->
                                                    concepts = concepts.map { c ->
                                                        if (c.uid == item.uid) c.copy(negationProne = chk) else c
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ForgeSecondaryButton(
                            text = "Add Concept",
                            icon = Icons.Default.Add,
                            onClick = {
                                val uid = nextConceptUid++
                                concepts = concepts + ConceptDraftItem(
                                    uid = uid,
                                    existingId = 0L,
                                    conceptId = "c_${concepts.size + 1}_$uid",
                                    section = availableSections.first(),
                                    concept = "",
                                    synonyms = "",
                                    critical = false,
                                    negationProne = false,
                                    value = "",
                                    whyItMatters = "",
                                    commonMistake = "",
                                    alternatives = "",
                                    linkedNodeId = ""
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "station_editor_add_concept_button"
                        )
                    }
                }
            }
        }
    }

    if (showFolderPicker) {
        val hFolders = remember(availableFolders) { availableFolders.map { it.toHierarchyFolder() } }
        HierarchyFolderPickerDialog(
            title = "Assign Station Folder",
            folders = hFolders,
            currentParentId = selectedFolderId,
            allowRootSelection = true,
            rootLabel = "Stations Root",
            onDismiss = { showFolderPicker = false },
            onSelectFolderId = { chosen ->
                selectedFolderId = chosen
                showFolderPicker = false
            }
        )
    }
}
