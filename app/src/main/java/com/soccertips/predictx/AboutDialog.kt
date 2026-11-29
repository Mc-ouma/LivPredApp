package com.soccertips.predictx

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri

@Composable
fun AboutUs(onDismiss: () -> Unit) {
        val context = LocalContext.current
        AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                properties =
                        DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
                title = {
                        Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                        ) {
                                Text(
                                        "About AI ScoreCast",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                )
                        }
                },
                text = {
                        Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                                Image(
                                        painter = painterResource(id = R.drawable.launcher),
                                        contentDescription = "App Icon",
                                        modifier =
                                                Modifier.size(80.dp)
                                                        .align(Alignment.CenterHorizontally)
                                                        .clip(CircleShape)
                                )

                                Text(
                                        "AI ScoreCast is your premier football prediction app, providing accurate betting tips and predictions for matches worldwide.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                )

                                HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        thickness = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant
                                )

                                Text(
                                        "Our Features:",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                )

                                FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                        FeatureChip("Daily Tips")
                                        FeatureChip("Over/Under")
                                        FeatureChip("BTTS")
                                        FeatureChip("Daily 2 Odds")
                                        FeatureChip("Combo")
                                        FeatureChip("HT/FT")
                                }

                                HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        thickness = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant
                                )

                                Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                ) {
                                        Column {
                                                Text(
                                                        "Version",
                                                        style =
                                                                MaterialTheme.typography
                                                                        .labelMedium,
                                                        color =
                                                                MaterialTheme.colorScheme
                                                                        .onSurfaceVariant
                                                )
                                                Text(
                                                        text =
                                                                try {
                                                                        context.packageManager
                                                                                .getPackageInfo(
                                                                                        context.packageName,
                                                                                        0
                                                                                )
                                                                                .versionName
                                                                } catch (e: Exception) {
                                                                        "Unknown"
                                                                }.toString(),
                                                        style = MaterialTheme.typography.bodyMedium
                                                )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                                Icon(
                                                        Icons.Outlined.Email,
                                                        contentDescription = "Contact us",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier =
                                                                Modifier.size(20.dp).clickable {
                                                                        val intent =
                                                                                Intent(
                                                                                        Intent.ACTION_SENDTO
                                                                                )
                                                                                        .apply {
                                                                                                data =
                                                                                                        "mailto:ouma.monicasales@gmail.com".toUri()
                                                                                        }
                                                                        context.startActivitySafely(
                                                                                intent
                                                                        )
                                                                        onDismiss()
                                                                }
                                                )
                                                Icon(
                                                        Icons.Outlined.Policy,
                                                        contentDescription = "Privacy Policy",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier =
                                                                Modifier.size(20.dp).clickable {
                                                                        openPrivacyPolicy(context)
                                                                        onDismiss()
                                                                }
                                                )
                                        }
                                }
                        }
                },
                confirmButton = {
                        Row(
                                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                        ) {
                                Button(
                                        onClick = {
                                                val intent =
                                                        Intent(Intent.ACTION_VIEW).apply {
                                                                data =
                                                                        "https://play.google.com/store/apps/details?id=com.soccertips.predictx".toUri()
                                                        }
                                                context.startActivitySafely(intent)
                                                onDismiss()
                                        },
                                        colors =
                                                ButtonDefaults.buttonColors(
                                                        containerColor =
                                                                MaterialTheme.colorScheme.primary
                                                ),
                                        shape = MaterialTheme.shapes.small
                                ) {
                                        Icon(
                                                Icons.Outlined.RateReview,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text(
                                                stringResource(R.string.rate_us),
                                                color = MaterialTheme.colorScheme.onPrimary
                                        )
                                }
                                Spacer(modifier = Modifier.size(12.dp))
                                Button(
                                        onClick = onDismiss,
                                        colors =
                                                ButtonDefaults.buttonColors(
                                                        containerColor =
                                                                MaterialTheme.colorScheme.primary
                                                ),
                                        shape = MaterialTheme.shapes.small
                                ) {
                                        Text(
                                                stringResource(R.string.close),
                                                color = MaterialTheme.colorScheme.onPrimary
                                        )
                                }
                        }
                }
        )
}

@Composable
private fun FeatureChip(text: String) {
        Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.padding(end = 4.dp, bottom = 4.dp)
        ) {
                Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
        }
}
