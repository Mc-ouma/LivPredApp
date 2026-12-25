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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Square
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.twotone.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.soccertips.predictx.R
import com.soccertips.predictx.data.model.events.FixtureEvent
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.SignalNegative
import com.soccertips.predictx.ui.theme.SignalWarning
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime

@Composable
fun FixtureSummaryScreen(events: List<FixtureEvent>, homeTeamId: Int, awayTeamId: Int) {
    val reversedEvents = events.sortedByDescending { it.time.elapsed }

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
                    reversedEvents.forEachIndexed { index, event ->
                        EventCard(
                            event = event,
                            homeTeamId = homeTeamId,
                            awayTeamId = awayTeamId,
                            drawLine = index < reversedEvents.lastIndex
                        )
                        if (index < reversedEvents.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventCard(event: FixtureEvent, homeTeamId: Int, awayTeamId: Int, drawLine: Boolean) {
    val isHome = event.team.id == homeTeamId
    val isAway = event.team.id == awayTeamId

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (isHome) {
                EventDetails(event = event, alignment = Alignment.Start)
            }
        }

        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .background(ObsidianVoid)
                .border(1.dp, if (event.type == "Goal") VoltLime else ObsidianHairline)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${event.time.elapsed}${event.time.extra?.let { "+$it" } ?: ""}'",
                style = FultraMonoLabel,
                fontWeight = FontWeight.Bold,
                color = if (event.type == "Goal") VoltLime else SwissWhite
            )
        }

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (isAway) {
                EventDetails(event = event, alignment = Alignment.End)
            }
        }
    }
}

@Composable
fun EventDetails(event: FixtureEvent, alignment: Alignment.Horizontal) {
    val playerName = event.player.name ?: stringResource(R.string.unknown_player)
    val eventDetail = event.detail ?: ""
    val eventType = event.type
    val textAlign = if (alignment == Alignment.Start) TextAlign.Start else TextAlign.End

    Column(
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (alignment == Alignment.Start) Arrangement.Start else Arrangement.End
        ) {
            if (alignment == Alignment.Start) {
                EventIcon(event)
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = playerName,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = SwissWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = textAlign
            )
            if (alignment == Alignment.End) {
                Spacer(modifier = Modifier.width(6.dp))
                EventIcon(event)
            }
        }

        val subtitle = when (eventType) {
            "Goal" -> when (eventDetail) {
                "Normal Goal" -> stringResource(R.string.goal_type_normal)
                "Own Goal" -> stringResource(R.string.goal_type_own)
                "Penalty" -> stringResource(R.string.goal_type_penalty)
                "Missed Penalty" -> stringResource(R.string.goal_type_missed_penalty)
                else -> eventDetail
            }
            "Card" -> when (eventDetail) {
                "Yellow Card" -> stringResource(R.string.card_type_yellow)
                "Red Card" -> stringResource(R.string.card_type_red)
                else -> eventDetail
            }
            "subst" -> event.assist?.name?.let { "IN: $it" } ?: eventDetail
            "Var" -> when (eventDetail) {
                "Goal cancelled" -> stringResource(R.string.goal_cancelled)
                "Penalty confirmed" -> stringResource(R.string.penalty_confirmed)
                else -> eventDetail
            }
            else -> "$eventType - $eventDetail"
        }

        Text(
            text = subtitle.uppercase(),
            style = FultraMonoLabel,
            color = when {
                eventType == "Card" && eventDetail == "Red Card" -> SignalNegative
                eventType == "Card" -> SignalWarning
                eventType == "Goal" -> VoltLime
                else -> SwissMuted
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign
        )
    }
}

@Composable
fun EventIcon(event: FixtureEvent) {
    val detail = event.detail ?: ""
    when (event.type) {
        "Goal" -> Icon(
            imageVector = Icons.Filled.SportsSoccer,
            contentDescription = stringResource(R.string.goal_icon),
            tint = if (detail == "Own Goal" || detail == "Missed Penalty") SignalNegative else VoltLime,
            modifier = Modifier.size(16.dp),
        )
        "Card" -> Icon(
            imageVector = Icons.Filled.Square,
            contentDescription = stringResource(R.string.card_icon),
            tint = if (detail == "Red Card") SignalNegative else SignalWarning,
            modifier = Modifier.size(14.dp),
        )
        "subst" -> Icon(
            imageVector = Icons.TwoTone.SwapHoriz,
            contentDescription = stringResource(R.string.substitution_icon),
            tint = VoltLime,
            modifier = Modifier.size(16.dp),
        )
        "Var" -> Icon(
            imageVector = Icons.Filled.Computer,
            contentDescription = stringResource(R.string.var_icon),
            tint = if (detail == "Goal cancelled") SignalNegative else VoltLime,
            modifier = Modifier.size(16.dp),
        )
        else -> Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = stringResource(R.string.event_icon),
            tint = SwissMuted,
            modifier = Modifier.size(16.dp),
        )
    }
}
