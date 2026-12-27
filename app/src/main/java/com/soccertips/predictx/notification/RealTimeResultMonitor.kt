package com.soccertips.predictx.notification

import android.content.Context
import com.soccertips.predictx.R
import com.soccertips.predictx.data.model.Category
import com.soccertips.predictx.repository.FirebaseRepository
import com.soccertips.predictx.repository.PredictionRepository
import com.soccertips.predictx.util.BrandCopySanitizer
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber

/**
 * Monitors match result updates using thread-safe dates and bounded polling intervals
 * so completed matchday slates trigger timely accuracy reports without excessive network load.
 */
@Singleton
class RealTimeResultMonitor
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val firebaseRepository: FirebaseRepository,
    private val predictionRepository: PredictionRepository,
    private val bettingSuccessChecker: BettingSuccessChecker
) {

    companion object {
        private const val POLL_INTERVAL_MS = 180_000L // 3 minutes
        private const val ERROR_BACKOFF_MS = 300_000L // 5 minutes
        private const val MAX_POLL_ITERATIONS = 20 // Cap at ~1 hour per session
        private val DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE
    }

    private val monitorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _dateCompletionEvents = MutableSharedFlow<DateCompletionEvent>()
    val dateCompletionEvents: Flow<DateCompletionEvent> = _dateCompletionEvents.asSharedFlow()

    // Thread-safe tracking sets across concurrent monitoring coroutines
    private val monitoredCategoryDates = ConcurrentHashMap.newKeySet<String>()
    private val completedCategoryDates = ConcurrentHashMap.newKeySet<String>()

    data class DateCompletionEvent(
        val date: String,
        val categoryUrl: String,
        val categoryName: String,
        val totalMatches: Int,
        val completedMatches: Int
    )

    private fun todayString(): String = LocalDate.now().format(DATE_FORMATTER)
    private fun yesterdayString(): String = LocalDate.now().minusDays(1).format(DATE_FORMATTER)

    fun startMonitoring() {
        monitorScope.launch {
            try {
                Timber.d("Starting real-time result monitoring for all categories")
                val today = todayString()
                val yesterdayStr = yesterdayString()
                val categories = getAllCategoriesFromRepository()

                listOf(today, yesterdayStr).forEach { date ->
                    categories.forEach { category ->
                        val categoryDateKey = "${category.url}_$date"
                        if (monitoredCategoryDates.add(categoryDateKey)) {
                            monitorCategoryDateMatches(category, date)
                        }
                    }
                }

                Timber.d("Monitoring ${categories.size} categories for dates: $today, $yesterdayStr")
            } catch (e: Exception) {
                Timber.e(e, "Failed to start real-time monitoring")
            }
        }
    }

    private fun monitorCategoryDateMatches(category: Category, date: String) {
        monitorScope.launch {
            val categoryDateKey = "${category.url}_$date"
            val cleanName = BrandCopySanitizer.sanitizeCategoryName(category.name)
            try {
                var attempts = 0
                while (categoryDateKey !in completedCategoryDates && attempts < MAX_POLL_ITERATIONS) {
                    attempts++
                    try {
                        val categoryData = predictionRepository.getCategoryData(category.url)
                        val matchesForDate = categoryData.serverResponse.filter { it.mDate == date }

                        if (matchesForDate.isEmpty()) {
                            Timber.d("No matches found for category $cleanName on date $date")
                            break
                        }

                        val uniqueMatches = matchesForDate.distinctBy { it.fixtureId }
                        val matchesWithResults = uniqueMatches.filter { match ->
                            !match.result.isNullOrBlank() &&
                                match.result != "-" &&
                                match.result != "Unknown" &&
                                match.result != "vs" &&
                                !match.outcome.isNullOrBlank() &&
                                match.outcome?.lowercase() in listOf("win", "lose")
                        }

                        val totalMatches = uniqueMatches.size
                        val completedMatches = matchesWithResults.size

                        Timber.d("Category $cleanName on $date: $completedMatches/$totalMatches matches completed")

                        if (totalMatches > 0 && completedMatches == totalMatches) {
                            completedCategoryDates.add(categoryDateKey)
                            _dateCompletionEvents.emit(
                                DateCompletionEvent(
                                    date = date,
                                    categoryUrl = category.url,
                                    categoryName = cleanName,
                                    totalMatches = totalMatches,
                                    completedMatches = completedMatches
                                )
                            )

                            bettingSuccessChecker.checkBettingSuccessForCategory(
                                categoryUrl = category.url,
                                date = date,
                                categoryName = cleanName
                            )
                            break
                        }

                        delay(POLL_INTERVAL_MS)
                    } catch (e: Exception) {
                        Timber.e(e, "Error monitoring category $cleanName on date $date")
                        delay(ERROR_BACKOFF_MS)
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to monitor matches for category $cleanName on date $date")
            } finally {
                monitoredCategoryDates.remove(categoryDateKey)
            }
        }
    }

    private suspend fun getAllCategoriesFromRepository(): List<Category> {
        return try {
            val result = withTimeoutOrNull(10_000) {
                firebaseRepository.getCategories().first()
            } ?: return getFallbackCategories()

            result.fold(
                onSuccess = { it },
                onFailure = { getFallbackCategories() }
            )
        } catch (e: Exception) {
            Timber.e(e, "Failed to get categories from Firebase, using fallback")
            getFallbackCategories()
        }
    }

    private fun getFallbackCategories(): List<Category> {
        return listOf(
            Category(url = "today", name = context.getString(R.string.category_today_tips)),
            Category(url = "1", name = context.getString(R.string.category_home_win)),
            Category(url = "2", name = context.getString(R.string.category_away_win)),
            Category(url = "x", name = context.getString(R.string.category_draw)),
            Category(url = "1x", name = context.getString(R.string.category_home_win_or_draw)),
            Category(url = "2x", name = context.getString(R.string.category_away_win_or_draw)),
            Category(url = "over", name = context.getString(R.string.category_over_goals)),
            Category(url = "under", name = context.getString(R.string.category_under_goals)),
            Category(url = "gg", name = context.getString(R.string.category_both_teams_score)),
            Category(url = "ng", name = context.getString(R.string.category_clean_sheet))
        )
    }

    fun monitorMatchResult(fixtureId: String) {
        monitorScope.launch {
            try {
                val categories = getAllCategoriesFromRepository()
                val today = todayString()

                categories.forEach { category ->
                    try {
                        val categoryData = predictionRepository.getCategoryData(category.url)
                        val match = categoryData.serverResponse.find { it.fixtureId == fixtureId }
                        if (match != null) {
                            val date = match.mDate ?: today
                            val categoryDateKey = "${category.url}_$date"
                            if (monitoredCategoryDates.add(categoryDateKey)) {
                                monitorCategoryDateMatches(category, date)
                            }
                        }
                    } catch (e: Exception) {
                        Timber.e(e, "Error checking category ${category.name} for fixture $fixtureId")
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to monitor match result for fixture $fixtureId")
            }
        }
    }

    fun checkTodayCompletedCategories() {
        monitorScope.launch {
            try {
                val today = todayString()
                val categories = getAllCategoriesFromRepository()

                categories.forEach { category ->
                    try {
                        val categoryData = predictionRepository.getCategoryData(category.url)
                        val todayMatches = categoryData.serverResponse.filter { it.mDate == today }
                        if (todayMatches.isNotEmpty()) {
                            val uniqueMatches = todayMatches.distinctBy { it.fixtureId }
                            val matchesWithResults = uniqueMatches.filter { match ->
                                !match.result.isNullOrBlank() &&
                                    match.result != "-" &&
                                    match.result != "Unknown" &&
                                    match.result != "vs" &&
                                    !match.outcome.isNullOrBlank() &&
                                    match.outcome?.lowercase() in listOf("win", "lose")
                            }

                            if (uniqueMatches.isNotEmpty() && matchesWithResults.size == uniqueMatches.size) {
                                bettingSuccessChecker.checkBettingSuccessForCategory(
                                    categoryUrl = category.url,
                                    date = today,
                                    categoryName = BrandCopySanitizer.sanitizeCategoryName(category.name)
                                )
                            }
                        }
                    } catch (e: Exception) {
                        Timber.e(e, "Error checking today's completed matches for category ${category.name}")
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to check today's completed categories")
            }
        }
    }

    fun stopMonitoring() {
        monitoredCategoryDates.clear()
        completedCategoryDates.clear()
        Timber.d("Stopped real-time result monitoring")
    }

    fun resetDailyMonitoring() {
        monitorScope.launch {
            val yesterdayStr = yesterdayString()
            completedCategoryDates.removeIf { it.endsWith("_$yesterdayStr") }
            monitoredCategoryDates.removeIf { it.endsWith("_$yesterdayStr") }
            startMonitoring()
        }
    }
}
