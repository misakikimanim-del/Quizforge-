package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ErrorLogEntry(
    val id: Long,
    val timestampMs: Long,
    val location: String,
    val message: String,
    val stackPreview: String = ""
)

object ErrorLogStore {

    private const val PREFS_NAME = "quizforge_error_log"
    private const val KEY_ENTRIES_JSON = "entries_json"
    const val MAX_ENTRIES = 20

    private val lock = Any()
    private val _entriesFlow = MutableStateFlow<List<ErrorLogEntry>>(emptyList())
    val entriesFlow: StateFlow<List<ErrorLogEntry>> = _entriesFlow.asStateFlow()

    @Volatile
    private var loadedPrefsPath: String? = null

    fun ensureLoaded(context: Context) {
        val appCtx = context.applicationContext
        val marker = appCtx.filesDir.absolutePath
        if (loadedPrefsPath == marker) return
        synchronized(lock) {
            if (loadedPrefsPath == marker) return
            _entriesFlow.value = readEntriesLocked(prefs(appCtx))
            loadedPrefsPath = marker
        }
    }

    fun record(context: Context?, location: String, throwable: Throwable) {
        val msg = throwable.message?.trim()?.takeIf { it.isNotBlank() }
            ?: throwable::class.java.simpleName
        val stack = throwable.stackTrace
            .take(5)
            .joinToString(" <- ") { "${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}" }
        recordMessage(context, location, msg, stack)
    }

    fun recordMessage(
        context: Context?,
        location: String,
        message: String,
        stackPreview: String = ""
    ) {
        val now = System.currentTimeMillis()
        val entry = ErrorLogEntry(
            id = now,
            timestampMs = now,
            location = location.trim().ifBlank { "Unknown" }.take(80),
            message = message.trim().ifBlank { "Unexpected error" }.take(400),
            stackPreview = stackPreview.trim().take(400)
        )
        if (context == null) {
            synchronized(lock) {
                val updated = (listOf(entry) + _entriesFlow.value).take(MAX_ENTRIES)
                _entriesFlow.value = updated
            }
            return
        }
        runCatching {
            val appCtx = context.applicationContext
            synchronized(lock) {
                val p = prefs(appCtx)
                val existing = if (loadedPrefsPath == appCtx.filesDir.absolutePath) {
                    _entriesFlow.value
                } else {
                    readEntriesLocked(p)
                }
                val dedupId = if (existing.firstOrNull()?.id == entry.id) entry.id + 1 else entry.id
                val updated = (listOf(entry.copy(id = dedupId)) + existing).take(MAX_ENTRIES)
                writeEntriesLocked(p, updated)
                _entriesFlow.value = updated
                loadedPrefsPath = appCtx.filesDir.absolutePath
            }
        }
    }

    fun getEntries(context: Context): List<ErrorLogEntry> {
        val appCtx = context.applicationContext
        return synchronized(lock) {
            val loaded = readEntriesLocked(prefs(appCtx))
            _entriesFlow.value = loaded
            loadedPrefsPath = appCtx.filesDir.absolutePath
            loaded
        }
    }

    fun clear(context: Context) {
        val appCtx = context.applicationContext
        runCatching {
            synchronized(lock) {
                prefs(appCtx).edit().remove(KEY_ENTRIES_JSON).apply()
                _entriesFlow.value = emptyList()
                loadedPrefsPath = appCtx.filesDir.absolutePath
            }
        }
    }

    fun formatForCopy(context: Context): String {
        val entries = getEntries(context)
        if (entries.isEmpty()) return "QuizForge Error Log: No errors recorded."
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("QuizForge Offline Error Log (${entries.size} entries)")
            appendLine("----------------------------------------")
            entries.forEachIndexed { idx, entry ->
                appendLine("${idx + 1}. [${formatter.format(Date(entry.timestampMs))}] ${entry.location}")
                appendLine("   ${entry.message}")
                if (entry.stackPreview.isNotBlank()) {
                    appendLine("   at ${entry.stackPreview}")
                }
            }
        }.trimEnd()
    }

    private fun prefs(appCtx: Context): SharedPreferences =
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun readEntriesLocked(prefs: SharedPreferences): List<ErrorLogEntry> {
        val raw = prefs.getString(KEY_ENTRIES_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        ErrorLogEntry(
                            id = obj.optLong("id", i.toLong()),
                            timestampMs = obj.optLong("timestampMs", 0L),
                            location = obj.optString("location", "Unknown"),
                            message = obj.optString("message", ""),
                            stackPreview = obj.optString("stackPreview", "")
                        )
                    )
                }
            }.take(MAX_ENTRIES)
        }.getOrDefault(emptyList())
    }

    private fun writeEntriesLocked(prefs: SharedPreferences, entries: List<ErrorLogEntry>) {
        val array = JSONArray().apply {
            entries.take(MAX_ENTRIES).forEach { entry ->
                put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("timestampMs", entry.timestampMs)
                        put("location", entry.location)
                        put("message", entry.message)
                        put("stackPreview", entry.stackPreview)
                    }
                )
            }
        }
        prefs.edit().putString(KEY_ENTRIES_JSON, array.toString()).apply()
    }
}
