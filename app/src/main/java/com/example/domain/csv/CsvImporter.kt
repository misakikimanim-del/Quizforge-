package com.example.domain.csv

import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.OptionEntity

import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.toHierarchyFolder

data class ParsedCard(
    val question: String,
    val type: String, // "single" or "multi"
    val correctIndices: Set<Int>,
    val options: List<String>,
    val explanation: String? = null,
    val folderPath: String? = null
)

data class ImportRowError(
    val rowNumber: Int,
    val rawLinePreview: String,
    val errorMessage: String
)

data class ImportResult(
    val deckName: String,
    val sourceFilename: String,
    val totalRowsProcessed: Int,
    val importedCardsCount: Int,
    val skippedCardsCount: Int,
    val errors: List<ImportRowError>,
    val parsedCards: List<ParsedCard>,
    val detectedFolderPaths: List<String> = emptyList()
)

data class CardCsvRawFile(
    val uriString: String,
    val filename: String,
    val content: String?,
    val readError: String? = null
)

enum class CsvFileMatchKind {
    NEW_DECK,
    UPDATE_EXISTING_IN_PLACE,
    FAILED
}

data class CardCsvFilePreview(
    val uriString: String,
    val filename: String,
    val resolvedDeckName: String,
    val targetFolderPath: String?,
    val matchKind: CsvFileMatchKind,
    val matchedDeckId: Long?,
    val validCardsCount: Int,
    val skippedRowsCount: Int,
    val newSubFoldersToCreate: List<String>,
    val fileError: String?,
    val rowErrors: List<ImportRowError>,
    val parseResult: ImportResult?,
    val warnings: List<String> = emptyList()
)

data class CardCsvMultiImportPreview(
    val destinationFolderId: Long?,
    val files: List<CardCsvFilePreview>,
    val totalNewDecks: Int,
    val totalUpdatedDecks: Int,
    val totalNewCards: Int,
    val totalSkippedRows: Int,
    val totalNewSubFolders: Int,
    val failedFilesCount: Int
)

object CsvImporter {

    /**
     * Converts a filename like "USMLE_Step1_Cardio.csv" to "USMLE Step1 Cardio"
     */
    fun sanitizeDeckNameFromFilename(filename: String): String {
        val baseName = filename.substringBeforeLast(".")
        val spaced = baseName.replace("_", " ").replace("-", " ").trim()
        return if (spaced.isBlank()) "Imported Deck" else spaced
    }

    /**
     * Parses full CSV content into an ImportResult.
     */
    fun parseCsvContent(content: String, filename: String): ImportResult {
        val deckName = sanitizeDeckNameFromFilename(filename)
        val rows = parseCsvRows(content)

        if (rows.isEmpty()) {
            return ImportResult(
                deckName = deckName,
                sourceFilename = filename,
                totalRowsProcessed = 0,
                importedCardsCount = 0,
                skippedCardsCount = 0,
                errors = listOf(ImportRowError(0, "", "The CSV file is empty")),
                parsedCards = emptyList()
            )
        }

        // Determine if first row is header
        val firstRow = rows[0]
        val isHeader = firstRow.isNotEmpty() && firstRow[0].trim().equals("question", ignoreCase = true)
        val headerExplanationIndex = if (isHeader) {
            firstRow.indexOfFirst { it.trim().equals("explanation", ignoreCase = true) }
                .takeIf { it >= 0 }
        } else {
            null
        }
        val headerFolderIndex = if (isHeader) {
            firstRow.indexOfFirst { it.trim().equals("folder", ignoreCase = true) }
                .takeIf { it >= 0 }
        } else {
            null
        }
        val dataRows = if (isHeader) rows.drop(1) else rows

        val validCards = mutableListOf<ParsedCard>()
        val errors = mutableListOf<ImportRowError>()
        var rowCounter = if (isHeader) 2 else 1

        for (row in dataRows) {
            val preview = row.joinToString(",").take(60)
            if (row.all { it.isBlank() }) {
                // Skip empty line
                rowCounter++
                continue
            }

            val validation = validateAndParseRow(
                row = row,
                rowNumber = rowCounter,
                preview = preview,
                headerExplanationIndex = headerExplanationIndex,
                headerFolderIndex = headerFolderIndex
            )
            if (validation.card != null) {
                validCards.add(validation.card)
            } else if (validation.error != null) {
                errors.add(validation.error)
            }
            rowCounter++
        }

        val detectedFolders = validCards.mapNotNull { it.folderPath?.takeIf { p -> p.isNotBlank() } }.distinct()

        return ImportResult(
            deckName = deckName,
            sourceFilename = filename,
            totalRowsProcessed = dataRows.size,
            importedCardsCount = validCards.size,
            skippedCardsCount = errors.size,
            errors = errors,
            parsedCards = validCards,
            detectedFolderPaths = detectedFolders
        )
    }

    private data class RowValidationResult(
        val card: ParsedCard? = null,
        val error: ImportRowError? = null
    )

    private fun validateAndParseRow(
        row: List<String>,
        rowNumber: Int,
        preview: String,
        headerExplanationIndex: Int? = null,
        headerFolderIndex: Int? = null
    ): RowValidationResult {
        // Expected columns: question, type, correct_answers, option_count, opt_1, opt_2...
        if (row.size < 4) {
            return RowValidationResult(
                error = ImportRowError(
                    rowNumber, preview,
                    "Too few columns (found ${row.size}, expected at least 4: question, type, correct_answers, option_count)"
                )
            )
        }

        val questionText = row[0].trim()
        if (questionText.isBlank()) {
            return RowValidationResult(
                error = ImportRowError(rowNumber, preview, "Question text cannot be blank")
            )
        }

        val rawType = row[1].trim().lowercase()
        if (rawType != "single" && rawType != "multi") {
            return RowValidationResult(
                error = ImportRowError(rowNumber, preview, "Type must be either 'single' or 'multi', found '$rawType'")
            )
        }

        val optionCountRaw = row[3].trim().toIntOrNull()
        if (optionCountRaw == null || optionCountRaw < 2 || optionCountRaw > 10) {
            return RowValidationResult(
                error = ImportRowError(
                    rowNumber, preview,
                    "option_count must be an integer between 2 and 10, found '${row[3]}'"
                )
            )
        }

        // Available options from index 4 onwards
        val availableOptionCols = row.drop(4)
        if (availableOptionCols.size < optionCountRaw) {
            return RowValidationResult(
                error = ImportRowError(
                    rowNumber, preview,
                    "Expected $optionCountRaw option columns, but only found ${availableOptionCols.size}"
                )
            )
        }

        val options = mutableListOf<String>()
        for (i in 0 until optionCountRaw) {
            val optText = availableOptionCols[i].trim()
            if (optText.isBlank()) {
                return RowValidationResult(
                    error = ImportRowError(
                        rowNumber, preview,
                        "Option ${('a' + i).uppercase()} (opt_${i + 1}) text is empty"
                    )
                )
            }
            options.add(optText)
        }

        // Parse correct answers letters (e.g. "b" or "b,c" or "a, c, d")
        val rawCorrect = row[2].trim()
        val letterTokens = rawCorrect
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }

        if (letterTokens.isEmpty()) {
            return RowValidationResult(
                error = ImportRowError(rowNumber, preview, "No correct answers specified in correct_answers column")
            )
        }

        val correctIndices = mutableSetOf<Int>()
        for (token in letterTokens) {
            if (token.length != 1 || token[0] !in 'a'..'z') {
                return RowValidationResult(
                    error = ImportRowError(
                        rowNumber, preview,
                        "Invalid answer option '$token'. Options must be letters like a, b, c..."
                    )
                )
            }
            val index = token[0] - 'a'
            if (index >= optionCountRaw) {
                return RowValidationResult(
                    error = ImportRowError(
                        rowNumber, preview,
                        "Referenced answer '${token.uppercase()}' exceeds option count ($optionCountRaw)"
                    )
                )
            }
            correctIndices.add(index)
        }

        if (rawType == "single" && correctIndices.size != 1) {
            return RowValidationResult(
                error = ImportRowError(
                    rowNumber, preview,
                    "Type is 'single' but found ${correctIndices.size} correct answers (${rawCorrect}). Exactly 1 required."
                )
            )
        }

        if (rawType == "multi" && correctIndices.size < 2) {
            return RowValidationResult(
                error = ImportRowError(
                    rowNumber, preview,
                    "Type is 'multi' but found only ${correctIndices.size} correct answer(s) (${rawCorrect}). At least 2 required."
                )
            )
        }

        // 11th+ column: explanation (supports dynamic option counts >= 6 and headerless 10/11-col files)
        val explanationIndex = headerExplanationIndex ?: maxOf(10, 4 + optionCountRaw)
        val explanation = if (row.size > explanationIndex) {
            row[explanationIndex].trim().takeIf { it.isNotBlank() }
        } else {
            null
        }
        val folderPath = headerFolderIndex?.let { idx ->
            if (row.size > idx) row[idx].trim().takeIf { it.isNotBlank() } else null
        }

        return RowValidationResult(
            card = ParsedCard(
                question = questionText,
                type = rawType,
                correctIndices = correctIndices,
                options = options,
                explanation = explanation,
                folderPath = folderPath
            )
        )
    }

    /**
     * Dry-run preview of 1..N selected Card CSV files into [destinationFolderId].
     * Never throws or mutates database state. Isolates bad CSVs per file.
     */
    fun analyzeCardCsvFiles(
        rawFiles: List<CardCsvRawFile>,
        destinationFolderId: Long?,
        existingFolders: List<FolderEntity>,
        existingDecks: List<DeckEntity>,
        existingCrossRefs: List<FolderDeckCrossRef>
    ): CardCsvMultiImportPreview {
        val hierarchyFolders = existingFolders.map { it.toHierarchyFolder() }
        val byId = FolderHierarchyHelper.byId(hierarchyFolders)
        val baseDepth = if (destinationFolderId != null && byId.containsKey(destinationFolderId)) {
            FolderHierarchyHelper.depthOf(destinationFolderId, byId)
        } else {
            0
        }
        val remainingDepthBudget = (FolderHierarchyHelper.MAX_DEPTH - baseDepth).coerceAtLeast(0)

        val childrenNamesByParent = mutableMapOf<Long?, MutableSet<String>>()
        existingFolders.forEach { f ->
            val safeParent = FolderHierarchyHelper.sanitizedParentId(f.id, f.parentId, byId)
            childrenNamesByParent.getOrPut(safeParent) { mutableSetOf() }.add(f.name.trim().lowercase())
        }
        val plannedSubFolderKeys = mutableSetOf<String>() // "parentKey/segmentLower"

        val deckIdsByFolder = existingCrossRefs.groupBy({ it.folderId }, { it.deckId })
            .mapValues { (_, list) -> list.toSet() }
        val existingBySourceFilename = existingDecks
            .filter { it.sourceFilename.isNotBlank() }
            .associateBy { it.sourceFilename.trim().lowercase() }

        val previews = rawFiles.map { raw ->
            if (raw.readError != null || raw.content == null) {
                return@map CardCsvFilePreview(
                    uriString = raw.uriString,
                    filename = raw.filename,
                    resolvedDeckName = sanitizeDeckNameFromFilename(raw.filename),
                    targetFolderPath = null,
                    matchKind = CsvFileMatchKind.FAILED,
                    matchedDeckId = null,
                    validCardsCount = 0,
                    skippedRowsCount = 0,
                    newSubFoldersToCreate = emptyList(),
                    fileError = raw.readError ?: "Could not read file contents.",
                    rowErrors = emptyList(),
                    parseResult = null
                )
            }

            val parseRes = runCatching {
                parseCsvContent(raw.content, raw.filename)
            }.getOrElse { err ->
                return@map CardCsvFilePreview(
                    uriString = raw.uriString,
                    filename = raw.filename,
                    resolvedDeckName = sanitizeDeckNameFromFilename(raw.filename),
                    targetFolderPath = null,
                    matchKind = CsvFileMatchKind.FAILED,
                    matchedDeckId = null,
                    validCardsCount = 0,
                    skippedRowsCount = 0,
                    newSubFoldersToCreate = emptyList(),
                    fileError = err.message ?: "Malformed CSV file.",
                    rowErrors = emptyList(),
                    parseResult = null
                )
            }

            if (parseRes.parsedCards.isEmpty()) {
                val msg = parseRes.errors.firstOrNull()?.errorMessage ?: "No valid questions found in CSV."
                return@map CardCsvFilePreview(
                    uriString = raw.uriString,
                    filename = raw.filename,
                    resolvedDeckName = parseRes.deckName,
                    targetFolderPath = null,
                    matchKind = CsvFileMatchKind.FAILED,
                    matchedDeckId = null,
                    validCardsCount = 0,
                    skippedRowsCount = parseRes.skippedCardsCount,
                    newSubFoldersToCreate = emptyList(),
                    fileError = msg,
                    rowErrors = parseRes.errors,
                    parseResult = parseRes
                )
            }

            val rawFolderPath = parseRes.detectedFolderPaths.firstOrNull()
            val rawSegments = if (!rawFolderPath.isNullOrBlank()) {
                rawFolderPath.split("/", "\\", ">").map { it.trim() }.filter { it.isNotBlank() }
            } else {
                emptyList()
            }
            val cappedSegments = rawSegments.take(remainingDepthBudget)
            val warnings = buildList {
                if (rawSegments.size > remainingDepthBudget) {
                    add("Folder nesting capped at 4 levels; extra segments skipped.")
                }
            }

            // Walk existing hierarchy to count which segments would be newly created
            val newSubFolders = mutableListOf<String>()
            var cursorParentId: Long? = destinationFolderId
            var cursorPlannedKey = destinationFolderId?.toString() ?: "root"
            var stillMatchingExisting = true
            for (seg in cappedSegments) {
                val segLower = seg.lowercase()
                val matchedExisting = if (stillMatchingExisting) {
                    existingFolders.firstOrNull { f ->
                        FolderHierarchyHelper.sanitizedParentId(f.id, f.parentId, byId) == cursorParentId &&
                            f.name.trim().lowercase() == segLower
                    }
                } else {
                    null
                }
                if (matchedExisting != null) {
                    cursorParentId = matchedExisting.id
                    cursorPlannedKey = matchedExisting.id.toString()
                } else {
                    stillMatchingExisting = false
                    cursorParentId = null
                    val nextPlanKey = "$cursorPlannedKey/$segLower"
                    if (plannedSubFolderKeys.add(nextPlanKey)) {
                        newSubFolders.add(seg)
                    }
                    cursorPlannedKey = nextPlanKey
                }
            }

            // Match existing deck by sourceFilename (always updates in-place!) or same name inside resolved target folder
            val matchedByFile = existingBySourceFilename[raw.filename.trim().lowercase()]
            val matchedByFolderName = if (matchedByFile == null && stillMatchingExisting) {
                if (cursorParentId != null) {
                    val folderDeckIds = deckIdsByFolder[cursorParentId].orEmpty()
                    existingDecks.firstOrNull { d ->
                        d.id in folderDeckIds && d.name.trim().equals(parseRes.deckName, ignoreCase = true)
                    }
                } else if (destinationFolderId == null && cappedSegments.isEmpty()) {
                    val assignedDeckIds = existingCrossRefs.map { it.deckId }.toSet()
                    existingDecks.firstOrNull { d ->
                        d.id !in assignedDeckIds && d.name.trim().equals(parseRes.deckName, ignoreCase = true)
                    }
                } else {
                    null
                }
            } else {
                null
            }
            val matchedDeck = matchedByFile ?: matchedByFolderName

            CardCsvFilePreview(
                uriString = raw.uriString,
                filename = raw.filename,
                resolvedDeckName = matchedDeck?.name ?: parseRes.deckName,
                targetFolderPath = cappedSegments.takeIf { it.isNotEmpty() }?.joinToString(" / "),
                matchKind = if (matchedDeck != null) {
                    CsvFileMatchKind.UPDATE_EXISTING_IN_PLACE
                } else {
                    CsvFileMatchKind.NEW_DECK
                },
                matchedDeckId = matchedDeck?.id,
                validCardsCount = parseRes.importedCardsCount,
                skippedRowsCount = parseRes.skippedCardsCount,
                newSubFoldersToCreate = newSubFolders,
                fileError = null,
                rowErrors = parseRes.errors,
                parseResult = parseRes,
                warnings = warnings
            )
        }

        return CardCsvMultiImportPreview(
            destinationFolderId = destinationFolderId,
            files = previews,
            totalNewDecks = previews.count { it.matchKind == CsvFileMatchKind.NEW_DECK },
            totalUpdatedDecks = previews.count { it.matchKind == CsvFileMatchKind.UPDATE_EXISTING_IN_PLACE },
            totalNewCards = previews.sumOf { it.validCardsCount },
            totalSkippedRows = previews.sumOf { it.skippedRowsCount },
            totalNewSubFolders = previews.sumOf { it.newSubFoldersToCreate.size },
            failedFilesCount = previews.count { it.matchKind == CsvFileMatchKind.FAILED }
        )
    }

    /**
     * Standard RFC-4180 compliant CSV tokenizer supporting embedded quotes, commas, and line breaks.
     */
    fun parseCsvRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentField = StringBuilder()
        val currentRow = mutableListOf<String>()
        var inQuotes = false
        var i = 0
        val length = text.length

        while (i < length) {
            val c = text[i]

            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < length && text[i + 1] == '"') {
                        currentField.append('"')
                        i++ // Skip escaped quote
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                    }
                    '\r' -> {
                        if (i + 1 < length && text[i + 1] == '\n') {
                            i++
                        }
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> currentField.append(c)
                }
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }

        return rows
    }
}
