package com.example.domain.fsrs

import com.example.data.local.entities.OptionEntity
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

enum class FsrsRating {
    AGAIN,
    GOOD
}

object FsrsEngine {

    // Standard default FSRS parameters
    private const val FACTOR = 0.23456
    private const val TARGET_RETENTION = 0.90
    private const val MILLIS_PER_DAY = 24L * 60 * 60 * 1000

    /**
     * Determines FSRS rating for an option based on:
     * - True Positive (selected && isCorrect) -> Good
     * - True Negative (!selected && !isCorrect) -> Good
     * - False Positive (selected && !isCorrect) -> Again
     * - False Negative (!selected && isCorrect) -> Again
     */
    fun evaluateOptionRating(isSelected: Boolean, isCorrect: Boolean): FsrsRating {
        return if (isSelected == isCorrect) {
            FsrsRating.GOOD // True Positive or True Negative
        } else {
            FsrsRating.AGAIN // False Positive or False Negative
        }
    }

    /**
     * Updates an option's FSRS state independently.
     */
    fun updateOptionFsrs(
        option: OptionEntity,
        rating: FsrsRating,
        reviewTimestamp: Long = System.currentTimeMillis()
    ): OptionEntity {
        val lastReview = option.lastReview
        val elapsedDays = if (lastReview != null && lastReview > 0) {
            max(0.01, (reviewTimestamp - lastReview).toDouble() / MILLIS_PER_DAY)
        } else {
            0.0
        }

        val newStability: Double
        val newDifficulty: Double
        val newLapses: Int
        val newReps = option.reps + 1
        val newState: Int

        if (option.reps == 0 || option.stability <= 0.0) {
            // First time review (New -> Learning / Review)
            when (rating) {
                FsrsRating.GOOD -> {
                    newStability = 3.0 // 3 days
                    newDifficulty = 4.5
                    newLapses = 0
                    newState = 2 // Review
                }
                FsrsRating.AGAIN -> {
                    newStability = 0.4 // ~10 hours
                    newDifficulty = 7.0
                    newLapses = 1
                    newState = 1 // Learning
                }
            }
        } else {
            // Subsequent reviews
            val currentStability = option.stability
            val currentDifficulty = option.difficulty.coerceIn(1.0, 10.0)
            val retrievability = (1.0 + FACTOR * (elapsedDays / currentStability)).pow(-1.0).coerceIn(0.01, 1.0)

            when (rating) {
                FsrsRating.GOOD -> {
                    // Stability increase formula: S' = S * (1 + exp(1.2) * (11 - D) * S^-0.2 * (exp(0.4 * (1 - R)) - 1))
                    val bonus = (11.0 - currentDifficulty) * currentStability.pow(-0.2) * (exp(0.4 * (1.0 - retrievability)) - 1.0)
                    val factorMultiplier = 1.0 + exp(1.1) * max(0.05, bonus)
                    newStability = max(currentStability * 1.3, currentStability * factorMultiplier).coerceAtMost(3650.0)
                    newDifficulty = (currentDifficulty - 0.4).coerceIn(1.0, 10.0)
                    newLapses = option.lapses
                    newState = 2 // Review
                }
                FsrsRating.AGAIN -> {
                    // Option lapsed
                    newStability = max(0.3, min(currentStability * 0.25, 1.5))
                    newDifficulty = (currentDifficulty + 1.2).coerceIn(1.0, 10.0)
                    newLapses = option.lapses + 1
                    newState = 3 // Relearning
                }
            }
        }

        // Calculate next interval based on desired target retention
        val intervalDays = when (rating) {
            FsrsRating.GOOD -> max(1.0, newStability)
            FsrsRating.AGAIN -> 0.5 // Due again quickly
        }
        val intervalMillis = (intervalDays * MILLIS_PER_DAY).roundToLong()
        val nextDueDate = reviewTimestamp + intervalMillis

        return option.copy(
            stability = (newStability * 100).toLong() / 100.0, // Rounded to 2 decimal places
            difficulty = (newDifficulty * 100).toLong() / 100.0,
            dueDate = nextDueDate,
            lastReview = reviewTimestamp,
            reps = newReps,
            lapses = newLapses,
            state = newState
        )
    }

    /**
     * Effective due date of a question is the minimum due date of all its options.
     */
    fun calculateQuestionDueDate(options: List<OptionEntity>, defaultTimestamp: Long): Long {
        if (options.isEmpty()) return defaultTimestamp
        return options.minOf { it.dueDate }
    }
}
