package com.soccertips.predictx.ui.favorites

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.soccertips.predictx.R
import com.soccertips.predictx.data.local.entities.FavoriteItem
import com.soccertips.predictx.navigation.Routes
import com.soccertips.predictx.ui.UiState
import com.soccertips.predictx.ui.components.DateUtils
import com.soccertips.predictx.ui.components.ErrorMessage
import com.soccertips.predictx.ui.components.LoadingIndicator
import com.soccertips.predictx.ui.fixturedetails.EmptyScreen
import com.soccertips.predictx.ui.items.MatchHeader
import com.soccertips.predictx.ui.items.MatchStatusRow
import com.soccertips.predictx.ui.items.TeamDetails
import com.soccertips.predictx.ui.items.TeamsRow
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.viewmodel.FavoritesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@RequiresApi(Build.VERSION_CODES.S)
@Composable
fun FavoritesScreen(
    navController: NavController,
    onBrowseTips: () -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarData by viewModel.snackbarFlow.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val state = rememberPullToRefreshState()

    LaunchedEffect(snackbarData) {
        snackbarData?.let { data ->
            val result =
                snackbarHostState.showSnackbar(
                    message = data.message,
                    actionLabel = data.actionLabel,
                    duration = SnackbarDuration.Short
                )
            if (result == SnackbarResult.ActionPerformed) {
                data.onActionPerformed?.invoke()
            }
            viewModel.resetSnackbar()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refreshFavorites,
            state = state,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = state,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = ObsidianSurface,
                    color = VoltLime
                )
            }
        ) {
            AnimatedContent(
                targetState = uiState,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                },
                label = "favoritesContent"
            ) { currentState ->
                when (currentState) {
                    is UiState.Loading -> com.soccertips.predictx.ui.components.MatchesSkeletonList()

                    is UiState.Error -> {
                        ErrorMessage(
                            message = currentState.message,
                            onRetry = { viewModel.loadFavorites() },
                        )
                    }

                    is UiState.Success -> {
                        val favoriteItems = currentState.data
                        val listState = rememberLazyListState()
                        if (favoriteItems.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .background(ObsidianSurface)
                                        .border(1.dp, ObsidianHairline),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        tint = SwissSubtle,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.no_favorite_items).uppercase(),
                                    style = FultraMonoLabel,
                                    color = SwissWhite
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.favorites_empty_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SwissMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(20.dp))
                                Button(
                                    onClick = onBrowseTips,
                                    shape = MaterialTheme.shapes.small,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VoltLime,
                                        contentColor = OnVoltLime
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.browse_tips).uppercase(),
                                        style = FultraMonoLabel,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            FavoritesList(
                                navController = navController,
                                viewModel = viewModel,
                                favoriteItems = favoriteItems,
                                listState = listState
                            )
                        }
                    }

                    is UiState.Empty -> EmptyScreen(paddingValues = PaddingValues(16.dp))
                    else -> Unit
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }
}

@Composable
fun FavoritesList(
    navController: NavController,
    viewModel: FavoritesViewModel = hiltViewModel(),
    favoriteItems: List<FavoriteItem>,
    listState: LazyListState,
) {
    val removedMessage = stringResource(R.string.removed_from_favorites)
    val undoLabel = stringResource(R.string.undo)
    val layout = com.soccertips.predictx.ui.theme.LocalFultraLayout.current

    if (layout.matchGridColumns > 1) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(layout.matchGridColumns),
            contentPadding = PaddingValues(
                start = layout.horizontalPadding - 16.dp,
                end = layout.horizontalPadding - 16.dp,
                top = 12.dp,
                bottom = 16.dp
            ),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "saved_header", span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(6.dp).background(VoltLime))
                            Text(
                                text = stringResource(R.string.saved_header_label),
                                style = FultraMonoLabel,
                                color = SwissWhite
                            )
                            Text(
                                text = "[${favoriteItems.size.toString().padStart(2, '0')}]",
                                style = FultraMonoLabel,
                                color = VoltLime
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(com.soccertips.predictx.ui.theme.VoltLimeSurface)
                                .border(1.dp, com.soccertips.predictx.ui.theme.VoltLimeBorder)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.reminder_active_tag),
                                style = FultraMonoLabel,
                                color = VoltLime
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                }
            }

            gridItems(items = favoriteItems, key = { item -> item.fixtureId }) { item ->
                var isItemVisible by remember { mutableStateOf(true) }
                AnimatedVisibility(
                    visible = isItemVisible,
                    enter = fadeIn(),
                    exit = slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = tween(250)
                    ) + fadeOut(animationSpec = tween(250)),
                ) {
                    FavoriteItemCard(
                        item = item,
                        onFavoriteClick = { favoriteItem ->
                            viewModel.removeFromFavorites(favoriteItem)
                            viewModel.showSnackbar(
                                message = removedMessage,
                                actionLabel = undoLabel,
                                onActionPerformed = {
                                    viewModel.restoreFavorites(favoriteItem)
                                    isItemVisible = true
                                }
                            )
                            isItemVisible = false
                        },
                        isFavorite = true,
                        onClick = {
                            navController.navigate(
                                Routes.FixtureDetails.createRoute(item.fixtureId)
                            )
                        },
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(vertical = 12.dp),
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(key = "saved_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.size(6.dp).background(VoltLime))
                        Text(
                            text = stringResource(R.string.saved_header_label),
                            style = FultraMonoLabel,
                            color = SwissWhite
                        )
                        Text(
                            text = "[${favoriteItems.size.toString().padStart(2, '0')}]",
                            style = FultraMonoLabel,
                            color = VoltLime
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(com.soccertips.predictx.ui.theme.VoltLimeSurface)
                            .border(1.dp, com.soccertips.predictx.ui.theme.VoltLimeBorder)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reminder_active_tag),
                            style = FultraMonoLabel,
                            color = VoltLime
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            }
        }

        items(items = favoriteItems, key = { item -> item.fixtureId }) { item ->
            var isItemVisible by remember { mutableStateOf(true) }
            AnimatedVisibility(
                visible = isItemVisible,
                enter = fadeIn(),
                exit = slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = tween(250)
                ) + fadeOut(animationSpec = tween(250)),
            ) {
                FavoriteItemCard(
                    item = item,
                    onFavoriteClick = { favoriteItem ->
                        viewModel.removeFromFavorites(favoriteItem)
                        viewModel.showSnackbar(
                            message = removedMessage,
                            actionLabel = undoLabel,
                            onActionPerformed = {
                                viewModel.restoreFavorites(favoriteItem)
                                isItemVisible = true
                            }
                        )
                        isItemVisible = false
                    },
                    isFavorite = true,
                    onClick = {
                        navController.navigate(
                            Routes.FixtureDetails.createRoute(item.fixtureId)
                        )
                    },
                )
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun FavoriteItemCard(
    item: FavoriteItem,
    onFavoriteClick: (FavoriteItem) -> Unit = {},
    isFavorite: Boolean,
    onClick: () -> Unit,
    context: android.content.Context = LocalContext.current,
) {
    val homeTeamDetails = TeamDetails(item.hLogoPath, item.homeTeam)
    val awayTeamDetails = TeamDetails(item.aLogoPath, item.awayTeam)
    val statusColor =
        if (item.color != Color.Unspecified.toArgb()) Color(item.color) else Color.Unspecified

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clickable(
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = VoltLime.copy(alpha = 0.12f))
            ),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, ObsidianHairline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MatchHeader(
                league = item.league?.split(",")?.firstOrNull() ?: stringResource(R.string.unknown_league),
                leagueLogo = item.leagueLogo,
                date = DateUtils.formatRelativeDate(context, item.mDate),
                isFavorite = isFavorite,
                onFavoriteClick = { onFavoriteClick(item) },
            )

            TeamsRow(
                homeTeam = homeTeamDetails,
                awayTeam = awayTeamDetails,
                matchTime = item.mTime ?: "TBD",
                score = null,
                statusColor = statusColor,
                matchStatus = item.mStatus
            )

            MatchStatusRow(pick = item.pick)
        }
    }
}
