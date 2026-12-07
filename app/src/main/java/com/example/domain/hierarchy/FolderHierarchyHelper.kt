package com.example.domain.hierarchy

import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import com.example.data.local.entities.StationEntity
import com.example.data.local.entities.StationFolderEntity
import com.example.data.local.models.CardWithOptions
import com.example.data.local.models.StationWithConcepts

data class HierarchyFolder(
    val id: Long,
    val name: String,
    val colorHex: String,
    val parentId: Long?,
    val inheritParentColor: Boolean,
    val isPaused: Boolean,
    val resumeOnEpochDay: Long?,
    val examDateEpochDay: Long?
)

fun FolderEntity.toHierarchyFolder(): HierarchyFolder = HierarchyFolder(
    id = id,
    name = name,
    colorHex = colorHex,
    parentId = parentId,
    inheritParentColor = inheritParentColor,
    isPaused = isPaused,
    resumeOnEpochDay = resumeOnEpochDay,
    examDateEpochDay = examDateEpochDay
)

fun StationFolderEntity.toHierarchyFolder(): HierarchyFolder = HierarchyFolder(
    id = id,
    name = name,
    colorHex = colorHex,
    parentId = parentId,
    inheritParentColor = inheritParentColor,
    isPaused = isPaused,
    resumeOnEpochDay = resumeOnEpochDay,
    examDateEpochDay = examDateEpochDay
)

data class FolderRollupStats(
    val directSubfoldersCount: Int = 0,
    val directDecksCount: Int = 0,
    val recursiveDecksCount: Int = 0,
    val recursiveTotalCards: Int = 0,
    val recursiveDueCards: Int = 0,
    val recursivePausedDecksCount: Int = 0
)

data class StationFolderRollupStats(
    val directSubfoldersCount: Int = 0,
    val directStationsCount: Int = 0,
    val recursiveStationsCount: Int = 0,
    val recursiveDueStationsCount: Int = 0,
    val recursivePausedStationsCount: Int = 0
)

object FolderHierarchyHelper {
    const val MAX_DEPTH = 4

    fun byId(folders: List<HierarchyFolder>): Map<Long, HierarchyFolder> =
        folders.associateBy { it.id }

    fun sanitizedParentId(
        folderId: Long,
        rawParentId: Long?,
        foldersById: Map<Long, HierarchyFolder>
    ): Long? {
        if (rawParentId == null || rawParentId == folderId || !foldersById.containsKey(rawParentId)) {
            return null
        }
        // Detect cycles from rawParentId upward
        val visited = mutableSetOf(folderId)
        var cursor: Long? = rawParentId
        var steps = 0
        while (cursor != null && steps < 64) {
            if (!visited.add(cursor)) {
                return null
            }
            cursor = foldersById[cursor]?.parentId
            steps++
        }
        return if (steps >= 64) null else rawParentId
    }

    fun childrenMap(foldersById: Map<Long, HierarchyFolder>): Map<Long?, List<HierarchyFolder>> {
        val map = LinkedHashMap<Long?, MutableList<HierarchyFolder>>()
        foldersById.values.forEach { folder ->
            val safeParent = sanitizedParentId(folder.id, folder.parentId, foldersById)
            map.getOrPut(safeParent) { mutableListOf() }.add(folder)
        }
        return map
    }

    fun depthOf(folderId: Long, foldersById: Map<Long, HierarchyFolder>): Int {
        var depth = 0
        val visited = mutableSetOf<Long>()
        var cursor: Long? = folderId
        while (cursor != null && visited.add(cursor) && depth < 64) {
            val node = foldersById[cursor] ?: break
            depth++
            val next = node.parentId
            cursor = if (next != null && foldersById.containsKey(next)) next else null
        }
        return depth.coerceAtLeast(1)
    }

    fun maxSubtreeDepthBelow(
        folderId: Long,
        childrenByParent: Map<Long?, List<HierarchyFolder>>,
        visited: MutableSet<Long> = mutableSetOf()
    ): Int {
        if (!visited.add(folderId)) return 0
        val children = childrenByParent[folderId].orEmpty()
        if (children.isEmpty()) return 0
        var maxChild = 0
        for (child in children) {
            maxChild = maxOf(maxChild, 1 + maxSubtreeDepthBelow(child.id, childrenByParent, visited))
        }
        return maxChild
    }

    fun canCreateChildIn(parentFolderId: Long?, foldersById: Map<Long, HierarchyFolder>): Boolean {
        if (parentFolderId == null) return true
        if (!foldersById.containsKey(parentFolderId)) return true
        return depthOf(parentFolderId, foldersById) < MAX_DEPTH
    }

    fun ancestorsOf(folderId: Long, foldersById: Map<Long, HierarchyFolder>): List<HierarchyFolder> {
        val chain = mutableListOf<HierarchyFolder>()
        val visited = mutableSetOf(folderId)
        var cursor = foldersById[folderId]?.parentId
        var steps = 0
        while (cursor != null && visited.add(cursor) && steps < 64) {
            val node = foldersById[cursor] ?: break
            chain.add(node)
            cursor = node.parentId
            steps++
        }
        return chain.reversed()
    }

    fun pathSegments(folderId: Long, foldersById: Map<Long, HierarchyFolder>): List<HierarchyFolder> {
        val current = foldersById[folderId] ?: return emptyList()
        return ancestorsOf(folderId, foldersById) + current
    }

    fun pathString(folderId: Long?, foldersById: Map<Long, HierarchyFolder>): String {
        if (folderId == null) return ""
        return pathSegments(folderId, foldersById).joinToString("/") { it.name.trim() }
    }

    fun topLevelAncestor(folderId: Long, foldersById: Map<Long, HierarchyFolder>): HierarchyFolder? {
        val segs = pathSegments(folderId, foldersById)
        return segs.firstOrNull()
    }

    fun descendantsAndSelf(
        folderId: Long,
        childrenByParent: Map<Long?, List<HierarchyFolder>>
    ): Set<Long> {
        val result = linkedSetOf<Long>()
        val queue = ArrayDeque<Long>()
        queue.add(folderId)
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            if (!result.add(id)) continue
            childrenByParent[id].orEmpty().forEach { child ->
                queue.add(child.id)
            }
        }
        return result
    }

    fun wouldCreateCycle(
        folderId: Long,
        newParentId: Long?,
        foldersById: Map<Long, HierarchyFolder>
    ): Boolean {
        if (newParentId == null) return false
        if (newParentId == folderId) return true
        val visited = mutableSetOf<Long>()
        var cursor: Long? = newParentId
        var steps = 0
        while (cursor != null && visited.add(cursor) && steps < 64) {
            if (cursor == folderId) return true
            cursor = foldersById[cursor]?.parentId
            steps++
        }
        return false
    }

    fun canMoveFolder(
        folderId: Long,
        newParentId: Long?,
        foldersById: Map<Long, HierarchyFolder>
    ): Boolean {
        if (wouldCreateCycle(folderId, newParentId, foldersById)) return false
        val newDepth = if (newParentId == null) 1 else depthOf(newParentId, foldersById) + 1
        val children = childrenMap(foldersById)
        val subtreeHeight = maxSubtreeDepthBelow(folderId, children)
        return newDepth + subtreeHeight <= MAX_DEPTH
    }

    fun resolveEffectiveColorHex(
        folder: HierarchyFolder,
        foldersById: Map<Long, HierarchyFolder>
    ): String {
        var current: HierarchyFolder = folder
        val visited = mutableSetOf(folder.id)
        var steps = 0
        while (current.inheritParentColor && current.parentId != null && steps < 64) {
            val parent = foldersById[current.parentId] ?: break
            if (!visited.add(parent.id)) break
            current = parent
            steps++
        }
        return current.colorHex
    }

    fun isSelfPausedAt(
        isPaused: Boolean,
        resumeOnEpochDay: Long?,
        todayEpochDay: Long
    ): Boolean {
        if (!isPaused) return false
        return resumeOnEpochDay == null || resumeOnEpochDay > todayEpochDay
    }

    fun isFolderEffectivelyPaused(
        folderId: Long?,
        foldersById: Map<Long, HierarchyFolder>,
        todayEpochDay: Long
    ): Boolean {
        if (folderId == null) return false
        val visited = mutableSetOf<Long>()
        var cursor: Long? = folderId
        var steps = 0
        while (cursor != null && visited.add(cursor) && steps < 64) {
            val folder = foldersById[cursor] ?: break
            if (isSelfPausedAt(folder.isPaused, folder.resumeOnEpochDay, todayEpochDay)) {
                return true
            }
            cursor = folder.parentId
            steps++
        }
        return false
    }

    fun isDeckEffectivelyPaused(
        deck: DeckEntity,
        linkedFolderIds: List<Long>,
        foldersById: Map<Long, HierarchyFolder>,
        todayEpochDay: Long
    ): Boolean {
        if (isSelfPausedAt(deck.isPaused, deck.resumeOnEpochDay, todayEpochDay)) {
            return true
        }
        val validFolders = linkedFolderIds.filter { foldersById.containsKey(it) }
        if (validFolders.isEmpty()) return false
        return validFolders.all { isFolderEffectivelyPaused(it, foldersById, todayEpochDay) }
    }

    fun isStationEffectivelyPaused(
        station: StationEntity,
        stationFoldersById: Map<Long, HierarchyFolder>,
        todayEpochDay: Long
    ): Boolean {
        if (isSelfPausedAt(station.isPaused, station.resumeOnEpochDay, todayEpochDay)) {
            return true
        }
        return isFolderEffectivelyPaused(station.folderId, stationFoldersById, todayEpochDay)
    }

    fun hasUpcomingExamBoost(
        topFolder: HierarchyFolder?,
        todayEpochDay: Long,
        windowDays: Long = 14L
    ): Boolean {
        val examDay = topFolder?.examDateEpochDay ?: return false
        return examDay in todayEpochDay..(todayEpochDay + windowDays)
    }

    /**
     * Parses a folder path like "Medicine/Cardiology" into clean segments capped at [remainingDepthBudget].
     */
    fun parseFolderPathSegments(rawPath: String, maxAllowedSegments: Int = MAX_DEPTH): List<String> {
        if (rawPath.isBlank() || maxAllowedSegments <= 0) return emptyList()
        return rawPath.split("/", "\\", ">")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(maxAllowedSegments)
    }
}

class FolderRollupCache {
    private var foldersById: Map<Long, HierarchyFolder> = emptyMap()
    private var childrenByParent: Map<Long?, List<HierarchyFolder>> = emptyMap()
    private var directDecksByFolder: Map<Long, Set<Long>> = emptyMap()
    private var pausedDecksById: Set<Long> = emptySet()
    private var totalCardsByDeck: Map<Long, Int> = emptyMap()
    private var dueCardsByDeck: Map<Long, Int> = emptyMap()
    private val cache = mutableMapOf<Long, FolderRollupStats>()

    fun rebuildAll(
        folders: List<HierarchyFolder>,
        decks: List<DeckEntity>,
        crossRefs: List<FolderDeckCrossRef>,
        allCards: List<CardWithOptions>,
        nowMillis: Long,
        rolloverHour: Int,
        todayEpochDay: Long
    ) {
        foldersById = FolderHierarchyHelper.byId(folders)
        childrenByParent = FolderHierarchyHelper.childrenMap(foldersById)

        val folderIdsByDeck = crossRefs.groupBy({ it.deckId }, { it.folderId })
        pausedDecksById = decks.filter { deck ->
            FolderHierarchyHelper.isDeckEffectivelyPaused(
                deck = deck,
                linkedFolderIds = folderIdsByDeck[deck.id].orEmpty(),
                foldersById = foldersById,
                todayEpochDay = todayEpochDay
            )
        }.map { it.id }.toSet()

        val validDeckIds = decks.map { it.id }.toSet()
        directDecksByFolder = crossRefs
            .filter { it.deckId in validDeckIds && foldersById.containsKey(it.folderId) }
            .groupBy({ it.folderId }, { it.deckId })
            .mapValues { (_, list) -> list.toSet() }

        val totals = HashMap<Long, Int>(decks.size)
        val dues = HashMap<Long, Int>(decks.size)
        for (cwo in allCards) {
            val deckId = cwo.card.deckId
            totals[deckId] = (totals[deckId] ?: 0) + 1
            if (!cwo.card.isSuspended && cwo.isDueAt(nowMillis, rolloverHour)) {
                dues[deckId] = (dues[deckId] ?: 0) + 1
            }
        }
        totalCardsByDeck = totals
        dueCardsByDeck = dues

        cache.clear()
        val postOrder = mutableListOf<Long>()
        val visited = mutableSetOf<Long>()
        fun dfs(folderId: Long) {
            if (!visited.add(folderId)) return
            childrenByParent[folderId].orEmpty().forEach { dfs(it.id) }
            postOrder.add(folderId)
        }
        foldersById.keys.forEach { dfs(it) }
        postOrder.forEach { recomputeSingleNode(it) }
    }

    fun recomputeBranch(folderId: Long) {
        var cursor: Long? = folderId
        val visited = mutableSetOf<Long>()
        while (cursor != null && visited.add(cursor) && foldersById.containsKey(cursor)) {
            recomputeSingleNode(cursor)
            cursor = foldersById[cursor]?.parentId
        }
    }

    fun statsFor(folderId: Long): FolderRollupStats = cache[folderId] ?: FolderRollupStats()

    fun snapshot(): Map<Long, FolderRollupStats> = cache.toMap()

    private fun recomputeSingleNode(folderId: Long) {
        val descendantFolders = FolderHierarchyHelper.descendantsAndSelf(folderId, childrenByParent)
        val deckUnion = LinkedHashSet<Long>()
        descendantFolders.forEach { fid ->
            directDecksByFolder[fid]?.let { deckUnion.addAll(it) }
        }
        val directChildren = childrenByParent[folderId].orEmpty().size
        val directDecks = directDecksByFolder[folderId]?.size ?: 0
        var totalCards = 0
        var dueCards = 0
        var pausedDecks = 0
        deckUnion.forEach { did ->
            totalCards += totalCardsByDeck[did] ?: 0
            if (did in pausedDecksById) {
                pausedDecks++
            } else {
                dueCards += dueCardsByDeck[did] ?: 0
            }
        }
        cache[folderId] = FolderRollupStats(
            directSubfoldersCount = directChildren,
            directDecksCount = directDecks,
            recursiveDecksCount = deckUnion.size,
            recursiveTotalCards = totalCards,
            recursiveDueCards = dueCards,
            recursivePausedDecksCount = pausedDecks
        )
    }
}

class StationFolderRollupCache {
    private val cache = mutableMapOf<Long, StationFolderRollupStats>()

    fun rebuildAll(
        folders: List<StationFolderEntity>,
        stations: List<StationWithConcepts>,
        nowMillis: Long,
        rolloverHour: Int,
        todayEpochDay: Long
    ) {
        val hFolders = folders.map { it.toHierarchyFolder() }
        val foldersById = FolderHierarchyHelper.byId(hFolders)
        val childrenByParent = FolderHierarchyHelper.childrenMap(foldersById)
        val directByFolder = stations.filter { it.station.folderId != null }
            .groupBy { it.station.folderId!! }

        cache.clear()
        for (folder in hFolders) {
            val descendants = FolderHierarchyHelper.descendantsAndSelf(folder.id, childrenByParent)
            val allInSubtree = descendants.flatMap { directByFolder[it].orEmpty() }
            val directStations = directByFolder[folder.id].orEmpty()
            var pausedCount = 0
            var dueCount = 0
            for (swc in allInSubtree) {
                val isPaused = FolderHierarchyHelper.isStationEffectivelyPaused(
                    station = swc.station,
                    stationFoldersById = foldersById,
                    todayEpochDay = todayEpochDay
                )
                if (isPaused) {
                    pausedCount++
                } else if (swc.isDueAt(nowMillis, rolloverHour)) {
                    dueCount++
                }
            }
            cache[folder.id] = StationFolderRollupStats(
                directSubfoldersCount = childrenByParent[folder.id].orEmpty().size,
                directStationsCount = directStations.size,
                recursiveStationsCount = allInSubtree.size,
                recursiveDueStationsCount = dueCount,
                recursivePausedStationsCount = pausedCount
            )
        }
    }

    fun statsFor(folderId: Long): StationFolderRollupStats =
        cache[folderId] ?: StationFolderRollupStats()

    fun snapshot(): Map<Long, StationFolderRollupStats> = cache.toMap()
}
