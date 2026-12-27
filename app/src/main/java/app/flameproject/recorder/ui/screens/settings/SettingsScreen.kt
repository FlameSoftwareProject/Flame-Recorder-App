package app.flameproject.recorder.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.flameproject.recorder.BuildConfig
import app.flameproject.recorder.R
import app.flameproject.recorder.data.local.AiProviderConfig
import app.flameproject.recorder.data.local.AiProviderType
import app.flameproject.recorder.data.local.AppLanguage
import app.flameproject.recorder.data.local.AudioFormat
import app.flameproject.recorder.data.local.AudioSourceOption
import app.flameproject.recorder.data.local.DarkModePreference
import app.flameproject.recorder.data.local.PaletteSeed
import app.flameproject.recorder.data.local.PaletteStyle
import app.flameproject.recorder.data.local.UserPreferences
import app.flameproject.recorder.data.update.UpdateChecker
import app.flameproject.recorder.ui.components.AiConfigFields
import app.flameproject.recorder.ui.components.SelectorField
import app.flameproject.recorder.ui.formatSizeBytes
import app.flameproject.recorder.ui.motion.AppMotion
import app.flameproject.recorder.ui.motion.bounceClickable
import app.flameproject.recorder.ui.screens.record.sourceLabel
import app.flameproject.recorder.ui.theme.AppShapes
import app.flameproject.recorder.ui.theme.animatedUniformShape
import app.flameproject.recorder.ui.theme.generateColorScheme
import app.flameproject.recorder.ui.theme.resolveColorSeed
import app.flameproject.recorder.ui.viewmodel.AiTestUiState
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    recordingsCount: Int,
    recordingsSizeBytes: Long,
    binCount: Int,
    testState: AiTestUiState,
    onDarkModeChanged: (DarkModePreference) -> Unit,
    onPureBlackChanged: (Boolean) -> Unit,
    onPaletteSeedChanged: (PaletteSeed) -> Unit,
    onPaletteStyleChanged: (PaletteStyle) -> Unit,
    onCustomColorHexChanged: (String) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit,
    onDefaultFormatChanged: (AudioFormat) -> Unit,
    onDefaultSourceChanged: (AudioSourceOption) -> Unit,
    onProviderChanged: (AiProviderType) -> Unit,
    onAiConfigChanged: (AiProviderType, AiProviderConfig) -> Unit,
    onTestConnection: (AiProviderType, AiProviderConfig) -> Unit,
    onResetTestState: () -> Unit,
    onChooseStorageFolder: () -> Unit,
    onResetStorage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var languageDialogOpen by remember { mutableStateOf(false) }
    var aboutDialogOpen by remember { mutableStateOf(false) }
    var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    val scope = rememberCoroutineScope()
    var colorPickerOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isDarkMode = when (preferences.darkMode) {
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val dynamicScheme = remember(context, isDarkMode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (isDarkMode) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            null
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        item {
            SettingsCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SectionHeader(icon = Icons.Filled.Palette, title = stringResource(R.string.settings_dark_mode))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModeSegment(
                            icon = Icons.Filled.BrightnessAuto,
                            label = stringResource(R.string.theme_system),
                            selected = preferences.darkMode == DarkModePreference.SYSTEM,
                            onClick = { onDarkModeChanged(DarkModePreference.SYSTEM) },
                            modifier = Modifier.weight(1f)
                        )
                        ModeSegment(
                            icon = Icons.Filled.LightMode,
                            label = stringResource(R.string.theme_light),
                            selected = preferences.darkMode == DarkModePreference.LIGHT,
                            onClick = { onDarkModeChanged(DarkModePreference.LIGHT) },
                            modifier = Modifier.weight(1f)
                        )
                        ModeSegment(
                            icon = Icons.Filled.DarkMode,
                            label = stringResource(R.string.theme_dark),
                            selected = preferences.darkMode == DarkModePreference.DARK,
                            onClick = { onDarkModeChanged(DarkModePreference.DARK) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SubLabel(text = stringResource(R.string.settings_palette))
                    AnimatedVisibility(
                        visible = preferences.paletteSeed != PaletteSeed.DYNAMIC,
                        enter = expandVertically(AppMotion.spatialSpec()) + fadeIn(),
                        exit = shrinkVertically(AppMotion.spatialSpec()) + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ColorStyleOption(
                                    label = stringResource(R.string.style_tonal_spot),
                                    selected = preferences.paletteStyle == PaletteStyle.TONAL_SPOT,
                                    onClick = { onPaletteStyleChanged(PaletteStyle.TONAL_SPOT) },
                                    modifier = Modifier.weight(1f)
                                )
                                ColorStyleOption(
                                    label = stringResource(R.string.style_fidelity),
                                    selected = preferences.paletteStyle == PaletteStyle.FIDELITY,
                                    onClick = { onPaletteStyleChanged(PaletteStyle.FIDELITY) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ColorStyleOption(
                                    label = stringResource(R.string.style_expressive),
                                    selected = preferences.paletteStyle == PaletteStyle.EXPRESSIVE,
                                    onClick = { onPaletteStyleChanged(PaletteStyle.EXPRESSIVE) },
                                    modifier = Modifier.weight(1f)
                                )
                                ColorStyleOption(
                                    label = stringResource(R.string.style_vibrant),
                                    selected = preferences.paletteStyle == PaletteStyle.VIBRANT,
                                    onClick = { onPaletteStyleChanged(PaletteStyle.VIBRANT) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            PaletteSwatch(
                                seed = resolveColorSeed(PaletteSeed.DYNAMIC, preferences.customColorHex),
                                label = stringResource(R.string.theme_system),
                                overrideScheme = dynamicScheme,
                                isDark = isDarkMode,
                                style = preferences.paletteStyle,
                                selected = preferences.paletteSeed == PaletteSeed.DYNAMIC,
                                onClick = { onPaletteSeedChanged(PaletteSeed.DYNAMIC) }
                            )
                            PaletteSwatch(
                                seed = resolveColorSeed(PaletteSeed.LAVENDER, preferences.customColorHex),
                                label = stringResource(R.string.seed_lavender),
                                isDark = isDarkMode,
                                style = preferences.paletteStyle,
                                selected = preferences.paletteSeed == PaletteSeed.LAVENDER,
                                onClick = { onPaletteSeedChanged(PaletteSeed.LAVENDER) }
                            )
                            PaletteSwatch(
                                seed = resolveColorSeed(PaletteSeed.MINT, preferences.customColorHex),
                                label = stringResource(R.string.seed_mint),
                                isDark = isDarkMode,
                                style = preferences.paletteStyle,
                                selected = preferences.paletteSeed == PaletteSeed.MINT,
                                onClick = { onPaletteSeedChanged(PaletteSeed.MINT) }
                            )
                            PaletteSwatch(
                                seed = resolveColorSeed(PaletteSeed.MATCHA, preferences.customColorHex),
                                label = stringResource(R.string.seed_matcha),
                                isDark = isDarkMode,
                                style = preferences.paletteStyle,
                                selected = preferences.paletteSeed == PaletteSeed.MATCHA,
                                onClick = { onPaletteSeedChanged(PaletteSeed.MATCHA) }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            PaletteSwatch(
                                seed = resolveColorSeed(PaletteSeed.MARIGOLD, preferences.customColorHex),
                                label = stringResource(R.string.seed_marigold),
                                isDark = isDarkMode,
                                style = preferences.paletteStyle,
                                selected = preferences.paletteSeed == PaletteSeed.MARIGOLD,
                                onClick = { onPaletteSeedChanged(PaletteSeed.MARIGOLD) }
                            )
                            PaletteSwatch(
                                seed = resolveColorSeed(PaletteSeed.ROSE, preferences.customColorHex),
                                label = stringResource(R.string.seed_rose),
                                isDark = isDarkMode,
                                style = preferences.paletteStyle,
                                selected = preferences.paletteSeed == PaletteSeed.ROSE,
                                onClick = { onPaletteSeedChanged(PaletteSeed.ROSE) }
                            )
                            PaletteSwatch(
                                seed = resolveColorSeed(PaletteSeed.OCEAN, preferences.customColorHex),
                                label = stringResource(R.string.seed_ocean),
                                isDark = isDarkMode,
                                style = preferences.paletteStyle,
                                selected = preferences.paletteSeed == PaletteSeed.OCEAN,
                                onClick = { onPaletteSeedChanged(PaletteSeed.OCEAN) }
                            )
                            PaletteSwatch(
                                seed = resolveColorSeed(PaletteSeed.CUSTOM, preferences.customColorHex),
                                label = stringResource(R.string.seed_custom),
                                isDark = isDarkMode,
                                style = preferences.paletteStyle,
                                selected = preferences.paletteSeed == PaletteSeed.CUSTOM,
                                onClick = { onPaletteSeedChanged(PaletteSeed.CUSTOM) },
                                badge = {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                shape = CircleShape
                                            )
                                            .clickable { colorPickerOpen = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_pure_black),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = preferences.pureBlack,
                            onCheckedChange = onPureBlackChanged,
                            thumbContent = {
                                Icon(
                                    if (preferences.pureBlack) Icons.Filled.Check else Icons.Filled.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                }
            }
        }
        item {
            SettingsCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SectionHeader(icon = Icons.Filled.Mic, title = stringResource(R.string.settings_recording_defaults))
                    SubLabel(text = stringResource(R.string.field_format))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AudioFormat.entries.forEach { format ->
                            ColorStyleOption(
                                label = format.name,
                                selected = preferences.defaultFormat == format,
                                onClick = { onDefaultFormatChanged(format) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    SelectorField(
                        label = stringResource(R.string.field_input_source),
                        selectedValue = preferences.defaultSource,
                        options = AudioSourceOption.entries.map { source -> source to sourceLabel(source) },
                        onSelect = onDefaultSourceChanged
                    )
                }
            }
        }
        item {
            SettingsCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SectionHeader(icon = Icons.Filled.AutoAwesome, title = stringResource(R.string.settings_ai_title))
                    AiConfigFields(
                        preferences = preferences,
                        testState = testState,
                        onProviderChanged = onProviderChanged,
                        onAiConfigChanged = onAiConfigChanged,
                        onTestConnection = onTestConnection,
                        onResetTestState = onResetTestState
                    )
                }
            }
        }
        item {
            SettingsCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SectionHeader(icon = Icons.Filled.Storage, title = stringResource(R.string.settings_storage))
                    val customLabel = remember(preferences.customTreeUri) {
                        preferences.customTreeUri?.let { uriString ->
                            runCatching {
                                val documentId = android.provider.DocumentsContract.getTreeDocumentId(
                                    android.net.Uri.parse(uriString)
                                )
                                documentId.substringAfter(":").ifBlank { documentId }
                            }.getOrDefault(uriString)
                        }
                    }
                    InfoLine(
                        label = stringResource(R.string.storage_path_label),
                        value = customLabel ?: stringResource(R.string.storage_path_value)
                    )
                    if (customLabel != null) {
                        Text(
                            text = stringResource(R.string.storage_custom_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = stringResource(R.string.storage_stats, recordingsCount, formatSizeBytes(recordingsSizeBytes), binCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onChooseStorageFolder) {
                            Text(stringResource(R.string.storage_choose_folder))
                        }
                        if (customLabel != null) {
                            TextButton(onClick = onResetStorage) {
                                Text(stringResource(R.string.storage_reset_default))
                            }
                        }
                    }
                }
            }
        }
        item {
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { languageDialogOpen = true }
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        Text(text = stringResource(R.string.settings_language), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Text(
                        text = languageLabel(preferences.language),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        item {
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { aboutDialogOpen = true }
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(text = stringResource(R.string.settings_about), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (languageDialogOpen) {
        AlertDialog(
            onDismissRequest = { languageDialogOpen = false },
            shape = AppShapes.Dialog,
            title = { Text(text = stringResource(R.string.settings_language), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { language ->
                        val selected = preferences.language == language
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable {
                                    onLanguageChanged(language)
                                    languageDialogOpen = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = languageLabel(language),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { languageDialogOpen = false }) {
                    Text(stringResource(R.string.action_got_it))
                }
            }
        )
    }

    if (aboutDialogOpen) {
        AlertDialog(
            onDismissRequest = { aboutDialogOpen = false },
            shape = AppShapes.Dialog,
            title = { Text(text = stringResource(R.string.settings_about), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = stringResource(R.string.about_privacy_statement),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = stringResource(R.string.about_datasource_statement),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        lineHeight = 16.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { safeOpenUrl(context, "https://flameproject.net") }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = stringResource(R.string.link_main_site), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { safeOpenUrl(context, "https://flameproject.app/recorder") }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = stringResource(R.string.link_web_app), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = stringResource(R.string.link_short_url),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (val state = updateState) {
                                    is UpdateState.Available -> safeOpenUrl(context, state.htmlUrl)
                                    UpdateState.Checking -> Unit
                                    else -> scope.launch {
                                        updateState = UpdateState.Checking
                                        updateState = runCatching { UpdateChecker.fetchLatestRelease() }.fold(
                                            onSuccess = { release ->
                                                when {
                                                    release == null -> UpdateState.NoRelease
                                                    UpdateChecker.isNewer(release.tagName, BuildConfig.VERSION_NAME) ->
                                                        UpdateState.Available(release.tagName, release.htmlUrl)
                                                    else -> UpdateState.UpToDate
                                                }
                                            },
                                            onFailure = { UpdateState.Failed }
                                        )
                                    }
                                }
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(text = stringResource(R.string.check_updates), fontSize = 13.sp)
                        }
                        Text(
                            text = "v" + BuildConfig.VERSION_NAME,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    when (val state = updateState) {
                        UpdateState.Checking -> Row(
                            modifier = Modifier.padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LoadingIndicator(modifier = Modifier.size(14.dp))
                        }
                        is UpdateState.Available -> Text(
                            text = stringResource(R.string.update_available, state.tagName),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        UpdateState.UpToDate -> Text(
                            text = stringResource(R.string.update_latest),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        UpdateState.NoRelease -> Text(
                            text = stringResource(R.string.update_none),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        UpdateState.Failed -> Text(
                            text = stringResource(R.string.update_failed),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        UpdateState.Idle -> Unit
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { safeOpenUrl(context, "https://github.com/FlameSoftwareProject/Flame-Recorder-App") }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(painter = painterResource(id = R.drawable.github), contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                            Text(text = stringResource(R.string.github_repository), fontSize = 13.sp)
                        }
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { aboutDialogOpen = false }) {
                    Text(stringResource(R.string.btn_close))
                }
            }
        )
    }

    if (colorPickerOpen) {
        CustomColorPickerDialog(
            initialHex = preferences.customColorHex,
            onDismiss = { colorPickerOpen = false },
            onConfirm = { hex ->
                onCustomColorHexChanged(hex)
                onPaletteSeedChanged(PaletteSeed.CUSTOM)
                colorPickerOpen = false
            }
        )
    }
}

@Composable
private fun languageLabel(language: AppLanguage): String = stringResource(
    when (language) {
        AppLanguage.SYSTEM -> R.string.language_system
        AppLanguage.EN -> R.string.language_en
        AppLanguage.ZH_HANS -> R.string.language_zh_hans
        AppLanguage.ZH_HANT -> R.string.language_zh_hant
        AppLanguage.JA -> R.string.language_ja
        AppLanguage.KO -> R.string.language_ko
        AppLanguage.RU -> R.string.language_ru
        AppLanguage.ES -> R.string.language_es
    }
)

@Composable
private fun SettingsCard(
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = AppShapes.Card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        content()
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(text = title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun SubLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ModeSegment(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else scheme.surface,
        animationSpec = AppMotion.spatialSpec(),
        label = "ModeContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
        animationSpec = AppMotion.spatialSpec(),
        label = "ModeContent"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.outlineVariant,
        animationSpec = AppMotion.spatialSpec(),
        label = "ModeBorder"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = AppMotion.spatialSpec(),
        label = "ModeScale"
    )
    val segmentShape = animatedUniformShape(if (selected) 20.dp else 12.dp, label = "ModeMorph")
    Box(
        modifier = modifier
            .clip(segmentShape)
            .background(containerColor)
            .border(1.dp, borderColor, segmentShape)
            .semantics { this.selected = selected }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .bounceClickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
            Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = contentColor)
        }
    }
}

@Composable
private fun ColorStyleOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        animationSpec = AppMotion.spatialSpec(),
        label = "ColorStyleContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        animationSpec = AppMotion.spatialSpec(),
        label = "ColorStyleContent"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.outlineVariant,
        animationSpec = AppMotion.spatialSpec(),
        label = "ColorStyleBorder"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 1f,
        animationSpec = AppMotion.spatialSpec(),
        label = "ColorStyleScale"
    )
    val optionShape = animatedUniformShape(if (selected) 20.dp else 12.dp, label = "ColorStyleMorph")
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(optionShape)
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = optionShape)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .semantics { this.selected = selected }
            .bounceClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PaletteSwatch(
    seed: Color,
    label: String,
    overrideScheme: ColorScheme? = null,
    isDark: Boolean = false,
    style: PaletteStyle = PaletteStyle.TONAL_SPOT,
    selected: Boolean,
    onClick: () -> Unit,
    badge: (@Composable () -> Unit)? = null
) {
    val scheme: ColorScheme = overrideScheme ?: remember(seed, isDark, style) { generateColorScheme(seed, isDark, style) }
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = AppMotion.spatialSpec(),
        label = "SwatchBorder"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        width = 2.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .bounceClickable(onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    drawArc(
                        color = scheme.primary,
                        startAngle = -90f,
                        sweepAngle = 180f,
                        useCenter = true,
                        style = Fill,
                        topLeft = Offset(0f, 0f),
                        size = Size(size.width, size.height)
                    )
                    drawArc(
                        color = scheme.secondary,
                        startAngle = 90f,
                        sweepAngle = 90f,
                        useCenter = true,
                        style = Fill,
                        topLeft = Offset(0f, 0f),
                        size = Size(size.width, size.height)
                    )
                    drawArc(
                        color = scheme.primaryContainer,
                        startAngle = 180f,
                        sweepAngle = 90f,
                        useCenter = true,
                        style = Fill,
                        topLeft = Offset(0f, 0f),
                        size = Size(size.width, size.height)
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
            badge?.let {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    it()
                }
            }
        }
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Hue wheel and saturation-value square picker for the custom palette seed.
 */
@Composable
private fun CustomColorPickerDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val initialArgb = remember(initialHex) {
        runCatching { android.graphics.Color.parseColor(initialHex) }.getOrDefault(android.graphics.Color.parseColor("#009688"))
    }
    val initialHsv = remember(initialArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialArgb, it) }
    }
    var hue by remember(initialHex) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialHex) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialHex) { mutableFloatStateOf(initialHsv[2]) }
    val currentColor = Color.hsv(hue, saturation, value)
    val hexString = String.format("#%06X", 0xFFFFFF and currentColor.toArgb())
    val isColorDark = (0.299f * currentColor.red + 0.587f * currentColor.green + 0.114f * currentColor.blue) < 0.5f
    val hexTextColor = if (isColorDark) Color.White else Color.Black

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppShapes.Dialog,
        title = { Text(stringResource(R.string.dialog_custom_color), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    val centerX = size.width / 2f
                                    val centerY = size.height / 2f
                                    val pos = change.position
                                    val dx = pos.x - centerX
                                    val dy = pos.y - centerY
                                    val radius = sqrt(dx * dx + dy * dy)
                                    val outerRadius = minOf(size.width, size.height) / 2f
                                    val innerRadius = outerRadius - 32.dp.toPx()
                                    if (radius in innerRadius..outerRadius) {
                                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                        if (angle < 0) angle += 360f
                                        hue = angle
                                    }
                                }
                            }
                    ) {
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val center = Offset(centerX, centerY)
                        val outerRadius = minOf(size.width, size.height) / 2f
                        val strokeWidth = 28.dp.toPx()
                        val innerRadius = outerRadius - strokeWidth / 2f
                        val sweepGradient = Brush.sweepGradient(
                            colors = listOf(
                                Color.Red, Color.Yellow, Color.Green,
                                Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                            ),
                            center = center
                        )
                        drawCircle(
                            brush = sweepGradient,
                            radius = innerRadius,
                            center = center,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
                        )
                        val rad = Math.toRadians(hue.toDouble())
                        val handleX = centerX + innerRadius * cos(rad).toFloat()
                        val handleY = centerY + innerRadius * sin(rad).toFloat()
                        drawCircle(color = Color.White, radius = 10.dp.toPx(), center = Offset(handleX, handleY))
                        drawCircle(color = Color.hsv(hue, 1f, 1f), radius = 7.dp.toPx(), center = Offset(handleX, handleY))
                    }
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    if (w > 0 && h > 0) {
                                        saturation = (change.position.x / w).coerceIn(0f, 1f)
                                        value = (1f - change.position.y / h).coerceIn(0f, 1f)
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.White, Color.hsv(hue, 1f, 1f))
                                )
                            )
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black)
                                )
                            )
                            val handlePos = Offset(saturation * size.width, (1f - value) * size.height)
                            drawCircle(color = Color.White, radius = 8.dp.toPx(), center = handlePos, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                            drawCircle(color = Color.hsv(hue, saturation, value), radius = 6.dp.toPx(), center = handlePos)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(AppShapes.Pill)
                        .background(currentColor)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppShapes.Pill)
                        .padding(horizontal = 22.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = hexString,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = hexTextColor,
                        fontSize = 14.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(hexString) }) {
                Text(stringResource(R.string.btn_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun safeOpenUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object NoRelease : UpdateState
    data object Failed : UpdateState
    data class Available(val tagName: String, val htmlUrl: String) : UpdateState
}
