package com.soccertips.predictx.ui.fixturedetails

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.soccertips.predictx.data.model.ResponseData
import com.soccertips.predictx.ui.UiState
import com.soccertips.predictx.ui.theme.LocalFultraLayout
import com.soccertips.predictx.ui.theme.ObsidianHairline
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

    if (layout.useTwoPaneFixtureDetails) {
        // Two-pane side-by-side Swiss layout for tablets, unfolded landscape foldables, and Android XR
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .width(360.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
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
            )
        }
    }
}
