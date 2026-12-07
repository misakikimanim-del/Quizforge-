package com.example.domain.study

import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.TrophyEntity
import com.example.data.local.models.CardWithOptions
import com.example.domain.fsrs.AnkiRating

/**
 * Display wrapper for an option where its visual index has been shuffled,
 * but its semantic identity (OptionEntity) is preserved.
 */
data class DisplayOption(
    val displayIndex: Int,
    val optionEntity: OptionEntity
) {
    val text: String get() = optionEntity.text
    val isCorrect: Boolean get() = optionEntity.isCorrect
    val id: Long get() = optionEntity.id
}

enum class QuestionPhase {
    AWAITING_REVEAL,
    ANSWERING,
    COMPLETED_CORRECT_FIRST_ATTEMPT,
    COMPLETED_CORRECTED_SECOND_ATTEMPT,
    COMPLETED_WRONG
}

data class CurrentQuestionState(
    val cardWithOptions: CardWithOptions,
    val displayOptions: List<DisplayOption>,
    val phase: QuestionPhase = QuestionPhase.AWAITING_REVEAL,
    // Track selections
    val selectedOptionIds: Set<Long> = emptySet(),
    val incorrectAttemptsCount: Int = 0, // 0 = first attempt clean, 1 = first failure, 2 = failed
    val isDueAtStart: Boolean = false,
    val awardedXp: Int = 0,
    val explanationMessage: String? = null,
    // Anki rating & backtracking state
    val ratingPreviews: Map<AnkiRating, String> = emptyMap(),
    val selectedAnkiRating: AnkiRating? = null,
    val suggestedAnkiRating: AnkiRating? = null,
    val autoRatingReason: String? = null,
    val isReviewingPastCard: Boolean = false,
    val isReadOnlyPastInspection: Boolean = false,
    val canGoPrevious: Boolean = false,
    val canStepBackHeaderArrow: Boolean = false,
    val canGoNextToCurrent: Boolean = false,
    val navigationDirection: Int = 1 // 1 = forward, -1 = backward
) {
    val isRatingOverridden: Boolean
        get() = selectedAnkiRating != null && suggestedAnkiRating != null && selectedAnkiRating != suggestedAnkiRating
    val isSingleChoice: Boolean get() = cardWithOptions.card.type == "single"
    val isMultiChoice: Boolean get() = cardWithOptions.card.type == "multi"
    val isCompleted: Boolean
        get() = phase == QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT ||
            phase == QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT ||
            phase == QuestionPhase.COMPLETED_WRONG

    val correctOptionIds: Set<Long> by lazy {
        cardWithOptions.options.filter { it.isCorrect }.map { it.id }.toSet()
    }

    val allCorrectSelected: Boolean
        get() = correctOptionIds.isNotEmpty() && selectedOptionIds.containsAll(correctOptionIds)
}

enum class StudyFilterMode(val id: String, val label: String) {
    ALL_DUE_FIRST("all_due_first", "All (Due First)"),
    DUE_ONLY("due_only", "Due Only"),
    WEAK_LAPSES("weak_lapses", "Needs Work"),
    FLAGGED("flagged", "Flagged Only")
}

data class StudySessionConfig(
    val roundSize: Int? = 10, // null means All matching cards
    val filterMode: StudyFilterMode = StudyFilterMode.ALL_DUE_FIRST,
    val directAnswerMode: Boolean = false
) {
    fun summaryLabel(): String {
        val countLabel = if (roundSize == null || roundSize <= 0) "All questions" else "$roundSize questions"
        val filterLabel = when (filterMode) {
            StudyFilterMode.ALL_DUE_FIRST -> "due cards first"
            StudyFilterMode.DUE_ONLY -> "due only"
            StudyFilterMode.WEAK_LAPSES -> "needs work"
            StudyFilterMode.FLAGGED -> "flagged only"
        }
        return buildList {
            add(countLabel)
            add(filterLabel)
            if (directAnswerMode) add("direct mode")
        }.joinToString(" - ")
    }
}

data class SessionQuestionBreakdownItem(
    val cardWithOptions: CardWithOptions,
    val wasCorrectFirstAttempt: Boolean,
    val wasCorrectedSecondAttempt: Boolean = false,
    val selectedOptionIds: Set<Long> = emptySet()
)

data class SessionOutcome(
    val totalOriginalQuestions: Int,
    val questionsRight: Int,
    val questionsWrong: Int,
    val totalXpGained: Int,
    val newTrophiesUnlocked: List<TrophyEntity> = emptyList(),
    val isLevelUp: Boolean = false,
    val newLevel: Int = 1,
    val missedCards: List<CardWithOptions> = emptyList(),
    val questionBreakdowns: List<SessionQuestionBreakdownItem> = emptyList(),
    val appliedConfig: StudySessionConfig = StudySessionConfig()
)
