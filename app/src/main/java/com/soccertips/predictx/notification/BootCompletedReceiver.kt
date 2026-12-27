package com.soccertips.predictx.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import timber.log.Timber

/**
 * BroadcastReceiver that reschedules both daily reminder alarms and saved match reminders
 * after device reboot (since AlarmManager clears all alarms on reboot).
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON" ||
            intent.action == "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            Timber.d("Device boot completed - rescheduling daily and saved match reminders")

            try {
                NotificationHelper.createNotificationChannels(context)
                val scheduler = DailyReminderAlarmScheduler(context)
                scheduler.scheduleDailyReminders()
                Timber.d("Daily reminders rescheduled after boot")
            } catch (e: Exception) {
                Timber.e(e, "Failed to reschedule daily reminders after boot")
            }

            try {
                val rescheduleWork = OneTimeWorkRequestBuilder<RescheduleWorker>()
                    .addTag("reschedule_match_notifications_boot")
                    .build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    "reschedule_match_notifications_boot",
                    ExistingWorkPolicy.REPLACE,
                    rescheduleWork
                )
                Timber.d("Enqueued RescheduleWorker to restore saved match reminders after boot")
            } catch (e: Exception) {
                Timber.e(e, "Failed to enqueue RescheduleWorker after boot")
            }
        }
    }
}
