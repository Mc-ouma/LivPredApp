package com.soccertips.predictx

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.soccertips.predictx.navigation.Routes
import com.soccertips.predictx.ui.allgames.AllGamesScreen
import com.soccertips.predictx.ui.categories.CategoriesScreen
import com.soccertips.predictx.ui.components.PagerSettledHaptics
import com.soccertips.predictx.ui.components.SwissPagerIndicatorRail
import com.soccertips.predictx.ui.components.swissPagerPageTransition
import com.soccertips.predictx.ui.favorites.FavoritesScreen
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.LocalFultraLayout
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeSurface
import com.soccertips.predictx.viewmodel.FavoritesViewModel
import com.soccertips.predictx.viewmodel.MainViewModel
import kotlinx.coroutines.launch

sealed class BottomNavScreens(
    open val route: String,
    @StringRes open val title: Int,
    open val selectedIcon: ImageVector,
    open val unselectedIcon: ImageVector,
    open val hasNews: Boolean,
    open val badgeCount: Int? = null
) {
    object Categories :
        BottomNavScreens(
            "categories",
            R.string.home_categories,
            Icons.Filled.GridView,
            Icons.Outlined.GridView,
            false,
            null
        )

    object AllGames :
        BottomNavScreens(
            "all_games",
            R.string.all_games,
            Icons.Filled.SportsSoccer,
            Icons.Outlined.SportsSoccer,
            false,
            null
        )

    data class Favorite(
        override val route: String = "favorites",
        @StringRes override val title: Int = R.string.saved,
        override val selectedIcon: ImageVector = Icons.Filled.Bookmark,
        override val unselectedIcon: ImageVector = Icons.Outlined.BookmarkBorder,
        override val hasNews: Boolean = false,
        override val badgeCount: Int? = null
    ) : BottomNavScreens(route, title, selectedIcon, unselectedIcon, hasNews, badgeCount)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController) {
    val noInternetMessage = stringResource(R.string.no_internet_connection)
    val retryLabel = stringResource(R.string.retry)
    val favoritesViewModel: FavoritesViewModel = hiltViewModel()
    val favoriteCount by
        favoritesViewModel.favoriteCount.collectAsStateWithLifecycle(initialValue = 0)
    val mainViewModel: MainViewModel = hiltViewModel()
    val networkUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val items =
        listOf(
            BottomNavScreens.Categories,
            BottomNavScreens.AllGames,
            BottomNavScreens.Favorite(badgeCount = favoriteCount),
        )
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val pagerState = rememberPagerState { items.size }
    val selectedItemIndex = pagerState.currentPage
    val scope = rememberCoroutineScope()

    BackHandler(enabled = pagerState.currentPage != 0) {
        scope.launch { pagerState.animateScrollToPage(0) }
    }

    LaunchedEffect(networkUiState, noInternetMessage, retryLabel) {
        if (networkUiState is MainViewModel.UiState.NetworkError) {
            val result =
                snackbarHostState.showSnackbar(
                    message = noInternetMessage,
                    actionLabel = retryLabel,
                    duration = SnackbarDuration.Long
                )
            if (result == SnackbarResult.ActionPerformed) {
                mainViewModel.retryNetworkOperation()
            }
        } else {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    PagerSettledHaptics(pagerState)

    val layout = LocalFultraLayout.current

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = ObsidianVoid,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.padding(16.dp))
        },
        topBar = {
            HomeTopBar(
                selectedItemIndex = selectedItemIndex,
                scrollBehavior = scrollBehavior,
                navController = navController
            )
        },
        bottomBar = {
            if (!layout.useNavigationRail) {
                SwissBottomNavBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurface)
                        .navigationBarsPadding(),
                    pagerState = pagerState,
                    onItemSelected = { index ->
                        scope.launch { pagerState.animateScrollToPage(index) }
                    },
                    items = items
                )
            }
        },
        content = { padding ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding)
            ) {
                if (layout.useNavigationRail) {
                    SwissNavigationRail(
                        pagerState = pagerState,
                        onItemSelected = { index ->
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        items = items
                    )
                }
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.weight(1f)
                ) { page ->
                    Box(modifier = Modifier.swissPagerPageTransition(pagerState, page, minAlpha = 0.65f)) {
                        when (page) {
                            0 -> CategoriesScreen(navController = navController)
                            1 -> AllGamesScreen(
                                navController = navController,
                                isVisible = pagerState.currentPage == 1
                            )
                            2 -> FavoritesScreen(
                                navController = navController,
                                onBrowseTips = { scope.launch { pagerState.animateScrollToPage(0) } }
                            )
                        }
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTopBar(
    modifier: Modifier = Modifier,
    selectedItemIndex: Int,
    scrollBehavior: TopAppBarScrollBehavior,
    navController: NavController? = null
) {
    val sectionLabel = when (selectedItemIndex) {
        0 -> stringResource(R.string.categories).uppercase()
        1 -> stringResource(R.string.all_games).uppercase()
        else -> stringResource(R.string.saved).uppercase()
    }

    Column(modifier = modifier.background(ObsidianVoid)) {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.launcher),
                        contentDescription = stringResource(R.string.app_logo),
                        modifier = Modifier
                            .size(26.dp)
                            .border(1.dp, ObsidianHairline)
                    )
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.titleLarge.copy(
                            letterSpacing = 2.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = SwissWhite
                    )
                    Text(
                        text = "/",
                        style = FultraMonoLabel,
                        color = ObsidianHairline
                    )
                    Text(
                        text = sectionLabel,
                        style = FultraMonoLabel,
                        color = SwissMuted
                    )
                }
            },
            actions = {
                Menu(
                    onNavigateToSubscription = navController?.let {
                        { it.navigate(Routes.Subscription.route) }
                    },
                    onNavigateToAbout = navController?.let {
                        { it.navigate(Routes.About.route) }
                    }
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = ObsidianVoid,
                scrolledContainerColor = ObsidianVoid,
                titleContentColor = SwissWhite,
                actionIconContentColor = SwissWhite
            ),
            scrollBehavior = scrollBehavior
        )
        HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
    }
}

@Composable
private fun SwissBottomNavBar(
    modifier: Modifier = Modifier,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onItemSelected: (Int) -> Unit,
    items: List<BottomNavScreens>
) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Column(modifier = modifier) {
        // Continuous finger-tracked 2dp Volt Lime top indicator rail
        SwissPagerIndicatorRail(
            pagerState = pagerState,
            pageCount = items.size,
            height = 2.dp,
            trackColor = ObsidianHairline,
            indicatorColor = VoltLime
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val pageOffset = kotlin.math.abs(
                    (pagerState.currentPage - index) + pagerState.currentPageOffsetFraction
                ).coerceIn(0f, 1f)
                val activeFraction = 1f - pageOffset
                val isSelected = pagerState.currentPage == index
                val contentColor = androidx.compose.ui.graphics.lerp(SwissSubtle, VoltLime, activeFraction)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = VoltLime.copy(alpha = 0.15f)),
                            onClick = {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(
                                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                    )
                                }
                                onItemSelected(index)
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = stringResource(item.title),
                            tint = contentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(item.title).uppercase(),
                            style = FultraMonoLabel.copy(
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val count = item.badgeCount
                        if (count != null && count > 0) {
                            Box(
                                modifier = Modifier
                                    .background(if (isSelected) VoltLime else ObsidianVoid)
                                    .border(
                                        1.dp,
                                        if (isSelected) VoltLime else ObsidianHairline
                                    )
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = count.toString().padStart(2, '0'),
                                    style = FultraMonoLabel.copy(fontSize = 9.sp),
                                    color = if (isSelected) OnVoltLime else SwissMuted
                                )
                            }
                        }
                    }
                }

                if (index < items.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(ObsidianHairline)
                    )
                }
            }
        }
    }
}

/**
 * Swiss Editorial vertical navigation rail for unfolded foldables, tablets, Chromebooks,
 * and Android XR spatial panels (>= 600dp wide).
 */
@Composable
private fun SwissNavigationRail(
    pagerState: androidx.compose.foundation.pager.PagerState,
    onItemSelected: (Int) -> Unit,
    items: List<BottomNavScreens>,
    modifier: Modifier = Modifier
) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(ObsidianSurface)
    ) {
        Column(
            modifier = Modifier
                .width(88.dp)
                .fillMaxHeight()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = pagerState.currentPage == index
                val contentColor = if (isSelected) VoltLime else SwissSubtle

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .background(if (isSelected) VoltLimeSurface else Color.Transparent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = VoltLime.copy(alpha = 0.15f)),
                            onClick = {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(
                                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                    )
                                }
                                onItemSelected(index)
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(if (isSelected) VoltLime else Color.Transparent)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = stringResource(item.title),
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(item.title).uppercase(),
                            style = FultraMonoLabel.copy(
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val count = item.badgeCount
                        if (count != null && count > 0) {
                            Box(
                                modifier = Modifier
                                    .background(if (isSelected) VoltLime else ObsidianVoid)
                                    .border(1.dp, if (isSelected) VoltLime else ObsidianHairline)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = count.toString().padStart(2, '0'),
                                    style = FultraMonoLabel.copy(fontSize = 9.sp),
                                    color = if (isSelected) OnVoltLime else SwissMuted
                                )
                            }
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(ObsidianHairline)
        )
    }
}
