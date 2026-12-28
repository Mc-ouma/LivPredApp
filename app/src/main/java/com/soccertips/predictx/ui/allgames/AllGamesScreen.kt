package com.soccertips.predictx.ui.allgames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.soccertips.predictx.R
import com.soccertips.predictx.admob.AdManagerEntryPoint
import com.soccertips.predictx.admob.NativeAdItem
import com.soccertips.predictx.admob.findActivity
import com.soccertips.predictx.admob.isUserSubscribed
import com.soccertips.predictx.admob.preloadNativeAdSlot
import com.soccertips.predictx.data.model.DailyGameItem
import com.soccertips.predictx.data.model.DailyGamesMapper
import com.soccertips.predictx.data.model.GamePredictionState
import com.soccertips.predictx.data.model.GamePredictionSummary
import com.soccertips.predictx.data.model.PickOutcome
import com.soccertips.predictx.data.model.PredictionMarket
import com.soccertips.predictx.navigation.Routes
import com.soccertips.predictx.ui.UiState
import com.soccertips.predictx.ui.components.ErrorMessage
import com.soccertips.predictx.ui.components.LivePulseSquare
import com.soccertips.predictx.ui.components.MatchesSkeletonList
import com.soccertips.predictx.ui.components.SwissFilterChip
import com.soccertips.predictx.ui.components.SwissTelemetryStrip
import com.soccertips.predictx.ui.items.EnhancedTeamInfo
import com.soccertips.predictx.ui.items.TeamDetails
import com.soccertips.predictx.ui.items.matchStatusLabel
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.FultraMonoValue
import com.soccertips.predictx.ui.theme.LocalFultraLayout
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianHairlineStrong
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SignalNegative
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeBorder
import com.soccertips.predictx.ui.theme.VoltLimeSurface
import com.soccertips.predictx.viewmodel.AllGamesViewModel
import dagger.hilt.android.EntryPointAccessors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private enum class AllGamesFilter { ALL, TOP_LEAGUES, LIVE, UPCOMING, FINAL }

private sealed interface AllGamesFeedEntry {
    data class Game(val item: DailyGameItem) : AllGamesFeedEntry
    data class NativeAd(val slotKey: String) : AllGamesFeedEntry
}

private const val MAX_NATIVE_AD_SLOTS = 4
private const val FIRST_NATIVE_AD_SLOT_KEY = "all_games_native_0"

private fun buildAllGamesFeedEntries(
    items: List<DailyGameItem>,
    showNativeAds: Boolean,
    gridColumns: Int,
): List<AllGamesFeedEntry> {
    if (!showNativeAds || items.size < 4) {
        return items.map { AllGamesFeedEntry.Game(it) }
    }

    // Place the first ad right below the initial fold (after card #4 on phones, or after row 2 on grids),
    // then every 10 cards on phones (or every 4 rows on grids), capped at MAX_NATIVE_AD_SLOTS.
    val firstAfterCount = if (gridColumns > 1) gridColumns * 2 else 4
    val intervalCount = if (gridColumns > 1) gridColumns * 4 else 10

    val entries = ArrayList<AllGamesFeedEntry>(items.size + MAX_NATIVE_AD_SLOTS)
    var slotsInserted = 0
    var nextAdAfterCount = firstAfterCount

    items.forEachIndexed { index, item ->
        entries += AllGamesFeedEntry.Game(item)
        val renderedCount = index + 1
        if (slotsInserted < MAX_NATIVE_AD_SLOTS && renderedCount == nextAdAfterCount) {
            entries += AllGamesFeedEntry.NativeAd("all_games_native_$slotsInserted")
            slotsInserted++
            nextAdAfterCount += intervalCount
        }
    }
    return entries
}

private val DAY_PILL_FORMATTER = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllGamesScreen(
    navController: NavController,
    isVisible: Boolean,
    viewModel: AllGamesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val rewardedAdManager = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            AdManagerEntryPoint::class.java
        ).rewardedAdManager()
    }
    val app = context.applicationContext as? com.soccertips.predictx.App
    val isMobileAdsInitialized = app?.isMobileAdsInitialized?.collectAsStateWithLifecycle()?.value == true

    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val isAdjacentDatesUnlocked by viewModel.isAdjacentDatesUnlocked.collectAsStateWithLifecycle()
    val dateStates by viewModel.dateUiStates.collectAsStateWithLifecycle()
    val refreshingDates by viewModel.refreshingDates.collectAsStateWithLifecycle()
    val predictions by viewModel.predictions.collectAsStateWithLifecycle()
    val isPrefetchingPredictions by viewModel.isPrefetchingPredictions.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val isRewardedAdReady by rewardedAdManager.isAdReady.collectAsStateWithLifecycle()
    val isRewardedAdLoading by rewardedAdManager.isLoading.collectAsStateWithLifecycle()

    val isSubscribed = isUserSubscribed()
    val areAdjacentDatesUnlocked = isSubscribed || isAdjacentDatesUnlocked

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(AllGamesFilter.ALL) }
    var activeMarket by rememberSaveable { mutableStateOf<PredictionMarket?>(null) }
    var unlockStatusHint by remember { mutableStateOf<String?>(null) }

    val incompleteHint = stringResource(R.string.reward_ad_incomplete_hint)
    val unavailableHint = stringResource(R.string.reward_ad_unavailable_hint)

    val today = remember { LocalDate.now() }
    val dateOptions = remember(today) {
        listOf(today.minusDays(1), today, today.plusDays(1))
    }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            viewModel.refreshDailyUnlockState()
        }
    }

    LaunchedEffect(isVisible, areAdjacentDatesUnlocked, isMobileAdsInitialized) {
        if (isVisible && !areAdjacentDatesUnlocked && isMobileAdsInitialized) {
            rewardedAdManager.loadAdIfNeeded()
        }
    }

    // Pre-warm the first native ad slot as soon as All Games opens so it renders with zero pop-in
    LaunchedEffect(isVisible, isSubscribed, isMobileAdsInitialized) {
        if (isVisible && !isSubscribed && isMobileAdsInitialized) {
            preloadNativeAdSlot(context, FIRST_NATIVE_AD_SLOT_KEY)
        }
    }

    LaunchedEffect(isVisible, selectedDate) {
        if (isVisible) {
            viewModel.loadFixturesForDate(selectedDate)
        }
    }

    val currentUiState = dateStates[selectedDate] ?: UiState.Loading
    val isSelectedDateLocked = selectedDate != today && !areAdjacentDatesUnlocked

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        AllGamesDateSwitcher(
            dates = dateOptions,
            today = today,
            selectedDate = selectedDate,
            areAdjacentDatesUnlocked = areAdjacentDatesUnlocked,
            onDateSelected = { date ->
                unlockStatusHint = null
                viewModel.selectDate(date)
            }
        )

        if (isSelectedDateLocked) {
            val loadedItems = (currentUiState as? UiState.Success)?.data.orEmpty()
            val previewItems = remember(loadedItems, predictions) {
                DailyGamesMapper.selectLockedPreviewItems(
                    items = loadedItems,
                    predictions = predictions,
                    maxCount = 2,
                )
            }
            val hasVerifiedWinPreview = remember(previewItems, predictions) {
                previewItems.any { item ->
                    val loaded = predictions[item.fixtureId] as? GamePredictionState.Loaded
                    loaded != null &&
                        DailyGamesMapper.evaluatePickOutcome(item, loaded.summary.pickText) == PickOutcome.WON
                }
            }
            val totalCount = loadedItems.size
            val lockedRemainingCount = (totalCount - previewItems.size).coerceAtLeast(0)
            val topLeagueCount = remember(loadedItems) { loadedItems.count { it.isTopLeague } }

            AllGamesLockedPreviewContent(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                previewItems = previewItems,
                hasVerifiedWinPreview = hasVerifiedWinPreview,
                totalCount = totalCount,
                lockedRemainingCount = lockedRemainingCount,
                topLeagueCount = topLeagueCount,
                predictions = predictions,
                favoriteIds = favoriteIds,
                isVisible = isVisible,
                isAdReady = isRewardedAdReady,
                isAdLoading = isRewardedAdLoading,
                statusHint = unlockStatusHint,
                onRequestPrediction = viewModel::requestPrediction,
                onToggleFavorite = { item -> viewModel.toggleFavorite(item, null) },
                onMatchClick = { fixtureId ->
                    navController.navigate(Routes.FixtureDetails.createRoute(fixtureId.toString()))
                },
                onWatchAdClick = {
                    unlockStatusHint = null
                    val hostActivity = activity
                    if (hostActivity != null) {
                        rewardedAdManager.showRewardedAd(
                            activity = hostActivity,
                            onRewardEarned = {
                                unlockStatusHint = null
                                viewModel.unlockAdjacentDatesForToday()
                            },
                            onDismissedWithoutReward = {
                                unlockStatusHint = incompleteHint
                            },
                            onAdUnavailable = {
                                unlockStatusHint = unavailableHint
                            }
                        )
                    } else {
                        unlockStatusHint = unavailableHint
                    }
                },
                onGoPremiumClick = {
                    navController.navigate(Routes.Subscription.route)
                },
            )
        } else {
        PullToRefreshBox(
            isRefreshing = selectedDate in refreshingDates,
            onRefresh = { viewModel.loadFixturesForDate(selectedDate, forceRefresh = true) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (currentUiState) {
                    is UiState.Loading -> MatchesSkeletonList()

                    is UiState.Error -> {
                        ErrorMessage(
                            message = stringResource(R.string.all_games_error),
                            onRetry = {
                                viewModel.loadFixturesForDate(selectedDate, forceRefresh = true)
                            },
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    is UiState.Success -> {
                        val allItems = currentUiState.data
                        if (allItems.isEmpty()) {
                            ErrorMessage(
                                message = stringResource(R.string.all_games_empty_date),
                                onRetry = {
                                    viewModel.loadFixturesForDate(selectedDate, forceRefresh = true)
                                },
                                isError = false,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        } else {
                            AllGamesListContent(
                                selectedDate = selectedDate,
                                allItems = allItems,
                                predictions = predictions,
                                isPrefetchingPredictions = isPrefetchingPredictions,
                                favoriteIds = favoriteIds,
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                activeFilter = activeFilter,
                                onFilterChange = { activeFilter = it },
                                activeMarket = activeMarket,
                                onMarketChange = { market ->
                                    activeMarket = market
                                    if (market == null) {
                                        viewModel.cancelPrefetch()
                                    }
                                },
                                isVisible = isVisible,
                                onRequestPrediction = viewModel::requestPrediction,
                                onPrefetchMarket = { ids, isManual ->
                                    viewModel.prefetchPredictions(
                                        date = selectedDate,
                                        fixtureIds = ids,
                                        isManual = isManual,
                                    )
                                },
                                onToggleFavorite = { item -> viewModel.toggleFavorite(item, activeMarket) },
                                onMatchClick = { fixtureId ->
                                    navController.navigate(
                                        Routes.FixtureDetails.createRoute(fixtureId.toString())
                                    )
                                },
                            )
                        }
                    }

                    else -> MatchesSkeletonList()
                }
            }
        }
        }
    }
}

@Composable
private fun AllGamesLockedPreviewContent(
    modifier: Modifier = Modifier,
    previewItems: List<DailyGameItem>,
    hasVerifiedWinPreview: Boolean,
    totalCount: Int,
    lockedRemainingCount: Int,
    topLeagueCount: Int,
    predictions: Map<Int, GamePredictionState>,
    favoriteIds: Set<String>,
    isVisible: Boolean,
    isAdReady: Boolean,
    isAdLoading: Boolean,
    statusHint: String?,
    onRequestPrediction: (Int) -> Unit,
    onToggleFavorite: (DailyGameItem) -> Unit,
    onMatchClick: (Int) -> Unit,
    onWatchAdClick: () -> Unit,
    onGoPremiumClick: () -> Unit,
) {
    val layout = LocalFultraLayout.current

    if (layout.matchGridColumns > 1) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(layout.matchGridColumns),
            modifier = modifier,
            contentPadding = PaddingValues(
                start = layout.horizontalPadding - 16.dp,
                end = layout.horizontalPadding - 16.dp,
                top = 14.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            if (previewItems.isNotEmpty()) {
                item(key = "locked_preview_header", span = { GridItemSpan(maxLineSpan) }) {
                    LockedPreviewHeader(
                        previewCount = previewItems.size,
                        totalCount = totalCount,
                        hasVerifiedWinPreview = hasVerifiedWinPreview,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                gridItemsIndexed(
                    items = previewItems,
                    key = { _, item -> "preview_${item.fixtureId}" },
                    contentType = { _, _ -> "daily_game_card" }
                ) { _, item ->
                    DailyGameCard(
                        item = item,
                        predictionState = predictions[item.fixtureId] ?: GamePredictionState.Idle,
                        activeMarket = null,
                        isFavorite = item.fixtureId.toString() in favoriteIds,
                        isVisible = isVisible,
                        onRequestPrediction = { onRequestPrediction(item.fixtureId) },
                        onClick = { onMatchClick(item.fixtureId) },
                        onFavoriteClick = { onToggleFavorite(item) },
                    )
                }
            }

            item(key = "reward_unlock_gate", span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AllGamesRewardUnlockGate(
                        lockedRemainingCount = lockedRemainingCount,
                        totalCount = totalCount,
                        topLeagueCount = topLeagueCount,
                        isAdReady = isAdReady,
                        isAdLoading = isAdLoading,
                        statusHint = statusHint,
                        onWatchAdClick = onWatchAdClick,
                        onGoPremiumClick = onGoPremiumClick,
                    )
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (previewItems.isNotEmpty()) {
                item(key = "locked_preview_header") {
                    LockedPreviewHeader(
                        previewCount = previewItems.size,
                        totalCount = totalCount,
                        hasVerifiedWinPreview = hasVerifiedWinPreview,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                itemsIndexed(
                    items = previewItems,
                    key = { _, item -> "preview_${item.fixtureId}" },
                    contentType = { _, _ -> "daily_game_card" }
                ) { _, item ->
                    DailyGameCard(
                        item = item,
                        predictionState = predictions[item.fixtureId] ?: GamePredictionState.Idle,
                        activeMarket = null,
                        isFavorite = item.fixtureId.toString() in favoriteIds,
                        isVisible = isVisible,
                        onRequestPrediction = { onRequestPrediction(item.fixtureId) },
                        onClick = { onMatchClick(item.fixtureId) },
                        onFavoriteClick = { onToggleFavorite(item) },
                    )
                }
            }

            item(key = "reward_unlock_gate") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AllGamesRewardUnlockGate(
                        lockedRemainingCount = lockedRemainingCount,
                        totalCount = totalCount,
                        topLeagueCount = topLeagueCount,
                        isAdReady = isAdReady,
                        isAdLoading = isAdLoading,
                        statusHint = statusHint,
                        onWatchAdClick = onWatchAdClick,
                        onGoPremiumClick = onGoPremiumClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun LockedPreviewHeader(
    previewCount: Int,
    totalCount: Int,
    hasVerifiedWinPreview: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(VoltLime)
        )
        Text(
            text = stringResource(
                if (hasVerifiedWinPreview) R.string.locked_preview_wins_label else R.string.locked_preview_upcoming_label,
                previewCount,
                totalCount
            ),
            style = FultraMonoLabel.copy(fontSize = 10.sp),
            color = SwissMuted
        )
    }
}

@Composable
private fun AllGamesRewardUnlockGate(
    lockedRemainingCount: Int,
    totalCount: Int,
    topLeagueCount: Int,
    isAdReady: Boolean,
    isAdLoading: Boolean,
    statusHint: String?,
    onWatchAdClick: () -> Unit,
    onGoPremiumClick: () -> Unit,
) {
    val layout = LocalFultraLayout.current
    val widthModifier = if (layout.maxFocusedContentWidth != androidx.compose.ui.unit.Dp.Unspecified) {
        Modifier.widthIn(max = layout.maxFocusedContentWidth)
    } else {
        Modifier
    }

    Surface(
        modifier = widthModifier.fillMaxWidth(),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, ObsidianHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Flat 3dp Volt Lime top bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(VoltLime)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .background(VoltLimeSurface)
                        .border(1.dp, VoltLimeBorder)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = VoltLime,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.unlock_adjacent_dates_tag),
                        style = FultraMonoLabel.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = VoltLime
                    )
                }

                Text(
                    text = stringResource(R.string.unlock_adjacent_dates_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SwissWhite,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.unlock_adjacent_dates_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = SwissMuted,
                    textAlign = TextAlign.Center
                )

                if (totalCount > 0) {
                    Box(
                        modifier = Modifier
                            .background(ObsidianVoid)
                            .border(1.dp, ObsidianHairline)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        val teaserText = if (lockedRemainingCount > 0 && lockedRemainingCount < totalCount) {
                            stringResource(
                                R.string.unlock_more_matches_teaser,
                                lockedRemainingCount,
                                topLeagueCount
                            )
                        } else {
                            stringResource(
                                R.string.unlock_adjacent_dates_teaser,
                                totalCount,
                                topLeagueCount
                            )
                        }
                        Text(
                            text = teaserText.uppercase(Locale.getDefault()),
                            style = FultraMonoLabel.copy(fontSize = 10.sp),
                            color = SwissWhite
                        )
                    }
                }

                if (!statusHint.isNullOrBlank()) {
                    Text(
                        text = statusHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltLime,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onWatchAdClick,
                    enabled = !isAdLoading || isAdReady,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoltLime,
                        contentColor = OnVoltLime
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    if (isAdLoading && !isAdReady) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = OnVoltLime
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.preparing_reward_ad).uppercase(Locale.getDefault()),
                            style = FultraMonoLabel.copy(fontWeight = FontWeight.Bold),
                            color = OnVoltLime
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.watch_ad_to_unlock).uppercase(Locale.getDefault()),
                            style = FultraMonoLabel.copy(fontWeight = FontWeight.Bold),
                            color = OnVoltLime
                        )
                    }
                }

                OutlinedButton(
                    onClick = onGoPremiumClick,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, ObsidianHairlineStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Star,
                        contentDescription = null,
                        tint = VoltLime,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.go_premium_no_ads).uppercase(Locale.getDefault()),
                        style = FultraMonoLabel.copy(fontWeight = FontWeight.Bold),
                        color = SwissWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun AllGamesDateSwitcher(
    dates: List<LocalDate>,
    today: LocalDate,
    selectedDate: LocalDate,
    areAdjacentDatesUnlocked: Boolean,
    onDateSelected: (LocalDate) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(ObsidianSurface),
            verticalAlignment = Alignment.CenterVertically
        ) {
            dates.forEachIndexed { index, date ->
                val isSelected = date == selectedDate
                val dayLabel = when (date) {
                    today.minusDays(1) -> stringResource(R.string.yesterday)
                    today -> stringResource(R.string.today)
                    today.plusDays(1) -> stringResource(R.string.tomorrow)
                    else -> date.format(DAY_PILL_FORMATTER)
                }
                val dateSubtitle = remember(date) {
                    date.format(DAY_PILL_FORMATTER).uppercase(Locale.getDefault())
                }

                val isLockedTab = date != today && !areAdjacentDatesUnlocked

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (isSelected) VoltLimeSurface else ObsidianSurface)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = VoltLime.copy(alpha = 0.15f)),
                            onClick = {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDateSelected(date)
                                }
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isLockedTab) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = if (isSelected) VoltLime else SwissSubtle,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = dayLabel.uppercase(Locale.getDefault()),
                                style = FultraMonoLabel.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) VoltLime else SwissMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = dateSubtitle,
                            style = FultraMonoLabel.copy(fontSize = 9.sp),
                            color = if (isSelected) SwissWhite else SwissSubtle,
                            maxLines = 1
                        )
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(VoltLime)
                        )
                    }
                }

                if (index < dates.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(ObsidianHairline)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
    }
}

@Composable
private fun AllGamesListContent(
    selectedDate: LocalDate,
    allItems: List<DailyGameItem>,
    predictions: Map<Int, GamePredictionState>,
    isPrefetchingPredictions: Boolean,
    favoriteIds: Set<String>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    activeFilter: AllGamesFilter,
    onFilterChange: (AllGamesFilter) -> Unit,
    activeMarket: PredictionMarket?,
    onMarketChange: (PredictionMarket?) -> Unit,
    isVisible: Boolean,
    onRequestPrediction: (Int) -> Unit,
    onPrefetchMarket: (List<Int>, Boolean) -> Unit,
    onToggleFavorite: (DailyGameItem) -> Unit,
    onMatchClick: (Int) -> Unit,
) {
    val liveCount = remember(allItems) { allItems.count { it.isLive } }
    val upcomingCount = remember(allItems) { allItems.count { it.isUpcoming } }
    val finalCount = remember(allItems) { allItems.count { it.isFinished } }
    val topLeaguesCount = remember(allItems) { allItems.count { it.isTopLeague } }

    // First filter by status & search query
    val baseFilteredItems = remember(allItems, searchQuery, activeFilter) {
        val query = searchQuery.trim().lowercase(Locale.ROOT)
        allItems.filter { item ->
            val matchesFilter = when (activeFilter) {
                AllGamesFilter.ALL -> true
                AllGamesFilter.TOP_LEAGUES -> item.isTopLeague
                AllGamesFilter.LIVE -> item.isLive
                AllGamesFilter.UPCOMING -> item.isUpcoming
                AllGamesFilter.FINAL -> item.isFinished
            }
            val matchesQuery = query.isEmpty() ||
                item.homeTeam.lowercase(Locale.ROOT).contains(query) ||
                item.awayTeam.lowercase(Locale.ROOT).contains(query) ||
                item.leagueName.lowercase(Locale.ROOT).contains(query) ||
                item.leagueCountry.lowercase(Locale.ROOT).contains(query)
            matchesFilter && matchesQuery
        }
    }

    // Count loaded predictions per market across the current base-filtered slate
    val marketCounts = remember(baseFilteredItems, predictions) {
        val counts = mutableMapOf<PredictionMarket, Int>()
        baseFilteredItems.forEach { item ->
            val loaded = predictions[item.fixtureId] as? GamePredictionState.Loaded ?: return@forEach
            loaded.summary.markets.forEach { market ->
                counts[market] = (counts[market] ?: 0) + 1
            }
        }
        counts
    }

    val scannedCount = remember(baseFilteredItems, predictions) {
        baseFilteredItems.count { item ->
            val state = predictions[item.fixtureId]
            state is GamePredictionState.Loaded || state is GamePredictionState.Unavailable
        }
    }
    val hasUnscannedItems = scannedCount < baseFilteredItems.size

    // Automatically prefetch at most 1 bounded batch per date the first time a market filter is used;
    // switching between market chips afterwards filters purely in memory with zero extra API calls.
    val isMarketFilterActive = activeMarket != null
    LaunchedEffect(isMarketFilterActive, isVisible, selectedDate) {
        if (isVisible && isMarketFilterActive && hasUnscannedItems) {
            onPrefetchMarket(baseFilteredItems.map { it.fixtureId }, false)
        }
    }

    val filteredItems = remember(baseFilteredItems, predictions, activeMarket) {
        if (activeMarket == null) {
            baseFilteredItems
        } else {
            baseFilteredItems.filter { item ->
                val loaded = predictions[item.fixtureId] as? GamePredictionState.Loaded
                loaded != null && activeMarket in loaded.summary.markets
            }
        }
    }

    val isSubscribed = isUserSubscribed()
    val showNativeAds = !isSubscribed && filteredItems.size >= 4 && searchQuery.isBlank()
    val layout = LocalFultraLayout.current
    val feedEntries = remember(filteredItems, showNativeAds, layout.matchGridColumns) {
        buildAllGamesFeedEntries(
            items = filteredItems,
            showNativeAds = showNativeAds,
            gridColumns = layout.matchGridColumns,
        )
    }

    if (layout.matchGridColumns > 1) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(layout.matchGridColumns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = layout.horizontalPadding - 16.dp,
                end = layout.horizontalPadding - 16.dp,
                top = 12.dp,
                bottom = 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item(key = "all_games_telemetry", span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SwissTelemetryStrip(
                        metrics = listOf(
                            stringResource(R.string.filter_all) to allItems.size.toString().padStart(2, '0'),
                            stringResource(R.string.filter_live) to liveCount.toString().padStart(2, '0'),
                            stringResource(R.string.filter_upcoming) to upcomingCount.toString().padStart(2, '0'),
                            stringResource(R.string.filter_final) to finalCount.toString().padStart(2, '0'),
                        ),
                        highlightIndex = if (liveCount > 0) 1 else 0,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            item(key = "all_games_controls", span = { GridItemSpan(maxLineSpan) }) {
                AllGamesSearchAndFilters(
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    activeFilter = activeFilter,
                    onFilterChange = onFilterChange,
                    activeMarket = activeMarket,
                    onMarketChange = onMarketChange,
                    marketCounts = marketCounts,
                    totalCount = allItems.size,
                    topLeaguesCount = topLeaguesCount,
                    liveCount = liveCount,
                    upcomingCount = upcomingCount,
                    finalCount = finalCount,
                    isPrefetchingPredictions = isPrefetchingPredictions,
                    scannedCount = scannedCount,
                    baseTotalCount = baseFilteredItems.size,
                )
            }

            if (filteredItems.isEmpty()) {
                item(key = "all_games_empty_filter", span = { GridItemSpan(maxLineSpan) }) {
                    EmptyFilterBanner(
                        isScanningMarket = activeMarket != null && isPrefetchingPredictions,
                        canScanMore = activeMarket != null && hasUnscannedItems && !isPrefetchingPredictions,
                        scannedCount = scannedCount,
                        totalCount = baseFilteredItems.size,
                        onScanMore = { onPrefetchMarket(baseFilteredItems.map { it.fixtureId }, true) },
                        onClear = {
                            onSearchQueryChange("")
                            onFilterChange(AllGamesFilter.ALL)
                            onMarketChange(null)
                        }
                    )
                }
            } else {
                gridItemsIndexed(
                    items = feedEntries,
                    key = { _, entry ->
                        when (entry) {
                            is AllGamesFeedEntry.Game -> entry.item.fixtureId
                            is AllGamesFeedEntry.NativeAd -> entry.slotKey
                        }
                    },
                    span = { _, entry ->
                        when (entry) {
                            is AllGamesFeedEntry.Game -> GridItemSpan(1)
                            is AllGamesFeedEntry.NativeAd -> GridItemSpan(maxLineSpan)
                        }
                    },
                    contentType = { _, entry ->
                        when (entry) {
                            is AllGamesFeedEntry.Game -> "daily_game_card"
                            is AllGamesFeedEntry.NativeAd -> "native_ad"
                        }
                    }
                ) { _, entry ->
                    when (entry) {
                        is AllGamesFeedEntry.Game -> {
                            val item = entry.item
                            DailyGameCard(
                                item = item,
                                predictionState = predictions[item.fixtureId] ?: GamePredictionState.Idle,
                                activeMarket = activeMarket,
                                isFavorite = item.fixtureId.toString() in favoriteIds,
                                isVisible = isVisible,
                                onRequestPrediction = { onRequestPrediction(item.fixtureId) },
                                onClick = { onMatchClick(item.fixtureId) },
                                onFavoriteClick = { onToggleFavorite(item) },
                            )
                        }
                        is AllGamesFeedEntry.NativeAd -> {
                            NativeAdItem(slotKey = entry.slotKey)
                        }
                    }
                }

                if (activeMarket != null && hasUnscannedItems && !isPrefetchingPredictions) {
                    item(key = "all_games_grid_scan_more", span = { GridItemSpan(maxLineSpan) }) {
                        ScanMorePredictionsFooter(
                            scannedCount = scannedCount,
                            totalCount = baseFilteredItems.size,
                            onScanMore = { onPrefetchMarket(baseFilteredItems.map { it.fixtureId }, true) }
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "all_games_telemetry") {
                SwissTelemetryStrip(
                    metrics = listOf(
                        stringResource(R.string.filter_all) to allItems.size.toString().padStart(2, '0'),
                        stringResource(R.string.filter_live) to liveCount.toString().padStart(2, '0'),
                        stringResource(R.string.filter_upcoming) to upcomingCount.toString().padStart(2, '0'),
                        stringResource(R.string.filter_final) to finalCount.toString().padStart(2, '0'),
                    ),
                    highlightIndex = if (liveCount > 0) 1 else 0,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            item(key = "all_games_controls") {
                AllGamesSearchAndFilters(
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    activeFilter = activeFilter,
                    onFilterChange = onFilterChange,
                    activeMarket = activeMarket,
                    onMarketChange = onMarketChange,
                    marketCounts = marketCounts,
                    totalCount = allItems.size,
                    topLeaguesCount = topLeaguesCount,
                    liveCount = liveCount,
                    upcomingCount = upcomingCount,
                    finalCount = finalCount,
                    isPrefetchingPredictions = isPrefetchingPredictions,
                    scannedCount = scannedCount,
                    baseTotalCount = baseFilteredItems.size,
                )
            }

            if (filteredItems.isEmpty()) {
                item(key = "all_games_empty_filter") {
                    EmptyFilterBanner(
                        isScanningMarket = activeMarket != null && isPrefetchingPredictions,
                        canScanMore = activeMarket != null && hasUnscannedItems && !isPrefetchingPredictions,
                        scannedCount = scannedCount,
                        totalCount = baseFilteredItems.size,
                        onScanMore = { onPrefetchMarket(baseFilteredItems.map { it.fixtureId }, true) },
                        onClear = {
                            onSearchQueryChange("")
                            onFilterChange(AllGamesFilter.ALL)
                            onMarketChange(null)
                        }
                    )
                }
            } else {
                itemsIndexed(
                    items = feedEntries,
                    key = { _, entry ->
                        when (entry) {
                            is AllGamesFeedEntry.Game -> entry.item.fixtureId
                            is AllGamesFeedEntry.NativeAd -> entry.slotKey
                        }
                    },
                    contentType = { _, entry ->
                        when (entry) {
                            is AllGamesFeedEntry.Game -> "daily_game_card"
                            is AllGamesFeedEntry.NativeAd -> "native_ad"
                        }
                    }
                ) { _, entry ->
                    when (entry) {
                        is AllGamesFeedEntry.Game -> {
                            val item = entry.item
                            DailyGameCard(
                                item = item,
                                predictionState = predictions[item.fixtureId] ?: GamePredictionState.Idle,
                                activeMarket = activeMarket,
                                isFavorite = item.fixtureId.toString() in favoriteIds,
                                isVisible = isVisible,
                                onRequestPrediction = { onRequestPrediction(item.fixtureId) },
                                onClick = { onMatchClick(item.fixtureId) },
                                onFavoriteClick = { onToggleFavorite(item) },
                            )
                        }
                        is AllGamesFeedEntry.NativeAd -> {
                            NativeAdItem(slotKey = entry.slotKey)
                        }
                    }
                }

                if (activeMarket != null && hasUnscannedItems && !isPrefetchingPredictions) {
                    item(key = "all_games_scan_more") {
                        ScanMorePredictionsFooter(
                            scannedCount = scannedCount,
                            totalCount = baseFilteredItems.size,
                            onScanMore = { onPrefetchMarket(baseFilteredItems.map { it.fixtureId }, true) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllGamesSearchAndFilters(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    activeFilter: AllGamesFilter,
    onFilterChange: (AllGamesFilter) -> Unit,
    activeMarket: PredictionMarket?,
    onMarketChange: (PredictionMarket?) -> Unit,
    marketCounts: Map<PredictionMarket, Int>,
    totalCount: Int,
    topLeaguesCount: Int,
    liveCount: Int,
    upcomingCount: Int,
    finalCount: Int,
    isPrefetchingPredictions: Boolean,
    scannedCount: Int,
    baseTotalCount: Int,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AllGamesSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                SwissFilterChip(
                    label = stringResource(R.string.filter_all),
                    count = totalCount,
                    selected = activeFilter == AllGamesFilter.ALL,
                    onClick = { onFilterChange(AllGamesFilter.ALL) }
                )
            }
            if (topLeaguesCount > 0) {
                item {
                    SwissFilterChip(
                        label = stringResource(R.string.filter_top_leagues),
                        count = topLeaguesCount,
                        selected = activeFilter == AllGamesFilter.TOP_LEAGUES,
                        onClick = { onFilterChange(AllGamesFilter.TOP_LEAGUES) }
                    )
                }
            }
            if (liveCount > 0) {
                item {
                    SwissFilterChip(
                        label = stringResource(R.string.filter_live),
                        count = liveCount,
                        selected = activeFilter == AllGamesFilter.LIVE,
                        onClick = { onFilterChange(AllGamesFilter.LIVE) }
                    )
                }
            }
            if (upcomingCount > 0) {
                item {
                    SwissFilterChip(
                        label = stringResource(R.string.filter_upcoming),
                        count = upcomingCount,
                        selected = activeFilter == AllGamesFilter.UPCOMING,
                        onClick = { onFilterChange(AllGamesFilter.UPCOMING) }
                    )
                }
            }
            if (finalCount > 0) {
                item {
                    SwissFilterChip(
                        label = stringResource(R.string.filter_final),
                        count = finalCount,
                        selected = activeFilter == AllGamesFilter.FINAL,
                        onClick = { onFilterChange(AllGamesFilter.FINAL) }
                    )
                }
            }
        }

        // Prediction Market Filters (Winner, Double Chance, Over, Under, Combo)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                SwissFilterChip(
                    label = stringResource(R.string.market_all),
                    selected = activeMarket == null,
                    onClick = { onMarketChange(null) }
                )
            }
            item {
                val count = marketCounts[PredictionMarket.WINNER]
                SwissFilterChip(
                    label = stringResource(R.string.market_winner),
                    count = count?.takeIf { it > 0 },
                    selected = activeMarket == PredictionMarket.WINNER,
                    onClick = {
                        onMarketChange(
                            if (activeMarket == PredictionMarket.WINNER) null else PredictionMarket.WINNER
                        )
                    }
                )
            }
            item {
                val count = marketCounts[PredictionMarket.DOUBLE_CHANCE]
                SwissFilterChip(
                    label = stringResource(R.string.market_double_chance),
                    count = count?.takeIf { it > 0 },
                    selected = activeMarket == PredictionMarket.DOUBLE_CHANCE,
                    onClick = {
                        onMarketChange(
                            if (activeMarket == PredictionMarket.DOUBLE_CHANCE) null else PredictionMarket.DOUBLE_CHANCE
                        )
                    }
                )
            }
            item {
                val count = marketCounts[PredictionMarket.OVER_UNDER]
                SwissFilterChip(
                    label = stringResource(R.string.market_over_under),
                    count = count?.takeIf { it > 0 },
                    selected = activeMarket == PredictionMarket.OVER_UNDER,
                    onClick = {
                        onMarketChange(
                            if (activeMarket == PredictionMarket.OVER_UNDER) null else PredictionMarket.OVER_UNDER
                        )
                    }
                )
            }
            item {
                val count = marketCounts[PredictionMarket.COMBO]
                SwissFilterChip(
                    label = stringResource(R.string.market_combo),
                    count = count?.takeIf { it > 0 },
                    selected = activeMarket == PredictionMarket.COMBO,
                    onClick = {
                        onMarketChange(
                            if (activeMarket == PredictionMarket.COMBO) null else PredictionMarket.COMBO
                        )
                    }
                )
            }
        }

        if (activeMarket != null && isPrefetchingPredictions) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianHairline)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LivePulseSquare(color = VoltLime)
                Text(
                    text = stringResource(
                        R.string.scanning_market_predictions,
                        scannedCount,
                        baseTotalCount
                    ).uppercase(Locale.getDefault()),
                    style = FultraMonoLabel.copy(fontSize = 10.sp),
                    color = SwissMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun AllGamesSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(ObsidianSurface)
            .border(1.dp, if (query.isNotEmpty()) VoltLime else ObsidianHairline)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = if (query.isNotEmpty()) VoltLime else SwissSubtle,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.all_games_search_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                    color = SwissSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = SwissWhite),
                cursorBrush = SolidColor(VoltLime),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = SwissMuted,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyFilterBanner(
    isScanningMarket: Boolean,
    canScanMore: Boolean,
    scannedCount: Int,
    totalCount: Int,
    onScanMore: () -> Unit,
    onClear: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isScanningMarket) {
                stringResource(R.string.scanning_market_predictions, scannedCount, totalCount)
            } else {
                stringResource(R.string.no_filter_matches)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = SwissMuted,
            textAlign = TextAlign.Center
        )
        if (!isScanningMarket) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (canScanMore) {
                    Button(
                        onClick = onScanMore,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, ObsidianHairlineStrong),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianSurface,
                            contentColor = SwissWhite
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.scan_more_predictions).uppercase(),
                            style = FultraMonoLabel,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Button(
                    onClick = onClear,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoltLime,
                        contentColor = OnVoltLime
                    )
                ) {
                    Text(
                        text = stringResource(R.string.clear_filter).uppercase(),
                        style = FultraMonoLabel,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ScanMorePredictionsFooter(
    scannedCount: Int,
    totalCount: Int,
    onScanMore: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .background(ObsidianSurface)
            .border(1.dp, ObsidianHairline)
            .clickable(onClick = onScanMore)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.scan_more_predictions).uppercase(),
            style = FultraMonoLabel.copy(fontWeight = FontWeight.Bold),
            color = VoltLime
        )
        Text(
            text = "$scannedCount / $totalCount",
            style = FultraMonoLabel,
            color = SwissMuted
        )
    }
}

@Composable
private fun DailyGameCard(
    item: DailyGameItem,
    predictionState: GamePredictionState,
    activeMarket: PredictionMarket?,
    isFavorite: Boolean,
    isVisible: Boolean,
    onRequestPrediction: () -> Unit,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    // Debounced lazy prediction fetch: skips items flung past during fast scroll
    LaunchedEffect(item.fixtureId, isVisible) {
        if (isVisible && predictionState is GamePredictionState.Idle) {
            delay(180L)
            onRequestPrediction()
        }
    }

    val displayedPick = remember(predictionState, activeMarket) {
        val summary = (predictionState as? GamePredictionState.Loaded)?.summary ?: return@remember null
        if (activeMarket == PredictionMarket.OVER_UNDER) {
            summary.underOver ?: summary.pickText
        } else {
            summary.pickText
        }
    }
    val pickOutcome = remember(item, displayedPick) {
        DailyGamesMapper.evaluatePickOutcome(item, displayedPick)
    }

    val edgeColor = when {
        item.isLive -> VoltLime
        pickOutcome == PickOutcome.WON -> VoltLime
        pickOutcome == PickOutcome.LOST -> SignalNegative
        item.isTopLeague -> ObsidianHairlineStrong
        else -> ObsidianHairline
    }
    val leagueLabel = remember(item.leagueCountry, item.leagueName) {
        if (item.leagueCountry.isNotBlank() &&
            !item.leagueName.contains(item.leagueCountry, ignoreCase = true)
        ) {
            "${item.leagueCountry} · ${item.leagueName}"
        } else {
            item.leagueName
        }
    }
    val homeDetails = remember(item.homeLogo, item.homeTeam) {
        TeamDetails(item.homeLogo, item.homeTeam)
    }
    val awayDetails = remember(item.awayLogo, item.awayTeam) {
        TeamDetails(item.awayLogo, item.awayTeam)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clickable(
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = VoltLime.copy(alpha = 0.12f))
            ),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, if (item.isLive) VoltLime.copy(alpha = 0.55f) else ObsidianHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        color = edgeColor,
                        topLeft = Offset.Zero,
                        size = Size(3.dp.toPx(), size.height)
                    )
                }
                .padding(start = 3.dp)
        ) {
            // League Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurfaceHigh)
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    AsyncImage(
                        model = item.leagueLogo,
                        contentDescription = stringResource(R.string.league_logo),
                        modifier = Modifier.size(18.dp),
                        contentScale = ContentScale.Fit,
                        placeholder = painterResource(R.drawable.placeholder)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = leagueLabel.uppercase(Locale.getDefault()),
                        style = FultraMonoLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = SwissMuted,
                        modifier = Modifier.weight(1f)
                    )
                }

                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFavoriteClick()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(
                            if (isFavorite) R.string.remove_from_favorites_action else R.string.add_to_favorites
                        ),
                        tint = if (isFavorite) VoltLime else SwissSubtle,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)

            // Teams & Score/Time Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                EnhancedTeamInfo(
                    teamDetails = homeDetails,
                    alignment = Alignment.Start,
                    modifier = Modifier.weight(1f)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .weight(0.75f)
                ) {
                    val displayScore = item.formattedScore
                    Box(
                        modifier = Modifier
                            .background(ObsidianVoid)
                            .border(1.dp, if (item.isLive) VoltLime else ObsidianHairline)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        val scoreColor = when {
                            item.isLive -> VoltLime
                            pickOutcome == PickOutcome.WON -> VoltLime
                            pickOutcome == PickOutcome.LOST -> SignalNegative
                            else -> SwissWhite
                        }
                        Text(
                            text = displayScore ?: item.kickoffTime,
                            style = if (displayScore != null) {
                                FultraMonoValue.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            } else {
                                FultraMonoValue
                            },
                            color = scoreColor,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (item.isLive) {
                            LivePulseSquare(color = VoltLime)
                        }
                        val statusText = if (item.isLive && item.elapsed != null && item.statusShort != "HT") {
                            "${item.elapsed}'"
                        } else {
                            stringResource(matchStatusLabel(item.statusShort)).uppercase(Locale.getDefault())
                        }
                        Text(
                            text = statusText,
                            style = FultraMonoLabel.copy(fontSize = 9.sp),
                            color = if (item.isLive) VoltLime else SwissSubtle,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                EnhancedTeamInfo(
                    teamDetails = awayDetails,
                    alignment = Alignment.End,
                    modifier = Modifier.weight(1f)
                )
            }

            // Prediction Footer
            DailyPredictionFooter(
                predictionState = predictionState,
                activeMarket = activeMarket,
                pickOutcome = pickOutcome,
            )
        }
    }
}

@Composable
private fun DailyPredictionFooter(
    predictionState: GamePredictionState,
    activeMarket: PredictionMarket?,
    pickOutcome: PickOutcome = PickOutcome.PENDING,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianVoid.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.outlook_label),
                        style = FultraMonoLabel,
                        color = SwissSubtle
                    )
                    when (predictionState) {
                        is GamePredictionState.Loaded -> {
                            val summary = predictionState.summary
                            val displayedPick = if (activeMarket == PredictionMarket.OVER_UNDER) {
                                summary.underOver ?: summary.pickText
                            } else {
                                summary.pickText
                            }
                            val pickTint = when (pickOutcome) {
                                PickOutcome.LOST -> SignalNegative
                                else -> VoltLime
                            }
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(pickTint)
                            )
                            Text(
                                text = displayedPick.uppercase(Locale.getDefault()),
                                style = FultraMonoLabel.copy(fontWeight = FontWeight.Bold),
                                color = pickTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (pickOutcome == PickOutcome.WON) {
                                Box(
                                    modifier = Modifier
                                        .background(VoltLimeSurface)
                                        .border(1.dp, VoltLimeBorder)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.pick_status_won),
                                        style = FultraMonoLabel.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = VoltLime,
                                        maxLines = 1
                                    )
                                }
                            }
                            val uo = summary.underOver
                            if (activeMarket != PredictionMarket.OVER_UNDER &&
                                !uo.isNullOrBlank() &&
                                !displayedPick.contains(uo, ignoreCase = true)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(ObsidianSurface)
                                        .border(1.dp, ObsidianHairline)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = uo,
                                        style = FultraMonoLabel.copy(fontSize = 9.sp),
                                        color = SwissMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        is GamePredictionState.Idle,
                        is GamePredictionState.Loading -> {
                            Text(
                                text = stringResource(R.string.prediction_loading).uppercase(Locale.getDefault()),
                                style = FultraMonoLabel,
                                color = SwissSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        is GamePredictionState.Unavailable -> {
                            Text(
                                text = stringResource(R.string.prediction_pending).uppercase(Locale.getDefault()),
                                style = FultraMonoLabel,
                                color = SwissSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.inspect_match_cta).uppercase(),
                        style = FultraMonoLabel.copy(fontSize = 9.sp),
                        color = SwissMuted
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = SwissMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (predictionState is GamePredictionState.Loaded && predictionState.summary.hasProbabilities) {
                ProbabilitySplitBar(summary = predictionState.summary)
            }
        }
    }
}

@Composable
private fun ProbabilitySplitBar(summary: GamePredictionSummary) {
    val total = (summary.homePercent + summary.drawPercent + summary.awayPercent).coerceAtLeast(1)
    val homeWeight = summary.homePercent.toFloat() / total
    val drawWeight = summary.drawPercent.toFloat() / total
    val awayWeight = summary.awayPercent.toFloat() / total

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(ObsidianHairline),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (homeWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(homeWeight)
                        .fillMaxHeight()
                        .background(VoltLime)
                )
            }
            if (drawWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(drawWeight)
                        .fillMaxHeight()
                        .background(SwissSubtle)
                )
            }
            if (awayWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(awayWeight)
                        .fillMaxHeight()
                        .background(SwissMuted)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "H ${summary.homePercent}%",
                style = FultraMonoLabel.copy(fontSize = 9.sp),
                color = if (summary.homePercent >= summary.awayPercent && summary.homePercent >= summary.drawPercent) VoltLime else SwissMuted
            )
            Text(
                text = "D ${summary.drawPercent}%",
                style = FultraMonoLabel.copy(fontSize = 9.sp),
                color = SwissSubtle
            )
            Text(
                text = "A ${summary.awayPercent}%",
                style = FultraMonoLabel.copy(fontSize = 9.sp),
                color = if (summary.awayPercent > summary.homePercent && summary.awayPercent >= summary.drawPercent) VoltLime else SwissMuted
            )
        }
    }
}
