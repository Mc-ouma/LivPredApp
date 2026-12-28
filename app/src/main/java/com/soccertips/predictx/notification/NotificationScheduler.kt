package com.soccertips.predictx.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.soccertips.predictx.data.local.entities.FavoriteItem
import com.soccertips.predictx.util.DelayedNotificationWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import timber.log.Timber

class NotificationScheduler @Inject constructor(@ApplicationContext private val context: Context) {

    companion object {
        const val ACTION_MATCH_REMINDER = "com.soccertips.predictx.ACTION_MATCH_REMINDER"
        private const val REMINDER_LEAD_MINUTES = 15L
        private const val UPDATE_INTERVAL_MINUTES = 15L
        private val TERMINAL_STATUSES = setOf(
            "FT", "AET", "PEN", "FINISHED", "MATCH FINISHED", "COMPLETE",
            "PST", "POSTPONED", "CANC", "CANCELLED", "ABD", "AWD", "WO"
        )

        internal fun isTerminalStatus(status: String?): Boolean {
            return status?.trim()?.uppercase() in TERMINAL_STATUSES
        }

        internal fun calculateKickoffTimeMillis(
            mDate: String?,
            mTime: String?,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Long {
            if (mDate.isNullOrBlank() || mTime.isNullOrBlank()) return 0L
            return try {
                val dateTime = LocalDateTime.parse(
                    "${mDate.trim()} ${mTime.trim()}",
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                )
                dateTime.atZone(zoneId).toInstant().toEpochMilli()
            } catch (e: Exception) {
                Timber.e(e, "Error parsing match date/time: $mDate $mTime")
                0L
            }
        }

        internal fun calculateReminderTimeMillis(
            mDate: String?,
            mTime: String?,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Long {
            val kickoff = calculateKickoffTimeMillis(mDate, mTime, zoneId)
            return if (kickoff > 0L) kickoff - TimeUnit.MINUTES.toMillis(REMINDER_LEAD_MINUTES) else 0L
        }

        internal fun calculateUpdateInitialDelayMillis(
            mDate: String?,
            mTime: String?,
            nowMillis: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Long {
            val kickoff = calculateKickoffTimeMillis(mDate, mTime, zoneId)
            if (kickoff <= 0L) return 0L
            return (kickoff - nowMillis).coerceAtLeast(0L)
        }
    }

    /**
     * Convenience entry point that schedules both the 15-minute pre-match reminder
     * and the kickoff-aligned periodic live score updates for a saved fixture.
     */
    fun scheduleAllForFavorite(item: FavoriteItem) {
        if (isTerminalStatus(item.mStatus)) {
            Timber.d("Skipping notifications for completed fixture ${item.fixtureId} (${item.mStatus})")
            return
        }
        scheduleMatchNotification(item)
        scheduleMatchUpdates(item)
    }

    fun scheduleMatchNotification(item: FavoriteItem) {
        try {
            if (isTerminalStatus(item.mStatus)) return
            val notificationTime = calculateReminderTimeMillis(item.mDate, item.mTime)

            if (notificationTime > System.currentTimeMillis()) {
                Timber.d(
                    "Scheduling reminder for match ${item.fixtureId} at ${
                        LocalDateTime.ofInstant(Instant.ofEpochMilli(notificationTime), ZoneId.systemDefault())
                    }"
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    scheduleWithAlarmManager(item, notificationTime)
                } else {
                    scheduleWithWorkManager(item, notificationTime)
                }
            } else {
                Timber.d("Reminder time for ${item.fixtureId} is already in the past; skipping pre-match alarm")
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to schedule notification for match ${item.fixtureId}")
        }
    }

    /**
     * Schedules live match score updates starting at kickoff (not hours/days ahead),
     * requiring network connectivity and repeating every 15 minutes until match ends.
     */
    fun scheduleMatchUpdates(item: FavoriteItem) {
        try {
            if (isTerminalStatus(item.mStatus)) return

            val initialDelayMs = calculateUpdateInitialDelayMillis(item.mDate, item.mTime)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val updateData = Data.Builder()
                .putString("fixtureId", item.fixtureId)
                .build()

            val uniqueWorkName = "update_notification_${item.fixtureId}"
            val updateWork = PeriodicWorkRequestBuilder<UpdateMatchNotificationWorker>(
                UPDATE_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .setInputData(updateData)
                .addTag(uniqueWorkName)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                uniqueWorkName,
                ExistingPeriodicWorkPolicy.KEEP,
                updateWork
            )

            Timber.d(
                "Scheduled live updates for ${item.fixtureId} (initialDelay=${initialDelayMs / 60_000} min)"
            )
        } catch (e: Exception) {
            Timber.e(e, "Failed to schedule match updates for ${item.fixtureId}")
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun scheduleWithAlarmManager(item: FavoriteItem, notificationTime: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (alarmManager.canScheduleExactAlarms()) {
            val intent = Intent(context, NotificationReceiver::class.java).apply {
                action = ACTION_MATCH_REMINDER
                putExtra("fixtureId", item.fixtureId)
                putExtra("homeTeam", item.homeTeam)
                putExtra("awayTeam", item.awayTeam)
                putExtra("mDate", item.mDate)
                putExtra("mTime", item.mTime)
                putExtra("hLogoPath", item.hLogoPath)
                putExtra("aLogoPath", item.aLogoPath)
                putExtra("league", item.league)
                putExtra("mStatus", item.mStatus)
                putExtra("outcome", item.outcome)
                putExtra("pick", item.pick)
                putExtra("color", item.color)
                putExtra("leagueLogo", item.leagueLogo)
                putExtra("completedTimestamp", item.completedTimestamp)
                putExtra("notification_type", "match_reminder")
            }

            val requestCode = item.fixtureId.hashCode()
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                // Policy-compliant exact alarm (avoids setAlarmClock() lock-screen alarm icon)
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    notificationTime,
                    pendingIntent
                )
                Timber.d(
                    "Scheduled exact AlarmManager reminder for ${item.fixtureId} (requestCode=$requestCode)"
                )
            } catch (e: SecurityException) {
                Timber.w(e, "Exact alarm permission revoked - falling back to WorkManager")
                scheduleWithWorkManager(item, notificationTime)
            } catch (e: Exception) {
                Timber.e(e, "Failed to schedule AlarmManager reminder - falling back to WorkManager")
                scheduleWithWorkManager(item, notificationTime)
            }
        } else {
            Timber.d("Exact alarms unavailable; falling back to WorkManager for ${item.fixtureId}")
            scheduleWithWorkManager(item, notificationTime)
        }
    }

    private fun scheduleWithWorkManager(item: FavoriteItem, notificationTime: Long) {
        val delay = notificationTime - System.currentTimeMillis()
        if (delay <= 0L) return

        val inputData = Data.Builder()
            .putString("fixtureId", item.fixtureId)
            .putString("homeTeam", item.homeTeam)
            .putString("awayTeam", item.awayTeam)
            .putString("mTime", item.mTime)
            .putString("mDate", item.mDate)
            .putString("league", item.league)
            .putString("mStatus", item.mStatus)
            .putString("outcome", item.outcome)
            .putString("pick", item.pick)
            .putInt("color", item.color)
            .putString("hLogoPath", item.hLogoPath)
            .putString("aLogoPath", item.aLogoPath)
            .putString("leagueLogo", item.leagueLogo)
            .putLong("completedTimestamp", item.completedTimestamp)
            .build()

        val uniqueWorkName = "match_notification_${item.fixtureId}"
        val notificationWork = OneTimeWorkRequestBuilder<DelayedNotificationWorker>()
            .setInputData(inputData)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(uniqueWorkName)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(uniqueWorkName, ExistingWorkPolicy.REPLACE, notificationWork)
        Timber.d("Scheduled WorkManager reminder for ${item.fixtureId} (delay=${delay / 60_000} min)")
    }

    fun cancelNotification(fixtureId: String) {
        try {
            val intent = Intent(context, NotificationReceiver::class.java).apply {
                action = ACTION_MATCH_REMINDER
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                fixtureId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(pendingIntent)

            val workManager = WorkManager.getInstance(context)
            val reminderWorkName = "match_notification_$fixtureId"
            val updateWorkName = "update_notification_$fixtureId"
            workManager.cancelUniqueWork(reminderWorkName)
            workManager.cancelAllWorkByTag(reminderWorkName)
            workManager.cancelUniqueWork(updateWorkName)
            workManager.cancelAllWorkByTag(updateWorkName)

            Timber.d("Cancelled reminder and live updates for fixture $fixtureId")
        } catch (e: Exception) {
            Timber.e(e, "Failed to cancel notifications for fixture $fixtureId")
        }
    }
}
