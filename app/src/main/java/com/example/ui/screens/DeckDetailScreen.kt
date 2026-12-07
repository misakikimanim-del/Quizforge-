package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.TagEntity
import com.example.data.local.models.CardWithOptions
import com.example.ui.components.BackupTransferDialog
import com.example.ui.components.CreateOrEditItemDialog
import com.example.ui.components.EditDeckCardDialog
import com.example.ui.components.ForgeBadge
import com.example.ui.components.ForgeCollapsibleExtendedFab
import com.example.ui.components.ForgeDestructiveConfirmDialog
import com.example.ui.components.ForgeEmptyState
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeFilterChip
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.ForgeIconButton
import com.example.ui.components.ForgeRingProgress
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.ManageItemTagsDialog
import com.example.ui.components.MergeDeckDialog
import com.example.ui.components.MoveCardsDialog
import com.example.ui.components.StudyOptionsBottomSheet
import com.example.ui.components.formatNumber
import com.example.ui.components.parseHexColor
import com.example.ui.components.rememberScrollFabExpanded
import com.example.ui.components.rememberUserColorPalette
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.forgeElevation
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun DeckDetailScreen(
    deck: DeckEntity,
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val cards by viewModel.repository.getCardsWithOptionsForDeckFlow(deck.id).collectAsState(initial = emptyList())
    val allDecks by viewModel.allDecks.collectAsState()
    val deckCardCounts by viewModel.deckCardCounts.collectAsState()
    val deckProgressMap by viewModel.deckProgressMap.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val defaultRoundSize by viewModel.defaultRoundSize.collectAsState()
    val defaultDueOnly by viewModel.defaultDueOnly.collectAsState()
    val defaultDirectMode by viewModel.defaultDirectMode.collectAsState()
    val rolloverHour by viewModel.rolloverHour.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val currentDeck = allDecks.find { it.id == deck.id } ?: deck
    val palette = ForgeTheme.palette
    val userPalette = rememberUserColorPalette(currentDeck.colorHex)

    // Assigned deck tags
    var deckTags by remember { mutableStateOf<List<TagEntity>>(emptyList()) }
    LaunchedEffect(currentDeck.id, allTags) {
        deckTags = viewModel.repository.getTagsForDeck(currentDeck.id)
    }

    // Due, Weak, Suspended & Leech cards counts
    val now = System.currentTimeMillis()
    val dueCardsCount = remember(cards, now, rolloverHour) {
        cards.count { it.isDueAt(now, rolloverHour) }
    }
    val weakCardsCount = remember(cards) {
        cards.count { it.totalLapses > 0 || it.card.isLeech }
    }
    val suspendedCardsCount = remember(cards) {
        cards.count { it.card.isSuspended }
    }
    val flaggedCardsCount = remember(cards) {
        cards.count { it.card.isFlagged }
    }
    val dueFraction = if (cards.isNotEmpty()) {
        (dueCardsCount.toFloat() / cards.size).coerceIn(0f, 1f)
    } else 0f

    // In-deck search, filter & preview states
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf("ALL") } // "ALL" | "DUE" | "WEAK" | "FLAGGED" | "SUSPENDED"
    var showAnswerPreview by rememberSaveable { mutableStateOf(false) }

    val filteredCards = remember(cards, searchQuery, activeFilter, now, rolloverHour) {
        val query = searchQuery.trim()
        cards.filter { cardItem ->
            val matchesFilter = when (activeFilter) {
                "DUE" -> cardItem.isDueAt(now, rolloverHour)
                "WEAK" -> cardItem.totalLapses > 0 || cardItem.card.isLeech
                "FLAGGED" -> cardItem.card.isFlagged
                "SUSPENDED" -> cardItem.card.isSuspended
                else -> true
            }
            val matchesQuery = query.isEmpty() ||
                cardItem.card.question.contains(query, ignoreCase = true) ||
                cardItem.options.any { it.text.contains(query, ignoreCase = true) } ||
                (cardItem.card.explanation?.contains(query, ignoreCase = true) == true)
            matchesFilter && matchesQuery
        }
    }

    // Dialog & Menu states
    var showTopMoreMenu by remember { mutableStateOf(false) }
    var showEditDeckDialog by remember { mutableStateOf(false) }
    var showDeleteDeckConfirm by remember { mutableStateOf(false) }
    var showResetProgressConfirm by remember { mutableStateOf(false) }
    var showAddCardDialog by remember { mutableStateOf(false) }
    var cardToEdit by remember { mutableStateOf<CardWithOptions?>(null) }
    var cardToDelete by remember { mutableStateOf<CardWithOptions?>(null) }
    var showDeleteSelectedCardsConfirm by remember { mutableStateOf(false) }
    var showMergeDeckDialog by remember { mutableStateOf(false) }
    var showTagsDialog by remember { mutableStateOf(false) }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showBackupTransferDialog by remember { mutableStateOf(false) }
    var pendingExportCsv by remember { mutableStateOf<String?>(null) }
    var pendingTransferJson by remember { mutableStateOf<String?>(null) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val csv = pendingExportCsv
        pendingExportCsv = null
        if (uri != null && csv != null) {
            coroutineScope.launch {
                val ok = viewModel.writeCsvToUri(uri, csv)
                Toast.makeText(
                    context,
                    if (ok) "Exported ${currentDeck.name} CSV" else "Could not write CSV file",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val exportTransferJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val content = pendingTransferJson
        pendingTransferJson = null
        if (uri != null && content != null) {
            coroutineScope.launch {
                val ok = viewModel.writeTextToUri(uri, content)
                Toast.makeText(
                    context,
                    if (ok) "Exported ${currentDeck.name} transfer backup" else "Could not write transfer file",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Selection Mode State
    val selectedCardIds = remember { mutableStateListOf<Long>() }
    var isSelectModeExplicit by remember { mutableStateOf(false) }
    val isSelectionMode = isSelectModeExplicit || selectedCardIds.isNotEmpty()
    var cardsToMove by remember { mutableStateOf<List<Long>?>(null) }

    val listState = rememberLazyListState()
    val fabExpanded by rememberScrollFabExpanded(listState)

    ForgeErrorBoundary(
        errorMessage = null,
        onBack = onBack,
        screenTag = "deck_detail"
    ) {
    ForgeScreenBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
        ) {
            // Top Bar: Back arrow + Deck Title + Select Mode toggle + ⋯ Menu (Delete is last & red inside menu)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceTinted)
                        .testTag("deck_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = currentDeck.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (cards.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            if (isSelectionMode) {
                                selectedCardIds.clear()
                                isSelectModeExplicit = false
                            } else {
                                isSelectModeExplicit = true
                            }
                        },
                        modifier = Modifier.testTag("deck_detail_select_mode_button")
                    ) {
                        Icon(
                            imageVector = if (isSelectionMode) Icons.Default.Close else Icons.Default.Checklist,
                            contentDescription = if (isSelectionMode) "Exit Select Mode" else "Select Questions",
                            tint = if (isSelectionMode) userPalette.contentColor else palette.textSecondary
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showTopMoreMenu = true },
                        modifier = Modifier.testTag("deck_detail_more_menu")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Deck Options",
                            tint = palette.textPrimary
                        )
                    }

                    DropdownMenu(
                        expanded = showTopMoreMenu,
                        onDismissRequest = { showTopMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Deck / Color") },
                            onClick = { showTopMoreMenu = false; showEditDeckDialog = true },
                            leadingIcon = { Icon(Icons.Default.ColorLens, contentDescription = null, tint = userPalette.contentColor) },
                            modifier = Modifier.testTag("deck_detail_menu_edit")
                        )
                        DropdownMenuItem(
                            text = { Text("Manage Tags") },
                            onClick = { showTopMoreMenu = false; showTagsDialog = true },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null, tint = userPalette.contentColor) },
                            modifier = Modifier.testTag("deck_detail_menu_tags")
                        )
                        DropdownMenuItem(
                            text = { Text("Merge Deck...") },
                            onClick = { showTopMoreMenu = false; showMergeDeckDialog = true },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = null, tint = userPalette.contentColor) },
                            modifier = Modifier.testTag("deck_detail_menu_merge")
                        )
                        DropdownMenuItem(
                            text = { Text("Export as CSV") },
                            onClick = {
                                showTopMoreMenu = false
                                coroutineScope.launch {
                                    pendingExportCsv = viewModel.buildDeckCsvContent(currentDeck.id)
                                    exportCsvLauncher.launch(viewModel.sanitizeCsvFilename(currentDeck.name))
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null, tint = userPalette.contentColor) },
                            modifier = Modifier.testTag("deck_detail_menu_export_csv")
                        )
                        DropdownMenuItem(
                            text = { Text("Export Transfer (.json)") },
                            onClick = {
                                showTopMoreMenu = false
                                coroutineScope.launch {
                                    pendingTransferJson = viewModel.exportSingleDeckJson(currentDeck.id)
                                    if (pendingTransferJson != null) {
                                        val safeName = currentDeck.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                        exportTransferJsonLauncher.launch("${safeName}_Transfer.json")
                                    }
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = userPalette.contentColor) },
                            modifier = Modifier.testTag("deck_detail_menu_export_transfer_json")
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Deck Transfer Code") },
                            onClick = {
                                showTopMoreMenu = false
                                coroutineScope.launch {
                                    val code = viewModel.exportSingleDeckCode(currentDeck.id)
                                    if (code != null) {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("QuizForge Deck Code", code))
                                        Toast.makeText(context, "Copied deck transfer code", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = userPalette.contentColor) },
                            modifier = Modifier.testTag("deck_detail_menu_export_transfer_code")
                        )
                        DropdownMenuItem(
                            text = { Text("Backup & Transfer Hub...") },
                            onClick = {
                                showTopMoreMenu = false
                                showBackupTransferDialog = true
                            },
                            leadingIcon = { Icon(Icons.Default.Backup, contentDescription = null, tint = userPalette.contentColor) },
                            modifier = Modifier.testTag("deck_detail_menu_backup_transfer")
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Hex Color") },
                            onClick = {
                                showTopMoreMenu = false
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Deck Color", currentDeck.colorHex))
                                Toast.makeText(context, "Copied ${currentDeck.colorHex}", Toast.LENGTH_SHORT).show()
                            },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Reset Deck Progress", color = palette.warning, fontWeight = FontWeight.SemiBold) },
                            onClick = { showTopMoreMenu = false; showResetProgressConfirm = true },
                            leadingIcon = { Icon(Icons.Default.RestartAlt, contentDescription = null, tint = palette.warning) },
                            modifier = Modifier.testTag("deck_detail_menu_reset_progress")
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Delete Deck", color = palette.wrong, fontWeight = FontWeight.Bold) },
                            onClick = { showTopMoreMenu = false; showDeleteDeckConfirm = true },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = palette.wrong) },
                            modifier = Modifier.testTag("deck_detail_menu_delete")
                        )
                    }
                }
            }

            // Main Scrollable List: Overview Hero + Smooth 90+ Question List
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 6.dp,
                    bottom = 120.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("deck_detail_lazy_column")
            ) {
                // Overview Hero Card
                item(key = "deck_overview_hero") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deck_detail_hero_card"),
                        shape = RoundedCornerShape(24.dp),
                        color = userPalette.containerColor,
                        border = BorderStroke(1.2.dp, userPalette.borderColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val deckIsCaughtUp = deckProgressMap[currentDeck.id]?.duePercentage == 0
                                // Big Due Ring
                                ForgeRingProgress(
                                    progress = if (deckIsCaughtUp) 1f else dueFraction,
                                    size = 76.dp,
                                    strokeWidth = 7.dp,
                                    sweepColors = if (deckIsCaughtUp) {
                                        listOf(Color(0xFFF6C23E), Color(0xFFD99310))
                                    } else {
                                        listOf(
                                            userPalette.capsuleColor,
                                            userPalette.contentColor
                                        )
                                    },
                                    modifier = Modifier.testTag("deck_detail_due_ring")
                                ) {
                                    if (deckIsCaughtUp) {
                                        com.example.ui.components.ForgeGoldTrophyEmblem(
                                            size = 38.dp,
                                            contentDescription = "Deck caught up gold trophy"
                                        )
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$dueCardsCount",
                                                style = ForgeTheme.extendedTypography.numericMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = userPalette.contentColor
                                            )
                                            Text(
                                                text = "DUE",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = userPalette.contentColor
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(18.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${formatNumber(cards.size)} ${if (cards.size == 1) "Question" else "Questions"}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (cards.isEmpty()) {
                                            "Add questions to begin active recall"
                                        } else {
                                            "$dueCardsCount ready for review • ${cards.size - dueCardsCount} scheduled"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = userPalette.contentColor
                                    )
                                }
                            }

                            if (deckTags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    deckTags.forEach { tag ->
                                        ForgeBadge(
                                            text = "#${tag.name}",
                                            colorHex = currentDeck.colorHex
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ForgeGradientButton(
                                    text = "Start Quiz",
                                    onClick = { viewModel.startDeckSession(currentDeck) },
                                    enabled = cards.isNotEmpty(),
                                    modifier = Modifier.weight(1f),
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = palette.onGradient,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    testTag = "start_quiz_button"
                                )
                                ForgeIconButton(
                                    icon = Icons.Default.Tune,
                                    contentDescription = "Customize Study Options",
                                    onClick = { showCustomizeSheet = true },
                                    enabled = cards.isNotEmpty(),
                                    size = 48.dp,
                                    testTag = "deck_detail_customize_button"
                                )
                            }
                        }
                    }
                }

                // Search, Filter & Answer Preview Bar
                if (cards.isNotEmpty()) {
                    item(key = "questions_browser_controls") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search questions or answers...") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("deck_detail_search_input")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ForgeFilterChip(
                                    text = "All (${cards.size})",
                                    selected = activeFilter == "ALL",
                                    onClick = { activeFilter = "ALL" },
                                    testTag = "deck_detail_filter_all"
                                )
                                ForgeFilterChip(
                                    text = "Due ($dueCardsCount)",
                                    selected = activeFilter == "DUE",
                                    onClick = { activeFilter = "DUE" },
                                    testTag = "deck_detail_filter_due"
                                )
                                ForgeFilterChip(
                                    text = "Needs Work ($weakCardsCount)",
                                    selected = activeFilter == "WEAK",
                                    onClick = { activeFilter = "WEAK" },
                                    testTag = "deck_detail_filter_weak"
                                )
                                ForgeFilterChip(
                                    text = "Flagged ($flaggedCardsCount)",
                                    selected = activeFilter == "FLAGGED",
                                    onClick = { activeFilter = "FLAGGED" },
                                    leadingIcon = Icons.Default.Flag,
                                    testTag = "deck_detail_filter_flagged"
                                )
                                ForgeFilterChip(
                                    text = "Suspended ($suspendedCardsCount)",
                                    selected = activeFilter == "SUSPENDED",
                                    onClick = { activeFilter = "SUSPENDED" },
                                    testTag = "deck_detail_filter_suspended"
                                )
                                ForgeFilterChip(
                                    text = if (showAnswerPreview) "Hide Answers" else "Show Answers",
                                    selected = showAnswerPreview,
                                    onClick = { showAnswerPreview = !showAnswerPreview },
                                    leadingIcon = if (showAnswerPreview) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    testTag = "deck_detail_preview_toggle"
                                )
                            }
                        }
                    }
                }

                // Questions Section Header
                item(key = "questions_section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val headingCount = if (filteredCards.size == cards.size) {
                            "Questions (${formatNumber(cards.size)})"
                        } else {
                            "Showing ${formatNumber(filteredCards.size)} of ${formatNumber(cards.size)}"
                        }
                        Text(
                            text = headingCount,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        if (cards.isNotEmpty() && !isSelectionMode) {
                            Text(
                                text = "Long-press to select",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textTertiary
                            )
                        }
                    }
                }

                if (cards.isEmpty()) {
                    item(key = "empty_questions_state") {
                        ForgeEmptyState(
                            icon = Icons.Default.Add,
                            title = "No Questions Yet",
                            description = "Tap \"Add Question\" below to create your first clinical question for this deck.",
                            actionText = "Add Question",
                            onActionClick = { showAddCardDialog = true },
                            illustrationRes = R.drawable.img_empty_library
                        )
                    }
                } else if (filteredCards.isEmpty()) {
                    item(key = "empty_filtered_questions_state") {
                        ForgeEmptyState(
                            icon = Icons.Default.Search,
                            title = "No Matching Questions",
                            description = "No questions match your current filter or search.",
                            actionText = "Reset Filter",
                            onActionClick = {
                                searchQuery = ""
                                activeFilter = "ALL"
                            }
                        )
                    }
                } else {
                    itemsIndexed(
                        items = filteredCards,
                        key = { _, item -> item.card.id }
                    ) { index, cardItem ->
                        val isCardSelected = selectedCardIds.contains(cardItem.card.id)
                        val isDue = cardItem.isDueAt(now, rolloverHour)
                        val correctCount = cardItem.options.count { it.isCorrect }
                        val lapses = cardItem.totalLapses
                        var showCardMenu by remember { mutableStateOf(false) }

                        // Lightweight Surface without heavy shadows so 90+ items scroll at 60fps
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = {
                                        if (isSelectionMode) {
                                            if (isCardSelected) selectedCardIds.remove(cardItem.card.id)
                                            else selectedCardIds.add(cardItem.card.id)
                                        } else {
                                            cardToEdit = cardItem
                                        }
                                    },
                                    onLongClick = {
                                        isSelectModeExplicit = true
                                        if (isCardSelected) selectedCardIds.remove(cardItem.card.id)
                                        else selectedCardIds.add(cardItem.card.id)
                                    }
                                )
                                .testTag("question_card_${cardItem.card.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCardSelected) userPalette.containerColor else palette.surface,
                            border = BorderStroke(
                                width = if (isCardSelected) 1.6.dp else 1.dp,
                                color = if (isCardSelected) userPalette.borderColor else palette.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                AnimatedVisibility(
                                    visible = isSelectionMode,
                                    enter = expandHorizontally() + fadeIn(),
                                    exit = shrinkHorizontally() + fadeOut()
                                ) {
                                    Checkbox(
                                        checked = isCardSelected,
                                        onCheckedChange = null,
                                        colors = CheckboxDefaults.colors(checkedColor = userPalette.capsuleColor),
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = userPalette.containerColor,
                                            border = BorderStroke(0.75.dp, userPalette.borderColor)
                                        ) {
                                            Text(
                                                text = "#${index + 1}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = userPalette.contentColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = palette.surfaceTinted
                                        ) {
                                            Text(
                                                text = if (cardItem.card.type == "multi") "MULTI-CHOICE" else "SINGLE-CHOICE",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        if (isDue) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = userPalette.containerColor,
                                                border = BorderStroke(0.75.dp, userPalette.borderColor)
                                            ) {
                                                Text(
                                                    text = "Due",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = userPalette.contentColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        if (lapses > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.wrongContainer
                                            ) {
                                                Text(
                                                    text = "$lapses ${if (lapses == 1) "lapse" else "lapses"}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = palette.wrong,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        if (cardItem.card.isLeech) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.warningContainer,
                                                modifier = Modifier.testTag("card_leech_badge_${cardItem.card.id}")
                                            ) {
                                                Text(
                                                    text = "Leech",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = palette.warning,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        if (cardItem.card.isFlagged) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.xpGoldContainer,
                                                border = BorderStroke(0.75.dp, palette.xpGold.copy(alpha = 0.45f)),
                                                modifier = Modifier.testTag("card_flagged_badge_${cardItem.card.id}")
                                            ) {
                                                Text(
                                                    text = "Flagged",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = palette.xpGold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        if (cardItem.card.isSuspended) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.surfaceTinted,
                                                modifier = Modifier.testTag("card_suspended_badge_${cardItem.card.id}")
                                            ) {
                                                Text(
                                                    text = "Suspended",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = palette.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = cardItem.card.question,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        maxLines = if (showAnswerPreview) 6 else 3,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = "${cardItem.options.size} options • $correctCount correct",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )

                                    if (showAnswerPreview) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.correctContainer,
                                            border = BorderStroke(0.75.dp, palette.correct.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("question_preview_${cardItem.card.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                cardItem.options.filter { it.isCorrect }.forEach { opt ->
                                                    Text(
                                                        text = "• ${opt.text}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.correct
                                                    )
                                                }
                                                val exp = cardItem.card.explanation?.trim()
                                                if (!exp.isNullOrEmpty()) {
                                                    Text(
                                                        text = exp,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Box {
                                    IconButton(
                                        onClick = { showCardMenu = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("card_menu_${cardItem.card.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Question options",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showCardMenu,
                                        onDismissRequest = { showCardMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Edit Question") },
                                            onClick = { showCardMenu = false; cardToEdit = cardItem },
                                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = userPalette.contentColor) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isCardSelected) "Deselect" else "Select") },
                                            onClick = {
                                                showCardMenu = false
                                                isSelectModeExplicit = true
                                                if (isCardSelected) selectedCardIds.remove(cardItem.card.id)
                                                else selectedCardIds.add(cardItem.card.id)
                                            },
                                            leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Move to Another Deck...") },
                                            onClick = {
                                                showCardMenu = false
                                                cardsToMove = listOf(cardItem.card.id)
                                            },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, tint = userPalette.contentColor) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (cardItem.card.isFlagged) "Unflag Card" else "Flag Card") },
                                            onClick = {
                                                showCardMenu = false
                                                viewModel.setCardFlagged(cardItem.card.id, !cardItem.card.isFlagged)
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    if (cardItem.card.isFlagged) Icons.Outlined.Flag else Icons.Default.Flag,
                                                    contentDescription = null,
                                                    tint = palette.xpGold
                                                )
                                            },
                                            modifier = Modifier.testTag("card_menu_flag_${cardItem.card.id}")
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (cardItem.card.isSuspended) "Unsuspend Card" else "Suspend Card") },
                                            onClick = {
                                                showCardMenu = false
                                                viewModel.setCardSuspended(cardItem.card.id, !cardItem.card.isSuspended)
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    if (cardItem.card.isSuspended) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                    contentDescription = null,
                                                    tint = palette.warning
                                                )
                                            },
                                            modifier = Modifier.testTag("card_menu_suspend_${cardItem.card.id}")
                                        )
                                        if (cardItem.card.isLeech) {
                                            DropdownMenuItem(
                                                text = { Text("Clear Leech Flag") },
                                                onClick = {
                                                    showCardMenu = false
                                                    viewModel.clearCardLeech(cardItem.card.id)
                                                },
                                                leadingIcon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = palette.correct) },
                                                modifier = Modifier.testTag("card_menu_clear_leech_${cardItem.card.id}")
                                            )
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text("Delete Question", color = palette.wrong, fontWeight = FontWeight.Bold) },
                                            onClick = { showCardMenu = false; cardToDelete = cardItem },
                                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = palette.wrong) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Slide-in Bottom Selection Bar vs Scroll-Aware Add-Question FAB
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            val allSelected = cards.isNotEmpty() && selectedCardIds.size == cards.size
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .forgeElevation(ForgeElevationLevel.LEVEL_3, RoundedCornerShape(20.dp), palette)
                    .testTag("deck_detail_selection_bar"),
                shape = RoundedCornerShape(20.dp),
                color = palette.surfaceRaised,
                border = BorderStroke(1.dp, palette.hairlineBorderBrush)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${selectedCardIds.size} selected",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = userPalette.contentColor
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surfaceTinted,
                            border = BorderStroke(1.dp, palette.outline),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (allSelected) selectedCardIds.clear()
                                    else {
                                        selectedCardIds.clear()
                                        selectedCardIds.addAll(cards.map { it.card.id })
                                    }
                                }
                                .testTag("deck_detail_select_all_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (allSelected) "Deselect All" else "Select All",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = userPalette.containerColor,
                            border = BorderStroke(1.dp, userPalette.borderColor),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = selectedCardIds.isNotEmpty()) {
                                    cardsToMove = selectedCardIds.toList()
                                }
                                .testTag("deck_detail_move_selected_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, tint = userPalette.contentColor, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Move", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = userPalette.contentColor)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.wrongContainer,
                            border = BorderStroke(1.dp, palette.wrong.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = selectedCardIds.isNotEmpty()) {
                                    showDeleteSelectedCardsConfirm = true
                                }
                                .testTag("deck_detail_delete_selected_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = palette.wrong, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Delete", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.wrong)
                            }
                        }
                    }
                }
            }
        }

        if (!isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 20.dp)
            ) {
                ForgeCollapsibleExtendedFab(
                    text = "Add Question",
                    icon = Icons.Default.Add,
                    expanded = fabExpanded,
                    onClick = { showAddCardDialog = true },
                    testTag = "deck_detail_add_question_fab"
                )
            }
        }
    }

    // -----------------------------------------------------------------
    // Deck Detail Dialogs
    // -----------------------------------------------------------------
    if (showEditDeckDialog) {
        CreateOrEditItemDialog(
            title = "Edit Deck",
            isFolder = false,
            initialName = currentDeck.name,
            initialColorHex = currentDeck.colorHex,
            confirmText = "Save",
            subtitlePreview = "${cards.size} questions",
            onDismiss = { showEditDeckDialog = false },
            onConfirm = { newName, newColor ->
                coroutineScope.launch {
                    viewModel.repository.updateDeck(currentDeck.copy(name = newName, colorHex = newColor))
                    showEditDeckDialog = false
                }
            }
        )
    }

    if (showDeleteDeckConfirm) {
        ForgeDestructiveConfirmDialog(
            title = "Delete \"${currentDeck.name}\"?",
            message = "Deleting \"${currentDeck.name}\" will permanently remove this deck and all ${cards.size} of its questions and study history. This cannot be undone.",
            confirmText = "Delete Deck",
            onDismiss = { showDeleteDeckConfirm = false },
            onConfirm = {
                coroutineScope.launch {
                    viewModel.repository.deleteDeck(currentDeck.id)
                    showDeleteDeckConfirm = false
                    onBack()
                }
            }
        )
    }

    if (showResetProgressConfirm) {
        ForgeDestructiveConfirmDialog(
            title = "Reset Deck Progress?",
            message = "Reset all Anki intervals, lapses, and leech flags for \"${currentDeck.name}\" back to New? Your questions will be kept.",
            confirmText = "Reset Progress",
            onDismiss = { showResetProgressConfirm = false },
            onConfirm = {
                viewModel.resetDeckProgress(currentDeck.id)
                showResetProgressConfirm = false
                Toast.makeText(context, "Deck progress reset to New", Toast.LENGTH_SHORT).show()
            }
        )
    }

    cardToDelete?.let { targetCard ->
        ForgeDestructiveConfirmDialog(
            title = "Delete Question?",
            message = "Permanently delete \"${targetCard.card.question.take(80)}\" from \"${currentDeck.name}\"?",
            confirmText = "Delete Question",
            onDismiss = { cardToDelete = null },
            onConfirm = {
                coroutineScope.launch {
                    viewModel.repository.deleteCard(targetCard.card.id)
                    selectedCardIds.remove(targetCard.card.id)
                    cardToDelete = null
                }
            }
        )
    }

    if (showDeleteSelectedCardsConfirm && selectedCardIds.isNotEmpty()) {
        val idsToDelete = selectedCardIds.toList()
        ForgeDestructiveConfirmDialog(
            title = "Delete ${idsToDelete.size} Questions?",
            message = "Permanently delete ${idsToDelete.size} selected ${if (idsToDelete.size == 1) "question" else "questions"} from \"${currentDeck.name}\"? This cannot be undone.",
            confirmText = "Delete (${idsToDelete.size})",
            onDismiss = { showDeleteSelectedCardsConfirm = false },
            onConfirm = {
                coroutineScope.launch {
                    idsToDelete.forEach { id -> viewModel.repository.deleteCard(id) }
                    selectedCardIds.clear()
                    isSelectModeExplicit = false
                    showDeleteSelectedCardsConfirm = false
                }
            }
        )
    }

    if (showAddCardDialog) {
        EditDeckCardDialog(
            title = "New question",
            initialQuestion = "",
            initialType = "single",
            initialExplanation = "",
            initialOptions = listOf("" to true, "" to false, "" to false, "" to false),
            onDismiss = { showAddCardDialog = false },
            onSave = { qText, qType, expText, opts ->
                coroutineScope.launch {
                    viewModel.repository.saveCardWithOptions(
                        cardId = 0L,
                        deckId = currentDeck.id,
                        question = qText,
                        type = qType,
                        options = opts,
                        explanation = expText
                    )
                    showAddCardDialog = false
                }
            }
        )
    }

    cardToEdit?.let { cardItem ->
        EditDeckCardDialog(
            title = "Edit question",
            initialQuestion = cardItem.card.question,
            initialType = cardItem.card.type,
            initialExplanation = cardItem.card.explanation ?: "",
            initialOptions = cardItem.options.map { it.text to it.isCorrect },
            onDismiss = { cardToEdit = null },
            onSave = { qText, qType, expText, opts ->
                coroutineScope.launch {
                    viewModel.repository.saveCardWithOptions(
                        cardId = cardItem.card.id,
                        deckId = cardItem.card.deckId,
                        question = qText,
                        type = qType,
                        options = opts,
                        explanation = expText
                    )
                    cardToEdit = null
                }
            }
        )
    }

    if (showMergeDeckDialog) {
        MergeDeckDialog(
            sourceDeck = currentDeck,
            allDecks = allDecks,
            deckCardCounts = deckCardCounts,
            onDismiss = { showMergeDeckDialog = false },
            onConfirmMerge = { targetDeck ->
                coroutineScope.launch {
                    viewModel.repository.mergeDecks(currentDeck.id, targetDeck.id)
                    showMergeDeckDialog = false
                    onBack()
                }
            }
        )
    }

    cardsToMove?.let { moveList ->
        MoveCardsDialog(
            cardCount = moveList.size,
            currentDeck = currentDeck,
            allDecks = allDecks,
            deckCardCounts = deckCardCounts,
            onDismiss = { cardsToMove = null },
            onMoveToExistingDeck = { targetDeck ->
                coroutineScope.launch {
                    viewModel.repository.moveCardsToDeck(moveList, targetDeck.id)
                    selectedCardIds.removeAll(moveList.toSet())
                    if (selectedCardIds.isEmpty()) isSelectModeExplicit = false
                    cardsToMove = null
                }
            },
            onMoveToNewDeck = { newName, newColorHex ->
                coroutineScope.launch {
                    val newDeckId = viewModel.repository.insertDeck(name = newName, colorHex = newColorHex)
                    viewModel.repository.moveCardsToDeck(moveList, newDeckId)
                    selectedCardIds.removeAll(moveList.toSet())
                    if (selectedCardIds.isEmpty()) isSelectModeExplicit = false
                    cardsToMove = null
                }
            }
        )
    }

    if (showTagsDialog) {
        ManageItemTagsDialog(
            itemName = currentDeck.name,
            itemType = "Deck",
            accentColor = parseHexColor(currentDeck.colorHex),
            allTags = allTags,
            loadCurrentTags = { viewModel.repository.getTagsForDeck(currentDeck.id) },
            onAddTag = { tagName ->
                val tag = viewModel.repository.getOrCreateTag(tagName)
                viewModel.repository.addTagToDeck(currentDeck.id, tag.id)
                deckTags = viewModel.repository.getTagsForDeck(currentDeck.id)
            },
            onRemoveTag = { tagId ->
                viewModel.repository.removeTagFromDeck(currentDeck.id, tagId)
                deckTags = viewModel.repository.getTagsForDeck(currentDeck.id)
            },
            onDismiss = { showTagsDialog = false }
        )
    }

    if (showCustomizeSheet) {
        val activeDefaultConfig = remember(defaultRoundSize, defaultDueOnly, defaultDirectMode) {
            viewModel.defaultStudyConfig()
        }
        StudyOptionsBottomSheet(
            title = currentDeck.name,
            availableCards = cards,
            initialConfig = activeDefaultConfig,
            onDismiss = { showCustomizeSheet = false },
            onStartSession = { chosenConfig, saveDefaults ->
                if (saveDefaults) viewModel.saveStudyConfigAsDefaults(chosenConfig)
                showCustomizeSheet = false
                viewModel.startDeckSession(currentDeck, chosenConfig)
            }
        )
    }

    if (showBackupTransferDialog) {
        BackupTransferDialog(
            viewModel = viewModel,
            decks = allDecks,
            focusedDeck = currentDeck,
            onDismiss = { showBackupTransferDialog = false }
        )
    }
    }
}
