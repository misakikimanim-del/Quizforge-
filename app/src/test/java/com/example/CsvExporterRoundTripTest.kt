package com.example

import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.OptionEntity
import com.example.data.local.models.CardWithOptions
import com.example.domain.csv.CsvExporter
import com.example.domain.csv.CsvImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterRoundTripTest {

    @Test
    fun `exportCardsToCsv escapes commas quotes newlines and round trips through CsvImporter`() {
        val cards = listOf(
            CardWithOptions(
                card = CardEntity(
                    id = 1L,
                    deckId = 10L,
                    question = "Patient with \"chest pain\", dyspnea\nand fever: next step?",
                    type = "single",
                    explanation = "Obtain an ECG \"stat\", then troponin."
                ),
                options = listOf(
                    OptionEntity(id = 11L, cardId = 1L, optionIndex = 0, text = "ECG, 12-lead", isCorrect = true),
                    OptionEntity(id = 12L, cardId = 1L, optionIndex = 1, text = "CT \"chest\"", isCorrect = false),
                    OptionEntity(id = 13L, cardId = 1L, optionIndex = 2, text = "Discharge", isCorrect = false)
                )
            ),
            CardWithOptions(
                card = CardEntity(
                    id = 2L,
                    deckId = 10L,
                    question = "Select all beta-blockers with 8 options",
                    type = "multi",
                    explanation = null
                ),
                options = (0 until 8).map { idx ->
                    OptionEntity(
                        id = 20L + idx,
                        cardId = 2L,
                        optionIndex = idx,
                        text = "Option ${idx + 1}",
                        isCorrect = idx == 0 || idx == 6
                    )
                }
            )
        )

        val csv = CsvExporter.exportCardsToCsv(cards)
        val parsed = CsvImporter.parseCsvContent(csv, "exported_test.csv")

        assertEquals(2, parsed.importedCardsCount)
        assertEquals(0, parsed.skippedCardsCount)

        val first = parsed.parsedCards[0]
        assertEquals("Patient with \"chest pain\", dyspnea\nand fever: next step?", first.question)
        assertEquals("single", first.type)
        assertEquals(setOf(0), first.correctIndices)
        assertEquals(listOf("ECG, 12-lead", "CT \"chest\"", "Discharge"), first.options)
        assertEquals("Obtain an ECG \"stat\", then troponin.", first.explanation)

        val second = parsed.parsedCards[1]
        assertEquals("multi", second.type)
        assertEquals(8, second.options.size)
        assertEquals(setOf(0, 6), second.correctIndices)
        assertTrue(second.explanation == null)
    }

    @Test
    fun `sanitizeFilename strips unsafe characters and appends csv extension`() {
        assertEquals("Cardiology_Pearls_2026.csv", CsvExporter.sanitizeFilename("Cardiology / Pearls: 2026!"))
        assertEquals("QuizForge_Deck.csv", CsvExporter.sanitizeFilename("   ///   "))
    }
}
