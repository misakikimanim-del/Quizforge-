package com.example.domain.backup

import android.util.Base64
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.CardTagCrossRef
import com.example.data.local.entities.DailyStatEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.DeckTagCrossRef
import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import com.example.data.local.entities.FolderTagCrossRef
import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.SavedFilterGroupEntity
import com.example.data.local.entities.SessionRecordEntity
import com.example.data.local.entities.StationAttemptEntity
import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationEntity
import com.example.data.local.entities.StationFolderEntity
import com.example.data.local.entities.TagEntity
import com.example.data.local.entities.TrophyEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.ui.theme.LogoFontPreset
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.zip.CRC32
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class BackupBundle(
    val schemaVersion: Int = 3,
    val scope: String = SCOPE_FULL,
    val exportedAt: Long = System.currentTimeMillis(),
    val appVersion: String = "1.5",
    val decks: List<DeckEntity> = emptyList(),
    val folders: List<FolderEntity> = emptyList(),
    val folderDeckCrossRefs: List<FolderDeckCrossRef> = emptyList(),
    val cards: List<CardEntity> = emptyList(),
    val options: List<OptionEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val cardTagCrossRefs: List<CardTagCrossRef> = emptyList(),
    val deckTagCrossRefs: List<DeckTagCrossRef> = emptyList(),
    val folderTagCrossRefs: List<FolderTagCrossRef> = emptyList(),
    val userProfile: UserProfileEntity? = null,
    val dailyStats: List<DailyStatEntity> = emptyList(),
    val trophies: List<TrophyEntity> = emptyList(),
    val sessionRecords: List<SessionRecordEntity> = emptyList(),
    val stations: List<StationEntity> = emptyList(),
    val stationConcepts: List<StationConceptEntity> = emptyList(),
    val stationAttempts: List<StationAttemptEntity> = emptyList(),
    val stationFolders: List<StationFolderEntity> = emptyList(),
    val savedFilterGroups: List<SavedFilterGroupEntity> = emptyList(),
    val settings: AppSettingsSnapshot? = null
) {
    companion object {
        const val SCOPE_FULL = "FULL"
        const val SCOPE_SINGLE_DECK = "SINGLE_DECK"
    }
}

data class BackupPreview(
    val scope: String,
    val exportedAt: Long,
    val deckCount: Int,
    val folderCount: Int,
    val cardCount: Int,
    val unlockedTrophyCount: Int,
    val profileLevel: Int?,
    val profileXp: Long?,
    val dailyStreak: Int?,
    val sessionCount: Int,
    val includesSettings: Boolean,
    val primaryDeckName: String?,
    val stationCount: Int = 0
)

data class ImportBackupResult(
    val decksImported: Int,
    val cardsImported: Int,
    val mergedWithExisting: Boolean,
    val restoredLevel: Int?,
    val restoredXp: Long?,
    val stationsImported: Int = 0
)

object BackupTransferSerializer {
    private const val TRANSFER_PREFIX = "QF1:"
    private const val CURRENT_SCHEMA_VERSION = 3

    fun buildPreview(bundle: BackupBundle): BackupPreview {
        return BackupPreview(
            scope = bundle.scope,
            exportedAt = bundle.exportedAt,
            deckCount = bundle.decks.size,
            folderCount = bundle.folders.size,
            cardCount = bundle.cards.size,
            unlockedTrophyCount = bundle.trophies.count { it.isUnlocked },
            profileLevel = bundle.userProfile?.currentLevel,
            profileXp = bundle.userProfile?.totalXp,
            dailyStreak = bundle.userProfile?.dailyStreak,
            sessionCount = bundle.sessionRecords.size,
            includesSettings = bundle.settings != null,
            primaryDeckName = bundle.decks.firstOrNull()?.name,
            stationCount = bundle.stations.size
        )
    }

    fun encodeJson(bundle: BackupBundle, pretty: Boolean = false): String {
        val root = JSONObject().apply {
            put("schemaVersion", bundle.schemaVersion)
            put("scope", bundle.scope)
            put("exportedAt", bundle.exportedAt)
            put("appVersion", bundle.appVersion)

            put("decks", JSONArray().apply {
                bundle.decks.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("name", d.name)
                        put("colorHex", d.colorHex)
                        put("sourceFilename", d.sourceFilename)
                        put("isPaused", d.isPaused)
                        if (d.resumeOnEpochDay != null) put("resumeOnEpochDay", d.resumeOnEpochDay)
                        put("createdAt", d.createdAt)
                        put("updatedAt", d.updatedAt)
                    })
                }
            })

            put("folders", JSONArray().apply {
                bundle.folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("colorHex", f.colorHex)
                        if (f.parentId != null) put("parentId", f.parentId)
                        put("inheritParentColor", f.inheritParentColor)
                        put("isPaused", f.isPaused)
                        if (f.resumeOnEpochDay != null) put("resumeOnEpochDay", f.resumeOnEpochDay)
                        if (f.examDateEpochDay != null) put("examDateEpochDay", f.examDateEpochDay)
                        put("createdAt", f.createdAt)
                        put("updatedAt", f.updatedAt)
                    })
                }
            })

            put("folderDeckCrossRefs", JSONArray().apply {
                bundle.folderDeckCrossRefs.forEach { r ->
                    put(JSONObject().apply {
                        put("folderId", r.folderId)
                        put("deckId", r.deckId)
                    })
                }
            })

            put("cards", JSONArray().apply {
                bundle.cards.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("deckId", c.deckId)
                        put("question", c.question)
                        put("type", c.type)
                        if (c.explanation != null) put("explanation", c.explanation)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                        put("queueState", c.queueState)
                        put("dueTimestamp", c.dueTimestamp)
                        put("dueStudyDay", c.dueStudyDay)
                        put("intervalDays", c.intervalDays)
                        put("learningStepIndex", c.learningStepIndex)
                        put("isSuspended", c.isSuspended)
                        put("isLeech", c.isLeech)
                        put("isFlagged", c.isFlagged)
                        put("recentOutcomes", c.recentOutcomes)
                    })
                }
            })

            put("options", JSONArray().apply {
                bundle.options.forEach { o ->
                    put(JSONObject().apply {
                        put("id", o.id)
                        put("cardId", o.cardId)
                        put("optionIndex", o.optionIndex)
                        put("text", o.text)
                        put("isCorrect", o.isCorrect)
                        put("stability", o.stability)
                        put("difficulty", o.difficulty)
                        put("dueDate", o.dueDate)
                        if (o.lastReview != null) put("lastReview", o.lastReview)
                        put("reps", o.reps)
                        put("lapses", o.lapses)
                        put("state", o.state)
                    })
                }
            })

            put("tags", JSONArray().apply {
                bundle.tags.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("name", t.name)
                    })
                }
            })

            put("cardTagCrossRefs", JSONArray().apply {
                bundle.cardTagCrossRefs.forEach { r ->
                    put(JSONObject().apply {
                        put("cardId", r.cardId)
                        put("tagId", r.tagId)
                    })
                }
            })

            put("deckTagCrossRefs", JSONArray().apply {
                bundle.deckTagCrossRefs.forEach { r ->
                    put(JSONObject().apply {
                        put("deckId", r.deckId)
                        put("tagId", r.tagId)
                    })
                }
            })

            put("folderTagCrossRefs", JSONArray().apply {
                bundle.folderTagCrossRefs.forEach { r ->
                    put(JSONObject().apply {
                        put("folderId", r.folderId)
                        put("tagId", r.tagId)
                    })
                }
            })

            bundle.userProfile?.let { p ->
                put("userProfile", JSONObject().apply {
                    put("totalXp", p.totalXp)
                    put("currentLevel", p.currentLevel)
                    put("dailyStreak", p.dailyStreak)
                    put("longestDailyStreak", p.longestDailyStreak)
                    put("currentCorrectStreak", p.currentCorrectStreak)
                    put("highestCorrectStreak", p.highestCorrectStreak)
                    put("lastActiveEpochDay", p.lastActiveEpochDay)
                    put("totalQuestionsAnswered", p.totalQuestionsAnswered)
                    put("totalCorrectQuestions", p.totalCorrectQuestions)
                    put("totalWrongQuestions", p.totalWrongQuestions)
                    put("totalStudySessions", p.totalStudySessions)
                })
            }

            put("dailyStats", JSONArray().apply {
                bundle.dailyStats.forEach { s ->
                    put(JSONObject().apply {
                        put("dateEpochDay", s.dateEpochDay)
                        put("questionsCompleted", s.questionsCompleted)
                        put("xpEarned", s.xpEarned)
                        put("newCardsStudied", s.newCardsStudied)
                        put("reviewsCompleted", s.reviewsCompleted)
                        put("reviewedCorrect", s.reviewedCorrect)
                        put("lapsesCount", s.lapsesCount)
                    })
                }
            })

            put("trophies", JSONArray().apply {
                bundle.trophies.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("code", t.code)
                        put("title", t.title)
                        put("description", t.description)
                        put("category", t.category)
                        put("tier", t.tier)
                        put("targetValue", t.targetValue)
                        put("currentValue", t.currentValue)
                        put("isUnlocked", t.isUnlocked)
                        if (t.unlockedAt != null) put("unlockedAt", t.unlockedAt)
                    })
                }
            })

            put("sessionRecords", JSONArray().apply {
                bundle.sessionRecords.forEach { s ->
                    put(JSONObject().apply {
                        put("sourceType", s.sourceType)
                        put("sourceName", s.sourceName)
                        put("questionsAttempted", s.questionsAttempted)
                        put("questionsCorrect", s.questionsCorrect)
                        put("questionsWrong", s.questionsWrong)
                        put("xpGained", s.xpGained)
                        put("startTimestamp", s.startTimestamp)
                        put("endTimestamp", s.endTimestamp)
                    })
                }
            })

            bundle.settings?.let { st ->
                put("settings", JSONObject().apply {
                    put("isDarkMode", st.isDarkMode)
                    put("chimeVolume", st.chimeVolume.toDouble())
                    put("gradientThemeId", st.gradientThemeId)
                    put("userName", st.userName)
                    put("oledBlackMode", st.oledBlackMode)
                    put("cardContrastId", st.cardContrastId)
                    put("useCustomTheme", st.useCustomTheme)
                    put("customPrimaryHex", st.customPrimaryHex)
                    put("customSecondaryHex", st.customSecondaryHex)
                    put("rolloverHour", st.rolloverHour)
                    put("dailyNewLimit", st.dailyNewLimit)
                    put("dailyReviewLimit", st.dailyReviewLimit)
                    put("leechThreshold", st.leechThreshold)
                    put("studyTextScaleId", st.studyTextScaleId)
                    put("correctSoundId", st.correctSoundId)
                    put("logoFontId", st.logoFontId)
                    put("stationPassThreshold", st.stationPassThreshold)
                    put("stationBorderlineThreshold", st.stationBorderlineThreshold)
                    put("stationDifficultyOverride", st.stationDifficultyOverride)
                })
            }

            put("stations", JSONArray().apply {
                bundle.stations.forEach { s ->
                    put(JSONObject().apply {
                        put("caseId", s.caseId)
                        put("title", s.title)
                        put("stationType", s.stationType)
                        put("level", s.level)
                        put("topicGroup", s.topicGroup)
                        put("stem", s.stem)
                        put("candidateInstructions", s.candidateInstructions)
                        put("timeLimitMin", s.timeLimitMin)
                        put("modelAnswer", s.modelAnswer)
                        put("source", s.source)
                        put("verified", s.verified)
                        if (s.twistText != null) put("twistText", s.twistText)
                        put("twistTimeSec", s.twistTimeSec)
                        if (s.guidedHint != null) put("guidedHint", s.guidedHint)
                        put("createdAt", s.createdAt)
                        put("updatedAt", s.updatedAt)
                        put("queueState", s.queueState)
                        put("dueTimestamp", s.dueTimestamp)
                        put("dueStudyDay", s.dueStudyDay)
                        put("intervalDays", s.intervalDays)
                        put("learningStepIndex", s.learningStepIndex)
                        put("reps", s.reps)
                        put("lapses", s.lapses)
                        put("stability", s.stability)
                        put("difficulty", s.difficulty)
                        if (s.lastReview != null) put("lastReview", s.lastReview)
                        if (s.folderId != null) put("folderId", s.folderId)
                        put("tags", s.tags)
                        put("isPaused", s.isPaused)
                        if (s.resumeOnEpochDay != null) put("resumeOnEpochDay", s.resumeOnEpochDay)
                    })
                }
            })

            put("stationConcepts", JSONArray().apply {
                bundle.stationConcepts.forEach { c ->
                    put(JSONObject().apply {
                        put("caseId", c.caseId)
                        put("conceptId", c.conceptId)
                        put("seq", c.seq)
                        put("section", c.section)
                        put("concept", c.concept)
                        put("synonyms", c.synonyms)
                        put("critical", c.critical)
                        put("negationProne", c.negationProne)
                        put("value", c.value)
                        put("whyItMatters", c.whyItMatters)
                        put("commonMistake", c.commonMistake)
                        put("alternatives", c.alternatives)
                        put("linkedNodeId", c.linkedNodeId)
                    })
                }
            })

            put("stationAttempts", JSONArray().apply {
                bundle.stationAttempts.forEach { a ->
                    put(JSONObject().apply {
                        put("caseId", a.caseId)
                        put("stationTitle", a.stationTitle)
                        put("stationType", a.stationType)
                        put("topicGroup", a.topicGroup)
                        put("contentLevel", a.contentLevel)
                        put("supportMode", a.supportMode)
                        put("confirmedScorePercent", a.confirmedScorePercent)
                        put("band", a.band)
                        put("criticalMissedCount", a.criticalMissedCount)
                        put("cappedByCritical", a.cappedByCritical)
                        put("rating", a.rating)
                        put("sectionScoresJson", a.sectionScoresJson)
                        put("confirmedFoundIdsJson", a.confirmedFoundIdsJson)
                        put("confirmedMissedIdsJson", a.confirmedMissedIdsJson)
                        put("confirmedUnsureIdsJson", a.confirmedUnsureIdsJson)
                        put("userAnswerSectionsJson", a.userAnswerSectionsJson)
                        put("createdMissCardIdsJson", a.createdMissCardIdsJson)
                        put("elapsedSeconds", a.elapsedSeconds)
                        put("completedAt", a.completedAt)
                    })
                }
            })

            put("stationFolders", JSONArray().apply {
                bundle.stationFolders.forEach { sf ->
                    put(JSONObject().apply {
                        put("id", sf.id)
                        put("name", sf.name)
                        put("colorHex", sf.colorHex)
                        if (sf.parentId != null) put("parentId", sf.parentId)
                        put("inheritParentColor", sf.inheritParentColor)
                        put("isPaused", sf.isPaused)
                        if (sf.resumeOnEpochDay != null) put("resumeOnEpochDay", sf.resumeOnEpochDay)
                        if (sf.examDateEpochDay != null) put("examDateEpochDay", sf.examDateEpochDay)
                        put("createdAt", sf.createdAt)
                        put("updatedAt", sf.updatedAt)
                    })
                }
            })

            put("savedFilterGroups", JSONArray().apply {
                bundle.savedFilterGroups.forEach { fg ->
                    put(JSONObject().apply {
                        put("id", fg.id)
                        put("scope", fg.scope)
                        put("name", fg.name)
                        if (fg.folderId != null) put("folderId", fg.folderId)
                        put("typeFilters", fg.typeFilters)
                        put("levelFilters", fg.levelFilters)
                        put("tagFilters", fg.tagFilters)
                        put("matchAllTags", fg.matchAllTags)
                        put("dueOnly", fg.dueOnly)
                        put("verifiedOnly", fg.verifiedOnly)
                        put("query", fg.query)
                        put("createdAt", fg.createdAt)
                    })
                }
            })
        }
        return if (pretty) root.toString(2) else root.toString()
    }

    fun encodeTransferCode(bundle: BackupBundle): String {
        val compactJson = encodeJson(bundle, pretty = false).toByteArray(Charsets.UTF_8)
        val compressedOut = ByteArrayOutputStream()
        GZIPOutputStream(compressedOut).use { gzip ->
            gzip.write(compactJson)
        }
        val gzipBytes = compressedOut.toByteArray()
        val crc = CRC32().apply { update(gzipBytes) }.value
        val combined = ByteBuffer.allocate(4 + gzipBytes.size)
            .putInt(crc.toInt())
            .put(gzipBytes)
            .array()
        return TRANSFER_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decodeAuto(rawInput: String): Result<Pair<BackupBundle, BackupPreview>> {
        return runCatching {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) {
                throw IllegalArgumentException("Input is empty.")
            }

            val jsonText = if (trimmed.startsWith(TRANSFER_PREFIX, ignoreCase = true)) {
                val payload = trimmed.substring(TRANSFER_PREFIX.length).replace("\\s+".toRegex(), "")
                val rawBytes = Base64.decode(payload, Base64.DEFAULT)
                if (rawBytes.size < 6) {
                    throw IllegalArgumentException("Transfer code is too short or corrupted.")
                }
                val expectedCrc = ByteBuffer.wrap(rawBytes, 0, 4).int.toLong() and 0xFFFF_FFFFL
                val gzipBytes = rawBytes.copyOfRange(4, rawBytes.size)
                val actualCrc = CRC32().apply { update(gzipBytes) }.value and 0xFFFF_FFFFL
                if (expectedCrc != actualCrc) {
                    throw IllegalArgumentException("Checksum mismatch — transfer code appears incomplete or corrupted.")
                }
                GZIPInputStream(ByteArrayInputStream(gzipBytes)).bufferedReader(Charsets.UTF_8).use {
                    it.readText()
                }
            } else if (trimmed.startsWith("{")) {
                trimmed
            } else {
                throw IllegalArgumentException("Unrecognized format. Paste a QF1: transfer code or choose a .json backup file.")
            }

            val bundle = parseJson(jsonText)
            bundle to buildPreview(bundle)
        }
    }

    private fun parseJson(jsonText: String): BackupBundle {
        val root = JSONObject(jsonText)
        val schemaVersion = root.optInt("schemaVersion", 0)
        if (schemaVersion !in 1..CURRENT_SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported backup schema version ($schemaVersion).")
        }
        val scope = root.optString("scope", BackupBundle.SCOPE_FULL)
            .takeIf { it == BackupBundle.SCOPE_FULL || it == BackupBundle.SCOPE_SINGLE_DECK }
            ?: BackupBundle.SCOPE_FULL
        val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())
        val appVersion = root.optString("appVersion", "1.1")

        val decks = root.optJSONArray("decks").toList { obj ->
            DeckEntity(
                id = obj.getLong("id"),
                name = obj.getString("name"),
                colorHex = obj.optString("colorHex", "#8B3DFF"),
                sourceFilename = obj.optString("sourceFilename", ""),
                isPaused = obj.optBoolean("isPaused", false),
                resumeOnEpochDay = if (obj.has("resumeOnEpochDay") && !obj.isNull("resumeOnEpochDay")) obj.getLong("resumeOnEpochDay") else null,
                createdAt = obj.optLong("createdAt", exportedAt),
                updatedAt = obj.optLong("updatedAt", exportedAt)
            )
        }

        val folders = root.optJSONArray("folders").toList { obj ->
            FolderEntity(
                id = obj.getLong("id"),
                name = obj.getString("name"),
                colorHex = obj.optString("colorHex", "#9C27B0"),
                parentId = if (obj.has("parentId") && !obj.isNull("parentId")) obj.getLong("parentId") else null,
                inheritParentColor = obj.optBoolean("inheritParentColor", true),
                isPaused = obj.optBoolean("isPaused", false),
                resumeOnEpochDay = if (obj.has("resumeOnEpochDay") && !obj.isNull("resumeOnEpochDay")) obj.getLong("resumeOnEpochDay") else null,
                examDateEpochDay = if (obj.has("examDateEpochDay") && !obj.isNull("examDateEpochDay")) obj.getLong("examDateEpochDay") else null,
                createdAt = obj.optLong("createdAt", exportedAt),
                updatedAt = obj.optLong("updatedAt", exportedAt)
            )
        }

        val folderDeckCrossRefs = root.optJSONArray("folderDeckCrossRefs").toList { obj ->
            FolderDeckCrossRef(
                folderId = obj.getLong("folderId"),
                deckId = obj.getLong("deckId")
            )
        }

        val cards = root.optJSONArray("cards").toList { obj ->
            CardEntity(
                id = obj.getLong("id"),
                deckId = obj.getLong("deckId"),
                question = obj.getString("question"),
                type = obj.optString("type", "single"),
                explanation = obj.optString("explanation").takeIf { obj.has("explanation") && !obj.isNull("explanation") && it.isNotBlank() },
                createdAt = obj.optLong("createdAt", exportedAt),
                updatedAt = obj.optLong("updatedAt", exportedAt),
                queueState = obj.optInt("queueState", CardEntity.QUEUE_NEW),
                dueTimestamp = obj.optLong("dueTimestamp", 0L),
                dueStudyDay = obj.optLong("dueStudyDay", 0L),
                intervalDays = obj.optInt("intervalDays", 0),
                learningStepIndex = obj.optInt("learningStepIndex", 0),
                isSuspended = obj.optBoolean("isSuspended", false),
                isLeech = obj.optBoolean("isLeech", false),
                isFlagged = obj.optBoolean("isFlagged", false),
                recentOutcomes = obj.optString("recentOutcomes", "")
            )
        }

        val options = root.optJSONArray("options").toList { obj ->
            OptionEntity(
                id = obj.optLong("id", 0L),
                cardId = obj.getLong("cardId"),
                optionIndex = obj.optInt("optionIndex", 0),
                text = obj.getString("text"),
                isCorrect = obj.optBoolean("isCorrect", false),
                stability = obj.optDouble("stability", 0.0),
                difficulty = obj.optDouble("difficulty", 0.0),
                dueDate = obj.optLong("dueDate", exportedAt),
                lastReview = if (obj.has("lastReview") && !obj.isNull("lastReview")) obj.getLong("lastReview") else null,
                reps = obj.optInt("reps", 0),
                lapses = obj.optInt("lapses", 0),
                state = obj.optInt("state", 0)
            )
        }

        val tags = root.optJSONArray("tags").toList { obj ->
            TagEntity(
                id = obj.getLong("id"),
                name = obj.getString("name")
            )
        }

        val cardTagCrossRefs = root.optJSONArray("cardTagCrossRefs").toList { obj ->
            CardTagCrossRef(cardId = obj.getLong("cardId"), tagId = obj.getLong("tagId"))
        }

        val deckTagCrossRefs = root.optJSONArray("deckTagCrossRefs").toList { obj ->
            DeckTagCrossRef(deckId = obj.getLong("deckId"), tagId = obj.getLong("tagId"))
        }

        val folderTagCrossRefs = root.optJSONArray("folderTagCrossRefs").toList { obj ->
            FolderTagCrossRef(folderId = obj.getLong("folderId"), tagId = obj.getLong("tagId"))
        }

        val userProfile = root.optJSONObject("userProfile")?.let { p ->
            UserProfileEntity(
                id = 1,
                totalXp = p.optLong("totalXp", 0L),
                currentLevel = p.optInt("currentLevel", 1),
                dailyStreak = p.optInt("dailyStreak", 0),
                longestDailyStreak = p.optInt("longestDailyStreak", 0),
                currentCorrectStreak = p.optInt("currentCorrectStreak", 0),
                highestCorrectStreak = p.optInt("highestCorrectStreak", 0),
                lastActiveEpochDay = p.optLong("lastActiveEpochDay", 0L),
                totalQuestionsAnswered = p.optInt("totalQuestionsAnswered", 0),
                totalCorrectQuestions = p.optInt("totalCorrectQuestions", 0),
                totalWrongQuestions = p.optInt("totalWrongQuestions", 0),
                totalStudySessions = p.optInt("totalStudySessions", 0)
            )
        }

        val dailyStats = root.optJSONArray("dailyStats").toList { obj ->
            DailyStatEntity(
                dateEpochDay = obj.getLong("dateEpochDay"),
                questionsCompleted = obj.optInt("questionsCompleted", 0),
                xpEarned = obj.optInt("xpEarned", 0),
                newCardsStudied = obj.optInt("newCardsStudied", 0),
                reviewsCompleted = obj.optInt("reviewsCompleted", 0),
                reviewedCorrect = obj.optInt("reviewedCorrect", 0),
                lapsesCount = obj.optInt("lapsesCount", 0)
            )
        }

        val trophies = root.optJSONArray("trophies").toList { obj ->
            TrophyEntity(
                id = obj.getString("id"),
                code = obj.getString("code"),
                title = obj.getString("title"),
                description = obj.getString("description"),
                category = obj.getString("category"),
                tier = obj.getString("tier"),
                targetValue = obj.optInt("targetValue", 1),
                currentValue = obj.optInt("currentValue", 0),
                isUnlocked = obj.optBoolean("isUnlocked", false),
                unlockedAt = if (obj.has("unlockedAt") && !obj.isNull("unlockedAt")) obj.getLong("unlockedAt") else null
            )
        }

        val sessionRecords = root.optJSONArray("sessionRecords").toList { obj ->
            SessionRecordEntity(
                id = 0,
                sourceType = obj.optString("sourceType", "DECK"),
                sourceName = obj.optString("sourceName", "Session"),
                questionsAttempted = obj.optInt("questionsAttempted", 0),
                questionsCorrect = obj.optInt("questionsCorrect", 0),
                questionsWrong = obj.optInt("questionsWrong", 0),
                xpGained = obj.optInt("xpGained", 0),
                startTimestamp = obj.optLong("startTimestamp", exportedAt),
                endTimestamp = obj.optLong("endTimestamp", exportedAt)
            )
        }

        val settings = root.optJSONObject("settings")?.let { st ->
            AppSettingsSnapshot(
                isDarkMode = st.optBoolean("isDarkMode", false),
                chimeVolume = st.optDouble("chimeVolume", 1.0).toFloat(),
                gradientThemeId = st.optString("gradientThemeId", "original"),
                userName = st.optString("userName", "Medical Student"),
                oledBlackMode = st.optBoolean("oledBlackMode", false),
                cardContrastId = st.optString("cardContrastId", "balanced"),
                useCustomTheme = st.optBoolean("useCustomTheme", false),
                customPrimaryHex = st.optString("customPrimaryHex", "#E91E63"),
                customSecondaryHex = st.optString("customSecondaryHex", "#8B3DFF"),
                rolloverHour = st.optInt("rolloverHour", 4),
                dailyNewLimit = st.optInt("dailyNewLimit", 20),
                dailyReviewLimit = st.optInt("dailyReviewLimit", 150),
                leechThreshold = st.optInt("leechThreshold", 8),
                studyTextScaleId = st.optString("studyTextScaleId", com.example.ui.theme.StudyTextScale.COMFORTABLE.id),
                correctSoundId = st.optString("correctSoundId", com.example.ui.util.CorrectSoundPreset.CLASSIC.id),
                logoFontId = st.optString("logoFontId", LogoFontPreset.CLASSIC.id),
                stationPassThreshold = st.optInt("stationPassThreshold", 70),
                stationBorderlineThreshold = st.optInt("stationBorderlineThreshold", 50),
                stationDifficultyOverride = st.optBoolean("stationDifficultyOverride", false)
            )
        }

        val stations = root.optJSONArray("stations").toList { obj ->
            StationEntity(
                caseId = obj.getString("caseId"),
                title = obj.getString("title"),
                stationType = obj.optString("stationType", "Emergency"),
                level = obj.optInt("level", 1),
                topicGroup = obj.optString("topicGroup", ""),
                stem = obj.optString("stem", ""),
                candidateInstructions = obj.optString("candidateInstructions", ""),
                timeLimitMin = obj.optInt("timeLimitMin", 5),
                modelAnswer = obj.optString("modelAnswer", ""),
                source = obj.optString("source", ""),
                verified = obj.optBoolean("verified", true),
                twistText = obj.optString("twistText").takeIf { obj.has("twistText") && !obj.isNull("twistText") && it.isNotBlank() },
                twistTimeSec = obj.optInt("twistTimeSec", 150),
                guidedHint = obj.optString("guidedHint").takeIf { obj.has("guidedHint") && !obj.isNull("guidedHint") && it.isNotBlank() },
                createdAt = obj.optLong("createdAt", exportedAt),
                updatedAt = obj.optLong("updatedAt", exportedAt),
                queueState = obj.optInt("queueState", CardEntity.QUEUE_NEW),
                dueTimestamp = obj.optLong("dueTimestamp", 0L),
                dueStudyDay = obj.optLong("dueStudyDay", 0L),
                intervalDays = obj.optInt("intervalDays", 0),
                learningStepIndex = obj.optInt("learningStepIndex", 0),
                reps = obj.optInt("reps", 0),
                lapses = obj.optInt("lapses", 0),
                stability = obj.optDouble("stability", 0.0),
                difficulty = obj.optDouble("difficulty", 0.0),
                lastReview = if (obj.has("lastReview") && !obj.isNull("lastReview")) obj.getLong("lastReview") else null,
                folderId = if (obj.has("folderId") && !obj.isNull("folderId")) obj.getLong("folderId") else null,
                tags = obj.optString("tags", ""),
                isPaused = obj.optBoolean("isPaused", false),
                resumeOnEpochDay = if (obj.has("resumeOnEpochDay") && !obj.isNull("resumeOnEpochDay")) obj.getLong("resumeOnEpochDay") else null
            )
        }

        val stationConcepts = root.optJSONArray("stationConcepts").toList { obj ->
            StationConceptEntity(
                caseId = obj.getString("caseId"),
                conceptId = obj.getString("conceptId"),
                seq = obj.optInt("seq", 0),
                section = obj.optString("section", "Assess"),
                concept = obj.optString("concept", ""),
                synonyms = obj.optString("synonyms", ""),
                critical = obj.optBoolean("critical", false),
                negationProne = obj.optBoolean("negationProne", false),
                value = obj.optString("value", ""),
                whyItMatters = obj.optString("whyItMatters", ""),
                commonMistake = obj.optString("commonMistake", ""),
                alternatives = obj.optString("alternatives", ""),
                linkedNodeId = obj.optString("linkedNodeId", "")
            )
        }

        val stationAttempts = root.optJSONArray("stationAttempts").toList { obj ->
            StationAttemptEntity(
                caseId = obj.getString("caseId"),
                stationTitle = obj.optString("stationTitle", ""),
                stationType = obj.optString("stationType", "Emergency"),
                topicGroup = obj.optString("topicGroup", ""),
                contentLevel = obj.optInt("contentLevel", 1),
                supportMode = obj.optString("supportMode", "STANDARD"),
                confirmedScorePercent = obj.optInt("confirmedScorePercent", 0),
                band = obj.optString("band", "BORDERLINE"),
                criticalMissedCount = obj.optInt("criticalMissedCount", 0),
                cappedByCritical = obj.optBoolean("cappedByCritical", false),
                rating = obj.optString("rating", "GOOD"),
                sectionScoresJson = obj.optString("sectionScoresJson", "{}"),
                confirmedFoundIdsJson = obj.optString("confirmedFoundIdsJson", "[]"),
                confirmedMissedIdsJson = obj.optString("confirmedMissedIdsJson", "[]"),
                confirmedUnsureIdsJson = obj.optString("confirmedUnsureIdsJson", "[]"),
                userAnswerSectionsJson = obj.optString("userAnswerSectionsJson", "{}"),
                createdMissCardIdsJson = obj.optString("createdMissCardIdsJson", "[]"),
                elapsedSeconds = obj.optInt("elapsedSeconds", 0),
                completedAt = obj.optLong("completedAt", exportedAt)
            )
        }

        val stationFolders = root.optJSONArray("stationFolders").toList { obj ->
            StationFolderEntity(
                id = obj.getLong("id"),
                name = obj.getString("name"),
                colorHex = obj.optString("colorHex", "#0EA5E9"),
                parentId = if (obj.has("parentId") && !obj.isNull("parentId")) obj.getLong("parentId") else null,
                inheritParentColor = obj.optBoolean("inheritParentColor", true),
                isPaused = obj.optBoolean("isPaused", false),
                resumeOnEpochDay = if (obj.has("resumeOnEpochDay") && !obj.isNull("resumeOnEpochDay")) obj.getLong("resumeOnEpochDay") else null,
                examDateEpochDay = if (obj.has("examDateEpochDay") && !obj.isNull("examDateEpochDay")) obj.getLong("examDateEpochDay") else null,
                createdAt = obj.optLong("createdAt", exportedAt),
                updatedAt = obj.optLong("updatedAt", exportedAt)
            )
        }

        val savedFilterGroups = root.optJSONArray("savedFilterGroups").toList { obj ->
            SavedFilterGroupEntity(
                id = obj.getLong("id"),
                scope = obj.optString("scope", SavedFilterGroupEntity.SCOPE_LIBRARY),
                name = obj.getString("name"),
                folderId = if (obj.has("folderId") && !obj.isNull("folderId")) obj.getLong("folderId") else null,
                typeFilters = obj.optString("typeFilters", ""),
                levelFilters = obj.optString("levelFilters", ""),
                tagFilters = obj.optString("tagFilters", ""),
                matchAllTags = obj.optBoolean("matchAllTags", false),
                dueOnly = obj.optBoolean("dueOnly", false),
                verifiedOnly = obj.optBoolean("verifiedOnly", false),
                query = obj.optString("query", ""),
                createdAt = obj.optLong("createdAt", exportedAt)
            )
        }

        return BackupBundle(
            schemaVersion = schemaVersion,
            scope = scope,
            exportedAt = exportedAt,
            appVersion = appVersion,
            decks = decks,
            folders = folders,
            folderDeckCrossRefs = folderDeckCrossRefs,
            cards = cards,
            options = options,
            tags = tags,
            cardTagCrossRefs = cardTagCrossRefs,
            deckTagCrossRefs = deckTagCrossRefs,
            folderTagCrossRefs = folderTagCrossRefs,
            userProfile = userProfile,
            dailyStats = dailyStats,
            trophies = trophies,
            sessionRecords = sessionRecords,
            stations = stations,
            stationConcepts = stationConcepts,
            stationAttempts = stationAttempts,
            stationFolders = stationFolders,
            savedFilterGroups = savedFilterGroups,
            settings = settings
        )
    }

    private inline fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val list = ArrayList<T>(length())
        for (i in 0 until length()) {
            list.add(mapper(getJSONObject(i)))
        }
        return list
    }
}
