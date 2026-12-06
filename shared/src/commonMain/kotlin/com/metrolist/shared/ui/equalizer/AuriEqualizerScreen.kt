/*
 * AURI equalizer UI. Based on the 10-band sound controls in AURI PC.
 * The original Metrolist profile storage remains readable for existing users.
 */

package com.metrolist.shared.ui.equalizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.metrolist.shared.equalizer.AURI_EQ_FREQUENCIES
import com.metrolist.shared.equalizer.EqualizerPreset
import com.metrolist.shared.equalizer.EqualizerProfiles
import com.metrolist.shared.equalizer.FilterType
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.audio_normalization
import com.metrolist.shared.generated.resources.auri_eq_band
import com.metrolist.shared.generated.resources.auri_eq_bass
import com.metrolist.shared.generated.resources.auri_eq_cinematic
import com.metrolist.shared.generated.resources.auri_eq_custom
import com.metrolist.shared.generated.resources.auri_eq_fixed_bands
import com.metrolist.shared.generated.resources.auri_eq_flat
import com.metrolist.shared.generated.resources.auri_eq_fps
import com.metrolist.shared.generated.resources.auri_eq_gain
import com.metrolist.shared.generated.resources.auri_eq_graph_description
import com.metrolist.shared.generated.resources.auri_eq_legacy_profile
import com.metrolist.shared.generated.resources.auri_eq_limiter
import com.metrolist.shared.generated.resources.auri_eq_preamp
import com.metrolist.shared.generated.resources.auri_eq_presets
import com.metrolist.shared.generated.resources.auri_eq_title
import com.metrolist.shared.generated.resources.auri_eq_vocal
import com.metrolist.shared.generated.resources.eq_disabled
import com.metrolist.shared.generated.resources.equalizer
import com.metrolist.shared.generated.resources.equalizer_invalid_profile
import com.metrolist.shared.generated.resources.equalizer_stream_unavailable
import com.metrolist.shared.generated.resources.import_from_file
import com.metrolist.shared.generated.resources.reset
import com.metrolist.shared.generated.resources.save
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.utils.verticalScrollWithDrag
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

private val auriPresets =
    listOf(
        EqualizerPreset.AURI_FLAT,
        EqualizerPreset.AURI_FPS,
        EqualizerPreset.AURI_BASS,
        EqualizerPreset.AURI_VOCAL,
        EqualizerPreset.AURI_CINEMATIC,
    )

@Composable
fun AuriEqualizerScreen(
    rememberProfilePicker: (@Composable (onPicked: (fileName: String, content: String) -> Unit) -> () -> Unit)? = null,
    isAudioProcessingAvailable: Boolean = true,
) {
    var importError by remember { mutableStateOf(false) }
    val pickFile =
        rememberProfilePicker?.invoke { fileName, content ->
            importError = runCatching { EqualizerProfiles.importText(fileName, content) }.isFailure
        }
    val current = EqualizerProfiles.activeProfile
    val activePreset = auriPresets.firstOrNull { it.profileId == current?.id }
    val fixedBands =
        current?.bands?.sortedBy { it.frequency }?.takeIf { bands ->
            bands.size == AURI_EQ_FREQUENCIES.size &&
                bands.zip(AURI_EQ_FREQUENCIES).all { (band, frequency) ->
                    band.enabled && band.filterType == FilterType.PK &&
                        abs(band.frequency - frequency) < 0.5 && abs(band.q - 1.414) < 0.01
                }
        }
    val customName = stringResource(Res.string.auri_eq_custom)
    val flatName = stringResource(Res.string.auri_eq_flat)
    var selectedBandIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScrollWithDrag(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!isAudioProcessingAvailable) {
            Text(stringResource(Res.string.equalizer_stream_unavailable), color = MaterialTheme.colorScheme.error)
        }
        Card(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.auri_eq_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(Res.string.auri_eq_fixed_bands),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = Settings.shared.equalizerEnabled, onCheckedChange = EqualizerProfiles::setEnabled)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.auri_eq_presets), style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    auriPresets.forEach { preset ->
                        val label = stringResource(preset.labelResource())
                        FilterChip(
                            selected = activePreset == preset,
                            onClick = { EqualizerProfiles.activatePreset(preset, label) },
                            label = { Text(label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { EqualizerProfiles.createCustom(customName) }) {
                        Text(customName)
                    }
                    if (EqualizerProfiles.hasUnsavedChanges && current != null) {
                        TextButton(onClick = { EqualizerProfiles.saveCurrent(current.name) }) {
                            Text(stringResource(Res.string.save))
                        }
                    }
                    TextButton(onClick = {
                        EqualizerProfiles.activatePreset(EqualizerPreset.AURI_FLAT, flatName)
                        EqualizerProfiles.setPreamp(0.0)
                    }) {
                        Text(stringResource(Res.string.reset))
                    }
                }
            }
        }
        if (current != null && fixedBands == null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(current.name, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(Res.string.auri_eq_legacy_profile))
                }
            }
        }
        if (fixedBands != null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val selectedIndex = selectedBandIndex.coerceIn(fixedBands.indices)
                    val selectedBand = fixedBands[selectedIndex]
                    val graphDescription = stringResource(Res.string.auri_eq_graph_description)
                    AuriEqualizerCurve(
                        gains = fixedBands.map { it.gain.toFloat() },
                        selectedIndex = selectedIndex,
                        contentDescription = graphDescription,
                        onSelect = { selectedBandIndex = it },
                        onGainChange = ::updateAuriBandGain,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AURI_EQ_FREQUENCIES.forEachIndexed { index, frequency ->
                            TextButton(
                                onClick = { selectedBandIndex = index },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Text(
                                    text = frequency.shortLabel(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color =
                                        if (index ==
                                            selectedIndex
                                        ) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(Res.string.auri_eq_band, AURI_EQ_FREQUENCIES[selectedIndex].toInt()),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Slider(
                            value = selectedBand.gain.toFloat().coerceIn(-12f, 12f),
                            onValueChange = { updateAuriBandGain(selectedIndex, it) },
                            valueRange = -12f..12f,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        )
                        Text(
                            text = stringResource(Res.string.auri_eq_gain, selectedBand.gain),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.auri_eq_preamp), style = MaterialTheme.typography.titleMedium)
                Slider(
                    value =
                        EqualizerProfiles.selectedConfiguration.preampDb
                            .toFloat()
                            .coerceIn(-12f, 12f),
                    onValueChange = { EqualizerProfiles.setPreamp(it.toDouble()) },
                    valueRange = -12f..12f,
                )
                Text(stringResource(Res.string.auri_eq_limiter), style = MaterialTheme.typography.bodySmall)
            }
        }
        val profiles = EqualizerProfiles.profiles
        if (profiles.isNotEmpty()) {
            var expanded by remember { mutableStateOf(false) }
            TextButton(onClick = { expanded = true }) {
                Text(current?.name ?: stringResource(Res.string.eq_disabled))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                profiles.forEach { profile ->
                    DropdownMenuItem(
                        text = { Text(profile.name) },
                        onClick = {
                            expanded = false
                            EqualizerProfiles.setActive(profile.id)
                        },
                    )
                }
            }
        }
        if (pickFile != null) {
            TextButton(onClick = pickFile) { Text(stringResource(Res.string.import_from_file)) }
        }
        if (importError) Text(stringResource(Res.string.equalizer_invalid_profile), color = MaterialTheme.colorScheme.error)
    }
}

private fun updateAuriBandGain(
    index: Int,
    gain: Float,
) {
    val profile = EqualizerProfiles.activeProfile ?: return
    val bands = profile.bands.sortedBy { it.frequency }
    val band = bands.getOrNull(index) ?: return
    val sourceIndex = profile.bands.indexOf(band)
    if (sourceIndex < 0) return
    val updated = profile.bands.toMutableList()
    updated[sourceIndex] = band.copy(gain = (round(gain.coerceIn(-12f, 12f) * 2) / 2).toDouble())
    EqualizerProfiles.editCurrent(profile.copy(bands = updated))
}

private fun Double.shortLabel(): String {
    val hz = toInt()
    return if (hz >= 1000) "${hz / 1000}k" else hz.toString()
}

@Composable
private fun AuriEqualizerCurve(
    gains: List<Float>,
    selectedIndex: Int,
    contentDescription: String,
    onSelect: (Int) -> Unit,
    onGainChange: (Int, Float) -> Unit,
) {
    val palette = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val leftInset = with(density) { 12.dp.toPx() }
    val rightInset = leftInset
    val topInset = with(density) { 20.dp.toPx() }
    val bottomInset = topInset

    fun resolve(
        point: Offset,
        width: Float,
        height: Float,
    ): Pair<Int, Float> {
        val graphWidth = (width - leftInset - rightInset).coerceAtLeast(1f)
        val index = (((point.x - leftInset) / graphWidth) * 9).roundToInt().coerceIn(0, 9)
        val graphHeight = (height - topInset - bottomInset).coerceAtLeast(1f)
        val gain = ((0.5f - (point.y - topInset) / graphHeight) * 24f).coerceIn(-12f, 12f)
        return index to gain
    }
    Canvas(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .semantics { this.contentDescription = contentDescription }
                .pointerInput(leftInset, rightInset, topInset, bottomInset) {
                    detectTapGestures { point ->
                        val (index, gain) = resolve(point, size.width.toFloat(), size.height.toFloat())
                        onSelect(index)
                        onGainChange(index, gain)
                    }
                }.pointerInput(leftInset, rightInset, topInset, bottomInset) {
                    var activeIndex = selectedIndex
                    detectDragGestures(
                        onDragStart = { point ->
                            activeIndex = resolve(point, size.width.toFloat(), size.height.toFloat()).first
                            onSelect(activeIndex)
                        },
                    ) { change, _ ->
                        onGainChange(activeIndex, resolve(change.position, size.width.toFloat(), size.height.toFloat()).second)
                        change.consume()
                    }
                },
    ) {
        if (gains.size != 10) return@Canvas
        val graphWidth = size.width - leftInset - rightInset
        val graphHeight = size.height - topInset - bottomInset
        val centerY = topInset + graphHeight / 2f
        val points =
            gains.mapIndexed { index, gain ->
                Offset(leftInset + graphWidth * index / 9f, centerY - gain.coerceIn(-12f, 12f) * graphHeight / 24f)
            }
        drawLine(palette.onSurface.copy(alpha = 0.18f), Offset(leftInset, centerY), Offset(size.width - rightInset, centerY))
        points.forEach { point ->
            drawLine(
                palette.onSurface.copy(alpha = 0.08f),
                Offset(point.x, topInset),
                Offset(point.x, size.height - bottomInset),
            )
        }
        val curve =
            Path().apply {
                moveTo(points.first().x, points.first().y)
                for (index in 0 until points.lastIndex) {
                    val before = points[(index - 1).coerceAtLeast(0)]
                    val start = points[index]
                    val end = points[index + 1]
                    val after = points[(index + 2).coerceAtMost(points.lastIndex)]
                    cubicTo(
                        start.x + (end.x - before.x) / 6f,
                        start.y + (end.y - before.y) / 6f,
                        end.x - (after.x - start.x) / 6f,
                        end.y - (after.y - start.y) / 6f,
                        end.x,
                        end.y,
                    )
                }
            }
        val fill =
            Path().apply {
                addPath(curve)
                lineTo(points.last().x, size.height - bottomInset)
                lineTo(points.first().x, size.height - bottomInset)
                close()
            }
        drawPath(
            fill,
            Brush.verticalGradient(
                0f to palette.primary.copy(alpha = 0.35f),
                1f to palette.primary.copy(alpha = 0.02f),
                startY = topInset,
                endY = size.height - bottomInset,
            ),
        )
        drawPath(curve, palette.primary, style = Stroke(width = with(density) { 2.5.dp.toPx() }))
        points.forEachIndexed { index, point ->
            drawCircle(palette.surface, radius = with(density) { if (index == selectedIndex) 8.dp.toPx() else 6.dp.toPx() }, center = point)
            drawCircle(palette.primary, radius = with(density) { if (index == selectedIndex) 6.dp.toPx() else 4.dp.toPx() }, center = point)
        }
    }
}

private fun EqualizerPreset.labelResource(): StringResource =
    when (this) {
        EqualizerPreset.AURI_FLAT -> Res.string.auri_eq_flat
        EqualizerPreset.AURI_FPS -> Res.string.auri_eq_fps
        EqualizerPreset.AURI_BASS -> Res.string.auri_eq_bass
        EqualizerPreset.AURI_VOCAL -> Res.string.auri_eq_vocal
        EqualizerPreset.AURI_CINEMATIC -> Res.string.auri_eq_cinematic
        else -> error("Not an AURI preset")
    }
