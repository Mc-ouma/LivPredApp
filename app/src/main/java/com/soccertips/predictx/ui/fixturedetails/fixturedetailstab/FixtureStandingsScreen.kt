package com.soccertips.predictx.ui.fixturedetails.fixturedetailstab

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.soccertips.predictx.R
import com.soccertips.predictx.data.model.standings.TeamStanding
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.FultraMonoValue
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.SignalNegative
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeBorder
import com.soccertips.predictx.ui.theme.VoltLimeSurface

@Composable
fun FixtureStandingsScreen(
    standings: List<TeamStanding>,
    teamId1: Int,
    teamId2: Int,
) {
    val groupedStandings = remember(standings) {
        standings.groupBy { it.group.orEmpty() }
    }
    val highlightedTeamIds = remember(teamId1, teamId2) { setOf(teamId1, teamId2) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        groupedStandings.forEach { (groupName, groupStandings) ->
            item(key = "group_${groupName.ifBlank { "default" }}") {
                ModernGroupCard(
                    groupName = groupName,
                    standings = groupStandings,
                    highlightedTeamIds = highlightedTeamIds
                )
            }
        }
    }
}

@Composable
fun ModernGroupCard(
    groupName: String?,
    standings: List<TeamStanding>,
    highlightedTeamIds: Collection<Int>
) {
    Surface(
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, ObsidianHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Group Header (only shown when API provides a non-blank group name)
            if (!groupName.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurfaceHigh)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).background(VoltLime))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = groupName.uppercase(),
                        style = FultraMonoLabel,
                        fontWeight = FontWeight.Bold,
                        color = SwissWhite
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            }
            StandingsHeader()
            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)

            standings.forEachIndexed { index, teamStanding ->
                val teamId = teamStanding.team?.id
                ModernTeamRow(
                    teamStanding = teamStanding,
                    isHighlighted = teamId != null && teamId in highlightedTeamIds
                )
                if (index < standings.size - 1) {
                    HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                }
            }
        }
    }
}

@Composable
fun StandingsHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianVoid)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "#",
            style = FultraMonoLabel,
            color = SwissSubtle,
            modifier = Modifier.width(24.dp),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.team).uppercase(),
            style = FultraMonoLabel,
            color = SwissSubtle,
            modifier = Modifier.weight(1f)
        )
        listOf("P", "W", "D", "L", "GD", "PTS").forEach { header ->
            Text(
                text = header,
                style = FultraMonoLabel,
                color = if (header == "PTS") VoltLime else SwissSubtle,
                modifier = Modifier.width(
                    when (header) {
                        "PTS" -> 34.dp
                        "GD" -> 30.dp
                        else -> 24.dp
                    }
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ModernTeamRow(teamStanding: TeamStanding, isHighlighted: Boolean) {
    val rowBg = if (isHighlighted) VoltLimeSurface else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .then(
                if (isHighlighted) Modifier.border(1.dp, VoltLimeBorder) else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = teamStanding.rank.toString().padStart(2, '0'),
            style = FultraMonoLabel,
            color = if (teamStanding.rank <= 4 || isHighlighted) VoltLime else SwissMuted,
            modifier = Modifier.width(24.dp),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = teamStanding.team?.name.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
            color = SwissWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        val record = teamStanding.all
        StatCell((record?.played ?: 0).toString(), 24.dp, SwissMuted)
        StatCell((record?.win ?: 0).toString(), 24.dp, SwissWhite)
        StatCell((record?.draw ?: 0).toString(), 24.dp, SwissMuted)
        StatCell((record?.lose ?: 0).toString(), 24.dp, SwissMuted)

        val gdColor = when {
            teamStanding.goalsDiff > 0 -> VoltLime
            teamStanding.goalsDiff < 0 -> SignalNegative
            else -> SwissMuted
        }
        StatCell(
            value = if (teamStanding.goalsDiff > 0) "+${teamStanding.goalsDiff}" else "${teamStanding.goalsDiff}",
            width = 30.dp,
            color = gdColor
        )

        Box(
            modifier = Modifier.width(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${teamStanding.points}",
                style = FultraMonoValue,
                fontWeight = FontWeight.Bold,
                color = if (isHighlighted) VoltLime else SwissWhite,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun StatCell(
    value: String,
    width: Dp,
    color: Color = SwissWhite
) {
    Box(modifier = Modifier.width(width), contentAlignment = Alignment.Center) {
        Text(
            text = value,
            style = FultraMonoLabel,
            color = color,
            textAlign = TextAlign.Center
        )
    }
}
