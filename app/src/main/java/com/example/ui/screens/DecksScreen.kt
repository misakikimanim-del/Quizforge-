package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LibrarySortMode
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderEntity
import com.example.domain.fsrs.AnkiScheduler
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.toHierarchyFolder
import com.example.ui.components.AddDecksToFolderDialog
import com.example.ui.components.BackupTransferDialog
import com.example.ui.components.CardCsvImportPreviewDialog
import com.example.ui.components.CreateOrEditItemDialog
import com.example.ui.components.CsvImportSummaryDialog
import com.example.ui.components.FolderExamDateDialog
import com.example.ui.components.ForgeCollapsibleHeader
import com.example.ui.components.ForgeDestructiveConfirmDialog
import com.example.ui.components.ForgeEmptyState
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeFilterChip
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.HierarchyFolderDialog
import com.example.ui.components.HierarchyFolderPickerDialog
import com.example.ui.components.InsideFolderHeaderCard
import com.example.ui.components.LibraryDeckCard
import com.example.ui.components.LibraryEmptyFolderState
import com.example.ui.components.LibraryEmptyRootState
import com.example.ui.components.LibraryFolderCard
import com.example.ui.components.LibraryMultiSelectBar
import com.example.ui.components.LibrarySpeedDialFab
import com.example.ui.components.ManageItemTagsDialog
import com.example.ui.components.MergeDeckDialog
import com.example.ui.components.MergeFolderDialog
import com.example.ui.components.PRESET_DECK_COLORS
import com.example.ui.components.PauseItemDialog
import com.example.ui.components.StudyOptionsBottomSheet
import com.example.ui.components.parseHexColor
import com.example.ui.components.rememberHeaderCollapseFraction
import com.example.ui.components.rememberScrollFabExpanded
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.ForgeWidthClass
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch

/**
 * Stage 6A Unified File-Explorer Library Screen.
 * - Replaces the old separate Decks/Folders tabs with one hierarchical Library screen.
 * - Root shows all folders first, followed by unfiled root decks (decks inside any folder are hidden at root).
 * - Tapping a folder opens it in-place with a breadcrumb ("Library > <Folder>") while keeping the bottom nav visible.
 * - Flat search across the entire library shows matching folders + decks (with "in <Folder>" badges).
 */
@Composable
fun DecksScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    scrollToTopTrigger: Int = 0
) {
    val allDecks by viewModel.allDecks.collectAsState()
    val deckCardCounts by viewModel.deckCardCounts.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val crossRefs by viewModel.folderDeckCrossRefs.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val allCardsWithOptions by viewModel.allCardsWithOptions.collectAsState()
    val deckProgressMap by viewModel.deckProgressMap.collectAsState()
    val folderProgressMap by viewModel.folderProgressMap.collectAsState()
    val folderRollupMap by viewModel.folderRollupMap.collectAsState()
    val librarySortMode by viewModel.librarySortMode.collectAsState()
    val defaultRoundSize by viewModel.defaultRoundSize.collectAsState()
    val defaultDueOnly by viewModel.defaultDueOnly.collectAsState()
    val defaultDirectMode by viewModel.defaultDirectMode.collectAsState()
    val selectedFolderState by viewModel.selectedFolder.collectAsState()
    val importResults by viewModel.importResults.collectAsState()
    val pendingCardCsvPreview by viewModel.pendingCardCsvPreview.collectAsState()
    val undoPrompt by viewModel.undoPrompt.collectAsState()

    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val reducedMotion = LocalReducedMotion.current
    val widthClass = ForgeTheme.widthClass
    val bottomClearance = ForgeTheme.bottomBarClearance
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Keep activeFolder live-synced with Room emissions
    val activeFolder: FolderEntity? = remember(selectedFolderState, allFolders) {
        selectedFolderState?.let { sel -> allFolders.find { it.id == sel.id } ?: sel }
    }

    val hFolders = remember(allFolders) { allFolders.map { it.toHierarchyFolder() } }
    val hById = remember(hFolders) { FolderHierarchyHelper.byId(hFolders) }
    val todayEpochDay = remember { System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY }

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.prepareCardCsvImportPreview(uris, destinationFolderId = activeFolder?.id)
        }
    }
    val launchCsvImport = {
        csvPickerLauncher.launch(arrayOf("text/*", "text/comma-separated-values", "application/csv", "*/*"))
    }

    LaunchedEffect(undoPrompt?.id) {
        val evt = undoPrompt ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val res = snackbarHostState.showSnackbar(
            message = evt.message,
            actionLabel = "Undo",
            duration = SnackbarDuration.Long
        )
        if (res == SnackbarResult.ActionPerformed) {
            viewModel.undoLastAction()
        } else {
            viewModel.dismissUndoPrompt()
        }
    }

    // Derived hierarchy maps from crossRefs
    val folderToDeckIds = remember(crossRefs) {
        crossRefs.groupBy({ it.folderId }, { it.deckId })
    }
    val deckToFolderIds = remember(crossRefs) {
        crossRefs.groupBy({ it.deckId }, { it.folderId })
    }
    val deckIdsInAnyFolder = remember(crossRefs) {
        crossRefs.map { it.deckId }.toSet()
    }
    val rootDecks = remember(allDecks, deckIdsInAnyFolder) {
        allDecks.filter { it.id !in deckIdsInAnyFolder }
    }
    val folderDecks = remember(activeFolder, allDecks, folderToDeckIds) {
        if (activeFolder == null) emptyList()
        else {
            val ids = folderToDeckIds[activeFolder.id]?.toSet() ?: emptySet()
            allDecks.filter { it.id in ids }
        }
    }
    val rootFolders = remember(allFolders, hById) {
        allFolders.filter { FolderHierarchyHelper.sanitizedParentId(it.id, it.parentId, hById) == null }
    }
    val insideSubfolders = remember(activeFolder, allFolders, hById) {
        if (activeFolder == null) emptyList()
        else allFolders.filter { FolderHierarchyHelper.sanitizedParentId(it.id, it.parentId, hById) == activeFolder.id }
    }

    // Search, Sort, Filter & Layout state
    var isSearchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var forceGridOnPhone by rememberSaveable { mutableStateOf(false) }
    var filterDueOnly by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = activeFolder != null && !isSearchOpen) {
        viewModel.closeFolderDetail()
    }

    val deckLastReviewedMap = remember(allCardsWithOptions) {
        allCardsWithOptions.groupBy { it.card.deckId }.mapValues { (_, cards) ->
            cards.mapNotNull { it.lastReviewedAt }.maxOrNull() ?: 0L
        }
    }

    fun sortAndFilterFolders(list: List<FolderEntity>): List<FolderEntity> {
        val base = if (filterDueOnly) {
            list.filter { (folderProgressMap[it.id]?.dueCards ?: 0) > 0 }
        } else {
            list
        }
        return when (librarySortMode) {
            LibrarySortMode.MOST_DUE -> base.sortedWith(
                compareByDescending<FolderEntity> { folderProgressMap[it.id]?.dueCards ?: 0 }
                    .thenBy { it.name.lowercase() }
            )
            LibrarySortMode.RECENTLY_STUDIED -> base.sortedWith(
                compareByDescending<FolderEntity> { folder ->
                    folderToDeckIds[folder.id].orEmpty().maxOfOrNull { deckLastReviewedMap[it] ?: 0L } ?: 0L
                }.thenBy { it.name.lowercase() }
            )
            LibrarySortMode.ALPHABETICAL -> base.sortedBy { it.name.lowercase() }
            LibrarySortMode.CARD_COUNT -> base.sortedWith(
                compareByDescending<FolderEntity> { folderProgressMap[it.id]?.totalCards ?: 0 }
                    .thenBy { it.name.lowercase() }
            )
        }
    }

    val displayedRootFolders = remember(
        rootFolders,
        folderProgressMap,
        folderToDeckIds,
        deckLastReviewedMap,
        librarySortMode,
        filterDueOnly
    ) {
        sortAndFilterFolders(rootFolders)
    }

    val displayedInsideSubfolders = remember(
        insideSubfolders,
        folderProgressMap,
        folderToDeckIds,
        deckLastReviewedMap,
        librarySortMode,
        filterDueOnly
    ) {
        sortAndFilterFolders(insideSubfolders)
    }

    fun sortAndFilterDecks(decks: List<DeckEntity>): List<DeckEntity> {
        val base = if (filterDueOnly) {
            decks.filter { (deckProgressMap[it.id]?.dueCards ?: 0) > 0 }
        } else {
            decks
        }
        return when (librarySortMode) {
            LibrarySortMode.MOST_DUE -> base.sortedWith(
                compareByDescending<DeckEntity> { deckProgressMap[it.id]?.dueCards ?: 0 }
                    .thenBy { it.name.lowercase() }
            )
            LibrarySortMode.RECENTLY_STUDIED -> base.sortedWith(
                compareByDescending<DeckEntity> { deckLastReviewedMap[it.id] ?: 0L }
                    .thenBy { it.name.lowercase() }
            )
            LibrarySortMode.ALPHABETICAL -> base.sortedBy { it.name.lowercase() }
            LibrarySortMode.CARD_COUNT -> base.sortedWith(
                compareByDescending<DeckEntity> { deckCardCounts[it.id] ?: 0 }
                    .thenBy { it.name.lowercase() }
            )
        }
    }

    val displayedRootDecks = remember(
        rootDecks,
        deckProgressMap,
        deckLastReviewedMap,
        deckCardCounts,
        librarySortMode,
        filterDueOnly
    ) {
        sortAndFilterDecks(rootDecks)
    }

    val displayedFolderDecks = remember(
        folderDecks,
        deckProgressMap,
        deckLastReviewedMap,
        deckCardCounts,
        librarySortMode,
        filterDueOnly
    ) {
        sortAndFilterDecks(folderDecks)
    }

    val columns = when (widthClass) {
        ForgeWidthClass.COMPACT -> if (forceGridOnPhone) 2 else 1
        ForgeWidthClass.MEDIUM -> 2
        ForgeWidthClass.EXPANDED -> 3
    }

    val gridState = rememberLazyGridState()
    val collapseFraction by rememberHeaderCollapseFraction(gridState)
    val fabVisible by rememberScrollFabExpanded(gridState)

    LaunchedEffect(scrollToTopTrigger, activeFolder?.id) {
        if (scrollToTopTrigger > 0) {
            if (reducedMotion) gridState.scrollToItem(0) else gridState.animateScrollToItem(0)
        }
    }

    // Multi-selection state (cleared when switching between root and folder)
    val selectedDeckIds = remember { mutableStateListOf<Long>() }
    val isSelectionMode = selectedDeckIds.isNotEmpty()
    LaunchedEffect(activeFolder?.id) {
        selectedDeckIds.clear()
    }

    // Dialog & Sheet state
    var speedDialExpanded by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var createFolderParent by remember { mutableStateOf<FolderEntity?>(null) }
    var pendingMoveDeckIdsForNewFolder by remember { mutableStateOf<List<Long>?>(null) }
    var showCreateDeckDialog by remember { mutableStateOf(false) }
    var deckToEdit by remember { mutableStateOf<DeckEntity?>(null) }
    var folderToEdit by remember { mutableStateOf<FolderEntity?>(null) }
    var folderToMove by remember { mutableStateOf<FolderEntity?>(null) }
    var folderToPause by remember { mutableStateOf<FolderEntity?>(null) }
    var deckToPause by remember { mutableStateOf<DeckEntity?>(null) }
    var batchPauseDeckIds by remember { mutableStateOf<List<Long>?>(null) }
    var folderForExamDate by remember { mutableStateOf<FolderEntity?>(null) }
    var deckToDelete by remember { mutableStateOf<DeckEntity?>(null) }
    var folderToDelete by remember { mutableStateOf<FolderEntity?>(null) }
    var deckToMerge by remember { mutableStateOf<DeckEntity?>(null) }
    var folderToMerge by remember { mutableStateOf<FolderEntity?>(null) }
    var deckForTags by remember { mutableStateOf<DeckEntity?>(null) }
    var folderForTags by remember { mutableStateOf<FolderEntity?>(null) }
    var folderForAddingDecks by remember { mutableStateOf<FolderEntity?>(null) }
    var decksToMoveSheet by remember { mutableStateOf<List<Long>?>(null) }
    var customizeFolderTarget by remember { mutableStateOf<FolderEntity?>(null) }
    var showBatchColorDialog by remember { mutableStateOf(false) }
    var showBatchTagDialog by remember { mutableStateOf(false) }
    var showBackupTransferDialog by remember { mutableStateOf(false) }

    val unlinkDecksWithUndo: (FolderEntity, List<DeckEntity>) -> Unit = { folder, decks ->
        if (decks.isNotEmpty()) {
            val msg = if (decks.size == 1) {
                "Removed from ${folder.name}"
            } else {
                "Removed ${decks.size} decks from ${folder.name}"
            }
            coroutineScope.launch {
                decks.forEach { d -> viewModel.repository.removeDeckFromFolder(folder.id, d.id) }
            }
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    decks.forEach { d -> viewModel.repository.addDeckToFolder(folder.id, d.id) }
                }
            }
        }
    }

    ForgeErrorBoundary(
        errorMessage = null,
        onBack = { viewModel.closeAllFoldersToRoot() },
        screenTag = "library",
        modifier = modifier
    ) {
    ForgeScreenBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
        ) {
            // Top Header: Collapsible "Library" at root, or Breadcrumb "Library > <Folder>" inside folder
            if (activeFolder == null) {
                ForgeCollapsibleHeader(
                    title = "Library",
                    collapseFraction = collapseFraction,
                    subtitle = "${allFolders.size} ${if (allFolders.size == 1) "folder" else "folders"} • ${rootDecks.size} unfiled ${if (rootDecks.size == 1) "deck" else "decks"}",
                    trailingContent = {
                        IconButton(
                            onClick = { showBackupTransferDialog = true },
                            modifier = Modifier.testTag("library_backup_transfer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Backup,
                                contentDescription = "Backup and Transfer Progress",
                                tint = palette.textPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                isSearchOpen = !isSearchOpen
                                if (!isSearchOpen) searchQuery = ""
                            },
                            modifier = Modifier.testTag("library_search_toggle")
                        ) {
                            Icon(
                                imageVector = if (isSearchOpen) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Search Library",
                                tint = palette.textPrimary
                            )
                        }
                        if (widthClass == ForgeWidthClass.COMPACT) {
                            IconButton(
                                onClick = { forceGridOnPhone = !forceGridOnPhone },
                                modifier = Modifier.testTag("library_layout_toggle")
                            ) {
                                Icon(
                                    imageVector = if (forceGridOnPhone) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                    contentDescription = "Toggle Grid or List",
                                    tint = palette.textPrimary
                                )
                            }
                        }
                    }
                )
            } else {
                // Multi-level Breadcrumb Header inside Folder
                val breadcrumbFolders = remember(activeFolder.id, hById, allFolders) {
                    FolderHierarchyHelper.pathSegments(activeFolder.id, hById)
                        .mapNotNull { h -> allFolders.find { it.id == h.id } }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.closeFolderDetail() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceTinted)
                            .testTag("folder_breadcrumb_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.closeAllFoldersToRoot() }
                                .padding(horizontal = 6.dp)
                                .testTag("folder_breadcrumb_root"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Library",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary
                            )
                        }
                        breadcrumbFolders.forEachIndexed { idx, segFolder ->
                            val isLast = idx == breadcrumbFolders.lastIndex
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.textTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !isLast) { viewModel.openFolderDetail(segFolder) }
                                    .padding(horizontal = 6.dp)
                                    .then(if (isLast) Modifier.testTag("folder_breadcrumb_current") else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = segFolder.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isLast) FontWeight.ExtraBold else FontWeight.Bold,
                                    color = if (isLast) palette.textPrimary else palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            isSearchOpen = !isSearchOpen
                            if (!isSearchOpen) searchQuery = ""
                        },
                        modifier = Modifier.testTag("library_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (isSearchOpen) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search Library",
                            tint = palette.textPrimary
                        )
                    }
                }
            }

            // Expandable Search Bar
            AnimatedVisibility(
                visible = isSearchOpen,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search all folders and decks...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("library_search_clear")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .testTag("library_search_input")
                )
            }

            // Sort & Due-Only Filter Strip (hidden during flat search and completely empty library)
            val showSortFilterStrip = !isSearchOpen &&
                !(activeFolder == null && allFolders.isEmpty() && rootDecks.isEmpty()) &&
                !(activeFolder != null && folderDecks.isEmpty() && insideSubfolders.isEmpty())
            if (showSortFilterStrip) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .testTag("library_sort_filter_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ForgeFilterChip(
                        text = "Due Only",
                        selected = filterDueOnly,
                        onClick = { filterDueOnly = !filterDueOnly },
                        leadingIcon = Icons.Default.FilterAlt,
                        testTag = "filter_chip_due_only"
                    )
                    LibrarySortMode.entries.forEach { mode ->
                        ForgeFilterChip(
                            text = mode.label,
                            selected = librarySortMode == mode,
                            onClick = { viewModel.setLibrarySortMode(mode) },
                            testTag = "sort_chip_${mode.id}"
                        )
                    }
                }
            }

            // Main Content: Flat Search vs Hierarchical Root/Folder AnimatedContent
            val trimmedQuery = searchQuery.trim()
            if (trimmedQuery.isNotEmpty()) {
                val matchingFolders = remember(allFolders, trimmedQuery) {
                    allFolders.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
                }
                val matchingDecks = remember(allDecks, trimmedQuery) {
                    allDecks.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = bottomClearance + 104.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("library_flat_search_results")
                ) {
                    if (matchingFolders.isEmpty() && matchingDecks.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = "No folders or decks match \"$trimmedQuery\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(vertical = 28.dp)
                            )
                        }
                    } else {
                        items(matchingFolders, key = { "search_folder_${it.id}" }) { folder ->
                            val progress = folderProgressMap[folder.id]
                            val rollup = folderRollupMap[folder.id]
                            val hFolder = hById[folder.id]
                            val effectiveHex = hFolder?.let { FolderHierarchyHelper.resolveEffectiveColorHex(it, hById) } ?: folder.colorHex
                            val isPaused = FolderHierarchyHelper.isFolderEffectivelyPaused(folder.id, hById, todayEpochDay)
                            val examDays = folder.examDateEpochDay?.let { (it - todayEpochDay).toInt() }?.takeIf { it >= 0 }
                            val previewColors = (folderToDeckIds[folder.id] ?: emptyList())
                                .mapNotNull { id -> allDecks.find { it.id == id }?.colorHex }
                            LibraryFolderCard(
                                folder = folder,
                                deckCount = progress?.deckCount ?: 0,
                                totalCards = progress?.totalCards ?: 0,
                                duePercentage = progress?.duePercentage,
                                deckPreviewColors = previewColors,
                                effectiveColorHex = effectiveHex,
                                subfoldersCount = rollup?.directSubfoldersCount ?: 0,
                                isEffectivelyPaused = isPaused,
                                examDaysRemaining = examDays,
                                canCreateSubfolder = FolderHierarchyHelper.canCreateChildIn(folder.id, hById),
                                onOpenFolder = {
                                    searchQuery = ""
                                    isSearchOpen = false
                                    viewModel.openFolderDetail(folder)
                                },
                                onStartFolderQuiz = { viewModel.startFolderSubtreeSession(folder) },
                                onAddDecks = { folderForAddingDecks = folder },
                                onNewSubfolder = {
                                    pendingMoveDeckIdsForNewFolder = null
                                    createFolderParent = folder
                                    showCreateFolderDialog = true
                                },
                                onMoveFolder = { folderToMove = folder },
                                onTogglePause = { folderToPause = folder },
                                onSetExamDate = { folderForExamDate = folder },
                                onEditFolder = { folderToEdit = folder },
                                onManageTags = { folderForTags = folder },
                                onMergeFolder = { folderToMerge = folder },
                                onDeleteFolder = { folderToDelete = folder }
                            )
                        }

                        items(matchingDecks, key = { "search_deck_${it.id}" }) { deck ->
                            val parentNames = (deckToFolderIds[deck.id] ?: emptyList())
                                .mapNotNull { fId -> allFolders.find { it.id == fId }?.name }
                            val isSelected = selectedDeckIds.contains(deck.id)
                            val isPaused = FolderHierarchyHelper.isDeckEffectivelyPaused(
                                deck = deck,
                                linkedFolderIds = deckToFolderIds[deck.id].orEmpty(),
                                foldersById = hById,
                                todayEpochDay = todayEpochDay
                            )
                            LibraryDeckCard(
                                deck = deck,
                                cardCount = deckCardCounts[deck.id] ?: 0,
                                duePercentage = deckProgressMap[deck.id]?.duePercentage,
                                isSelected = isSelected,
                                isSelectionMode = isSelectionMode,
                                isInsideFolder = false,
                                parentFolderNames = parentNames,
                                isEffectivelyPaused = isPaused,
                                onTogglePause = { deckToPause = deck },
                                onOpenDeck = { viewModel.openDeckDetail(deck) },
                                onStartQuiz = { viewModel.startDeckSession(deck) },
                                onToggleSelection = {
                                    if (isSelected) selectedDeckIds.remove(deck.id) else selectedDeckIds.add(deck.id)
                                },
                                onMoveToFolder = { decksToMoveSheet = listOf(deck.id) },
                                onEditDeck = { deckToEdit = deck },
                                onManageTags = { deckForTags = deck },
                                onMergeDeck = { deckToMerge = deck },
                                onDeleteDeck = { deckToDelete = deck }
                            )
                        }
                    }
                }
            } else {
                AnimatedContent(
                    targetState = activeFolder,
                    contentKey = { it?.id ?: -1L },
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(ForgeMotion.reducedMotionTween()) togetherWith
                                fadeOut(ForgeMotion.reducedMotionTween())
                        } else if (targetState != null && initialState == null) {
                            (scaleIn(initialScale = 0.94f, animationSpec = ForgeMotion.snappySpring()) +
                                fadeIn(tween(ForgeMotion.DurationMedium))) togetherWith
                                (scaleOut(targetScale = 1.03f, animationSpec = tween(ForgeMotion.DurationFast)) +
                                    fadeOut(tween(ForgeMotion.DurationFast)))
                        } else {
                            (scaleIn(initialScale = 1.03f, animationSpec = ForgeMotion.snappySpring()) +
                                fadeIn(tween(ForgeMotion.DurationMedium))) togetherWith
                                (scaleOut(targetScale = 0.94f, animationSpec = tween(ForgeMotion.DurationFast)) +
                                    fadeOut(tween(ForgeMotion.DurationFast)))
                        }
                    },
                    label = "LibraryFolderExplorerTransition",
                    modifier = Modifier.fillMaxSize()
                ) { currentFolder ->
                    if (currentFolder == null) {
                        // ROOT LEVEL: Top-level Folders first, then unfiled Root Decks
                        if (rootFolders.isEmpty() && rootDecks.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp, vertical = 16.dp)
                                    .padding(bottom = bottomClearance),
                                contentAlignment = Alignment.Center
                            ) {
                                LibraryEmptyRootState(
                                    onImportCsv = launchCsvImport,
                                    onOpenUploadInstructions = { viewModel.openSettings() }
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                state = gridState,
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 8.dp,
                                    bottom = bottomClearance + 108.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("library_root_grid")
                            ) {
                                if (displayedRootFolders.isEmpty() && displayedRootDecks.isEmpty() && filterDueOnly) {
                                    item(
                                        key = "library_filter_empty",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        ForgeEmptyState(
                                            icon = Icons.Default.FilterAlt,
                                            title = "No Due Items",
                                            description = "Everything in your Library root is caught up for now.",
                                            actionText = "Show All",
                                            onActionClick = { filterDueOnly = false },
                                            illustrationRes = R.drawable.img_caught_up,
                                            modifier = Modifier.testTag("library_filter_empty")
                                        )
                                    }
                                } else {
                                    items(
                                        items = displayedRootFolders,
                                        key = { "folder_${it.id}" }
                                    ) { folder ->
                                        val progress = folderProgressMap[folder.id]
                                        val rollup = folderRollupMap[folder.id]
                                        val hFolder = hById[folder.id]
                                        val effectiveHex = hFolder?.let { FolderHierarchyHelper.resolveEffectiveColorHex(it, hById) } ?: folder.colorHex
                                        val isPaused = FolderHierarchyHelper.isFolderEffectivelyPaused(folder.id, hById, todayEpochDay)
                                        val examDays = folder.examDateEpochDay?.let { (it - todayEpochDay).toInt() }?.takeIf { it >= 0 }
                                        val previewColors = (folderToDeckIds[folder.id] ?: emptyList())
                                            .mapNotNull { id -> allDecks.find { it.id == id }?.colorHex }
                                        LibraryFolderCard(
                                            folder = folder,
                                            deckCount = progress?.deckCount ?: 0,
                                            totalCards = progress?.totalCards ?: 0,
                                            duePercentage = progress?.duePercentage,
                                            deckPreviewColors = previewColors,
                                            effectiveColorHex = effectiveHex,
                                            subfoldersCount = rollup?.directSubfoldersCount ?: 0,
                                            isEffectivelyPaused = isPaused,
                                            examDaysRemaining = examDays,
                                            canCreateSubfolder = FolderHierarchyHelper.canCreateChildIn(folder.id, hById),
                                            onOpenFolder = { viewModel.openFolderDetail(folder) },
                                            onStartFolderQuiz = { viewModel.startFolderSubtreeSession(folder) },
                                            onAddDecks = { folderForAddingDecks = folder },
                                            onNewSubfolder = {
                                                pendingMoveDeckIdsForNewFolder = null
                                                createFolderParent = folder
                                                showCreateFolderDialog = true
                                            },
                                            onMoveFolder = { folderToMove = folder },
                                            onTogglePause = { folderToPause = folder },
                                            onSetExamDate = { folderForExamDate = folder },
                                            onEditFolder = { folderToEdit = folder },
                                            onManageTags = { folderForTags = folder },
                                            onMergeFolder = { folderToMerge = folder },
                                            onDeleteFolder = { folderToDelete = folder },
                                            modifier = Modifier.animateItem()
                                        )
                                    }

                                    items(
                                        items = displayedRootDecks,
                                        key = { "deck_${it.id}" }
                                    ) { deck ->
                                        val isSelected = selectedDeckIds.contains(deck.id)
                                        val isPaused = FolderHierarchyHelper.isDeckEffectivelyPaused(
                                            deck = deck,
                                            linkedFolderIds = deckToFolderIds[deck.id].orEmpty(),
                                            foldersById = hById,
                                            todayEpochDay = todayEpochDay
                                        )
                                        LibraryDeckCard(
                                            deck = deck,
                                            cardCount = deckCardCounts[deck.id] ?: 0,
                                            duePercentage = deckProgressMap[deck.id]?.duePercentage,
                                            isSelected = isSelected,
                                            isSelectionMode = isSelectionMode,
                                            isInsideFolder = false,
                                            isEffectivelyPaused = isPaused,
                                            onTogglePause = { deckToPause = deck },
                                            onOpenDeck = { viewModel.openDeckDetail(deck) },
                                            onStartQuiz = { viewModel.startDeckSession(deck) },
                                            onToggleSelection = {
                                                if (isSelected) selectedDeckIds.remove(deck.id) else selectedDeckIds.add(deck.id)
                                            },
                                            onMoveToFolder = { decksToMoveSheet = listOf(deck.id) },
                                            onEditDeck = { deckToEdit = deck },
                                            onManageTags = { deckForTags = deck },
                                            onMergeDeck = { deckToMerge = deck },
                                            onDeleteDeck = { deckToDelete = deck },
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // INSIDE FOLDER VIEW (direct child subfolders + direct decks)
                        val progress = folderProgressMap[currentFolder.id]
                        val rollup = folderRollupMap[currentFolder.id]
                        val hCurrent = hById[currentFolder.id]
                        val currentEffectiveHex = hCurrent?.let { FolderHierarchyHelper.resolveEffectiveColorHex(it, hById) } ?: currentFolder.colorHex
                        val currentIsPaused = FolderHierarchyHelper.isFolderEffectivelyPaused(currentFolder.id, hById, todayEpochDay)
                        val currentExamDays = currentFolder.examDateEpochDay?.let { (it - todayEpochDay).toInt() }?.takeIf { it >= 0 }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            state = gridState,
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 4.dp,
                                bottom = bottomClearance + 108.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("library_folder_grid")
                        ) {
                            item(
                                key = "inside_folder_header_${currentFolder.id}",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                InsideFolderHeaderCard(
                                    folder = currentFolder,
                                    deckCount = progress?.deckCount ?: folderDecks.size,
                                    totalCards = progress?.totalCards ?: folderDecks.sumOf { deckCardCounts[it.id] ?: 0 },
                                    duePercentage = progress?.duePercentage,
                                    effectiveColorHex = currentEffectiveHex,
                                    subfoldersCount = rollup?.directSubfoldersCount ?: insideSubfolders.size,
                                    isEffectivelyPaused = currentIsPaused,
                                    examDaysRemaining = currentExamDays,
                                    onStartCombinedQuiz = { viewModel.startFolderSubtreeSession(currentFolder) },
                                    onCustomizeQuiz = { customizeFolderTarget = currentFolder },
                                    onAddDecks = { folderForAddingDecks = currentFolder },
                                    onMoveFolder = { folderToMove = currentFolder },
                                    onTogglePause = { folderToPause = currentFolder },
                                    onSetExamDate = { folderForExamDate = currentFolder },
                                    onEditFolder = { folderToEdit = currentFolder },
                                    onMergeFolder = { folderToMerge = currentFolder },
                                    onManageTags = { folderForTags = currentFolder },
                                    onDeleteFolder = { folderToDelete = currentFolder }
                                )
                            }

                            if (insideSubfolders.isEmpty() && folderDecks.isEmpty()) {
                                item(
                                    key = "empty_folder_card",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    LibraryEmptyFolderState(
                                        folderColorHex = currentEffectiveHex,
                                        onAddDecks = { folderForAddingDecks = currentFolder }
                                    )
                                }
                            } else if (displayedInsideSubfolders.isEmpty() && displayedFolderDecks.isEmpty() && filterDueOnly) {
                                item(
                                    key = "empty_folder_due_filter",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    ForgeEmptyState(
                                        icon = Icons.Default.FilterAlt,
                                        title = "No Due Items in Folder",
                                        description = "All items in ${currentFolder.name} are caught up.",
                                        actionText = "Show All",
                                        onActionClick = { filterDueOnly = false },
                                        illustrationRes = R.drawable.img_caught_up
                                    )
                                }
                            } else {
                                items(
                                    items = displayedInsideSubfolders,
                                    key = { "subfolder_${it.id}" }
                                ) { subFolder ->
                                    val subProgress = folderProgressMap[subFolder.id]
                                    val subRollup = folderRollupMap[subFolder.id]
                                    val hSub = hById[subFolder.id]
                                    val subEffectiveHex = hSub?.let { FolderHierarchyHelper.resolveEffectiveColorHex(it, hById) } ?: subFolder.colorHex
                                    val subIsPaused = FolderHierarchyHelper.isFolderEffectivelyPaused(subFolder.id, hById, todayEpochDay)
                                    val subExamDays = subFolder.examDateEpochDay?.let { (it - todayEpochDay).toInt() }?.takeIf { it >= 0 }
                                    val previewColors = (folderToDeckIds[subFolder.id] ?: emptyList())
                                        .mapNotNull { id -> allDecks.find { it.id == id }?.colorHex }
                                    LibraryFolderCard(
                                        folder = subFolder,
                                        deckCount = subProgress?.deckCount ?: 0,
                                        totalCards = subProgress?.totalCards ?: 0,
                                        duePercentage = subProgress?.duePercentage,
                                        deckPreviewColors = previewColors,
                                        effectiveColorHex = subEffectiveHex,
                                        subfoldersCount = subRollup?.directSubfoldersCount ?: 0,
                                        isEffectivelyPaused = subIsPaused,
                                        examDaysRemaining = subExamDays,
                                        canCreateSubfolder = FolderHierarchyHelper.canCreateChildIn(subFolder.id, hById),
                                        onOpenFolder = { viewModel.openFolderDetail(subFolder) },
                                        onStartFolderQuiz = { viewModel.startFolderSubtreeSession(subFolder) },
                                        onAddDecks = { folderForAddingDecks = subFolder },
                                        onNewSubfolder = {
                                            pendingMoveDeckIdsForNewFolder = null
                                            createFolderParent = subFolder
                                            showCreateFolderDialog = true
                                        },
                                        onMoveFolder = { folderToMove = subFolder },
                                        onTogglePause = { folderToPause = subFolder },
                                        onSetExamDate = { folderForExamDate = subFolder },
                                        onEditFolder = { folderToEdit = subFolder },
                                        onManageTags = { folderForTags = subFolder },
                                        onMergeFolder = { folderToMerge = subFolder },
                                        onDeleteFolder = { folderToDelete = subFolder },
                                        modifier = Modifier.animateItem()
                                    )
                                }

                                items(
                                    items = displayedFolderDecks,
                                    key = { "folder_deck_${it.id}" }
                                ) { deck ->
                                    val isSelected = selectedDeckIds.contains(deck.id)
                                    val isPaused = FolderHierarchyHelper.isDeckEffectivelyPaused(
                                        deck = deck,
                                        linkedFolderIds = deckToFolderIds[deck.id].orEmpty(),
                                        foldersById = hById,
                                        todayEpochDay = todayEpochDay
                                    )
                                    LibraryDeckCard(
                                        deck = deck,
                                        cardCount = deckCardCounts[deck.id] ?: 0,
                                        duePercentage = deckProgressMap[deck.id]?.duePercentage,
                                        isSelected = isSelected,
                                        isSelectionMode = isSelectionMode,
                                        isInsideFolder = true,
                                        isEffectivelyPaused = isPaused,
                                        onTogglePause = { deckToPause = deck },
                                        onOpenDeck = { viewModel.openDeckDetail(deck) },
                                        onStartQuiz = { viewModel.startDeckSession(deck) },
                                        onToggleSelection = {
                                            if (isSelected) selectedDeckIds.remove(deck.id) else selectedDeckIds.add(deck.id)
                                        },
                                        onMoveToFolder = { decksToMoveSheet = listOf(deck.id) },
                                        onEditDeck = { deckToEdit = deck },
                                        onManageTags = { deckForTags = deck },
                                        onMergeDeck = { deckToMerge = deck },
                                        onRemoveFromFolder = {
                                            unlinkDecksWithUndo(currentFolder, listOf(deck))
                                        },
                                        onDeleteDeck = { deckToDelete = deck },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dimmed scrim when Speed-Dial is expanded
        AnimatedVisibility(
            visible = speedDialExpanded && !isSelectionMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { speedDialExpanded = false }
            )
        }

        // Snackbar Host (for "Removed from <Folder>" + Undo)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = if (widthClass == ForgeWidthClass.COMPACT) 152.dp else 88.dp
                )
                .testTag("library_snackbar_host")
        )

        // Multi-Select Bar OR Single FAB (never overlapping each other or the bottom nav)
        val bottomOverlayOffset = if (widthClass == ForgeWidthClass.COMPACT) 88.dp else 24.dp
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = bottomOverlayOffset)
            ) {
                LibraryMultiSelectBar(
                    selectedCount = selectedDeckIds.size,
                    isInsideFolder = activeFolder != null,
                    onBatchColor = { showBatchColorDialog = true },
                    onBatchTag = { showBatchTagDialog = true },
                    onBatchMove = { decksToMoveSheet = selectedDeckIds.toList() },
                    onBatchPause = { batchPauseDeckIds = selectedDeckIds.toList() },
                    onBatchRemoveFromFolder = if (activeFolder != null) {
                        {
                            val decksToRemove = allDecks.filter { it.id in selectedDeckIds }
                            selectedDeckIds.clear()
                            unlinkDecksWithUndo(activeFolder, decksToRemove)
                        }
                    } else null,
                    onClearSelection = { selectedDeckIds.clear() }
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = bottomOverlayOffset)
            ) {
                LibrarySpeedDialFab(
                    expanded = speedDialExpanded,
                    onToggleExpanded = { speedDialExpanded = !speedDialExpanded },
                    onImportCsv = launchCsvImport,
                    onNewFolder = {
                        pendingMoveDeckIdsForNewFolder = null
                        createFolderParent = activeFolder
                        showCreateFolderDialog = true
                    },
                    onNewDeck = { showCreateDeckDialog = true },
                    isInsideFolder = activeFolder != null,
                    canCreateSubfolder = FolderHierarchyHelper.canCreateChildIn(activeFolder?.id, hById),
                    onAddExistingDecks = activeFolder?.let { { folderForAddingDecks = it } }
                )
            }
        }
    }

    if (showCreateFolderDialog) {
        val parent = createFolderParent
        val parentEffectiveColor = parent?.let { p ->
            hById[p.id]?.let { FolderHierarchyHelper.resolveEffectiveColorHex(it, hById) } ?: p.colorHex
        }
        HierarchyFolderDialog(
            title = if (parent != null) "New Sub-folder in ${parent.name}" else "New Folder",
            initialName = "",
            initialColorHex = parentEffectiveColor ?: PRESET_DECK_COLORS[1],
            hasParent = parent != null,
            parentColorHex = parentEffectiveColor,
            initialInheritParentColor = parent != null,
            confirmText = "Create Folder",
            onDismiss = {
                showCreateFolderDialog = false
                createFolderParent = null
                pendingMoveDeckIdsForNewFolder = null
            },
            onConfirm = { name, colorHex, inheritParent ->
                val pendingMoveIds = pendingMoveDeckIdsForNewFolder
                val sourceFolder = activeFolder
                coroutineScope.launch {
                    val newFolderId = viewModel.repository.createFolder(
                        name = name,
                        colorHex = colorHex,
                        parentId = parent?.id,
                        inheritParentColor = inheritParent
                    )
                    if (!pendingMoveIds.isNullOrEmpty()) {
                        pendingMoveIds.forEach { dId ->
                            if (sourceFolder != null) {
                                viewModel.repository.removeDeckFromFolder(sourceFolder.id, dId)
                            }
                            viewModel.repository.addDeckToFolder(newFolderId, dId)
                        }
                        selectedDeckIds.clear()
                    }
                    showCreateFolderDialog = false
                    createFolderParent = null
                    pendingMoveDeckIdsForNewFolder = null
                }
            }
        )
    }

    if (showCreateDeckDialog) {
        CreateOrEditItemDialog(
            title = "New Deck",
            isFolder = false,
            initialName = "",
            initialColorHex = PRESET_DECK_COLORS.first(),
            confirmText = "Create Deck",
            onDismiss = { showCreateDeckDialog = false },
            onConfirm = { name, colorHex ->
                coroutineScope.launch {
                    val deckId = viewModel.repository.insertDeck(name = name, colorHex = colorHex)
                    if (activeFolder != null) {
                        viewModel.repository.addDeckToFolder(activeFolder.id, deckId)
                    }
                    showCreateDeckDialog = false
                }
            }
        )
    }

    deckToEdit?.let { deck ->
        CreateOrEditItemDialog(
            title = "Edit Deck",
            isFolder = false,
            initialName = deck.name,
            initialColorHex = deck.colorHex,
            confirmText = "Save",
            subtitlePreview = "${deckCardCounts[deck.id] ?: 0} cards",
            onDismiss = { deckToEdit = null },
            onConfirm = { newName, newColor ->
                coroutineScope.launch {
                    viewModel.repository.updateDeck(deck.copy(name = newName, colorHex = newColor))
                    deckToEdit = null
                }
            }
        )
    }

    folderToEdit?.let { folder ->
        val parent = folder.parentId?.let { pid -> allFolders.find { it.id == pid } }
        val parentColor = parent?.let { p ->
            hById[p.id]?.let { FolderHierarchyHelper.resolveEffectiveColorHex(it, hById) } ?: p.colorHex
        }
        HierarchyFolderDialog(
            title = "Edit Folder",
            initialName = folder.name,
            initialColorHex = folder.colorHex,
            hasParent = parent != null,
            parentColorHex = parentColor,
            initialInheritParentColor = folder.inheritParentColor,
            confirmText = "Save",
            onDismiss = { folderToEdit = null },
            onConfirm = { newName, newColor, inheritParent ->
                coroutineScope.launch {
                    viewModel.repository.updateFolder(
                        folder.copy(
                            name = newName,
                            colorHex = newColor,
                            inheritParentColor = inheritParent
                        )
                    )
                    folderToEdit = null
                }
            }
        )
    }

    folderToMove?.let { folder ->
        HierarchyFolderPickerDialog(
            title = "Move \"${folder.name}\"",
            subtitle = "Choose a new parent folder (up to 4 levels deep) or move to Library root.",
            folders = hFolders,
            currentParentId = folder.parentId,
            movingFolderId = folder.id,
            allowRootSelection = true,
            rootLabel = "Library Root",
            onDismiss = { folderToMove = null },
            onSelectFolderId = { newParentId ->
                folderToMove = null
                viewModel.moveFolderToParent(folder.id, newParentId)
            }
        )
    }

    folderToPause?.let { folder ->
        PauseItemDialog(
            itemName = folder.name,
            itemType = "Folder",
            isCurrentlyPaused = FolderHierarchyHelper.isSelfPausedAt(folder.isPaused, folder.resumeOnEpochDay, todayEpochDay),
            currentResumeEpochDay = folder.resumeOnEpochDay,
            onDismiss = { folderToPause = null },
            onApplyPause = { paused, resumeDay ->
                folderToPause = null
                viewModel.setFolderPaused(folder.id, paused, resumeDay)
            }
        )
    }

    deckToPause?.let { deck ->
        PauseItemDialog(
            itemName = deck.name,
            itemType = "Deck",
            isCurrentlyPaused = FolderHierarchyHelper.isSelfPausedAt(deck.isPaused, deck.resumeOnEpochDay, todayEpochDay),
            currentResumeEpochDay = deck.resumeOnEpochDay,
            onDismiss = { deckToPause = null },
            onApplyPause = { paused, resumeDay ->
                deckToPause = null
                viewModel.setDeckPaused(deck.id, paused, resumeDay)
            }
        )
    }

    batchPauseDeckIds?.let { ids ->
        PauseItemDialog(
            itemName = "${ids.size} Selected Decks",
            itemType = "Decks",
            isCurrentlyPaused = false,
            currentResumeEpochDay = null,
            onDismiss = { batchPauseDeckIds = null },
            onApplyPause = { paused, resumeDay ->
                batchPauseDeckIds = null
                ids.forEach { dId -> viewModel.setDeckPaused(dId, paused, resumeDay) }
                selectedDeckIds.clear()
            }
        )
    }

    folderForExamDate?.let { folder ->
        FolderExamDateDialog(
            folderName = folder.name,
            currentExamEpochDay = folder.examDateEpochDay,
            onDismiss = { folderForExamDate = null },
            onSaveExamEpochDay = { epochDay ->
                folderForExamDate = null
                viewModel.setFolderExamDate(folder.id, epochDay)
            }
        )
    }

    if (showBatchColorDialog && selectedDeckIds.isNotEmpty()) {
        CreateOrEditItemDialog(
            title = "Color ${selectedDeckIds.size} Selected Decks",
            isFolder = false,
            initialName = "${selectedDeckIds.size} Decks Selected",
            initialColorHex = PRESET_DECK_COLORS.first(),
            confirmText = "Apply Colour",
            showNameInput = false,
            onDismiss = { showBatchColorDialog = false },
            onConfirm = { _, colorHex ->
                val ids = selectedDeckIds.toList()
                coroutineScope.launch {
                    ids.forEach { dId ->
                        allDecks.find { it.id == dId }?.let { d ->
                            viewModel.repository.updateDeck(d.copy(colorHex = colorHex))
                        }
                    }
                    selectedDeckIds.clear()
                    showBatchColorDialog = false
                }
            }
        )
    }

    if (showBatchTagDialog && selectedDeckIds.isNotEmpty()) {
        val ids = selectedDeckIds.toList()
        ManageItemTagsDialog(
            itemName = "${ids.size} Selected Decks",
            itemType = "Selection",
            accentColor = palette.primarySolid,
            allTags = allTags,
            loadCurrentTags = {
                val tagLists = ids.map { viewModel.repository.getTagsForDeck(it) }
                if (tagLists.isEmpty()) emptyList()
                else {
                    val commonIds = tagLists.map { list -> list.map { it.id }.toSet() }
                        .reduce { acc, set -> acc.intersect(set) }
                    tagLists.first().filter { it.id in commonIds }
                }
            },
            onAddTag = { tagName ->
                val tag = viewModel.repository.getOrCreateTag(tagName)
                ids.forEach { deckId -> viewModel.repository.addTagToDeck(deckId, tag.id) }
            },
            onRemoveTag = { tagId ->
                ids.forEach { deckId -> viewModel.repository.removeTagFromDeck(deckId, tagId) }
            },
            onDismiss = { showBatchTagDialog = false }
        )
    }

    deckToDelete?.let { deck ->
        ForgeDestructiveConfirmDialog(
            title = "Delete \"${deck.name}\"?",
            message = "Deleting \"${deck.name}\" will permanently remove this deck and all of its questions and study history. This cannot be undone.",
            confirmText = "Delete Deck",
            onDismiss = { deckToDelete = null },
            onConfirm = {
                coroutineScope.launch {
                    viewModel.repository.deleteDeck(deck.id)
                    selectedDeckIds.remove(deck.id)
                    deckToDelete = null
                }
            }
        )
    }

    folderToDelete?.let { folder ->
        ForgeDestructiveConfirmDialog(
            title = "Delete \"${folder.name}\"?",
            message = "Deleting \"${folder.name}\" moves its sub-folders and decks up to its parent folder. You can Undo right afterward.",
            confirmText = "Delete Folder",
            onDismiss = { folderToDelete = null },
            onConfirm = {
                val wasActive = activeFolder?.id == folder.id
                folderToDelete = null
                viewModel.deleteFolderWithUndo(folder.id)
                if (wasActive) viewModel.closeFolderDetail()
            }
        )
    }

    folderForAddingDecks?.let { targetFolder ->
        val existingIds = (folderToDeckIds[targetFolder.id] ?: emptyList()).toSet()
        val availableDecks = allDecks.filter { it.id !in existingIds }
        AddDecksToFolderDialog(
            folderName = targetFolder.name,
            availableDecks = availableDecks,
            deckCardCounts = deckCardCounts,
            onDismiss = { folderForAddingDecks = null },
            onAddSelectedDecks = { chosen ->
                coroutineScope.launch {
                    chosen.forEach { d -> viewModel.repository.addDeckToFolder(targetFolder.id, d.id) }
                    folderForAddingDecks = null
                }
            }
        )
    }

    decksToMoveSheet?.let { moveDeckIds ->
        HierarchyFolderPickerDialog(
            title = if (moveDeckIds.size == 1) "Move Deck to Folder" else "Move ${moveDeckIds.size} Decks to Folder",
            folders = hFolders,
            currentParentId = activeFolder?.id,
            allowRootSelection = true,
            rootLabel = "Library Root (Unfiled)",
            folderTagPrefix = "move_target_folder_",
            onDismiss = { decksToMoveSheet = null },
            onSelectFolderId = { targetFolderId ->
                viewModel.moveDecksToFolderHierarchy(moveDeckIds, targetFolderId)
                selectedDeckIds.clear()
                decksToMoveSheet = null
            }
        )
    }

    deckToMerge?.let { source ->
        MergeDeckDialog(
            sourceDeck = source,
            allDecks = allDecks,
            deckCardCounts = deckCardCounts,
            onDismiss = { deckToMerge = null },
            onConfirmMerge = { target ->
                coroutineScope.launch {
                    viewModel.repository.mergeDecks(source.id, target.id)
                    deckToMerge = null
                }
            }
        )
    }

    folderToMerge?.let { source ->
        MergeFolderDialog(
            sourceFolder = source,
            allFolders = allFolders,
            onDismiss = { folderToMerge = null },
            onConfirmMerge = { target ->
                val wasActive = activeFolder?.id == source.id
                coroutineScope.launch {
                    viewModel.repository.mergeFolders(source.id, target.id)
                    folderToMerge = null
                    if (wasActive) viewModel.openFolderDetail(target)
                }
            }
        )
    }

    deckForTags?.let { deck ->
        ManageItemTagsDialog(
            itemName = deck.name,
            itemType = "Deck",
            accentColor = parseHexColor(deck.colorHex),
            allTags = allTags,
            loadCurrentTags = { viewModel.repository.getTagsForDeck(deck.id) },
            onAddTag = { tagName ->
                val tag = viewModel.repository.getOrCreateTag(tagName)
                viewModel.repository.addTagToDeck(deck.id, tag.id)
            },
            onRemoveTag = { tagId -> viewModel.repository.removeTagFromDeck(deck.id, tagId) },
            onDismiss = { deckForTags = null }
        )
    }

    folderForTags?.let { folder ->
        ManageItemTagsDialog(
            itemName = folder.name,
            itemType = "Folder",
            accentColor = parseHexColor(folder.colorHex),
            allTags = allTags,
            loadCurrentTags = { viewModel.repository.getTagsForFolder(folder.id) },
            onAddTag = { tagName ->
                val tag = viewModel.repository.getOrCreateTag(tagName)
                viewModel.repository.addTagToFolder(folder.id, tag.id)
            },
            onRemoveTag = { tagId -> viewModel.repository.removeTagFromFolder(folder.id, tagId) },
            onDismiss = { folderForTags = null }
        )
    }

    pendingCardCsvPreview?.let { preview ->
        CardCsvImportPreviewDialog(
            preview = preview,
            allFolders = allFolders,
            onChangeDestination = { viewModel.changeCardCsvPreviewDestination(it) },
            onConfirmImport = { viewModel.confirmCardCsvPreviewImport() },
            onDismiss = { viewModel.dismissCardCsvPreview() }
        )
    }

    importResults?.let { results ->
        CsvImportSummaryDialog(
            results = results,
            onDismiss = { viewModel.clearImportSummary() },
            deckColorsByName = allDecks.associate { it.name to it.colorHex }
        )
    }

    customizeFolderTarget?.let { targetFolder ->
        val children = FolderHierarchyHelper.childrenMap(hById)
        val subtreeFolderIds = FolderHierarchyHelper.descendantsAndSelf(targetFolder.id, children)
        val folderDeckIdSet = subtreeFolderIds.flatMap { folderToDeckIds[it].orEmpty() }.toSet()
        val folderCards = allCardsWithOptions.filter { it.card.deckId in folderDeckIdSet }
        val activeDefaultConfig = remember(defaultRoundSize, defaultDueOnly, defaultDirectMode) {
            viewModel.defaultStudyConfig()
        }
        StudyOptionsBottomSheet(
            title = targetFolder.name,
            availableCards = folderCards,
            initialConfig = activeDefaultConfig,
            onDismiss = { customizeFolderTarget = null },
            onStartSession = { chosenConfig, saveDefaults ->
                if (saveDefaults) viewModel.saveStudyConfigAsDefaults(chosenConfig)
                customizeFolderTarget = null
                viewModel.startFolderSubtreeSession(targetFolder, chosenConfig)
            }
        )
    }

    if (showBackupTransferDialog) {
        BackupTransferDialog(
            viewModel = viewModel,
            decks = allDecks,
            onDismiss = { showBackupTransferDialog = false }
        )
    }
    } // end ForgeErrorBoundary
}
