package com.example.domain.station

import com.example.data.local.models.CardWithOptions
import com.example.data.local.models.StationWithConcepts
import com.example.data.repository.QuizForgeRepository
import com.example.domain.fsrs.AnkiRating

enum class StationSessionPhase {
    BRIEF,
    PERFORM,
    REVEAL,
    DECIDE,
    DEBRIEF,
    COMPLETED
}

data class StationSessionUiState(
    val stationWithConcepts: StationWithConcepts,
    val phase: StationSessionPhase = StationSessionPhase.BRIEF,
    val supportMode: StationSupportMode = StationSupportMode.STANDARD,
    val briefRemainingSec: Int = 60,
    val totalDurationSec: Int = 300,
    val remainingSec: Int = 300,
    val isTimerLocked: Boolean = false,
    val oneMinuteWarningShown: Boolean = false,
    val twistTriggered: Boolean = false,
    val sectionAnswers: Map<String, String> = emptyMap(),
    val matchReport: StationMatchReport? = null,
    val confirmedStates: Map<String, ConceptMatchState> = emptyMap(),
    val resolvedDecideCards: Map<String, CardWithOptions> = emptyMap(),
    val selectedDecideOptions: Map<String, Set<Long>> = emptyMap(),
    val submittedDecideConceptIds: Set<String> = emptySet(),
    val selectedRating: AnkiRating = AnkiRating.GOOD,
    val createMissCardsOnDebrief: Boolean = true,
    val isSubmittingDebrief: Boolean = false,
    val debriefOutcome: QuizForgeRepository.StationDebriefOutcome? = null
) {
    val activeSections: List<String>
        get() = if (supportMode == StationSupportMode.EXAM) {
            listOf(StationSupportMode.SINGLE_BOX_KEY)
        } else {
            StationType.sectionsFor(stationWithConcepts.station)
        }

    val elapsedSeconds: Int
        get() = (totalDurationSec - remainingSec).coerceIn(0, totalDurationSec)

    fun evaluateCurrentScore(
        passThreshold: Int,
        borderlineThreshold: Int
    ): StationScoreResult = StationScorer.evaluateConfirmedScore(
        concepts = stationWithConcepts.orderedConcepts(),
        confirmedStates = confirmedStates,
        passThreshold = passThreshold,
        borderlineThreshold = borderlineThreshold
    )

    fun confirmedMissedLinkedConcepts(): List<com.example.data.local.entities.StationConceptEntity> {
        return stationWithConcepts.orderedConcepts().filter { concept ->
            val confirmed = confirmedStates[concept.conceptId] ?: ConceptMatchState.NOT_FOUND
            confirmed == ConceptMatchState.NOT_FOUND && concept.linkedNodeId.isNotBlank()
        }
    }
}
