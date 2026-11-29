package com.soccertips.predictx.ui.favorites

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.res.stringResource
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
import com.soccertips.predictx.ui.theme.LocalCardColors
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

    // Observe SnackbarState changes and show Snackbar
    LaunchedEffect(snackbarData) {
        snackbarData?.let { data ->
            val result =
                snackbarHostState.showSnackbar(
                    message = data.message,
                    actionLabel = data.actionLabel,
                    duration = SnackbarDuration.Short
                )
            when (result) {
                SnackbarResult.ActionPerformed -> {
                    data.onActionPerformed?.invoke()
                }

                SnackbarResult.Dismissed -> {
                    // Do nothing
                }
            }
            viewModel.resetSnackbar()
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refreshFavorites,
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    ) {
        AnimatedContent(
            targetState = uiState,
            transitionSpec = {
                if (targetState is UiState.Success) {
                    fadeIn(animationSpec = tween(durationMillis = 300)) +
                            scaleIn(
                                initialScale = 0.9f,
                                animationSpec = tween(durationMillis = 300)
                            ) togetherWith fadeOut(animationSpec = tween(durationMillis = 200))
                } else {
                    fadeIn(animationSpec = tween(durationMillis = 300)) togetherWith
                            fadeOut(animationSpec = tween(durationMillis = 200))
                }
            }
        ) { uiState ->
            when (uiState) {
                is UiState.Loading -> {
                    LoadingIndicator()
                }

                is UiState.Error -> {
                    ErrorMessage(
                        message = uiState.message,
                        onRetry = { viewModel.loadFavorites() },
                    )
                }

                is UiState.Success -> {
                    val favoriteItems = uiState.data
                    val listState = rememberLazyListState()
                    if (favoriteItems.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            androidx.compose.material3.Text(stringResource(R.string.no_favorite_items))
                            Spacer(Modifier.height(8.dp))
                            androidx.compose.material3.Text(
                                stringResource(R.string.favorites_empty_hint),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            androidx.compose.material3.TextButton(onClick = onBrowseTips) {
                                androidx.compose.material3.Text(stringResource(R.string.browse_tips))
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
    SnackbarHost(snackbarHostState)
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

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = favoriteItems, key = { item -> item.fixtureId }) { item ->
            var isItemVisible by remember { mutableStateOf(true) }
            AnimatedVisibility(
                visible = isItemVisible,
                enter = fadeIn() + slideInVertically(),
                exit =
                    slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = tween(300)
                    ) + fadeOut(animationSpec = tween(300)),
                content = {
                    FavoriteItemCard(
                        item = item,
                        onFavoriteClick = { favoriteItem ->
                            viewModel.removeFromFavorites(favoriteItem) // Remove the item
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
            )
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
    context: android.content.Context = androidx.compose.ui.platform.LocalContext.current,
) {
    val cardColors = LocalCardColors.current
    val homeTeamDetails = TeamDetails(item.hLogoPath, item.homeTeam)
    val awayTeamDetails = TeamDetails(item.aLogoPath, item.awayTeam)
    val statusColor =
        if (item.color != Color.Unspecified.toArgb()) Color(item.color) else Color.Unspecified

    Card(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clickable(
                    onClick = onClick,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple()
                ),
        colors = cardColors,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = androidx.compose.material3.MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header with league info and favorite button
            MatchHeader(
                league = item.league?.split(",")?.firstOrNull() ?: stringResource(R.string.unknown_league),
                leagueLogo = item.leagueLogo,
                date = DateUtils.formatRelativeDate(context, item.mDate),
                isFavorite = isFavorite,
                onFavoriteClick = { onFavoriteClick(item) },
            )

            // Main content - teams and score
            TeamsRow(
                homeTeam = homeTeamDetails,
                awayTeam = awayTeamDetails,
                matchTime = item.mTime ?: "TBD",
                score = null,
                statusColor = statusColor,
                matchStatus = item.mStatus
            )

            // Footer with pick only
            MatchStatusRow(pick = item.pick)
        }
    }
}
