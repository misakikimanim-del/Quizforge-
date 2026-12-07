package com.example.domain.fsrs

import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.DailyStatEntity
import com.example.data.local.models.CardWithOptions
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import com.example.domain.hierarchy.FolderHierarchyHelper
import com.example.domain.hierarchy.toHierarchyFolder

data class CardMaturityBreakdown(
    val newCount: Int = 0,
    val learningCount: Int = 0,
    val youngCount: Int = 0,
    val matureCount: Int = 0,
    val suspendedCount: Int = 0,
    val leechCount: Int = 0
) {
    val totalCount: Int get() = newCount + learningCount + youngCount + matureCount + suspendedCount
}

data class ForecastFolderSegment(
    val topFolderId: Long?,
    val folderName: String,
    val colorHex: String,
    val count: Int
)

data class ForecastDayBucket(
    val dayOffset: Int,
    val label: String,
    val reviewCount: Int,
    val learningCount: Int,
    val todayQueueCount: Int = reviewCount + learningCount,
    val todayBacklogCount: Int = 0,
    val folderSegments: List<ForecastFolderSegment> = emptyList()
) {
    val totalCount: Int get() = if (dayOffset == 0) todayQueueCount + todayBacklogCount else reviewCount + learningCount
}

data class ForecastSummary(
    val buckets: List<ForecastDayBucket>,
    val pausedDueCardsCount: Int = 0,
    val pausedTotalCardsCount: Int = 0
)

data class RetentionStats(
    val totalReviews: Int = 0,
    val totalPassed: Int = 0,
    val totalLapses: Int = 0,
    val trueRetentionPercent: Int = 100
)

object AnkiAnalyticsCalculator {

    fun computeMaturityBreakdown(cards: List<CardWithOptions>): CardMaturityBreakdown {
        var newCount = 0
        var learningCount = 0
        var youngCount = 0
        var matureCount = 0
        var suspendedCount = 0
        var leechCount = 0

        for (item in cards) {
            if (item.card.isLeech) leechCount++
            if (item.card.isSuspended) {
                suspendedCount++
                continue
            }
            when (item.card.queueState) {
                CardEntity.QUEUE_NEW -> {
                    if (item.options.any { it.reps > 0 }) {
                        youngCount++
                    } else {
                        newCount++
                    }
                }
                CardEntity.QUEUE_LEARNING, CardEntity.QUEUE_RELEARNING -> learningCount++
                CardEntity.QUEUE_REVIEW -> {
                    if (item.card.intervalDays >= 21) matureCount++ else youngCount++
                }
                else -> newCount++
            }
        }

        return CardMaturityBreakdown(
            newCount = newCount,
            learningCount = learningCount,
            youngCount = youngCount,
            matureCount = matureCount,
            suspendedCount = suspendedCount,
            leechCount = leechCount
        )
    }

    fun computeForecast(
        cards: List<CardWithOptions>,
        days: Int = 14,
        now: Long = System.currentTimeMillis(),
        rolloverHour: Int = 4
    ): List<ForecastDayBucket> = computeForecastWithHierarchy(
        cards = cards,
        decksById = emptyMap(),
        foldersById = emptyMap(),
        crossRefs = emptyList(),
        days = days,
        now = now,
        rolloverHour = rolloverHour
    ).buckets

    fun computeForecastWithHierarchy(
        cards: List<CardWithOptions>,
        decksById: Map<Long, DeckEntity>,
        foldersById: Map<Long, FolderEntity>,
        crossRefs: List<FolderDeckCrossRef>,
        todayQueueCountOverride: Int? = null,
        todayBacklogCountOverride: Int? = null,
        days: Int = 14,
        now: Long = System.currentTimeMillis(),
        rolloverHour: Int = 4,
        todayEpochDay: Long = now / AnkiScheduler.MILLIS_PER_DAY
    ): ForecastSummary {
        val todayStudyDay = AnkiScheduler.currentStudyDay(now, rolloverHour)
        val hierarchyById = foldersById.mapValues { it.value.toHierarchyFolder() }
        val folderIdsByDeck = crossRefs.groupBy({ it.deckId }, { it.folderId })

        val topFolderForDeck = decksById.keys.associateWith { deckId ->
            val firstFolder = folderIdsByDeck[deckId]?.firstOrNull { hierarchyById.containsKey(it) }
            firstFolder?.let { FolderHierarchyHelper.topLevelAncestor(it, hierarchyById) }
        }

        val fmt = SimpleDateFormat("d", Locale.US)
        val baseCal = Calendar.getInstance()

        val reviewCounts = IntArray(days)
        val learningCounts = IntArray(days)
        val segmentMaps = Array(days) { linkedMapOf<Long?, Int>() }
        var pausedDueCardsCount = 0
        var pausedTotalCardsCount = 0

        for (item in cards) {
            val card = item.card
            if (card.isSuspended) continue

            val deck = decksById[card.deckId]
            val isPaused = deck != null && FolderHierarchyHelper.isDeckEffectivelyPaused(
                deck = deck,
                linkedFolderIds = folderIdsByDeck[deck.id].orEmpty(),
                foldersById = hierarchyById,
                todayEpochDay = todayEpochDay
            )
            if (isPaused) {
                pausedTotalCardsCount++
                if (item.isDueAt(now, rolloverHour)) {
                    pausedDueCardsCount++
                }
                continue
            }

            val topFolder = topFolderForDeck[card.deckId]
            val bucketIndex = when (card.queueState) {
                CardEntity.QUEUE_LEARNING, CardEntity.QUEUE_RELEARNING -> {
                    learningCounts[0]++
                    0
                }
                CardEntity.QUEUE_REVIEW -> {
                    val targetStudyDay = if (card.dueStudyDay > 0L) {
                        card.dueStudyDay
                    } else {
                        AnkiScheduler.currentStudyDay(item.effectiveDueDate, rolloverHour)
                    }
                    val offset = (targetStudyDay - todayStudyDay).toInt()
                    val resolvedOffset = when {
                        offset <= 0 -> 0
                        offset < days -> offset
                        else -> -1
                    }
                    if (resolvedOffset >= 0) {
                        reviewCounts[resolvedOffset]++
                    }
                    resolvedOffset
                }
                else -> -1
            }

            if (bucketIndex in 0 until days) {
                val segKey = topFolder?.id
                segmentMaps[bucketIndex][segKey] = (segmentMaps[bucketIndex][segKey] ?: 0) + 1
            }
        }

        val buckets = (0 until days).map { offset ->
            val c = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val label = if (offset == 0) "Today" else fmt.format(c.time)
            val segments = segmentMaps[offset].entries.map { (topId, count) ->
                val folder = if (topId != null) hierarchyById[topId] else null
                ForecastFolderSegment(
                    topFolderId = topId,
                    folderName = folder?.name ?: "Unfiled",
                    colorHex = folder?.colorHex ?: "#8B3DFF",
                    count = count
                )
            }.sortedByDescending { it.count }

            val rawToday = reviewCounts[0] + learningCounts[0]
            val todayQueueCount = if (offset == 0 && todayQueueCountOverride != null) {
                todayQueueCountOverride
            } else {
                reviewCounts[offset] + learningCounts[offset]
            }
            val todayBacklogCount = if (offset == 0 && todayBacklogCountOverride != null) {
                todayBacklogCountOverride
            } else if (offset == 0) {
                (rawToday - todayQueueCount).coerceAtLeast(0)
            } else {
                0
            }

            ForecastDayBucket(
                dayOffset = offset,
                label = label,
                reviewCount = reviewCounts[offset],
                learningCount = learningCounts[offset],
                todayQueueCount = todayQueueCount,
                todayBacklogCount = todayBacklogCount,
                folderSegments = segments
            )
        }

        return ForecastSummary(
            buckets = buckets,
            pausedDueCardsCount = pausedDueCardsCount,
            pausedTotalCardsCount = pausedTotalCardsCount
        )
    }

    fun computeTrueRetention(
        dailyStats: List<DailyStatEntity>,
        cards: List<CardWithOptions>
    ): RetentionStats {
        val statReviews = dailyStats.sumOf { it.reviewsCompleted }
        val statCorrect = dailyStats.sumOf { it.reviewedCorrect }
        val statLapses = dailyStats.sumOf { it.lapsesCount }

        if (statReviews > 0) {
            val pct = ((statCorrect.toDouble() / statReviews.toDouble()) * 100.0)
                .toInt()
                .coerceIn(0, 100)
            return RetentionStats(
                totalReviews = statReviews,
                totalPassed = statCorrect,
                totalLapses = statLapses,
                trueRetentionPercent = pct
            )
        }

        val totalReps = cards.sumOf { c -> c.options.maxOfOrNull { it.reps } ?: 0 }
        val totalLapses = cards.sumOf { c -> c.options.maxOfOrNull { it.lapses } ?: 0 }
        val passed = (totalReps - totalLapses).coerceAtLeast(0)
        val pct = if (totalReps > 0) {
            ((passed.toDouble() / totalReps.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else {
            100
        }
        return RetentionStats(
            totalReviews = totalReps,
            totalPassed = passed,
            totalLapses = totalLapses,
            trueRetentionPercent = pct
        )
    }
}
