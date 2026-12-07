package com.example.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.AppSettings
import java.util.Calendar

object DailyNotificationScheduler {

    const val CHANNEL_ID = "quizforge_daily_reminders"
    const val ACTION_DAILY_REMINDER = "com.example.ACTION_DAILY_REMINDER"
    const val EXTRA_SLOT_ID = "extra_slot_id"
    const val NOTIFICATION_ID = 2001

    // 3 daily notification slots: Morning (10:00 AM), Midday (2:30 PM), Evening (7:30 PM)
    val SLOTS = listOf(
        SlotConfig(id = AppSettings.SLOT_MORNING_ID, hour = 10, minute = 0, label = "Morning"),
        SlotConfig(id = AppSettings.SLOT_AFTERNOON_ID, hour = 14, minute = 30, label = "Afternoon"),
        SlotConfig(id = AppSettings.SLOT_EVENING_ID, hour = 19, minute = 30, label = "Evening")
    )

    data class SlotConfig(
        val id: Int,
        val hour: Int,
        val minute: Int,
        val label: String
    )

    fun getEnabledSlots(settings: AppSettings): List<SlotConfig> {
        if (!settings.remindersEnabled.value) return emptyList()
        return SLOTS.filter { settings.isSlotEnabled(it.id) }
    }

    private fun buildSlotPendingIntent(context: Context, slotId: Int): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
            putExtra(EXTRA_SLOT_ID, slotId)
        }
        return PendingIntent.getBroadcast(
            context,
            slotId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleAlarm(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // Fallback for restricted OEM environments
        }
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "QuizForge Daily Reminders"
            val descriptionText = "Encouraging daily notifications to keep your study streak active."
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Synchronizes all daily reminder alarms with the user's current AppSettings toggles.
     */
    fun syncRemindersWithSettings(context: Context) {
        val settings = AppSettings.getInstance(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        if (!settings.remindersEnabled.value) {
            try {
                val notificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                notificationManager?.cancel(NOTIFICATION_ID)
            } catch (_: Exception) {
            }
            for (slot in SLOTS) {
                alarmManager.cancel(buildSlotPendingIntent(context, slot.id))
            }
            return
        }

        createNotificationChannel(context)
        val now = Calendar.getInstance()
        for (slot in SLOTS) {
            val pendingIntent = buildSlotPendingIntent(context, slot.id)
            if (!settings.isSlotEnabled(slot.id)) {
                alarmManager.cancel(pendingIntent)
                continue
            }

            val targetCalendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, slot.hour)
                set(Calendar.MINUTE, slot.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (before(now)) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            scheduleAlarm(alarmManager, targetCalendar.timeInMillis, pendingIntent)
        }
    }

    /**
     * Schedules the enabled daily reminders for the user.
     */
    fun scheduleDailyReminders(context: Context) {
        syncRemindersWithSettings(context)
    }

    /**
     * Reschedules a specific slot for the next day (+24 hours) after it fires,
     * if that slot and master reminders are currently enabled.
     */
    fun scheduleNextDayForSlot(context: Context, slotId: Int) {
        val slot = SLOTS.find { it.id == slotId } ?: return
        val settings = AppSettings.getInstance(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildSlotPendingIntent(context, slot.id)

        if (!settings.isSlotEnabled(slot.id)) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val targetCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, slot.hour)
            set(Calendar.MINUTE, slot.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }

        scheduleAlarm(alarmManager, targetCalendar.timeInMillis, pendingIntent)
    }

    /**
     * Cancels any remaining notifications for today because the user has already done a session.
     * Enabled slots that would trigger later today are rescheduled for tomorrow.
     * Also dismisses any active reminder currently in the notification drawer.
     */
    fun cancelRemainingNotificationsForToday(context: Context) {
        val settings = AppSettings.getInstance(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = Calendar.getInstance()

        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
        }

        for (slot in SLOTS) {
            val slotToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, slot.hour)
                set(Calendar.MINUTE, slot.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (slotToday.after(now)) {
                val pendingIntent = buildSlotPendingIntent(context, slot.id)
                alarmManager.cancel(pendingIntent)

                if (settings.isSlotEnabled(slot.id)) {
                    slotToday.add(Calendar.DAY_OF_YEAR, 1)
                    scheduleAlarm(alarmManager, slotToday.timeInMillis, pendingIntent)
                }
            }
        }
    }
}
