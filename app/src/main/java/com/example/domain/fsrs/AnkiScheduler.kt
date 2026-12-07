package com.example.domain.fsrs

import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.DailyStatEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import com.example.data.local.entities.OptionEntity
import com.example.data.local.models.CardWithOptions
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.toHierarchyFolder
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class AnkiRating(val id: String, val label: String) {
    AGAIN("again", "Again"),
    HARD("hard", "Hard"),
    GOOD("good", "Good"),
    EASY("easy", "Easy");

    companion object {
        fun fromId(id: String?): AnkiRating? =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

data class DailyQueueBreakdown(
    val newDue: Int = 0,
    val learningDue: Int = 0,
    val reviewDue: Int = 0,
    val suspendedCount: Int = 0,
    val leechCount: Int = 0
) {
    val totalDue: Int get() = newDue + learningDue + reviewDue
}

data class AnkiScheduleResult(
    val updatedCard: CardEntity,
    val updatedOptions: List<OptionEntity>,
    val intervalLabel: String,
    val isIntraSessionRequeue: Boolean,
    val becameLeechNow: Boolean,
    val countedAsNew: Boolean,
    val countedAsReview: Boolean,
    val countedAsLapse: Boolean
)

data class ResolvedDailyQueuePlan(
    val todayQueue: List<CardWithOptions>,
    val backlogQueue: List<CardWithOptions>,
    val newlyLockedIdsToPersist: List<Long>?,
    val estimatedBacklogDays: Int,
    val pausedEligibleDueCount: Int
)

object AnkiScheduler {
    const val MILLIS_PER_DAY = 24L * 60 * 60 * 1000L
    const val MILLIS_PER_MINUTE = 60_000L
    val LEARNING_STEPS_MINUTES = listOf(1, 10)
    val RELEARNING_STEPS_MINUTES = listOf(10)
    const val GRADUATING_INTERVAL_DAYS = 1
    const val EASY_INTERVAL_DAYS = 4

    /**
     * Computes the current logical study day adjusted for the user's configured rollover hour (e.g., 4:00 AM).
     */
    fun currentStudyDay(
        nowMillis: Long = System.currentTimeMillis(),
        rolloverHour: Int = 4,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val safeHour = rolloverHour.coerceIn(0, 23)
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            if (get(Calendar.HOUR_OF_DAY) < safeHour) {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offsetMillis = timeZone.getOffset(cal.timeInMillis)
        return (cal.timeInMillis + offsetMillis) / MILLIS_PER_DAY
    }

    /**
     * Converts a study day into the epoch timestamp of that study day's rollover unlock (e.g. 4:00 AM local).
     */
    fun studyDayStartMillis(
        studyDay: Long,
        rolloverHour: Int = 4,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val safeHour = rolloverHour.coerceIn(0, 23)
        val approxUtcMidnight = studyDay * MILLIS_PER_DAY
        val offsetMillis = timeZone.getOffset(approxUtcMidnight)
        return approxUtcMidnight - offsetMillis + (safeHour * 3_600_000L)
    }

    fun formatIntervalLabel(days: Int = 0, minutes: Int = 0): String {
        if (minutes > 0) {
            return when {
                minutes <= 1 -> "1m"
                minutes < 60 -> "${minutes}m"
                else -> "${minutes / 60}h"
            }
        }
        val safeDays = days.coerceAtLeast(1)
        return when {
            safeDays < 30 -> "${safeDays}d"
            safeDays < 365 -> {
                val months = (safeDays / 30.0 * 10.0).roundToInt() / 10.0
                "${months.toString().removeSuffix(".0")}mo"
            }
            else -> {
                val years = (safeDays / 365.0 * 10.0).roundToInt() / 10.0
                "${years.toString().removeSuffix(".0")}y"
            }
        }
    }

    data class AutoRatingDecision(
        val rating: AnkiRating,
        val reason: String
    )

    fun suggestRating(
        isFirstTryCorrect: Boolean,
        isSecondTryCorrect: Boolean,
        elapsedMs: Long,
        isDirectAnswerMode: Boolean = false,
        preRevealThinkMs: Long = 0L
    ): AnkiRating = suggestRatingWithReason(
        isFirstTryCorrect = isFirstTryCorrect,
        isSecondTryCorrect = isSecondTryCorrect,
        elapsedMs = elapsedMs,
        isDirectAnswerMode = isDirectAnswerMode,
        preRevealThinkMs = preRevealThinkMs
    ).rating

    fun suggestRatingWithReason(
        isFirstTryCorrect: Boolean,
        isSecondTryCorrect: Boolean,
        elapsedMs: Long,
        isDirectAnswerMode: Boolean = false,
        preRevealThinkMs: Long = 0L
    ): AutoRatingDecision {
        return when {
            !isFirstTryCorrect && !isSecondTryCorrect ->
                AutoRatingDecision(AnkiRating.AGAIN, "Missed")
            isSecondTryCorrect ->
                AutoRatingDecision(AnkiRating.HARD, "2nd try")
            isDirectAnswerMode -> when {
                elapsedMs in 1L..8_000L -> AutoRatingDecision(AnkiRating.EASY, "Fast direct")
                elapsedMs > 28_000L -> AutoRatingDecision(AnkiRating.HARD, "Slow direct")
                else -> AutoRatingDecision(AnkiRating.GOOD, "Direct recall")
            }
            else -> when {
                elapsedMs in 1L..12_000L && preRevealThinkMs <= 20_000L ->
                    AutoRatingDecision(AnkiRating.EASY, "Fast recall")
                elapsedMs > 35_000L || preRevealThinkMs > 45_000L ->
                    AutoRatingDecision(AnkiRating.HARD, "Slow recall")
                else ->
                    AutoRatingDecision(AnkiRating.GOOD, "Solid recall")
            }
        }
    }

    fun previewIntervals(
        cardWithOptions: CardWithOptions,
        now: Long = System.currentTimeMillis(),
        rolloverHour: Int = 4
    ): Map<AnkiRating, String> {
        return AnkiRating.entries.associateWith { rating ->
            applyAnkiReview(
                cardWithOptions = cardWithOptions,
                rating = rating,
                leechThreshold = Int.MAX_VALUE,
                now = now,
                rolloverHour = rolloverHour,
                syncOptionsDueDate = false
            ).intervalLabel
        }
    }

    fun applyAnkiReview(
        cardWithOptions: CardWithOptions,
        rating: AnkiRating,
        leechThreshold: Int = 8,
        now: Long = System.currentTimeMillis(),
        rolloverHour: Int = 4,
        syncOptionsDueDate: Boolean = true
    ): AnkiScheduleResult {
        val card = cardWithOptions.card
        val options = cardWithOptions.options
        val todayStudyDay = currentStudyDay(now, rolloverHour)
        val inferredDays = card.intervalDays.takeIf { it > 0 }
            ?: options.filter { it.stability > 0.0 }.map { it.stability }.average()
                .takeIf { !it.isNaN() && it > 0.0 }?.roundToInt()?.coerceAtLeast(1)
            ?: 1

        var nextQueueState = card.queueState
        var nextStepIndex = card.learningStepIndex
        var nextIntervalDays = card.intervalDays
        var nextDueTimestamp = now
        var nextDueStudyDay = todayStudyDay
        var isIntraSessionRequeue = false
        var intervalLabel = "1d"
        var countedAsNew = false
        var countedAsReview = false
        var countedAsLapse = false

        when (card.queueState) {
            CardEntity.QUEUE_NEW, CardEntity.QUEUE_LEARNING -> {
                countedAsNew = card.queueState == CardEntity.QUEUE_NEW
                when (rating) {
                    AnkiRating.AGAIN -> {
                        nextQueueState = CardEntity.QUEUE_LEARNING
                        nextStepIndex = 0
                        nextIntervalDays = 0
                        nextDueTimestamp = now + LEARNING_STEPS_MINUTES[0] * MILLIS_PER_MINUTE
                        nextDueStudyDay = todayStudyDay
                        isIntraSessionRequeue = true
                        intervalLabel = formatIntervalLabel(minutes = LEARNING_STEPS_MINUTES[0])
                    }
                    AnkiRating.HARD -> {
                        val minutes = if (card.learningStepIndex == 0) 6 else LEARNING_STEPS_MINUTES.last()
                        nextQueueState = CardEntity.QUEUE_LEARNING
                        nextStepIndex = card.learningStepIndex.coerceIn(0, LEARNING_STEPS_MINUTES.lastIndex)
                        nextIntervalDays = 0
                        nextDueTimestamp = now + minutes * MILLIS_PER_MINUTE
                        nextDueStudyDay = todayStudyDay
                        isIntraSessionRequeue = true
                        intervalLabel = formatIntervalLabel(minutes = minutes)
                    }
                    AnkiRating.GOOD -> {
                        val nextStep = card.learningStepIndex + 1
                        if (card.queueState == CardEntity.QUEUE_NEW && LEARNING_STEPS_MINUTES.size > 1) {
                            // First Good on New moves to 10m step; second Good graduates to 1d
                            nextQueueState = CardEntity.QUEUE_LEARNING
                            nextStepIndex = 1
                            nextIntervalDays = 0
                            nextDueTimestamp = now + LEARNING_STEPS_MINUTES[1] * MILLIS_PER_MINUTE
                            nextDueStudyDay = todayStudyDay
                            isIntraSessionRequeue = true
                            intervalLabel = formatIntervalLabel(minutes = LEARNING_STEPS_MINUTES[1])
                        } else if (nextStep < LEARNING_STEPS_MINUTES.size) {
                            val minutes = LEARNING_STEPS_MINUTES[nextStep]
                            nextQueueState = CardEntity.QUEUE_LEARNING
                            nextStepIndex = nextStep
                            nextIntervalDays = 0
                            nextDueTimestamp = now + minutes * MILLIS_PER_MINUTE
                            nextDueStudyDay = todayStudyDay
                            isIntraSessionRequeue = true
                            intervalLabel = formatIntervalLabel(minutes = minutes)
                        } else {
                            nextQueueState = CardEntity.QUEUE_REVIEW
                            nextStepIndex = 0
                            nextIntervalDays = GRADUATING_INTERVAL_DAYS
                            nextDueStudyDay = todayStudyDay + GRADUATING_INTERVAL_DAYS
                            nextDueTimestamp = studyDayStartMillis(nextDueStudyDay, rolloverHour)
                            isIntraSessionRequeue = false
                            intervalLabel = formatIntervalLabel(days = GRADUATING_INTERVAL_DAYS)
                        }
                    }
                    AnkiRating.EASY -> {
                        nextQueueState = CardEntity.QUEUE_REVIEW
                        nextStepIndex = 0
                        nextIntervalDays = EASY_INTERVAL_DAYS
                        nextDueStudyDay = todayStudyDay + EASY_INTERVAL_DAYS
                        nextDueTimestamp = studyDayStartMillis(nextDueStudyDay, rolloverHour)
                        isIntraSessionRequeue = false
                        intervalLabel = formatIntervalLabel(days = EASY_INTERVAL_DAYS)
                    }
                }
            }

            CardEntity.QUEUE_RELEARNING -> {
                when (rating) {
                    AnkiRating.AGAIN -> {
                        nextQueueState = CardEntity.QUEUE_RELEARNING
                        nextStepIndex = 0
                        nextDueTimestamp = now + LEARNING_STEPS_MINUTES[0] * MILLIS_PER_MINUTE
                        nextDueStudyDay = todayStudyDay
                        isIntraSessionRequeue = true
                        intervalLabel = formatIntervalLabel(minutes = LEARNING_STEPS_MINUTES[0])
                    }
                    AnkiRating.HARD -> {
                        val minutes = RELEARNING_STEPS_MINUTES.first()
                        nextQueueState = CardEntity.QUEUE_RELEARNING
                        nextDueTimestamp = now + minutes * MILLIS_PER_MINUTE
                        nextDueStudyDay = todayStudyDay
                        isIntraSessionRequeue = true
                        intervalLabel = formatIntervalLabel(minutes = minutes)
                    }
                    AnkiRating.GOOD -> {
                        val gradDays = max(1, (inferredDays * 0.5).roundToInt())
                        nextQueueState = CardEntity.QUEUE_REVIEW
                        nextStepIndex = 0
                        nextIntervalDays = gradDays
                        nextDueStudyDay = todayStudyDay + gradDays
                        nextDueTimestamp = studyDayStartMillis(nextDueStudyDay, rolloverHour)
                        isIntraSessionRequeue = false
                        intervalLabel = formatIntervalLabel(days = gradDays)
                    }
                    AnkiRating.EASY -> {
                        val gradDays = max(2, inferredDays + 1)
                        nextQueueState = CardEntity.QUEUE_REVIEW
                        nextStepIndex = 0
                        nextIntervalDays = gradDays
                        nextDueStudyDay = todayStudyDay + gradDays
                        nextDueTimestamp = studyDayStartMillis(nextDueStudyDay, rolloverHour)
                        isIntraSessionRequeue = false
                        intervalLabel = formatIntervalLabel(days = gradDays)
                    }
                }
            }

            else -> { // CardEntity.QUEUE_REVIEW
                countedAsReview = true
                when (rating) {
                    AnkiRating.AGAIN -> {
                        countedAsLapse = true
                        nextQueueState = CardEntity.QUEUE_RELEARNING
                        nextStepIndex = 0
                        nextIntervalDays = max(1, (inferredDays * 0.25).roundToInt())
                        nextDueTimestamp = now + LEARNING_STEPS_MINUTES[0] * MILLIS_PER_MINUTE
                        nextDueStudyDay = todayStudyDay
                        isIntraSessionRequeue = true
                        intervalLabel = formatIntervalLabel(minutes = LEARNING_STEPS_MINUTES[0])
                    }
                    AnkiRating.HARD -> {
                        val nextDays = max(inferredDays + 1, (inferredDays * 1.2).roundToInt()).coerceAtMost(3650)
                        nextQueueState = CardEntity.QUEUE_REVIEW
                        nextStepIndex = 0
                        nextIntervalDays = nextDays
                        nextDueStudyDay = todayStudyDay + nextDays
                        nextDueTimestamp = studyDayStartMillis(nextDueStudyDay, rolloverHour)
                        isIntraSessionRequeue = false
                        intervalLabel = formatIntervalLabel(days = nextDays)
                    }
                    AnkiRating.GOOD -> {
                        val nextDays = max(inferredDays + 1, (inferredDays * 2.2).roundToInt()).coerceAtMost(3650)
                        nextQueueState = CardEntity.QUEUE_REVIEW
                        nextStepIndex = 0
                        nextIntervalDays = nextDays
                        nextDueStudyDay = todayStudyDay + nextDays
                        nextDueTimestamp = studyDayStartMillis(nextDueStudyDay, rolloverHour)
                        isIntraSessionRequeue = false
                        intervalLabel = formatIntervalLabel(days = nextDays)
                    }
                    AnkiRating.EASY -> {
                        val nextDays = max(inferredDays + 2, (inferredDays * 3.0).roundToInt()).coerceAtMost(3650)
                        nextQueueState = CardEntity.QUEUE_REVIEW
                        nextStepIndex = 0
                        nextIntervalDays = nextDays
                        nextDueStudyDay = todayStudyDay + nextDays
                        nextDueTimestamp = studyDayStartMillis(nextDueStudyDay, rolloverHour)
                        isIntraSessionRequeue = false
                        intervalLabel = formatIntervalLabel(days = nextDays)
                    }
                }
            }
        }

        val totalLapsesAfter = cardWithOptions.totalLapses + if (countedAsLapse) 1 else 0
        val wasLeech = card.isLeech
        val shouldBeLeech = wasLeech || totalLapsesAfter >= leechThreshold
        val updatedCard = card.copy(
            queueState = nextQueueState,
            dueTimestamp = nextDueTimestamp,
            dueStudyDay = nextDueStudyDay,
            intervalDays = nextIntervalDays,
            learningStepIndex = nextStepIndex,
            isLeech = shouldBeLeech,
            updatedAt = now
        )

        val updatedOptions = if (!syncOptionsDueDate) {
            options
        } else {
            options.map { opt ->
                val targetStability = if (nextIntervalDays > 0) {
                    max(opt.stability, nextIntervalDays.toDouble())
                } else {
                    max(0.4, opt.stability)
                }
                opt.copy(
                    dueDate = nextDueTimestamp,
                    state = nextQueueState,
                    stability = (targetStability * 100.0).roundToLong() / 100.0,
                    lastReview = opt.lastReview ?: now
                )
            }
        }

        return AnkiScheduleResult(
            updatedCard = updatedCard,
            updatedOptions = updatedOptions,
            intervalLabel = intervalLabel,
            isIntraSessionRequeue = isIntraSessionRequeue,
            becameLeechNow = !wasLeech && shouldBeLeech,
            countedAsNew = countedAsNew,
            countedAsReview = countedAsReview,
            countedAsLapse = countedAsLapse
        )
    }

    fun computeDailyQueueBreakdown(
        cards: List<CardWithOptions>,
        todayStat: DailyStatEntity?,
        dailyNewLimit: Int,
        dailyReviewLimit: Int,
        now: Long = System.currentTimeMillis(),
        rolloverHour: Int = 4
    ): DailyQueueBreakdown {
        val active = cards.filter { !it.card.isSuspended }
        val suspendedCount = cards.count { it.card.isSuspended }
        val leechCount = cards.count { it.card.isLeech }

        val remainingNew = (dailyNewLimit - (todayStat?.newCardsStudied ?: 0)).coerceAtLeast(0)
        val remainingReview = (dailyReviewLimit - (todayStat?.reviewsCompleted ?: 0)).coerceAtLeast(0)

        val rawNew = active.count { it.isNewCard && it.isDueAt(now, rolloverHour) }
        val rawLearning = active.count { it.isLearningCard && it.isDueAt(now, rolloverHour) }
        val rawReview = active.count { it.isReviewCard && it.isDueAt(now, rolloverHour) }

        return DailyQueueBreakdown(
            newDue = rawNew.coerceAtMost(remainingNew),
            learningDue = rawLearning,
            reviewDue = rawReview.coerceAtMost(remainingReview),
            suspendedCount = suspendedCount,
            leechCount = leechCount
        )
    }

    fun buildDailyStudyQueue(
        cards: List<CardWithOptions>,
        todayStat: DailyStatEntity?,
        dailyNewLimit: Int,
        dailyReviewLimit: Int,
        now: Long = System.currentTimeMillis(),
        rolloverHour: Int = 4
    ): List<CardWithOptions> {
        val active = cards.filter { !it.card.isSuspended }
        val remainingNew = (dailyNewLimit - (todayStat?.newCardsStudied ?: 0)).coerceAtLeast(0)
        val remainingReview = (dailyReviewLimit - (todayStat?.reviewsCompleted ?: 0)).coerceAtLeast(0)

        val learningDue = active
            .filter { it.isLearningCard && it.isDueAt(now, rolloverHour) }
            .sortedBy { it.card.dueTimestamp }

        val reviewDue = active
            .filter { it.isReviewCard && it.isDueAt(now, rolloverHour) }
            .sortedWith(
                compareBy<CardWithOptions> { it.card.dueStudyDay }
                    .thenBy { it.effectiveDueDate }
            )
            .take(remainingReview)

        val newDue = active
            .filter { it.isNewCard && it.isDueAt(now, rolloverHour) }
            .sortedBy { it.card.createdAt }
            .take(remainingNew)

        return learningDue + reviewDue + newDue
    }

    fun appendRecentOutcome(existing: String, passed: Boolean, maxEntries: Int = 5): String {
        val current = existing.split(",")
            .map { it.trim() }
            .filter { it == "0" || it == "1" }
        val updated = (current + if (passed) "1" else "0").takeLast(maxEntries)
        return updated.joinToString(",")
    }

    fun computeRecentAccuracy(recentOutcomes: String): Double {
        val entries = recentOutcomes.split(",")
            .map { it.trim() }
            .filter { it == "0" || it == "1" }
        if (entries.isEmpty()) return 1.0
        val passedCount = entries.count { it == "1" }
        return passedCount.toDouble() / entries.size.toDouble()
    }

    fun computeOverdueRatio(card: CardEntity, todayStudyDay: Long): Double {
        if (card.queueState != CardEntity.QUEUE_REVIEW) return 0.0
        val effectiveDueDay = if (card.dueStudyDay > 0L) card.dueStudyDay else todayStudyDay
        val daysOverdue = (todayStudyDay - effectiveDueDay).coerceAtLeast(0L)
        return daysOverdue.toDouble() / max(1, card.intervalDays).toDouble()
    }

    /**
     * Stage C2 + F1 + C4:
     * 1. Excludes paused cards/decks/folders and suspended cards.
     * 2. Always prioritizes today's lapsed/relearning cards first.
     * 3. Orders non-lapsed due cards by:
     *    - Overdue ratio desc (days_overdue / interval)
     *    - Recent accuracy tiebreaker asc (recent misses first)
     *    - Due timestamp asc
     * 4. Interleaves across top-level folders proportionally (2x weight when top-level folder has exam within 14 days).
     * 5. Locks Today's Queue once per study day (returning unreviewed locked items + any newly lapsed cards on reopen).
     */
    fun resolveLockedDailyQueuePlan(
        cards: List<CardWithOptions>,
        decksById: Map<Long, DeckEntity>,
        foldersById: Map<Long, FolderEntity>,
        folderDeckCrossRefs: List<FolderDeckCrossRef>,
        todayStat: DailyStatEntity?,
        dailyNewLimit: Int,
        dailyReviewLimit: Int,
        existingLockedIdsForToday: List<Long>?,
        now: Long = System.currentTimeMillis(),
        rolloverHour: Int = 4,
        todayEpochDay: Long = now / MILLIS_PER_DAY
    ): ResolvedDailyQueuePlan {
        val hierarchyById = foldersById.mapValues { it.value.toHierarchyFolder() }
        val folderIdsByDeck = folderDeckCrossRefs.groupBy({ it.deckId }, { it.folderId })

        val topFolderByDeckId = decksById.keys.associateWith { deckId ->
            val directFolderId = folderIdsByDeck[deckId]?.firstOrNull { hierarchyById.containsKey(it) }
            if (directFolderId != null) {
                FolderHierarchyHelper.topLevelAncestor(directFolderId, hierarchyById)
            } else {
                null
            }
        }

        val activeDue = mutableListOf<CardWithOptions>()
        var pausedEligibleDueCount = 0

        for (cwo in cards) {
            if (cwo.card.isSuspended) continue
            if (!cwo.isDueAt(now, rolloverHour)) continue
            val deck = decksById[cwo.card.deckId]
            val isPaused = if (deck != null) {
                FolderHierarchyHelper.isDeckEffectivelyPaused(
                    deck = deck,
                    linkedFolderIds = folderIdsByDeck[deck.id].orEmpty(),
                    foldersById = hierarchyById,
                    todayEpochDay = todayEpochDay
                )
            } else {
                false
            }
            if (isPaused) {
                pausedEligibleDueCount++
            } else {
                activeDue.add(cwo)
            }
        }

        val todayStudyDay = currentStudyDay(now, rolloverHour)
        val prioritizedAll = buildPriorityOrderedCards(
            dueCards = activeDue,
            topFolderByDeckId = topFolderByDeckId,
            todayStudyDay = todayStudyDay,
            todayEpochDay = todayEpochDay
        )
        val activeDueById = activeDue.associateBy { it.card.id }

        if (existingLockedIdsForToday == null) {
            val remainingNew = (dailyNewLimit - (todayStat?.newCardsStudied ?: 0)).coerceAtLeast(0)
            val remainingReview = (dailyReviewLimit - (todayStat?.reviewsCompleted ?: 0)).coerceAtLeast(0)

            val lapsedCards = prioritizedAll.filter { it.card.queueState == CardEntity.QUEUE_RELEARNING }
            val nonLapsedLearningAndReview = prioritizedAll.filter {
                it.card.queueState == CardEntity.QUEUE_LEARNING || it.isReviewCard
            }
            val newCards = prioritizedAll.filter { it.isNewCard }

            val cappedReviewLearning = nonLapsedLearningAndReview.take(remainingReview)
            val cappedNew = newCards.take(remainingNew)
            val todayQueue = (lapsedCards + cappedReviewLearning + cappedNew).distinctBy { it.card.id }
            val todayIdSet = todayQueue.map { it.card.id }.toSet()
            val backlogQueue = prioritizedAll.filter { it.card.id !in todayIdSet }
            val estimatedDays = if (backlogQueue.isEmpty()) {
                0
            } else {
                ceil(backlogQueue.size.toDouble() / max(1, dailyReviewLimit).toDouble()).toInt()
            }
            return ResolvedDailyQueuePlan(
                todayQueue = todayQueue,
                backlogQueue = backlogQueue,
                newlyLockedIdsToPersist = todayQueue.map { it.card.id },
                estimatedBacklogDays = estimatedDays,
                pausedEligibleDueCount = pausedEligibleDueCount
            )
        } else {
            val lockedSet = existingLockedIdsForToday.toSet()
            val remainingLocked = existingLockedIdsForToday.mapNotNull { activeDueById[it] }
            val newlyLapsedUrgent = prioritizedAll.filter {
                it.card.queueState == CardEntity.QUEUE_RELEARNING && it.card.id !in lockedSet
            }
            val todayQueue = (newlyLapsedUrgent + remainingLocked).distinctBy { it.card.id }
            val todayIdSet = todayQueue.map { it.card.id }.toSet()
            val backlogQueue = prioritizedAll.filter { it.card.id !in todayIdSet }
            val estimatedDays = if (backlogQueue.isEmpty()) {
                0
            } else {
                ceil(backlogQueue.size.toDouble() / max(1, dailyReviewLimit).toDouble()).toInt()
            }
            return ResolvedDailyQueuePlan(
                todayQueue = todayQueue,
                backlogQueue = backlogQueue,
                newlyLockedIdsToPersist = null,
                estimatedBacklogDays = estimatedDays,
                pausedEligibleDueCount = pausedEligibleDueCount
            )
        }
    }

    fun buildPriorityOrderedCards(
        dueCards: List<CardWithOptions>,
        topFolderByDeckId: Map<Long, com.example.domain.hierarchy.HierarchyFolder?>,
        todayStudyDay: Long,
        todayEpochDay: Long
    ): List<CardWithOptions> {
        if (dueCards.size <= 1) return dueCards

        val lapsed = dueCards.filter { it.card.queueState == CardEntity.QUEUE_RELEARNING }
            .sortedWith(
                compareBy<CardWithOptions> { it.card.dueTimestamp }
                    .thenBy { computeRecentAccuracy(it.card.recentOutcomes) }
            )

        val nonLapsed = dueCards.filter { it.card.queueState != CardEntity.QUEUE_RELEARNING }
        val itemComparator = compareByDescending<CardWithOptions> {
            computeOverdueRatio(it.card, todayStudyDay)
        }.thenBy {
            computeRecentAccuracy(it.card.recentOutcomes)
        }.thenBy {
            if (it.isNewCard) Long.MAX_VALUE else it.effectiveDueDate
        }.thenBy {
            it.card.createdAt
        }

        val bucketsByTopFolder = nonLapsed
            .groupBy { topFolderByDeckId[it.card.deckId]?.id ?: -1L }
            .mapValues { (_, list) -> ArrayDeque(list.sortedWith(itemComparator)) }

        if (bucketsByTopFolder.size <= 1) {
            return lapsed + bucketsByTopFolder.values.flatMap { it.toList() }
        }

        // Smooth weighted round-robin (deficit round robin) proportional to bucket size * exam boost (2x)
        data class WeightedBucket(
            val key: Long,
            val queue: ArrayDeque<CardWithOptions>,
            val weight: Double,
            var currentDebt: Double = 0.0
        )

        val topFolderLookup = topFolderByDeckId.values.filterNotNull().associateBy { it.id }
        val activeBuckets = bucketsByTopFolder.map { (folderId, queue) ->
            val topFolder = if (folderId > 0) topFolderLookup[folderId] else null
            val examMultiplier = if (FolderHierarchyHelper.hasUpcomingExamBoost(topFolder, todayEpochDay)) 2.0 else 1.0
            WeightedBucket(
                key = folderId,
                queue = queue,
                weight = (queue.size.coerceAtLeast(1) * examMultiplier)
            )
        }.toMutableList()

        val interleaved = ArrayList<CardWithOptions>(nonLapsed.size)
        val totalWeight = activeBuckets.sumOf { it.weight }.coerceAtLeast(1.0)
        while (activeBuckets.isNotEmpty()) {
            var chosen: WeightedBucket? = null
            for (bucket in activeBuckets) {
                bucket.currentDebt += bucket.weight
                if (chosen == null || bucket.currentDebt > chosen.currentDebt) {
                    chosen = bucket
                }
            }
            if (chosen == null) break
            val nextCard = chosen.queue.removeFirstOrNull()
            if (nextCard != null) {
                interleaved.add(nextCard)
                chosen.currentDebt -= totalWeight
            }
            if (chosen.queue.isEmpty()) {
                activeBuckets.remove(chosen)
            }
        }

        return lapsed + interleaved
    }
}
