package com.soccertips.predictx.ui.categories

import android.content.Intent
import androidx.activity.compose.LocalActivity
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.soccertips.predictx.R
import com.soccertips.predictx.admob.AdManagerEntryPoint
import com.soccertips.predictx.admob.findActivity
import com.soccertips.predictx.data.model.Announcement
import com.soccertips.predictx.data.model.Category
import com.soccertips.predictx.navigation.Routes
import com.soccertips.predictx.ui.UiState
import com.soccertips.predictx.ui.components.AnnouncementCard
import com.soccertips.predictx.ui.components.LoadingIndicator
import com.soccertips.predictx.ui.fixturedetails.EmptyScreen
import com.soccertips.predictx.ui.fixturedetails.ErrorScreen
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeBorder
import com.soccertips.predictx.ui.theme.VoltLimeSurface
import com.soccertips.predictx.viewmodel.CategoriesViewModel
import dagger.hilt.android.EntryPointAccessors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import timber.log.Timber

@Composable
fun CategoriesScreen(
    navController: NavController,
    viewModel: CategoriesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current

    val interstitialAdManager = remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            AdManagerEntryPoint::class.java
        ).interstitialAdManager()
    }

    val app = context.applicationContext as? com.soccertips.predictx.App
    val isMobileAdsInitialized = app?.isMobileAdsInitialized?.collectAsStateWithLifecycle()?.value == true

    LaunchedEffect(interstitialAdManager, isMobileAdsInitialized) {
        if (!isMobileAdsInitialized) return@LaunchedEffect
        activity?.let { act ->
            interstitialAdManager.setActivityContext(act)

            val isAdReady = interstitialAdManager.isAdReady.value
            val isLoading = interstitialAdManager.isCurrentlyLoading()

            if (!isAdReady && !isLoading) {
                Timber.tag("CategoriesScreen").d("Preloading interstitial ad for later use...")
                interstitialAdManager.loadAdIfNeeded()
            }
        }
    }

    var dismissedAnnouncementIds by remember { mutableStateOf(setOf<String>()) }
    val visibleAnnouncements = announcements.filter { it.id !in dismissedAnnouncementIds }

    when (uiState) {
        is UiState.Loading -> com.soccertips.predictx.ui.components.CategoriesSkeletonGrid()

        is UiState.Error -> {
            val isOnline = remember(uiState) {
                com.soccertips.predictx.network.NetworkUtils.isOnline(context)
            }
            ErrorScreen(
                paddingValues = PaddingValues(0.dp),
                message = stringResource(
                    if (isOnline) R.string.no_categories_available else R.string.no_internet_connection
                ),
                onRetry = { viewModel.retryLoadCategories() }
            )
        }

        is UiState.Success -> {
            val categories = (uiState as UiState.Success<List<Category>>).data
            CategoriesContent(
                navController = navController,
                categories = categories,
                announcements = visibleAnnouncements,
                onDismissAnnouncement = { announcementId ->
                    dismissedAnnouncementIds = dismissedAnnouncementIds + announcementId
                },
                onAnnouncementActionClick = { url ->
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                        context.startActivity(Intent.createChooser(intent, null))
                    } catch (_: Exception) {
                    }
                },
                onCategoryClick = { category ->
                    val encodedUrl = java.net.URLEncoder.encode(category.url, "UTF-8")
                    val targetRoute = Routes.ItemsList.createRoute(encodedUrl)
                    val act = activity ?: context.findActivity()
                    if (act != null) {
                        interstitialAdManager.showInterstitialAdWithCallback(act) {
                            navController.navigate(targetRoute)
                        }
                    } else {
                        navController.navigate(targetRoute)
                    }
                }
            )
        }

        UiState.Empty ->
            EmptyScreen(
                paddingValues = PaddingValues(0.dp),
                message = stringResource(R.string.no_categories_available),
            )

        else -> Unit
    }
}

@Composable
fun CategoriesContent(
    modifier: Modifier = Modifier,
    navController: NavController,
    categories: List<Category>,
    announcements: List<Announcement> = emptyList(),
    onDismissAnnouncement: (String) -> Unit = {},
    onAnnouncementActionClick: (String) -> Unit = {},
    onCategoryClick: (Category) -> Unit = { category ->
        val encodedUrl = java.net.URLEncoder.encode(category.url, "UTF-8")
        navController.navigate(Routes.ItemsList.createRoute(encodedUrl))
    }
) {
    val context = LocalContext.current
    val isSubscribed = remember {
        context.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
            .getBoolean("is_subscribed", false)
    }

    val distinctAnnouncements = remember(announcements) {
        announcements.filter { it.id.isNotBlank() }.distinctBy { it.id.trim() }
    }
    val distinctCategories = remember(categories) {
        categories.filter { it.url.isNotBlank() }.distinctBy { it.uniqueKey }
    }
    val todayLabel = remember {
        LocalDate.now()
            .format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault()))
            .uppercase(Locale.getDefault())
    }

    val layout = com.soccertips.predictx.ui.theme.LocalFultraLayout.current

    LazyVerticalGrid(
        columns = GridCells.Fixed(layout.categoryGridColumns),
        contentPadding = PaddingValues(horizontal = layout.horizontalPadding, vertical = 16.dp),
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Swiss editorial masthead / metadata row
        item(
            key = "swiss_index_header",
            span = { GridItemSpan(maxLineSpan) }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(VoltLime)
                        )
                        Text(
                            text = stringResource(R.string.index_header_label),
                            style = FultraMonoLabel,
                            color = SwissWhite
                        )
                        Text(
                            text = "[${distinctCategories.size.toString().padStart(2, '0')}]",
                            style = FultraMonoLabel,
                            color = VoltLime
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(ObsidianSurface)
                            .border(1.dp, ObsidianHairline)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = todayLabel,
                            style = FultraMonoLabel,
                            color = SwissMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            }
        }

        // Announcements span full width
        items(
            count = distinctAnnouncements.size,
            key = { index -> "announcement_${distinctAnnouncements[index].id.trim()}" },
            span = { GridItemSpan(maxLineSpan) }
        ) { index ->
            val announcement = distinctAnnouncements[index]
            AnnouncementCard(
                announcement = announcement,
                onDismiss = { onDismissAnnouncement(announcement.id) },
                onActionClick = onAnnouncementActionClick
            )
        }

        // Primary lead slate spans full width as editorial hero card
        if (distinctCategories.isNotEmpty()) {
            val leadCategory = distinctCategories.first()
            item(
                key = "hero_${leadCategory.uniqueKey}",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                FeaturedCategoryHeroCard(
                    category = leadCategory,
                    onClick = { onCategoryClick(leadCategory) }
                )
            }
        }

        // Remaining indices in Swiss 2-column flat obsidian grid
        val gridCategories = if (distinctCategories.size > 1) distinctCategories.drop(1) else emptyList()
        items(
            count = gridCategories.size,
            key = { index -> "category_${gridCategories[index].uniqueKey}" },
        ) { index ->
            val category = gridCategories[index]
            CategoryCard(
                category = category,
                indexNumber = index + 2,
                isFeatured = false,
                onClick = { onCategoryClick(category) },
            )
        }

        // Pro ad-free editorial banner for non-subscribers
        if (!isSubscribed) {
            item(
                key = "upgrade_banner",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                UpgradeBannerCard(
                    onClick = { navController.navigate(Routes.Subscription.route) }
                )
            }
        }

        // Informational analytics disclaimer footer
        item(
            key = "analytics_disclaimer",
            span = { GridItemSpan(maxLineSpan) }
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp)) {
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.analytics_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = SwissSubtle
                )
            }
        }
    }
}

@Composable
private fun UpgradeBannerCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, VoltLimeBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(VoltLimeSurface)
                            .border(1.dp, VoltLimeBorder)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "FULTRA PRO",
                            style = FultraMonoLabel,
                            color = VoltLime
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.upgrade_banner_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SwissWhite
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.upgrade_banner_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = SwissMuted
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Button(
                onClick = onClick,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoltLime,
                    contentColor = OnVoltLime
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.upgrade_button).uppercase(),
                    style = FultraMonoLabel,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
