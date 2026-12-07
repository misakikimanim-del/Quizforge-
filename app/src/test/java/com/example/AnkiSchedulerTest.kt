package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuizForgeDatabase
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.DailyStatEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.data.local.models.CardWithOptions
import com.example.data.repository.QuizForgeRepository
import com.example.domain.fsrs.AnkiAnalyticsCalculator
import com.example.domain.fsrs.AnkiRating
import com.example.domain.fsrs.AnkiScheduler
import com.example.domain.study.QuestionPhase
import com.example.domain.study.StudySessionConfig
import com.example.domain.study.StudySessionEngine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnkiSchedulerTest {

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
            db.deckDao().insertDeck(DeckEntity(id = 1L, name = "Internal Medicine", colorHex = "#651B9E"))
        }
        repository = QuizForgeRepository(db, app)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun makeCard(
        id: Long,
        queueState: Int = CardEntity.QUEUE_NEW,
        dueTimestamp: Long = 0L,
        dueStudyDay: Long = 0L,
        intervalDays: Int = 0,
        lapses: Int = 0,
        isSuspended: Boolean = false,
        isLeech: Boolean = false
    ): CardWithOptions {
        return CardWithOptions(
            card = CardEntity(
                id = id,
                deckId = 1L,
                question = "Question $id?",
                type = "single",
                explanation = "Explanation $id",
                queueState = queueState,
                dueTimestamp = dueTimestamp,
                dueStudyDay = dueStudyDay,
                intervalDays = intervalDays,
                isSuspended = isSuspended,
                isLeech = isLeech
            ),
            options = listOf(
                OptionEntity(
                    id = id * 10L + 1L,
                    cardId = id,
                    optionIndex = 0,
                    text = "Correct $id",
                    isCorrect = true,
                    dueDate = dueTimestamp,
                    lapses = lapses
                ),
                OptionEntity(
                    id = id * 10L + 2L,
                    cardId = id,
                    optionIndex = 1,
                    text = "Wrong $id",
                    isCorrect = false,
                    dueDate = dueTimestamp
                )
            )
        )
    }

    @Test
    fun `daily rollover boundary switches at 4 AM`() {
        val tz = TimeZone.getTimeZone("UTC")
        val beforeRollover = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 27, 3, 59, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val atRollover = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 27, 4, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val dayBefore = AnkiScheduler.currentStudyDay(beforeRollover, rolloverHour = 4, timeZone = tz)
        val dayAt = AnkiScheduler.currentStudyDay(atRollover, rolloverHour = 4, timeZone = tz)
        assertEquals(dayBefore + 1L, dayAt)
    }

    @Test
    fun `auto rating decision incorporates attempts, response speed, and reveal state`() {
        // Missed completely -> Again
        val missed = AnkiScheduler.suggestRatingWithReason(
            isFirstTryCorrect = false,
            isSecondTryCorrect = false,
            elapsedMs = 3_000L
        )
        assertEquals(AnkiRating.AGAIN, missed.rating)

        // Recovered on 2nd attempt -> Hard
        val secondTry = AnkiScheduler.suggestRatingWithReason(
            isFirstTryCorrect = false,
            isSecondTryCorrect = true,
            elapsedMs = 4_000L
        )
        assertEquals(AnkiRating.HARD, secondTry.rating)

        // Reveal-first fast recall (10s <= 12s) -> Easy; Direct mode at 10s (> 8s) -> Good
        val fastRevealFirst = AnkiScheduler.suggestRatingWithReason(
            isFirstTryCorrect = true,
            isSecondTryCorrect = false,
            elapsedMs = 10_000L,
            isDirectAnswerMode = false,
            preRevealThinkMs = 4_000L
        )
        assertEquals(AnkiRating.EASY, fastRevealFirst.rating)

        val tenSecDirect = AnkiScheduler.suggestRatingWithReason(
            isFirstTryCorrect = true,
            isSecondTryCorrect = false,
            elapsedMs = 10_000L,
            isDirectAnswerMode = true
        )
        assertEquals(AnkiRating.GOOD, tenSecDirect.rating)

        // Direct mode ultra-fast (5s <= 8s) -> Easy
        val fastDirect = AnkiScheduler.suggestRatingWithReason(
            isFirstTryCorrect = true,
            isSecondTryCorrect = false,
            elapsedMs = 5_000L,
            isDirectAnswerMode = true
        )
        assertEquals(AnkiRating.EASY, fastDirect.rating)

        // Heavy hesitation -> Hard even on 1st try
        val slowRecall = AnkiScheduler.suggestRatingWithReason(
            isFirstTryCorrect = true,
            isSecondTryCorrect = false,
            elapsedMs = 42_000L,
            isDirectAnswerMode = false
        )
        assertEquals(AnkiRating.HARD, slowRecall.rating)
    }

    @Test
    fun `daily queues respect new and review limits and exclude suspended cards`() {
        val now = System.currentTimeMillis()
        val today = AnkiScheduler.currentStudyDay(now, rolloverHour = 4)

        val cards = listOf(
            makeCard(1L, queueState = CardEntity.QUEUE_LEARNING, dueTimestamp = now - 5_000L),
            makeCard(2L, queueState = CardEntity.QUEUE_REVIEW, dueTimestamp = now - 5_000L, dueStudyDay = today, intervalDays = 7),
            makeCard(3L, queueState = CardEntity.QUEUE_REVIEW, dueTimestamp = now - 5_000L, dueStudyDay = today, intervalDays = 10),
            makeCard(4L, queueState = CardEntity.QUEUE_NEW),
            makeCard(5L, queueState = CardEntity.QUEUE_NEW),
            makeCard(6L, queueState = CardEntity.QUEUE_NEW, isSuspended = true)
        )

        val stat = DailyStatEntity(
            dateEpochDay = today,
            newCardsStudied = 1,
            reviewsCompleted = 1
        )
        val breakdown = AnkiScheduler.computeDailyQueueBreakdown(
            cards = cards,
            todayStat = stat,
            dailyNewLimit = 2,
            dailyReviewLimit = 2,
            now = now,
            rolloverHour = 4
        )
        assertEquals(1, breakdown.newDue)
        assertEquals(1, breakdown.learningDue)
        assertEquals(1, breakdown.reviewDue)
        assertEquals(1, breakdown.suspendedCount)
        assertEquals(3, breakdown.totalDue)

        val queue = AnkiScheduler.buildDailyStudyQueue(
            cards = cards,
            todayStat = stat,
            dailyNewLimit = 2,
            dailyReviewLimit = 2,
            now = now,
            rolloverHour = 4
        )
        assertEquals(listOf(1L, 2L, 4L), queue.map { it.card.id })
    }

    @Test
    fun `review lapse triggers relearning and leech flag at threshold`() {
        val now = System.currentTimeMillis()
        val today = AnkiScheduler.currentStudyDay(now, rolloverHour = 4)
        val card = makeCard(
            id = 20L,
            queueState = CardEntity.QUEUE_REVIEW,
            dueTimestamp = now - 10_000L,
            dueStudyDay = today,
            intervalDays = 14,
            lapses = 7
        )

        val res = AnkiScheduler.applyAnkiReview(
            cardWithOptions = card,
            rating = AnkiRating.AGAIN,
            leechThreshold = 8,
            now = now,
            rolloverHour = 4
        )
        assertEquals(CardEntity.QUEUE_RELEARNING, res.updatedCard.queueState)
        assertTrue(res.updatedCard.isLeech)
        assertTrue(res.becameLeechNow)
        assertTrue(res.isIntraSessionRequeue)
    }

    @Test
    fun `auto rating assigns suggestion and 1-tap override updates requeue cleanly`() = runBlocking {
        repository.saveCardWithOptions(
            deckId = 1L,
            question = "Card 1?",
            type = "single",
            options = listOf("Right 1" to true, "Wrong 1" to false),
            explanation = "Exp 1"
        )
        val c2Id = repository.saveCardWithOptions(
            deckId = 1L,
            question = "Card 2?",
            type = "single",
            options = listOf("Right 2" to true, "Wrong 2" to false),
            explanation = "Exp 2"
        )

        val engine = StudySessionEngine(
            repository = repository,
            sourceName = "Standard",
            sourceType = "DECK",
            initialCards = repository.getCardsWithOptionsForDeck(1L),
            config = StudySessionConfig(directAnswerMode = true)
        )
        val wrongOpt = engine.currentQuestionState.value!!.cardWithOptions.options.first { !it.isCorrect }.id
        engine.onOptionSelected(wrongOpt)
        engine.onOptionSelected(wrongOpt)
        val failedState = engine.currentQuestionState.value!!
        assertEquals(QuestionPhase.COMPLETED_WRONG, failedState.phase)
        assertEquals(AnkiRating.AGAIN, failedState.suggestedAnkiRating)
        assertEquals(AnkiRating.AGAIN, failedState.selectedAnkiRating)
        assertTrue(failedState.ratingPreviews.isNotEmpty())
        // Requeued copy added -> queue grows from 2 to 3
        assertEquals(3, engine.totalQueueSize)

        // Override missed new card from AGAIN -> EASY: graduates card and cancels unvisited intra-session retry
        engine.rateCurrentCard(AnkiRating.EASY)
        val overridden = engine.currentQuestionState.value!!
        assertEquals(AnkiRating.EASY, overridden.selectedAnkiRating)
        assertTrue(overridden.isRatingOverridden)
        assertEquals(2, engine.totalQueueSize)

        // Override back to AGAIN -> re-adds intra-session retry once
        engine.rateCurrentCard(AnkiRating.AGAIN)
        assertEquals(3, engine.totalQueueSize)

        // Advance to second card and answer first-try correctly -> assigns non-AGAIN auto rating
        engine.nextQuestion()
        val secondState = engine.currentQuestionState.value!!
        assertEquals(c2Id, secondState.cardWithOptions.card.id)
        val rightOpt = secondState.cardWithOptions.options.first { it.isCorrect }.id
        engine.onOptionSelected(rightOpt)
        val passedState = engine.currentQuestionState.value!!
        assertEquals(QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT, passedState.phase)
        assertNotNull(passedState.suggestedAnkiRating)
        assertFalse(passedState.suggestedAnkiRating == AnkiRating.AGAIN)
        assertEquals(passedState.suggestedAnkiRating, passedState.selectedAnkiRating)
    }

    @Test
    fun `analytics calculator computes maturity, 14-day forecast, and true retention`() {
        val now = System.currentTimeMillis()
        val today = AnkiScheduler.currentStudyDay(now, rolloverHour = 4)
        val cards = listOf(
            makeCard(1L, queueState = CardEntity.QUEUE_NEW),
            makeCard(2L, queueState = CardEntity.QUEUE_LEARNING, dueTimestamp = now),
            makeCard(3L, queueState = CardEntity.QUEUE_REVIEW, dueStudyDay = today, intervalDays = 5),
            makeCard(4L, queueState = CardEntity.QUEUE_REVIEW, dueStudyDay = today + 3, intervalDays = 28, isLeech = true),
            makeCard(5L, queueState = CardEntity.QUEUE_REVIEW, isSuspended = true)
        )

        val maturity = AnkiAnalyticsCalculator.computeMaturityBreakdown(cards)
        assertEquals(1, maturity.newCount)
        assertEquals(1, maturity.learningCount)
        assertEquals(1, maturity.youngCount)
        assertEquals(1, maturity.matureCount)
        assertEquals(1, maturity.suspendedCount)
        assertEquals(1, maturity.leechCount)

        val forecast = AnkiAnalyticsCalculator.computeForecast(cards, days = 14, now = now, rolloverHour = 4)
        assertEquals(14, forecast.size)
        assertEquals(1, forecast[0].reviewCount)
        assertEquals(1, forecast[0].learningCount)
        assertEquals(1, forecast[3].reviewCount)

        val retention = AnkiAnalyticsCalculator.computeTrueRetention(
            dailyStats = listOf(
                DailyStatEntity(dateEpochDay = today, reviewsCompleted = 20, reviewedCorrect = 17, lapsesCount = 3)
            ),
            cards = cards
        )
        assertEquals(85, retention.trueRetentionPercent)
        assertEquals(20, retention.totalReviews)
        assertEquals(3, retention.totalLapses)
    }
}
