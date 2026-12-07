package com.example.data.local.models

import androidx.room.Embedded
import androidx.room.Relation
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.OptionEntity
import com.example.domain.fsrs.AnkiScheduler

data class CardWithOptions(
    @Embedded val card: CardEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "cardId"
    )
    val options: List<OptionEntity>
) {
    val effectiveDueDate: Long
        get() = options.minOfOrNull { it.dueDate } ?: card.createdAt

    val isNewCard: Boolean
        get() = card.queueState == CardEntity.QUEUE_NEW && options.all { it.reps == 0 }

    val isLearningCard: Boolean
        get() = card.queueState == CardEntity.QUEUE_LEARNING ||
            card.queueState == CardEntity.QUEUE_RELEARNING

    val isReviewCard: Boolean
        get() = card.queueState == CardEntity.QUEUE_REVIEW ||
            (card.queueState == CardEntity.QUEUE_NEW && options.any { it.reps > 0 })

    val isMatureCard: Boolean
        get() = !card.isSuspended &&
            card.queueState == CardEntity.QUEUE_REVIEW &&
            card.intervalDays >= 21

    fun isDueAt(now: Long = System.currentTimeMillis(), rolloverHour: Int = 4): Boolean {
        if (card.isSuspended) return false
        return when (card.queueState) {
            CardEntity.QUEUE_REVIEW -> {
                if (card.dueStudyDay > 0L) {
                    card.dueStudyDay <= AnkiScheduler.currentStudyDay(now, rolloverHour)
                } else {
                    effectiveDueDate <= now
                }
            }
            CardEntity.QUEUE_LEARNING, CardEntity.QUEUE_RELEARNING -> {
                val ts = if (card.dueTimestamp > 0L) card.dueTimestamp else effectiveDueDate
                ts <= now
            }
            else -> effectiveDueDate <= now
        }
    }

    val isDue: Boolean
        get() = isDueAt()

    val lastReviewedAt: Long?
        get() = options.mapNotNull { it.lastReview }.maxOrNull()

    val totalLapses: Int
        get() = options.sumOf { it.lapses }
}

/**
 * Formats when a card/question was last done into human-readable relative time text.
 */
fun formatLastDoneTime(lastReviewedTimestamp: Long?, now: Long = System.currentTimeMillis()): String {
    if (lastReviewedTimestamp == null || lastReviewedTimestamp <= 0L) {
        return "never done"
    }
    val elapsedMillis = (now - lastReviewedTimestamp).coerceAtLeast(0L)
    val seconds = elapsedMillis / 1000L
    val minutes = seconds / 60L
    val hours = minutes / 60L
    val days = hours / 24L

    return when {
        days >= 365 -> {
            val years = days / 365
            "last done ${years} ${if (years == 1L) "year" else "years"} ago"
        }
        days >= 30 -> {
            val months = days / 30
            "last done ${months} ${if (months == 1L) "month" else "months"} ago"
        }
        days >= 7 -> {
            val weeks = days / 7
            "last done ${weeks} ${if (weeks == 1L) "week" else "weeks"} ago"
        }
        days >= 1 -> {
            "last done ${days} ${if (days == 1L) "day" else "days"} ago"
        }
        hours >= 1 -> {
            "last done ${hours} ${if (hours == 1L) "hour" else "hours"} ago"
        }
        minutes >= 1 -> {
            "last done ${minutes} ${if (minutes == 1L) "minute" else "minutes"} ago"
        }
        else -> "last done just now"
    }
}
