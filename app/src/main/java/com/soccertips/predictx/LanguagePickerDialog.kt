package com.soccertips.predictx

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Language
import androidx.core.os.LocaleListCompat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import timber.log.Timber

/**
 * Data class representing a language option
 */
data class LanguageOption(
        val code: String,
        val nameResId: Int,
        val nativeName: String
)

/**
 * Language picker dialog allowing users to change the app language
 */
@Composable
fun LanguagePickerDialog(onDismiss: () -> Unit) {
        val languages = listOf(
                LanguageOption("", R.string.language_system, "System"),
                LanguageOption("en", R.string.language_english, "English"),
                LanguageOption("es", R.string.language_spanish, "Español"),
                LanguageOption("pt", R.string.language_portuguese, "Português"),
                LanguageOption("fr", R.string.language_french, "Français"),
                LanguageOption("de", R.string.language_german, "Deutsch"),
                LanguageOption("it", R.string.language_italian, "Italiano"),
                LanguageOption("ar", R.string.language_arabic, "العربية"),
                LanguageOption("tr", R.string.language_turkish, "Türkçe"),
                LanguageOption("sw", R.string.language_swahili, "Kiswahili")
        )

        // Get current locale
        val currentLocale = AppCompatDelegate.getApplicationLocales()
        val currentLanguageCode =
                if (currentLocale.isEmpty) "" else currentLocale.toLanguageTags().split("-").firstOrNull() ?: ""

        var selectedLanguage by remember { mutableStateOf(currentLanguageCode) }

        AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
                title = {
                        Text(
                                stringResource(R.string.select_language),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                        )
                },
                text = {
                        LazyColumn {
                                items(
                                        count = languages.size,
                                        key = { index -> languages[index].code }
                                ) { index ->
                                        val language = languages[index]
                                        val isSelected = selectedLanguage == language.code

                                        Row(
                                                modifier = Modifier
                                                        .fillMaxWidth()
                                                        .selectable(
                                                                selected = isSelected,
                                                                onClick = { selectedLanguage = language.code }
                                                        )
                                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                        ) {
                                                Column {
                                                        Text(
                                                                text = language.nativeName,
                                                                style = MaterialTheme.typography.bodyLarge,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        if (language.code.isNotEmpty()) {
                                                                Text(
                                                                        text = stringResource(language.nameResId),
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                        }
                                                }
                                                if (isSelected) {
                                                        Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary
                                                        )
                                                }
                                        }
                                        if (index < languages.size - 1) {
                                                HorizontalDivider(
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                )
                                        }
                                }
                        }
                },
                confirmButton = {
                        Button(
                                onClick = {
                                        setAppLocale(selectedLanguage)
                                        onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = MaterialTheme.shapes.small
                        ) {
                                Text(
                                        stringResource(R.string.ok),
                                        color = MaterialTheme.colorScheme.onPrimary
                                )
                        }
                },
                dismissButton = {
                        TextButton(onClick = onDismiss) {
                                Text(stringResource(R.string.cancel))
                        }
                }
        )
}

/**
 * Sets the app locale using AppCompatDelegate
 * @param languageCode The language code (e.g., "en", "es", "pt") or empty string for system default
 */
private fun setAppLocale(languageCode: String) {
        val localeList = if (languageCode.isEmpty()) {
                LocaleListCompat.getEmptyLocaleList()
        } else {
                LocaleListCompat.forLanguageTags(languageCode)
        }
        AppCompatDelegate.setApplicationLocales(localeList)
        Timber.d("App locale changed to: $languageCode")
}
