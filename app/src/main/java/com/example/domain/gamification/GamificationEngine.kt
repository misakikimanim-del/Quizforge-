package com.example.domain.gamification

import com.example.data.local.entities.TrophyEntity
import com.example.data.local.entities.UserProfileEntity
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

data class XpCalculationResult(
    val baseAward: Int,
    val streakMultiplier: Double,
    val isDueCardBonus: Boolean,
    val repeatMultiplier: Double,
    val totalXpAwarded: Int
)

data class LevelInfo(
    val currentLevel: Int,
    val currentLevelBaseXp: Long,
    val nextLevelRequiredXp: Long,
    val currentLevelProgressXp: Long,
    val progressFraction: Float
)

object GamificationEngine {

    const val BASE_XP_FIRST_ATTEMPT = 20
    const val BASE_XP_SECOND_ATTEMPT = 10
    const val BASE_XP_FAILED = 0

    /**
     * Calculates the correct streak multiplier based on:
     * 1 -> 1.0x
     * 2..3 -> 1.5x
     * 4..5 -> 2.0x
     * 6..9 -> 3.0x
     * 10+ -> 6.0x
     */
    fun getStreakMultiplier(streak: Int): Double {
        return when {
            streak >= 10 -> 6.0
            streak >= 6 -> 3.0
            streak >= 4 -> 2.0
            streak >= 2 -> 1.5
            else -> 1.0
        }
    }

    /**
     * Centralized deterministic XP calculator.
     */
    fun calculateXp(
        isFirstAttemptSuccess: Boolean,
        isSecondAttemptSuccess: Boolean,
        currentCorrectStreak: Int,
        isDueReview: Boolean
    ): XpCalculationResult {
        val base = when {
            isFirstAttemptSuccess -> BASE_XP_FIRST_ATTEMPT
            isSecondAttemptSuccess -> BASE_XP_SECOND_ATTEMPT
            else -> BASE_XP_FAILED
        }

        if (base == 0) {
            return XpCalculationResult(
                baseAward = 0,
                streakMultiplier = 1.0,
                isDueCardBonus = false,
                repeatMultiplier = 1.0,
                totalXpAwarded = 0
            )
        }

        // Streak multiplier applies if first attempt was correct
        // Second attempt broke the streak earlier, so streak multiplier is 1.0x
        val streakMult = if (isFirstAttemptSuccess) {
            getStreakMultiplier(currentCorrectStreak)
        } else {
            1.0
        }

        val repeatMult = if (isDueReview) 2.0 else 1.0
        val total = (base * streakMult * repeatMult).roundToInt()

        return XpCalculationResult(
            baseAward = base,
            streakMultiplier = streakMult,
            isDueCardBonus = isDueReview,
            repeatMultiplier = repeatMult,
            totalXpAwarded = total
        )
    }

    /**
     * Drastically scaled Level Formula:
     * Steep super-quadratic exponential progression.
     * Each subsequent level requires an increasingly large leap in XP,
     * ensuring meaningful progression and preventing trivial level-ups.
     *
     * Level 1: 0 XP
     * Level 2: 500 XP (Delta: 500 XP)
     * Level 3: 2,084 XP (Delta: +1,584 XP)
     * Level 4: 5,091 XP (Delta: +3,007 XP)
     * Level 5: 9,697 XP (Delta: +4,606 XP)
     * Level 6: 16,112 XP (Delta: +6,415 XP)
     * Level 7: 24,504 XP (Delta: +8,392 XP)
     * Level 8: 35,028 XP (Delta: +10,524 XP)
     * Level 9: 47,817 XP (Delta: +12,789 XP)
     * Level 10: 62,992 XP (Delta: +15,175 XP)
     */
    fun cumulativeXpForLevel(level: Int): Long {
        if (level <= 1) return 0L
        val l = (level - 1).toDouble()
        return (350.0 * l.pow(2.35) + 150.0 * l).toLong()
    }

    fun getLevelInfo(totalXp: Long): LevelInfo {
        val safeXp = totalXp.coerceAtLeast(0L)
        var level = 1
        while (level < 10_000 && cumulativeXpForLevel(level + 1) <= safeXp) {
            level++
        }

        val currentLevelBase = cumulativeXpForLevel(level)
        val nextLevelTotal = cumulativeXpForLevel(level + 1)
        val xpNeededInThisLevel = (nextLevelTotal - currentLevelBase).coerceAtLeast(1L)
        val xpEarnedInThisLevel = (safeXp - currentLevelBase).coerceAtLeast(0L)
        val fraction = (xpEarnedInThisLevel.toFloat() / xpNeededInThisLevel.toFloat()).coerceIn(0f, 1f)

        return LevelInfo(
            currentLevel = level,
            currentLevelBaseXp = currentLevelBase,
            nextLevelRequiredXp = nextLevelTotal,
            currentLevelProgressXp = xpEarnedInThisLevel,
            progressFraction = fraction
        )
    }

    fun reconcileProfileLevel(profile: UserProfileEntity): UserProfileEntity {
        val safeXp = profile.totalXp.coerceAtLeast(0L)
        val expectedLevel = getLevelInfo(safeXp).currentLevel
        return if (profile.currentLevel != expectedLevel || profile.totalXp != safeXp) {
            profile.copy(totalXp = safeXp, currentLevel = expectedLevel)
        } else {
            profile
        }
    }

    /**
     * Updates daily streak on new question activity.
     */
    fun updateDailyStreak(
        currentDailyStreak: Int,
        longestDailyStreak: Int,
        lastActiveEpochDay: Long,
        todayEpochDay: Long = System.currentTimeMillis() / (24L * 60 * 60 * 1000)
    ): Pair<Int, Int> {
        return when {
            lastActiveEpochDay == todayEpochDay -> {
                // Already studied today, streak stays the same
                Pair(currentDailyStreak, longestDailyStreak)
            }
            lastActiveEpochDay == todayEpochDay - 1 -> {
                // Studied yesterday, consecutive streak!
                val newStreak = currentDailyStreak + 1
                val newLongest = maxOf(longestDailyStreak, newStreak)
                Pair(newStreak, newLongest)
            }
            else -> {
                // Missed one or more days, start fresh streak of 1
                val newStreak = 1
                val newLongest = maxOf(longestDailyStreak, newStreak)
                Pair(newStreak, newLongest)
            }
        }
    }

    /**
     * Evaluates all trophies and returns any that were newly unlocked during this check.
     */
    fun evaluateTrophies(
        trophies: List<TrophyEntity>,
        profile: UserProfileEntity,
        questionsCompletedToday: Int,
        currentTimestamp: Long = System.currentTimeMillis()
    ): Pair<List<TrophyEntity>, List<TrophyEntity>> {
        val updatedList = mutableListOf<TrophyEntity>()
        val newlyUnlocked = mutableListOf<TrophyEntity>()

        for (trophy in trophies) {
            val statValue = when (trophy.category) {
                "DAILY_STREAK" -> profile.dailyStreak
                "CORRECT_STREAK" -> profile.highestCorrectStreak
                "LEVEL" -> profile.currentLevel
                "DAILY_QUESTIONS" -> questionsCompletedToday
                else -> 0
            }

            val shouldUnlock = statValue >= trophy.targetValue
            if (!trophy.isUnlocked && shouldUnlock) {
                val unlocked = trophy.copy(
                    currentValue = statValue,
                    isUnlocked = true,
                    unlockedAt = currentTimestamp
                )
                updatedList.add(unlocked)
                newlyUnlocked.add(unlocked)
            } else if (statValue != trophy.currentValue) {
                updatedList.add(trophy.copy(currentValue = statValue))
            } else {
                updatedList.add(trophy)
            }
        }

        return Pair(updatedList, newlyUnlocked)
    }
}
