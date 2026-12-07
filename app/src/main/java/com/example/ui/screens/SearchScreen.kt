package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderEntity
import com.example.data.local.entities.SavedFilterGroupEntity
import com.example.data.repository.QuizForgeRepository
import com.example.domain.fsrs.AnkiScheduler
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.toHierarchyFolder
import com.example.ui.components.ForgeCollapsibleHeader
import com.example.ui.components.ForgeDialogShell
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeEmptyState
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeFilledTextField
import com.example.ui.components.ForgeFilterChip
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.ForgeQuietTextButton
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.ForgeTappableCard
import com.example.ui.components.LibraryDeckCard
import com.example.ui.components.LibraryFolderCard
import com.example.ui.components.rememberHeaderCollapseFraction
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeElevation
import com.example.ui.theme.forgePressFeedback
import com.example.ui.util.ForgeHaptics
import com.example.ui.viewmodels.AppTab
import com.example.ui.viewmodels.MainViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onOpenDeck: (DeckEntity) -> Unit,
    onOpenFolder: (FolderEntity) -> Unit,
    scrollToTopTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isAndMode by rememberSaveable { mutableStateOf(false) } // false = OR, true = AND
    var selectedTagIdsList by rememberSaveable { mutableStateOf<List<Long>>(emptyList()) }
    var dueOnlyFilter by rememberSaveable { mutableStateOf(false) }
    var selectedFolderFilterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showSaveFilterDialog by remember { mutableStateOf(false) }
    val selectedTagIds = remember(selectedTagIdsList) { selectedTagIdsList.toSet() }
    var isSearchFocused by remember { mutableStateOf(false) }

    val allTags by viewModel.allTags.collectAsState()
    val allDecks by viewModel.allDecks.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val crossRefs by viewModel.folderDeckCrossRefs.collectAsState()
    val deckCardCounts by viewModel.deckCardCounts.collectAsState()
    val deckProgressMap by viewModel.deckProgressMap.collectAsState()
    val folderProgressMap by viewModel.folderProgressMap.collectAsState()
    val librarySavedFilters by viewModel.librarySavedFilters.collectAsState()
    val rolloverHour by viewModel.rolloverHour.collectAsState()

    var searchResults by remember { mutableStateOf<QuizForgeRepository.SearchResults?>(null) }

    // Cards section collapsible and COLLAPSED by default
    var isCardsExpanded by rememberSaveable { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val collapseFraction by rememberHeaderCollapseFraction(listState)
    val reducedMotion = LocalReducedMotion.current
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val bottomClearance = ForgeTheme.bottomBarClearance
    val nowMs = System.currentTimeMillis()
    val todayEpochDay = nowMs / AnkiScheduler.MILLIS_PER_DAY

    val folderToDeckIds = remember(crossRefs) {
        crossRefs.groupBy({ it.folderId }, { it.deckId })
    }
    val deckToFolderIds = remember(crossRefs) {
        crossRefs.groupBy({ it.deckId }, { it.folderId })
    }
    val folderNameMap = remember(allFolders) {
        allFolders.associate { it.id to it.name }
    }
    val deckMap = remember(allDecks) {
        allDecks.associateBy { it.id }
    }
    val hierarchyById = remember(allFolders) {
        FolderHierarchyHelper.byId(allFolders.map { it.toHierarchyFolder() })
    }
    val childrenByParent = remember(hierarchyById) {
        FolderHierarchyHelper.childrenMap(hierarchyById)
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            if (reducedMotion) listState.scrollToItem(0) else listState.animateScrollToItem(0)
        }
    }

    // Preserve exact search & tag filtering logic; re-run when inputs or library data change
    LaunchedEffect(searchQuery, selectedTagIds, isAndMode, allDecks, allFolders, allTags) {
        searchResults = runCatching {
            viewModel.repository.searchEntities(
                query = searchQuery,
                selectedTagIds = selectedTagIds,
                isAndMode = isAndMode
            )
        }.getOrElse {
            QuizForgeRepository.SearchResults(emptyList(), emptyList(), emptyList())
        }
    }

    val focusBorderWidth by animateDpAsState(
        targetValue = if (isSearchFocused) 2.2.dp else 1.dp,
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "SearchFocusBorderWidth"
    )

    val chevronRotation by animateFloatAsState(
        targetValue = if (isCardsExpanded) 180f else 0f,
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "SearchCardsChevron"
    )

    val highlightBg = palette.xpGoldContainer
    val highlightFg = palette.xpGold

    ForgeErrorBoundary(
        errorMessage = null,
        onBack = { viewModel.selectTab(AppTab.HOME) },
        screenTag = "search"
    ) {
    ForgeScreenBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
        ) {
            ForgeCollapsibleHeader(
                title = "Search & Tags",
                collapseFraction = collapseFraction
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .padding(horizontal = spacing.lg, vertical = spacing.xs)
                ) {
                    // Animated Search Field with theme-gradient focus ring
                    val searchShape = RoundedCornerShape(ForgeTheme.radii.pill)
                    val borderBrush = if (isSearchFocused) {
                        palette.accessibleHorizontalBrush
                    } else {
                        Brush.linearGradient(listOf(palette.outline, palette.outline))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isSearchFocused) {
                                    Modifier.forgeElevation(ForgeElevationLevel.LEVEL_2, searchShape, palette)
                                } else {
                                    Modifier.forgeElevation(ForgeElevationLevel.LEVEL_1, searchShape, palette)
                                }
                            )
                            .clip(searchShape)
                            .background(palette.surfaceRaised)
                            .border(width = focusBorderWidth, brush = borderBrush, shape = searchShape)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Search cards, decks, or tags...",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 14.sp,
                                    color = palette.textTertiary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = if (isSearchFocused) palette.primarySolid else palette.accentText
                                )
                            },
                            trailingIcon = {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = searchQuery.isNotBlank(),
                                    enter = scaleIn() + fadeIn(),
                                    exit = scaleOut() + fadeOut()
                                ) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.testTag("clear_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search",
                                            tint = palette.textSecondary
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            maxLines = 1,
                            shape = searchShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                                cursorColor = palette.primarySolid
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isSearchFocused = it.isFocused }
                                .testTag("search_input_field")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Filter by Tags + Sliding OR / AND Segmented Control
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filter by Tags",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )

                        SearchModeSegmentedControl(
                            isAndMode = isAndMode,
                            onModeSelected = { isAndMode = it }
                        )
                    }

                    if (allTags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allTags.forEach { tag ->
                                val isSelected = selectedTagIds.contains(tag.id)
                                AnimatedSearchTagChip(
                                    label = tag.name,
                                    selected = isSelected,
                                    onClick = {
                                        selectedTagIdsList = if (isSelected) {
                                            selectedTagIdsList - tag.id
                                        } else {
                                            selectedTagIdsList + tag.id
                                        }
                                    },
                                    testTag = "search_tag_${tag.id}"
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val hasSavableFilter = searchQuery.isNotBlank() ||
                        selectedTagIds.isNotEmpty() ||
                        dueOnlyFilter ||
                        selectedFolderFilterId != null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ForgeFilterChip(
                            text = "Due Only",
                            selected = dueOnlyFilter,
                            onClick = { dueOnlyFilter = !dueOnlyFilter },
                            testTag = "search_due_only_chip"
                        )
                        selectedFolderFilterId?.let { fId ->
                            val fName = folderNameMap[fId] ?: "Folder"
                            ForgeFilterChip(
                                text = "Folder: $fName",
                                selected = true,
                                onClick = { selectedFolderFilterId = null },
                                leadingIcon = Icons.Default.Close,
                                testTag = "search_clear_folder_filter_chip"
                            )
                        }
                        if (hasSavableFilter) {
                            ForgeFilterChip(
                                text = "Save this filter",
                                selected = false,
                                onClick = { showSaveFilterDialog = true },
                                leadingIcon = Icons.Default.BookmarkAdd,
                                testTag = "search_save_filter_button"
                            )
                        }
                    }

                    if (librarySavedFilters.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            librarySavedFilters.forEach { group ->
                                Surface(
                                    shape = RoundedCornerShape(ForgeTheme.radii.pill),
                                    color = palette.primaryContainer.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, palette.outline),
                                    modifier = Modifier.testTag("saved_library_filter_${group.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                                    ) {
                                        Text(
                                            text = group.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 40.dp)
                                                .clickable {
                                                    searchQuery = group.query
                                                    selectedTagIdsList = group.tagFilters.split(",")
                                                        .mapNotNull { it.trim().toLongOrNull() }
                                                    isAndMode = group.matchAllTags
                                                    dueOnlyFilter = group.dueOnly
                                                    selectedFolderFilterId = group.folderId
                                                }
                                                .padding(vertical = 10.dp)
                                        )
                                        IconButton(
                                            onClick = { viewModel.startSavedLibraryFilterSession(group) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("start_saved_library_filter_${group.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Study ${group.name}",
                                                tint = palette.accentText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteSavedFilterGroup(group.id) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("delete_saved_library_filter_${group.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Delete ${group.name}",
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Grouped Results in STRICT order:
                    // 1. Folders
                    // 2. Decks
                    // 3. Matching Questions (Collapsible, collapsed by default)
                    val results = searchResults
                    val allowedFolderSubtree = remember(selectedFolderFilterId, childrenByParent) {
                        selectedFolderFilterId?.let { fId ->
                            FolderHierarchyHelper.descendantsAndSelf(fId, childrenByParent)
                        }
                    }
                    val allowedDeckIdsInSubtree = remember(allowedFolderSubtree, crossRefs) {
                        allowedFolderSubtree?.let { sub ->
                            crossRefs.filter { it.folderId in sub }.map { it.deckId }.toSet()
                        }
                    }
                    val filteredFolders = remember(results, allowedFolderSubtree, dueOnlyFilter, folderProgressMap) {
                        results?.folders.orEmpty().filter { folder ->
                            val inSubtree = allowedFolderSubtree == null || folder.id in allowedFolderSubtree
                            val dueMatch = !dueOnlyFilter || (folderProgressMap[folder.id]?.dueCards ?: 0) > 0
                            inSubtree && dueMatch
                        }
                    }
                    val filteredDecks = remember(results, allowedDeckIdsInSubtree, dueOnlyFilter, deckProgressMap) {
                        results?.decks.orEmpty().filter { deck ->
                            val inSubtree = allowedDeckIdsInSubtree == null || deck.id in allowedDeckIdsInSubtree
                            val dueMatch = !dueOnlyFilter || (deckProgressMap[deck.id]?.dueCards ?: 0) > 0
                            inSubtree && dueMatch
                        }
                    }
                    val filteredCards = remember(results, allowedDeckIdsInSubtree, dueOnlyFilter, nowMs, rolloverHour) {
                        results?.cards.orEmpty().filter { cardItem ->
                            val inSubtree = allowedDeckIdsInSubtree == null || cardItem.card.deckId in allowedDeckIdsInSubtree
                            val dueMatch = !dueOnlyFilter || cardItem.isDueAt(nowMs, rolloverHour)
                            inSubtree && dueMatch
                        }
                    }

                    if (results == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Searching...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    } else if (filteredFolders.isEmpty() && filteredDecks.isEmpty() && filteredCards.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 12.dp, bottom = bottomClearance),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val hasActiveFilter = searchQuery.isNotBlank() ||
                                selectedTagIds.isNotEmpty() ||
                                dueOnlyFilter ||
                                selectedFolderFilterId != null
                            ForgeEmptyState(
                                icon = Icons.Default.SearchOff,
                                title = "No matching results",
                                description = if (hasActiveFilter) {
                                    "Nothing matched your query or selected filters. Try different keywords or switch between OR and AND."
                                } else {
                                    "Your library has no folders, decks, or questions yet."
                                },
                                actionText = if (hasActiveFilter) "Clear Filters" else null,
                                onActionClick = if (hasActiveFilter) {
                                    {
                                        searchQuery = ""
                                        selectedTagIdsList = emptyList()
                                        dueOnlyFilter = false
                                        selectedFolderFilterId = null
                                    }
                                } else null,
                                illustrationRes = if (!hasActiveFilter) R.drawable.img_empty_library else null,
                                modifier = Modifier.testTag("search_empty_state")
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("search_results_list"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 1. FOLDERS SECTION (reuses LibraryFolderCard)
                            if (filteredFolders.isNotEmpty()) {
                                item(key = "header_folders") {
                                    SearchSectionLabel(
                                        title = "Folders",
                                        count = filteredFolders.size
                                    )
                                }
                                items(filteredFolders, key = { "search_folder_${it.id}" }) { folder ->
                                    val linkedDeckIds = folderToDeckIds[folder.id].orEmpty()
                                    val totalCards = linkedDeckIds.sumOf { deckCardCounts[it] ?: 0 }
                                    val previewColors = linkedDeckIds.mapNotNull { deckMap[it]?.colorHex }.take(3)
                                    val duePct = folderProgressMap[folder.id]?.duePercentage
                                    val hFolder = hierarchyById[folder.id] ?: folder.toHierarchyFolder()
                                    val effectiveColorHex = FolderHierarchyHelper.resolveEffectiveColorHex(hFolder, hierarchyById)
                                    val isPaused = FolderHierarchyHelper.isFolderEffectivelyPaused(folder.id, hierarchyById, todayEpochDay)

                                    LibraryFolderCard(
                                        folder = folder,
                                        deckCount = linkedDeckIds.size,
                                        totalCards = totalCards,
                                        duePercentage = duePct,
                                        deckPreviewColors = previewColors,
                                        onOpenFolder = { onOpenFolder(folder) },
                                        onStartFolderQuiz = { viewModel.startFolderSession(folder) },
                                        highlightedName = buildHighlightedText(
                                            text = folder.name,
                                            query = searchQuery,
                                            highlightBackground = highlightBg,
                                            highlightForeground = highlightFg
                                        ),
                                        showOverflowMenu = false,
                                        effectiveColorHex = effectiveColorHex,
                                        isEffectivelyPaused = isPaused
                                    )
                                }
                            }

                            // 2. DECKS SECTION (reuses LibraryDeckCard)
                            if (filteredDecks.isNotEmpty()) {
                                item(key = "header_decks") {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    SearchSectionLabel(
                                        title = "Decks",
                                        count = filteredDecks.size
                                    )
                                }
                                items(filteredDecks, key = { "search_deck_${it.id}" }) { deck ->
                                    val linkedFolderIds = deckToFolderIds[deck.id].orEmpty()
                                    val parentNames = linkedFolderIds.mapNotNull { folderNameMap[it] }
                                    val isPaused = FolderHierarchyHelper.isDeckEffectivelyPaused(
                                        deck = deck,
                                        linkedFolderIds = linkedFolderIds,
                                        foldersById = hierarchyById,
                                        todayEpochDay = todayEpochDay
                                    )
                                    LibraryDeckCard(
                                        deck = deck,
                                        cardCount = deckCardCounts[deck.id] ?: 0,
                                        duePercentage = deckProgressMap[deck.id]?.duePercentage,
                                        parentFolderNames = parentNames,
                                        onOpenDeck = { onOpenDeck(deck) },
                                        onStartQuiz = { viewModel.startDeckSession(deck) },
                                        highlightedName = buildHighlightedText(
                                            text = deck.name,
                                            query = searchQuery,
                                            highlightBackground = highlightBg,
                                            highlightForeground = highlightFg
                                        ),
                                        showOverflowMenu = false,
                                        isEffectivelyPaused = isPaused
                                    )
                                }
                            }

                            // 3. MATCHING QUESTIONS SECTION (Collapsible, collapsed by default)
                            if (filteredCards.isNotEmpty()) {
                                item(key = "header_cards_toggle") {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { isCardsExpanded = !isCardsExpanded }
                                            .testTag("matching_questions_toggle"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = palette.surfaceRaised,
                                        border = BorderStroke(1.dp, palette.outline)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.QuestionAnswer,
                                                        contentDescription = null,
                                                        tint = palette.onPrimaryContainer,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = "Matching Questions (${filteredCards.size})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ExpandMore,
                                                contentDescription = if (isCardsExpanded) "Collapse" else "Expand",
                                                tint = palette.accentText,
                                                modifier = Modifier.graphicsLayer {
                                                    rotationZ = chevronRotation
                                                }
                                            )
                                        }
                                    }
                                }

                                item(key = "matching_questions_content") {
                                    AnimatedVisibility(
                                        visible = isCardsExpanded,
                                        enter = if (reducedMotion) {
                                            fadeIn(ForgeMotion.reducedMotionTween())
                                        } else {
                                            expandVertically(ForgeMotion.snappySpring()) + fadeIn()
                                        },
                                        exit = if (reducedMotion) {
                                            fadeOut(ForgeMotion.reducedMotionTween())
                                        } else {
                                            shrinkVertically(ForgeMotion.snappySpring()) + fadeOut()
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            filteredCards.forEach { cardWithOptions ->
                                                val parentDeck = deckMap[cardWithOptions.card.deckId]
                                                val matchingOption = if (searchQuery.isNotBlank()) {
                                                    cardWithOptions.options.firstOrNull {
                                                        it.text.contains(searchQuery.trim(), ignoreCase = true)
                                                    }
                                                } else null

                                                if (parentDeck != null) {
                                                    ForgeTappableCard(
                                                        onClick = { onOpenDeck(parentDeck) },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("search_card_item_${cardWithOptions.card.id}"),
                                                        elevationLevel = ForgeElevationLevel.LEVEL_1
                                                    ) {
                                                        SearchQuestionCardBody(
                                                            question = cardWithOptions.card.question,
                                                            matchingOptionText = matchingOption?.text,
                                                            optionCount = cardWithOptions.options.size,
                                                            type = cardWithOptions.card.type,
                                                            parentDeckName = parentDeck.name,
                                                            searchQuery = searchQuery,
                                                            highlightBg = highlightBg,
                                                            highlightFg = highlightFg
                                                        )
                                                    }
                                                } else {
                                                    ForgeElevatedCard(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("search_card_item_${cardWithOptions.card.id}"),
                                                        elevationLevel = ForgeElevationLevel.LEVEL_1
                                                    ) {
                                                        SearchQuestionCardBody(
                                                            question = cardWithOptions.card.question,
                                                            matchingOptionText = matchingOption?.text,
                                                            optionCount = cardWithOptions.options.size,
                                                            type = cardWithOptions.card.type,
                                                            parentDeckName = null,
                                                            searchQuery = searchQuery,
                                                            highlightBg = highlightBg,
                                                            highlightFg = highlightFg
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "bottom_spacer") {
                                Spacer(modifier = Modifier.height(bottomClearance))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveFilterDialog) {
        SaveLibraryFilterDialog(
            onDismiss = { showSaveFilterDialog = false },
            onSave = { name ->
                viewModel.saveFilterGroup(
                    SavedFilterGroupEntity(
                        scope = SavedFilterGroupEntity.SCOPE_LIBRARY,
                        name = name,
                        folderId = selectedFolderFilterId,
                        tagFilters = selectedTagIds.joinToString(","),
                        matchAllTags = isAndMode,
                        dueOnly = dueOnlyFilter,
                        query = searchQuery.trim()
                    )
                )
                showSaveFilterDialog = false
            }
        )
    }
    }
}

@Composable
private fun SaveLibraryFilterDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    ForgeDialogShell(
        title = "Save Filter Group",
        subtitle = "Pin this library search & tag filter for one-tap review.",
        onDismissRequest = onDismiss,
        headerIconVector = Icons.Default.BookmarkAdd,
        confirmButton = {
            ForgeGradientButton(
                text = "Save",
                enabled = name.trim().isNotBlank(),
                onClick = { onSave(name.trim()) },
                testTag = "confirm_save_library_filter"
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
            placeholder = "e.g. Cardiology Due",
            inputTestTag = "save_library_filter_name_input"
        )
    }
}

@Composable
private fun SearchQuestionCardBody(
    question: String,
    matchingOptionText: String?,
    optionCount: Int,
    type: String,
    parentDeckName: String?,
    searchQuery: String,
    highlightBg: Color,
    highlightFg: Color
) {
    val palette = ForgeTheme.palette
    Column(modifier = Modifier.padding(14.dp)) {
        Text(
            text = buildHighlightedText(
                text = question,
                query = searchQuery,
                highlightBackground = highlightBg,
                highlightForeground = highlightFg
            ),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )
        if (matchingOptionText != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = buildAnnotatedString {
                    append("Option: ")
                    append(
                        buildHighlightedText(
                            text = matchingOptionText,
                            query = searchQuery,
                            highlightBackground = highlightBg,
                            highlightForeground = highlightFg
                        )
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "$optionCount options • ${type.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            if (parentDeckName != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.surfaceTinted,
                    border = BorderStroke(0.75.dp, palette.outline)
                ) {
                    Text(
                        text = parentDeckName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchSectionLabel(
    title: String,
    count: Int
) {
    val palette = ForgeTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = palette.accentText
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.primaryContainer
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun SearchModeSegmentedControl(
    isAndMode: Boolean,
    onModeSelected: (Boolean) -> Unit
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    val pillShape = RoundedCornerShape(ForgeTheme.radii.pill)
    val selectedIndex = if (isAndMode) 1 else 0

    BoxWithConstraints(
        modifier = Modifier
            .width(184.dp)
            .height(48.dp)
            .clip(pillShape)
            .background(palette.surfaceTinted)
            .border(1.dp, palette.outline, pillShape)
            .padding(3.dp)
    ) {
        val segmentWidth = maxWidth / 2
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
            label = "OrAndIndicatorOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(pillShape)
                .background(palette.accessibleHorizontalBrush)
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(false to "OR (Any)", true to "AND (All)").forEach { (andFlag, label) ->
                val isSelected = isAndMode == andFlag
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) palette.onGradient else palette.textSecondary,
                    animationSpec = ForgeMotion.snappySpring(),
                    label = "OrAndTextColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (isAndMode != andFlag) {
                                ForgeHaptics.tick(view)
                                onModeSelected(andFlag)
                            }
                        }
                        .testTag(if (andFlag) "mode_and_button" else "mode_or_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedSearchTagChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = ForgeTheme.palette
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    val shape = RoundedCornerShape(ForgeTheme.radii.pill)

    val textColor by animateColorAsState(
        targetValue = if (selected) palette.onGradient else palette.textSecondary,
        animationSpec = ForgeMotion.snappySpring(),
        label = "SearchTagTextColor"
    )

    val chipBackground = if (selected) {
        palette.accessibleLinearBrush
    } else {
        Brush.linearGradient(listOf(palette.surfaceRaised, palette.surfaceRaised))
    }

    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .forgePressFeedback(
                onClick = {
                    ForgeHaptics.tick(view)
                    onClick()
                }
            )
            .clip(shape)
            .background(chipBackground)
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else palette.outline,
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(
                visible = selected,
                enter = if (reducedMotion) {
                    fadeIn(ForgeMotion.reducedMotionTween())
                } else {
                    expandHorizontally() + scaleIn(ForgeMotion.bouncySpring()) + fadeIn()
                },
                exit = if (reducedMotion) {
                    fadeOut(ForgeMotion.reducedMotionTween())
                } else {
                    shrinkHorizontally() + scaleOut() + fadeOut()
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = palette.onGradient,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Case-insensitive substring highlighter for search result matches.
 */
internal fun buildHighlightedText(
    text: String,
    query: String,
    highlightBackground: Color,
    highlightForeground: Color
): AnnotatedString {
    val needle = query.trim()
    if (needle.isEmpty()) return AnnotatedString(text)

    val lowerText = text.lowercase()
    val lowerNeedle = needle.lowercase()
    return buildAnnotatedString {
        var cursor = 0
        var matchIndex = lowerText.indexOf(lowerNeedle, cursor)
        while (matchIndex >= 0) {
            if (matchIndex > cursor) {
                append(text.substring(cursor, matchIndex))
            }
            pushStyle(
                SpanStyle(
                    background = highlightBackground,
                    color = highlightForeground,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            append(text.substring(matchIndex, matchIndex + lowerNeedle.length))
            pop()
            cursor = matchIndex + lowerNeedle.length
            matchIndex = lowerText.indexOf(lowerNeedle, cursor)
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}
