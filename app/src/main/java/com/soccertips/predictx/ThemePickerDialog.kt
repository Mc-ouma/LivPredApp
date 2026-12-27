package com.soccertips.predictx

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.ThemeMode
import com.soccertips.predictx.ui.theme.ThemePreferences
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeBorder
import com.soccertips.predictx.ui.theme.VoltLimeSurface

private data class ThemeOptionItem(
    val mode: ThemeMode,
    val titleRes: Int,
    val subtitleRes: Int,
    val icon: ImageVector
)

@Composable
fun ThemePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentMode by ThemePreferences.themeMode.collectAsStateWithLifecycle()

    val options = listOf(
        ThemeOptionItem(
            mode = ThemeMode.SYSTEM,
            titleRes = R.string.theme_system,
            subtitleRes = R.string.theme_system_desc,
            icon = Icons.Outlined.BrightnessAuto
        ),
        ThemeOptionItem(
            mode = ThemeMode.LIGHT,
            titleRes = R.string.theme_light,
            subtitleRes = R.string.theme_light_desc,
            icon = Icons.Outlined.LightMode
        ),
        ThemeOptionItem(
            mode = ThemeMode.DARK,
            titleRes = R.string.theme_dark,
            subtitleRes = R.string.theme_dark_desc,
            icon = Icons.Outlined.DarkMode
        )
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        tonalElevation = 0.dp,
        shape = MaterialTheme.shapes.small,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        title = {
            Column {
                Text(
                    text = stringResource(R.string.select_theme).uppercase(),
                    style = FultraMonoLabel,
                    fontWeight = FontWeight.Bold,
                    color = VoltLime
                )
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { option ->
                    val isSelected = currentMode == option.mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) VoltLimeSurface else ObsidianSurface)
                            .border(
                                BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) VoltLimeBorder else ObsidianHairline
                                )
                            )
                            .selectable(
                                selected = isSelected,
                                onClick = {
                                    ThemePreferences.setThemeMode(context, option.mode)
                                    onDismiss()
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .border(1.dp, if (isSelected) VoltLimeBorder else ObsidianHairline),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) VoltLime else SwissMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(option.titleRes),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) VoltLime else SwissWhite
                                )
                                Text(
                                    text = stringResource(option.subtitleRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SwissMuted
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = VoltLime,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.close).uppercase(),
                    style = FultraMonoLabel,
                    fontWeight = FontWeight.Bold,
                    color = SwissMuted
                )
            }
        }
    )
}
