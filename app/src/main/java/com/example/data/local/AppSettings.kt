package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.CardContrastLevel
import com.example.ui.theme.LogoFontPreset
import com.example.ui.theme.StudyTextScale
import com.example.ui.util.CorrectSoundPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LibrarySortMode(val id: String, val label: String) {
    MOST_DUE("most_due", "Most Due"),
    RECENTLY_STUDIED("recently_studied", "Recently Studied"),
    ALPHABETICAL("alphabetical", "A\u2013Z"),
    CARD_COUNT("card_count", "Cards");

    companion object {
        fun fromId(id: String?): LibrarySortMode =
            entries.firstOrNull { it.id == id } ?: MOST_DUE
    }
}

data class AppSettingsSnapshot(
    val isDarkMode: Boolean,
    val chimeVolume: Float,
    val gradientThemeId: String,
    val userName: String,
    val oledBlackMode: Boolean,
    val cardContrastId: String,
    val useCustomTheme: Boolean,
    val customPrimaryHex: String,
    val customSecondaryHex: String,
    val rolloverHour: Int,
    val dailyNewLimit: Int,
    val dailyReviewLimit: Int,
    val leechThreshold: Int,
    val studyTextScaleId: String = StudyTextScale.COMFORTABLE.id,
    val correctSoundId: String = CorrectSoundPreset.CLASSIC.id,
    val logoFontId: String = LogoFontPreset.CLASSIC.id,
    val stationPassThreshold: Int = 70,
    val stationBorderlineThreshold: Int = 50,
    val stationDifficultyOverride: Boolean = false
)

class AppSettings(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("quizforge_settings", Context.MODE_PRIVATE)

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean(KEY_DARK_MODE, false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _chimeVolume = MutableStateFlow(prefs.getFloat(KEY_CHIME_VOLUME, 1.0f))
    val chimeVolume: StateFlow<Float> = _chimeVolume.asStateFlow()

    private val _gradientTheme = MutableStateFlow(
        AppGradientTheme.fromId(prefs.getString(KEY_GRADIENT_THEME, AppGradientTheme.ORIGINAL.id))
    )
    val gradientTheme: StateFlow<AppGradientTheme> = _gradientTheme.asStateFlow()

    private val _userName = MutableStateFlow(readSanitizedUserName())
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _remindersEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_REMINDERS_ENABLED, true)
    )
    val remindersEnabled: StateFlow<Boolean> = _remindersEnabled.asStateFlow()

    private val _slotMorningEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_SLOT_MORNING_ENABLED, true)
    )
    val slotMorningEnabled: StateFlow<Boolean> = _slotMorningEnabled.asStateFlow()

    private val _slotAfternoonEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_SLOT_AFTERNOON_ENABLED, true)
    )
    val slotAfternoonEnabled: StateFlow<Boolean> = _slotAfternoonEnabled.asStateFlow()

    private val _slotEveningEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_SLOT_EVENING_ENABLED, true)
    )
    val slotEveningEnabled: StateFlow<Boolean> = _slotEveningEnabled.asStateFlow()

    private val _defaultRoundSize = MutableStateFlow(
        readValidRoundSize(prefs.getInt(KEY_DEFAULT_ROUND_SIZE, DEFAULT_ROUND_SIZE_VALUE))
    )
    val defaultRoundSize: StateFlow<Int> = _defaultRoundSize.asStateFlow()

    private val _defaultDueOnly = MutableStateFlow(
        prefs.getBoolean(KEY_DEFAULT_DUE_ONLY, false)
    )
    val defaultDueOnly: StateFlow<Boolean> = _defaultDueOnly.asStateFlow()

    private val _defaultDirectMode = MutableStateFlow(
        prefs.getBoolean(KEY_DEFAULT_DIRECT_MODE, false)
    )
    val defaultDirectMode: StateFlow<Boolean> = _defaultDirectMode.asStateFlow()

    private val _librarySortMode = MutableStateFlow(
        LibrarySortMode.fromId(prefs.getString(KEY_LIBRARY_SORT_MODE, LibrarySortMode.MOST_DUE.id))
    )
    val librarySortMode: StateFlow<LibrarySortMode> = _librarySortMode.asStateFlow()

    // Appearance Customization
    private val _oledBlackMode = MutableStateFlow(
        prefs.getBoolean(KEY_OLED_BLACK_MODE, false)
    )
    val oledBlackMode: StateFlow<Boolean> = _oledBlackMode.asStateFlow()

    private val _cardContrastLevel = MutableStateFlow(
        CardContrastLevel.fromId(prefs.getString(KEY_CARD_CONTRAST_LEVEL, CardContrastLevel.BALANCED.id))
    )
    val cardContrastLevel: StateFlow<CardContrastLevel> = _cardContrastLevel.asStateFlow()

    private val _useCustomTheme = MutableStateFlow(
        prefs.getBoolean(KEY_USE_CUSTOM_THEME, false)
    )
    val useCustomTheme: StateFlow<Boolean> = _useCustomTheme.asStateFlow()

    private val _customPrimaryHex = MutableStateFlow(
        readSanitizedHex(prefs.getString(KEY_CUSTOM_PRIMARY_HEX, DEFAULT_CUSTOM_PRIMARY_HEX), DEFAULT_CUSTOM_PRIMARY_HEX)
    )
    val customPrimaryHex: StateFlow<String> = _customPrimaryHex.asStateFlow()

    private val _customSecondaryHex = MutableStateFlow(
        readSanitizedHex(prefs.getString(KEY_CUSTOM_SECONDARY_HEX, DEFAULT_CUSTOM_SECONDARY_HEX), DEFAULT_CUSTOM_SECONDARY_HEX)
    )
    val customSecondaryHex: StateFlow<String> = _customSecondaryHex.asStateFlow()

    // Anki Scheduling Preferences
    private val _rolloverHour = MutableStateFlow(
        prefs.getInt(KEY_ROLLOVER_HOUR, DEFAULT_ROLLOVER_HOUR).coerceIn(0, 23)
    )
    val rolloverHour: StateFlow<Int> = _rolloverHour.asStateFlow()

    private val _dailyNewLimit = MutableStateFlow(
        prefs.getInt(KEY_DAILY_NEW_LIMIT, DEFAULT_DAILY_NEW_LIMIT).coerceIn(0, 500)
    )
    val dailyNewLimit: StateFlow<Int> = _dailyNewLimit.asStateFlow()

    private val _dailyReviewLimit = MutableStateFlow(
        prefs.getInt(KEY_DAILY_REVIEW_LIMIT, DEFAULT_DAILY_REVIEW_LIMIT).coerceIn(1, 2000)
    )
    val dailyReviewLimit: StateFlow<Int> = _dailyReviewLimit.asStateFlow()

    private val _leechThreshold = MutableStateFlow(
        prefs.getInt(KEY_LEECH_THRESHOLD, DEFAULT_LEECH_THRESHOLD).coerceIn(2, 30)
    )
    val leechThreshold: StateFlow<Int> = _leechThreshold.asStateFlow()

    private val _studyTextScale = MutableStateFlow(
        StudyTextScale.fromId(prefs.getString(KEY_STUDY_TEXT_SCALE, StudyTextScale.COMFORTABLE.id))
    )
    val studyTextScale: StateFlow<StudyTextScale> = _studyTextScale.asStateFlow()

    private val _correctSoundPreset = MutableStateFlow(
        CorrectSoundPreset.fromId(prefs.getString(KEY_CORRECT_SOUND_PRESET, CorrectSoundPreset.CLASSIC.id))
    )
    val correctSoundPreset: StateFlow<CorrectSoundPreset> = _correctSoundPreset.asStateFlow()

    private val _logoFontPreset = MutableStateFlow(
        LogoFontPreset.fromId(prefs.getString(KEY_LOGO_FONT_PRESET, LogoFontPreset.CLASSIC.id))
    )
    val logoFontPreset: StateFlow<LogoFontPreset> = _logoFontPreset.asStateFlow()

    private val _stationPassThreshold = MutableStateFlow(
        prefs.getInt(KEY_STATION_PASS_THRESHOLD, DEFAULT_STATION_PASS_THRESHOLD).coerceIn(55, 95)
    )
    val stationPassThreshold: StateFlow<Int> = _stationPassThreshold.asStateFlow()

    private val _stationBorderlineThreshold = MutableStateFlow(
        prefs.getInt(KEY_STATION_BORDERLINE_THRESHOLD, DEFAULT_STATION_BORDERLINE_THRESHOLD)
            .coerceIn(30, _stationPassThreshold.value - 5)
    )
    val stationBorderlineThreshold: StateFlow<Int> = _stationBorderlineThreshold.asStateFlow()

    private val _stationDifficultyOverride = MutableStateFlow(
        prefs.getBoolean(KEY_STATION_DIFFICULTY_OVERRIDE, false)
    )
    val stationDifficultyOverride: StateFlow<Boolean> = _stationDifficultyOverride.asStateFlow()

    private val _lastBackupTimestamp = MutableStateFlow(
        prefs.getLong(KEY_LAST_BACKUP_TIMESTAMP, 0L)
    )
    val lastBackupTimestamp: StateFlow<Long> = _lastBackupTimestamp.asStateFlow()

    private val _postImportBackupPending = MutableStateFlow(
        prefs.getBoolean(KEY_POST_IMPORT_BACKUP_PENDING, false)
    )
    val postImportBackupPending: StateFlow<Boolean> = _postImportBackupPending.asStateFlow()

    private val _backupReminderDismissedAt = MutableStateFlow(
        prefs.getLong(KEY_BACKUP_REMINDER_DISMISSED_AT, 0L)
    )
    val backupReminderDismissedAt: StateFlow<Long> = _backupReminderDismissedAt.asStateFlow()

    private val _showPriorityOrderNotice = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_PRIORITY_ORDER_NOTICE, true)
    )
    val showPriorityOrderNotice: StateFlow<Boolean> = _showPriorityOrderNotice.asStateFlow()

    init {
        syncSplashThemeCache()
    }

    private fun syncSplashThemeCache() {
        SplashThemeCache.write(
            context = appContext,
            gradientTheme = _gradientTheme.value,
            isDarkMode = _isDarkMode.value,
            oledBlackMode = _oledBlackMode.value,
            cardContrastLevel = _cardContrastLevel.value,
            useCustomTheme = _useCustomTheme.value,
            customPrimaryHex = _customPrimaryHex.value,
            customSecondaryHex = _customSecondaryHex.value
        )
    }

    private fun readSanitizedUserName(): String {
        val raw = prefs.getString(KEY_USER_NAME, DEFAULT_USER_NAME)
        return raw?.trim()?.take(MAX_USER_NAME_LENGTH)?.ifBlank { DEFAULT_USER_NAME }
            ?: DEFAULT_USER_NAME
    }

    private fun readSanitizedHex(raw: String?, fallback: String): String {
        val cleaned = raw?.trim()?.uppercase() ?: return fallback
        val normalized = if (cleaned.startsWith("#")) cleaned else "#$cleaned"
        return if (normalized.matches(Regex("^#[0-9A-F]{6}$"))) normalized else fallback
    }

    private fun readValidRoundSize(raw: Int): Int {
        return when (raw) {
            0, 5, 10, 20 -> raw
            else -> DEFAULT_ROUND_SIZE_VALUE
        }
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        _isDarkMode.value = enabled
        syncSplashThemeCache()
    }

    fun setChimeVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_CHIME_VOLUME, clamped).apply()
        _chimeVolume.value = clamped
    }

    fun setGradientTheme(theme: AppGradientTheme) {
        prefs.edit()
            .putString(KEY_GRADIENT_THEME, theme.id)
            .putBoolean(KEY_USE_CUSTOM_THEME, false)
            .apply()
        _gradientTheme.value = theme
        _useCustomTheme.value = false
        syncSplashThemeCache()
    }

    fun setUserName(name: String) {
        val sanitized = name.trim().take(MAX_USER_NAME_LENGTH)
        if (sanitized.isBlank()) return
        prefs.edit().putString(KEY_USER_NAME, sanitized).apply()
        _userName.value = sanitized
    }

    fun resetUserName() {
        prefs.edit().putString(KEY_USER_NAME, DEFAULT_USER_NAME).apply()
        _userName.value = DEFAULT_USER_NAME
    }

    fun setRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMINDERS_ENABLED, enabled).apply()
        _remindersEnabled.value = enabled
    }

    fun setSlotMorningEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SLOT_MORNING_ENABLED, enabled).apply()
        _slotMorningEnabled.value = enabled
    }

    fun setSlotAfternoonEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SLOT_AFTERNOON_ENABLED, enabled).apply()
        _slotAfternoonEnabled.value = enabled
    }

    fun setSlotEveningEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SLOT_EVENING_ENABLED, enabled).apply()
        _slotEveningEnabled.value = enabled
    }

    fun isSlotEnabled(slotId: Int): Boolean {
        if (!_remindersEnabled.value) return false
        return when (slotId) {
            SLOT_MORNING_ID -> _slotMorningEnabled.value
            SLOT_AFTERNOON_ID -> _slotAfternoonEnabled.value
            SLOT_EVENING_ID -> _slotEveningEnabled.value
            else -> false
        }
    }

    fun setDefaultRoundSize(size: Int) {
        val normalized = readValidRoundSize(size)
        prefs.edit().putInt(KEY_DEFAULT_ROUND_SIZE, normalized).apply()
        _defaultRoundSize.value = normalized
    }

    fun setDefaultDueOnly(dueOnly: Boolean) {
        prefs.edit().putBoolean(KEY_DEFAULT_DUE_ONLY, dueOnly).apply()
        _defaultDueOnly.value = dueOnly
    }

    fun setDefaultDirectMode(directMode: Boolean) {
        prefs.edit().putBoolean(KEY_DEFAULT_DIRECT_MODE, directMode).apply()
        _defaultDirectMode.value = directMode
    }

    fun setLibrarySortMode(mode: LibrarySortMode) {
        prefs.edit().putString(KEY_LIBRARY_SORT_MODE, mode.id).apply()
        _librarySortMode.value = mode
    }

    fun setOledBlackMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OLED_BLACK_MODE, enabled).apply()
        _oledBlackMode.value = enabled
        syncSplashThemeCache()
    }

    fun setCardContrastLevel(level: CardContrastLevel) {
        prefs.edit().putString(KEY_CARD_CONTRAST_LEVEL, level.id).apply()
        _cardContrastLevel.value = level
        syncSplashThemeCache()
    }

    fun setCustomTheme(enabled: Boolean, primaryHex: String? = null, secondaryHex: String? = null) {
        val pHex = readSanitizedHex(primaryHex ?: _customPrimaryHex.value, DEFAULT_CUSTOM_PRIMARY_HEX)
        val sHex = readSanitizedHex(secondaryHex ?: _customSecondaryHex.value, DEFAULT_CUSTOM_SECONDARY_HEX)
        prefs.edit()
            .putBoolean(KEY_USE_CUSTOM_THEME, enabled)
            .putString(KEY_CUSTOM_PRIMARY_HEX, pHex)
            .putString(KEY_CUSTOM_SECONDARY_HEX, sHex)
            .apply()
        _useCustomTheme.value = enabled
        _customPrimaryHex.value = pHex
        _customSecondaryHex.value = sHex
        syncSplashThemeCache()
    }

    fun setRolloverHour(hour: Int) {
        val clamped = hour.coerceIn(0, 23)
        prefs.edit().putInt(KEY_ROLLOVER_HOUR, clamped).apply()
        _rolloverHour.value = clamped
    }

    fun setDailyNewLimit(limit: Int) {
        val clamped = limit.coerceIn(0, 500)
        prefs.edit().putInt(KEY_DAILY_NEW_LIMIT, clamped).apply()
        _dailyNewLimit.value = clamped
    }

    fun setDailyReviewLimit(limit: Int) {
        val clamped = limit.coerceIn(1, 2000)
        prefs.edit().putInt(KEY_DAILY_REVIEW_LIMIT, clamped).apply()
        _dailyReviewLimit.value = clamped
    }

    fun setLeechThreshold(threshold: Int) {
        val clamped = threshold.coerceIn(2, 30)
        prefs.edit().putInt(KEY_LEECH_THRESHOLD, clamped).apply()
        _leechThreshold.value = clamped
    }

    fun setStudyTextScale(scale: StudyTextScale) {
        prefs.edit().putString(KEY_STUDY_TEXT_SCALE, scale.id).apply()
        _studyTextScale.value = scale
    }

    fun setCorrectSoundPreset(preset: CorrectSoundPreset) {
        prefs.edit().putString(KEY_CORRECT_SOUND_PRESET, preset.id).apply()
        _correctSoundPreset.value = preset
    }

    fun setLogoFontPreset(preset: LogoFontPreset) {
        prefs.edit().putString(KEY_LOGO_FONT_PRESET, preset.id).apply()
        _logoFontPreset.value = preset
    }

    fun setStationThresholds(passPercent: Int, borderlinePercent: Int) {
        val clampedPass = passPercent.coerceIn(55, 95)
        val clampedBorderline = borderlinePercent.coerceIn(30, clampedPass - 5)
        prefs.edit()
            .putInt(KEY_STATION_PASS_THRESHOLD, clampedPass)
            .putInt(KEY_STATION_BORDERLINE_THRESHOLD, clampedBorderline)
            .apply()
        _stationPassThreshold.value = clampedPass
        _stationBorderlineThreshold.value = clampedBorderline
    }

    fun setStationDifficultyOverride(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STATION_DIFFICULTY_OVERRIDE, enabled).apply()
        _stationDifficultyOverride.value = enabled
    }

    fun markBackupCompleted(timestampMillis: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putLong(KEY_LAST_BACKUP_TIMESTAMP, timestampMillis)
            .putBoolean(KEY_POST_IMPORT_BACKUP_PENDING, false)
            .apply()
        _lastBackupTimestamp.value = timestampMillis
        _postImportBackupPending.value = false
    }

    fun markPostImportBackupPending() {
        prefs.edit().putBoolean(KEY_POST_IMPORT_BACKUP_PENDING, true).apply()
        _postImportBackupPending.value = true
    }

    fun dismissBackupReminder(nowMillis: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putBoolean(KEY_POST_IMPORT_BACKUP_PENDING, false)
            .putLong(KEY_BACKUP_REMINDER_DISMISSED_AT, nowMillis)
            .apply()
        _postImportBackupPending.value = false
        _backupReminderDismissedAt.value = nowMillis
    }

    fun dismissPriorityOrderNotice() {
        prefs.edit().putBoolean(KEY_SHOW_PRIORITY_ORDER_NOTICE, false).apply()
        _showPriorityOrderNotice.value = false
    }

    fun exportSnapshot(): AppSettingsSnapshot {
        return AppSettingsSnapshot(
            isDarkMode = _isDarkMode.value,
            chimeVolume = _chimeVolume.value,
            gradientThemeId = _gradientTheme.value.id,
            userName = _userName.value,
            oledBlackMode = _oledBlackMode.value,
            cardContrastId = _cardContrastLevel.value.id,
            useCustomTheme = _useCustomTheme.value,
            customPrimaryHex = _customPrimaryHex.value,
            customSecondaryHex = _customSecondaryHex.value,
            rolloverHour = _rolloverHour.value,
            dailyNewLimit = _dailyNewLimit.value,
            dailyReviewLimit = _dailyReviewLimit.value,
            leechThreshold = _leechThreshold.value,
            studyTextScaleId = _studyTextScale.value.id,
            correctSoundId = _correctSoundPreset.value.id,
            logoFontId = _logoFontPreset.value.id,
            stationPassThreshold = _stationPassThreshold.value,
            stationBorderlineThreshold = _stationBorderlineThreshold.value,
            stationDifficultyOverride = _stationDifficultyOverride.value
        )
    }

    fun applySnapshot(snapshot: AppSettingsSnapshot) {
        setDarkMode(snapshot.isDarkMode)
        setChimeVolume(snapshot.chimeVolume)
        val theme = AppGradientTheme.fromId(snapshot.gradientThemeId)
        setGradientTheme(theme)
        if (snapshot.userName.isNotBlank()) {
            setUserName(snapshot.userName)
        }
        setOledBlackMode(snapshot.oledBlackMode)
        setCardContrastLevel(CardContrastLevel.fromId(snapshot.cardContrastId))
        setCustomTheme(
            enabled = snapshot.useCustomTheme,
            primaryHex = snapshot.customPrimaryHex,
            secondaryHex = snapshot.customSecondaryHex
        )
        setRolloverHour(snapshot.rolloverHour)
        setDailyNewLimit(snapshot.dailyNewLimit)
        setDailyReviewLimit(snapshot.dailyReviewLimit)
        setLeechThreshold(snapshot.leechThreshold)
        setStudyTextScale(StudyTextScale.fromId(snapshot.studyTextScaleId))
        setCorrectSoundPreset(CorrectSoundPreset.fromId(snapshot.correctSoundId))
        setLogoFontPreset(LogoFontPreset.fromId(snapshot.logoFontId))
        setStationThresholds(snapshot.stationPassThreshold, snapshot.stationBorderlineThreshold)
        setStationDifficultyOverride(snapshot.stationDifficultyOverride)
    }

    companion object {
        private const val KEY_DARK_MODE = "key_dark_mode"
        private const val KEY_CHIME_VOLUME = "key_chime_volume"
        private const val KEY_GRADIENT_THEME = "key_gradient_theme"
        private const val KEY_USER_NAME = "key_user_name"
        private const val KEY_REMINDERS_ENABLED = "key_reminders_enabled"
        private const val KEY_SLOT_MORNING_ENABLED = "key_slot_morning_enabled"
        private const val KEY_SLOT_AFTERNOON_ENABLED = "key_slot_afternoon_enabled"
        private const val KEY_SLOT_EVENING_ENABLED = "key_slot_evening_enabled"
        private const val KEY_DEFAULT_ROUND_SIZE = "key_default_round_size"
        private const val KEY_DEFAULT_DUE_ONLY = "key_default_due_only"
        private const val KEY_DEFAULT_DIRECT_MODE = "key_default_direct_mode"
        private const val KEY_LIBRARY_SORT_MODE = "key_library_sort_mode"
        private const val KEY_OLED_BLACK_MODE = "key_oled_black_mode"
        private const val KEY_CARD_CONTRAST_LEVEL = "key_card_contrast_level"
        private const val KEY_USE_CUSTOM_THEME = "key_use_custom_theme"
        private const val KEY_CUSTOM_PRIMARY_HEX = "key_custom_primary_hex"
        private const val KEY_CUSTOM_SECONDARY_HEX = "key_custom_secondary_hex"
        private const val KEY_ROLLOVER_HOUR = "key_rollover_hour"
        private const val KEY_DAILY_NEW_LIMIT = "key_daily_new_limit"
        private const val KEY_DAILY_REVIEW_LIMIT = "key_daily_review_limit"
        private const val KEY_LEECH_THRESHOLD = "key_leech_threshold"
        private const val KEY_STUDY_TEXT_SCALE = "key_study_text_scale"
        private const val KEY_CORRECT_SOUND_PRESET = "key_correct_sound_preset"
        private const val KEY_LOGO_FONT_PRESET = "key_logo_font_preset"
        private const val KEY_STATION_PASS_THRESHOLD = "key_station_pass_threshold"
        private const val KEY_STATION_BORDERLINE_THRESHOLD = "key_station_borderline_threshold"
        private const val KEY_STATION_DIFFICULTY_OVERRIDE = "key_station_difficulty_override"
        private const val KEY_LAST_BACKUP_TIMESTAMP = "key_last_backup_timestamp"
        private const val KEY_POST_IMPORT_BACKUP_PENDING = "key_post_import_backup_pending"
        private const val KEY_BACKUP_REMINDER_DISMISSED_AT = "key_backup_reminder_dismissed_at"
        private const val KEY_SHOW_PRIORITY_ORDER_NOTICE = "key_show_priority_order_notice"

        const val DEFAULT_USER_NAME = "Medical Student"
        const val MAX_USER_NAME_LENGTH = 40
        const val DEFAULT_ROUND_SIZE_VALUE = 10
        const val DEFAULT_CUSTOM_PRIMARY_HEX = "#E91E63"
        const val DEFAULT_CUSTOM_SECONDARY_HEX = "#8B3DFF"
        const val DEFAULT_ROLLOVER_HOUR = 4
        const val DEFAULT_DAILY_NEW_LIMIT = 20
        const val DEFAULT_DAILY_REVIEW_LIMIT = 150
        const val DEFAULT_LEECH_THRESHOLD = 8
        const val DEFAULT_STATION_PASS_THRESHOLD = 70
        const val DEFAULT_STATION_BORDERLINE_THRESHOLD = 50
        const val SLOT_MORNING_ID = 1001
        const val SLOT_AFTERNOON_ID = 1002
        const val SLOT_EVENING_ID = 1003

        @Volatile
        private var INSTANCE: AppSettings? = null

        @Volatile
        private var INSTANCE_FILES_DIR: String? = null

        fun getInstance(context: Context): AppSettings {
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
                val instance = AppSettings(appCtx)
                INSTANCE = instance
                INSTANCE_FILES_DIR = filesDirPath
                instance
            }
        }
    }
}
