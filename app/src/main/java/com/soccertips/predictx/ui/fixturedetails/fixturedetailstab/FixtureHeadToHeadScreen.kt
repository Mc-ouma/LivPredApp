package com.soccertips.predictx.ui.fixturedetails.fixturedetailstab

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.soccertips.predictx.R
import com.soccertips.predictx.data.model.headtohead.FixtureDetails
import com.soccertips.predictx.data.model.headtohead.TeamInfo
import com.soccertips.predictx.navigation.Routes
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.FultraMonoValue
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime

@Composable
fun FixtureHeadToHeadScreen(headToHead: List<FixtureDetails>, navController: NavController) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (headToHead.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.no_head_to_head_data_available),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SwissMuted
                )
            }
        } else {
            items(
                items = headToHead,
                key = { it.fixture.id },
                contentType = { "h2h_fixture" }
            ) { fixture ->
                FixtureCard(fixture = fixture, navController = navController)
            }
        }
    }
}

@Composable
fun FixtureCard(fixture: FixtureDetails, navController: NavController) {
    Surface(
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, ObsidianHairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                navController.navigate(
                    Routes.FixtureDetails.createRoute(fixture.fixture.id.toString())
                )
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurfaceHigh)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                AsyncImage(
                    model = fixture.league.logo,
                    contentDescription = stringResource(R.string.league_logo),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = fixture.league.name.uppercase(),
                    style = FultraMonoLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = SwissMuted
                )
            }

            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TeamSection(
                    team = fixture.teams.home,
                    isWinner = fixture.teams.home.winner == true,
                    modifier = Modifier.weight(1f)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .weight(0.75f)
                ) {
                    Box(
                        modifier = Modifier
                            .background(ObsidianVoid)
                            .border(1.dp, ObsidianHairline)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${fixture.goals.home} : ${fixture.goals.away}",
                            style = FultraMonoValue,
                            fontWeight = FontWeight.Bold,
                            color = VoltLime,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "FT",
                        style = FultraMonoLabel,
                        color = SwissSubtle
                    )
                }

                TeamSection(
                    team = fixture.teams.away,
                    isWinner = fixture.teams.away.winner == true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun TeamSection(
    team: TeamInfo,
    isWinner: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier,
    ) {
        AsyncImage(
            model = team.logo,
            contentDescription = stringResource(R.string.team_logo_format, team.name),
            modifier = Modifier.size(32.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = team.name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Medium,
            color = if (isWinner) VoltLime else SwissWhite,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
