package com.example.domain.station

import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationEntity
import com.example.domain.csv.CsvImporter

import com.example.data.local.entities.StationFolderEntity
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.toHierarchyFolder

enum class CsvIssueSeverity { ERROR, WARNING }

data class StationCsvIssue(
    val fileLabel: String,
    val rowNumber: Int,
    val severity: CsvIssueSeverity,
    val message: String
)

data class StationCsvImportReport(
    val stationsImported: Int,
    val stationsUpdated: Int,
    val conceptsImported: Int,
    val issues: List<StationCsvIssue>,
    val parsedStations: List<StationEntity>,
    val parsedConcepts: List<StationConceptEntity>,
    val folderPathByCaseId: Map<String, String> = emptyMap()
)

data class StationCsvRawFile(
    val uriString: String,
    val filename: String,
    val content: String?,
    val readError: String? = null
)

data class StationCsvFileStatus(
    val filename: String,
    val roleLabel: String,
    val rowsAccepted: Int,
    val errorCount: Int,
    val fileError: String?
)

data class StationCsvMultiPreview(
    val destinationFolderId: Long?,
    val fileStatuses: List<StationCsvFileStatus>,
    val combinedReport: StationCsvImportReport,
    val newSubFoldersCount: Int,
    val mergedStationsCsv: String?,
    val mergedConceptsCsv: String?
)

object StationCsvParser {

    private val REQUIRED_STATION_COLS = listOf(
        "case_id", "title", "station_type", "level", "stem",
        "candidate_instructions", "time_limit_min", "model_answer"
    )

    private val REQUIRED_CONCEPT_COLS = listOf(
        "case_id", "concept_id", "seq", "section", "concept"
    )

    fun parseCsvPair(
        stationsCsv: String?,
        conceptsCsv: String?,
        existingCaseIds: Set<String> = emptySet(),
        existingStationModelAnswers: Map<String, String> = emptyMap(),
        existingCardTexts: List<String> = emptyList()
    ): StationCsvImportReport {
        val issues = mutableListOf<StationCsvIssue>()
        val validStations = mutableListOf<StationEntity>()
        val seenCaseIds = mutableSetOf<String>()
        val modelAnswerByCaseId = existingStationModelAnswers.toMutableMap()
        val folderPathByCaseId = linkedMapOf<String, String>()

        if (!stationsCsv.isNullOrBlank()) {
            val rows = CsvImporter.parseCsvRows(stationsCsv).filter { row -> row.any { it.isNotBlank() } }
            if (rows.isEmpty()) {
                issues.add(StationCsvIssue("stations.csv", 0, CsvIssueSeverity.ERROR, "stations.csv is empty."))
            } else {
                val headers = rows.first().map { it.trim().lowercase() }
                val colMap = headers.withIndex().associate { (idx, name) -> name to idx }
                val missing = REQUIRED_STATION_COLS.filter { it !in colMap }
                if (missing.isNotEmpty()) {
                    issues.add(
                        StationCsvIssue(
                            "stations.csv",
                            1,
                            CsvIssueSeverity.ERROR,
                            "Missing required columns: ${missing.joinToString(", ")}"
                        )
                    )
                } else {
                    for (i in 1 until rows.size) {
                        val rowNum = i + 1
                        val row = rows[i]
                        fun cell(name: String): String =
                            colMap[name]?.let { idx -> row.getOrNull(idx)?.trim().orEmpty() }.orEmpty()

                        val caseId = cell("case_id")
                        if (caseId.isBlank()) {
                            issues.add(StationCsvIssue("stations.csv", rowNum, CsvIssueSeverity.ERROR, "Blank case_id."))
                            continue
                        }
                        if (!seenCaseIds.add(caseId)) {
                            issues.add(StationCsvIssue("stations.csv", rowNum, CsvIssueSeverity.ERROR, "Duplicate case_id '$caseId'."))
                            continue
                        }
                        val title = cell("title")
                        val stem = cell("stem")
                        val modelAnswer = cell("model_answer")
                        if (title.isBlank() || stem.isBlank() || modelAnswer.isBlank()) {
                            issues.add(StationCsvIssue("stations.csv", rowNum, CsvIssueSeverity.ERROR, "title, stem, and model_answer must not be blank for '$caseId'."))
                            continue
                        }

                        val rawType = cell("station_type")
                        val validTypeMatch = StationType.entries.firstOrNull {
                            it.id.equals(rawType, ignoreCase = true) || it.label.equals(rawType, ignoreCase = true)
                        }
                        if (validTypeMatch == null) {
                            issues.add(StationCsvIssue("stations.csv", rowNum, CsvIssueSeverity.WARNING, "Unknown station_type '$rawType' on '$caseId'; defaulted to Emergency."))
                        }

                        val level = cell("level").toIntOrNull()
                        if (level == null || level !in 1..4) {
                            issues.add(StationCsvIssue("stations.csv", rowNum, CsvIssueSeverity.ERROR, "Invalid level '${cell("level")}' on '$caseId' (must be 1..4)."))
                            continue
                        }

                        val timeLimit = cell("time_limit_min").toIntOrNull()?.coerceIn(1, 20) ?: 5
                        val verifiedRaw = cell("verified").lowercase()
                        val verified = verifiedRaw.isBlank() || verifiedRaw == "true" || verifiedRaw == "1" || verifiedRaw == "yes"
                        val twistText = cell("twist_text").takeIf { it.isNotBlank() }
                        val twistTime = cell("twist_time_sec").toIntOrNull()?.coerceIn(30, 600) ?: 150
                        val guidedHint = cell("guided_hint").takeIf { it.isNotBlank() }
                        val folderPath = cell("folder").takeIf { it.isNotBlank() }
                        val normalizedTags = normalizeTags(cell("tags"))
                        val topicGroup = cell("topic_group").ifBlank {
                            folderPath?.substringAfterLast('/')?.trim()?.ifBlank { null }
                                ?: validTypeMatch?.label
                                ?: "General"
                        }

                        if (folderPath != null) {
                            folderPathByCaseId[caseId] = folderPath
                        }

                        val entity = StationEntity(
                            caseId = caseId,
                            title = title,
                            stationType = validTypeMatch?.id ?: StationType.EMERGENCY.id,
                            level = level,
                            topicGroup = topicGroup,
                            stem = stem,
                            candidateInstructions = cell("candidate_instructions").ifBlank { "Assess and manage this station systematically." },
                            timeLimitMin = timeLimit,
                            modelAnswer = modelAnswer,
                            source = cell("source"),
                            verified = verified,
                            twistText = twistText,
                            twistTimeSec = twistTime,
                            guidedHint = guidedHint,
                            tags = normalizedTags
                        )
                        validStations.add(entity)
                        modelAnswerByCaseId[caseId] = modelAnswer
                    }
                }
            }
        }

        val validConcepts = mutableListOf<StationConceptEntity>()
        val knownCaseIds = existingCaseIds + seenCaseIds
        val seenConceptKeys = mutableSetOf<Pair<String, String>>()

        if (!conceptsCsv.isNullOrBlank()) {
            val rows = CsvImporter.parseCsvRows(conceptsCsv).filter { row -> row.any { it.isNotBlank() } }
            if (rows.isEmpty()) {
                issues.add(StationCsvIssue("station_concepts.csv", 0, CsvIssueSeverity.ERROR, "station_concepts.csv is empty."))
            } else {
                val headers = rows.first().map { it.trim().lowercase() }
                val colMap = headers.withIndex().associate { (idx, name) -> name to idx }
                val missing = REQUIRED_CONCEPT_COLS.filter { it !in colMap }
                if (missing.isNotEmpty()) {
                    issues.add(
                        StationCsvIssue(
                            "station_concepts.csv",
                            1,
                            CsvIssueSeverity.ERROR,
                            "Missing required columns: ${missing.joinToString(", ")}"
                        )
                    )
                } else {
                    for (i in 1 until rows.size) {
                        val rowNum = i + 1
                        val row = rows[i]
                        fun cell(name: String): String =
                            colMap[name]?.let { idx -> row.getOrNull(idx)?.trim().orEmpty() }.orEmpty()

                        val caseId = cell("case_id")
                        val conceptId = cell("concept_id")
                        val conceptText = cell("concept")
                        if (caseId.isBlank() || conceptId.isBlank() || conceptText.isBlank()) {
                            issues.add(StationCsvIssue("station_concepts.csv", rowNum, CsvIssueSeverity.ERROR, "case_id, concept_id, and concept are required."))
                            continue
                        }
                        if (caseId !in knownCaseIds) {
                            issues.add(StationCsvIssue("station_concepts.csv", rowNum, CsvIssueSeverity.ERROR, "Concept '$conceptId' references unknown case_id '$caseId'."))
                            continue
                        }
                        val key = caseId to conceptId
                        if (!seenConceptKeys.add(key)) {
                            issues.add(StationCsvIssue("station_concepts.csv", rowNum, CsvIssueSeverity.ERROR, "Duplicate concept_id '$conceptId' for case '$caseId'."))
                            continue
                        }

                        val seq = cell("seq").toIntOrNull() ?: i
                        val section = cell("section").ifBlank { "Assess" }
                        val synonyms = cell("synonyms")
                        val critical = cell("critical").lowercase().let { it == "true" || it == "1" || it == "yes" }
                        val negationProne = cell("negation_prone").lowercase().let { it == "true" || it == "1" || it == "yes" }
                        val value = cell("value")
                        val whyItMatters = cell("why_it_matters")
                        val commonMistake = cell("common_mistake")
                        val alternatives = cell("alternatives")
                        val linkedNodeId = cell("linked_node_id")

                        val conceptEntity = StationConceptEntity(
                            caseId = caseId,
                            conceptId = conceptId,
                            seq = seq,
                            section = section,
                            concept = conceptText,
                            synonyms = synonyms,
                            critical = critical,
                            negationProne = negationProne,
                            value = value,
                            whyItMatters = whyItMatters,
                            commonMistake = commonMistake,
                            alternatives = alternatives,
                            linkedNodeId = linkedNodeId
                        )

                        // Validate concept or synonym coverage in model_answer
                        val modelAns = modelAnswerByCaseId[caseId].orEmpty()
                        if (modelAns.isNotBlank()) {
                            val matchCheck = StationMatcher.analyze(
                                concepts = listOf(conceptEntity),
                                sectionAnswers = mapOf(section to modelAns)
                            )
                            val hit = matchCheck.conceptResults.firstOrNull()?.suggestedState
                            if (hit == ConceptMatchState.NOT_FOUND) {
                                issues.add(
                                    StationCsvIssue(
                                        "station_concepts.csv",
                                        rowNum,
                                        CsvIssueSeverity.WARNING,
                                        "Concept '$conceptText' ($conceptId) not directly matched in '$caseId' model_answer."
                                    )
                                )
                            }
                        }

                        // Validate linked_node_id against existing card texts if provided
                        if (linkedNodeId.isNotBlank() && existingCardTexts.isNotEmpty()) {
                            val linkMatched = existingCardTexts.any { q ->
                                q.contains(linkedNodeId, ignoreCase = true)
                            }
                            if (!linkMatched) {
                                issues.add(
                                    StationCsvIssue(
                                        "station_concepts.csv",
                                        rowNum,
                                        CsvIssueSeverity.WARNING,
                                        "linked_node_id '$linkedNodeId' on '$conceptId' did not match an existing card."
                                    )
                                )
                            }
                        }

                        validConcepts.add(conceptEntity)
                    }
                }
            }
        }

        val updatedCount = validStations.count { it.caseId in existingCaseIds }
        val newCount = validStations.size - updatedCount

        return StationCsvImportReport(
            stationsImported = newCount,
            stationsUpdated = updatedCount,
            conceptsImported = validConcepts.size,
            issues = issues,
            parsedStations = validStations,
            parsedConcepts = validConcepts,
            folderPathByCaseId = folderPathByCaseId
        )
    }

    fun normalizeTags(raw: String): String {
        if (raw.isBlank()) return ""
        return parseTagList(raw).joinToString(", ")
    }

    fun parseTagList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.split(",", ";", "|")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    fun analyzeStationCsvFiles(
        rawFiles: List<StationCsvRawFile>,
        destinationFolderId: Long?,
        existingFolders: List<StationFolderEntity>,
        existingStations: List<StationEntity>,
        existingCardTexts: List<String> = emptyList()
    ): StationCsvMultiPreview {
        val fileStatuses = mutableListOf<StationCsvFileStatus>()
        val stationFiles = mutableListOf<String>()
        val conceptFiles = mutableListOf<String>()
        val standaloneIssues = mutableListOf<StationCsvIssue>()

        for (raw in rawFiles) {
            if (raw.readError != null || raw.content == null) {
                fileStatuses.add(
                    StationCsvFileStatus(
                        filename = raw.filename,
                        roleLabel = "Unreadable",
                        rowsAccepted = 0,
                        errorCount = 1,
                        fileError = raw.readError ?: "Could not read file."
                    )
                )
                standaloneIssues.add(
                    StationCsvIssue(raw.filename, 0, CsvIssueSeverity.ERROR, raw.readError ?: "Could not read file.")
                )
                continue
            }
            when {
                looksLikeConceptsCsv(raw.content) -> {
                    conceptFiles.add(raw.content)
                    fileStatuses.add(
                        StationCsvFileStatus(
                            filename = raw.filename,
                            roleLabel = "Concepts CSV",
                            rowsAccepted = (CsvImporter.parseCsvRows(raw.content).size - 1).coerceAtLeast(0),
                            errorCount = 0,
                            fileError = null
                        )
                    )
                }
                looksLikeStationsCsv(raw.content) -> {
                    stationFiles.add(raw.content)
                    fileStatuses.add(
                        StationCsvFileStatus(
                            filename = raw.filename,
                            roleLabel = "Stations CSV",
                            rowsAccepted = (CsvImporter.parseCsvRows(raw.content).size - 1).coerceAtLeast(0),
                            errorCount = 0,
                            fileError = null
                        )
                    )
                }
                else -> {
                    val msg = "Missing required station or concept CSV columns."
                    fileStatuses.add(
                        StationCsvFileStatus(
                            filename = raw.filename,
                            roleLabel = "Invalid format",
                            rowsAccepted = 0,
                            errorCount = 1,
                            fileError = msg
                        )
                    )
                    standaloneIssues.add(
                        StationCsvIssue(raw.filename, 1, CsvIssueSeverity.ERROR, msg)
                    )
                }
            }
        }

        val combinedStationsCsv = mergeCsvTextsByHeader(stationFiles)
        val combinedConceptsCsv = mergeCsvTextsByHeader(conceptFiles)
        val parsedReport = parseCsvPair(
            stationsCsv = combinedStationsCsv,
            conceptsCsv = combinedConceptsCsv,
            existingCaseIds = existingStations.map { it.caseId }.toSet(),
            existingStationModelAnswers = existingStations.associate { it.caseId to it.modelAnswer },
            existingCardTexts = existingCardTexts
        )

        val hFolders = existingFolders.map { it.toHierarchyFolder() }
        val byId = FolderHierarchyHelper.byId(hFolders)
        val baseDepth = if (destinationFolderId != null && byId.containsKey(destinationFolderId)) {
            FolderHierarchyHelper.depthOf(destinationFolderId, byId)
        } else {
            0
        }
        val budget = (FolderHierarchyHelper.MAX_DEPTH - baseDepth).coerceAtLeast(0)
        val plannedKeys = mutableSetOf<String>()
        var newSubFoldersCount = 0
        for (rawPath in parsedReport.folderPathByCaseId.values.distinct()) {
            val segs = FolderHierarchyHelper.parseFolderPathSegments(rawPath, budget)
            var cursorId = destinationFolderId
            var cursorKey = destinationFolderId?.toString() ?: "root"
            var matching = true
            for (seg in segs) {
                val segLower = seg.lowercase()
                val existingMatch = if (matching) {
                    existingFolders.firstOrNull { f ->
                        FolderHierarchyHelper.sanitizedParentId(f.id, f.parentId, byId) == cursorId &&
                            f.name.trim().lowercase() == segLower
                    }
                } else null
                if (existingMatch != null) {
                    cursorId = existingMatch.id
                    cursorKey = existingMatch.id.toString()
                } else {
                    matching = false
                    cursorId = null
                    val nextKey = "$cursorKey/$segLower"
                    if (plannedKeys.add(nextKey)) {
                        newSubFoldersCount++
                    }
                    cursorKey = nextKey
                }
            }
        }

        val finalReport = parsedReport.copy(issues = standaloneIssues + parsedReport.issues)
        return StationCsvMultiPreview(
            destinationFolderId = destinationFolderId,
            fileStatuses = fileStatuses,
            combinedReport = finalReport,
            newSubFoldersCount = newSubFoldersCount,
            mergedStationsCsv = combinedStationsCsv,
            mergedConceptsCsv = combinedConceptsCsv
        )
    }

    private fun mergeCsvTextsByHeader(texts: List<String>): String? {
        val valid = texts.filter { it.isNotBlank() }
        if (valid.isEmpty()) return null
        if (valid.size == 1) return valid.first()
        val parsedBlocks = valid.mapNotNull { t ->
            CsvImporter.parseCsvRows(t).filter { r -> r.any { it.isNotBlank() } }.takeIf { it.isNotEmpty() }
        }
        if (parsedBlocks.isEmpty()) return null
        val unionHeaders = linkedListHeaders(parsedBlocks.map { it.first() })
        val sb = StringBuilder()
        sb.appendLine(unionHeaders.joinToString(",") { escapeCsv(it) })
        parsedBlocks.forEach { rows ->
            val hMap = rows.first().map { it.trim().lowercase() }.withIndex().associate { (i, n) -> n to i }
            for (rIdx in 1 until rows.size) {
                val row = rows[rIdx]
                sb.appendLine(
                    unionHeaders.joinToString(",") { col ->
                        val v = hMap[col]?.let { idx -> row.getOrNull(idx) }.orEmpty()
                        escapeCsv(v)
                    }
                )
            }
        }
        return sb.toString()
    }

    private fun linkedListHeaders(headersList: List<List<String>>): List<String> {
        val set = linkedSetOf<String>()
        headersList.forEach { list ->
            list.forEach { col ->
                val clean = col.trim().lowercase()
                if (clean.isNotBlank()) set.add(clean)
            }
        }
        return set.toList()
    }

    fun looksLikeConceptsCsv(content: String): Boolean {
        val firstLine = content.lineSequence().firstOrNull { it.isNotBlank() }?.lowercase().orEmpty()
        return firstLine.contains("concept_id") && firstLine.contains("case_id")
    }

    fun looksLikeStationsCsv(content: String): Boolean {
        val firstLine = content.lineSequence().firstOrNull { it.isNotBlank() }?.lowercase().orEmpty()
        return firstLine.contains("case_id") && firstLine.contains("station_type") && firstLine.contains("model_answer")
    }

    fun exportStationsToCsv(
        stations: List<StationEntity>,
        folderPathByCaseId: Map<String, String> = emptyMap()
    ): String {
        val sb = StringBuilder()
        sb.appendLine("case_id,title,station_type,level,topic_group,stem,candidate_instructions,time_limit_min,model_answer,source,verified,twist_text,twist_time_sec,guided_hint,folder,tags")
        stations.forEach { s ->
            val folderPath = folderPathByCaseId[s.caseId].orEmpty()
            sb.appendLine(
                listOf(
                    s.caseId, s.title, s.stationType, s.level.toString(), s.topicGroup,
                    s.stem, s.candidateInstructions, s.timeLimitMin.toString(), s.modelAnswer,
                    s.source, s.verified.toString(), s.twistText.orEmpty(),
                    s.twistTimeSec.toString(), s.guidedHint.orEmpty(),
                    folderPath, s.tags
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    fun exportConceptsToCsv(concepts: List<StationConceptEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("case_id,concept_id,seq,section,concept,synonyms,critical,negation_prone,value,why_it_matters,common_mistake,alternatives,linked_node_id")
        concepts.forEach { c ->
            sb.appendLine(
                listOf(
                    c.caseId, c.conceptId, c.seq.toString(), c.section, c.concept,
                    c.synonyms, c.critical.toString(), c.negationProne.toString(),
                    c.value, c.whyItMatters, c.commonMistake, c.alternatives, c.linkedNodeId
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    private fun escapeCsv(raw: String): String {
        val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        if (!needsQuotes) return raw
        return "\"${raw.replace("\"", "\"\"")}\""
    }
}
