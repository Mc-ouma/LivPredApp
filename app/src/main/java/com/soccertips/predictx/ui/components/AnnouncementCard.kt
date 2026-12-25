package com.soccertips.predictx.ui.components

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.soccertips.predictx.data.model.Announcement
import com.soccertips.predictx.data.model.AnnouncementType
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.SignalNegative
import com.soccertips.predictx.ui.theme.SignalWarning
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeBorder
import java.util.Locale

private fun getCurrentLanguageCode(): String {
    val appLocales = AppCompatDelegate.getApplicationLocales()
    return if (!appLocales.isEmpty) {
        appLocales.toLanguageTags().split("-").firstOrNull() ?: "en"
    } else {
        Locale.getDefault().language
    }
}

@Composable
fun AnnouncementCard(
    announcement: Announcement,
    onDismiss: () -> Unit,
    onActionClick: ((String) -> Unit)? = null
) {
    val languageCode = remember { getCurrentLanguageCode() }
    val localizedTitle = announcement.getLocalizedTitle(languageCode)
    val localizedMessage = announcement.getLocalizedMessage(languageCode)
    val localizedActionText = announcement.getLocalizedActionText(languageCode)

    val (accentColor, borderColor, icon) = when (announcement.type) {
        AnnouncementType.INFO -> Triple(VoltLime, VoltLimeBorder, Icons.Default.Info)
        AnnouncementType.WARNING -> Triple(SignalWarning, SignalWarning, Icons.Default.Warning)
        AnnouncementType.ERROR -> Triple(SignalNegative, SignalNegative, Icons.Default.Warning)
        AnnouncementType.SUCCESS -> Triple(VoltLime, VoltLimeBorder, Icons.Default.CheckCircle)
        AnnouncementType.UPDATE -> Triple(VoltLime, ObsidianHairline, Icons.Default.Star)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                if (localizedTitle.isNotBlank()) {
                    Text(
                        text = localizedTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = SwissWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Text(
                    text = localizedMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = SwissMuted
                )

                if (localizedActionText != null && announcement.actionUrl != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = { onActionClick?.invoke(announcement.actionUrl) },
                        colors = ButtonDefaults.textButtonColors(contentColor = accentColor)
                    ) {
                        Text(localizedActionText.uppercase(), style = FultraMonoLabel)
                    }
                }
            }

            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss",
                    tint = SwissMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
