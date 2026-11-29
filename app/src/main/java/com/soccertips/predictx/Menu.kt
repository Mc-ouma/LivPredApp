package com.soccertips.predictx

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import timber.log.Timber

@Composable
fun Menu(onNavigateToSubscription: (() -> Unit)? = null) {
        var expanded by remember { mutableStateOf(false) }
        var showFeedback by remember { mutableStateOf(false) }
        var showAboutUs by remember { mutableStateOf(false) }
        var showLanguagePicker by remember { mutableStateOf(false) }
        val context = LocalContext.current

        Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                IconButton(onClick = { expanded = true }) {
                        Icon(
                                Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.more_options),
                                tint = MaterialTheme.colorScheme.primary
                        )
                }
                DropdownMenu(
                        expanded = expanded,
                        shape = MaterialTheme.shapes.small,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        onDismissRequest = { expanded = false }
                ) {
                        Text(stringResource(R.string.menu_preferences), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelSmall)
                        DropdownMenuItem(
                                text = { Text(stringResource(R.string.language)) },
                                onClick = {
                                        showLanguagePicker = true
                                        expanded = false
                                },
                                leadingIcon = {
                                        Icon(
                                                Icons.Outlined.Language,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                        )
                                },
                        )
                        if (onNavigateToSubscription != null) {
                                DropdownMenuItem(
                                        text = { Text(stringResource(R.string.remove_ads)) },
                                        onClick = {
                                                expanded = false
                                                onNavigateToSubscription()
                                        },
                                        leadingIcon = {
                                                Icon(
                                                        Icons.Outlined.Star,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                )
                                        }
                                )
                        }
                        HorizontalDivider()
                        Text(stringResource(R.string.menu_support), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelSmall)
                        DropdownMenuItem(
                                text = { Text(stringResource(R.string.send_feedback)) },
                                onClick = { expanded = false; showFeedback = true },
                                leadingIcon = {
                                        Icon(
                                                Icons.Outlined.Email,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                        )
                                },
                        )
                        DropdownMenuItem(
                                text = { Text(stringResource(R.string.telegram)) },
                                onClick = {
                                        val intent =
                                                Intent(Intent.ACTION_VIEW).apply {
                                                        data =
                                                                "https://t.me/+SlbFLBrgmVJiMQiG".toUri()
                                                }
                                        context.startActivitySafely(intent)
                                        expanded = false
                                },
                                leadingIcon = {
                                        Icon(
                                                Icons.Outlined.Groups,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                        )
                                }
                        )
                        DropdownMenuItem(
                                text = { Text(stringResource(R.string.share)) },
                                onClick = {
                                        expanded = false
                                        launchShare(
                                                context,
                                                "Check out AI ScoreCast, the best football prediction app. "
                                        )
                                },
                                leadingIcon = {
                                        Icon(
                                                Icons.Outlined.Share,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                        )
                                }
                        )
                        DropdownMenuItem(
                                text = { Text(stringResource(R.string.privacy_policy)) },
                                onClick = {
                                        openPrivacyPolicy(context)
                                        expanded = false
                                },
                                leadingIcon = {
                                        Icon(
                                                Icons.Outlined.Policy,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                        )
                                }
                        )
                        DropdownMenuItem(
                                text = { Text(stringResource(R.string.about_us)) },
                                onClick = { expanded = false; showAboutUs = true },
                                leadingIcon = {
                                        Icon(
                                                Icons.Outlined.Groups,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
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

}

private fun launchShare(context: Context, text: String) {
        val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(
                        Intent.EXTRA_TEXT,
                        text + "https://play.google.com/store/apps/details?id=com.soccertips.predictx"
                )
                type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, null)
        context.startActivitySafely(shareIntent)
}

/**
 * Safely starts an activity, catching common exceptions that may occur when starting intents.
 * Uses a chooser for VIEW intents to avoid issues with apps that have non-exported activities.
 */
internal fun Context.startActivitySafely(intent: Intent): Boolean {
        return try {
                // For VIEW intents, use a chooser to let the user select the app
                // This avoids SecurityException when an app intercepts URLs but doesn't export its activity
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
                // Fallback: try with chooser if we haven't already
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
                                "https://predictd.blogspot.com/2025/04/data-custom-classbody-data-custom.html".toUri()
                }
        context.startActivitySafely(intent)
}
