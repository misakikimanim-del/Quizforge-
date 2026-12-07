package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.data.local.models.CardWithOptions
import com.example.data.repository.QuizForgeRepository
import com.example.domain.study.QuestionPhase
import com.example.domain.study.StudyFilterMode
import com.example.domain.study.StudySessionConfig
import com.example.domain.study.StudySessionEngine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudySessionEngineConfigTest {

    private lateinit var db: QuizForgeDatabase
    private lateinit var repository: QuizForgeRepository

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(app, QuizForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        runBlocking {
            db.userProfileDao().insertProfile(UserProfileEntity(id = 1))
        }
        repository = QuizForgeRepository(db, app)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun sampleCard(
        id: Long,
        question: String,
        dueOffsetMs: Long,
        lapses: Int
    ): CardWithOptions {
        val now = System.currentTimeMillis()
        return CardWithOptions(
            card = CardEntity(id = id, deckId = 1L, question = question, type = "single", explanation = "Exp $id"),
            options = listOf(
                OptionEntity(
                    id = id * 10 + 1,
                    cardId = id,
                    optionIndex = 0,
                    text = "Correct $id",
                    isCorrect = true,
                    dueDate = now + dueOffsetMs,
                    lapses = lapses
                ),
                OptionEntity(
                    id = id * 10 + 2,
                    cardId = id,
                    optionIndex = 1,
                    text = "Wrong $id",
                    isCorrect = false,
                    dueDate = now + dueOffsetMs,
                    lapses = 0
                )
            )
        )
    }

    @Test
    fun `buildInitialQueue respects DUE_ONLY WEAK_LAPSES and roundSize`() {
        val dueNoLapse = sampleCard(1L, "Due 1", dueOffsetMs = -60_000L, lapses = 0)
        val futureHighLapse = sampleCard(2L, "Future Weak", dueOffsetMs = 86_400_000L, lapses = 4)
        val dueWithLapse = sampleCard(3L, "Due Weak", dueOffsetMs = -10_000L, lapses = 2)

        val cards = listOf(dueNoLapse, futureHighLapse, dueWithLapse)

        val dueOnlyQueue = StudySessionEngine.buildInitialQueue(
            cards,
            StudySessionConfig(roundSize = null, filterMode = StudyFilterMode.DUE_ONLY)
        )
        assertEquals(2, dueOnlyQueue.size)
        assertTrue(dueOnlyQueue.none { it.card.id == 2L })

        val weakQueue = StudySessionEngine.buildInitialQueue(
            cards,
            StudySessionConfig(roundSize = 1, filterMode = StudyFilterMode.WEAK_LAPSES)
        )
        assertEquals(1, weakQueue.size)
        assertEquals(2L, weakQueue.first().card.id)
    }

    @Test
    fun `directAnswerMode skips AWAITING_REVEAL and captures missedCards and breakdowns`() {
        val c1 = sampleCard(1L, "Card One", dueOffsetMs = -10_000L, lapses = 0)
        val c2 = sampleCard(2L, "Card Two", dueOffsetMs = -5_000L, lapses = 0)

        val config = StudySessionConfig(
            roundSize = 2,
            filterMode = StudyFilterMode.ALL_DUE_FIRST,
            directAnswerMode = true
        )
        val engine = StudySessionEngine(
            repository = repository,
            sourceName = "Test",
            sourceType = "DECK",
            initialCards = listOf(c1, c2),
            config = config
        )

        // Starts immediately in ANSWERING without revealAnswers()
        val firstState = engine.currentQuestionState.value!!
        assertEquals(QuestionPhase.ANSWERING, firstState.phase)

        // Answer Card 1 cleanly
        val c1CorrectId = firstState.cardWithOptions.options.first { it.isCorrect }.id
        runBlocking { engine.onOptionSelected(c1CorrectId) }
        assertEquals(QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT, engine.currentQuestionState.value!!.phase)
        engine.nextQuestion()

        // Answer Card 2 wrong twice -> triggers COMPLETED_WRONG and re-queue
        val secondState = engine.currentQuestionState.value!!
        assertEquals(QuestionPhase.ANSWERING, secondState.phase)
        val c2WrongId = secondState.cardWithOptions.options.first { !it.isCorrect }.id
        runBlocking {
            engine.onOptionSelected(c2WrongId)
            engine.onOptionSelected(c2WrongId)
        }
        assertEquals(QuestionPhase.COMPLETED_WRONG, engine.currentQuestionState.value!!.phase)
        engine.nextQuestion()

        // Complete re-queued Card 2 cleanly
        val requeuedState = engine.currentQuestionState.value!!
        assertEquals(QuestionPhase.ANSWERING, requeuedState.phase)
        val c2CorrectId = requeuedState.cardWithOptions.options.first { it.isCorrect }.id
        runBlocking { engine.onOptionSelected(c2CorrectId) }
        engine.nextQuestion()

        val outcome = engine.sessionOutcome.value!!
        assertEquals(config, outcome.appliedConfig)
        assertEquals(1, outcome.missedCards.size)
        assertEquals(secondState.cardWithOptions.card.id, outcome.missedCards.first().card.id)
        assertEquals(2, outcome.questionBreakdowns.size)
        assertTrue(outcome.questionBreakdowns[0].wasCorrectFirstAttempt)
        assertFalse(outcome.questionBreakdowns[1].wasCorrectFirstAttempt)
        assertFalse(outcome.questionBreakdowns[1].wasCorrectedSecondAttempt)
    }
}
