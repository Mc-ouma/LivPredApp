package com.soccertips.predictx.ui.fixturedetails

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.soccertips.predictx.R
import com.soccertips.predictx.data.model.ResponseData
import com.soccertips.predictx.data.model.events.FixtureEvent
import com.soccertips.predictx.data.model.headtohead.FixtureDetails
import com.soccertips.predictx.data.model.lineups.TeamLineup
import com.soccertips.predictx.data.model.prediction.Response
import com.soccertips.predictx.data.model.standings.TeamStanding
import com.soccertips.predictx.ui.UiState
import com.soccertips.predictx.ui.components.ErrorMessage
import com.soccertips.predictx.ui.components.LoadingIndicator
import com.soccertips.predictx.ui.fixturedetails.fixturedetailstab.FixtureHeadToHeadScreen
import com.soccertips.predictx.ui.fixturedetails.fixturedetailstab.FixtureLineupsScreen
import com.soccertips.predictx.ui.fixturedetails.fixturedetailstab.FixtureMatchDetailsScreen
import com.soccertips.predictx.ui.fixturedetails.fixturedetailstab.FixtureStandingsScreen
import com.soccertips.predictx.ui.fixturedetails.fixturedetailstab.FixtureStatisticsScreen
import com.soccertips.predictx.ui.fixturedetails.fixturedetailstab.FixtureSummaryScreen
import com.soccertips.predictx.ui.theme.LocalFultraLayout
import com.soccertips.predictx.viewmodel.SharedViewModel


@Composable
private fun <T> FixtureTabState(
    state: UiState<List<T>>,
    onRetry: () -> Unit,
    emptyMessage: String = stringResource(R.string.no_data_available),
    content: @Composable (List<T>) -> Unit
) {
    when (state) {
        is UiState.Loading -> LoadingIndicator()
        is UiState.Error -> ErrorMessage(message = state.message, onRetry = onRetry)
        is UiState.Success -> {
            if (state.data.isEmpty()) ErrorMessage(message = emptyMessage, onRetry = onRetry, isError = false)
            else content(state.data)
        }
        else -> ErrorMessage(message = emptyMessage, onRetry = onRetry, isError = false)
    }
}

@Composable
fun FixtureMatchDetailsTab(
    fixturePredictionsState: UiState<List<Response>>,
    fixtureDetails: ResponseData,
    formState: UiState<List<SharedViewModel.FixtureWithType>>,
    navController: NavController,
    carouselPagerState: PagerState = rememberPagerState(pageCount = { 4 }),
    onRetry: () -> Unit
) {
    val useTwoPane = LocalFultraLayout.current.useTwoPaneFixtureDetails

    if (useTwoPane) {
        // In two-pane mode (tablets/unfolded foldables), Match Metadata & Prediction Carousel
        // are pinned in the left pane below scores/scorers, so the Info tab focuses on Recent Form.
        when (formState) {
            is UiState.Loading -> LoadingIndicator()
            is UiState.Error -> ErrorMessage(message = formState.message, onRetry = onRetry)
            else -> {
                FixtureMatchDetailsScreen(
                    fixtures = (formState as? UiState.Success)?.data.orEmpty(),
                    predictions = null,
                    comparison = null,
                    teams = null,
                    h2h = emptyList(),
                    fixtureDetails = fixtureDetails,
                    homeTeamId = fixtureDetails.teams.home.id.toString(),
                    awayTeamId = fixtureDetails.teams.away.id.toString(),
                    navController = navController,
                    includeMetadataAndPredictions = false,
                    carouselPagerState = carouselPagerState,
                )
            }
        }
    } else {
        FixtureTabState(fixturePredictionsState, onRetry, stringResource(R.string.no_predictions_available)) { predictions ->
            when (formState) {
                is UiState.Loading -> LoadingIndicator()
                is UiState.Error -> ErrorMessage(message = formState.message, onRetry = onRetry)
                else -> {
                    val prediction = predictions.first()
                    FixtureMatchDetailsScreen(
                        fixtures = (formState as? UiState.Success)?.data.orEmpty(),
                        predictions = prediction.predictions,
                        comparison = prediction.comparison,
                        teams = prediction.teams,
                        h2h = prediction.h2h,
                        fixtureDetails = fixtureDetails,
                        homeTeamId = fixtureDetails.teams.home.id.toString(),
                        awayTeamId = fixtureDetails.teams.away.id.toString(),
                        navController = navController,
                        includeMetadataAndPredictions = true,
                        carouselPagerState = carouselPagerState,
                    )
                }
            }
        }
    }
}

@Composable
fun FixtureStatisticsTab(
    fixtureStatsState: UiState<List<com.soccertips.predictx.data.model.statistics.Response>>,
    onRetry: () -> Unit
) {
    FixtureTabState(fixtureStatsState, onRetry) { FixtureStatisticsScreen(statistics = it) }
}

@Composable
fun FixtureHeadToHeadTab(
    headToHeadState: UiState<List<FixtureDetails>>,
    navController: NavController,
    onRetry: () -> Unit
) {
    FixtureTabState(headToHeadState, onRetry) {
        FixtureHeadToHeadScreen(headToHead = it, navController = navController)
    }
}

@Composable
fun FixtureLineupsTab(lineupsState: UiState<List<TeamLineup>>, onRetry: () -> Unit) {
    val message = stringResource(R.string.no_lineups_available_yet)
    FixtureTabState(lineupsState, onRetry, message) { lineups ->
        if (lineups.size >= 2) FixtureLineupsScreen(lineups = lineups[0] to lineups[1])
        else ErrorMessage(message = message, onRetry = onRetry, isError = false)
    }
}

@Composable
fun FixtureStandingsTab(
    standingsState: UiState<List<TeamStanding>>,
    fixtureDetails: ResponseData,
    onRetry: () -> Unit
) {
    FixtureTabState(standingsState, onRetry, stringResource(R.string.no_standings_available)) {
        FixtureStandingsScreen(standings = it,
            teamId1 = fixtureDetails.teams.home.id, teamId2 = fixtureDetails.teams.away.id)
    }
}

@Composable
fun FixtureSummaryTab(
    fixtureEventsState: UiState<List<FixtureEvent>>,
    fixtureDetails: ResponseData,
    onRetry: () -> Unit
) {
    FixtureTabState(fixtureEventsState, onRetry, stringResource(R.string.no_events_available)) {
        FixtureSummaryScreen(events = it,
            homeTeamId = fixtureDetails.teams.home.id, awayTeamId = fixtureDetails.teams.away.id)
    }
}
