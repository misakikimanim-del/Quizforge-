package com.example.data.local

import android.content.Context
import android.content.SharedPreferences

class DailyQueueLockStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLockedCardIdsForDay(studyDay: Long): List<Long>? {
        val savedDay = prefs.getLong(KEY_LOCKED_STUDY_DAY, -1L)
        if (savedDay != studyDay) return null
        val raw = prefs.getString(KEY_LOCKED_CARD_IDS, null) ?: return null
        if (raw.isBlank()) return emptyList()
        return raw.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
    }

    fun saveLockForDay(studyDay: Long, cardIds: List<Long>) {
        prefs.edit()
            .putLong(KEY_LOCKED_STUDY_DAY, studyDay)
            .putString(KEY_LOCKED_CARD_IDS, cardIds.joinToString(","))
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "quizforge_daily_queue_lock"
        private const val KEY_LOCKED_STUDY_DAY = "key_locked_study_day"
        private const val KEY_LOCKED_CARD_IDS = "key_locked_card_ids"
    }
}
