package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.fsrs.AnkiRating
import com.example.domain.study.QuestionPhase
import com.example.domain.study.StudyFilterMode
import com.example.domain.study.StudySessionConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class SavedSlotState(
    val displayOptionIds: List<Long>,
    val selectedOptionIds: Set<Long>,
    val incorrectAttemptsCount: Int,
    val phase: QuestionPhase,
    val awardedXp: Int,
    val explanationMessage: String?,
    val isDueAtStart: Boolean,
    val selectedAnkiRating: AnkiRating?,
    val suggestedAnkiRating: AnkiRating?,
    val autoRatingReason: String?
)

data class InProgressSessionSnapshot(
    val sessionId: String,
    val sourceName: String,
    val sourceType: String,
    val savedAtMs: Long,
    val config: StudySessionConfig,
    val queueCardIds: List<Long>,
    val originalTotal: Int,
    val currentQueueIndex: Int,
    val furthestActiveIndex: Int,
    val sessionTotalXp: Int,
    val latestLevel: Int,
    val leveledUpInSession: Boolean,
    val firstAttemptSuccessCardIds: Set<Long>,
    val correctedCardIds: Set<Long>,
    val failedCardIds: Set<Long>,
    val everIncorrectCardIds: Set<Long>,
    val firstPassSelectedOptionIdsByCardId: Map<Long, Set<Long>>,
    val committedRatingsByIndex: Map<Int, AnkiRating>,
    val committedPassedByIndex: Map<Int, Boolean>,
    val reQueuedSlots: Map<Int, Long>,
    val slotStates: Map<Int, SavedSlotState>
) {
    val answeredCount: Int
        get() = slotStates.values.count {
            it.phase == QuestionPhase.COMPLETED_CORRECT_FIRST_ATTEMPT ||
                it.phase == QuestionPhase.COMPLETED_CORRECTED_SECOND_ATTEMPT ||
                it.phase == QuestionPhase.COMPLETED_WRONG
        }

    val displayQuestionNumber: Int
        get() = (currentQueueIndex + 1).coerceIn(1, queueCardIds.size.coerceAtLeast(1))

    val displayTotalQuestions: Int
        get() = queueCardIds.size.coerceAtLeast(1)
}

/**
 * Persists the currently active unfinished study session locally via SharedPreferences JSON
 * so accidental Back presses or OS process termination never lose quiz progress.
 */
class InProgressSessionStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _snapshot = MutableStateFlow(readSnapshot())
    val snapshot: StateFlow<InProgressSessionSnapshot?> = _snapshot.asStateFlow()

    fun save(snapshot: InProgressSessionSnapshot) {
        if (snapshot.queueCardIds.isEmpty()) {
            clear()
            return
        }
        val encoded = encodeJson(snapshot)
        prefs.edit().putString(KEY_ACTIVE_SESSION_JSON, encoded).apply()
        _snapshot.value = snapshot
    }

    fun clear() {
        prefs.edit().remove(KEY_ACTIVE_SESSION_JSON).apply()
        _snapshot.value = null
    }

    fun reload(): InProgressSessionSnapshot? {
        val loaded = readSnapshot()
        _snapshot.value = loaded
        return loaded
    }

    private fun readSnapshot(): InProgressSessionSnapshot? {
        val raw = prefs.getString(KEY_ACTIVE_SESSION_JSON, null) ?: return null
        if (raw.isBlank()) return null
        return decodeJson(raw)
    }

    companion object {
        private const val PREFS_NAME = "quizforge_active_session"
        private const val KEY_ACTIVE_SESSION_JSON = "active_session_v1"

        fun encodeJson(s: InProgressSessionSnapshot): String {
            val root = JSONObject()
            root.put("sessionId", s.sessionId)
            root.put("sourceName", s.sourceName)
            root.put("sourceType", s.sourceType)
            root.put("savedAtMs", s.savedAtMs)

            val cfg = JSONObject()
            if (s.config.roundSize != null) {
                cfg.put("roundSize", s.config.roundSize)
            } else {
                cfg.put("roundSize", JSONObject.NULL)
            }
            cfg.put("filterMode", s.config.filterMode.id)
            cfg.put("directAnswerMode", s.config.directAnswerMode)
            root.put("config", cfg)

            root.put("queueCardIds", JSONArray(s.queueCardIds))
            root.put("originalTotal", s.originalTotal)
            root.put("currentQueueIndex", s.currentQueueIndex)
            root.put("furthestActiveIndex", s.furthestActiveIndex)
            root.put("sessionTotalXp", s.sessionTotalXp)
            root.put("latestLevel", s.latestLevel)
            root.put("leveledUpInSession", s.leveledUpInSession)

            root.put("firstAttemptSuccessCardIds", JSONArray(s.firstAttemptSuccessCardIds.toList()))
            root.put("correctedCardIds", JSONArray(s.correctedCardIds.toList()))
            root.put("failedCardIds", JSONArray(s.failedCardIds.toList()))
            root.put("everIncorrectCardIds", JSONArray(s.everIncorrectCardIds.toList()))

            val firstPassObj = JSONObject()
            s.firstPassSelectedOptionIdsByCardId.forEach { (cardId, opts) ->
                firstPassObj.put(cardId.toString(), JSONArray(opts.toList()))
            }
            root.put("firstPassSelectedOptionIdsByCardId", firstPassObj)

            val ratingsObj = JSONObject()
            s.committedRatingsByIndex.forEach { (idx, rating) ->
                ratingsObj.put(idx.toString(), rating.name)
            }
            root.put("committedRatingsByIndex", ratingsObj)

            val passedObj = JSONObject()
            s.committedPassedByIndex.forEach { (idx, passed) ->
                passedObj.put(idx.toString(), passed)
            }
            root.put("committedPassedByIndex", passedObj)

            val requeuedObj = JSONObject()
            s.reQueuedSlots.forEach { (idx, cardId) ->
                requeuedObj.put(idx.toString(), cardId)
            }
            root.put("reQueuedSlots", requeuedObj)

            val slotsObj = JSONObject()
            s.slotStates.forEach { (idx, slot) ->
                val so = JSONObject()
                so.put("displayOptionIds", JSONArray(slot.displayOptionIds))
                so.put("selectedOptionIds", JSONArray(slot.selectedOptionIds.toList()))
                so.put("incorrectAttemptsCount", slot.incorrectAttemptsCount)
                so.put("phase", slot.phase.name)
                so.put("awardedXp", slot.awardedXp)
                if (slot.explanationMessage != null) {
                    so.put("explanationMessage", slot.explanationMessage)
                } else {
                    so.put("explanationMessage", JSONObject.NULL)
                }
                so.put("isDueAtStart", slot.isDueAtStart)
                if (slot.selectedAnkiRating != null) {
                    so.put("selectedAnkiRating", slot.selectedAnkiRating.name)
                }
                if (slot.suggestedAnkiRating != null) {
                    so.put("suggestedAnkiRating", slot.suggestedAnkiRating.name)
                }
                if (slot.autoRatingReason != null) {
                    so.put("autoRatingReason", slot.autoRatingReason)
                }
                slotsObj.put(idx.toString(), so)
            }
            root.put("slotStates", slotsObj)

            return root.toString()
        }

        fun decodeJson(raw: String): InProgressSessionSnapshot? {
            return try {
                val root = JSONObject(raw)
                val queueArr = root.optJSONArray("queueCardIds") ?: return null
                val queueIds = List(queueArr.length()) { queueArr.getLong(it) }
                if (queueIds.isEmpty()) return null

                val cfgObj = root.optJSONObject("config")
                val roundSize = if (cfgObj != null && !cfgObj.isNull("roundSize")) {
                    cfgObj.optInt("roundSize").takeIf { it > 0 }
                } else null
                val filterId = cfgObj?.optString("filterMode")
                val filterMode = StudyFilterMode.entries.firstOrNull { it.id == filterId }
                    ?: StudyFilterMode.ALL_DUE_FIRST
                val directMode = cfgObj?.optBoolean("directAnswerMode", false) ?: false

                fun readLongSet(key: String): Set<Long> {
                    val arr = root.optJSONArray(key) ?: return emptySet()
                    return buildSet {
                        for (i in 0 until arr.length()) add(arr.getLong(i))
                    }
                }

                val firstPassObj = root.optJSONObject("firstPassSelectedOptionIdsByCardId")
                val firstPassMap = mutableMapOf<Long, Set<Long>>()
                if (firstPassObj != null) {
                    val keys = firstPassObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val cardId = k.toLongOrNull() ?: continue
                        val arr = firstPassObj.optJSONArray(k) ?: continue
                        firstPassMap[cardId] = buildSet {
                            for (i in 0 until arr.length()) add(arr.getLong(i))
                        }
                    }
                }

                val ratingsObj = root.optJSONObject("committedRatingsByIndex")
                val ratingsMap = mutableMapOf<Int, AnkiRating>()
                if (ratingsObj != null) {
                    val keys = ratingsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val idx = k.toIntOrNull() ?: continue
                        val rating = runCatching { AnkiRating.valueOf(ratingsObj.getString(k)) }.getOrNull() ?: continue
                        ratingsMap[idx] = rating
                    }
                }

                val passedObj = root.optJSONObject("committedPassedByIndex")
                val passedMap = mutableMapOf<Int, Boolean>()
                if (passedObj != null) {
                    val keys = passedObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val idx = k.toIntOrNull() ?: continue
                        passedMap[idx] = passedObj.getBoolean(k)
                    }
                }

                val requeuedObj = root.optJSONObject("reQueuedSlots")
                val requeuedMap = mutableMapOf<Int, Long>()
                if (requeuedObj != null) {
                    val keys = requeuedObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val idx = k.toIntOrNull() ?: continue
                        requeuedMap[idx] = requeuedObj.getLong(k)
                    }
                }

                val slotsObj = root.optJSONObject("slotStates")
                val slotsMap = mutableMapOf<Int, SavedSlotState>()
                if (slotsObj != null) {
                    val keys = slotsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val idx = k.toIntOrNull() ?: continue
                        val so = slotsObj.optJSONObject(k) ?: continue
                        val dispArr = so.optJSONArray("displayOptionIds") ?: JSONArray()
                        val dispIds = List(dispArr.length()) { dispArr.getLong(it) }
                        val selArr = so.optJSONArray("selectedOptionIds") ?: JSONArray()
                        val selIds = buildSet {
                            for (i in 0 until selArr.length()) add(selArr.getLong(i))
                        }
                        val phase = runCatching {
                            QuestionPhase.valueOf(so.getString("phase"))
                        }.getOrDefault(QuestionPhase.AWAITING_REVEAL)
                        val exp = if (so.isNull("explanationMessage")) null else so.optString("explanationMessage").takeIf { it.isNotEmpty() }
                        val selRating = if (so.has("selectedAnkiRating") && !so.isNull("selectedAnkiRating")) {
                            runCatching { AnkiRating.valueOf(so.getString("selectedAnkiRating")) }.getOrNull()
                        } else null
                        val sugRating = if (so.has("suggestedAnkiRating") && !so.isNull("suggestedAnkiRating")) {
                            runCatching { AnkiRating.valueOf(so.getString("suggestedAnkiRating")) }.getOrNull()
                        } else null
                        val reason = if (so.has("autoRatingReason") && !so.isNull("autoRatingReason")) {
                            so.optString("autoRatingReason").takeIf { it.isNotEmpty() }
                        } else null

                        slotsMap[idx] = SavedSlotState(
                            displayOptionIds = dispIds,
                            selectedOptionIds = selIds,
                            incorrectAttemptsCount = so.optInt("incorrectAttemptsCount", 0),
                            phase = phase,
                            awardedXp = so.optInt("awardedXp", 0),
                            explanationMessage = exp,
                            isDueAtStart = so.optBoolean("isDueAtStart", false),
                            selectedAnkiRating = selRating,
                            suggestedAnkiRating = sugRating,
                            autoRatingReason = reason
                        )
                    }
                }

                InProgressSessionSnapshot(
                    sessionId = root.optString("sessionId").ifBlank { "restored" },
                    sourceName = root.optString("sourceName", "Study Session"),
                    sourceType = root.optString("sourceType", "DECK"),
                    savedAtMs = root.optLong("savedAtMs", System.currentTimeMillis()),
                    config = StudySessionConfig(
                        roundSize = roundSize,
                        filterMode = filterMode,
                        directAnswerMode = directMode
                    ),
                    queueCardIds = queueIds,
                    originalTotal = root.optInt("originalTotal", queueIds.size).coerceAtLeast(1),
                    currentQueueIndex = root.optInt("currentQueueIndex", 0).coerceIn(0, queueIds.lastIndex),
                    furthestActiveIndex = root.optInt("furthestActiveIndex", 0).coerceIn(0, queueIds.lastIndex),
                    sessionTotalXp = root.optInt("sessionTotalXp", 0).coerceAtLeast(0),
                    latestLevel = root.optInt("latestLevel", 1).coerceAtLeast(1),
                    leveledUpInSession = root.optBoolean("leveledUpInSession", false),
                    firstAttemptSuccessCardIds = readLongSet("firstAttemptSuccessCardIds"),
                    correctedCardIds = readLongSet("correctedCardIds"),
                    failedCardIds = readLongSet("failedCardIds"),
                    everIncorrectCardIds = readLongSet("everIncorrectCardIds"),
                    firstPassSelectedOptionIdsByCardId = firstPassMap,
                    committedRatingsByIndex = ratingsMap,
                    committedPassedByIndex = passedMap,
                    reQueuedSlots = requeuedMap,
                    slotStates = slotsMap
                )
            } catch (_: Throwable) {
                null
            }
        }

        @Volatile
        private var INSTANCE: InProgressSessionStore? = null

        @Volatile
        private var INSTANCE_FILES_DIR: String? = null

        fun getInstance(context: Context): InProgressSessionStore {
            val appCtx = context.applicationContext
            val filesDirPath = appCtx.filesDir.absolutePath
            val existing = INSTANCE
            if (existing != null && INSTANCE_FILES_DIR == filesDirPath) {
                return existing
            }
            return synchronized(this) {
                val doubleCheck = INSTANCE
                if (doubleCheck != null && INSTANCE_FILES_DIR == filesDirPath) {
                    return@synchronized doubleCheck
                }
                val instance = InProgressSessionStore(appCtx)
                INSTANCE = instance
                INSTANCE_FILES_DIR = filesDirPath
                instance
            }
        }
    }
}
