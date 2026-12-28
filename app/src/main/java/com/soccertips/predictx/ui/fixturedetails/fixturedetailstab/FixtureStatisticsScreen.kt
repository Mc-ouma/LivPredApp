package com.soccertips.predictx.ui.fixturedetails.fixturedetailstab

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.soccertips.predictx.R
import com.soccertips.predictx.data.model.statistics.Response
import com.soccertips.predictx.data.model.statistics.Team
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.FultraMonoValue
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.SignalNeutral
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.util.StatisticsUtils

@Composable
fun FixtureStatisticsScreen(statistics: List<Response>) {
    if (statistics.size < 2) return

    val team1 = statistics[0]
    val team2 = statistics[1]

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ObsidianSurface,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, ObsidianHairline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header band
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ObsidianSurfaceHigh)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TeamHeader(team1.team)
                        Text(
                            text = stringResource(R.string.stats).uppercase(),
                            style = FultraMonoLabel,
                            color = SwissMuted,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                        )
                        TeamHeader(team2.team)
                    }

                    HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)

                    team1.statistics.forEachIndexed { index, stat ->
                        val team1Value = stat.value?.toString() ?: stringResource(R.string.na)
                        val statType = stat.type
                        val team2Value = team2.statistics.getOrNull(index)?.value?.toString()
                            ?: stringResource(R.string.na)

                        SharedStatisticRow(
                            team1Value = team1Value,
                            statType = statType,
                            team2Value = team2Value
                        )
                        if (index < team1.statistics.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeamHeader(team: Team) {
    Column(
        modifier = Modifier.width(72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = rememberAsyncImagePainter(model = team.logo),
            contentDescription = stringResource(R.string.team_logo_format, team.name),
            modifier = Modifier.size(30.dp),
        )
    }
}

@Composable
fun SharedStatisticRow(
    team1Value: String,
    statType: String,
    team2Value: String,
) {
    val formattedTeam1Value = formatValue(team1Value)
    val formattedTeam2Value = formatValue(team2Value)
    val n1 = StatisticsUtils.extractNumericValue(formattedTeam1Value) ?: 0.0
    val n2 = StatisticsUtils.extractNumericValue(formattedTeam2Value) ?: 0.0
    val sum = (n1 + n2).takeIf { it > 0.0 } ?: 1.0
    val team1Frac = (n1 / sum).toFloat().coerceIn(0f, 1f)
    val team2Frac = (n2 / sum).toFloat().coerceIn(0f, 1f)

    val team1Leads = n1 > n2
    val team2Leads = n2 > n1
    val resourceId = StatisticsUtils.getLocalizedStatTypeResourceId(statType)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formattedTeam1Value,
                style = FultraMonoValue.copy(
                    fontWeight = if (team1Leads) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (team1Leads) VoltLime else SwissWhite,
                modifier = Modifier.width(56.dp),
                textAlign = TextAlign.Start
            )
            Text(
                text = stringResource(resourceId).uppercase(),
                textAlign = TextAlign.Center,
                style = FultraMonoLabel,
                color = SwissMuted,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formattedTeam2Value,
                style = FultraMonoValue.copy(
                    fontWeight = if (team2Leads) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (team2Leads) VoltLime else SwissWhite,
                modifier = Modifier.width(56.dp),
                textAlign = TextAlign.End
            )
        }

        if (n1 > 0.0 || n2 > 0.0) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .background(ObsidianHairline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(team1Frac)
                            .height(3.dp)
                            .align(Alignment.CenterEnd)
                            .background(if (team1Leads) VoltLime else SignalNeutral)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .background(ObsidianHairline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(team2Frac)
                            .height(3.dp)
                            .align(Alignment.CenterStart)
                            .background(if (team2Leads) VoltLime else SignalNeutral)
                    )
                }
            }
        }
    }
}

fun formatValue(value: String): String {
    val numericValue = StatisticsUtils.extractNumericValue(value)
    return if (numericValue != null) {
        if (numericValue == numericValue.toInt().toDouble()) {
            "${numericValue.toInt()}"
        } else {
            value
        }
    } else {
        value
    }
}
