package com.soccertips.predictx

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.soccertips.predictx.data.model.Category
import com.soccertips.predictx.navigation.Routes
import com.soccertips.predictx.ui.about.AboutScreen
import com.soccertips.predictx.ui.UiState
import com.soccertips.predictx.ui.categories.CategoriesScreen
import com.soccertips.predictx.ui.favorites.FavoritesScreen
import com.soccertips.predictx.ui.fixturedetails.FixtureDetailsScreen
import com.soccertips.predictx.ui.items.ItemsListScreen
import com.soccertips.predictx.ui.subscription.SubscriptionScreen
import com.soccertips.predictx.ui.team.TeamScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soccertips.predictx.viewmodel.CategoriesViewModel
import com.soccertips.predictx.viewmodel.SharedViewModel
import java.net.URLDecoder

@RequiresApi(Build.VERSION_CODES.S)
@Composable
fun AppNavigation(
    fixtureId: String? = null,
    forceNavigate: Boolean = false,
    pendingReportNav: MainActivity.PendingReportNavigation? = null,
    onReportNavConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val categoriesViewModel: CategoriesViewModel = hiltViewModel()
    val uiState by categoriesViewModel.uiState.collectAsStateWithLifecycle()
    val sharedViewModel: SharedViewModel = hiltViewModel()
    val context = LocalContext.current

    // Check for pending navigation from notification
    val activity = LocalActivity.current as MainActivity
    val pendingFixtureId = remember {
        mutableStateOf(activity.sharedPrefs.getString("pending_navigation_fixture_id", null))
    }

    // Check for pending category navigation from betting success notification
    val pendingCategoryUrl = remember {
        mutableStateOf(activity.sharedPrefs.getString("pending_navigation_category_url", null))
    }
    val pendingFromBettingSuccess = remember {
        mutableStateOf(
            activity.sharedPrefs.getBoolean("pending_navigation_from_betting_success", false)
        )
    }

    // If there's a pending navigation, use it; otherwise use the provided fixture ID
    val targetFixtureId = remember { mutableStateOf(pendingFixtureId.value ?: fixtureId) }

    // UI error handling — Swiss flat dialog without promotional redirects
    if (uiState is UiState.Error) {
        val errorMessage = (uiState as UiState.Error).message
        AlertDialog(
            onDismissRequest = { categoriesViewModel.retryLoadCategories() },
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            shape = androidx.compose.material3.MaterialTheme.shapes.small,
            title = {
                Text(
                    stringResource(R.string.information).uppercase(),
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    errorMessage,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { categoriesViewModel.retryLoadCategories() },
                    shape = androidx.compose.material3.MaterialTheme.shapes.small
                ) {
                    Text(stringResource(R.string.retry).uppercase())
                }
            }
        )
    }

    NavHost(
        navController = navController,
        enterTransition = {
            fadeIn(animationSpec = tween(300, easing = LinearEasing)) +
                    slideIntoContainer(
                        animationSpec = tween(300, easing = EaseIn),
                        towards = AnimatedContentTransitionScope.SlideDirection.Start
                    )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(300, easing = LinearEasing)) +
                    slideOutOfContainer(
                        animationSpec = tween(300, easing = EaseOut),
                        towards = AnimatedContentTransitionScope.SlideDirection.End
                    )
        },
        startDestination = Routes.Splash.route
    ) {
        // Splash Screen
        composable(Routes.Splash.route) {
            SplashScreen(
                navController = navController,
                initialFixtureId = fixtureId,
                onSplashCompleted = { sharedViewModel.markSplashCompleted() },
            )
        }

        composable(Routes.Home.route) { HomeScreen(navController = navController) }
        composable(Routes.Categories.route) { CategoriesScreen(navController = navController) }
        composable(Routes.Favorites.route) {
            FavoritesScreen(navController = navController, onBrowseTips = {
                navController.navigate(Routes.Home.route) {
                    popUpTo(Routes.Home.route) { inclusive = true }
                    launchSingleTop = true
                }
            })
        }

        composable(
            Routes.ItemsList.route,
            arguments =
                listOf(navArgument("categoryId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getString("categoryId") ?: ""
            val decodeUrl = URLDecoder.decode(categoryId, "UTF-8")
            if (uiState is UiState.Success) {
                val categories = (uiState as UiState.Success<List<Category>>).data
                ItemsListScreen(
                    navController = navController,
                    categoryId = decodeUrl,
                    categories = categories,
                )
            }
        }
        composable(
            Routes.FixtureDetails.route,
            arguments =
                listOf(navArgument("fixtureId") { type = NavType.Companion.StringType }),
            deepLinks =
                listOf(
                    navDeepLink {
                        uriPattern = "app://com.soccertips.predictx/fixture/{fixtureId}"
                        action = Intent.ACTION_VIEW
                    }
                ),
        ) { backStackEntry ->
            val fixtureIdArgument = backStackEntry.arguments?.getString("fixtureId") ?: ""

            FixtureDetailsScreen(
                navController = navController,
                fixtureId = fixtureIdArgument,
            )
        }
        composable(Routes.Subscription.route) {
            SubscriptionScreen(navController = navController)
        }
        composable(Routes.About.route) {
            AboutScreen(navController = navController)
        }
        composable(
            Routes.TeamDetails.route,
            arguments =
                listOf(
                    navArgument("teamId") { type = NavType.Companion.StringType },
                    navArgument("leagueId") { type = NavType.Companion.StringType },
                    navArgument("season") { type = NavType.Companion.StringType }
                ),
        ) { backStackEntry ->
            val teamId = backStackEntry.arguments?.getString("teamId") ?: ""
            val leagueId = backStackEntry.arguments?.getString("leagueId") ?: ""
            val season = backStackEntry.arguments?.getString("season") ?: ""

            TeamScreen(
                navController = navController,
                teamId = teamId,
                leagueId = leagueId,
                season = season,
            )
        }
    }
    // Handle deep links after splash screen - improved to handle pending navigation and forced
    // navigation
    val shouldForceNavigate = remember {
        mutableStateOf(
            forceNavigate ||
                    activity.sharedPrefs.getBoolean("force_navigate_from_foreground", false)
        )
    }

    // Clear the force navigate flag after reading it
    if (activity.sharedPrefs.getBoolean("force_navigate_from_foreground", false)) {
        activity.sharedPrefs.edit { remove("force_navigate_from_foreground") }
    }

    // Handle immediate navigation when forced (from notification click in foreground)
    LaunchedEffect(shouldForceNavigate.value) {
        if (shouldForceNavigate.value && !targetFixtureId.value.isNullOrEmpty()) {
            val idToNavigate = targetFixtureId.value!!

            // Make sure we're not already on this screen
            if (navController.currentDestination?.route !=
                Routes.FixtureDetails.createRoute(idToNavigate)
            ) {
                // First navigate to Home to set it as the back destination
                navController.navigate(Routes.Home.route) {
                    // Clear the back stack
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }

                // Then navigate to FixtureDetails
                navController.navigate(Routes.FixtureDetails.createRoute(idToNavigate, true)) {
                    launchSingleTop = true
                }

                // Clear any pending navigation IDs
                activity.sharedPrefs.edit { remove("pending_navigation_fixture_id") }
                pendingFixtureId.value = null
            }

            shouldForceNavigate.value = false
        }
    }

    // In AppNavigation.kt - Update the second LaunchedEffect block (after splash)
    LaunchedEffect(sharedViewModel.isSplashCompleted) {
        if (!shouldForceNavigate.value && sharedViewModel.isSplashCompleted) {
            val idToNavigate = targetFixtureId.value

            if (!idToNavigate.isNullOrEmpty() &&
                navController.currentDestination?.route !=
                Routes.FixtureDetails.createRoute(idToNavigate)
            ) {
                // First navigate to Home to set it as the back destination
                navController.navigate(Routes.Home.route) {
                    // Clear the back stack
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }

                // Then navigate to FixtureDetails
                navController.navigate(Routes.FixtureDetails.createRoute(idToNavigate, true)) {
                    launchSingleTop = true
                }

                // Clear the pending navigation
                if (pendingFixtureId.value != null) {
                    activity.sharedPrefs.edit { remove("pending_navigation_fixture_id") }
                    pendingFixtureId.value = null
                }
            }
        }
    }

    // Handle matchday accuracy report navigation AFTER splash completes (supports both cold start & warm tap)
    LaunchedEffect(sharedViewModel.isSplashCompleted, pendingReportNav, pendingFromBettingSuccess.value) {
        if (!sharedViewModel.isSplashCompleted) return@LaunchedEffect

        val categoryUrlToNavigate = pendingReportNav?.categoryUrl?.takeIf { it.isNotBlank() }
            ?: if (pendingFromBettingSuccess.value) pendingCategoryUrl.value else null

        if (!categoryUrlToNavigate.isNullOrEmpty()) {
            val encodedUrl = java.net.URLEncoder.encode(categoryUrlToNavigate, "UTF-8")
            val targetRoute = Routes.ItemsList.createRoute(encodedUrl)

            if (navController.currentDestination?.route != targetRoute) {
                navController.navigate(Routes.Home.route) {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
                navController.navigate(targetRoute) { launchSingleTop = true }
            }

            activity.sharedPrefs.edit {
                remove("pending_navigation_category_url")
                remove("pending_navigation_from_betting_success")
            }
            pendingCategoryUrl.value = null
            pendingFromBettingSuccess.value = false
            onReportNavConsumed()
        }
    }
}
