package com.soccertips.predictx

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri

data class ExpandableItem(val title: String, val content: String, var isExpanded: Boolean = false)

@Composable
fun ExpandableList(items: List<ExpandableItem>, onOtherSelected: () -> Unit) {
        var expandedIndex by remember { mutableIntStateOf(-1) }
        LazyColumn {
                items(items.size) { index ->
                        val item = items[index]
                        val isExpanded = expandedIndex == index

                        Column(
                                modifier =
                                        Modifier.animateContentSize(
                                                animationSpec =
                                                        spring(
                                                                dampingRatio =
                                                                        Spring.DampingRatioLowBouncy,
                                                                stiffness =
                                                                        Spring.StiffnessLow
                                                        )
                                        )
                                                .fillMaxWidth()
                                                .clickable {
                                                        if (item.title == "Other") {
                                                                onOtherSelected() // Call the
                                                                // function with
                                                                // parentheses
                                                        } else {
                                                                expandedIndex =
                                                                        if (isExpanded) -1
                                                                        else index
                                                        }
                                                }
                        ) {
                                Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(16.dp)
                                )
                                if (isExpanded && item.title != "Other") {
                                        Text(
                                                text = item.content,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier =
                                                        Modifier.padding(
                                                                start = 16.dp,
                                                                end = 16.dp,
                                                                bottom = 16.dp
                                                        )
                                        )
                                }
                        }
                }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Feedback(onDismiss: () -> Unit) {
        val sheetState = rememberModalBottomSheetState()
        val items =
                listOf(
                        ExpandableItem(
                                "App not responding?",
                                "Kindly ensure you the latest version of the app. Check for the latest version on the Play Store."
                        ),
                        ExpandableItem(
                                "Games not Loading?",
                                "Make sure you have an active internet connection. If the problem persists, please contact us."
                        ),
                        ExpandableItem(
                                "Too many ads?",
                                "We understand! You can subscribe to our Premium plan from the menu to enjoy a completely ad-free experience."
                        ),
                        ExpandableItem(
                                "Other",
                                "Please describe the issue you are facing in detail."
                        )
                )
        var showOtherDialog by remember { mutableStateOf(false) }
        val context = LocalContext.current

        ModalBottomSheet(
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                onDismissRequest = { onDismiss() }
        ) { ExpandableList(items = items, onOtherSelected = { showOtherDialog = true }) }
        if (showOtherDialog) {
                OtherFeedbackDialog(
                        onDismiss = { showOtherDialog = false },
                        onSubmit = { email, message ->
                                val appVersion =
                                        context.packageManager.getPackageInfo(
                                                context.packageName,
                                                0
                                        )
                                                .versionName
                                val intent =
                                        Intent(Intent.ACTION_SEND).apply {
                                                data = "mailto:ouma.monicasales@gmail.com".toUri()
                                                putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                                                putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.feedback_subject))
                                                putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "$message\n\n${context.getString(R.string.feedback_footer)}\nVersion: $appVersion"
                                                )
                                        }

                                context.startActivitySafely(
                                        Intent.createChooser(intent, "Send Email")
                                )
                        }
                )
        }
}

@Composable
fun OtherFeedbackDialog(onDismiss: () -> Unit, onSubmit: (String, String) -> Unit) {
        var email by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var isEmailValid by remember { mutableStateOf(true) }

        val emailPattern = "[a-zA-Z0-9._-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,4}".toRegex()
        AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                        Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                        ) {
                                Text(
                                        stringResource(R.string.other_feedback),
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                )
                        }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                text = {
                        Column {
                                TextField(
                                        value = email,
                                        onValueChange = {
                                                email = it
                                                isEmailValid = emailPattern.matches(email)
                                        },
                                        label = { Text(stringResource(R.string.email_address)) },
                                        modifier = Modifier.fillMaxWidth(),
                                        leadingIcon = {
                                                Icon(
                                                        Icons.Outlined.Email,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                )
                                        },
                                        placeholder = {
                                                if (isEmailValid) {

                                                        Text(
                                                                stringResource(
                                                                        R.string
                                                                                .enter_email_placeholder
                                                                )
                                                        )
                                                }
                                        },
                                        isError = !isEmailValid
                                )
                                if (!isEmailValid) {
                                        Text(
                                                text = "Please enter a valid email address",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.padding(start = 16.dp)
                                        )
                                }
                                TextField(
                                        value = message,
                                        onValueChange = { message = it },
                                        label = { Text(stringResource(R.string.message)) },
                                        modifier = Modifier.fillMaxWidth(),
                                        leadingIcon = {
                                                Icon(
                                                        Icons.AutoMirrored.Outlined.Message,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                )
                                        }
                                )
                        }
                },
                confirmButton = {
                        Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.Center
                        ) {
                                TextButton(onClick = onDismiss) {
                                        Text(stringResource(R.string.cancel))
                                }

                                Spacer(modifier = Modifier.size(16.dp))

                                Button(
                                        onClick = {
                                                if (isEmailValid) {
                                                        onSubmit(email, message)
                                                        onDismiss()
                                                }
                                        },
                                        colors =
                                                ButtonDefaults.buttonColors(
                                                        containerColor =
                                                                MaterialTheme.colorScheme.primary
                                                ),
                                        shape = MaterialTheme.shapes.small
                                ) {
                                        Text(
                                                stringResource(R.string.submit),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                }
                        }
                },
                dismissButton = {}
        )
}
