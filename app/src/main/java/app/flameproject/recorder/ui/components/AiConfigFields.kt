package app.flameproject.recorder.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.flameproject.recorder.R
import app.flameproject.recorder.data.ai.AiProviderDefaults
import app.flameproject.recorder.data.local.AiProviderConfig
import app.flameproject.recorder.data.local.AiProviderType
import app.flameproject.recorder.data.local.UserPreferences
import app.flameproject.recorder.ui.theme.AppShapes
import app.flameproject.recorder.ui.viewmodel.AiTestUiState
import kotlinx.coroutines.delay

/**
 * Resolves internal error tokens to localized user-facing text.
 */
@Composable
fun localizedErrorMessage(message: String, fallbackRes: Int): String = when (message) {
    "missing_api_key" -> stringResource(R.string.error_missing_api_key)
    "connection_failed" -> stringResource(R.string.error_connection_failed)
    "unparseable_output" -> stringResource(R.string.error_unparseable_output)
    "analysis_failed" -> stringResource(R.string.error_analysis_failed)
    else -> stringResource(fallbackRes)
}

/**
 * Display name for an AI provider, loaded from string resources.
 */
@Composable
fun providerDisplayName(provider: AiProviderType): String = stringResource(
    when (provider) {
        AiProviderType.GOOGLE -> R.string.provider_google
        AiProviderType.OPENAI -> R.string.provider_openai
        AiProviderType.QWEN -> R.string.provider_qwen
        AiProviderType.OPENROUTER -> R.string.provider_openrouter
        AiProviderType.CUSTOM -> R.string.provider_custom
    }
)

/**
 * Provider selector and credential fields shared by settings and AI analysis surfaces.
 */
@Composable
fun AiConfigFields(
    preferences: UserPreferences,
    testState: AiTestUiState,
    onProviderChanged: (AiProviderType) -> Unit,
    onAiConfigChanged: (AiProviderType, AiProviderConfig) -> Unit,
    onTestConnection: (AiProviderType, AiProviderConfig) -> Unit,
    onResetTestState: () -> Unit,
    modifier: Modifier = Modifier
) {
    var provider by remember(preferences.activeAiProvider) { mutableStateOf(preferences.activeAiProvider) }
    var apiKey by remember(provider) { mutableStateOf(preferences.aiConfig(provider).apiKey) }
    var baseUrl by remember(provider) { mutableStateOf(preferences.aiConfig(provider).baseUrl) }
    var model by remember(provider) {
        mutableStateOf(
            preferences.aiConfig(provider).model.ifBlank {
                if (provider == AiProviderType.CUSTOM) "" else AiProviderDefaults.model(provider)
            }
        )
    }
    var keyVisible by remember(provider) { mutableStateOf(false) }
    var userEdited by remember(provider) { mutableStateOf(false) }
    val effectiveBaseUrl = if (provider == AiProviderType.CUSTOM) {
        baseUrl
    } else {
        AiProviderDefaults.baseUrl(provider)
    }

    LaunchedEffect(
        preferences.aiConfig(provider).apiKey,
        preferences.aiConfig(provider).baseUrl,
        preferences.aiConfig(provider).model,
        userEdited
    ) {
        if (!userEdited) {
            val stored = preferences.aiConfig(provider)
            apiKey = stored.apiKey
            baseUrl = stored.baseUrl
            model = stored.model.ifBlank {
                if (provider == AiProviderType.CUSTOM) "" else AiProviderDefaults.model(provider)
            }
        }
    }

    LaunchedEffect(apiKey, baseUrl, model, userEdited) {
        if (userEdited) {
            delay(600L)
            onAiConfigChanged(provider, AiProviderConfig(apiKey = apiKey, baseUrl = effectiveBaseUrl, model = model))
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_ai_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SelectorField(
            label = stringResource(R.string.settings_ai_provider),
            selectedValue = provider,
            options = AiProviderType.entries.map { type -> type to providerDisplayName(type) },
            onSelect = { selected ->
                provider = selected
                onProviderChanged(selected)
                onResetTestState()
            }
        )
        TextField(
            shape = AppShapes.Pill,
            colors = pillFieldColors(),
            value = apiKey,
            onValueChange = {
                userEdited = true
                apiKey = it
            },
            label = { Text(stringResource(R.string.field_api_key)) },
            singleLine = true,
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { keyVisible = !keyVisible }) {
                    Icon(
                        imageVector = if (keyVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(if (keyVisible) R.string.hide_password else R.string.show_password)
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        TextField(
            shape = AppShapes.Pill,
            colors = pillFieldColors(),
            value = effectiveBaseUrl,
            onValueChange = {
                userEdited = true
                baseUrl = it
            },
            enabled = provider == AiProviderType.CUSTOM,
            label = { Text(stringResource(R.string.field_base_url)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (provider == AiProviderType.CUSTOM) {
            Text(
                text = stringResource(R.string.settings_custom_endpoint_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextField(
            shape = AppShapes.Pill,
            colors = pillFieldColors(),
            value = model,
            onValueChange = {
                userEdited = true
                model = it
            },
            label = { Text(stringResource(R.string.field_model)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    val current = AiProviderConfig(apiKey = apiKey, baseUrl = effectiveBaseUrl, model = model)
                    onAiConfigChanged(provider, current)
                    onTestConnection(provider, current)
                },
                enabled = testState != AiTestUiState.Testing
            ) {
                if (testState == AiTestUiState.Testing) {
                    LoadingIndicator(modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_testing))
                } else {
                    Text(stringResource(R.string.action_test_connection))
                }
            }
            when (val state = testState) {
                is AiTestUiState.Success -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.test_success, state.latencyMs))
                }
                is AiTestUiState.Failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.test_failed, localizedErrorMessage(state.message, R.string.error_connection_failed)),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                else -> Unit
            }
        }
    }
}

/**
 * Filled pill container colors shared by the credential fields.
 */
@Composable
private fun pillFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
    disabledIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
)
