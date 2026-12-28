package com.soccertips.predictx

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soccertips.predictx.admob.isUserSubscribed
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.ThemeMode
import com.soccertips.predictx.ui.theme.ThemePreferences
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeBorder
import com.soccertips.predictx.ui.theme.VoltLimeSurface
import java.util.Locale
import timber.log.Timber

@Composable
fun Menu(
    onNavigateToSubscription: (() -> Unit)? = null,
    onNavigateToAbout: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    var showFeedback by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    val currentThemeMode by ThemePreferences.themeMode.collectAsStateWithLifecycle()
    val isSubscribed = isUserSubscribed()
    val context = LocalContext.current
    val shareMessage = stringResource(R.string.share_fultra_message)

    val notificationsEnabled = remember(expanded) {
        try {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        } catch (_: Exception) {
            true
        }
    }
    val currentLanguageCode = remember(expanded) {
        context.resources.configuration.locales[0]?.language?.uppercase(Locale.ROOT) ?: "EN"
    }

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
            modifier = Modifier.widthIn(min = 230.dp),
            shape = MaterialTheme.shapes.small,
            containerColor = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianHairline),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            onDismissRequest = { expanded = false }
        ) {
            // Section 1: Preferences
            Text(
                text = stringResource(R.string.menu_preferences).uppercase(),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = FultraMonoLabel.copy(fontSize = 10.sp),
                color = SwissSubtle
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.select_theme), color = SwissWhite) },
                leadingIcon = {
                    val themeIcon = when (currentThemeMode) {
                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                    }
                    Icon(themeIcon, contentDescription = null, tint = VoltLime, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    val modeLabel = when (currentThemeMode) {
                        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                        ThemeMode.DARK -> stringResource(R.string.theme_dark)
                    }
                    MenuStatusBadge(text = modeLabel.uppercase())
                },
                onClick = {
                    showThemePicker = true
                    expanded = false
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.language), color = SwissWhite) },
                leadingIcon = {
                    Icon(Icons.Outlined.Language, contentDescription = null, tint = VoltLime, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    MenuStatusBadge(text = currentLanguageCode)
                },
                onClick = {
                    showLanguagePicker = true
                    expanded = false
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_notifications), color = SwissWhite) },
                leadingIcon = {
                    Icon(
                        imageVector = if (notificationsEnabled) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff,
                        contentDescription = null,
                        tint = if (notificationsEnabled) VoltLime else SwissSubtle,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    MenuStatusBadge(
                        text = stringResource(
                            if (notificationsEnabled) R.string.menu_status_on else R.string.menu_status_off
                        ).uppercase(),
                        accent = notificationsEnabled
                    )
                },
                onClick = {
                    expanded = false
                    openNotificationSettings(context)
                },
            )

            // Section 2: Membership
            if (onNavigateToSubscription != null) {
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(
                                if (isSubscribed) R.string.menu_premium_active else R.string.subscription_title
                            ),
                            color = SwissWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Star,
                            contentDescription = null,
                            tint = VoltLime,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        Box(
                            modifier = Modifier
                                .background(if (isSubscribed) VoltLimeSurface else VoltLime)
                                .border(1.dp, if (isSubscribed) VoltLimeBorder else VoltLime)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "PRO",
                                style = FultraMonoLabel.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = if (isSubscribed) VoltLime else OnVoltLime
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onNavigateToSubscription()
                    }
                )
            }

            // Section 3: Support & About
            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            Text(
                text = stringResource(R.string.menu_support).uppercase(),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = FultraMonoLabel.copy(fontSize = 10.sp),
                color = SwissSubtle
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.send_feedback), color = SwissWhite) },
                leadingIcon = {
                    Icon(Icons.Outlined.Email, contentDescription = null, tint = SwissMuted, modifier = Modifier.size(18.dp))
                },
                onClick = {
                    expanded = false
                    showFeedback = true
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share), color = SwissWhite) },
                leadingIcon = {
                    Icon(Icons.Outlined.Share, contentDescription = null, tint = SwissMuted, modifier = Modifier.size(18.dp))
                },
                onClick = {
                    expanded = false
                    launchShare(context, shareMessage)
                }
            )
            if (onNavigateToAbout != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_about_and_guide), color = SwissWhite) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = SwissMuted, modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        expanded = false
                        onNavigateToAbout()
                    },
                )
            }
        }
    }

    if (showFeedback) {
        Feedback(onDismiss = { showFeedback = false })
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(onDismiss = { showLanguagePicker = false })
    }

    if (showThemePicker) {
        ThemePickerDialog(onDismiss = { showThemePicker = false })
    }
}

@Composable
private fun MenuStatusBadge(text: String, accent: Boolean = false) {
    Box(
        modifier = Modifier
            .background(if (accent) VoltLimeSurface else ObsidianVoid)
            .border(1.dp, if (accent) VoltLimeBorder else ObsidianHairline)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = FultraMonoLabel.copy(fontSize = 9.sp),
            color = if (accent) VoltLime else SwissMuted
        )
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    if (!context.startActivitySafely(intent)) {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = "package:${context.packageName}".toUri()
        }
        context.startActivitySafely(fallback)
    }
}

internal fun launchShare(context: Context, text: String) {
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
