package com.soccertips.predictx.ui.about

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.google.android.ump.ConsentInformation
import com.google.android.ump.UserMessagingPlatform
import com.soccertips.predictx.Feedback
import com.soccertips.predictx.R
import com.soccertips.predictx.admob.findActivity
import com.soccertips.predictx.launchShare
import com.soccertips.predictx.openPrivacyPolicy
import com.soccertips.predictx.startActivitySafely
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.LocalFultraLayout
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
import kotlinx.coroutines.launch
import timber.log.Timber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(navController: NavController) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val layout = LocalFultraLayout.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showFeedback by remember { mutableStateOf(false) }

    val (versionName, versionCode) = remember(context) {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            (info.versionName ?: "3.0.0") to PackageInfoCompat.getLongVersionCode(info)
        } catch (_: Exception) {
            "3.0.0" to 0L
        }
    }

    val isPrivacyOptionsRequired = remember(context) {
        try {
            UserMessagingPlatform.getConsentInformation(context)
                .privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        } catch (_: Exception) {
            false
        }
    }

    val copiedMessage = stringResource(R.string.about_version_copied)
    val shareMessage = stringResource(R.string.share_fultra_message)
    val widthModifier = if (layout.maxFocusedContentWidth != Dp.Unspecified) {
        Modifier.widthIn(max = layout.maxFocusedContentWidth)
    } else {
        Modifier
    }

    Scaffold(
        containerColor = ObsidianVoid,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.background(ObsidianVoid)) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name).uppercase(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    letterSpacing = 2.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = SwissWhite
                            )
                            Text(text = "/", style = FultraMonoLabel, color = ObsidianHairline)
                            Text(
                                text = stringResource(R.string.about_section_label),
                                style = FultraMonoLabel,
                                color = SwissMuted
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = SwissWhite
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianVoid,
                        scrolledContainerColor = ObsidianVoid
                    )
                )
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = widthModifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Identity Card + Tap-to-Copy Build Diagnostics
                AboutIdentityCard(
                    versionName = versionName,
                    versionCode = versionCode,
                    onCopyDiagnostics = {
                        val diagnostics =
                            "Fultra v$versionName (Build $versionCode) · Android ${Build.VERSION.RELEASE} (${Build.MODEL})"
                        val clipboard =
                            context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Fultra Version", diagnostics))
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = copiedMessage,
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                )

                // 2. Pick Symbol Key (High-utility quick legend)
                AboutSectionHeader(title = stringResource(R.string.about_symbol_key_heading))
                AboutSymbolKeyCard()

                // 3. How Signals Work (Transparency & Methodology)
                AboutSectionHeader(title = stringResource(R.string.about_methodology_heading))
                AboutMethodologyCard()

                // 4. Support, Privacy & Community Actions
                AboutSectionHeader(title = stringResource(R.string.about_support_heading))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = ObsidianSurface,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, ObsidianHairline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AboutActionRow(
                            icon = Icons.Outlined.Email,
                            title = stringResource(R.string.send_feedback),
                            subtitle = stringResource(R.string.about_feedback_subtitle),
                            onClick = { showFeedback = true }
                        )
                        if (isPrivacyOptionsRequired && activity != null) {
                            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                            AboutActionRow(
                                icon = Icons.Outlined.PrivacyTip,
                                title = stringResource(R.string.about_ad_privacy),
                                subtitle = stringResource(R.string.about_ad_privacy_subtitle),
                                onClick = {
                                    UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                                        if (formError != null) {
                                            Timber.w("UMP privacy form error: ${formError.message}")
                                        }
                                    }
                                }
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                        AboutActionRow(
                            icon = Icons.Outlined.Policy,
                            title = stringResource(R.string.privacy_policy),
                            subtitle = stringResource(R.string.about_privacy_subtitle),
                            onClick = { openPrivacyPolicy(context) }
                        )
                        HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                        AboutActionRow(
                            icon = Icons.Outlined.RateReview,
                            title = stringResource(R.string.rate_us),
                            subtitle = stringResource(R.string.about_rate_subtitle),
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    data = "https://play.google.com/store/apps/details?id=${context.packageName}".toUri()
                                }
                                context.startActivitySafely(intent)
                            }
                        )
                        HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                        AboutActionRow(
                            icon = Icons.Outlined.Share,
                            title = stringResource(R.string.share),
                            subtitle = stringResource(R.string.about_share_subtitle),
                            onClick = { launchShare(context, shareMessage) }
                        )
                    }
                }

                // 5. Editorial Notice Footer
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = ObsidianSurfaceHigh,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, ObsidianHairline)
                ) {
                    Text(
                        text = stringResource(R.string.about_editorial_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = SwissMuted,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showFeedback) {
        Feedback(onDismiss = { showFeedback = false })
    }
}

@Composable
private fun AboutIdentityCard(
    versionName: String,
    versionCode: Long,
    onCopyDiagnostics: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, ObsidianHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(VoltLime)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.launcher),
                        contentDescription = stringResource(R.string.app_icon),
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, ObsidianHairline)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.app_name).uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                letterSpacing = 2.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = SwissWhite
                        )
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = FultraMonoLabel,
                            color = VoltLime
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.about_fultra_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SwissMuted
                )

                Row(
                    modifier = Modifier
                        .background(ObsidianVoid)
                        .border(1.dp, ObsidianHairline)
                        .clickable(onClick = onCopyDiagnostics)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (versionCode > 0L) {
                            "V$versionName · BUILD $versionCode"
                        } else {
                            "V$versionName"
                        },
                        style = FultraMonoLabel.copy(fontSize = 10.sp),
                        color = SwissWhite
                    )
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.about_copy_version),
                        tint = VoltLime,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSectionHeader(title: String) {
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
            text = title.uppercase(),
            style = FultraMonoLabel,
            color = SwissMuted
        )
    }
}

@Composable
private fun AboutSymbolKeyCard() {
    val rows = listOf(
        ("1" to stringResource(R.string.symbol_desc_home)) to ("X" to stringResource(R.string.symbol_desc_draw)),
        ("2" to stringResource(R.string.symbol_desc_away)) to ("1X" to stringResource(R.string.symbol_desc_home_draw)),
        ("X2" to stringResource(R.string.symbol_desc_away_draw)) to ("12" to stringResource(R.string.symbol_desc_home_away)),
        ("O1.5 / O2.5" to stringResource(R.string.symbol_desc_over)) to ("U2.5 / U3.5" to stringResource(R.string.symbol_desc_under)),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, ObsidianHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { idx, (left, right) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SymbolCell(code = left.first, label = left.second, modifier = Modifier.weight(1f))
                    SymbolCell(code = right.first, label = right.second, modifier = Modifier.weight(1f))
                }
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SymbolPill("1X + O1.5")
                Text(
                    text = stringResource(R.string.symbol_desc_combo),
                    style = MaterialTheme.typography.bodySmall,
                    color = SwissMuted
                )
            }
        }
    }
}

@Composable
private fun SymbolCell(code: String, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SymbolPill(code)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SwissMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SymbolPill(code: String) {
    Box(
        modifier = Modifier
            .background(VoltLimeSurface)
            .border(1.dp, VoltLimeBorder)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = code,
            style = FultraMonoLabel.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = VoltLime,
            maxLines = 1
        )
    }
}

@Composable
private fun AboutMethodologyCard() {
    val items = listOf(
        Triple("01", stringResource(R.string.about_method_feeds_title), stringResource(R.string.about_method_feeds_desc)),
        Triple("02", stringResource(R.string.about_method_stats_title), stringResource(R.string.about_method_stats_desc)),
        Triple("03", stringResource(R.string.about_method_live_title), stringResource(R.string.about_method_live_desc)),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, ObsidianHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, (num, title, desc) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = num,
                        style = FultraMonoLabel.copy(fontWeight = FontWeight.Bold),
                        color = VoltLime
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = SwissWhite
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = SwissMuted
                        )
                    }
                }
                if (index < items.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                }
            }
        }
    }
}

@Composable
private fun AboutActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = VoltLime,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = SwissWhite
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SwissSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = SwissSubtle,
            modifier = Modifier.size(18.dp)
        )
    }
}
