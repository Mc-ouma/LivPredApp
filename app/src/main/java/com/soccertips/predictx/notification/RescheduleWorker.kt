package com.soccertips.predictx.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.soccertips.predictx.data.local.dao.FavoriteDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import timber.log.Timber

@HiltWorker
class RescheduleWorker
@AssistedInject
constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val favoriteDao: FavoriteDao,
    private val notificationScheduler: NotificationScheduler
) : CoroutineWorker(context, params) {

    @AssistedFactory
    interface Factory {
        fun create(context: Context, workerParameters: WorkerParameters): RescheduleWorker
    }

    override suspend fun doWork(): Result {
        return try {
            val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val upcomingFavorites = favoriteDao.getUpcomingFavorites(fromDate = today)

            var scheduledCount = 0
            upcomingFavorites.forEach { favoriteItem ->
                try {
                    if (!NotificationScheduler.isTerminalStatus(favoriteItem.mStatus)) {
                        notificationScheduler.scheduleAllForFavorite(favoriteItem)
                        scheduledCount++
                    }
                } catch (e: Exception) {
                    Timber.e(
                        e,
                        "Failed to reschedule notification for match ${favoriteItem.fixtureId}"
                    )
                }
            }

            Timber.d("Rescheduled notifications for $scheduledCount of ${upcomingFavorites.size} upcoming favorites")
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "Failed to reschedule notifications")
            Result.failure()
        }
    }
}
