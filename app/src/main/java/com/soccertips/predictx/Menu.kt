package com.soccertips.predictx

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.ThemeMode
import com.soccertips.predictx.ui.theme.ThemePreferences
import com.soccertips.predictx.ui.theme.VoltLime
import timber.log.Timber

@Composable
fun Menu(onNavigateToSubscription: (() -> Unit)? = null) {
    var expanded by remember { mutableStateOf(false) }
    var showFeedback by remember { mutableStateOf(false) }
    var showAboutUs by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    val currentThemeMode by ThemePreferences.themeMode.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val shareMessage = stringResource(R.string.share_fultra_message)

    Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                tint = SwissWhite
            )
        }
        DropdownMenu(
            expanded = expanded,
            shape = MaterialTheme.shapes.small,
            containerColor = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianHairline),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            onDismissRequest = { expanded = false }
        ) {
            Text(
                text = stringResource(R.string.menu_preferences).uppercase(),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = FultraMonoLabel,
                color = SwissMuted
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.theme_label), color = SwissWhite) },
                trailingIcon = {
                    val modeLabel = when (currentThemeMode) {
                        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                        ThemeMode.DARK -> stringResource(R.string.theme_dark)
                    }
                    Text(
                        text = modeLabel.uppercase(),
                        style = FultraMonoLabel,
                        color = SwissMuted
                    )
                },
                onClick = {
                    showThemePicker = true
                    expanded = false
                },
                leadingIcon = {
                    val themeIcon = when (currentThemeMode) {
                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                    }
                    Icon(
                        themeIcon,
                        contentDescription = null,
                        tint = VoltLime
                    )
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.language), color = SwissWhite) },
                onClick = {
                    showLanguagePicker = true
                    expanded = false
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Language,
                        contentDescription = null,
                        tint = VoltLime
                    )
                },
            )
            if (onNavigateToSubscription != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.remove_ads), color = SwissWhite) },
                    onClick = {
                        expanded = false
                        onNavigateToSubscription()
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Star,
                            contentDescription = null,
                            tint = VoltLime
                        )
                    }
                )
            }
            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            Text(
                text = stringResource(R.string.menu_support).uppercase(),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = FultraMonoLabel,
                color = SwissMuted
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.send_feedback), color = SwissWhite) },
                onClick = {
                    expanded = false
                    showFeedback = true
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Email,
                        contentDescription = null,
                        tint = SwissMuted
                    )
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share), color = SwissWhite) },
                onClick = {
                    expanded = false
                    launchShare(context, shareMessage)
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Share,
                        contentDescription = null,
                        tint = SwissMuted
                    )
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.privacy_policy), color = SwissWhite) },
                onClick = {
                    openPrivacyPolicy(context)
                    expanded = false
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Policy,
                        contentDescription = null,
                        tint = SwissMuted
                    )
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.about_us), color = SwissWhite) },
                onClick = {
                    expanded = false
                    showAboutUs = true
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        tint = SwissMuted
                    )
                },
            )
        }
    }

    if (showFeedback) {
        Feedback(onDismiss = { showFeedback = false })
    }

    if (showAboutUs) {
        AboutUs(onDismiss = { showAboutUs = false })
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(onDismiss = { showLanguagePicker = false })
    }

    if (showThemePicker) {
        ThemePickerDialog(onDismiss = { showThemePicker = false })
    }
}

private fun launchShare(context: Context, text: String) {
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(
            Intent.EXTRA_TEXT,
            text + "https://play.google.com/store/apps/details?id=${context.packageName}"
        )
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, null)
    context.startActivitySafely(shareIntent)
}

internal fun Context.startActivitySafely(intent: Intent): Boolean {
    return try {
        val launchIntent = if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            Intent.createChooser(intent, null)
        } else {
            intent
        }
        startActivity(launchIntent)
        true
    } catch (e: android.content.ActivityNotFoundException) {
        Timber.tag("Menu").e(e, "No activity found to handle intent: $intent")
        false
    } catch (e: SecurityException) {
        Timber.tag("Menu").e(e, "Security exception when starting intent: $intent")
        try {
            startActivity(Intent.createChooser(intent, null))
            true
        } catch (e2: Exception) {
            Timber.tag("Menu").e(e2, "Fallback also failed for intent: $intent")
            false
        }
    }
}

fun openPrivacyPolicy(context: Context) {
    val intent =
        Intent(Intent.ACTION_VIEW).apply {
            data =
                "https://westilllrise.blogspot.com/2025/04/data-custom-classbody-data-custom.html".toUri()
        }
    context.startActivitySafely(intent)
}
