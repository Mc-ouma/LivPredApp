package com.soccertips.predictx

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime

@Composable
fun AboutUs(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val versionName = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "Unknown"
    } catch (_: Exception) {
        "Unknown"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.launcher),
                    contentDescription = stringResource(R.string.app_icon),
                    modifier = Modifier
                        .size(40.dp)
                        .border(1.dp, ObsidianHairline)
                )
                Column {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.sp),
                        color = SwissWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.brand_tagline),
                        style = FultraMonoLabel,
                        color = VoltLime
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)

                Text(
                    text = stringResource(R.string.about_fultra_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SwissMuted
                )

                Text(
                    text = stringResource(R.string.about_features_heading),
                    style = FultraMonoLabel,
                    color = SwissWhite
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FeatureChip(stringResource(R.string.feature_match_slate))
                    FeatureChip(stringResource(R.string.feature_goal_metrics))
                    FeatureChip(stringResource(R.string.feature_form_index))
                    FeatureChip(stringResource(R.string.feature_h2h_records))
                    FeatureChip(stringResource(R.string.feature_tactical_lineups))
                    FeatureChip(stringResource(R.string.feature_live_tables))
                }

                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.version_label),
                            style = FultraMonoLabel,
                            color = SwissMuted
                        )
                        Text(
                            text = versionName,
                            style = FultraMonoLabel,
                            color = SwissWhite
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Icon(
                            Icons.Outlined.Email,
                            contentDescription = stringResource(R.string.contact_us),
                            tint = VoltLime,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = "mailto:ouma.monicasales@gmail.com".toUri()
                                    }
                                    context.startActivitySafely(intent)
                                    onDismiss()
                                }
                        )
                        Icon(
                            Icons.Outlined.Policy,
                            contentDescription = stringResource(R.string.privacy_policy),
                            tint = VoltLime,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianHairline)
                ) {
                    Text(
                        text = stringResource(R.string.close).uppercase(),
                        style = FultraMonoLabel,
                        color = SwissWhite
                    )
                }

                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            data = "https://play.google.com/store/apps/details?id=${context.packageName}".toUri()
                        }
                        context.startActivitySafely(intent)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoltLime,
                        contentColor = OnVoltLime
                    ),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        Icons.Outlined.RateReview,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.rate_us).uppercase(),
                        style = FultraMonoLabel,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    )
}

@Composable
private fun FeatureChip(text: String) {
    Box(
        modifier = Modifier
            .background(ObsidianVoid)
            .border(1.dp, ObsidianHairline)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = FultraMonoLabel,
            color = SwissWhite
        )
    }
}
