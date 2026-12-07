package com.example.domain.station

import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.StationAttemptEntity
import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationEntity
import com.example.domain.fsrs.AnkiRating
import com.example.domain.fsrs.AnkiScheduler
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class StationScoreResult(
    val overallPercent: Int,
    val totalConcepts: Int,
    val confirmedFoundCount: Int,
    val confirmedMissedCount: Int,
    val confirmedUnsureCount: Int,
    val criticalMissedCount: Int,
    val cappedByCritical: Boolean,
    val band: StationBand,
    val sectionPercentages: Map<String, Int>,
    val suggestedRating: AnkiRating
)

object StationScorer {

    fun evaluateConfirmedScore(
        concepts: List<StationConceptEntity>,
        confirmedStates: Map<String, ConceptMatchState>,
        passThreshold: Int = 70,
        borderlineThreshold: Int = 50
    ): StationScoreResult {
        if (concepts.isEmpty()) {
            return StationScoreResult(
                overallPercent = 100,
                totalConcepts = 0,
                confirmedFoundCount = 0,
                confirmedMissedCount = 0,
                confirmedUnsureCount = 0,
                criticalMissedCount = 0,
                cappedByCritical = false,
                band = StationBand.PASS,
                sectionPercentages = emptyMap(),
                suggestedRating = AnkiRating.GOOD
            )
        }

        val foundCount = concepts.count {
            (confirmedStates[it.conceptId] ?: ConceptMatchState.NOT_FOUND) == ConceptMatchState.FOUND
        }
        val unsureCount = concepts.count {
            confirmedStates[it.conceptId] == ConceptMatchState.UNSURE
        }
        val missedCount = concepts.count {
            (confirmedStates[it.conceptId] ?: ConceptMatchState.NOT_FOUND) == ConceptMatchState.NOT_FOUND
        }
        val criticalMissed = concepts.count {
            it.critical && (confirmedStates[it.conceptId] ?: ConceptMatchState.NOT_FOUND) != ConceptMatchState.FOUND
        }

        val overallPercent = ((foundCount.toFloat() / concepts.size.toFloat()) * 100f).roundToInt()

        val sectionPercentages = concepts.groupBy { it.section }
            .mapValues { (_, secConcepts) ->
                val secFound = secConcepts.count {
                    (confirmedStates[it.conceptId] ?: ConceptMatchState.NOT_FOUND) == ConceptMatchState.FOUND
                }
                ((secFound.toFloat() / secConcepts.size.toFloat()) * 100f).roundToInt()
            }

        val rawBand = when {
            overallPercent >= passThreshold -> StationBand.PASS
            overallPercent >= borderlineThreshold -> StationBand.BORDERLINE
            else -> StationBand.FAIL
        }

        val cappedByCritical = criticalMissed > 0 && rawBand == StationBand.PASS
        val finalBand = if (cappedByCritical) StationBand.BORDERLINE else rawBand

        val suggestedRating = when {
            finalBand == StationBand.FAIL || criticalMissed >= 2 -> AnkiRating.AGAIN
            finalBand == StationBand.BORDERLINE || cappedByCritical -> AnkiRating.HARD
            overallPercent >= 88 -> AnkiRating.EASY
            else -> AnkiRating.GOOD
        }

        return StationScoreResult(
            overallPercent = overallPercent,
            totalConcepts = concepts.size,
            confirmedFoundCount = foundCount,
            confirmedMissedCount = missedCount,
            confirmedUnsureCount = unsureCount,
            criticalMissedCount = criticalMissed,
            cappedByCritical = cappedByCritical,
            band = finalBand,
            sectionPercentages = sectionPercentages,
            suggestedRating = suggestedRating
        )
    }

    /**
     * Checks whether a given content level (1..4) is naturally unlocked from confirmed scores >70%
     * across >= 2 attempts on prior/current levels, or via manual override.
     */
    fun isContentLevelUnlocked(
        level: Int,
        attempts: List<StationAttemptEntity>,
        manualOverride: Boolean
    ): Boolean {
        if (level <= 1 || manualOverride) return true
        val qualifiedAttempts = attempts.count {
            it.contentLevel >= (level - 1) && it.confirmedScorePercent >= 70
        }
        return qualifiedAttempts >= 2
    }

    /**
     * Checks whether Pressure support mode is unlocked (>= 2 attempts >= 70% overall, or manual override).
     */
    fun isSupportModeUnlocked(
        mode: StationSupportMode,
        attempts: List<StationAttemptEntity>,
        manualOverride: Boolean
    ): Boolean {
        if (mode != StationSupportMode.PRESSURE || manualOverride) return true
        return attempts.count { it.confirmedScorePercent >= 70 } >= 2
    }

    data class StationScheduleOutcome(
        val updatedStation: StationEntity,
        val intervalLabel: String
    )

    fun scheduleStationReview(
        station: StationEntity,
        rating: AnkiRating,
        nowMillis: Long = System.currentTimeMillis(),
        rolloverHour: Int = 4
    ): StationScheduleOutcome {
        val todayStudyDay = AnkiScheduler.currentStudyDay(nowMillis, rolloverHour)
        val currentInterval = station.intervalDays.takeIf { it > 0 } ?: 1
        var nextQueueState = station.queueState
        var nextIntervalDays = station.intervalDays
        var nextDueStudyDay = todayStudyDay
        var nextDueTimestamp = nowMillis
        var nextLapses = station.lapses
        var label = "1d"

        when (rating) {
            AnkiRating.AGAIN -> {
                if (station.queueState == CardEntity.QUEUE_REVIEW) {
                    nextLapses += 1
                    nextQueueState = CardEntity.QUEUE_RELEARNING
                } else {
                    nextQueueState = CardEntity.QUEUE_LEARNING
                }
                nextIntervalDays = 0
                nextDueStudyDay = todayStudyDay
                nextDueTimestamp = nowMillis + 10L * AnkiScheduler.MILLIS_PER_MINUTE
                label = "10m"
            }
            AnkiRating.HARD -> {
                nextQueueState = CardEntity.QUEUE_REVIEW
                nextIntervalDays = if (station.reps == 0) 1 else max(1, (currentInterval * 1.2).roundToInt())
                nextDueStudyDay = todayStudyDay + nextIntervalDays
                nextDueTimestamp = AnkiScheduler.studyDayStartMillis(nextDueStudyDay, rolloverHour)
                label = AnkiScheduler.formatIntervalLabel(days = nextIntervalDays)
            }
            AnkiRating.GOOD -> {
                nextQueueState = CardEntity.QUEUE_REVIEW
                nextIntervalDays = if (station.reps == 0) 1 else max(currentInterval + 1, (currentInterval * 2.2).roundToInt()).coerceAtMost(365)
                nextDueStudyDay = todayStudyDay + nextIntervalDays
                nextDueTimestamp = AnkiScheduler.studyDayStartMillis(nextDueStudyDay, rolloverHour)
                label = AnkiScheduler.formatIntervalLabel(days = nextIntervalDays)
            }
            AnkiRating.EASY -> {
                nextQueueState = CardEntity.QUEUE_REVIEW
                nextIntervalDays = if (station.reps == 0) 4 else max(currentInterval + 2, (currentInterval * 3.0).roundToInt()).coerceAtMost(365)
                nextDueStudyDay = todayStudyDay + nextIntervalDays
                nextDueTimestamp = AnkiScheduler.studyDayStartMillis(nextDueStudyDay, rolloverHour)
                label = AnkiScheduler.formatIntervalLabel(days = nextIntervalDays)
            }
        }

        val nextStability = if (nextIntervalDays > 0) {
            max(station.stability, nextIntervalDays.toDouble())
        } else {
            max(0.4, station.stability)
        }

        return StationScheduleOutcome(
            updatedStation = station.copy(
                queueState = nextQueueState,
                dueTimestamp = nextDueTimestamp,
                dueStudyDay = nextDueStudyDay,
                intervalDays = nextIntervalDays,
                reps = station.reps + 1,
                lapses = nextLapses,
                stability = (nextStability * 100.0).roundToLong() / 100.0,
                lastReview = nowMillis,
                updatedAt = nowMillis
            ),
            intervalLabel = label
        )
    }
}
