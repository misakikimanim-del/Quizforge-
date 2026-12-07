package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.DeckEntity
import com.example.domain.backup.BackupBundle
import com.example.domain.backup.BackupPreview
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeTheme
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun BackupTransferSection(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val lastBackupTimestamp by viewModel.lastBackupTimestamp.collectAsState()

    var pendingJsonExport by remember { mutableStateOf<String?>(null) }
    var showPasteCodeDialog by remember { mutableStateOf(false) }
    var pendingPreviewPair by remember { mutableStateOf<Pair<BackupBundle, BackupPreview>?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val content = pendingJsonExport
        pendingJsonExport = null
        if (uri != null && content != null) {
            scope.launch {
                val ok = viewModel.writeTextToUri(uri, content)
                Toast.makeText(
                    context,
                    if (ok) "Backup saved successfully" else "Could not write backup file",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessing = true
                val res = viewModel.previewBackupUri(uri)
                isProcessing = false
                res.onSuccess { pair ->
                    pendingPreviewPair = pair
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "Invalid QuizForge backup file",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    ForgeElevatedCard(
        modifier = modifier.fillMaxWidth(),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Backup,
                        contentDescription = null,
                        tint = palette.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Offline Backup & Transfer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Move your level, XP, streaks, trophies, and Anki card schedules via .json or compact code",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    val lastBackupLabel = remember(lastBackupTimestamp) {
                        if (lastBackupTimestamp <= 0L) {
                            "Never backed up"
                        } else {
                            java.text.SimpleDateFormat("MMM d, yyyy HH:mm", java.util.Locale.US)
                                .format(java.util.Date(lastBackupTimestamp))
                        }
                    }
                    Text(
                        text = "Last backup: $lastBackupLabel",
                        style = ForgeTheme.extendedTypography.caption,
                        fontWeight = FontWeight.SemiBold,
                        color = if (lastBackupTimestamp <= 0L) palette.warning else palette.accentText,
                        modifier = Modifier.testTag("settings_last_backup_text")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ForgeGradientButton(
                    text = "Export .json",
                    enabled = !isProcessing,
                    onClick = {
                        scope.launch {
                            isProcessing = true
                            pendingJsonExport = viewModel.generateFullBackupJson()
                            isProcessing = false
                            exportJsonLauncher.launch("QuizForge_Backup_v1_1.json")
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            tint = palette.onGradient,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "backup_export_json_button"
                )
                ForgeSecondaryButton(
                    text = "Copy Code",
                    enabled = !isProcessing,
                    icon = Icons.Default.ContentCopy,
                    onClick = {
                        scope.launch {
                            isProcessing = true
                            val code = viewModel.generateFullTransferCode()
                            isProcessing = false
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("QuizForge Transfer Code", code))
                            Toast.makeText(context, "Copied QF1 transfer code", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "backup_copy_code_button"
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ForgeSecondaryButton(
                    text = "Import .json",
                    enabled = !isProcessing,
                    icon = Icons.Default.FileUpload,
                    onClick = {
                        importJsonLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "backup_import_json_button"
                )
                ForgeSecondaryButton(
                    text = "Paste Code",
                    enabled = !isProcessing,
                    icon = Icons.Default.ContentPaste,
                    onClick = { showPasteCodeDialog = true },
                    modifier = Modifier.weight(1f),
                    testTag = "backup_paste_code_button"
                )
            }
        }
    }

    if (showPasteCodeDialog) {
        PasteTransferCodeDialog(
            onDismiss = { showPasteCodeDialog = false },
            onPreviewCode = { raw ->
                viewModel.previewBackupInput(raw)
                    .onSuccess { pair ->
                        showPasteCodeDialog = false
                        pendingPreviewPair = pair
                    }
                    .onFailure { err ->
                        Toast.makeText(
                            context,
                            err.message ?: "Invalid transfer code",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
        )
    }

    pendingPreviewPair?.let { (bundle, preview) ->
        BackupImportPreviewDialog(
            preview = preview,
            onDismiss = { pendingPreviewPair = null },
            onImport = { replaceAll ->
                scope.launch {
                    val result = viewModel.commitBackupImport(bundle, replaceAll)
                    pendingPreviewPair = null
                    val levelNote = result.restoredLevel?.let { " • Level $it" }.orEmpty()
                    Toast.makeText(
                        context,
                        "Imported ${result.decksImported} decks, ${result.cardsImported} cards$levelNote",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }
}

@Composable
fun BackupTransferDialog(
    viewModel: MainViewModel,
    decks: List<DeckEntity>,
    focusedDeck: DeckEntity? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = ForgeTheme.palette

    var selectedDeckId by remember(focusedDeck?.id, decks) {
        mutableStateOf(focusedDeck?.id ?: decks.firstOrNull()?.id)
    }
    var pendingDeckJson by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    val selectedDeck = remember(selectedDeckId, decks, focusedDeck) {
        decks.firstOrNull { it.id == selectedDeckId } ?: focusedDeck ?: decks.firstOrNull()
    }

    val exportDeckJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingDeckJson
        pendingDeckJson = null
        if (uri != null && json != null) {
            scope.launch {
                val ok = viewModel.writeTextToUri(uri, json)
                Toast.makeText(
                    context,
                    if (ok) "Exported deck transfer backup" else "Could not write deck transfer file",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    ForgeFloatingDialogFrame(
        title = "Backup & Transfer Progress",
        subtitle = if (focusedDeck != null) {
            "Transfer ${focusedDeck.name} or your entire library"
        } else {
            "Export or restore decks, XP, levels, and Anki schedules"
        },
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.Backup,
        confirmButton = {
            ForgeQuietTextButton(
                text = "Done",
                onClick = onDismiss,
                testTag = "backup_dialog_close_button"
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (decks.isNotEmpty() && selectedDeck != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surfaceTinted,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("single_deck_transfer_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Single Deck Progress Transfer",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        if (focusedDeck == null && decks.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                decks.forEach { deck ->
                                    ForgeFilterChip(
                                        text = deck.name,
                                        selected = selectedDeck.id == deck.id,
                                        onClick = { selectedDeckId = deck.id },
                                        testTag = "backup_deck_chip_${deck.id}"
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Selected deck: ${selectedDeck.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ForgeSecondaryButton(
                                text = "Deck .json",
                                enabled = !isProcessing,
                                icon = Icons.Default.FileDownload,
                                onClick = {
                                    scope.launch {
                                        isProcessing = true
                                        val json = viewModel.exportSingleDeckJson(selectedDeck.id)
                                        isProcessing = false
                                        if (json != null) {
                                            pendingDeckJson = json
                                            val safeName = selectedDeck.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                            exportDeckJsonLauncher.launch("${safeName}_Transfer.json")
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "backup_deck_export_json_button"
                            )
                            ForgeSecondaryButton(
                                text = "Deck Code",
                                enabled = !isProcessing,
                                icon = Icons.Default.ContentCopy,
                                onClick = {
                                    scope.launch {
                                        isProcessing = true
                                        val code = viewModel.exportSingleDeckCode(selectedDeck.id)
                                        isProcessing = false
                                        if (code != null) {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("QuizForge Deck Code", code))
                                            Toast.makeText(context, "Copied deck transfer code", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "backup_deck_copy_code_button"
                            )
                        }
                    }
                }
            }

            BackupTransferSection(viewModel = viewModel)
        }
    }
}

@Composable
fun PasteTransferCodeDialog(
    onDismiss: () -> Unit,
    onPreviewCode: (String) -> Unit
) {
    var codeText by remember { mutableStateOf("") }
    ForgeFloatingDialogFrame(
        title = "Paste Transfer Code",
        subtitle = "Supports QF1:... codes or raw backup JSON",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.ContentPaste,
        confirmButton = {
            ForgeGradientButton(
                text = "Preview Backup",
                enabled = codeText.trim().isNotEmpty(),
                onClick = { onPreviewCode(codeText.trim()) },
                testTag = "preview_transfer_code_button"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(
                text = "Cancel",
                onClick = onDismiss,
                testTag = "cancel_transfer_code_button"
            )
        }
    ) {
        ForgeFilledTextField(
            value = codeText,
            onValueChange = { codeText = it },
            label = "Transfer Code or JSON",
            placeholder = "QF1:...",
            singleLine = false,
            minLines = 3,
            maxLines = 6,
            inputTestTag = "transfer_code_input"
        )
    }
}

@Composable
fun BackupImportPreviewDialog(
    preview: BackupPreview,
    onDismiss: () -> Unit,
    onImport: (replaceAll: Boolean) -> Unit
) {
    val palette = ForgeTheme.palette
    val isFull = preview.scope == BackupBundle.SCOPE_FULL

    ForgeFloatingDialogFrame(
        title = if (isFull) "Full Backup Preview" else "Deck Transfer Preview",
        subtitle = if (isFull) {
            "Choose Merge (Keep Best) or Replace All"
        } else {
            "Deck \"${preview.primaryDeckName ?: "Imported Deck"}\" will merge into your library"
        },
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.Restore,
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isFull) {
                    ForgeSecondaryButton(
                        text = "Replace All",
                        onClick = { onImport(true) },
                        testTag = "backup_import_replace_button"
                    )
                }
                ForgeGradientButton(
                    text = "Merge (Keep Best)",
                    onClick = { onImport(false) },
                    testTag = "backup_import_merge_button"
                )
            }
        },
        dismissButton = {
            ForgeQuietTextButton(
                text = "Cancel",
                onClick = onDismiss,
                testTag = "backup_import_cancel_button"
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceTinted,
                border = BorderStroke(1.dp, palette.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("backup_preview_summary")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewStatRow("Decks", formatNumber(preview.deckCount))
                    PreviewStatRow("Folders", formatNumber(preview.folderCount))
                    PreviewStatRow("Cards", formatNumber(preview.cardCount))
                    if (preview.profileLevel != null && preview.profileXp != null) {
                        HorizontalDivider(color = palette.outlineSubtle)
                        PreviewStatRow(
                            "Progression",
                            "Level ${preview.profileLevel} • ${formatNumber(preview.profileXp)} XP"
                        )
                        PreviewStatRow("Daily Streak", "${preview.dailyStreak ?: 0} days")
                        PreviewStatRow("Trophies Unlocked", formatNumber(preview.unlockedTrophyCount))
                    }
                }
            }

            if (isFull) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = palette.correct,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Merge keeps the higher XP/level/streak, unions trophies, and keeps the most advanced Anki review state.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewStatRow(label: String, value: String) {
    val palette = ForgeTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
    }
}
