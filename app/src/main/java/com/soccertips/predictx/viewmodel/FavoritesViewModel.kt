package com.soccertips.predictx.viewmodel

import android.app.Application
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import com.soccertips.predictx.R
import com.soccertips.predictx.data.local.dao.FavoriteDao
import com.soccertips.predictx.data.local.entities.FavoriteItem
import com.soccertips.predictx.notification.NotificationScheduler
import com.soccertips.predictx.notification.UpdateMatchNotificationWorker
import com.soccertips.predictx.ui.UiState
import com.soccertips.predictx.util.FavoriteCleanupWorker
import com.soccertips.predictx.util.WorkManagerWrapper
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import timber.log.Timber

@RequiresApi(Build.VERSION_CODES.S)
@HiltViewModel
class FavoritesViewModel
@Inject
constructor(
        application: Application,
        private val favoriteItemDao: FavoriteDao,
        private val workManagerWrapper: WorkManagerWrapper,
        private val notificationScheduler: NotificationScheduler,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<UiState<List<FavoriteItem>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<FavoriteItem>>> = _uiState.asStateFlow()
    private var favoritesJob: Job? = null
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    fun refreshFavorites() {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Success(favoriteItemDao.getAllFavorites().sortedBy { it.mDate })
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                showSnackbar(getApplication<Application>().getString(R.string.failed_to_fetch_games_please_try_again_later),
                    getApplication<Application>().getString(R.string.retry), ::refreshFavorites)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    val favoriteCount = favoriteItemDao.getFavoriteCount().distinctUntilChanged()

    // Use MutableSharedFlow for snackbar events
    private val _snackbarFlow = MutableStateFlow<SnackbarData?>(null)
    val snackbarFlow: StateFlow<SnackbarData?> = _snackbarFlow

    fun showSnackbar(
            message: String,
            actionLabel: String,
            onActionPerformed: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            _snackbarFlow.value = (SnackbarData(message, actionLabel, onActionPerformed))
        }
    }

    fun resetSnackbar() {
        _snackbarFlow.value = null
    }

    data class SnackbarData(
            val message: String,
            val actionLabel: String,
            val onActionPerformed: (() -> Unit)?
    )

    init {
        loadFavorites()
        scheduleCleanupCheck()
    }

    private fun scheduleCleanupCheck() {
        // Schedule periodic cleanup
        val periodicCleanupWorkRequest =
                PeriodicWorkRequestBuilder<FavoriteCleanupWorker>(
                                6, // Check every 6 hours
                                TimeUnit.HOURS
                        )
                        .addTag("favorite_cleanup_periodic") // This method is part of the Builder
                        .build()

        workManagerWrapper.enqueueUniquePeriodicWork(
                "favorite_cleanup_periodic",
                periodicCleanupWorkRequest
        )

        // Enqueue an immediate cleanup task as well
        val immediateCleanupWorkRequest =
                OneTimeWorkRequestBuilder<FavoriteCleanupWorker>()
                        .addTag("favorite_cleanup_immediate") // This method is part of the Builder
                        .build()
        workManagerWrapper.enqueueUniqueOneTimeWork(
                "favorite_cleanup_immediate",
                immediateCleanupWorkRequest
        )
    }

    private fun scheduleNotificationUpdates(item: FavoriteItem) {
        val updateData = Data.Builder().putString("fixtureId", item.fixtureId).build()

        val updateWork =
                PeriodicWorkRequestBuilder<UpdateMatchNotificationWorker>(
                                // 15, // Repeat interval
                                // test
                                1, // Repeat interval
                                TimeUnit.MINUTES
                        )
                        .setInputData(updateData)
                        .addTag("update_notification_${item.fixtureId}")
                        .build()

        workManagerWrapper.enqueueUniquePeriodicWork(
                "update_notification_${item.fixtureId}",
                updateWork
        )
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun scheduleNotification(items: List<FavoriteItem>) {
        items.forEach { item ->
            // Skip finished matches (status is "FT" or similar completed statuses)
            val isFinished =
                    item.mStatus?.uppercase()?.let { status ->
                        status == "FT" ||
                                status == "AET" ||
                                status == "PEN" ||
                                status == "FINISHED" ||
                                status == "COMPLETE"
                    }
                            ?: false

            if (!isFinished) {
                notificationScheduler.scheduleMatchNotification(item)
                scheduleNotificationUpdates(item) // Schedule updates
            } else {
                Timber.d(
                        "Skipping notification for finished match ${item.fixtureId} with status ${item.mStatus}"
                )
            }
        }
    }

    internal fun cancelNotification(fixtureId: String) {
        workManagerWrapper.cancelUniqueWork("checkDueItems_$fixtureId")
        workManagerWrapper.cancelUniqueWork(
                "update_notification_$fixtureId"
        ) // Cancel update worker
    }

    @RequiresApi(Build.VERSION_CODES.S)
    fun loadFavorites() {
        if (favoritesJob?.isActive == true) return
        favoritesJob = viewModelScope.launch {
            try {
                favoriteItemDao.getAllFavoritesFlow().distinctUntilChanged().collect { favoriteItems ->
                    val sortedItems = favoriteItems.sortedBy { it.mDate }
                    _uiState.value = UiState.Success(sortedItems)
                    if (!notificationsScheduledThisSession) {
                        scheduleNotification(sortedItems)
                        notificationsScheduledThisSession = true
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.value = UiState.Error(
                    getApplication<Application>().getString(R.string.failed_to_fetch_games_please_try_again_later)
                )
            }
        }
    }

    companion object {
        // Use a companion object flag to track if notifications have been scheduled in this app
        // session
        // This resets when the app process is killed but persists across configuration changes
        private var notificationsScheduledThisSession = false
    }

    @RequiresApi(Build.VERSION_CODES.S)
    fun restoreFavorites(item: FavoriteItem) {
        viewModelScope.launch {
            try {
                favoriteItemDao.insertFavoriteItem(item)
                val currentFavorites =
                        (uiState.value as? UiState.Success)?.data?.toMutableList()
                                ?: mutableListOf()
                currentFavorites.add(item)
                _uiState.value =
                        UiState.Success(
                                currentFavorites.sortedBy {
                                    it.mDate?.let { LocalDate.parse(it) } ?: LocalDate.MIN
                                }
                        )
                scheduleNotification(currentFavorites)
            } catch (e: Exception) {
                _uiState.value =
                        UiState.Error(
                                getApplication<Application>()
                                        .getString(R.string.an_unexpected_error_occurred)
                        )
                Timber.e("Error restoring favorites: ${e.localizedMessage}")
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    fun removeFromFavorites(item: FavoriteItem) {
        viewModelScope.launch {
            try {
                favoriteItemDao.deleteFavoriteItem(fixtureId = item.fixtureId)
                notificationScheduler.cancelNotification(item.fixtureId)
                val currentFavorites =
                        (uiState.value as? UiState.Success)?.data?.toMutableList()
                                ?: mutableListOf()
                currentFavorites.removeAll { it.fixtureId == item.fixtureId }
                _uiState.value =
                        UiState.Success(
                                currentFavorites.sortedBy {
                                    it.mDate?.let { LocalDate.parse(it) } ?: LocalDate.MIN
                                }
                        )
                showSnackbar(
                        message =
                                getApplication<Application>()
                                        .getString(R.string.removed_from_favorites),
                        actionLabel = getApplication<Application>().getString(R.string.undo),
                        onActionPerformed = { restoreFavorites(item) }
                )
                cancelNotification(item.fixtureId)
            } catch (e: Exception) {
                _uiState.value =
                        UiState.Error(
                                e.localizedMessage
                                        ?: getApplication<Application>()
                                                .getString(R.string.an_unexpected_error_occurred)
                        )
            }
        }
    }
}
