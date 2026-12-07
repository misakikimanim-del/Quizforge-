package com.example

import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.TrophyEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.data.local.models.CardWithOptions
import com.example.domain.csv.CsvImporter
import com.example.domain.fsrs.FsrsEngine
import com.example.domain.fsrs.FsrsRating
import com.example.domain.gamification.GamificationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizForgeCoreTests {

    // =========================================================================
    // 1. CSV PARSER TESTS
    // =========================================================================

    @Test
    fun testValidSingleAnswerRow() {
        val csv = "question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4\n" +
                "\"What is the capital of France?\",single,b,4,London,Paris,Berlin,Madrid"
        val result = CsvImporter.parseCsvContent(csv, "geography.csv")
        assertEquals(1, result.importedCardsCount)
        assertEquals(0, result.skippedCardsCount)
        val card = result.parsedCards[0]
        assertEquals("What is the capital of France?", card.question)
        assertEquals("single", card.type)
        assertEquals(setOf(1), card.correctIndices) // b -> 1
        assertEquals(4, card.options.size)
    }

    @Test
    fun testValidMultiAnswerRow() {
        val csv = "question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4\n" +
                "\"Which planets are gas giants?\",multi,\"b,c\",4,Venus,Jupiter,Saturn,Mercury"
        val result = CsvImporter.parseCsvContent(csv, "planets.csv")
        assertEquals(1, result.importedCardsCount)
        val card = result.parsedCards[0]
        assertEquals("multi", card.type)
        assertEquals(setOf(1, 2), card.correctIndices)
    }

    @Test
    fun testInvalidTypeFailsValidation() {
        val csv = "question,type,correct_answers,option_count,opt_1,opt_2\n" +
                "Test question,boolean,a,2,True,False"
        val result = CsvImporter.parseCsvContent(csv, "test.csv")
        assertEquals(0, result.importedCardsCount)
        assertEquals(1, result.skippedCardsCount)
        assertTrue(result.errors[0].errorMessage.contains("Type must be either 'single' or 'multi'"))
    }

    @Test
    fun testInvalidCorrectAnswerOptionLetter() {
        val csv = "question,type,correct_answers,option_count,opt_1,opt_2\n" +
                "Test question,single,z,2,Option 1,Option 2"
        val result = CsvImporter.parseCsvContent(csv, "test.csv")
        assertEquals(0, result.importedCardsCount)
        assertEquals(1, result.skippedCardsCount)
        assertTrue(result.errors[0].errorMessage.contains("exceeds option count"))
    }

    @Test
    fun testIncorrectOptionCountOutOfRange() {
        val csv = "question,type,correct_answers,option_count,opt_1\n" +
                "Test question,single,a,1,Single Option"
        val result = CsvImporter.parseCsvContent(csv, "test.csv")
        assertEquals(0, result.importedCardsCount)
        assertEquals(1, result.skippedCardsCount)
        assertTrue(result.errors[0].errorMessage.contains("between 2 and 10"))
    }

    @Test
    fun testMissingOptionText() {
        val csv = "question,type,correct_answers,option_count,opt_1,opt_2,opt_3\n" +
                "Test question,single,a,3,Option 1,,Option 3"
        val result = CsvImporter.parseCsvContent(csv, "test.csv")
        assertEquals(0, result.importedCardsCount)
        assertEquals(1, result.skippedCardsCount)
        assertTrue(result.errors[0].errorMessage.contains("is empty"))
    }

    @Test
    fun testQuotedFieldsWithCommasInsideQuestionText() {
        val csv = "question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4\n" +
                "\"In a 45-year-old male with fever, cough, and dyspnea, what is the best initial test?\",single,c,4,MRI,CT scan,Chest X-ray,Biopsy"
        val result = CsvImporter.parseCsvContent(csv, "medicine.csv")
        assertEquals(1, result.importedCardsCount)
        assertEquals(
            "In a 45-year-old male with fever, cough, and dyspnea, what is the best initial test?",
            result.parsedCards[0].question
        )
    }

    @Test
    fun test11ColumnCsvWithExplanation() {
        val csv = "question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4,opt_5,opt_6,explanation\n" +
                "\"Which drug causes dry cough?\",\"single\",\"a\",4,\"Lisinopril\",\"Losartan\",\"Amlodipine\",\"Atenolol\",\"\",\"\",\"ACE inhibitors prevent bradykinin degradation, leading to a persistent dry cough.\""
        val result = CsvImporter.parseCsvContent(csv, "test.csv")
        assertEquals(1, result.importedCardsCount)
        assertEquals(0, result.skippedCardsCount)
        val card = result.parsedCards[0]
        assertEquals("Which drug causes dry cough?", card.question)
        assertEquals("single", card.type)
        assertEquals(4, card.options.size)
        assertEquals("Lisinopril", card.options[0])
        assertEquals("ACE inhibitors prevent bradykinin degradation, leading to a persistent dry cough.", card.explanation)
    }

    @Test
    fun test10ColumnCsvBackwardsCompatibilityNoExplanation() {
        // Older file without 11th column
        val csv = "question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4,opt_5,opt_6\n" +
                "\"Which drug causes dry cough?\",\"single\",\"a\",4,\"Lisinopril\",\"Losartan\",\"Amlodipine\",\"Atenolol\",\"\",\"\""
        val result = CsvImporter.parseCsvContent(csv, "test_old.csv")
        assertEquals(1, result.importedCardsCount)
        assertEquals(0, result.skippedCardsCount)
        val card = result.parsedCards[0]
        assertEquals("Which drug causes dry cough?", card.question)
        assertEquals(4, card.options.size)
        assertNull(card.explanation)
    }

    @Test
    fun test11ColumnCsvWithEmptyOrWhitespaceExplanationResolvesToNull() {
        val csv = "question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4,opt_5,opt_6,explanation\n" +
                "\"Question 1\",\"single\",\"a\",4,\"Opt 1\",\"Opt 2\",\"Opt 3\",\"Opt 4\",\"\",\"\",\"\"\n" +
                "\"Question 2\",\"single\",\"b\",4,\"Opt 1\",\"Opt 2\",\"Opt 3\",\"Opt 4\",\"\",\"\",\"   \""
        val result = CsvImporter.parseCsvContent(csv, "test_empty_exp.csv")
        assertEquals(2, result.importedCardsCount)
        assertNull(result.parsedCards[0].explanation)
        assertNull(result.parsedCards[1].explanation)
    }

    @Test
    fun test11ColumnCsvWithEscapedQuotesInExplanation() {
        val csv = "question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4,opt_5,opt_6,explanation\n" +
                "\"Sample Question\",\"single\",\"a\",4,\"A\",\"B\",\"C\",\"D\",\"\",\"\",\"Remember: \"\"First, do no harm\"\" is the core principle.\""
        val result = CsvImporter.parseCsvContent(csv, "test_quotes.csv")
        assertEquals(1, result.importedCardsCount)
        assertEquals("Remember: \"First, do no harm\" is the core principle.", result.parsedCards[0].explanation)
    }

    // =========================================================================
    // 2. FSRS OPTION-LEVEL TESTS
    // =========================================================================

    @Test
    fun testFsrsOptionLevelIndependence() {
        val optA = OptionEntity(id = 1, cardId = 10, optionIndex = 0, text = "Option A", isCorrect = true, reps = 0)
        val optB = OptionEntity(id = 2, cardId = 10, optionIndex = 1, text = "Option B", isCorrect = false, reps = 0)

        // True positive for A -> Good
        val ratingA = FsrsEngine.evaluateOptionRating(isSelected = true, isCorrect = optA.isCorrect)
        assertEquals(FsrsRating.GOOD, ratingA)
        val updatedA = FsrsEngine.updateOptionFsrs(optA, ratingA)

        // False positive for B -> Again
        val ratingB = FsrsEngine.evaluateOptionRating(isSelected = true, isCorrect = optB.isCorrect)
        assertEquals(FsrsRating.AGAIN, ratingB)
        val updatedB = FsrsEngine.updateOptionFsrs(optB, ratingB)

        // States and stabilities are independent
        assertTrue(updatedA.stability > updatedB.stability)
        assertEquals(0, updatedA.lapses)
        assertEquals(1, updatedB.lapses)
    }

    @Test
    fun testQuestionEarliestDueDateCalculation() {
        val now = System.currentTimeMillis()
        val options = listOf(
            OptionEntity(id = 1, cardId = 1, optionIndex = 0, text = "A", isCorrect = true, dueDate = now + 50000),
            OptionEntity(id = 2, cardId = 1, optionIndex = 1, text = "B", isCorrect = false, dueDate = now + 10000), // earliest!
            OptionEntity(id = 3, cardId = 1, optionIndex = 2, text = "C", isCorrect = false, dueDate = now + 90000)
        )

        val cardWithOptions = CardWithOptions(
            card = CardEntity(id = 1, deckId = 1, question = "Q", type = "single"),
            options = options
        )
        assertEquals(now + 10000, cardWithOptions.effectiveDueDate)
    }

    @Test
    fun testAllOptionGradingEvaluation() {
        // Option 1: Selected & Correct -> True Positive -> Good
        assertEquals(FsrsRating.GOOD, FsrsEngine.evaluateOptionRating(isSelected = true, isCorrect = true))
        // Option 2: Not selected & Incorrect -> True Negative -> Good
        assertEquals(FsrsRating.GOOD, FsrsEngine.evaluateOptionRating(isSelected = false, isCorrect = false))
        // Option 3: Selected & Incorrect -> False Positive -> Again
        assertEquals(FsrsRating.AGAIN, FsrsEngine.evaluateOptionRating(isSelected = true, isCorrect = false))
        // Option 4: Not selected & Correct -> False Negative -> Again
        assertEquals(FsrsRating.AGAIN, FsrsEngine.evaluateOptionRating(isSelected = false, isCorrect = true))
    }

    // =========================================================================
    // 3. GAMIFICATION & XP TESTS
    // =========================================================================

    @Test
    fun testXpBaseValuesAndMultipliers() {
        // Base 1st attempt = 20
        val res1 = GamificationEngine.calculateXp(
            isFirstAttemptSuccess = true,
            isSecondAttemptSuccess = false,
            currentCorrectStreak = 0,
            isDueReview = false
        )
        assertEquals(20, res1.totalXpAwarded)

        // Base 2nd attempt corrected = 10
        val res2 = GamificationEngine.calculateXp(
            isFirstAttemptSuccess = false,
            isSecondAttemptSuccess = true,
            currentCorrectStreak = 0,
            isDueReview = false
        )
        assertEquals(10, res2.totalXpAwarded)

        // Streak thresholds:
        // streak 1 -> 1.0x
        assertEquals(1.0, GamificationEngine.getStreakMultiplier(1), 0.01)
        // streak 2, 3 -> 1.5x
        assertEquals(1.5, GamificationEngine.getStreakMultiplier(2), 0.01)
        assertEquals(1.5, GamificationEngine.getStreakMultiplier(3), 0.01)
        // streak 4, 5 -> 2.0x
        assertEquals(2.0, GamificationEngine.getStreakMultiplier(4), 0.01)
        // streak 6..9 -> 3.0x
        assertEquals(3.0, GamificationEngine.getStreakMultiplier(6), 0.01)
        // streak 10+ -> 6.0x
        assertEquals(6.0, GamificationEngine.getStreakMultiplier(10), 0.01)

        // Streak 10 + Due Review (2x):
        // 20 * 6.0 * 2.0 = 240 XP!
        val resMax = GamificationEngine.calculateXp(
            isFirstAttemptSuccess = true,
            isSecondAttemptSuccess = false,
            currentCorrectStreak = 10,
            isDueReview = true
        )
        assertEquals(240, resMax.totalXpAwarded)

        // Failed attempt = 0 XP
        val resFail = GamificationEngine.calculateXp(
            isFirstAttemptSuccess = false,
            isSecondAttemptSuccess = false,
            currentCorrectStreak = 5,
            isDueReview = true
        )
        assertEquals(0, resFail.totalXpAwarded)
    }

    @Test
    fun testLevelProgression() {
        val level1 = GamificationEngine.getLevelInfo(0L)
        assertEquals(1, level1.currentLevel)
        assertEquals(0L, level1.currentLevelBaseXp)
        assertEquals(500L, level1.nextLevelRequiredXp)

        // 300 XP is still Level 1 (requires 500 XP to reach Level 2)
        val level1Mid = GamificationEngine.getLevelInfo(300L)
        assertEquals(1, level1Mid.currentLevel)
        assertEquals(300L, level1Mid.currentLevelProgressXp)
        assertEquals(0.6f, level1Mid.progressFraction, 0.01f)

        // Exactly 500 XP hits Level 2
        val level2 = GamificationEngine.getLevelInfo(500L)
        assertEquals(2, level2.currentLevel)
        assertEquals(500L, level2.currentLevelBaseXp)

        // Level 3 requires 2,084 XP (1,584 XP delta from Level 2)
        val level3 = GamificationEngine.getLevelInfo(2084L)
        assertEquals(3, level3.currentLevel)

        // Level 4 requires 5,091 XP (3,007 XP delta from Level 3)
        val level4 = GamificationEngine.getLevelInfo(5091L)
        assertEquals(4, level4.currentLevel)

        // Drastic progression verification: each tier gap grows significantly
        val deltaL1ToL2 = GamificationEngine.cumulativeXpForLevel(2) - GamificationEngine.cumulativeXpForLevel(1)
        val deltaL2ToL3 = GamificationEngine.cumulativeXpForLevel(3) - GamificationEngine.cumulativeXpForLevel(2)
        val deltaL3ToL4 = GamificationEngine.cumulativeXpForLevel(4) - GamificationEngine.cumulativeXpForLevel(3)
        val deltaL4ToL5 = GamificationEngine.cumulativeXpForLevel(5) - GamificationEngine.cumulativeXpForLevel(4)

        assertTrue("Delta L2->L3 ($deltaL2ToL3) must be much greater than L1->L2 ($deltaL1ToL2)", deltaL2ToL3 > deltaL1ToL2 * 2)
        assertTrue("Delta L3->L4 ($deltaL3ToL4) must be greater than L2->L3 ($deltaL2ToL3)", deltaL3ToL4 > deltaL2ToL3)
        assertTrue("Delta L4->L5 ($deltaL4ToL5) must be greater than L3->L4 ($deltaL3ToL4)", deltaL4ToL5 > deltaL3ToL4)
    }

    @Test
    fun testDailyStreakConsecutiveDays() {
        val today = 20000L
        // Studied yesterday (19999) -> streak + 1
        val (streak, longest) = GamificationEngine.updateDailyStreak(
            currentDailyStreak = 5,
            longestDailyStreak = 10,
            lastActiveEpochDay = today - 1,
            todayEpochDay = today
        )
        assertEquals(6, streak)
        assertEquals(10, longest)

        // Already studied today -> remains same
        val (streakSame, _) = GamificationEngine.updateDailyStreak(
            currentDailyStreak = 6,
            longestDailyStreak = 10,
            lastActiveEpochDay = today,
            todayEpochDay = today
        )
        assertEquals(6, streakSame)

        // Missed two days -> reset to 1
        val (streakReset, _) = GamificationEngine.updateDailyStreak(
            currentDailyStreak = 6,
            longestDailyStreak = 10,
            lastActiveEpochDay = today - 3,
            todayEpochDay = today
        )
        assertEquals(1, streakReset)
    }

    @Test
    fun testTrophyUnlocking() {
        val trophies = listOf(
            TrophyEntity(
                id = "correct_10",
                code = "CORRECT_10",
                title = "Sharp Scalpel",
                description = "10 correct streak",
                category = "CORRECT_STREAK",
                tier = "BRONZE",
                targetValue = 10
            )
        )
        val profile = UserProfileEntity(highestCorrectStreak = 10)
        val (updated, newlyUnlocked) = GamificationEngine.evaluateTrophies(
            trophies = trophies,
            profile = profile,
            questionsCompletedToday = 5
        )
        assertEquals(1, newlyUnlocked.size)
        assertTrue(updated[0].isUnlocked)
    }

    // =========================================================================
    // 4. LAST DONE TIME FORMATTING TESTS
    // =========================================================================

    @Test
    fun testFormatLastDoneTime() {
        val now = 1700000000000L
        val fourDaysAgo = now - (4L * 24 * 60 * 60 * 1000)
        val oneDayAgo = now - (1L * 24 * 60 * 60 * 1000)
        val twoHoursAgo = now - (2L * 60 * 60 * 1000)
        val fifteenMinsAgo = now - (15L * 60 * 1000)
        val justNow = now - 15000L // 15s

        assertEquals("last done 4 days ago", com.example.data.local.models.formatLastDoneTime(fourDaysAgo, now))
        assertEquals("last done 1 day ago", com.example.data.local.models.formatLastDoneTime(oneDayAgo, now))
        assertEquals("last done 2 hours ago", com.example.data.local.models.formatLastDoneTime(twoHoursAgo, now))
        assertEquals("last done 15 minutes ago", com.example.data.local.models.formatLastDoneTime(fifteenMinsAgo, now))
        assertEquals("last done just now", com.example.data.local.models.formatLastDoneTime(justNow, now))
        assertEquals("never done", com.example.data.local.models.formatLastDoneTime(null, now))
        assertEquals("never done", com.example.data.local.models.formatLastDoneTime(0L, now))
    }

    @Test
    fun testCardWithOptionsLastReviewedAt() {
        val now = 1700000000000L
        val fourDaysAgo = now - (4L * 24 * 60 * 60 * 1000)
        val card = CardEntity(id = 1, deckId = 1, question = "Test?", type = "single")
        val optionsWithReview = listOf(
            OptionEntity(id = 1, cardId = 1, optionIndex = 0, text = "A", isCorrect = true, lastReview = fourDaysAgo),
            OptionEntity(id = 2, cardId = 1, optionIndex = 1, text = "B", isCorrect = false, lastReview = fourDaysAgo)
        )
        val cardWithOptions = CardWithOptions(card = card, options = optionsWithReview)
        assertEquals(fourDaysAgo, cardWithOptions.lastReviewedAt)

        val optionsWithoutReview = listOf(
            OptionEntity(id = 3, cardId = 1, optionIndex = 0, text = "A", isCorrect = true, lastReview = null)
        )
        val newCardWithOptions = CardWithOptions(card = card, options = optionsWithoutReview)
        assertEquals(null, newCardWithOptions.lastReviewedAt)
    }

    // =========================================================================
    // 5. GRADIENT THEME TESTS
    // =========================================================================

    @Test
    fun testGradientThemesConfig() {
        assertEquals(9, com.example.ui.theme.AppGradientTheme.entries.size)

        val original = com.example.ui.theme.AppGradientTheme.fromId("original")
        assertEquals(com.example.ui.theme.AppGradientTheme.ORIGINAL, original)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFE91E63), original.startColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF8B3DFF), original.endColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF651B9E), original.mainColorLight)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFDF2BFF), original.mainColorDark)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF651B9E), original.getMainColor(isDarkMode = false))
        assertEquals(androidx.compose.ui.graphics.Color(0xFFDF2BFF), original.getMainColor(isDarkMode = true))

        val wave = com.example.ui.theme.AppGradientTheme.fromId("wave")
        assertEquals(com.example.ui.theme.AppGradientTheme.WAVE, wave)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF5CDB95), wave.startColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF05386B), wave.endColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF05386B), wave.mainColorLight)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF5CDB95), wave.mainColorDark)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF05386B), wave.getMainColor(isDarkMode = false))
        assertEquals(androidx.compose.ui.graphics.Color(0xFF5CDB95), wave.getMainColor(isDarkMode = true))

        val sunset = com.example.ui.theme.AppGradientTheme.fromId("sunset")
        assertEquals(com.example.ui.theme.AppGradientTheme.SUNSET, sunset)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFCC5333), sunset.startColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF23074D), sunset.endColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF23074D), sunset.mainColorLight)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFCC5333), sunset.mainColorDark)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF23074D), sunset.getMainColor(isDarkMode = false))
        assertEquals(androidx.compose.ui.graphics.Color(0xFFCC5333), sunset.getMainColor(isDarkMode = true))

        val steel = com.example.ui.theme.AppGradientTheme.fromId("steel")
        assertEquals(com.example.ui.theme.AppGradientTheme.STEEL, steel)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFCBCAA5), steel.startColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF334D50), steel.endColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF334D50), steel.mainColorLight)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFCBCAA5), steel.mainColorDark)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF334D50), steel.getMainColor(isDarkMode = false))
        assertEquals(androidx.compose.ui.graphics.Color(0xFFCBCAA5), steel.getMainColor(isDarkMode = true))

        // Verify the 5 new curated themes
        assertEquals(com.example.ui.theme.AppGradientTheme.EMBER, com.example.ui.theme.AppGradientTheme.fromId("ember"))
        assertEquals(com.example.ui.theme.AppGradientTheme.AURORA, com.example.ui.theme.AppGradientTheme.fromId("aurora"))
        assertEquals(com.example.ui.theme.AppGradientTheme.BOTANIC, com.example.ui.theme.AppGradientTheme.fromId("botanic"))
        assertEquals(com.example.ui.theme.AppGradientTheme.MIDNIGHT, com.example.ui.theme.AppGradientTheme.fromId("midnight"))
        assertEquals(com.example.ui.theme.AppGradientTheme.ROSEGOLD, com.example.ui.theme.AppGradientTheme.fromId("rosegold"))

        // Fallback check
        assertEquals(com.example.ui.theme.AppGradientTheme.ORIGINAL, com.example.ui.theme.AppGradientTheme.fromId("unknown"))
        assertEquals(com.example.ui.theme.AppGradientTheme.ORIGINAL, com.example.ui.theme.AppGradientTheme.fromId(null))
    }
}
