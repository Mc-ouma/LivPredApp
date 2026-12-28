package com.soccertips.predictx.viewmodel

import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.soccertips.predictx.data.local.dao.FavoriteDao
import com.soccertips.predictx.data.local.entities.FavoriteItem
import com.soccertips.predictx.data.model.DailyGameItem
import com.soccertips.predictx.data.model.DailyGamesMapper
import com.soccertips.predictx.data.model.GamePredictionState
import com.soccertips.predictx.data.model.PredictionMarket
import com.soccertips.predictx.network.ApiService
import com.soccertips.predictx.network.Constants
import com.soccertips.predictx.notification.NotificationScheduler
import com.soccertips.predictx.repository.FixtureDetailsRepository
import com.soccertips.predictx.ui.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import retrofit2.HttpException
import timber.log.Timber

@HiltViewModel
class AllGamesViewModel
@Inject
constructor(
    private val apiService: ApiService,
    private val fixtureDetailsRepository: FixtureDetailsRepository,
    private val remoteConfig: FirebaseRemoteConfig,
    private val sharedPreferences: SharedPreferences,
    private val favoriteDao: FavoriteDao,
    private val notificationScheduler: NotificationScheduler,
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _isAdjacentDatesUnlocked = MutableStateFlow(isUnlockedForToday())
    val isAdjacentDatesUnlocked: StateFlow<Boolean> = _isAdjacentDatesUnlocked.asStateFlow()

    private val _dateUiStates =
        MutableStateFlow<Map<LocalDate, UiState<List<DailyGameItem>>>>(emptyMap())
    val dateUiStates: StateFlow<Map<LocalDate, UiState<List<DailyGameItem>>>> =
        _dateUiStates.asStateFlow()

    private val _refreshingDates = MutableStateFlow<Set<LocalDate>>(emptySet())
    val refreshingDates: StateFlow<Set<LocalDate>> = _refreshingDates.asStateFlow()

    private val _predictions = MutableStateFlow<Map<Int, GamePredictionState>>(emptyMap())
    val predictions: StateFlow<Map<Int, GamePredictionState>> = _predictions.asStateFlow()

    private val _isPrefetchingPredictions = MutableStateFlow(false)
    val isPrefetchingPredictions: StateFlow<Boolean> = _isPrefetchingPredictions.asStateFlow()

    val favoriteIds: StateFlow<Set<String>> = favoriteDao.getAllFavoritesFlow()
        .map { favorites -> favorites.mapTo(HashSet(favorites.size)) { it.fixtureId } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val dateCacheTimestamps = ConcurrentHashMap<LocalDate, Long>()
    private val autoScannedMarketDates = ConcurrentHashMap.newKeySet<LocalDate>()
    private val dateFetchJobs = mutableMapOf<LocalDate, Job>()
    private var marketPrefetchJob: Job? = null
    private val inFlightPredictions = ConcurrentHashMap.newKeySet<Int>()
    private val predictionSemaphore = Semaphore(MAX_CONCURRENT_PREDICTIONS)

    @Volatile
    private var rateLimitedUntilMs: Long = 0L

    companion object {
        private const val TODAY_CACHE_TTL_MS = 2 * 60 * 1000L // 2 minutes (matches Cloudflare s-maxage)
        private const val OTHER_DATE_CACHE_TTL_MS = 15 * 60 * 1000L // 15 minutes
        private const val CACHED_SERVER_TIMEOUT_MS = 10_000L
        private const val REQUEST_TIMEOUT_MS = 25_000L
        private const val PREDICTION_TIMEOUT_MS = 12_000L
        private const val RATE_LIMIT_COOLDOWN_MS = 60_000L
        private const val MAX_CONCURRENT_PREDICTIONS = 3
        private const val REMOTE_CONFIG_ALL_GAMES_URL = "all_games_endpoint_url"
        private const val PREF_ADJACENT_DATES_UNLOCKED_DAY = "all_games_adjacent_unlocked_day"
        private val API_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT)
    }

    private fun isUnlockedForToday(): Boolean {
        val unlockedDay = sharedPreferences.getString(PREF_ADJACENT_DATES_UNLOCKED_DAY, null)
        return unlockedDay == LocalDate.now().format(API_DATE_FORMATTER)
    }

    fun refreshDailyUnlockState() {
        _isAdjacentDatesUnlocked.value = isUnlockedForToday()
    }

    fun unlockAdjacentDatesForToday() {
        val todayKey = LocalDate.now().format(API_DATE_FORMATTER)
        sharedPreferences.edit {
            putString(PREF_ADJACENT_DATES_UNLOCKED_DAY, todayKey)
        }
        _isAdjacentDatesUnlocked.value = true
    }

    private fun resolveCachedEndpointBaseUrl(): String {
        val remoteUrl = runCatching {
            remoteConfig.getString(REMOTE_CONFIG_ALL_GAMES_URL).trim()
        }.getOrDefault("")
        return if (remoteUrl.startsWith("https://") || remoteUrl.startsWith("http://")) {
            remoteUrl
        } else {
            Constants.ALL_GAMES_API_URL
        }
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        loadFixturesForDate(date, forceRefresh = false)
    }

    fun loadFixturesForDate(date: LocalDate, forceRefresh: Boolean = false) {
        if (!forceRefresh && dateFetchJobs[date]?.isActive == true) return

        val currentState = _dateUiStates.value[date]
        val cachedAt = dateCacheTimestamps[date]
        val ttlMs = if (date == LocalDate.now()) TODAY_CACHE_TTL_MS else OTHER_DATE_CACHE_TTL_MS
        if (!forceRefresh &&
            currentState is UiState.Success &&
            cachedAt != null &&
            System.currentTimeMillis() - cachedAt < ttlMs
        ) {
            return
        }

        if (currentState !is UiState.Success || currentState.data.isEmpty()) {
            _dateUiStates.update { it + (date to UiState.Loading) }
        }
        if (forceRefresh) {
            _refreshingDates.update { it + date }
            rateLimitedUntilMs = 0L
        }

        dateFetchJobs[date]?.cancel()
        dateFetchJobs[date] = viewModelScope.launch {
            try {
                val zoneId = ZoneId.systemDefault()
                val formattedDate = date.format(API_DATE_FORMATTER)

                // Primary path: single Cloudflare-cached server response containing both fixtures & predictions
                val serverResult = fetchFromCachedServer(
                    formattedDate = formattedDate,
                    zoneId = zoneId,
                    forceRefresh = forceRefresh,
                )
                if (serverResult != null && serverResult.first.isNotEmpty()) {
                    val (serverItems, serverPredictions) = serverResult
                    dateCacheTimestamps[date] = System.currentTimeMillis()
                    if (serverPredictions.isNotEmpty()) {
                        autoScannedMarketDates.add(date)
                        _predictions.update { existing -> existing + serverPredictions }
                    }
                    _dateUiStates.update { it + (date to UiState.Success(serverItems)) }
                    return@launch
                }

                // Fallback path: direct API-Football /fixtures + lazy /predictions
                val response = withTimeout(REQUEST_TIMEOUT_MS) {
                    withContext(Dispatchers.IO) {
                        fixtureDetailsRepository.getFixturesByDate(
                            date = formattedDate,
                            timezone = zoneId.id,
                        )
                    }
                }

                if (DailyGamesMapper.hasApiErrors(response.errors) && response.response.isNullOrEmpty()) {
                    Timber.w("API-Football fixtures returned errors for $formattedDate: ${response.errors}")
                    if (currentState !is UiState.Success || currentState.data.isEmpty()) {
                        _dateUiStates.update {
                            it + (date to UiState.Error("Unable to load games right now. Please try again."))
                        }
                    }
                    return@launch
                }

                val mappedItems = withContext(Dispatchers.Default) {
                    DailyGamesMapper.mapFixtures(response.response, zoneId)
                }
                dateCacheTimestamps[date] = System.currentTimeMillis()
                _dateUiStates.update { it + (date to UiState.Success(mappedItems)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to load fixtures for $date")
                val existing = _dateUiStates.value[date]
                if (existing !is UiState.Success || existing.data.isEmpty()) {
                    _dateUiStates.update {
                        it + (date to UiState.Error("Unable to load games. Please check your connection and try again."))
                    }
                }
            } finally {
                _refreshingDates.update { it - date }
            }
        }
    }

    private suspend fun fetchFromCachedServer(
        formattedDate: String,
        zoneId: ZoneId,
        forceRefresh: Boolean,
    ): Pair<List<DailyGameItem>, Map<Int, GamePredictionState>>? {
        return try {
            val baseUrl = resolveCachedEndpointBaseUrl()
            val separator = if ('?' in baseUrl) "&" else "?"
            val requestUrl = "${baseUrl}${separator}date=$formattedDate"
            val response = withTimeout(CACHED_SERVER_TIMEOUT_MS) {
                withContext(Dispatchers.IO) {
                    apiService.getCachedAllGames(
                        url = requestUrl,
                        cacheControl = if (forceRefresh) "no-cache" else null,
                    )
                }
            }
            if (response.games.isNullOrEmpty()) {
                Timber.d("Cached All Games endpoint returned empty for $formattedDate; falling back to API-Football")
                null
            } else {
                withContext(Dispatchers.Default) {
                    DailyGamesMapper.mapCachedGames(response, zoneId)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.d(e, "Cached All Games endpoint unavailable for $formattedDate; falling back to API-Football")
            null
        }
    }

    fun requestPrediction(fixtureId: Int) {
        if (!shouldFetchPrediction(fixtureId)) return
        viewModelScope.launch {
            fetchPredictionInternal(fixtureId)
        }
    }

    /**
     * Bounded prefetch used when the user selects a specific prediction market filter
     * (e.g. Winner, Double Chance, Over, Under, Combo).
     *
     * Automatic scans run at most once per date (up to [maxToFetch] unscanned fixtures) so
     * switching between market chips filters purely in memory with zero additional API calls.
     * Passing [isManual] = true (from "Scan More Matches") fetches the next batch on demand.
     */
    fun prefetchPredictions(
        date: LocalDate,
        fixtureIds: List<Int>,
        isManual: Boolean = false,
        maxToFetch: Int = 24,
    ) {
        if (!isManual && !autoScannedMarketDates.add(date)) {
            return
        }
        marketPrefetchJob?.cancel()
        val pendingIds = fixtureIds
            .filter { shouldFetchPrediction(it) }
            .take(maxToFetch)
        if (pendingIds.isEmpty()) {
            _isPrefetchingPredictions.value = false
            return
        }

        marketPrefetchJob = viewModelScope.launch {
            _isPrefetchingPredictions.value = true
            try {
                pendingIds.forEach { fixtureId ->
                    if (System.currentTimeMillis() < rateLimitedUntilMs) return@launch
                    fetchPredictionInternal(fixtureId)
                }
            } finally {
                _isPrefetchingPredictions.value = false
            }
        }
    }

    fun cancelPrefetch() {
        marketPrefetchJob?.cancel()
        _isPrefetchingPredictions.value = false
    }

    private fun shouldFetchPrediction(fixtureId: Int): Boolean {
        val current = _predictions.value[fixtureId]
        if (current is GamePredictionState.Loaded ||
            current is GamePredictionState.Loading ||
            current is GamePredictionState.Unavailable
        ) {
            return false
        }
        return System.currentTimeMillis() >= rateLimitedUntilMs
    }

    private suspend fun fetchPredictionInternal(fixtureId: Int) {
        if (!shouldFetchPrediction(fixtureId)) return
        if (!inFlightPredictions.add(fixtureId)) return

        _predictions.update { it + (fixtureId to GamePredictionState.Loading) }

        try {
            predictionSemaphore.withPermit {
                if (System.currentTimeMillis() < rateLimitedUntilMs) {
                    _predictions.update { it + (fixtureId to GamePredictionState.Unavailable) }
                    return@withPermit
                }

                val response = withTimeout(PREDICTION_TIMEOUT_MS) {
                    withContext(Dispatchers.IO) {
                        fixtureDetailsRepository.getPredictionSummary(fixtureId.toString())
                    }
                }

                if (DailyGamesMapper.isRateLimitError(response.errors)) {
                    Timber.w("API-Football prediction rate limit hit; pausing auto-fetch")
                    rateLimitedUntilMs = System.currentTimeMillis() + RATE_LIMIT_COOLDOWN_MS
                    _predictions.update { it + (fixtureId to GamePredictionState.Unavailable) }
                    return@withPermit
                }

                val summary = DailyGamesMapper.extractPredictionSummary(response)
                val nextState = if (summary != null) {
                    GamePredictionState.Loaded(summary)
                } else {
                    GamePredictionState.Unavailable
                }
                _predictions.update { it + (fixtureId to nextState) }
            }
        } catch (e: CancellationException) {
            _predictions.update { current ->
                if (current[fixtureId] is GamePredictionState.Loading) {
                    current - fixtureId
                } else {
                    current
                }
            }
            throw e
        } catch (e: HttpException) {
            if (e.code() == 429) {
                Timber.w("HTTP 429 from API-Football predictions; pausing auto-fetch")
                rateLimitedUntilMs = System.currentTimeMillis() + RATE_LIMIT_COOLDOWN_MS
            } else {
                Timber.d(e, "HTTP ${e.code()} loading prediction for fixture $fixtureId")
            }
            _predictions.update { it + (fixtureId to GamePredictionState.Unavailable) }
        } catch (e: Exception) {
            Timber.d(e, "Failed loading prediction for fixture $fixtureId")
            _predictions.update { it + (fixtureId to GamePredictionState.Unavailable) }
        } finally {
            inFlightPredictions.remove(fixtureId)
        }
    }

    fun toggleFavorite(item: DailyGameItem, activeMarket: PredictionMarket? = null) {
        viewModelScope.launch {
            val fixtureIdStr = item.fixtureId.toString()
            if (fixtureIdStr in favoriteIds.value) {
                favoriteDao.deleteFavoriteItem(fixtureIdStr)
                notificationScheduler.cancelNotification(fixtureIdStr)
            } else {
                val loadedSummary = (_predictions.value[item.fixtureId] as? GamePredictionState.Loaded)
                    ?.summary
                val loadedPick = if (activeMarket == PredictionMarket.OVER_UNDER) {
                    loadedSummary?.underOver ?: loadedSummary?.pickText
                } else {
                    loadedSummary?.pickText
                }
                val favoriteItem = FavoriteItem(
                    fixtureId = fixtureIdStr,
                    homeTeam = item.homeTeam,
                    awayTeam = item.awayTeam,
                    league = item.leagueName,
                    mTime = item.kickoffTime,
                    hLogoPath = item.homeLogo,
                    aLogoPath = item.awayLogo,
                    leagueLogo = item.leagueLogo,
                    mDate = item.kickoffDate,
                    mStatus = item.statusShort,
                    pick = loadedPick,
                    outcome = null,
                    color = Color.Unspecified.toArgb(),
                    completedTimestamp = 0L,
                )
                favoriteDao.insertFavoriteItem(favoriteItem)
                notificationScheduler.scheduleAllForFavorite(favoriteItem)
            }
        }
    }
}
