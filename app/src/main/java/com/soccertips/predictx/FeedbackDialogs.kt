package com.soccertips.predictx

import android.content.Intent
import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import com.soccertips.predictx.ui.components.SwissFilterChip
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime

private const val SUPPORT_EMAIL = "ouma.monicasales@gmail.com"

private data class FeedbackFaqItem(
    val number: String,
    val question: String,
    val answer: String,
)

private enum class FeedbackTopic(val labelRes: Int, val subjectTag: String) {
    BUG(R.string.feedback_topic_bug, "Bug Report"),
    FEATURE(R.string.feedback_topic_feature, "Feature Request"),
    DATA(R.string.feedback_topic_data, "Match Data"),
    GENERAL(R.string.feedback_topic_general, "General"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Feedback(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    var expandedFaqIndex by remember { mutableIntStateOf(-1) }
    var selectedTopic by rememberSaveable { mutableStateOf(FeedbackTopic.BUG) }
    var message by rememberSaveable { mutableStateOf("") }

    val (versionName, versionCode) = remember(context) {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            (info.versionName ?: "3.0.0") to PackageInfoCompat.getLongVersionCode(info)
        } catch (_: Exception) {
            "3.0.0" to 0L
        }
    }

    val diagnosticsLine = remember(versionName, versionCode) {
        "v$versionName (Build $versionCode) · Android ${Build.VERSION.RELEASE} · ${Build.MODEL}"
    }

    val faqItems = listOf(
        FeedbackFaqItem(
            number = "01",
            question = stringResource(R.string.faq_crash_q),
            answer = stringResource(R.string.faq_crash_a),
        ),
        FeedbackFaqItem(
            number = "02",
            question = stringResource(R.string.faq_loading_q),
            answer = stringResource(R.string.faq_loading_a),
        ),
        FeedbackFaqItem(
            number = "03",
            question = stringResource(R.string.faq_ads_q),
            answer = stringResource(R.string.faq_ads_a),
        ),
    )

    ModalBottomSheet(
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        dragHandle = null,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Flat 3dp Volt Lime top accent bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(VoltLime)
            )

            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurfaceHigh)
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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
                        text = stringResource(R.string.feedback_sheet_header),
                        style = FultraMonoLabel.copy(fontWeight = FontWeight.Bold),
                        color = SwissWhite
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = SwissMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Quick Help FAQ Accordion
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.feedback_quick_help_heading),
                        style = FultraMonoLabel.copy(fontSize = 10.sp),
                        color = SwissSubtle
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ObsidianVoid,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, ObsidianHairline)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            faqItems.forEachIndexed { index, item ->
                                val isExpanded = expandedFaqIndex == index
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                        .clickable {
                                            expandedFaqIndex = if (isExpanded) -1 else index
                                        }
                                        .padding(horizontal = 12.dp, vertical = 11.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = item.number,
                                                style = FultraMonoLabel.copy(fontSize = 10.sp),
                                                color = if (isExpanded) VoltLime else SwissSubtle
                                            )
                                            Text(
                                                text = item.question,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = SwissWhite
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) {
                                                Icons.Default.KeyboardArrowUp
                                            } else {
                                                Icons.Default.KeyboardArrowDown
                                            },
                                            contentDescription = null,
                                            tint = if (isExpanded) VoltLime else SwissSubtle,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (isExpanded) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = item.answer,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SwissMuted,
                                            modifier = Modifier.padding(start = 24.dp)
                                        )
                                    }
                                }
                                if (index < faqItems.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                                }
                            }
                        }
                    }
                }

                // Topic Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.feedback_topic_heading),
                        style = FultraMonoLabel.copy(fontSize = 10.sp),
                        color = SwissSubtle,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(FeedbackTopic.entries) { topic ->
                            SwissFilterChip(
                                label = stringResource(topic.labelRes),
                                selected = selectedTopic == topic,
                                onClick = { selectedTopic = topic }
                            )
                        }
                    }
                }

                // Inline Message Composer
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.message).uppercase(),
                        style = FultraMonoLabel.copy(fontSize = 10.sp),
                        color = SwissSubtle
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.feedback_message_placeholder),
                                style = MaterialTheme.typography.bodySmall,
                                color = SwissSubtle
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = SwissWhite),
                        shape = MaterialTheme.shapes.small,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ObsidianVoid,
                            unfocusedContainerColor = ObsidianVoid,
                            focusedBorderColor = VoltLime,
                            unfocusedBorderColor = ObsidianHairline,
                            cursorColor = VoltLime,
                            focusedTextColor = SwissWhite,
                            unfocusedTextColor = SwissWhite,
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Diagnostics preview badge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ObsidianVoid)
                            .border(1.dp, ObsidianHairline)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.feedback_diagnostics_prefix)} $diagnosticsLine",
                            style = FultraMonoLabel.copy(fontSize = 9.sp),
                            color = SwissSubtle
                        )
                    }
                }

                // Submit CTA
                Button(
                    onClick = {
                        val trimmed = message.trim()
                        if (trimmed.isNotEmpty()) {
                            val subject = "[${selectedTopic.subjectTag}] ${context.getString(R.string.feedback_subject)}"
                            val body = buildString {
                                appendLine(trimmed)
                                appendLine()
                                appendLine("---")
                                appendLine(context.getString(R.string.feedback_footer))
                                append(diagnosticsLine)
                            }
                            val mailtoUri = "mailto:$SUPPORT_EMAIL?subject=${android.net.Uri.encode(subject)}&body=${android.net.Uri.encode(body)}".toUri()
                            val intent = Intent(Intent.ACTION_SENDTO, mailtoUri)
                            context.startActivitySafely(intent)
                            onDismiss()
                        }
                    },
                    enabled = message.isNotBlank(),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoltLime,
                        contentColor = OnVoltLime,
                        disabledContainerColor = ObsidianSurfaceHigh,
                        disabledContentColor = SwissSubtle,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.send_feedback).uppercase(),
                        style = FultraMonoLabel.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
