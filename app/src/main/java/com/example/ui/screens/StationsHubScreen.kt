package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.SavedFilterGroupEntity
import com.example.data.local.entities.StationAttemptEntity
import com.example.data.local.entities.StationDraftEntity
import com.example.data.local.entities.StationFolderEntity
import com.example.data.local.models.StationWithConcepts
import com.example.domain.fsrs.AnkiScheduler
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.StationFolderRollupStats
import com.example.domain.hierarchy.toHierarchyFolder
import com.example.domain.station.StationAnalyticsSummary
import com.example.domain.station.StationBand
import com.example.domain.station.StationCsvParser
import com.example.domain.station.StationScorer
import com.example.domain.station.StationStatsCalculator
import com.example.domain.station.StationType
import com.example.ui.components.ForgeDestructiveConfirmDialog
import com.example.ui.components.ForgeDialogShell
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeEmptyState
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeFilledTextField
import com.example.ui.components.ForgeFilterChip
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.ForgeIconButton
import com.example.ui.components.ForgeProgressBar
import com.example.ui.components.ForgeQuietTextButton
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.ForgeSecondaryButton
import com.example.ui.components.ForgeSegmentedControl
import com.example.ui.components.HierarchyFolderDialog
import com.example.ui.components.HierarchyFolderPickerDialog
import com.example.ui.components.PRESET_DECK_COLORS
import com.example.ui.components.PauseItemDialog
import com.example.ui.components.StationCsvImportPreviewDialog
import com.example.ui.components.StationCsvImportReportDialog
import com.example.ui.components.StationEditorModal
import com.example.ui.components.parseHexColor
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeTheme
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class StationHubTab(val label: String) {
    STATIONS("Stations"),
    STATS("Stats")
}

@Composable
fun StationsHubScreen(
    viewModel: MainViewModel,
    scrollToTopTrigger: Int = 0,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {}
) {
    val palette = ForgeTheme.palette
    val bottomClearance = ForgeTheme.bottomBarClearance
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val stations by viewModel.allStationsWithConcepts.collectAsState()
    val allStationFolders by viewModel.allStationFolders.collectAsState()
    val stationFolderRollupMap by viewModel.stationFolderRollupMap.collectAsState()
    val stationSavedFilters by viewModel.stationSavedFilters.collectAsState()
    val attempts by viewModel.allStationAttempts.collectAsState()
    val drafts by viewModel.allStationDrafts.collectAsState()
    val dueStationsCount by viewModel.dueStationsCount.collectAsState()
    val analytics by viewModel.stationAnalytics.collectAsState()
    val difficultyOverride by viewModel.stationDifficultyOverride.collectAsState()
    val csvImportReport by viewModel.stationCsvImportReport.collectAsState()
    val pendingStationCsvPreview by viewModel.pendingStationCsvPreview.collectAsState()
    val undoPrompt by viewModel.undoPrompt.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    var selectedHubTab by remember { mutableIntStateOf(0) }
    var currentStationFolderId by rememberSaveable { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var filterDueOnly by remember { mutableStateOf(false) }
    var filterVerifiedOnly by remember { mutableStateOf(false) }
    var filterType by remember { mutableStateOf<String?>(null) }
    var filterLevel by remember { mutableStateOf<Int?>(null) }
    var filterTag by remember { mutableStateOf<String?>(null) }

    var showEditor by remember { mutableStateOf(false) }
    var editingStation by remember { mutableStateOf<StationWithConcepts?>(null) }
    var stationToDelete by remember { mutableStateOf<StationWithConcepts?>(null) }
    var stationToMove by remember { mutableStateOf<StationWithConcepts?>(null) }
    var stationToPause by remember { mutableStateOf<StationWithConcepts?>(null) }
    var lockedPromptStation by remember { mutableStateOf<StationWithConcepts?>(null) }
    var showExportMenu by remember { mutableStateOf(false) }
    var showSaveFilterDialog by remember { mutableStateOf(false) }

    var showFolderDialog by remember { mutableStateOf(false) }
    var createFolderParent by remember { mutableStateOf<StationFolderEntity?>(null) }
    var editingFolder by remember { mutableStateOf<StationFolderEntity?>(null) }
    var folderToMove by remember { mutableStateOf<StationFolderEntity?>(null) }
    var folderToPause by remember { mutableStateOf<StationFolderEntity?>(null) }
    var folderToDelete by remember { mutableStateOf<StationFolderEntity?>(null) }

    val hFolders = remember(allStationFolders) { allStationFolders.map { it.toHierarchyFolder() } }
    val hById = remember(hFolders) { FolderHierarchyHelper.byId(hFolders) }
    val todayEpochDay = remember { System.currentTimeMillis() / AnkiScheduler.MILLIS_PER_DAY }

    val activeFolder: StationFolderEntity? = remember(currentStationFolderId, allStationFolders) {
        currentStationFolderId?.let { id -> allStationFolders.find { it.id == id } }
    }
    LaunchedEffect(currentStationFolderId, allStationFolders) {
        if (currentStationFolderId != null && allStationFolders.none { it.id == currentStationFolderId }) {
            currentStationFolderId = null
        }
    }

    BackHandler(enabled = currentStationFolderId != null) {
        val current = activeFolder
        currentStationFolderId = if (current != null) {
            FolderHierarchyHelper.sanitizedParentId(current.id, current.parentId, hById)
        } else {
            null
        }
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

    val stationsListState = rememberLazyListState()
    val analyticsListState = rememberLazyListState()
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            if (selectedHubTab == 0) {
                stationsListState.animateScrollToItem(0)
            } else {
                analyticsListState.animateScrollToItem(0)
            }
        }
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.prepareStationCsvImportPreview(uris, destinationFolderId = currentStationFolderId)
        }
    }

    val exportStationsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val csv = viewModel.buildStationsCsvContent()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Exported stations.csv", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val exportConceptsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val csv = viewModel.buildStationConceptsCsvContent()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Exported station_concepts.csv", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val allUniqueTags = remember(stations) {
        stations.flatMap { StationCsvParser.parseTagList(it.station.tags) }
            .distinct()
            .sortedBy { it.lowercase() }
    }

    val hasActiveFilter = searchQuery.isNotBlank() ||
        filterDueOnly ||
        filterVerifiedOnly ||
        filterType != null ||
        filterLevel != null ||
        filterTag != null

    val directChildFolders = remember(allStationFolders, activeFolder, hById, hasActiveFilter) {
        if (hasActiveFilter) emptyList()
        else {
            val parentId = activeFolder?.id
            allStationFolders.filter {
                FolderHierarchyHelper.sanitizedParentId(it.id, it.parentId, hById) == parentId
            }.sortedBy { it.name.lowercase() }
        }
    }

    val filteredStations = remember(
        stations,
        activeFolder,
        hById,
        hasActiveFilter,
        searchQuery,
        filterDueOnly,
        filterVerifiedOnly,
        filterType,
        filterLevel,
        filterTag
    ) {
        val now = System.currentTimeMillis()
        val children = FolderHierarchyHelper.childrenMap(hById)
        val allowedSubtreeFolderIds = activeFolder?.let {
            FolderHierarchyHelper.descendantsAndSelf(it.id, children)
        }
        stations.filter { swc ->
            val st = swc.station
            val matchesScope = if (!hasActiveFilter) {
                if (activeFolder == null) {
                    st.folderId == null || !hById.containsKey(st.folderId)
                } else {
                    st.folderId == activeFolder.id
                }
            } else {
                allowedSubtreeFolderIds == null || (st.folderId != null && st.folderId in allowedSubtreeFolderIds)
            }
            val matchesQuery = searchQuery.isBlank() ||
                st.title.contains(searchQuery, ignoreCase = true) ||
                st.topicGroup.contains(searchQuery, ignoreCase = true) ||
                st.stem.contains(searchQuery, ignoreCase = true) ||
                st.tags.contains(searchQuery, ignoreCase = true)
            val matchesDue = !filterDueOnly || (
                !FolderHierarchyHelper.isStationEffectivelyPaused(st, hById, todayEpochDay) &&
                    swc.isDueAt(now)
                )
            val matchesVerified = !filterVerifiedOnly || st.verified
            val matchesType = filterType == null || st.stationType.equals(filterType, ignoreCase = true)
            val matchesLevel = filterLevel == null || st.level == filterLevel
            val matchesTag = filterTag == null || StationCsvParser.parseTagList(st.tags).any {
                it.equals(filterTag, ignoreCase = true)
            }
            matchesScope && matchesQuery && matchesDue && matchesVerified && matchesType && matchesLevel && matchesTag
        }
    }

    val attemptsByCase = remember(attempts) {
        attempts.groupBy { it.caseId }
    }
    val draftsByCase = remember(drafts) {
        drafts.associateBy { it.caseId }
    }

    ForgeErrorBoundary(
        errorMessage = null,
        onBack = onBack,
        screenTag = "stations_hub"
    ) {
    ForgeScreenBackground {
        Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
        ) {
            // Top Bar
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                        .padding(horizontal = ForgeTheme.spacing.md, vertical = ForgeTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBackButton || activeFolder != null) {
                        ForgeIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            onClick = {
                                if (activeFolder != null) {
                                    currentStationFolderId = FolderHierarchyHelper.sanitizedParentId(
                                        activeFolder.id, activeFolder.parentId, hById
                                    )
                                } else {
                                    onBack()
                                }
                            },
                            testTag = "stations_hub_back_button"
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeFolder?.name ?: "Station Mode",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Offline 5-min OSCE free-recall simulator",
                            style = ForgeTheme.extendedTypography.caption,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (FolderHierarchyHelper.canCreateChildIn(activeFolder?.id, hById)) {
                        ForgeIconButton(
                            icon = Icons.Default.CreateNewFolder,
                            contentDescription = "New station folder",
                            onClick = {
                                editingFolder = null
                                createFolderParent = activeFolder
                                showFolderDialog = true
                            },
                            testTag = "stations_create_folder_button"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    ForgeIconButton(
                        icon = Icons.Default.UploadFile,
                        contentDescription = "Import station CSV",
                        onClick = { csvImportLauncher.launch(arrayOf("text/*", "*/*")) },
                        testTag = "stations_import_csv_button"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box {
                        ForgeIconButton(
                            icon = Icons.Default.FileDownload,
                            contentDescription = "Export station CSV",
                            onClick = { showExportMenu = true },
                            testTag = "stations_export_csv_button"
                        )
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export stations.csv") },
                                onClick = {
                                    showExportMenu = false
                                    exportStationsLauncher.launch("stations.csv")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export station_concepts.csv") },
                                onClick = {
                                    showExportMenu = false
                                    exportConceptsLauncher.launch("station_concepts.csv")
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    ForgeIconButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Create new station",
                        onClick = {
                            editingStation = null
                            showEditor = true
                        },
                        testTag = "stations_create_button"
                    )
                }
            }

            // Clickable Multi-level Breadcrumb when inside a station folder
            if (activeFolder != null) {
                val segments = remember(activeFolder.id, hById, allStationFolders) {
                    FolderHierarchyHelper.pathSegments(activeFolder.id, hById)
                        .mapNotNull { h -> allStationFolders.find { it.id == h.id } }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                        .align(Alignment.CenterHorizontally)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = ForgeTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { currentStationFolderId = null }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Stations",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textSecondary
                        )
                    }
                    segments.forEachIndexed { idx, sf ->
                        val isLast = idx == segments.lastIndex
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = !isLast) { currentStationFolderId = sf.id }
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sf.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isLast) FontWeight.ExtraBold else FontWeight.Bold,
                                color = if (isLast) palette.textPrimary else palette.textSecondary
                            )
                        }
                    }
                }
            }

            // Segmented Tabs
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                        .padding(horizontal = ForgeTheme.spacing.md, vertical = 4.dp)
                ) {
                    ForgeSegmentedControl(
                        items = StationHubTab.entries,
                        selectedIndex = selectedHubTab,
                        onItemSelected = { selectedHubTab = it },
                        itemLabel = { it.label },
                        itemIcon = { tab ->
                            if (tab == StationHubTab.STATIONS) Icons.Default.Timer else Icons.Default.Analytics
                        },
                        itemTestTag = { idx ->
                            if (idx == 0) "stations_hub_tab_stations" else "stations_hub_tab_stats"
                        }
                    )
                }
            }

            if (selectedHubTab == 0) {
                LazyColumn(
                    state = stationsListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(
                        horizontal = ForgeTheme.spacing.md,
                        vertical = ForgeTheme.spacing.sm
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Hero Due Starter Card
                    item {
                        ForgeElevatedCard(
                            elevationLevel = ForgeElevationLevel.LEVEL_2,
                            modifier = Modifier.fillMaxWidth()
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (dueStationsCount > 0) {
                                                "$dueStationsCount Station${if (dueStationsCount == 1) "" else "s"} Due Today"
                                            } else {
                                                "All Stations Caught Up"
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Picks due stations automatically and rotates sibling variants by topic.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.primaryContainer
                                    ) {
                                        Text(
                                            text = "${stations.size} total",
                                            style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.Bold),
                                            color = palette.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                ForgeGradientButton(
                                    text = if (dueStationsCount > 0) "Start Due Station" else "Practice Next Station",
                                    onClick = { viewModel.startNextDueStation() },
                                    enabled = stations.isNotEmpty(),
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = palette.onGradient,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "stations_start_due_button"
                                )
                            }
                        }
                    }

                    // Drafts Resume Strip
                    if (drafts.isNotEmpty()) {
                        item {
                            ForgeElevatedCard(
                                elevationLevel = ForgeElevationLevel.LEVEL_1,
                                backgroundColor = palette.warningContainer.copy(alpha = if (palette.isDark) 0.35f else 0.45f),
                                borderColor = palette.warning.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(ForgeTheme.spacing.md),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "IN-PROGRESS DRAFTS (${drafts.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.warning
                                    )
                                    drafts.forEach { draft ->
                                        val matchStation = stations.firstOrNull { it.station.caseId == draft.caseId }
                                        if (matchStation != null) {
                                            DraftRowItem(
                                                draft = draft,
                                                station = matchStation,
                                                onResume = { viewModel.startStationSession(matchStation, resumeDraft = true) },
                                                onDiscard = { viewModel.deleteStationDraft(draft.caseId) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Saved Filter Chips Row
                    if (stationSavedFilters.isNotEmpty() || hasActiveFilter) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (hasActiveFilter) {
                                    ForgeFilterChip(
                                        text = "Save filter",
                                        selected = false,
                                        leadingIcon = Icons.Default.BookmarkAdd,
                                        onClick = { showSaveFilterDialog = true },
                                        testTag = "stations_save_filter_chip"
                                    )
                                }
                                stationSavedFilters.forEach { saved ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = palette.primaryContainer,
                                        border = BorderStroke(1.dp, palette.primarySolid.copy(alpha = 0.35f)),
                                        modifier = Modifier.testTag("station_saved_filter_${saved.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                        ) {
                                            Text(
                                                text = saved.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.accentText,
                                                modifier = Modifier
                                                    .clickable {
                                                        currentStationFolderId = saved.folderId
                                                        searchQuery = saved.query
                                                        filterDueOnly = saved.dueOnly
                                                        filterVerifiedOnly = saved.verifiedOnly
                                                        filterType = saved.typeFilters.takeIf { it.isNotBlank() }
                                                        filterLevel = saved.levelFilters.toIntOrNull()
                                                        filterTag = saved.tagFilters.takeIf { it.isNotBlank() }
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                            )
                                            IconButton(
                                                onClick = {
                                                    val now = System.currentTimeMillis()
                                                    val matchingDue = stations.filter { swc ->
                                                        val st = swc.station
                                                        !FolderHierarchyHelper.isStationEffectivelyPaused(st, hById, todayEpochDay) &&
                                                            swc.isDueAt(now) &&
                                                            (saved.typeFilters.isBlank() || st.stationType.equals(saved.typeFilters, ignoreCase = true)) &&
                                                            (saved.levelFilters.toIntOrNull() == null || st.level == saved.levelFilters.toIntOrNull()) &&
                                                            (saved.tagFilters.isBlank() || StationCsvParser.parseTagList(st.tags).any { it.equals(saved.tagFilters, ignoreCase = true) })
                                                    }
                                                    matchingDue.firstOrNull()?.let { viewModel.startStationSession(it, resumeDraft = true) }
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = "Launch due matching station", tint = palette.accentText, modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = { viewModel.deleteSavedFilterGroup(saved.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Delete saved filter", tint = palette.textTertiary, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Search + Filter Chips
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ForgeFilledTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = "Search stations by title, stem, topic, or tag...",
                                leadingIcon = Icons.Default.Search,
                                inputTestTag = "stations_search_input"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ForgeFilterChip(
                                    text = "Due Only",
                                    selected = filterDueOnly,
                                    onClick = { filterDueOnly = !filterDueOnly },
                                    testTag = "stations_filter_due_chip"
                                )
                                ForgeFilterChip(
                                    text = "Verified",
                                    selected = filterVerifiedOnly,
                                    onClick = { filterVerifiedOnly = !filterVerifiedOnly },
                                    leadingIcon = Icons.Default.Verified
                                )
                                (1..4).forEach { lvl ->
                                    ForgeFilterChip(
                                        text = "L$lvl",
                                        selected = filterLevel == lvl,
                                        onClick = { filterLevel = if (filterLevel == lvl) null else lvl }
                                    )
                                }
                                StationType.entries.forEach { stType ->
                                    ForgeFilterChip(
                                        text = stType.label,
                                        selected = filterType.equals(stType.id, ignoreCase = true),
                                        onClick = {
                                            filterType = if (filterType.equals(stType.id, ignoreCase = true)) null else stType.id
                                        }
                                    )
                                }
                                allUniqueTags.forEach { tag ->
                                    ForgeFilterChip(
                                        text = "#$tag",
                                        selected = filterTag.equals(tag, ignoreCase = true),
                                        onClick = {
                                            filterTag = if (filterTag.equals(tag, ignoreCase = true)) null else tag
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Station Folders inside current location
                    if (directChildFolders.isNotEmpty()) {
                        items(directChildFolders, key = { "station_folder_${it.id}" }) { sf ->
                            val rollup = stationFolderRollupMap[sf.id] ?: StationFolderRollupStats()
                            val hSf = hById[sf.id]
                            val effectiveHex = hSf?.let { FolderHierarchyHelper.resolveEffectiveColorHex(it, hById) } ?: sf.colorHex
                            val isPaused = FolderHierarchyHelper.isFolderEffectivelyPaused(sf.id, hById, todayEpochDay)
                            StationFolderCard(
                                folder = sf,
                                effectiveColorHex = effectiveHex,
                                rollup = rollup,
                                isEffectivelyPaused = isPaused,
                                canCreateSubfolder = FolderHierarchyHelper.canCreateChildIn(sf.id, hById),
                                onOpen = { currentStationFolderId = sf.id },
                                onNewSubfolder = {
                                    editingFolder = null
                                    createFolderParent = sf
                                    showFolderDialog = true
                                },
                                onMove = { folderToMove = sf },
                                onTogglePause = { folderToPause = sf },
                                onEdit = { editingFolder = sf },
                                onDelete = { folderToDelete = sf }
                            )
                        }
                    }

                    if (filteredStations.isEmpty() && directChildFolders.isEmpty()) {
                        item {
                            ForgeEmptyState(
                                icon = Icons.Default.Timer,
                                title = "No matching stations",
                                description = "Clear your active filters, create a custom station, or import stations.csv.",
                                actionText = if (hasActiveFilter) "Reset Filters" else null,
                                onActionClick = {
                                    searchQuery = ""
                                    filterDueOnly = false
                                    filterVerifiedOnly = false
                                    filterType = null
                                    filterLevel = null
                                    filterTag = null
                                }
                            )
                        }
                    } else {
                        items(filteredStations, key = { it.station.caseId }) { swc ->
                            val st = swc.station
                            val isUnlocked = StationScorer.isContentLevelUnlocked(
                                level = st.level,
                                attempts = attempts,
                                manualOverride = difficultyOverride
                            )
                            val caseAttempts = attemptsByCase[st.caseId].orEmpty()
                            val lastAttempt = caseAttempts.maxByOrNull { it.completedAt }
                            val hasDraft = draftsByCase.containsKey(st.caseId)
                            val isDue = swc.isDueAt()
                            val isPaused = FolderHierarchyHelper.isStationEffectivelyPaused(st, hById, todayEpochDay)

                            StationHubCard(
                                stationWithConcepts = swc,
                                isUnlocked = isUnlocked,
                                overrideActive = difficultyOverride && st.level > 1,
                                isDue = isDue,
                                isPaused = isPaused,
                                hasDraft = hasDraft,
                                attemptCount = caseAttempts.size,
                                lastAttempt = lastAttempt,
                                onPractice = {
                                    if (isUnlocked) {
                                        viewModel.startStationSession(swc, resumeDraft = true)
                                    } else {
                                        lockedPromptStation = swc
                                    }
                                },
                                onMoveToFolder = { stationToMove = swc },
                                onTogglePause = { stationToPause = swc },
                                onEdit = {
                                    editingStation = swc
                                    showEditor = true
                                },
                                onDelete = { stationToDelete = swc }
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(bottomClearance)) }
                }
            } else {
                StationAnalyticsTab(
                    analytics = analytics,
                    listState = analyticsListState,
                    bottomClearance = bottomClearance,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .align(Alignment.CenterHorizontally)
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 88.dp)
        )
        }
    }

    pendingStationCsvPreview?.let { preview ->
        StationCsvImportPreviewDialog(
            preview = preview,
            allStationFolders = allStationFolders,
            onChangeDestination = { viewModel.changeStationCsvPreviewDestination(it) },
            onConfirmImport = { viewModel.confirmStationCsvPreviewImport() },
            onDismiss = { viewModel.dismissStationCsvPreview() }
        )
    }

    csvImportReport?.let { report ->
        StationCsvImportReportDialog(
            report = report,
            onDismiss = { viewModel.clearStationCsvImportReport() }
        )
    }

    if (showEditor) {
        StationEditorModal(
            initialStation = editingStation,
            availableFolders = allStationFolders,
            defaultFolderId = currentStationFolderId,
            onDismiss = { showEditor = false },
            onSave = { entity, concepts ->
                viewModel.saveStationAndConcepts(entity, concepts)
                showEditor = false
            }
        )
    }

    if (showFolderDialog || editingFolder != null) {
        val targetEdit = editingFolder
        val parent = if (targetEdit != null) {
            targetEdit.parentId?.let { pid -> allStationFolders.find { it.id == pid } }
        } else {
            createFolderParent
        }
        val parentColor = parent?.let { p ->
            hById[p.id]?.let { FolderHierarchyHelper.resolveEffectiveColorHex(it, hById) } ?: p.colorHex
        }
        HierarchyFolderDialog(
            title = if (targetEdit != null) "Edit Station Folder" else if (parent != null) "New Sub-folder in ${parent.name}" else "New Station Folder",
            initialName = targetEdit?.name.orEmpty(),
            initialColorHex = targetEdit?.colorHex ?: parentColor ?: PRESET_DECK_COLORS[1],
            hasParent = parent != null,
            parentColorHex = parentColor,
            initialInheritParentColor = targetEdit?.inheritParentColor ?: (parent != null),
            confirmText = if (targetEdit != null) "Save" else "Create Folder",
            onDismiss = {
                showFolderDialog = false
                editingFolder = null
                createFolderParent = null
            },
            onConfirm = { name, colorHex, inheritParent ->
                if (targetEdit != null) {
                    coroutineScope.launch {
                        viewModel.repository.updateStationFolder(
                            targetEdit.copy(name = name, colorHex = colorHex, inheritParentColor = inheritParent)
                        )
                    }
                } else {
                    viewModel.createStationFolder(
                        name = name,
                        colorHex = colorHex,
                        parentId = parent?.id,
                        inheritParentColor = inheritParent
                    )
                }
                showFolderDialog = false
                editingFolder = null
                createFolderParent = null
            }
        )
    }

    folderToMove?.let { sf ->
        HierarchyFolderPickerDialog(
            title = "Move \"${sf.name}\"",
            folders = hFolders,
            currentParentId = sf.parentId,
            movingFolderId = sf.id,
            allowRootSelection = true,
            rootLabel = "Stations Root",
            onDismiss = { folderToMove = null },
            onSelectFolderId = { newParent ->
                folderToMove = null
                viewModel.moveStationFolderToParent(sf.id, newParent)
            }
        )
    }

    stationToMove?.let { swc ->
        HierarchyFolderPickerDialog(
            title = "Move \"${swc.station.title}\"",
            folders = hFolders,
            currentParentId = swc.station.folderId,
            allowRootSelection = true,
            rootLabel = "Stations Root",
            onDismiss = { stationToMove = null },
            onSelectFolderId = { targetFolderId ->
                stationToMove = null
                viewModel.moveStationsToFolder(listOf(swc.station.caseId), targetFolderId)
            }
        )
    }

    folderToPause?.let { sf ->
        PauseItemDialog(
            itemName = sf.name,
            itemType = "Station Folder",
            isCurrentlyPaused = FolderHierarchyHelper.isSelfPausedAt(sf.isPaused, sf.resumeOnEpochDay, todayEpochDay),
            currentResumeEpochDay = sf.resumeOnEpochDay,
            onDismiss = { folderToPause = null },
            onApplyPause = { paused, resumeDay ->
                folderToPause = null
                viewModel.setStationFolderPaused(sf.id, paused, resumeDay)
            }
        )
    }

    stationToPause?.let { swc ->
        val st = swc.station
        PauseItemDialog(
            itemName = st.title,
            itemType = "Station",
            isCurrentlyPaused = FolderHierarchyHelper.isSelfPausedAt(st.isPaused, st.resumeOnEpochDay, todayEpochDay),
            currentResumeEpochDay = st.resumeOnEpochDay,
            onDismiss = { stationToPause = null },
            onApplyPause = { paused, resumeDay ->
                stationToPause = null
                viewModel.setStationPaused(st.caseId, paused, resumeDay)
            }
        )
    }

    folderToDelete?.let { sf ->
        ForgeDestructiveConfirmDialog(
            title = "Delete \"${sf.name}\"?",
            message = "Deleting \"${sf.name}\" moves its sub-folders and stations up to its parent folder. You can Undo right afterward.",
            confirmText = "Delete Folder",
            onDismiss = { folderToDelete = null },
            onConfirm = {
                val wasActive = currentStationFolderId == sf.id
                folderToDelete = null
                viewModel.deleteStationFolderWithUndo(sf.id)
                if (wasActive) {
                    currentStationFolderId = FolderHierarchyHelper.sanitizedParentId(sf.id, sf.parentId, hById)
                }
            }
        )
    }

    if (showSaveFilterDialog) {
        SaveStationFilterDialog(
            onDismiss = { showSaveFilterDialog = false },
            onSave = { name ->
                showSaveFilterDialog = false
                viewModel.saveFilterGroup(
                    SavedFilterGroupEntity(
                        scope = SavedFilterGroupEntity.SCOPE_STATIONS,
                        name = name,
                        folderId = currentStationFolderId,
                        typeFilters = filterType.orEmpty(),
                        levelFilters = filterLevel?.toString().orEmpty(),
                        tagFilters = filterTag.orEmpty(),
                        dueOnly = filterDueOnly,
                        verifiedOnly = filterVerifiedOnly,
                        query = searchQuery.trim()
                    )
                )
            }
        )
    }

    stationToDelete?.let { swc ->
        ForgeDialogShell(
            title = "Delete Station?",
            subtitle = swc.station.title,
            onDismissRequest = { stationToDelete = null },
            headerIconVector = Icons.Default.WarningAmber,
            headerIconTint = palette.wrong,
            headerIconBg = palette.wrongContainer,
            confirmButton = {
                ForgeGradientButton(
                    text = "Delete",
                    onClick = {
                        viewModel.deleteStation(swc.station.caseId)
                        stationToDelete = null
                    }
                )
            },
            dismissButton = {
                ForgeQuietTextButton(
                    text = "Cancel",
                    onClick = { stationToDelete = null }
                )
            }
        ) {
            Text(
                text = "This removes the station, its marking concepts, and its local attempt history.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }

    lockedPromptStation?.let { swc ->
        ForgeDialogShell(
            title = "Level ${swc.station.level} Locked",
            subtitle = swc.station.title,
            onDismissRequest = { lockedPromptStation = null },
            headerIconVector = Icons.Default.Lock,
            headerIconTint = palette.warning,
            headerIconBg = palette.warningContainer,
            confirmButton = {
                ForgeGradientButton(
                    text = "Unlock All & Start",
                    onClick = {
                        viewModel.setStationDifficultyOverride(true)
                        val target = swc
                        lockedPromptStation = null
                        viewModel.startStationSession(target, resumeDraft = true)
                    }
                )
            },
            dismissButton = {
                ForgeQuietTextButton(
                    text = "Cancel",
                    onClick = { lockedPromptStation = null }
                )
            }
        ) {
            Text(
                text = "Level ${swc.station.level} normally unlocks after scoring 70%+ across 2 attempts at Level ${swc.station.level - 1}. You can enable Manual Difficulty Override now to start immediately.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
    } // end ForgeErrorBoundary
}

@Composable
private fun DraftRowItem(
    draft: StationDraftEntity,
    station: StationWithConcepts,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    val palette = ForgeTheme.palette
    val mins = draft.remainingSeconds / 60
    val secs = draft.remainingSeconds % 60
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceRaised,
        border = BorderStroke(1.dp, palette.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.station.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = String.format(Locale.US, "%s • %02d:%02d left", draft.supportMode, mins, secs),
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary
                )
            }
            ForgeSecondaryButton(
                text = "Resume",
                onClick = onResume,
                testTag = "station_draft_resume_${draft.caseId}"
            )
            IconButton(
                onClick = onDiscard,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Discard draft",
                    tint = palette.textTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StationFolderCard(
    folder: StationFolderEntity,
    effectiveColorHex: String,
    rollup: StationFolderRollupStats,
    isEffectivelyPaused: Boolean,
    canCreateSubfolder: Boolean,
    onOpen: () -> Unit,
    onNewSubfolder: () -> Unit,
    onMove: () -> Unit,
    onTogglePause: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = ForgeTheme.palette
    val folderColor = parseHexColor(effectiveColorHex)
    var showMenu by remember { mutableStateOf(false) }

    ForgeElevatedCard(
        elevationLevel = ForgeElevationLevel.LEVEL_1,
        borderColor = folderColor.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ForgeTheme.radii.large))
            .clickable { onOpen() }
            .testTag("station_folder_card_${folder.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(folderColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = folderColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subText = if (rollup.directSubfoldersCount > 0) "${rollup.directSubfoldersCount} sub • " else ""
                Text(
                    text = "${subText}${rollup.recursiveStationsCount} stations • ${rollup.recursiveDueStationsCount} due",
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textSecondary
                )
                if (isEffectivelyPaused) {
                    Spacer(modifier = Modifier.height(3.dp))
                    SmallPillTag(
                        text = "Paused",
                        bg = palette.warningContainer,
                        fg = palette.warning
                    )
                }
            }
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Station folder actions",
                        tint = palette.textSecondary
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Open Folder") },
                        onClick = { showMenu = false; onOpen() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (canCreateSubfolder) "New Sub-folder" else "New Sub-folder (Max depth 4)") },
                        enabled = canCreateSubfolder,
                        onClick = { showMenu = false; onNewSubfolder() }
                    )
                    DropdownMenuItem(
                        text = { Text("Move Folder...") },
                        onClick = { showMenu = false; onMove() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isEffectivelyPaused) "Resume / Pause Options..." else "Pause Folder...") },
                        onClick = { showMenu = false; onTogglePause() }
                    )
                    DropdownMenuItem(
                        text = { Text("Edit / Color") },
                        onClick = { showMenu = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Folder", color = palette.wrong) },
                        onClick = { showMenu = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun SaveStationFilterDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    ForgeDialogShell(
        title = "Save Filter Group",
        subtitle = "Pin this filter combination for one-tap reuse.",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.BookmarkAdd,
        confirmButton = {
            ForgeGradientButton(
                text = "Save",
                enabled = name.trim().isNotBlank(),
                onClick = { onSave(name.trim()) },
                testTag = "confirm_save_station_filter"
            )
        },
        dismissButton = {
            ForgeQuietTextButton(text = "Cancel", onClick = onDismiss)
        }
    ) {
        ForgeFilledTextField(
            value = name,
            onValueChange = { name = it },
            label = "Filter name",
            placeholder = "e.g. Due L1-2 Acute",
            inputTestTag = "save_station_filter_name_input"
        )
    }
}

@Composable
private fun StationHubCard(
    stationWithConcepts: StationWithConcepts,
    isUnlocked: Boolean,
    overrideActive: Boolean,
    isDue: Boolean,
    isPaused: Boolean,
    hasDraft: Boolean,
    attemptCount: Int,
    lastAttempt: StationAttemptEntity?,
    onPractice: () -> Unit,
    onMoveToFolder: () -> Unit,
    onTogglePause: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = ForgeTheme.palette
    val st = stationWithConcepts.station
    val tagList = remember(st.tags) { StationCsvParser.parseTagList(st.tags) }
    var showMenu by remember { mutableStateOf(false) }

    ForgeElevatedCard(
        elevationLevel = ForgeElevationLevel.LEVEL_1,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("station_card_${st.caseId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ForgeTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    SmallPillTag(
                        text = StationType.fromString(st.stationType).label,
                        bg = palette.primaryContainer,
                        fg = palette.onPrimaryContainer
                    )
                    SmallPillTag(
                        text = "L${st.level}",
                        bg = if (isUnlocked) palette.surfaceTinted else palette.warningContainer,
                        fg = if (isUnlocked) palette.textPrimary else palette.warning
                    )
                    if (!isUnlocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Level locked",
                            tint = palette.warning,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (overrideActive) {
                        SmallPillTag(
                            text = "Override",
                            bg = palette.surfaceTinted,
                            fg = palette.textSecondary
                        )
                    }
                    if (!st.verified) {
                        SmallPillTag(
                            text = "Unverified",
                            bg = palette.warningContainer,
                            fg = palette.warning
                        )
                    }
                    if (isPaused) {
                        SmallPillTag(
                            text = "Paused",
                            bg = palette.warningContainer,
                            fg = palette.warning
                        )
                    } else if (isDue) {
                        SmallPillTag(
                            text = "Due",
                            bg = palette.correctContainer,
                            fg = palette.correct
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Station actions",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Move to Folder...") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null) },
                            onClick = { showMenu = false; onMoveToFolder() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isPaused) "Resume / Pause Options..." else "Pause Station...") },
                            leadingIcon = { Icon(Icons.Default.PauseCircleOutline, contentDescription = null, tint = palette.warning) },
                            onClick = { showMenu = false; onTogglePause() }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Station") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = { showMenu = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Station", color = palette.wrong) },
                            leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = palette.wrong) },
                            onClick = { showMenu = false; onDelete() }
                        )
                    }
                }
            }

            Text(
                text = st.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textPrimary
            )
            Text(
                text = st.stem,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (tagList.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    tagList.take(4).forEach { tag ->
                        SmallPillTag(
                            text = "#$tag",
                            bg = palette.surfaceTinted,
                            fg = palette.textSecondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${stationWithConcepts.concepts.size} concepts • ${st.timeLimitMin} min • ${st.topicGroup}",
                        style = ForgeTheme.extendedTypography.caption,
                        color = palette.textTertiary
                    )
                    if (lastAttempt != null) {
                        Text(
                            text = "Last: ${lastAttempt.confirmedScorePercent}% (${lastAttempt.band}) • $attemptCount run${if (attemptCount == 1) "" else "s"}",
                            style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = when (lastAttempt.band) {
                                StationBand.PASS.id -> palette.correct
                                StationBand.BORDERLINE.id -> palette.warning
                                else -> palette.wrong
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                ForgeGradientButton(
                    text = if (hasDraft) "Resume" else if (isUnlocked) "Practice" else "Locked",
                    onClick = onPractice,
                    testTag = "station_practice_${st.caseId}"
                )
            }
        }
    }
}

@Composable
private fun SmallPillTag(
    text: String,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = text,
            style = ForgeTheme.extendedTypography.caption.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun StationAnalyticsTab(
    analytics: StationAnalyticsSummary,
    listState: LazyListState,
    bottomClearance: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(
            horizontal = ForgeTheme.spacing.md,
            vertical = ForgeTheme.spacing.sm
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val avgScore = if (analytics.chronologicalScores.isNotEmpty()) {
                analytics.chronologicalScores.map { it.confirmedScorePercent }.average().toInt()
            } else 0
            val passCount = analytics.chronologicalScores.count { it.band == StationBand.PASS.id }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBox(
                    label = "Completed",
                    value = "${analytics.totalAttempts}",
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "Avg Confirmed",
                    value = if (analytics.totalAttempts > 0) "$avgScore%" else "—",
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "Passes",
                    value = "$passCount",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Trend Graph Card (only enabled >= 3 stations)
        item {
            ForgeElevatedCard(
                elevationLevel = ForgeElevationLevel.LEVEL_1,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(ForgeTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CONFIRMED SCORE TREND",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textTertiary
                    )
                    if (!analytics.hasEnoughForTrend) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surfaceTinted.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Complete at least 3 stations to show trend",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textSecondary,
                                modifier = Modifier.testTag("stations_trend_empty_notice")
                            )
                        }
                    } else {
                        val scores = analytics.chronologicalScores.takeLast(12).map { it.confirmedScorePercent }
                        val lineColor = palette.primarySolid
                        val passLineColor = palette.correct.copy(alpha = 0.55f)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .padding(vertical = 8.dp)
                                .testTag("stations_trend_chart")
                        ) {
                            val passY = size.height * (1f - 0.70f)
                            drawLine(
                                color = passLineColor,
                                start = Offset(0f, passY),
                                end = Offset(size.width, passY),
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                            if (scores.size >= 2) {
                                val stepX = size.width / (scores.size - 1).coerceAtLeast(1)
                                val path = Path()
                                scores.forEachIndexed { idx, score ->
                                    val x = idx * stepX
                                    val y = size.height * (1f - (score.coerceIn(0, 100) / 100f))
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    drawCircle(
                                        color = lineColor,
                                        radius = 6f,
                                        center = Offset(x, y)
                                    )
                                }
                                drawPath(
                                    path = path,
                                    color = lineColor,
                                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Breakdown
        item {
            ForgeElevatedCard(
                elevationLevel = ForgeElevationLevel.LEVEL_1,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(ForgeTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SECTION PERFORMANCE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textTertiary
                    )
                    if (analytics.sectionPerformances.isEmpty()) {
                        Text(
                            text = "Section confirmation averages appear after your first completed station.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    } else {
                        analytics.sectionPerformances.forEach { sec ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = sec.sectionName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${sec.averagePercent}%",
                                        style = ForgeTheme.extendedTypography.numericSmall,
                                        color = if (sec.averagePercent < 60) palette.wrong else palette.accentText
                                    )
                                }
                                ForgeProgressBar(
                                    progress = sec.averagePercent / 100f,
                                    height = 8.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Ranked Repeat-Misses
        item {
            ForgeElevatedCard(
                elevationLevel = ForgeElevationLevel.LEVEL_1,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(ForgeTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "RANKED REPEAT MISSES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textTertiary
                    )
                    if (analytics.repeatMisses.isEmpty()) {
                        Text(
                            text = "No confirmed missed concepts recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    } else {
                        analytics.repeatMisses.take(10).forEach { miss ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceTinted.copy(alpha = 0.65f))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = miss.conceptTitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${miss.stationTitle} • ${miss.section}${if (miss.isCritical) " • CRITICAL" else ""}",
                                        style = ForgeTheme.extendedTypography.caption,
                                        color = if (miss.isCritical) palette.wrong else palette.textSecondary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.wrongContainer
                                ) {
                                    Text(
                                        text = "${miss.missCount}x",
                                        style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.ExtraBold),
                                        color = palette.wrong,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Attempt History
        if (analytics.chronologicalScores.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT HISTORY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textTertiary
                )
            }
            items(analytics.chronologicalScores.asReversed().take(20), key = { it.id }) { attempt ->
                ForgeElevatedCard(
                    elevationLevel = ForgeElevationLevel.LEVEL_1,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(ForgeTheme.spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = attempt.stationTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${attempt.supportMode} • L${attempt.contentLevel} • ${dateFormat.format(Date(attempt.completedAt))}",
                                style = ForgeTheme.extendedTypography.caption,
                                color = palette.textSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when (attempt.band) {
                                StationBand.PASS.id -> palette.correctContainer
                                StationBand.BORDERLINE.id -> palette.warningContainer
                                else -> palette.wrongContainer
                            }
                        ) {
                            Text(
                                text = "${attempt.confirmedScorePercent}% ${attempt.band}",
                                style = ForgeTheme.extendedTypography.caption.copy(fontWeight = FontWeight.ExtraBold),
                                color = when (attempt.band) {
                                    StationBand.PASS.id -> palette.correct
                                    StationBand.BORDERLINE.id -> palette.warning
                                    else -> palette.wrong
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(bottomClearance)) }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    ForgeElevatedCard(
        elevationLevel = ForgeElevationLevel.LEVEL_1,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = ForgeTheme.extendedTypography.numericLarge,
                color = palette.textPrimary
            )
            Text(
                text = label,
                style = ForgeTheme.extendedTypography.caption,
                color = palette.textSecondary
            )
        }
    }
}
