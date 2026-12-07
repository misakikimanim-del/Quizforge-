package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppSettings
import com.example.notification.DailyNotificationScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReminderSchedulerPrefsTest {

    private lateinit var app: Application
    private lateinit var settings: AppSettings

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("quizforge_settings", Context.MODE_PRIVATE).edit().clear().commit()
        settings = AppSettings.getInstance(app)
        settings.setRemindersEnabled(true)
        settings.setSlotMorningEnabled(true)
        settings.setSlotAfternoonEnabled(true)
        settings.setSlotEveningEnabled(true)
    }

    @Test
    fun `getEnabledSlots respects master switch and per-slot toggles`() {
        assertEquals(
            listOf(
                AppSettings.SLOT_MORNING_ID,
                AppSettings.SLOT_AFTERNOON_ID,
                AppSettings.SLOT_EVENING_ID
            ),
            DailyNotificationScheduler.getEnabledSlots(settings).map { it.id }
        )

        settings.setSlotAfternoonEnabled(false)
        assertEquals(
            listOf(AppSettings.SLOT_MORNING_ID, AppSettings.SLOT_EVENING_ID),
            DailyNotificationScheduler.getEnabledSlots(settings).map { it.id }
        )
        assertFalse(settings.isSlotEnabled(AppSettings.SLOT_AFTERNOON_ID))
        assertTrue(settings.isSlotEnabled(AppSettings.SLOT_MORNING_ID))

        settings.setRemindersEnabled(false)
        assertTrue(DailyNotificationScheduler.getEnabledSlots(settings).isEmpty())
        assertFalse(settings.isSlotEnabled(AppSettings.SLOT_MORNING_ID))
        assertFalse(settings.isSlotEnabled(AppSettings.SLOT_EVENING_ID))

        // Should run cleanly without throwing
        DailyNotificationScheduler.syncRemindersWithSettings(app)
    }
}
