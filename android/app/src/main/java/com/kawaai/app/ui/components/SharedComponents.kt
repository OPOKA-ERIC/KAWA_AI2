package com.kawaai.app.ui.components

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kawaai.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kawaai.app.core.LocalFarmContext
import com.kawaai.app.core.Priority
import com.kawaai.app.core.i18n.AppLocale
import com.kawaai.app.ui.theme.*
import java.util.Locale

// ── ListenButton ─────────────────────────────────────────────────────────────

@Composable
fun ListenButton(text: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val farmState = LocalFarmContext.current
    val language = farmState.context.language
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var speaking by remember { mutableStateOf(false) }

    DisposableEffect(language) {
        val locale = Locale.forLanguageTag(AppLocale.tag(language))
        val t = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                // Use the language locale if supported, fall back to English
                val result = tts?.setLanguage(locale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.ENGLISH
                }
            }
        }
        tts = t
        onDispose { t.stop(); t.shutdown() }
    }

    OutlinedButton(
        onClick = {
            tts?.let {
                if (speaking) { it.stop(); speaking = false }
                else { it.speak(text, TextToSpeech.QUEUE_FLUSH, null, null); speaking = true }
            }
        },
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = KawaGreen),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Icon(
            if (speaking) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
            contentDescription = stringResource(R.string.action_listen),
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            stringResource(if (speaking) R.string.action_stop else R.string.action_listen),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

// ── OfflineBadge ─────────────────────────────────────────────────────────────

@Composable
fun OfflineBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(WarnBannerBg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Outlined.WifiOff, contentDescription = null, tint = WarnIcon, modifier = Modifier.size(14.dp))
        Text(stringResource(R.string.label_offline), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = WarnIcon)
    }
}

// ── StepProgress ─────────────────────────────────────────────────────────────

@Composable
fun StepProgress(currentStep: Int, totalSteps: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            stringResource(R.string.step_of, currentStep, totalSteps),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(totalSteps) { i ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i < currentStep) KawaGreen else DisabledGrey),
                )
            }
        }
    }
}

// ── PriorityTag ──────────────────────────────────────────────────────────────

@Composable
fun PriorityTag(priority: Priority, modifier: Modifier = Modifier) {
    val (labelRes, color) = when (priority) {
        Priority.DO_TODAY -> R.string.priority_do_today to KawaGreen
        Priority.THIS_WEEK -> R.string.priority_this_week to AdvisorMed
        Priority.CAN_WAIT -> R.string.priority_can_wait to TextSecondary
        Priority.AVOID -> R.string.priority_avoid to SeverityRed
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.12f),
    ) {
        Text(
            stringResource(labelRes),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

// ── EmptyState ───────────────────────────────────────────────────────────────

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.Yard, contentDescription = null, tint = KawaGreen.copy(alpha = 0.75f), modifier = Modifier.size(64.dp))
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        if (actionLabel != null && onAction != null) {
            KawaPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun ComponentsPreview() {
    KawaAITheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ListenButton("Coffee Leaf Rust detected with 92% confidence.")
            OfflineBadge()
            StepProgress(currentStep = 2, totalSteps = 3)
            PriorityTag(Priority.DO_TODAY)
            PriorityTag(Priority.THIS_WEEK)
            PriorityTag(Priority.CAN_WAIT)
        }
    }
}
