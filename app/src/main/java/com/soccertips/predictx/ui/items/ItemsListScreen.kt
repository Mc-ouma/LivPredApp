package com.soccertips.predictx.ui.items

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.soccertips.predictx.Menu
import com.soccertips.predictx.R
import com.soccertips.predictx.admob.CollapsibleBannerAdView
import com.soccertips.predictx.admob.NativeAdItem
import com.soccertips.predictx.admob.findActivity
import com.soccertips.predictx.data.model.Category
import com.soccertips.predictx.data.model.ServerResponse
import com.soccertips.predictx.navigation.Routes
import com.soccertips.predictx.ui.UiState
import com.soccertips.predictx.ui.components.DateUtils
import com.soccertips.predictx.ui.components.ErrorMessage
import com.soccertips.predictx.ui.components.MatchesSkeletonList
import com.soccertips.predictx.ui.components.PagerSettledHaptics
import com.soccertips.predictx.ui.components.SwissFilterChip
import com.soccertips.predictx.ui.components.SwissPagerIndicatorRail
import com.soccertips.predictx.ui.components.SwissTelemetryStrip
import com.soccertips.predictx.ui.components.swissPagerPageTransition
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeBorder
import com.soccertips.predictx.ui.theme.VoltLimeSurface
import com.soccertips.predictx.util.BrandCopySanitizer
import com.soccertips.predictx.viewmodel.ItemsListViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch
import timber.log.Timber

private enum class MatchListFilter { ALL, LIVE, UPCOMING, FINAL }

private val LIVE_STATUSES = setOf("1H", "2H", "HT", "ET", "P", "LIVE")
private val FINISHED_STATUSES = setOf("FT", "AET", "PEN")
private val DATE_PILL_FORMATTER = DateTimeFormatter.ofPattern("dd MMM")

private fun ServerResponse.isLiveMatch(): Boolean =
    mStatus?.uppercase() in LIVE_STATUSES

private fun ServerResponse.isFinishedMatch(): Boolean =
    mStatus?.uppercase() in FINISHED_STATUSES

private fun ServerResponse.isUpcomingMatch(): Boolean =
    !isLiveMatch() && !isFinishedMatch()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsListScreen(
    navController: NavController,
    categoryId: String,
    categories: List<Category>,
    viewModel: ItemsListViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val category =
        remember(categoryId) { categories.find { it.url == categoryId } } ?: categories.first()
    val cleanCategoryTitle = remember(category.name) {
        BrandCopySanitizer.sanitizeCategoryName(category.name)
    }

    val activity = context.findActivity()
    val sharedPrefs = activity?.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    val pendingNavigationDate = sharedPrefs?.getString("pending_navigation_date", null)

    val today = LocalDate.now()
    val pastDays = 5
    val todayPageIndex = pastDays

    val tomorrowHasItems by viewModel.tomorrowHasItems.collectAsStateWithLifecycle()
    val pageCount = todayPageIndex + 1 + (if (tomorrowHasItems) 1 else 0)

    fun pageToDate(page: Int): LocalDate = today.minusDays((todayPageIndex - page).toLong())

    val initialPage = if (!pendingNavigationDate.isNullOrEmpty()) {
        try {
            val parsedDate = LocalDate.parse(pendingNavigationDate)
            sharedPrefs.edit().remove("pending_navigation_date").apply()
            val daysFromToday = ChronoUnit.DAYS.between(today, parsedDate).toInt()
            (todayPageIndex + daysFromToday).coerceIn(0, pageCount - 1)
        } catch (e: Exception) {
            Timber.w("Failed to parse pending navigation date: $pendingNavigationDate")
            todayPageIndex
        }
    } else {
        todayPageIndex
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { pageCount }
    )

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(MatchListFilter.ALL) }

    LaunchedEffect(category) {
        viewModel.checkTomorrowItems(category.url)
    }

    val selectedDate = pageToDate(pagerState.currentPage)
    val dateStates by viewModel.dateUiStates.collectAsStateWithLifecycle()
    val refreshingDates by viewModel.refreshingDates.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val selectedDateState = dateStates[selectedDate]
    val showBanner = selectedDateState is UiState.Success && selectedDateState.data.isNotEmpty()
    val formattedDate = DateUtils.formatRelativeDate(context, selectedDate.toString())
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    LaunchedEffect(category, pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            viewModel.fetchItems(category.url, pageToDate(page))
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val navigateBack: () -> Unit = { navController.popBackStack() }

    BackHandler { navigateBack() }

    PagerSettledHaptics(pagerState)

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = ObsidianVoid,
        topBar = {
            Column(modifier = Modifier.background(ObsidianVoid)) {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = cleanCategoryTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SwissWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                val canSwipeLeft = pagerState.currentPage > 0
                                val canSwipeRight = pagerState.currentPage < pageCount - 1
                                IconButton(
                                    onClick = {
                                        if (canSwipeLeft) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                            }
                                        }
                                    },
                                    enabled = canSwipeLeft,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous Day",
                                        tint = if (canSwipeLeft) SwissMuted else ObsidianHairline,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = formattedDate.uppercase(),
                                    style = FultraMonoLabel,
                                    color = VoltLime
                                )
                                IconButton(
                                    onClick = {
                                        if (canSwipeRight) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                            }
                                        }
                                    },
                                    enabled = canSwipeRight,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next Day",
                                        tint = if (canSwipeRight) SwissMuted else ObsidianHairline,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = navigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = SwissWhite
                            )
                        }
                    },
                    actions = {
                        Menu(
                            onNavigateToSubscription = {
                                navController.navigate(Routes.Subscription.route)
                            }
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianVoid,
                        scrolledContainerColor = ObsidianVoid
                    ),
                    scrollBehavior = scrollBehavior,
                )

                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)

                DateSelectorRow(
                    pagerState = pagerState,
                    pageCount = pageCount,
                    pageToDate = ::pageToDate,
                    onDateSelected = { targetPage ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(targetPage)
                        }
                    }
                )

                SwissPagerIndicatorRail(
                    pagerState = pagerState,
                    pageCount = pageCount,
                    height = 2.dp,
                    trackColor = ObsidianHairline,
                    indicatorColor = VoltLime
                )
            }
        },
        bottomBar = {
            if (showBanner) {
                CollapsibleBannerAdView(
                    onUpgradeClick = { navController.navigate(Routes.Subscription.route) }
                )
            }
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(ObsidianVoid),
        ) { page ->
            val pageDate = pageToDate(page)
            val pageUiState: UiState<List<ServerResponse>> =
                dateStates[pageDate] ?: UiState.Loading

            PullToRefreshBox(
                isRefreshing = pageDate in refreshingDates,
                onRefresh = { viewModel.retryItems(category.url, pageDate) },
                modifier = Modifier
                    .fillMaxSize()
                    .swissPagerPageTransition(pagerState, page, minAlpha = 0.65f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (pageUiState) {
                        is UiState.Loading -> {
                            MatchesSkeletonList()
                        }

                        is UiState.Error -> {
                            ErrorMessage(
                                message = stringResource(R.string.failed_to_fetch_games_please_try_again_later),
                                onRetry = { viewModel.retryItems(category.url, pageDate) },
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }

                        is UiState.Success -> {
                            val allItems = pageUiState.data
                            if (allItems.isEmpty()) {
                                ErrorMessage(
                                    message = stringResource(R.string.no_games_found_for_the_selected_date),
                                    onRetry = { viewModel.retryItems(category.url, pageDate) },
                                    isError = false,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            } else {
                                val liveCount = remember(allItems) { allItems.count { it.isLiveMatch() } }
                                val upcomingCount = remember(allItems) { allItems.count { it.isUpcomingMatch() } }
                                val finalCount = remember(allItems) { allItems.count { it.isFinishedMatch() } }

                                val filteredItems = remember(allItems, searchQuery, activeFilter) {
                                    val query = searchQuery.trim().lowercase()
                                    allItems.filter { item ->
                                        val matchesFilter = when (activeFilter) {
                                            MatchListFilter.ALL -> true
                                            MatchListFilter.LIVE -> item.isLiveMatch()
                                            MatchListFilter.UPCOMING -> item.isUpcomingMatch()
                                            MatchListFilter.FINAL -> item.isFinishedMatch()
                                        }
                                        val matchesQuery = query.isEmpty() ||
                                            (item.homeTeam?.lowercase()?.contains(query) == true) ||
                                            (item.awayTeam?.lowercase()?.contains(query) == true) ||
                                            (item.league?.lowercase()?.contains(query) == true)
                                        matchesFilter && matchesQuery
                                    }
                                }

                                val showNativeAd = filteredItems.size >= 6 && searchQuery.isBlank()
                                val layout = com.soccertips.predictx.ui.theme.LocalFultraLayout.current

                                if (layout.matchGridColumns > 1) {
                                    // Adaptive multi-column match grid for unfolded foldables, tablets & Android XR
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
                                        item(key = "telemetry_strip", span = { GridItemSpan(maxLineSpan) }) {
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

                                        item(key = "search_and_filters", span = { GridItemSpan(maxLineSpan) }) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                SwissSearchBar(
                                                    query = searchQuery,
                                                    onQueryChange = { searchQuery = it },
                                                    modifier = Modifier.padding(horizontal = 16.dp)
                                                )
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    item {
                                                        SwissFilterChip(
                                                            label = stringResource(R.string.filter_all),
                                                            count = allItems.size,
                                                            selected = activeFilter == MatchListFilter.ALL,
                                                            onClick = { activeFilter = MatchListFilter.ALL }
                                                        )
                                                    }
                                                    if (liveCount > 0) {
                                                        item {
                                                            SwissFilterChip(
                                                                label = stringResource(R.string.filter_live),
                                                                count = liveCount,
                                                                selected = activeFilter == MatchListFilter.LIVE,
                                                                onClick = { activeFilter = MatchListFilter.LIVE }
                                                            )
                                                        }
                                                    }
                                                    if (upcomingCount > 0) {
                                                        item {
                                                            SwissFilterChip(
                                                                label = stringResource(R.string.filter_upcoming),
                                                                count = upcomingCount,
                                                                selected = activeFilter == MatchListFilter.UPCOMING,
                                                                onClick = { activeFilter = MatchListFilter.UPCOMING }
                                                            )
                                                        }
                                                    }
                                                    if (finalCount > 0) {
                                                        item {
                                                            SwissFilterChip(
                                                                label = stringResource(R.string.filter_final),
                                                                count = finalCount,
                                                                selected = activeFilter == MatchListFilter.FINAL,
                                                                onClick = { activeFilter = MatchListFilter.FINAL }
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                            }
                                        }

                                        if (filteredItems.isEmpty()) {
                                            item(key = "empty_filter", span = { GridItemSpan(maxLineSpan) }) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 24.dp, vertical = 48.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.no_filter_matches),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = SwissMuted,
                                                        textAlign = TextAlign.Center
                                                    )
                                                    Spacer(modifier = Modifier.height(14.dp))
                                                    Button(
                                                        onClick = {
                                                            searchQuery = ""
                                                            activeFilter = MatchListFilter.ALL
                                                        },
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
                                        } else {
                                            gridItemsIndexed(
                                                items = filteredItems,
                                                key = { index, item ->
                                                    item.fixtureId?.takeIf { it.isNotBlank() }
                                                        ?: "${item.homeTeam}_${item.awayTeam}_$index"
                                                },
                                                contentType = { _, _ -> "match_card" }
                                            ) { _, item ->
                                                val isFavorite = item.fixtureId in favoriteIds
                                                ItemCard(
                                                    item = item,
                                                    isFavorite = isFavorite,
                                                    onClick = {
                                                        val fixtureRoute = Routes.FixtureDetails.createRoute(
                                                            item.fixtureId ?: ""
                                                        )
                                                        navController.navigate(fixtureRoute)
                                                    },
                                                    onFavoriteClick = { viewModel.toggleFavorite(it) }
                                                )
                                            }

                                            if (showNativeAd) {
                                                item(key = "grid_native_ad", span = { GridItemSpan(maxLineSpan) }) {
                                                    NativeAdItem()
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
                                    // Matchday telemetry ribbon
                                    item(key = "telemetry_strip") {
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

                                    // Inline search & status filter controls
                                    item(key = "search_and_filters") {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            SwissSearchBar(
                                                query = searchQuery,
                                                onQueryChange = { searchQuery = it },
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                item {
                                                    SwissFilterChip(
                                                        label = stringResource(R.string.filter_all),
                                                        count = allItems.size,
                                                        selected = activeFilter == MatchListFilter.ALL,
                                                        onClick = { activeFilter = MatchListFilter.ALL }
                                                    )
                                                }
                                                if (liveCount > 0) {
                                                    item {
                                                        SwissFilterChip(
                                                            label = stringResource(R.string.filter_live),
                                                            count = liveCount,
                                                            selected = activeFilter == MatchListFilter.LIVE,
                                                            onClick = { activeFilter = MatchListFilter.LIVE }
                                                        )
                                                    }
                                                }
                                                if (upcomingCount > 0) {
                                                    item {
                                                        SwissFilterChip(
                                                            label = stringResource(R.string.filter_upcoming),
                                                            count = upcomingCount,
                                                            selected = activeFilter == MatchListFilter.UPCOMING,
                                                            onClick = { activeFilter = MatchListFilter.UPCOMING }
                                                        )
                                                    }
                                                }
                                                if (finalCount > 0) {
                                                    item {
                                                        SwissFilterChip(
                                                            label = stringResource(R.string.filter_final),
                                                            count = finalCount,
                                                            selected = activeFilter == MatchListFilter.FINAL,
                                                            onClick = { activeFilter = MatchListFilter.FINAL }
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                    }

                                    if (filteredItems.isEmpty()) {
                                        item(key = "empty_filter") {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.no_filter_matches),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = SwissMuted,
                                                    textAlign = TextAlign.Center
                                                )
                                                Spacer(modifier = Modifier.height(14.dp))
                                                Button(
                                                    onClick = {
                                                        searchQuery = ""
                                                        activeFilter = MatchListFilter.ALL
                                                    },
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
                                    } else {
                                        itemsIndexed(
                                            items = filteredItems,
                                            key = { index, item ->
                                                item.fixtureId?.takeIf { it.isNotBlank() }
                                                    ?: "${item.homeTeam}_${item.awayTeam}_$index"
                                            },
                                            contentType = { _, _ -> "match_card" }
                                        ) { index, item ->
                                            val isFavorite = item.fixtureId in favoriteIds
                                            ItemCard(
                                                item = item,
                                                isFavorite = isFavorite,
                                                onClick = {
                                                    val fixtureRoute = Routes.FixtureDetails.createRoute(
                                                        item.fixtureId ?: ""
                                                    )
                                                    navController.navigate(fixtureRoute)
                                                },
                                                onFavoriteClick = { viewModel.toggleFavorite(it) }
                                            )

                                            if (showNativeAd && (index == 4 || (index > 4 && (index - 4) % 8 == 0))) {
                                                NativeAdItem()
                                            }
                                        }
                                    }
                                }
                                }
                            }
                        }

                        is UiState.Empty -> {
                            ErrorMessage(
                                message = stringResource(R.string.no_games_found_for_the_selected_date),
                                isError = false,
                                onRetry = { viewModel.retryItems(category.url, pageDate) },
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }

                        is UiState.ShowSnackbar -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun SwissSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(ObsidianSurface)
            .border(1.dp, if (query.isNotEmpty()) VoltLimeBorder else ObsidianHairline)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = if (query.isNotEmpty()) VoltLime else SwissSubtle,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_matches_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                    color = SwissSubtle
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = SwissWhite),
                cursorBrush = SolidColor(VoltLime),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.clear_filter),
                tint = SwissMuted,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}

@Composable
private fun DateSelectorRow(
    pagerState: PagerState,
    pageCount: Int,
    pageToDate: (Int) -> LocalDate,
    onDateSelected: (Int) -> Unit
) {
    val lazyListState = rememberLazyListState()
    val today = remember { LocalDate.now() }

    LaunchedEffect(pagerState.currentPage) {
        lazyListState.animateScrollToItem(
            index = pagerState.currentPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
            scrollOffset = -120
        )
    }

    LazyRow(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianVoid)
            .padding(vertical = 10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(count = pageCount, key = { page -> page }) { page ->
            val date = pageToDate(page)
            val pageOffset = kotlin.math.abs(
                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            ).coerceIn(0f, 1f)
            val activeFraction = 1f - pageOffset
            val isSelected = pagerState.currentPage == page
            val isToday = date == today

            val baseContainer = if (isToday) VoltLimeSurface else ObsidianSurface
            val containerColor = androidx.compose.ui.graphics.lerp(
                baseContainer,
                VoltLime,
                if (activeFraction > 0.5f) (activeFraction - 0.5f) * 2f else 0f
            )
            val baseContent = if (isToday) VoltLime else SwissMuted
            val contentColor = androidx.compose.ui.graphics.lerp(
                baseContent,
                OnVoltLime,
                if (activeFraction > 0.5f) (activeFraction - 0.5f) * 2f else 0f
            )
            val borderColor = when {
                isSelected -> VoltLime
                isToday -> VoltLimeBorder
                else -> ObsidianHairline
            }

            val dayLabel = when (date) {
                today -> stringResource(R.string.today)
                today.minusDays(1) -> stringResource(R.string.yesterday)
                today.plusDays(1) -> stringResource(R.string.tomorrow)
                else -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, LocalLocale.current.platformLocale)
            }.uppercase()

            val dateText = date.format(DATE_PILL_FORMATTER).uppercase()

            Surface(
                onClick = { onDateSelected(page) },
                shape = MaterialTheme.shapes.small,
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.height(44.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = dayLabel,
                        style = FultraMonoLabel.copy(
                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = contentColor
                    )
                    Text(
                        text = dateText,
                        style = FultraMonoLabel.copy(fontSize = 9.sp),
                        color = if (isSelected) OnVoltLime.copy(alpha = 0.8f) else SwissSubtle
                    )
                }
            }
        }
    }
}
