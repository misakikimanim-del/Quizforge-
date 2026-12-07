package com.example.domain.csv

import com.example.data.local.models.CardWithOptions

object CsvExporter {

    private const val MIN_OPTION_COLUMNS = 6

    fun exportCardsToCsv(
        cards: List<CardWithOptions>,
        folderPathByDeckId: Map<Long, String> = emptyMap()
    ): String {
        val maxOptions = cards.maxOfOrNull { it.options.size } ?: MIN_OPTION_COLUMNS
        val optionColCount = maxOf(MIN_OPTION_COLUMNS, maxOptions)
        val includeFolder = folderPathByDeckId.values.any { it.isNotBlank() }

        val sb = StringBuilder()
        val header = buildList {
            add("question")
            add("type")
            add("correct_answers")
            add("option_count")
            for (i in 1..optionColCount) {
                add("opt_$i")
            }
            add("explanation")
            if (includeFolder) {
                add("folder")
            }
        }
        sb.append(header.joinToString(","))

        for (cardWithOptions in cards) {
            val orderedOptions = cardWithOptions.options.sortedBy { it.optionIndex }
            val optionCount = orderedOptions.size
            val correctLetters = orderedOptions.mapIndexedNotNull { index, option ->
                if (option.isCorrect && index < 26) ('a' + index).toString() else null
            }.joinToString(",")

            val rowType = cardWithOptions.card.type.lowercase().let {
                if (it == "multi" || (it != "single" && orderedOptions.count { opt -> opt.isCorrect } >= 2)) {
                    "multi"
                } else {
                    "single"
                }
            }

            val rowCells = buildList {
                add(escapeCsvField(cardWithOptions.card.question))
                add(rowType)
                add(escapeCsvField(correctLetters))
                add(optionCount.toString())
                for (i in 0 until optionColCount) {
                    val optText = orderedOptions.getOrNull(i)?.text.orEmpty()
                    add(if (optText.isEmpty()) "" else escapeCsvField(optText))
                }
                val explanationText = cardWithOptions.card.explanation.orEmpty()
                add(if (explanationText.isBlank()) "" else escapeCsvField(explanationText))
                if (includeFolder) {
                    val folderText = folderPathByDeckId[cardWithOptions.card.deckId].orEmpty()
                    add(if (folderText.isBlank()) "" else escapeCsvField(folderText))
                }
            }
            sb.append('\n')
            sb.append(rowCells.joinToString(","))
        }

        return sb.toString()
    }

    fun sanitizeFilename(deckName: String): String {
        val cleaned = deckName.trim()
            .replace(Regex("[^A-Za-z0-9_\\- ]"), "")
            .replace(Regex("\\s+"), "_")
            .trim('_')
        val base = cleaned.ifBlank { "QuizForge_Deck" }
        return "$base.csv"
    }

    fun escapeCsvField(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
