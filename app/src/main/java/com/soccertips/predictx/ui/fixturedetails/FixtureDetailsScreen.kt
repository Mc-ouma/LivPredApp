package com.soccertips.predictx.ui.fixturedetails

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.soccertips.predictx.Menu
import com.soccertips.predictx.R
import com.soccertips.predictx.data.model.ResponseData
import com.soccertips.predictx.data.model.Team
import com.soccertips.predictx.navigation.Routes
import com.soccertips.predictx.ui.FixtureDetailsUiState
import com.soccertips.predictx.ui.UiState
import com.soccertips.predictx.ui.components.PagerSettledHaptics
import com.soccertips.predictx.ui.components.SwissScrollableSwipeTabs
import com.soccertips.predictx.ui.components.swissPagerPageTransition
import androidx.activity.compose.BackHandler
import com.soccertips.predictx.admob.BannerAdView
import com.soccertips.predictx.viewmodel.FixtureDetailsViewModel
import com.soccertips.predictx.viewmodel.SharedViewModel
import kotlinx.coroutines.launch
import timber.log.Timber

enum class FixtureDetailsScreenPage(val titleResId: Int) {
    MATCH_DETAILS(R.string.match_details),
    STATISTICS(R.string.statistics),
    HEAD_TO_HEAD(R.string.head_to_head),
    LINEUPS(R.string.lineups),
    STANDINGS(R.string.standings),
    SUMMARY(R.string.summary),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FixtureDetailsScreen(
    navController: NavController,
    fixtureId: String,
    sharedViewModel: SharedViewModel =
        hiltViewModel(LocalContext.current as ViewModelStoreOwner),
    viewModel: FixtureDetailsViewModel = hiltViewModel(),
    pages: List<FixtureDetailsScreenPage> = FixtureDetailsScreenPage.entries,
    context: Context = LocalContext.current,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val formState by sharedViewModel.fixturesState.collectAsStateWithLifecycle()

    val onBackNavigate: () -> Unit = {
        navController.popBackStack()
    }

    BackHandler(onBack = onBackNavigate)

    // Track if initial data fetch has been performed
    var hasInitialFetch by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(fixtureId) {
        if (!hasInitialFetch) {
            Timber.d("Initial data fetch for fixture: $fixtureId")
            viewModel.fetchFixtureDetails(fixtureId, context)
            hasInitialFetch = true
        }
    }

    // Process fixture details when they become available
    LaunchedEffect(uiState) {
        when (uiState) {
            is FixtureDetailsUiState.Success -> {
                val fixtureDetails = (uiState as FixtureDetailsUiState.Success).fixtureDetails
                val season = fixtureDetails.league.season.toString()
                val homeTeamId = fixtureDetails.teams.home.id.toString()
                val awayTeamId = fixtureDetails.teams.away.id.toString()
                val leagueId = fixtureDetails.league.id.toString()
                val last = "10"

                // Parallelize independent data fetching for performance
                viewModel.fetchFormAndPredictions(fixtureId, context)
                sharedViewModel.fetchStandings(leagueId, season)
                sharedViewModel.fetchFixtures(season, homeTeamId, awayTeamId, last)

                // Fetch additional data needed for initial view
                viewModel.fetchFixtureStats(fixtureId, homeTeamId, awayTeamId, context)
            }

            is FixtureDetailsUiState.Loading -> {
                Timber.d("Loading fixture details...")
            }

            is FixtureDetailsUiState.Error -> {
                Timber.e(
                    "Error loading fixture details: ${(uiState as FixtureDetailsUiState.Error).message}"
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = com.soccertips.predictx.ui.theme.ObsidianVoid,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        val fixtureDetails =
                            (uiState as? FixtureDetailsUiState.Success)?.fixtureDetails
                        if (fixtureDetails != null) {
                            Text(
                                text = fixtureDetails.league.name.uppercase(),
                                style = com.soccertips.predictx.ui.theme.FultraMonoLabel,
                                color = com.soccertips.predictx.ui.theme.SwissMuted,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackNavigate) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = com.soccertips.predictx.ui.theme.SwissWhite
                            )
                        }
                    },
                    actions = {
                        Menu(
                            onNavigateToSubscription = {
                                navController.navigate(com.soccertips.predictx.navigation.Routes.Subscription.route)
                            },
                            onNavigateToAbout = {
                                navController.navigate(com.soccertips.predictx.navigation.Routes.About.route)
                            }
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = com.soccertips.predictx.ui.theme.ObsidianVoid,
                        scrolledContainerColor = com.soccertips.predictx.ui.theme.ObsidianVoid
                    )
                )
                androidx.compose.material3.HorizontalDivider(
                    thickness = 1.dp,
                    color = com.soccertips.predictx.ui.theme.ObsidianHairline
                )
            }
        },
        bottomBar = {
            if (uiState is FixtureDetailsUiState.Success) {
                BannerAdView(
                    onUpgradeClick = { navController.navigate(Routes.Subscription.route) }
                )
            }
        }
    ) { paddingValues ->
        when (uiState) {
            is FixtureDetailsUiState.Loading -> LoadingScreen(paddingValues)
            is FixtureDetailsUiState.Success -> {
                val fixtureDetails = (uiState as FixtureDetailsUiState.Success).fixtureDetails
                DataScreen(
                    paddingValues = paddingValues,
                    showFixtureScore = true,
                    viewModel = viewModel,
                    sharedViewModel = sharedViewModel,
                    pages = pages,
                    formState = formState,
                    fixtureDetails = fixtureDetails,
                    navController = navController
                )
            }

            is FixtureDetailsUiState.Error ->
                ErrorScreen(
                    paddingValues = paddingValues,
                    message =
                        "An error occurred. Please check your internet connection or try again later.",
                    onRetry = { viewModel.fetchFixtureDetails(fixtureId, context) }
                )
        }

    }

    // Cleanup resources when leaving the screen
    DisposableEffect(Unit) {
        onDispose {
            Timber.d("Cleaning up FixtureDetailsScreen resources")
            // Add any cleanup logic needed
        }
    }
}

@Composable
fun FixtureTopBarContent(showFixtureScore: Boolean, fixtureDetails: ResponseData) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        AnimatedVisibility(visible = !showFixtureScore, enter = fadeIn(), exit = fadeOut()) {
            Box(modifier = Modifier.size(24.dp)) {
                Image(
                    painter =
                        rememberAsyncImagePainter(
                            ImageRequest.Builder(LocalContext.current)
                                .data(fixtureDetails.teams.home.logo)
                                .size(96, 96)
                                .precision(coil.size.Precision.INEXACT)
                                .crossfade(true)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .build()
                        ),
                    contentDescription = "Home Logo",
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        AnimatedVisibility(visible = !showFixtureScore, enter = fadeIn(), exit = fadeOut()) {
            Text(
                text = fixtureDetails.goals.let { goals -> "${goals.home} - ${goals.away}" },
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        AnimatedVisibility(visible = !showFixtureScore, enter = fadeIn(), exit = fadeOut()) {
            Box(modifier = Modifier.size(24.dp)) {
                Image(
                    painter =
                        rememberAsyncImagePainter(
                            ImageRequest.Builder(LocalContext.current)
                                .data(fixtureDetails.teams.away.logo)
                                .size(96, 96)
                                .precision(coil.size.Precision.INEXACT)
                                .crossfade(true)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .build()
                        ),
                    contentDescription = "Away Logo",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun FixtureDetailsTabs(
    modifier: Modifier = Modifier,
    pages: List<FixtureDetailsScreenPage> = FixtureDetailsScreenPage.entries,
    fixtureDetails: ResponseData,
    viewModel: FixtureDetailsViewModel,
    sharedViewModel: SharedViewModel,
    formState: UiState<List<SharedViewModel.FixtureWithType>>,
    navController: NavController,
    context: Context = LocalContext.current,
    pagerState: PagerState = rememberPagerState(pageCount = { pages.size }),
    carouselPagerState: PagerState = rememberPagerState(pageCount = { 4 }),
) {
    val fixtureId = fixtureDetails.fixture.id.toString()
    val homeTeamId = fixtureDetails.teams.home.id.toString()
    val awayTeamId = fixtureDetails.teams.away.id.toString()
    val season = fixtureDetails.league.season.toString()
    val leagueId = fixtureDetails.league.id.toString()
    val titles = pages.map { stringResource(id = it.titleResId) }

    // Fetch tab data when user settles on a tab (prevents wasted calls & jank during fast swipes)
    LaunchedEffect(pagerState, fixtureId) {
        androidx.compose.runtime.snapshotFlow { pagerState.settledPage }
            .collect { pageIndex ->
                when (pages[pageIndex]) {
                    FixtureDetailsScreenPage.STATISTICS -> {
                        viewModel.fetchFixtureStats(fixtureId, homeTeamId, awayTeamId, context)
                    }

                    FixtureDetailsScreenPage.HEAD_TO_HEAD -> {
                        viewModel.fetchHeadToHead(homeTeamId, awayTeamId, context)
                    }

                    FixtureDetailsScreenPage.LINEUPS -> {
                        viewModel.fetchLineups(fixtureId, context)
                    }

                    FixtureDetailsScreenPage.SUMMARY -> {
                        viewModel.fetchFixtureEvents(fixtureId, context)
                    }

                    else -> Unit
                }
            }
    }

    PagerSettledHaptics(pagerState)

    Column(modifier = modifier) {
        SwissScrollableSwipeTabs(
            titles = titles,
            pagerState = pagerState,
            showIndexNumbers = true
        )

        // Smooth HorizontalPager with 1-page prefetch and flat editorial alpha transition
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            userScrollEnabled = true,
            beyondViewportPageCount = 1,
            key = { pages[it].name }
        ) { pageIndex ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .swissPagerPageTransition(pagerState, pageIndex)
            ) {
                when (pages[pageIndex]) {
                    FixtureDetailsScreenPage.MATCH_DETAILS -> {
                        val predictionsState by viewModel.predictionsState.collectAsStateWithLifecycle()
                        FixtureMatchDetailsTab(
                            formState = formState,
                            fixturePredictionsState = predictionsState,
                            fixtureDetails = fixtureDetails,
                            navController = navController,
                            carouselPagerState = carouselPagerState,
                            onRetry = {
                                viewModel.fetchFormAndPredictions(fixtureId, context)
                                sharedViewModel.fetchFixtures(season, homeTeamId, awayTeamId, "10")
                            }
                        )
                    }

                    FixtureDetailsScreenPage.STATISTICS -> {
                        val fixtureStatsState by viewModel.fixtureStatsState.collectAsStateWithLifecycle()
                        FixtureStatisticsTab(
                            fixtureStatsState = fixtureStatsState,
                            onRetry = { viewModel.fetchFixtureStats(fixtureId, homeTeamId, awayTeamId, context) }
                        )
                    }

                    FixtureDetailsScreenPage.HEAD_TO_HEAD -> {
                        val headToHeadState by viewModel.headToHeadState.collectAsStateWithLifecycle()
                        FixtureHeadToHeadTab(
                            headToHeadState = headToHeadState,
                            navController = navController,
                            onRetry = { viewModel.fetchHeadToHead(homeTeamId, awayTeamId, context) }
                        )
                    }

                    FixtureDetailsScreenPage.LINEUPS -> {
                        val lineupsState by viewModel.lineupsState.collectAsStateWithLifecycle()
                        FixtureLineupsTab(
                            lineupsState = lineupsState,
                            onRetry = { viewModel.fetchLineups(fixtureId, context, forceRefresh = true) }
                        )
                    }

                    FixtureDetailsScreenPage.STANDINGS -> {
                        val standingsState by sharedViewModel.standingsState.collectAsStateWithLifecycle()
                        FixtureStandingsTab(
                            standingsState = standingsState,
                            fixtureDetails = fixtureDetails,
                            onRetry = { sharedViewModel.fetchStandings(leagueId, season) }
                        )
                    }

                    FixtureDetailsScreenPage.SUMMARY -> {
                        val fixtureEventsState by viewModel.fixtureEventsState.collectAsStateWithLifecycle()
                        FixtureSummaryTab(
                            fixtureEventsState = fixtureEventsState,
                            fixtureDetails = fixtureDetails,
                            onRetry = { viewModel.fetchFixtureEvents(fixtureId, context) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TeamColumn(
    team: Team,
    leagueId: String? = null,
    season: String? = null,
    modifier: Modifier = Modifier,
    navController: NavController
) {
    Column(
        modifier.fillMaxWidth().wrapContentHeight().clickable {
            if (!leagueId.isNullOrEmpty() && !season.isNullOrEmpty()) {
                navController.navigate(
                    Routes.TeamDetails.createRoute(team.id.toString(), leagueId, season)
                )
            }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Image(
            painter =
                rememberAsyncImagePainter(
                    ImageRequest.Builder(LocalContext.current)
                        .data(team.logo)
                        .size(128, 128)
                        .precision(coil.size.Precision.INEXACT)
                        .crossfade(true)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build()
                ),
            contentDescription = "${team.name} Logo",
            modifier = Modifier.size(42.dp),
            contentScale = ContentScale.Fit,
        )
        Text(
            text = team.name,
            modifier = Modifier.padding(top = 4.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
    }
}
