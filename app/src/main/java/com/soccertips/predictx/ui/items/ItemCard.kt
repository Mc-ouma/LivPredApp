package com.soccertips.predictx.ui.items

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.soccertips.predictx.R
import com.soccertips.predictx.data.model.ServerResponse
import com.soccertips.predictx.ui.components.LivePulseSquare
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.FultraMonoValue
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianHairlineStrong
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.SignalNegative
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.util.BrandCopySanitizer
import com.soccertips.predictx.viewmodel.ItemsListViewModel

@Composable
fun ItemCard(
    item: ServerResponse,
    onClick: () -> Unit,
    onFavoriteClick: (ServerResponse) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ItemsListViewModel
) {
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val isFavorite = item.fixtureId in favoriteIds
    val haptics = LocalHapticFeedback.current

    val isLive = item.mStatus?.uppercase() in setOf("1H", "2H", "HT", "ET", "P", "LIVE")
    val edgeColor = when {
        isLive -> VoltLime
        item.color == Color.Green -> VoltLime
        item.color == Color.Red -> SignalNegative
        else -> ObsidianHairlineStrong
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clickable(
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = VoltLime.copy(alpha = 0.12f))
            ),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, if (isLive) VoltLime.copy(alpha = 0.55f) else ObsidianHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Flat 3dp left status indicator edge
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(edgeColor)
            )

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MatchHeader(
                    league = item.league?.split(",")?.firstOrNull() ?: stringResource(R.string.unknown),
                    leagueLogo = item.leagueLogo,
                    date = item.mDate ?: stringResource(R.string.unknown),
                    isFavorite = isFavorite,
                    onFavoriteClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFavoriteClick(item)
                    }
                )

                TeamsRow(
                    homeTeam = TeamDetails(item.hLogoPath, item.homeTeam),
                    awayTeam = TeamDetails(item.aLogoPath, item.awayTeam),
                    matchTime = item.mTime ?: stringResource(R.string.unknown),
                    score = item.result,
                    statusColor = item.color,
                    matchStatus = item.mStatus
                )

                MatchStatusRow(pick = item.pick)
            }
        }
    }
}

@Composable
fun MatchHeader(
    league: String,
    leagueLogo: String?,
    date: String,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurfaceHigh)
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AsyncImage(
                    model = leagueLogo,
                    contentDescription = stringResource(R.string.league_logo),
                    modifier = Modifier.size(18.dp),
                    contentScale = ContentScale.Fit,
                    placeholder = painterResource(R.drawable.placeholder)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = league.uppercase(),
                    style = FultraMonoLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = SwissMuted,
                    modifier = Modifier.weight(1f)
                )
            }

            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.remove_from_favorites_action else R.string.add_to_favorites
                    ),
                    tint = if (isFavorite) VoltLime else SwissSubtle,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
    }
}

@Composable
fun TeamsRow(
    homeTeam: TeamDetails,
    awayTeam: TeamDetails,
    matchTime: String,
    score: String?,
    matchStatus: String?,
    statusColor: Color = Color.Unspecified
) {
    val displayScore =
        score?.let { rawScore ->
            val parts = rawScore.split(":")
            parts
                .find { part ->
                    val trimmed = part.trim()
                    trimmed.matches(Regex(".*\\d+\\s*-\\s*\\d+.*"))
                }
                ?.let { scorePart ->
                    val scoreMatch = Regex("(\\d+\\s*-\\s*\\d+)").find(scorePart.trim())
                    scoreMatch?.value?.replace("-", ":")
                }
        } ?: "-"

    val hasValidScore = !score.isNullOrBlank() && score != "Unknown" && displayScore != "-"
    val isLive = matchStatus?.uppercase() in setOf("1H", "2H", "HT", "ET", "P", "LIVE")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        EnhancedTeamInfo(
            teamDetails = homeTeam,
            alignment = Alignment.Start,
            modifier = Modifier.weight(1f)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .weight(0.75f)
        ) {
            if (hasValidScore) {
                val scoreInk = when (statusColor) {
                    Color.Green -> VoltLime
                    Color.Red -> SignalNegative
                    else -> SwissWhite
                }
                Box(
                    modifier = Modifier
                        .background(ObsidianVoid)
                        .border(1.dp, if (isLive) VoltLime else ObsidianHairline)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = displayScore,
                        style = FultraMonoValue.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        color = scoreInk,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .background(ObsidianVoid)
                        .border(1.dp, ObsidianHairline)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = matchTime,
                        style = FultraMonoValue,
                        color = SwissWhite,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isLive) {
                    LivePulseSquare(color = VoltLime)
                }
                Text(
                    text = stringResource(matchStatusLabel(matchStatus)).uppercase(),
                    style = FultraMonoLabel.copy(fontSize = 9.sp),
                    color = if (isLive) VoltLime else SwissSubtle,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        EnhancedTeamInfo(
            teamDetails = awayTeam,
            alignment = Alignment.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun EnhancedTeamInfo(
    teamDetails: TeamDetails,
    alignment: Alignment.Horizontal,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(ObsidianVoid)
                .border(1.dp, ObsidianHairline),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = teamDetails.teamLogo,
                contentDescription = "${teamDetails.teamName} logo",
                modifier = Modifier.size(26.dp),
                contentScale = ContentScale.Fit,
                placeholder = painterResource(R.drawable.placeholder)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = teamDetails.teamName ?: stringResource(R.string.unknown),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (alignment == Alignment.Start) TextAlign.Start else TextAlign.End,
            color = SwissWhite,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun MatchStatusRow(pick: String?) {
    val outlookText = remember(pick) { BrandCopySanitizer.sanitizeOutlookValue(pick) }
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianVoid.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(R.string.outlook_label),
                    style = FultraMonoLabel,
                    color = SwissSubtle
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(VoltLime)
                )
                Text(
                    text = outlookText.uppercase(),
                    style = FultraMonoLabel.copy(fontWeight = FontWeight.Bold),
                    color = VoltLime,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.inspect_match_cta).uppercase(),
                    style = FultraMonoLabel.copy(fontSize = 9.sp),
                    color = SwissMuted
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = SwissMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

data class TeamDetails(val teamLogo: String?, val teamName: String?)
