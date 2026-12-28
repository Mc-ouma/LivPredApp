package com.soccertips.predictx.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.soccertips.predictx.R

object NotificationHelper {
    const val MATCH_REMINDER_CHANNEL_ID = "match_reminders"
    const val MATCH_UPDATES_CHANNEL_ID = "match_updates"
    const val FCM_DEFAULT_CHANNEL_ID = "fcm_default_channel"
    const val MATCHDAY_ACCURACY_CHANNEL_ID = "matchday_accuracy_channel"
    const val BETTING_SUCCESS_CHANNEL_ID = MATCHDAY_ACCURACY_CHANNEL_ID
    private const val LEGACY_BETTING_SUCCESS_CHANNEL_ID = "betting_success_channel"
    const val DAILY_REMINDER_CHANNEL_ID = "daily_reminders"

    fun createNotificationChannels(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        // Migrate cleanly from legacy channel ID so upgraded devices never see duplicate channels
        manager.deleteNotificationChannel(LEGACY_BETTING_SUCCESS_CHANNEL_ID)
        val channels =
            listOf(
                NotificationChannel(
                    MATCH_REMINDER_CHANNEL_ID,
                    context.getString(R.string.match_reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                )
                    .apply {
                        description = context.getString(R.string.match_reminder_channel_description)
                        enableVibration(true)
                        enableLights(true)
                    },
                NotificationChannel(
                    MATCH_UPDATES_CHANNEL_ID,
                    context.getString(R.string.match_updates_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                    .apply { description = context.getString(R.string.match_updates_channel_description) },
                NotificationChannel(
                    FCM_DEFAULT_CHANNEL_ID,
                    context.getString(R.string.fcm_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                )
                    .apply {
                        description = context.getString(R.string.fcm_channel_description)
                        enableLights(true)
                        enableVibration(true)
                    },
                NotificationChannel(
                    BETTING_SUCCESS_CHANNEL_ID,
                    context.getString(R.string.betting_success_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                )
                    .apply {
                        description = context.getString(R.string.betting_success_channel_description)
                        enableLights(true)
                        lightColor = 0xFFC8FF00.toInt()
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0, 500, 200, 500)
                    },
                NotificationChannel(
                    DAILY_REMINDER_CHANNEL_ID,
                    context.getString(R.string.daily_reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                    .apply {
                        description = context.getString(R.string.daily_reminder_channel_description)
                        enableLights(true)
                        enableVibration(true)
                    }
            )

        manager.createNotificationChannels(channels)
    }
}
