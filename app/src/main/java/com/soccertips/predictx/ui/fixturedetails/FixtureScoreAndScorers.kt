package com.soccertips.predictx.ui.fixturedetails

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.soccertips.predictx.R
import com.soccertips.predictx.ui.FixtureDetailsUiState
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.FultraMonoScore
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeBorder
import com.soccertips.predictx.ui.theme.VoltLimeSurface
import com.soccertips.predictx.viewmodel.FixtureDetailsViewModel
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.delay

@Composable
fun FixtureScoreAndScorers(
    viewModel: FixtureDetailsViewModel,
    modifier: Modifier = Modifier,
    navController: NavController,
    leagueId: String,
    season: String,
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    when (uiState) {
        is FixtureDetailsUiState.Loading -> {
            Text(
                text = stringResource(R.string.loading).uppercase(),
                style = FultraMonoLabel,
                modifier = Modifier.padding(16.dp),
                color = SwissMuted,
            )
        }

        is FixtureDetailsUiState.Success -> {
            val response = (uiState as FixtureDetailsUiState.Success).fixtureDetails
            val homeTeamId = response.teams.home.id
            val awayTeamId = response.teams.away.id
            val homeGoalScorers = viewModel.getHomeGoalScorers(response.events, homeTeamId)
            val awayGoalScorers = viewModel.getAwayGoalScorers(response.events, awayTeamId)
            viewModel.formatTimestamp(response.fixture.timestamp)
            val initialMatchStatusText =
                viewModel.getMatchStatusText(
                    response.fixture.status.short,
                    response.fixture.status.elapsed,
                    response.fixture.timestamp,
                )

            var matchStatusText by remember { mutableStateOf(initialMatchStatusText) }
            val timestamp = response.fixture.timestamp

            LaunchedEffect(key1 = timestamp) {
                while (true) {
                    val currentTime = ZonedDateTime.now(ZoneId.systemDefault()).toEpochSecond()
                    val timeDifference = timestamp - currentTime
                    if (timeDifference > 0 && timeDifference <= 3600) {
                        val minutes = timeDifference / 60
                        val seconds = timeDifference % 60
                        matchStatusText = context.getString(R.string.time_format, minutes, seconds)
                    } else {
                        matchStatusText = initialMatchStatusText
                    }
                    delay(1000)
                }
            }

            val isLive = response.fixture.status.short in setOf("1H", "2H", "HT", "ET", "P", "LIVE")
            val matchNotStarted = response.fixture.status.short in listOf("TBD", "NS", "PST", "CANC", "ABD", "AWD", "WO")

            Surface(
                modifier = modifier.fillMaxWidth(),
                color = ObsidianSurface,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, ObsidianHairline)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Status header strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ObsidianSurfaceHigh)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .background(if (isLive) VoltLimeSurface else ObsidianVoid)
                                .border(1.dp, if (isLive) VoltLimeBorder else ObsidianHairline)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = response.fixture.status.short.uppercase(),
                                style = FultraMonoLabel,
                                fontWeight = FontWeight.Bold,
                                color = if (isLive) VoltLime else SwissWhite
                            )
                        }
                        if (matchStatusText.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = matchStatusText.uppercase(),
                                style = FultraMonoLabel,
                                color = SwissMuted
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)

                    // Teams & Tabular Score Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            TeamColumn(
                                team = response.teams.home,
                                leagueId = leagueId,
                                season = season,
                                navController = navController
                            )
                        }

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(ObsidianVoid)
                                    .border(1.dp, if (isLive) VoltLime else ObsidianHairline)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (matchNotStarted) "-" else "${response.goals.home ?: "-"}",
                                        style = FultraMonoScore,
                                        color = if (isLive) VoltLime else SwissWhite
                                    )
                                    Text(
                                        text = " : ",
                                        style = FultraMonoScore,
                                        color = SwissSubtle
                                    )
                                    Text(
                                        text = if (matchNotStarted) "-" else "${response.goals.away ?: "-"}",
                                        style = FultraMonoScore,
                                        color = if (isLive) VoltLime else SwissWhite
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            TeamColumn(
                                team = response.teams.away,
                                leagueId = leagueId,
                                season = season,
                                navController = navController
                            )
                        }
                    }

                    // Goal Scorers Section
                    if (homeGoalScorers.isNotEmpty() || awayGoalScorers.isNotEmpty()) {
                        HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                homeGoalScorers.forEach { (playerName, elapsed) ->
                                    ScorerRow(
                                        playerName = playerName,
                                        elapsed = elapsed,
                                        isHomeTeam = true
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 10.dp)
                                    .size(24.dp)
                                    .background(ObsidianVoid)
                                    .border(1.dp, ObsidianHairline),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SportsSoccer,
                                    contentDescription = stringResource(R.string.soccer_ball),
                                    tint = VoltLime,
                                    modifier = Modifier.size(14.dp),
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start
                            ) {
                                awayGoalScorers.forEach { (playerName, elapsed) ->
                                    ScorerRow(
                                        playerName = playerName,
                                        elapsed = elapsed,
                                        isHomeTeam = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        is FixtureDetailsUiState.Error -> {
            ErrorScreen(
                paddingValues = PaddingValues(0.dp),
                message = stringResource(R.string.no_data_available),
                onRetry = {}
            )
        }
    }
}

@Composable
fun Scorers(
    playerName: String,
    elapsed: String,
) {
    Text(
        text = "$playerName $elapsed'",
        style = FultraMonoLabel,
        color = SwissMuted,
    )
}

@Composable
fun ScorerRow(
    playerName: String,
    elapsed: String,
    isHomeTeam: Boolean,
) {
    Row(
        modifier = Modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (isHomeTeam) Arrangement.End else Arrangement.Start
    ) {
        if (isHomeTeam) {
            Text(
                text = playerName,
                style = MaterialTheme.typography.bodySmall,
                color = SwissWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .background(ObsidianVoid)
                    .border(1.dp, ObsidianHairline)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "$elapsed'",
                    style = FultraMonoLabel,
                    color = VoltLime
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .background(ObsidianVoid)
                    .border(1.dp, ObsidianHairline)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "$elapsed'",
                    style = FultraMonoLabel,
                    color = VoltLime
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = playerName,
                style = MaterialTheme.typography.bodySmall,
                color = SwissWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}
