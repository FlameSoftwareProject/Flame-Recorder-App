package app.flameproject.recorder.ui.screens.record

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.flameproject.recorder.R
import app.flameproject.recorder.audio.RecorderStateHolder
import app.flameproject.recorder.audio.formatDurationHms
import app.flameproject.recorder.data.local.AudioFormat
import app.flameproject.recorder.data.local.AudioSourceOption
import app.flameproject.recorder.data.local.QualityPreset
import app.flameproject.recorder.data.local.UserPreferences
import app.flameproject.recorder.ui.components.SelectorField
import app.flameproject.recorder.ui.components.StaggeredEnter
import app.flameproject.recorder.ui.components.WaveformView
import app.flameproject.recorder.ui.motion.reducedMotionEnabled
import app.flameproject.recorder.ui.theme.AppShapes
import app.flameproject.recorder.ui.theme.BlobShape
import app.flameproject.recorder.ui.theme.RecorderThemeAccess
import app.flameproject.recorder.ui.theme.animatedUniformShape
import app.flameproject.recorder.ui.motion.AppMotion
import app.flameproject.recorder.ui.theme.blobPath
import app.flameproject.recorder.ui.theme.animatedRoundedShape
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun sourceLabel(source: AudioSourceOption): String = stringResource(
    when (source) {
        AudioSourceOption.DEFAULT -> R.string.source_default
        AudioSourceOption.MIC -> R.string.source_mic
        AudioSourceOption.VOICE_RECOGNITION -> R.string.source_voice_recognition
        AudioSourceOption.CAMCORDER -> R.string.source_camcorder
        AudioSourceOption.UNPROCESSED -> R.string.source_unprocessed
    }
)

@Composable
fun qualityLabel(quality: QualityPreset): String = stringResource(
    when (quality) {
        QualityPreset.ULTRA_LOW -> R.string.quality_ultra_low
        QualityPreset.LOW -> R.string.quality_low
        QualityPreset.MEDIUM -> R.string.quality_medium
        QualityPreset.HIGH -> R.string.quality_high
        QualityPreset.ULTRA_HIGH -> R.string.quality_ultra_high
    }
)

@Composable
fun RecordScreen(
    preferences: UserPreferences,
    sessionState: RecorderStateHolder.SessionState,
    elapsedMs: Long,
    livePeaks: List<Float>,
    micGranted: Boolean,
    onPermissionRequest: () -> Unit,
    onStart: (AudioFormat, QualityPreset, AudioSourceOption) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFormat by remember { mutableStateOf(preferences.defaultFormat) }
    var selectedQuality by remember { mutableStateOf(preferences.defaultQuality) }
    var selectedSource by remember { mutableStateOf(preferences.defaultSource) }
    val isIdle = sessionState is RecorderStateHolder.SessionState.Idle
    val isRecording = sessionState is RecorderStateHolder.SessionState.Recording
    val isPaused = sessionState is RecorderStateHolder.SessionState.Paused
    val isProcessing = sessionState is RecorderStateHolder.SessionState.Processing

    LaunchedEffect(preferences.defaultFormat, preferences.defaultQuality, preferences.defaultSource, isIdle) {
        if (isIdle) {
            selectedFormat = preferences.defaultFormat
            selectedQuality = preferences.defaultQuality
            selectedSource = preferences.defaultSource
        }
    }

    val statusText = when (sessionState) {
        RecorderStateHolder.SessionState.Recording -> stringResource(R.string.status_recording)
        RecorderStateHolder.SessionState.Paused -> stringResource(R.string.status_paused)
        RecorderStateHolder.SessionState.Processing -> stringResource(R.string.status_processing)
        else -> stringResource(R.string.status_ready)
    }
    val reducedMotion = reducedMotionEnabled()
    val blobPhase by rememberInfiniteTransition(label = "HeroBlob").animateFloat(
        initialValue = 0.4f,
        targetValue = if (reducedMotion) 0.4f else 0.4f + 6.2831855f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 16000, easing = LinearEasing)),
        label = "HeroBlobPhase"
    )
    val fabTransition = rememberInfiniteTransition(label = "RecordFab")
    val fabPulse by fabTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (reducedMotion) 1f else 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "RecordFabPulse"
    )

    Column(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val heroShape = animatedRoundedShape(
            topStart = when {
                isRecording -> 28.dp
                isPaused -> 36.dp
                else -> 44.dp
            },
            topEnd = when {
                isRecording -> 28.dp
                isPaused -> 36.dp
                else -> 44.dp
            },
            bottomEnd = when {
                isRecording -> 28.dp
                isPaused -> 36.dp
                else -> 44.dp
            },
            bottomStart = when {
                isRecording -> 28.dp
                isPaused -> 20.dp
                else -> 12.dp
            },
            label = "HeroMorph"
        )
        StaggeredEnter(index = 0) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(heroShape)
                .background(MaterialTheme.colorScheme.primary)
        ) {
            val scheme = MaterialTheme.colorScheme
            Canvas(modifier = Modifier.matchParentSize()) {
                drawPath(
                    path = blobPath(
                        centerX = size.width * 0.95f,
                        centerY = size.height * 0.02f,
                        radius = size.width * 0.48f,
                        lobes = 7,
                        amplitude = 0.16f,
                        phase = 1.2f
                    ),
                    color = scheme.onPrimary.copy(alpha = 0.07f)
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(AppShapes.Pill)
                                    .background(MaterialTheme.colorScheme.onPrimary)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = statusText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = sourceLabel(selectedSource),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(BlobShape(lobes = 6, amplitude = 0.12f, phase = blobPhase))
                            .background(MaterialTheme.colorScheme.tertiary),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = when {
                                isRecording -> 0
                                isPaused -> 1
                                else -> 2
                            },
                            transitionSpec = {
                                (fadeIn(AppMotion.spatialSpec()) + scaleIn(AppMotion.spatialSpec(), initialScale = 0.6f)) togetherWith
                                    (fadeOut(AppMotion.fastSpec()) + scaleOut(AppMotion.fastSpec(), targetScale = 0.6f))
                            },
                            label = "StatusIcon"
                        ) { iconState ->
                            Icon(
                                imageVector = when (iconState) {
                                    0 -> Icons.Filled.GraphicEq
                                    1 -> Icons.Filled.Pause
                                    else -> Icons.Filled.Mic
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    when {
                        isRecording || isPaused -> CurrentLevelWaveform(
                            level = if (isPaused) {
                                (livePeaks.lastOrNull() ?: 0f) * 0.3f
                            } else {
                                livePeaks.lastOrNull() ?: 0f
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                        )
                        isProcessing -> Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f),
                            modifier = Modifier.size(34.dp)
                        )
                        else -> Text(
                            text = stringResource(R.string.hint_ready_waveform),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = formatDurationHms(elapsedMs),
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 44.sp, lineHeight = 44.sp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.widthIn(min = 72.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(AppShapes.Pill)
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = selectedFormat.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = qualityLabel(selectedQuality),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
        }

        if (!micGranted && isIdle) {
            Card(
                shape = AppShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.MicOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Text(
                            text = stringResource(R.string.permission_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Text(
                        text = stringResource(R.string.permission_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Button(onClick = onPermissionRequest) {
                        Text(stringResource(R.string.permission_button))
                    }
                }
            }
        }

        if (sessionState is RecorderStateHolder.SessionState.Failed) {
            val failed = sessionState
            Card(
                shape = AppShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = failed.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    TextButton(onClick = onDismissError) {
                        Text(stringResource(R.string.action_got_it))
                    }
                }
            }
        }

        StaggeredEnter(index = 1) {
            Card(
                shape = AppShapes.Card,
                colors = CardDefaults.cardColors(containerColor = RecorderThemeAccess.colors.cardBg)
            ) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    SelectorField(
                        label = stringResource(R.string.field_input_source),
                        selectedValue = selectedSource,
                        options = AudioSourceOption.entries.map { it to sourceLabel(it) },
                        onSelect = { selectedSource = it },
                        enabled = isIdle
                    )
                }
            }
        }

        StaggeredEnter(index = 2) {
            Card(
                shape = AppShapes.Card,
                colors = CardDefaults.cardColors(containerColor = RecorderThemeAccess.colors.cardBg)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.field_format),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioFormat.entries.forEach { format ->
                            val selected = format == selectedFormat
                            ToggleButton(
                                checked = selected,
                                onCheckedChange = { checked ->
                                    if (checked) selectedFormat = format
                                },
                                enabled = isIdle,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    text = format.name,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        StaggeredEnter(index = 3) {
            Card(
                shape = AppShapes.Card,
                colors = CardDefaults.cardColors(containerColor = RecorderThemeAccess.colors.cardBg)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.field_quality),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = qualityLabel(selectedQuality),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = selectedQuality.ordinal.toFloat(),
                        onValueChange = { value ->
                            val index = value.roundToInt().coerceIn(0, QualityPreset.entries.lastIndex)
                            selectedQuality = QualityPreset.entries[index]
                        },
                        valueRange = 0f..QualityPreset.entries.lastIndex.toFloat(),
                        steps = QualityPreset.entries.size - 2,
                        enabled = isIdle,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.quality_ultra_low),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.quality_ultra_high),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(RecorderThemeAccess.colors.bgBase)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        StaggeredEnter(index = 4) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isProcessing,
                enter = fadeIn(AppMotion.fastSpec()),
                exit = fadeOut(AppMotion.fastSpec())
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = stringResource(R.string.processing_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = !isProcessing,
                enter = fadeIn(AppMotion.fastSpec()),
                exit = fadeOut(AppMotion.fastSpec())
            ) {
                val splitProgress by animateFloatAsState(
                    targetValue = if (isRecording || isPaused) 1f else 0f,
                    animationSpec = AppMotion.spatialSpec(),
                    label = "RecordSplit"
                )
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val halfWidthPx = with(LocalDensity.current) { (maxWidth / 4).toPx() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalToggleButton(
                            checked = isPaused,
                            onCheckedChange = { checked ->
                                if (checked) onPause() else onResume()
                            },
                            enabled = splitProgress > 0.95f,
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .graphicsLayer {
                                    translationX = halfWidthPx * (1f - splitProgress)
                                    alpha = splitProgress
                                }
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(if (isRecording) R.string.action_pause else R.string.action_resume))
                        }
                        Button(
                            onClick = onStop,
                            enabled = splitProgress > 0.95f,
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .graphicsLayer {
                                    translationX = -halfWidthPx * (1f - splitProgress)
                                    alpha = splitProgress
                                },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_stop))
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.graphicsLayer {
                            alpha = 1f - splitProgress
                        }
                    ) {
                        FilledIconButton(
                            onClick = { onStart(selectedFormat, selectedQuality, selectedSource) },
                            enabled = splitProgress < 0.05f,
                            modifier = Modifier
                                .size(80.dp)
                                .graphicsLayer {
                                    val recordScale = fabPulse * (1f - 0.4f * splitProgress)
                                    scaleX = recordScale
                                    scaleY = recordScale
                                },
                            shape = animatedUniformShape(32.dp, label = "RecordButtonMorph"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = stringResource(R.string.action_record), modifier = Modifier.size(38.dp))
                        }
                        Text(
                            text = stringResource(R.string.action_record),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    }
}

/**
 * Shows the current input level as a fixed bar pattern scaled by amplitude.
 * The pattern does not advance with time; only the level changes.
 */
@Composable
private fun CurrentLevelWaveform(
    level: Float,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.onPrimary
    val accentColor = MaterialTheme.colorScheme.tertiaryContainer
    Canvas(modifier = modifier) {
        val centerY = size.height / 2f
        val count = 28
        val slotWidth = size.width / count
        val strokeWidth = minOf(3.dp.toPx(), slotWidth * 0.62f).coerceAtLeast(1.5f)
        val clampedLevel = level.coerceIn(0f, 1f)
        for (index in 0 until count) {
            val pattern = 0.3f + 0.7f * abs(sin(index * 1.7f))
            val amplitude = (clampedLevel * pattern).coerceAtLeast(0.04f)
            val halfHeight = size.height * 0.46f * amplitude
            val x = slotWidth * index + slotWidth / 2f
            drawLine(
                color = if (clampedLevel > 0.65f && pattern > 0.8f) accentColor else primaryColor,
                start = Offset(x, centerY - halfHeight),
                end = Offset(x, centerY + halfHeight),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}
