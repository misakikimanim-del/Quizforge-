package com.example.domain.station

import com.example.data.local.entities.StationAttemptEntity
import com.example.data.local.models.StationWithConcepts
import org.json.JSONArray
import org.json.JSONObject

data class SectionPerformanceStat(
    val sectionName: String,
    val averagePercent: Int,
    val sampleCount: Int
)

data class RepeatMissStat(
    val caseId: String,
    val conceptId: String,
    val conceptTitle: String,
    val stationTitle: String,
    val section: String,
    val isCritical: Boolean,
    val missCount: Int
)

data class StationAnalyticsSummary(
    val totalAttempts: Int,
    val hasEnoughForTrend: Boolean,
    val sectionPerformances: List<SectionPerformanceStat>,
    val repeatMisses: List<RepeatMissStat>,
    val chronologicalScores: List<StationAttemptEntity>
)

object StationStatsCalculator {

    fun encodeStringMap(map: Map<String, String>): String {
        return JSONObject().apply {
            map.forEach { (k, v) -> put(k, v) }
        }.toString()
    }

    fun decodeStringMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = obj.optString(key, "")
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun encodeIntMap(map: Map<String, Int>): String {
        return JSONObject().apply {
            map.forEach { (k, v) -> put(k, v) }
        }.toString()
    }

    fun decodeIntMap(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = obj.optInt(key, 0)
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun encodeStringList(list: List<String>): String {
        return JSONArray().apply {
            list.forEach { put(it) }
        }.toString()
    }

    fun decodeStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun computeAnalytics(
        stations: List<StationWithConcepts>,
        attempts: List<StationAttemptEntity>
    ): StationAnalyticsSummary {
        val conceptLookup = stations.flatMap { swc ->
            swc.concepts.map { (swc.station.caseId to it.conceptId) to (swc.station.title to it) }
        }.toMap()

        val sectionTotals = linkedMapOf<String, Pair<Int, Int>>() // sum, count
        val missCounts = mutableMapOf<Pair<String, String>, Int>()

        for (attempt in attempts) {
            val secScores = decodeIntMap(attempt.sectionScoresJson)
            secScores.forEach { (sec, pct) ->
                val prev = sectionTotals[sec] ?: (0 to 0)
                sectionTotals[sec] = (prev.first + pct) to (prev.second + 1)
            }

            val missedIds = decodeStringList(attempt.confirmedMissedIdsJson)
            missedIds.forEach { cid ->
                val key = attempt.caseId to cid
                missCounts[key] = (missCounts[key] ?: 0) + 1
            }
        }

        val sectionPerfs = sectionTotals.map { (sec, pair) ->
            SectionPerformanceStat(
                sectionName = sec,
                averagePercent = if (pair.second > 0) pair.first / pair.second else 0,
                sampleCount = pair.second
            )
        }.sortedBy { it.averagePercent }

        val repeatMisses = missCounts.entries.mapNotNull { (key, count) ->
            val info = conceptLookup[key] ?: return@mapNotNull null
            RepeatMissStat(
                caseId = key.first,
                conceptId = key.second,
                conceptTitle = info.second.concept,
                stationTitle = info.first,
                section = info.second.section,
                isCritical = info.second.critical,
                missCount = count
            )
        }.sortedWith(compareByDescending<RepeatMissStat> { it.missCount }.thenByDescending { it.isCritical })

        return StationAnalyticsSummary(
            totalAttempts = attempts.size,
            hasEnoughForTrend = attempts.size >= 3,
            sectionPerformances = sectionPerfs,
            repeatMisses = repeatMisses,
            chronologicalScores = attempts.sortedBy { it.completedAt }
        )
    }

    /**
     * Selects the next station due for review, rotating sibling variants within the same topicGroup
     * so repeated encounters show different phrasings or complications when available.
     * Excludes paused stations and stations inside paused station folders.
     */
    fun pickNextDueStation(
        stations: List<StationWithConcepts>,
        lastCompletedCaseId: String? = null,
        nowMillis: Long = System.currentTimeMillis(),
        rolloverHour: Int = 4,
        stationFoldersById: Map<Long, com.example.domain.hierarchy.HierarchyFolder> = emptyMap(),
        todayEpochDay: Long = nowMillis / (24L * 60 * 60 * 1000L)
    ): StationWithConcepts? {
        val activeStations = stations.filter { swc ->
            !com.example.domain.hierarchy.FolderHierarchyHelper.isStationEffectivelyPaused(
                station = swc.station,
                stationFoldersById = stationFoldersById,
                todayEpochDay = todayEpochDay
            )
        }
        if (activeStations.isEmpty()) return null
        val due = activeStations.filter { it.isDueAt(nowMillis, rolloverHour) }
        val pool = due.ifEmpty { activeStations }

        val lastStation = lastCompletedCaseId?.let { id -> activeStations.firstOrNull { it.station.caseId == id } }
        val rotatedPool = if (lastStation != null && pool.size > 1) {
            // Prefer due sibling in same topicGroup with different caseId, otherwise any different due station
            val siblingDifferent = pool.filter {
                it.station.caseId != lastStation.station.caseId &&
                    it.station.topicGroup.isNotBlank() &&
                    it.station.topicGroup == lastStation.station.topicGroup
            }
            if (siblingDifferent.isNotEmpty()) {
                siblingDifferent
            } else {
                pool.filter { it.station.caseId != lastStation.station.caseId }.ifEmpty { pool }
            }
        } else {
            pool
        }

        return rotatedPool.sortedWith(
            compareBy<StationWithConcepts> { it.station.lastReview ?: 0L }
                .thenBy { it.station.dueStudyDay }
                .thenBy { it.station.level }
        ).firstOrNull()
    }
}
