package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.MicCaptureTelemetry
import com.example.audio.PlaybackState
import com.example.audio.SpectrogramPalette
import com.example.dsp.FxRackState
import com.example.network.NetworkLinkState
import com.example.ui.EditorState
import com.example.ui.SavedTakeItem
import com.example.ui.VisualizerMode
import com.example.ui.components.AudioVisualizerPanel
import com.example.ui.components.HardwareChipToggle
import com.example.ui.components.HardwareLedIndicator
import com.example.ui.components.HardwarePanel
import com.example.ui.components.HardwareParameterSlider
import com.example.ui.components.PhotorealAnalogVuMeter
import com.example.ui.components.StudioActionStrip
import com.example.ui.components.drawChassisScrew
import com.example.ui.components.StudioCompactIconButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.TacHoldPad
import com.example.ui.components.VuPeakMeterBar
import com.example.ui.theme.AmberHot
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianChassis
import com.example.ui.theme.SegmentedTrackBg
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TacCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletMod

@Composable
fun DeckEditorScreen(
    editorState: EditorState,
    micTelemetry: MicCaptureTelemetry,
    playbackState: PlaybackState,
    fxRack: FxRackState,
    networkState: NetworkLinkState,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onTacPressStart: () -> Unit,
    onTacPressRelease: () -> Unit,
    onImportAudioClick: () -> Unit,
    onGenerateOscTone: () -> Unit,
    onVisualizerModeChange: (VisualizerMode) -> Unit,
    onSelectionChange: (Float, Float) -> Unit,
    onSeekPlayhead: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onToggleLoop: () -> Unit,
    onTogglePlaySelectionOnly: () -> Unit,
    onToggleMasterBypass: () -> Unit,
    onExtractSelection: () -> Unit,
    onUndo: () -> Unit,
    onResetToOriginal: () -> Unit,
    onOpenFxRack: () -> Unit,
    onSendToLooperSlot: (Int) -> Unit,
    onSendToSequencer: () -> Unit,
    onAddToTimeline: () -> Unit,
    onStreamTx: () -> Unit,
    onExportWavClick: () -> Unit,
    onExportMp3Click: () -> Unit,
    onLoadSavedTake: (SavedTakeItem) -> Unit,
    specPalette: SpectrogramPalette = SpectrogramPalette.SAMPLFIE_NEON,
    specFreqLowHz: Float = 220f,
    specFreqHighHz: Float = 3800f,
    onSpecFreqRangeChange: (Float, Float) -> Unit = { _, _ -> },
    onOpenTools: () -> Unit = {},
    onFadesChange: (Float, Float) -> Unit = { _, _ -> },
    onApplyFades: () -> Unit = {},
    onToggleLiveMonitor: () -> Unit = {},
    onToggleMonitorPassthrough: (Boolean) -> Unit = {},
    onMonitorGainChange: (Float) -> Unit = {},
    onMonitorWindowSecChange: (Int) -> Unit = {},
    onToggleMonitorSyncToDeck: (Boolean) -> Unit = {},
    onLoadLiveMonitorToDeck: () -> Unit = {},
    onZeroCrossSnap: () -> Unit = {},
    onCopySelection: () -> Unit = {},
    onCutSelection: () -> Unit = {},
    onPasteClipboard: () -> Unit = {},
    onDeleteSelection: () -> Unit = {},
    onSilenceSelection: () -> Unit = {},
    onReverseDeck: () -> Unit = {},
    onNormalizeDeck: () -> Unit = {},
    onRemoveDcDeck: () -> Unit = {},
    onInvertPhaseDeck: () -> Unit = {},
    onTrimSilenceDeck: () -> Unit = {},
    onAmplifyDbChange: (Float) -> Unit = {},
    onApplyAmplify: () -> Unit = {},
    onRedo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeBuf = editorState.processedBuffer ?: editorState.dryBuffer
    val hasAudio = activeBuf != null && activeBuf.frameCount > 0
    val liveSpectrum = when {
        micTelemetry.isActiveCapture -> micTelemetry.liveSpectrum
        playbackState.isPlaying -> playbackState.liveSpectrum
        else -> editorState.staticSpectrum
    }
    val livePeak = if (micTelemetry.isActiveCapture) micTelemetry.peakLevel else playbackState.livePeak
    val liveRms = if (micTelemetry.isActiveCapture) micTelemetry.rmsLevel else playbackState.liveRms
    var showGainFadesDrawer by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Photorealistic Capture Console Bay Source Bar (above the fold)
        val bayAccent = if (micTelemetry.isActiveCapture) TacCoral else NeonCyan
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, bayAccent.copy(alpha = 0.45f)),
            color = ObsidianChassis
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        drawContent()
                        val r = 4.2f.dp.toPx()
                        val inset = 8.dp.toPx()
                        drawChassisScrew(Offset(inset, inset), r)
                        drawChassisScrew(Offset(size.width - inset, inset), r)
                        drawChassisScrew(Offset(inset, size.height - inset), r)
                        drawChassisScrew(Offset(size.width - inset, size.height - inset), r)
                    }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_console_bay),
                    contentDescription = "Capture Console Bay",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xE80A0C12),
                                    Color(0xC20E121B),
                                    Color(0x780A0C12)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.2f))
                        .align(Alignment.TopCenter)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(bayAccent.copy(alpha = 0.9f), bayAccent.copy(alpha = 0.15f))
                            )
                        )
                        .align(Alignment.BottomCenter)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HardwareLedIndicator(
                            active = micTelemetry.isActiveCapture || hasAudio,
                            color = bayAccent,
                            sizeDp = 7
                        )
                        Text(
                            text = editorState.statusBanner,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (micTelemetry.isActiveCapture) TacCoral else TextPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onImportAudioClick,
                            enabled = !editorState.isImportingAudio,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("deck_import_audio_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AudioFile,
                                contentDescription = null,
                                tint = ObsidianChassis,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (editorState.isImportingAudio) " LOAD…" else " IMPORT",
                                color = ObsidianChassis,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        HardwareChipToggle(
                            label = "OSC TONE",
                            selected = false,
                            onClick = onGenerateOscTone,
                            accentColor = VioletMod,
                            modifier = Modifier.testTag("osc_tone_button")
                        )
                        if (activeBuf != null) {
                            HardwareChipToggle(
                                label = "${activeBuf.sampleRate / 1000}k ${activeBuf.sampleFormat.shortLabel}",
                                selected = true,
                                onClick = onOpenTools,
                                accentColor = EmeraldSignal,
                                modifier = Modifier.testTag("deck_format_chip")
                            )
                        }
                    }
                }
            }
        }

        // 2. Real-Time Audio Visualizer (Front & Center)
        AudioVisualizerPanel(
            dryPeaks = editorState.dryPeaks,
            processedPeaks = editorState.processedPeaks,
            liveSpectrum = liveSpectrum,
            liveMicWaveform = micTelemetry.liveWaveform,
            isRecording = micTelemetry.isActiveCapture,
            isPlaying = playbackState.isPlaying,
            playheadFraction = playbackState.playheadFraction,
            selectionStart = editorState.selectionStart,
            selectionEnd = editorState.selectionEnd,
            durationSec = activeBuf?.durationSeconds ?: 0f,
            activeFxCount = fxRack.activeCount,
            isMasterBypass = fxRack.masterBypass,
            visualizerMode = editorState.visualizerMode,
            onModeChange = onVisualizerModeChange,
            onSelectionChange = onSelectionChange,
            onSeekPlayhead = onSeekPlayhead,
            spectrogram = editorState.spectrogram,
            specPalette = specPalette,
            specFreqLowHz = specFreqLowHz,
            specFreqHighHz = specFreqHighHz,
            onSpecFreqRangeChange = onSpecFreqRangeChange
        )

        // 3. Integrated Transport Strip + Precision VU Meter
        HardwarePanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onTogglePlay,
                    enabled = hasAudio,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (playbackState.isPlaying) AmberHot else EmeraldSignal
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("transport_play_button")
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = ObsidianChassis,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (playbackState.isPlaying) " PAUSE" else " PLAY",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                StudioCompactIconButton(
                    icon = Icons.Filled.Stop,
                    contentDescription = "Stop",
                    onClick = { if (hasAudio) onStop() },
                    tint = if (hasAudio) TextPrimary else TextMuted,
                    modifier = Modifier.testTag("transport_stop_button")
                )

                HardwareChipToggle(
                    label = "LOOP",
                    selected = playbackState.isLooping,
                    onClick = onToggleLoop,
                    accentColor = NeonCyan,
                    modifier = Modifier.testTag("transport_loop_button")
                )

                HardwareChipToggle(
                    label = "SEL",
                    selected = editorState.playSelectionOnly,
                    onClick = onTogglePlaySelectionOnly,
                    accentColor = AmberHot,
                    modifier = Modifier.testTag("transport_sel_only_button")
                )

                HardwareChipToggle(
                    label = "A/B",
                    selected = fxRack.masterBypass,
                    onClick = onToggleMasterBypass,
                    accentColor = TacCoral,
                    modifier = Modifier.testTag("transport_bypass_button")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PhotorealAnalogVuMeter(
                    peak = livePeak,
                    rms = liveRms,
                    label = when {
                        micTelemetry.isLiveMonitoring -> "MON"
                        micTelemetry.isRecording -> "MIC"
                        else -> "VU"
                    },
                    modifier = Modifier.weight(1f)
                )
                Box(modifier = Modifier.weight(1.35f)) {
                    VuPeakMeterBar(
                        peak = livePeak,
                        rms = liveRms,
                        label = when {
                            micTelemetry.isLiveMonitoring -> "MON"
                            micTelemetry.isRecording -> "MIC"
                            else -> "OUT"
                        }
                    )
                }
            }
        }

        // 4. Precision Trim, Single-Row Audacity Strip & Collapsible Gain/Fades Drawer
        if (hasAudio) {
            HardwarePanel(borderColor = NeonCyan.copy(alpha = 0.35f)) {
                StudioSectionHeader(
                    title = "SELECTION & EDIT",
                    subtitle = if (editorState.hasClipboard) "CLIP ${"%.2f".format(editorState.clipboardDurationSec)}s" else null,
                    accentColor = NeonCyan
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        HardwareParameterSlider(
                            label = "IN",
                            valueText = "${"%.2f".format(editorState.selectionStart * activeBuf.durationSeconds)}s",
                            value = editorState.selectionStart,
                            valueRange = 0f..0.96f,
                            onValueChange = { onSelectionChange(it, editorState.selectionEnd) },
                            accentColor = NeonCyan,
                            testTag = "selection_in_slider"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        HardwareParameterSlider(
                            label = "OUT",
                            valueText = "${"%.2f".format(editorState.selectionEnd * activeBuf.durationSeconds)}s",
                            value = editorState.selectionEnd,
                            valueRange = 0.04f..1f,
                            onValueChange = { onSelectionChange(editorState.selectionStart, it) },
                            accentColor = AmberHot,
                            testTag = "selection_out_slider"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onExtractSelection,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("extract_selection_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCut,
                            contentDescription = null,
                            tint = ObsidianChassis,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = " ${stringResource(R.string.btn_extract)}",
                            color = ObsidianChassis,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StudioCompactIconButton(
                        icon = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo Edit",
                        onClick = { if (editorState.canUndo) onUndo() },
                        tint = if (editorState.canUndo) TextPrimary else TextMuted,
                        active = editorState.canUndo,
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("undo_extract_button")
                    )
                    StudioCompactIconButton(
                        icon = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo Edit",
                        onClick = { if (editorState.canRedo) onRedo() },
                        tint = if (editorState.canRedo) TextPrimary else TextMuted,
                        active = editorState.canRedo,
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("redo_edit_button")
                    )
                    StudioCompactIconButton(
                        icon = Icons.Filled.Refresh,
                        contentDescription = "Reset Original WAV",
                        onClick = onResetToOriginal,
                        tint = TextSecondary,
                        modifier = Modifier.testTag("reset_wav_button")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                StudioActionStrip {
                    HardwareChipToggle("ZERO-X", false, onZeroCrossSnap, NeonCyan, Modifier.testTag("deck_zero_x_button"))
                    HardwareChipToggle("CUT", false, onCutSelection, TacCoral, Modifier.testTag("deck_cut_button"))
                    HardwareChipToggle("COPY", false, onCopySelection, NeonCyan, Modifier.testTag("deck_copy_button"))
                    HardwareChipToggle(
                        label = if (editorState.hasClipboard) "PASTE" else "PASTE",
                        selected = editorState.hasClipboard,
                        onClick = onPasteClipboard,
                        accentColor = EmeraldSignal,
                        modifier = Modifier.testTag("deck_paste_button")
                    )
                    HardwareChipToggle("DEL", false, onDeleteSelection, TacCoral, Modifier.testTag("deck_delete_button"))
                    HardwareChipToggle("SILENCE", false, onSilenceSelection, AmberHot, Modifier.testTag("deck_silence_button"))
                    HardwareChipToggle("NORM", false, onNormalizeDeck, EmeraldSignal, Modifier.testTag("deck_normalize_button"))
                    HardwareChipToggle("REV", false, onReverseDeck, VioletMod, Modifier.testTag("deck_reverse_button"))
                    HardwareChipToggle("DC FIX", false, onRemoveDcDeck, NeonCyan, Modifier.testTag("deck_dc_fix_button"))
                    HardwareChipToggle("Ø INV", false, onInvertPhaseDeck, VioletMod, Modifier.testTag("deck_invert_phase_button"))
                    HardwareChipToggle("TRIM", false, onTrimSilenceDeck, AmberHot, Modifier.testTag("deck_trim_silence_button"))
                }

                Spacer(modifier = Modifier.height(8.dp))
                // Collapsible Precision Gain & Fades Drawer (keeps screen clean)
                Surface(
                    color = SegmentedTrackBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, SurfaceHighlight.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showGainFadesDrawer = !showGainFadesDrawer }
                        .testTag("deck_gain_fades_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = AmberHot,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "GAIN & FADES",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val sign = if (editorState.amplifyDb >= 0f) "+" else ""
                            Text(
                                text = "$sign${"%.1f".format(editorState.amplifyDb)}dB • ${editorState.fadeInMs.toInt()}/${editorState.fadeOutMs.toInt()}ms",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = if (showGainFadesDrawer) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Toggle Gain and Fades",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showGainFadesDrawer,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val sign = if (editorState.amplifyDb >= 0f) "+" else ""
                        HardwareParameterSlider(
                            label = "AMPLIFY SELECTION",
                            valueText = "$sign${"%.1f".format(editorState.amplifyDb)} dB",
                            value = editorState.amplifyDb,
                            valueRange = -24f..24f,
                            onValueChange = onAmplifyDbChange,
                            accentColor = AmberHot,
                            testTag = "deck_amplify_slider"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                HardwareParameterSlider(
                                    label = "FADE IN",
                                    valueText = "${editorState.fadeInMs.toInt()} ms",
                                    value = editorState.fadeInMs,
                                    valueRange = 0f..2000f,
                                    onValueChange = { onFadesChange(it, editorState.fadeOutMs) },
                                    accentColor = EmeraldSignal,
                                    testTag = "deck_fade_in_slider"
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                HardwareParameterSlider(
                                    label = "FADE OUT",
                                    valueText = "${editorState.fadeOutMs.toInt()} ms",
                                    value = editorState.fadeOutMs,
                                    valueRange = 0f..2000f,
                                    onValueChange = { onFadesChange(editorState.fadeInMs, it) },
                                    accentColor = EmeraldSignal,
                                    testTag = "deck_fade_out_slider"
                                )
                            }
                        }
                        StudioActionStrip {
                            HardwareChipToggle(
                                label = "APPLY dB",
                                selected = false,
                                onClick = onApplyAmplify,
                                accentColor = AmberHot,
                                modifier = Modifier.testTag("deck_apply_amplify_button")
                            )
                            HardwareChipToggle(
                                label = "APPLY FADES",
                                selected = false,
                                onClick = onApplyFades,
                                accentColor = EmeraldSignal,
                                modifier = Modifier.testTag("deck_apply_fades_button")
                            )
                        }
                    }
                }
            }
        }

        // 5. Compact Live Monitor -> Deck Bay
        HardwarePanel(
            borderColor = if (micTelemetry.isLiveMonitoring) EmeraldSignal.copy(alpha = 0.7f) else HairlineDivider
        ) {
            val bufferedSec = if (micTelemetry.monitorBufferedSamples > 0) micTelemetry.elapsedMs / 1000f else 0f
            StudioSectionHeader(
                title = "LIVE MONITOR",
                subtitle = when {
                    micTelemetry.isLiveMonitoring -> "LIVE ${"%.1f".format(bufferedSec)}s / ${micTelemetry.monitorWindowSec}s"
                    micTelemetry.monitorBufferedSamples > 0 -> "RING READY (${micTelemetry.monitorWindowSec}s)"
                    else -> "IDLE • ${micTelemetry.monitorWindowSec}s RING"
                },
                accentColor = if (micTelemetry.isLiveMonitoring) EmeraldSignal else NeonCyan,
                trailing = {
                    Icon(
                        imageVector = Icons.Filled.Headphones,
                        contentDescription = null,
                        tint = if (micTelemetry.isLiveMonitoring) EmeraldSignal else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            StudioActionStrip {
                Button(
                    onClick = onToggleLiveMonitor,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (micTelemetry.isLiveMonitoring) TacCoral else EmeraldSignal
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("deck_live_monitor_button")
                ) {
                    Icon(
                        imageVector = if (micTelemetry.isLiveMonitoring) Icons.Filled.Stop else Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = ObsidianChassis,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (micTelemetry.isLiveMonitoring) " STOP" else " MONITOR",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Button(
                    onClick = onLoadLiveMonitorToDeck,
                    enabled = micTelemetry.monitorBufferedSamples > 0 || micTelemetry.isLiveMonitoring,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("deck_load_monitor_button")
                ) {
                    Text(
                        text = "LOAD -> DECK",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                HardwareChipToggle(
                    label = if (micTelemetry.liveSyncToDeck) "AUTO: ON" else "AUTO: OFF",
                    selected = micTelemetry.liveSyncToDeck,
                    onClick = { onToggleMonitorSyncToDeck(!micTelemetry.liveSyncToDeck) },
                    accentColor = EmeraldSignal,
                    modifier = Modifier.testTag("deck_monitor_auto_deck_chip")
                )
                HardwareChipToggle(
                    label = if (micTelemetry.monitorPassthrough) "PASS: ON" else "PASS: OFF",
                    selected = micTelemetry.monitorPassthrough,
                    onClick = { onToggleMonitorPassthrough(!micTelemetry.monitorPassthrough) },
                    accentColor = AmberHot,
                    modifier = Modifier.testTag("deck_monitor_passthrough_chip")
                )
                listOf(5, 12, 30).forEach { win ->
                    HardwareChipToggle(
                        label = "${win}s",
                        selected = micTelemetry.monitorWindowSec == win,
                        onClick = { onMonitorWindowSecChange(win) },
                        accentColor = VioletMod,
                        modifier = Modifier.testTag("deck_monitor_window_${win}s")
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            HardwareParameterSlider(
                label = "MONITOR GAIN",
                valueText = "${(micTelemetry.monitorGain * 100f).toInt()}%",
                value = micTelemetry.monitorGain,
                valueRange = 0f..1f,
                onValueChange = onMonitorGainChange,
                accentColor = EmeraldSignal,
                testTag = "deck_monitor_gain_slider"
            )
        }

        // 6. Tactile Hold-to-Record TAC Pad
        TacHoldPad(
            hasMicPermission = hasMicPermission,
            isRecording = micTelemetry.isRecording,
            elapsedMs = micTelemetry.elapsedMs,
            onRequestMicPermission = onRequestMicPermission,
            onPressStart = onTacPressStart,
            onPressRelease = onTacPressRelease
        )

        // 7. Single-Row Live Routing & Export Strip
        if (hasAudio) {
            HardwarePanel {
                StudioSectionHeader(
                    title = "SEND & EXPORT",
                    accentColor = VioletMod
                )
                Spacer(modifier = Modifier.height(8.dp))
                StudioActionStrip {
                    HardwareChipToggle(
                        label = "FX (${fxRack.activeCount})",
                        selected = fxRack.activeCount > 0,
                        onClick = onOpenFxRack,
                        accentColor = VioletMod,
                        modifier = Modifier.testTag("route_fx_rack")
                    )
                    HardwareChipToggle("LOOP A", false, { onSendToLooperSlot(0) }, NeonCyan)
                    HardwareChipToggle("LOOP B", false, { onSendToLooperSlot(1) }, NeonCyan)
                    HardwareChipToggle("TO SEQ", false, onSendToSequencer, AmberHot)
                    HardwareChipToggle("TO TRACKS", false, onAddToTimeline, EmeraldSignal)
                    HardwareChipToggle(
                        label = if (networkState.isTransmitting) "TX LIVE…" else "NET TX",
                        selected = networkState.isTransmitting,
                        onClick = onStreamTx,
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("route_stream_tx")
                    )
                    HardwareChipToggle(
                        label = "WAV",
                        selected = false,
                        onClick = onExportWavClick,
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("route_save_wav")
                    )
                    HardwareChipToggle(
                        label = "MP3",
                        selected = false,
                        onClick = onExportMp3Click,
                        accentColor = EmeraldSignal,
                        modifier = Modifier.testTag("route_save_mp3")
                    )
                }
            }
        }

        // 8. Horizontal Saved Takes Strip
        if (editorState.savedTakes.isNotEmpty()) {
            HardwarePanel {
                StudioSectionHeader(
                    title = "SAVED TAKES",
                    subtitle = "${editorState.savedTakes.size} FILES",
                    accentColor = NeonCyan
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    editorState.savedTakes.forEach { take ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onLoadSavedTake(take) },
                            color = SegmentedTrackBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.75.dp, SurfaceHighlight.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(NeonCyan.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Waves,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = take.name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${"%.2f".format(take.durationSec)}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
