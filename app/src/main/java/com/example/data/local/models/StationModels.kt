package com.example.data.local.models

import androidx.room.Embedded
import androidx.room.Relation
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationEntity
import com.example.domain.fsrs.AnkiScheduler

data class StationWithConcepts(
    @Embedded val station: StationEntity,
    @Relation(
        parentColumn = "caseId",
        entityColumn = "caseId"
    )
    val concepts: List<StationConceptEntity>
) {
    fun orderedConcepts(): List<StationConceptEntity> =
        concepts.sortedWith(compareBy<StationConceptEntity> { if (it.seq > 0) it.seq else Int.MAX_VALUE }.thenBy { it.id })

    fun isDueAt(nowMillis: Long = System.currentTimeMillis(), rolloverHour: Int = 4): Boolean {
        val currentStudyDay = AnkiScheduler.currentStudyDay(nowMillis, rolloverHour)
        return when (station.queueState) {
            CardEntity.QUEUE_NEW -> true
            CardEntity.QUEUE_LEARNING, CardEntity.QUEUE_RELEARNING ->
                station.dueTimestamp <= nowMillis || station.dueStudyDay <= currentStudyDay
            else ->
                station.dueStudyDay <= currentStudyDay || station.dueTimestamp <= nowMillis
        }
    }
}
