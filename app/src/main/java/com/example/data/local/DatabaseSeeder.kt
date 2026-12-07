package com.example.data.local

import androidx.room.withTransaction
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.CardTagCrossRef
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.DeckTagCrossRef
import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import com.example.data.local.entities.FolderTagCrossRef
import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.TagEntity
import com.example.data.local.entities.TrophyEntity
import com.example.data.local.entities.UserProfileEntity

object DatabaseSeeder {

    suspend fun seedInitialData(database: QuizForgeDatabase) {
        database.withTransaction {
            // 1. Initial User Profile
            database.userProfileDao().insertProfile(
                UserProfileEntity(
                    id = 1,
                    totalXp = 0L,
                    currentLevel = 1,
                    dailyStreak = 0,
                    longestDailyStreak = 0,
                    currentCorrectStreak = 0,
                    highestCorrectStreak = 0,
                    lastActiveEpochDay = 0L,
                    totalQuestionsAnswered = 0,
                    totalCorrectQuestions = 0,
                    totalWrongQuestions = 0,
                    totalStudySessions = 0
                )
            )

            // 2. Data-Driven Trophy Definitions
            database.trophyDao().insertTrophies(defaultTrophies())

            // 3. Seed Starter High-Yield Medical Decks and Folders
            seedSampleMedicalData(database)

            // 4. Seed Starter Offline OSCE Stations
            seedSampleStations(database)
        }
    }

    suspend fun seedSampleStations(database: QuizForgeDatabase) {
        val stationDao = database.stationDao()
        StarterStationsCatalog.starterStations().forEach { bundle ->
            val inserted = stationDao.insertStationIgnore(bundle.station)
            if (inserted != -1L) {
                stationDao.insertConcepts(bundle.concepts)
            }
        }
    }

    fun defaultTrophies(): List<TrophyEntity> = listOf(
            // Daily Streak Trophies
            TrophyEntity(
                id = "streak_7",
                code = "STREAK_7",
                title = "Week of Dedication",
                description = "Maintain a 7-day daily study streak.",
                category = "DAILY_STREAK",
                tier = "BRONZE",
                targetValue = 7
            ),
            TrophyEntity(
                id = "streak_30",
                code = "STREAK_30",
                title = "Monthly Master",
                description = "Maintain a 30-day daily study streak.",
                category = "DAILY_STREAK",
                tier = "SILVER",
                targetValue = 30
            ),
            TrophyEntity(
                id = "streak_100",
                code = "STREAK_100",
                title = "Centurion Scholar",
                description = "Maintain a 100-day daily study streak.",
                category = "DAILY_STREAK",
                tier = "GOLD",
                targetValue = 100
            ),
            TrophyEntity(
                id = "streak_365",
                code = "STREAK_365",
                title = "Legend of the Forge",
                description = "Maintain a 365-day daily study streak.",
                category = "DAILY_STREAK",
                tier = "PLATINUM",
                targetValue = 365
            ),

            // Correct Streak Trophies
            TrophyEntity(
                id = "correct_10",
                code = "CORRECT_10",
                title = "Sharp Scalpel",
                description = "Answer 10 questions correctly in a row.",
                category = "CORRECT_STREAK",
                tier = "BRONZE",
                targetValue = 10
            ),
            TrophyEntity(
                id = "correct_25",
                code = "CORRECT_25",
                title = "Clinical Precision",
                description = "Answer 25 questions correctly in a row.",
                category = "CORRECT_STREAK",
                tier = "SILVER",
                targetValue = 25
            ),
            TrophyEntity(
                id = "correct_50",
                code = "CORRECT_50",
                title = "Chief Diagnostician",
                description = "Answer 50 questions correctly in a row.",
                category = "CORRECT_STREAK",
                tier = "GOLD",
                targetValue = 50
            ),
            TrophyEntity(
                id = "correct_100",
                code = "CORRECT_100",
                title = "Infallible Clinician",
                description = "Answer 100 questions correctly in a row.",
                category = "CORRECT_STREAK",
                tier = "PLATINUM",
                targetValue = 100
            ),

            // Level Trophies
            TrophyEntity(
                id = "level_10",
                code = "LEVEL_10",
                title = "Resident Rank",
                description = "Reach Player Level 10.",
                category = "LEVEL",
                tier = "BRONZE",
                targetValue = 10
            ),
            TrophyEntity(
                id = "level_25",
                code = "LEVEL_25",
                title = "Fellowship Attained",
                description = "Reach Player Level 25.",
                category = "LEVEL",
                tier = "SILVER",
                targetValue = 25
            ),
            TrophyEntity(
                id = "level_50",
                code = "LEVEL_50",
                title = "Consultant Authority",
                description = "Reach Player Level 50.",
                category = "LEVEL",
                tier = "GOLD",
                targetValue = 50
            ),
            TrophyEntity(
                id = "level_100",
                code = "LEVEL_100",
                title = "Professor Emeritus",
                description = "Reach Player Level 100.",
                category = "LEVEL",
                tier = "GOLD",
                targetValue = 100
            ),
            TrophyEntity(
                id = "level_200",
                code = "LEVEL_200",
                title = "Grandmaster of Medicine",
                description = "Reach Player Level 200.",
                category = "LEVEL",
                tier = "PLATINUM",
                targetValue = 200
            ),

            // Daily Questions Trophies
            TrophyEntity(
                id = "daily_q_25",
                code = "DAILY_Q_25",
                title = "Quick Rounds",
                description = "Complete 25 questions in a single day.",
                category = "DAILY_QUESTIONS",
                tier = "BRONZE",
                targetValue = 25
            ),
            TrophyEntity(
                id = "daily_q_50",
                code = "DAILY_Q_50",
                title = "Active Call",
                description = "Complete 50 questions in a single day.",
                category = "DAILY_QUESTIONS",
                tier = "SILVER",
                targetValue = 50
            ),
            TrophyEntity(
                id = "daily_q_100",
                code = "DAILY_Q_100",
                title = "Hospital Shift",
                description = "Complete 100 questions in a single day.",
                category = "DAILY_QUESTIONS",
                tier = "SILVER",
                targetValue = 100
            ),
            TrophyEntity(
                id = "daily_q_250",
                code = "DAILY_Q_250",
                title = "Board Exam Prep",
                description = "Complete 250 questions in a single day.",
                category = "DAILY_QUESTIONS",
                tier = "GOLD",
                targetValue = 250
            ),
            TrophyEntity(
                id = "daily_q_500",
                code = "DAILY_Q_500",
                title = "Ironclad Stamina",
                description = "Complete 500 questions in a single day.",
                category = "DAILY_QUESTIONS",
                tier = "GOLD",
                targetValue = 500
            ),
            TrophyEntity(
                id = "daily_q_1000",
                code = "DAILY_Q_1000",
                title = "Medical Legend",
                description = "Complete 1000 questions in a single day.",
                category = "DAILY_QUESTIONS",
                tier = "PLATINUM",
                targetValue = 1000
            )
        )

    private suspend fun seedSampleMedicalData(database: QuizForgeDatabase) {
        val tagCardio = TagEntity(name = "Cardiology")
        val tagPharm = TagEntity(name = "Pharmacology")
        val tagHighYield = TagEntity(name = "High-Yield")
        val tagIdCardio = database.tagDao().insertTag(tagCardio)
        val tagIdPharm = database.tagDao().insertTag(tagPharm)
        val tagIdHY = database.tagDao().insertTag(tagHighYield)

        // Starter Folder: Internal Medicine
        val folderId = database.folderDao().insertFolder(
            FolderEntity(
                name = "Internal Medicine",
                colorHex = "#9C27B0"
            )
        )
        database.tagDao().addTagToFolder(FolderTagCrossRef(folderId, tagIdCardio))
        database.tagDao().addTagToFolder(FolderTagCrossRef(folderId, tagIdHY))

        // Starter Deck 1: Cardiology High-Yield
        val deck1Id = database.deckDao().insertDeck(
            DeckEntity(
                name = "Cardiology High-Yield",
                colorHex = "#8B3DFF",
                sourceFilename = "cardiology_high_yield.csv"
            )
        )
        database.tagDao().addTagToDeck(DeckTagCrossRef(deck1Id, tagIdCardio))
        database.folderDao().addDeckToFolder(FolderDeckCrossRef(folderId, deck1Id))

        // Starter Deck 2: Cardiovascular Pharmacology
        val deck2Id = database.deckDao().insertDeck(
            DeckEntity(
                name = "Cardiovascular Pharmacology",
                colorHex = "#E91E63",
                sourceFilename = "cardio_pharmacology.csv"
            )
        )
        database.tagDao().addTagToDeck(DeckTagCrossRef(deck2Id, tagIdPharm))
        database.folderDao().addDeckToFolder(FolderDeckCrossRef(folderId, deck2Id))

        // Populate Deck 1 Cards
        val sampleCardsDeck1 = listOf(
            SampleCard(
                question = "Which ECG lead abnormalities best characterize an acute anteroseptal myocardial infarction?",
                type = "single",
                correctIndices = listOf(1),
                options = listOf(
                    "ST elevation in II, III, and aVF",
                    "ST elevation in V1 through V4",
                    "ST depression in I and aVL",
                    "Pathologic Q waves restricted to V5 and V6"
                ),
                lastReviewedDaysAgo = 4L,
                explanation = "Anteroseptal myocardial infarction involves acute occlusion of the left anterior descending (LAD) artery, producing diagnostic ST elevations predominantly in precordial leads V1 through V4."
            ),
            SampleCard(
                question = "Which of the following medications are proven to reduce mortality in patients with heart failure with reduced ejection fraction (HFrEF)?",
                type = "multi",
                correctIndices = listOf(0, 1, 3),
                options = listOf(
                    "Bisoprolol or Metoprolol Succinate",
                    "Sacubitril / Valsartan (ARNI)",
                    "Digoxin monotherapy",
                    "Empagliflozin (SGLT2 inhibitor)",
                    "Diltiazem immediate-release"
                ),
                lastReviewedDaysAgo = 1L
            ),
            SampleCard(
                question = "A 64-year-old male presents with exertional syncope, angina, and a crescendo-decrescendo systolic ejection murmur at the right upper sternal border radiating to the carotids. What is the most likely diagnosis?",
                type = "single",
                correctIndices = listOf(2),
                options = listOf(
                    "Mitral regurgitation",
                    "Hypertrophic cardiomyopathy",
                    "Aortic stenosis",
                    "Tricuspid insufficiency"
                )
            ),
            SampleCard(
                question = "Which of the following features are characteristic findings of cardiac tamponade (Beck's triad and hemodynamic signs)?",
                type = "multi",
                correctIndices = listOf(0, 2, 3),
                options = listOf(
                    "Hypotension with narrowed pulse pressure",
                    "Bounding peripheral pulses with wide pulse pressure",
                    "Jugular venous distension (elevated JVP)",
                    "Distant / muffled heart sounds",
                    "Kussmaul sign as the primary pathognomonic feature"
                )
            ),
            SampleCard(
                question = "What is the initial medical treatment of choice for hemodynamically stable supraventricular tachycardia (SVT) after unsuccessful vagal maneuvers?",
                type = "single",
                correctIndices = listOf(0),
                options = listOf(
                    "Intravenous Adenosine rapid push",
                    "Oral Amiodarone",
                    "Immediate unsynchronized defibrillation",
                    "Sublingual Nitroglycerin"
                )
            ),
            SampleCard(
                question = "Which of the following conditions are recognized secondary causes of systemic arterial hypertension?",
                type = "multi",
                correctIndices = listOf(0, 1, 4),
                options = listOf(
                    "Primary hyperaldosteronism (Conn syndrome)",
                    "Renal artery stenosis",
                    "Addison's disease (adrenal insufficiency)",
                    "Celiac disease",
                    "Obstructive sleep apnea (OSA)"
                )
            ),
            SampleCard(
                question = "A patient presenting with acute pericarditis typically demonstrates which characteristic ECG finding?",
                type = "single",
                correctIndices = listOf(1),
                options = listOf(
                    "Focal ST elevation with reciprocal ST depression in opposite leads",
                    "Diffuse concave ST elevation with PR segment depression",
                    "Electrical alternans with low voltage QRS complexes",
                    "Prominent U waves with QT interval prolongation"
                )
            ),
            SampleCard(
                question = "Which physical exam maneuver will characteristically INCREASE the murmur intensity of Hypertrophic Obstructive Cardiomyopathy (HOCM)?",
                type = "single",
                correctIndices = listOf(0),
                options = listOf(
                    "Valsalva strain phase",
                    "Squatting from a standing position",
                    "Isometric handgrip",
                    "Passive leg elevation"
                )
            ),
            SampleCard(
                question = "Which clinical features are major Duke criteria for diagnosing infective endocarditis?",
                type = "multi",
                correctIndices = listOf(0, 2),
                options = listOf(
                    "Persistently positive blood cultures with typical microorganism",
                    "Osler nodes and Janeway lesions",
                    "New regurgitant murmur or echocardiographic evidence of vegetation",
                    "Roth spots on fundoscopic exam",
                    "Fever greater than 38.0°C (100.4°F)"
                )
            ),
            SampleCard(
                question = "Which cardiac biomarker elevates earliest following acute myocardial infarction, typically within 1 to 3 hours?",
                type = "single",
                correctIndices = listOf(2),
                options = listOf(
                    "Troponin I",
                    "CK-MB",
                    "Myoglobin",
                    "Lactate dehydrogenase (LDH)"
                )
            )
        )

        sampleCardsDeck1.forEach { sampleCard ->
            val cardId = database.cardDao().insertCard(
                CardEntity(
                    deckId = deck1Id,
                    question = sampleCard.question,
                    type = sampleCard.type,
                    explanation = sampleCard.explanation
                )
            )
            val reviewTime = sampleCard.lastReviewedDaysAgo?.let { days ->
                System.currentTimeMillis() - (days * 24L * 60 * 60 * 1000)
            }
            val options = sampleCard.options.mapIndexed { index, optText ->
                OptionEntity(
                    cardId = cardId,
                    optionIndex = index,
                    text = optText,
                    isCorrect = sampleCard.correctIndices.contains(index),
                    stability = if (reviewTime != null) 3.0 else 0.0,
                    difficulty = if (reviewTime != null) 4.5 else 0.0,
                    dueDate = System.currentTimeMillis(), // Due immediately for initial study
                    lastReview = reviewTime
                )
            }
            database.optionDao().insertOptions(options)
        }

        // Deck 2 Cards
        val sampleCardsDeck2 = listOf(
            SampleCard(
                question = "Which of the following are cardioselective beta-1 adrenergic antagonists?",
                type = "multi",
                correctIndices = listOf(0, 2),
                options = listOf(
                    "Metoprolol",
                    "Propranolol",
                    "Atenolol",
                    "Carvedilol"
                )
            ),
            SampleCard(
                question = "What is the primary mechanism of action of hydralazine in reducing systemic vascular resistance?",
                type = "single",
                correctIndices = listOf(0),
                options = listOf(
                    "Direct relaxation of arteriolar smooth muscle",
                    "Centrally acting alpha-2 agonist",
                    "Inhibition of angiotensin converting enzyme",
                    "Blockade of endothelin receptors"
                )
            ),
            SampleCard(
                question = "Which adverse effects are classically associated with ACE inhibitors (e.g., Lisinopril)?",
                type = "multi",
                correctIndices = listOf(1, 2, 3),
                options = listOf(
                    "Hypokalemia",
                    "Dry non-productive cough (bradykinin accumulation)",
                    "Angioedema",
                    "Hyperkalemia",
                    "Reflex tachycardia"
                )
            )
        )

        sampleCardsDeck2.forEach { sampleCard ->
            val cardId = database.cardDao().insertCard(
                CardEntity(
                    deckId = deck2Id,
                    question = sampleCard.question,
                    type = sampleCard.type,
                    explanation = sampleCard.explanation
                )
            )
            val reviewTime = sampleCard.lastReviewedDaysAgo?.let { days ->
                System.currentTimeMillis() - (days * 24L * 60 * 60 * 1000)
            }
            val options = sampleCard.options.mapIndexed { index, optText ->
                OptionEntity(
                    cardId = cardId,
                    optionIndex = index,
                    text = optText,
                    isCorrect = sampleCard.correctIndices.contains(index),
                    stability = if (reviewTime != null) 3.0 else 0.0,
                    difficulty = if (reviewTime != null) 4.5 else 0.0,
                    dueDate = System.currentTimeMillis(),
                    lastReview = reviewTime
                )
            }
            database.optionDao().insertOptions(options)
        }
    }

    /**
     * Ensures existing databases that were already initialized have realistic review timestamps
     * on starter cards if no reviews have been recorded yet.
     */
    suspend fun ensureSeedDefaults(database: QuizForgeDatabase) {
        val allCards = database.cardDao().getAllCardsWithOptions()
        val anyReviewed = allCards.any { it.lastReviewedAt != null }
        if (!anyReviewed && allCards.isNotEmpty()) {
            val fourDaysAgo = System.currentTimeMillis() - (4L * 24 * 60 * 60 * 1000)
            val updated1 = allCards[0].options.map { it.copy(lastReview = fourDaysAgo) }
            database.optionDao().updateOptions(updated1)

            if (allCards.size > 1) {
                val oneDayAgo = System.currentTimeMillis() - (1L * 24 * 60 * 60 * 1000)
                val updated2 = allCards[1].options.map { it.copy(lastReview = oneDayAgo) }
                database.optionDao().updateOptions(updated2)
            }
        }
        val stationDao = database.stationDao()
        if (stationDao.getAllStations().isEmpty() && stationDao.getAllAttempts().isEmpty()) {
            seedSampleStations(database)
        }
    }

    private data class SampleCard(
        val question: String,
        val type: String,
        val correctIndices: List<Int>,
        val options: List<String>,
        val lastReviewedDaysAgo: Long? = null,
        val explanation: String? = null
    )
}
