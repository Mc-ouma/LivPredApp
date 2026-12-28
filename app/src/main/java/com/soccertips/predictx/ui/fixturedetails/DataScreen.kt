package com.soccertips.predictx.ui.fixturedetails

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.soccertips.predictx.R
import com.soccertips.predictx.data.model.ResponseData
import com.soccertips.predictx.ui.UiState
import com.soccertips.predictx.ui.components.ErrorMessage
import com.soccertips.predictx.ui.components.LoadingIndicator
import com.soccertips.predictx.ui.fixturedetails.fixturedetailstab.FixtureDetailCard
import com.soccertips.predictx.ui.fixturedetails.fixturedetailstab.PredictionCarousel
import com.soccertips.predictx.ui.theme.LocalFultraLayout
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.viewmodel.FixtureDetailsViewModel
import com.soccertips.predictx.viewmodel.SharedViewModel

@Composable
fun DataScreen(
    paddingValues: PaddingValues,
    showFixtureScore: Boolean,
    viewModel: FixtureDetailsViewModel,
    sharedViewModel: SharedViewModel,
    pages: List<FixtureDetailsScreenPage>,
    formState: UiState<List<SharedViewModel.FixtureWithType>>,
    fixtureDetails: ResponseData,
    navController: NavController
) {
    val layout = LocalFultraLayout.current
    // Hoist pager states above the 1-pane / 2-pane branch so folding/unfolding
    // preserves the active detail tab and prediction carousel slide seamlessly.
    val tabsPagerState = rememberPagerState(pageCount = { pages.size })
    val carouselPagerState = rememberPagerState(pageCount = { 4 })

    if (layout.useTwoPaneFixtureDetails) {
        val context = LocalContext.current
        val predictionsState by viewModel.predictionsState.collectAsStateWithLifecycle()

        // Two-pane side-by-side Swiss layout for tablets, unfolded landscape foldables, and Android XR
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .width(380.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FixtureScoreAndScorers(
                    viewModel = viewModel,
                    modifier = Modifier
                        .wrapContentHeight()
                        .fillMaxWidth(),
                    navController = navController,
                    leagueId = fixtureDetails.league.id.toString(),
                    season = fixtureDetails.league.season.toString(),
                )

                FixtureDetailCard(fixture = fixtureDetails.fixture)

                when (val state = predictionsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingIndicator()
                        }
                    }

                    is UiState.Error -> {
                        ErrorMessage(
                            message = state.message,
                            onRetry = {
                                viewModel.fetchFormAndPredictions(
                                    fixtureDetails.fixture.id.toString(),
                                    context
                                )
                            }
                        )
                    }

                    is UiState.Success -> {
                        val prediction = state.data.firstOrNull()
                        if (prediction != null) {
                            PredictionCarousel(
                                predictions = prediction.predictions,
                                comparison = prediction.comparison,
                                teams = prediction.teams,
                                h2h = prediction.h2h,
                                pagerState = carouselPagerState,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.no_predictions_available),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SwissMuted
                                )
                            }
                        }
                    }

                    else -> Unit
                }
            }

            VerticalDivider(thickness = 1.dp, color = ObsidianHairline)

            FixtureDetailsTabs(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                pages = pages,
                formState = formState,
                fixtureDetails = fixtureDetails,
                viewModel = viewModel,
                sharedViewModel = sharedViewModel,
                navController = navController,
                pagerState = tabsPagerState,
                carouselPagerState = carouselPagerState,
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = showFixtureScore,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                FixtureScoreAndScorers(
                    viewModel = viewModel,
                    modifier = Modifier
                        .padding(16.dp)
                        .wrapContentHeight()
                        .fillMaxWidth(),
                    navController = navController,
                    leagueId = fixtureDetails.league.id.toString(),
                    season = fixtureDetails.league.season.toString(),
                )
            }

            FixtureDetailsTabs(
                modifier = Modifier.fillMaxSize(),
                pages = pages,
                formState = formState,
                fixtureDetails = fixtureDetails,
                viewModel = viewModel,
                sharedViewModel = sharedViewModel,
                navController = navController,
                pagerState = tabsPagerState,
                carouselPagerState = carouselPagerState,
            )
        }
    }
}
