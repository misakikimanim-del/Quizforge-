package com.example.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.QuizForgeDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * DailyReminderReceiver triggers up to 3 times daily (based on enabled AppSettings slots) to remind the user to practice:
 * - If the user has an active streak, encourages them to keep it going.
 * - If no active streak, provides encouraging phrases to start practicing.
 * - If the user has already completed a session today, cancels remaining notifications for the day.
 */
class DailyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action

        // If device rebooted, resynchronize reminders with AppSettings
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            DailyNotificationScheduler.syncRemindersWithSettings(context)
            return
        }

        val slotId = intent.getIntExtra(DailyNotificationScheduler.EXTRA_SLOT_ID, AppSettings.SLOT_MORNING_ID)
        val settings = AppSettings.getInstance(context)
        if (!settings.isSlotEnabled(slotId)) {
            DailyNotificationScheduler.syncRemindersWithSettings(context)
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!settings.isSlotEnabled(slotId)) {
                    DailyNotificationScheduler.syncRemindersWithSettings(context)
                    return@launch
                }

                val db = QuizForgeDatabase.getInstance(context)
                val todayEpochDay = System.currentTimeMillis() / (24L * 60 * 60 * 1000)
                val todayStat = db.dailyStatDao().getStatForDay(todayEpochDay)
                val userProfile = db.userProfileDao().getProfile()

                val questionsCompleted = todayStat?.questionsCompleted ?: 0
                val lastActive = userProfile?.lastActiveEpochDay ?: -1L
                val hasCompletedSessionToday = questionsCompleted > 0 || lastActive == todayEpochDay

                if (hasCompletedSessionToday) {
                    // User already did a study session today! Cancel remaining notifications for today
                    DailyNotificationScheduler.cancelRemainingNotificationsForToday(context)
                    return@launch
                }

                val dailyStreak = userProfile?.dailyStreak ?: 0

                val title: String
                val message: String

                if (dailyStreak > 0) {
                    // Active streak messages
                    title = "🔥 Keep your streak going!"
                    message = when (slotId) {
                        1001 -> "You're on a $dailyStreak-day streak! Keep your streak going with a quick quiz this morning."
                        1002 -> "Keep your streak going! Your $dailyStreak-day momentum is waiting for a quick test."
                        else -> "Don't break your $dailyStreak-day streak! Forge your knowledge before midnight."
                    }
                } else {
                    // No active streak - encouraging phrases
                    title = "⚡ Ready to forge knowledge?"
                    message = when (slotId) {
                        1001 -> "Every master was once a beginner. Start fresh and build your quiz streak today!"
                        1002 -> "Ready to level up? A quick 2-minute study session is all it takes."
                        else -> "End your day strong! Review a few flashcards and ignite a brand-new streak."
                    }
                }

                // Build notification
                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val contentPendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, DailyNotificationScheduler.CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(contentPendingIntent)
                    .setAutoCancel(true)
                    .build()

                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.notify(DailyNotificationScheduler.NOTIFICATION_ID, notification)

                // Reschedule for tomorrow
                DailyNotificationScheduler.scheduleNextDayForSlot(context, slotId)

            } catch (e: Exception) {
                // Ensure next day is scheduled even if an exception occurred
                DailyNotificationScheduler.scheduleNextDayForSlot(context, slotId)
            }
        }
    }
}
