package app.flameproject.recorder.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.flameproject.recorder.R
import app.flameproject.recorder.data.ai.AiProviderDefaults
import app.flameproject.recorder.data.local.AiProviderConfig
import app.flameproject.recorder.data.local.AiProviderType
import app.flameproject.recorder.data.local.RecordingItem
import app.flameproject.recorder.data.local.UserPreferences
import app.flameproject.recorder.ui.components.AiConfigFields
import app.flameproject.recorder.ui.components.localizedErrorMessage
import app.flameproject.recorder.ui.components.providerDisplayName
import app.flameproject.recorder.ui.formatDateTime
import app.flameproject.recorder.ui.theme.AppShapes
import app.flameproject.recorder.ui.theme.RecorderThemeAccess
import app.flameproject.recorder.ui.viewmodel.AiAnalysisUiState
import app.flameproject.recorder.ui.viewmodel.AiTestUiState
import java.util.Locale

/**
 * AI analysis surface for one recording, kept separate from the audio detail sheet.
 * Provider configuration fields are embedded so credentials can be reviewed in place.
 */
@Composable
fun AiAnalysisSheet(
    item: RecordingItem,
    preferences: UserPreferences,
    testState: AiTestUiState,
    aiState: AiAnalysisUiState?,
    onProviderChanged: (AiProviderType) -> Unit,
    onAiConfigChanged: (AiProviderType, AiProviderConfig) -> Unit,
    onTestConnection: (AiProviderType, AiProviderConfig) -> Unit,
    onResetTestState: () -> Unit,
    onAnalyzeRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowMessageRes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val clipboard = LocalClipboardManager.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RecorderThemeAccess.colors.bgBase)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_cancel)
                    )
                }
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.ai_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            AiConfigFields(
                preferences = preferences,
                testState = testState,
                onProviderChanged = onProviderChanged,
                onAiConfigChanged = onAiConfigChanged,
                onTestConnection = onTestConnection,
                onResetTestState = onResetTestState
            )
            HorizontalDivider()
            AiResultSection(
                item = item,
                preferences = preferences,
                aiState = aiState,
                locale = locale,
                onAnalyze = onAnalyzeRequest,
                onOpenSettings = onOpenSettings,
                onCopy = { text ->
                    clipboard.setText(AnnotatedString(text))
                    onShowMessageRes(R.string.ai_copied)
                }
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun AiResultSection(
    item: RecordingItem,
    preferences: UserPreferences,
    aiState: AiAnalysisUiState?,
    locale: Locale,
    onAnalyze: () -> Unit,
    onOpenSettings: () -> Unit,
    onCopy: (String) -> Unit
) {
    val hasResult = item.transcript != null || item.summary != null
    Card(
        shape = AppShapes.Card,
        colors = CardDefaults.cardColors(containerColor = RecorderThemeAccess.colors.cardBg),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.ai_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (!hasResult) {
                val bodyText = when (aiState) {
                    AiAnalysisUiState.MissingKey -> stringResource(R.string.ai_missing_key)
                    AiAnalysisUiState.TooLarge -> stringResource(R.string.ai_too_large)
                    is AiAnalysisUiState.Failed -> stringResource(R.string.ai_failed, localizedErrorMessage(aiState.message, R.string.error_analysis_failed))
                    else -> stringResource(R.string.ai_not_analyzed)
                }
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (aiState is AiAnalysisUiState.Failed || aiState == AiAnalysisUiState.TooLarge) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (aiState == AiAnalysisUiState.MissingKey) {
                    OutlinedButton(onClick = onOpenSettings) {
                        Text(stringResource(R.string.action_open_settings))
                    }
                }
            } else {
                val providerName = item.aiProvider?.let { providerDisplayName(it) }.orEmpty()
                val modelName = item.aiModel.orEmpty()
                val analyzedText = item.analyzedAtMillis?.let { " · ${formatDateTime(it, locale)}" }.orEmpty()
                if (providerName.isNotBlank() || modelName.isNotBlank()) {
                    Text(
                        text = "$providerName · $modelName$analyzedText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item.summary?.takeIf { it.isNotBlank() }?.let { summary ->
                    Text(stringResource(R.string.ai_summary), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Text(summary, style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onClick = { onCopy(summary) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_copy))
                    }
                }
                item.transcript?.takeIf { it.isNotBlank() }?.let { transcript ->
                    Text(stringResource(R.string.ai_transcript), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Text(transcript, style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onClick = { onCopy(transcript) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_copy))
                    }
                }
                if (aiState is AiAnalysisUiState.Failed) {
                    Text(
                        text = stringResource(R.string.ai_failed, localizedErrorMessage(aiState.message, R.string.error_analysis_failed)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (aiState == AiAnalysisUiState.Loading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LoadingIndicator(modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(R.string.ai_analyzing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Button(
                    onClick = onAnalyze,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (hasResult) R.string.ai_reanalyze else R.string.ai_analyze))
                }
            }
            val provider = preferences.activeAiProvider
            val config = preferences.aiConfig(provider)
            val model = config.model.ifBlank { AiProviderDefaults.model(provider) }
            Text(
                text = "${providerDisplayName(provider)} · $model",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
