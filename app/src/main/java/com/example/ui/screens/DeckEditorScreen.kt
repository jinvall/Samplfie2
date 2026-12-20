package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.ui.components.HardwarePanel
import com.example.ui.components.HardwareParameterSlider
import com.example.ui.components.TacHoldPad
import com.example.ui.components.VuPeakMeterBar
import com.example.ui.theme.AmberHot
import com.example.ui.theme.ElevatedBezel
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianChassis
import com.example.ui.theme.TacCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletMod

@OptIn(ExperimentalLayoutApi::class)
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Status Banner + Import Any Audio + Quick OSC generator (Fixed height prevents live-update jitter)
        HardwarePanel {
            Text(
                text = editorState.statusBanner,
                style = MaterialTheme.typography.labelMedium,
                color = if (micTelemetry.isActiveCapture) TacCoral else NeonCyan,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 34.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onImportAudioClick,
                    enabled = !editorState.isImportingAudio,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("deck_import_audio_button")
                ) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = ObsidianChassis)
                    Text(
                        text = if (editorState.isImportingAudio) " IMPORTING…" else " IMPORT ANY AUDIO (.WAV)",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelMedium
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
                        label = "${activeBuf.sampleRate / 1000}k ${activeBuf.sampleFormat.shortLabel} ${activeBuf.channels}CH",
                        selected = true,
                        onClick = onOpenTools,
                        accentColor = EmeraldSignal,
                        modifier = Modifier.testTag("deck_format_chip")
                    )
                }
            }
        }

        // Real-Time Audio Visualization Component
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

        // Live VU Meter
        HardwarePanel {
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

        // Precision IN / OUT Selection Controls + Extract / Undo / Reset
        if (hasAudio) {
            HardwarePanel {
                Text(
                    text = "SELECTION EXTRACTOR & TRIM",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        HardwareParameterSlider(
                            label = "IN MARKER",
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
                            label = "OUT MARKER",
                            valueText = "${"%.2f".format(editorState.selectionEnd * activeBuf.durationSeconds)}s",
                            value = editorState.selectionEnd,
                            valueRange = 0.04f..1f,
                            onValueChange = { onSelectionChange(editorState.selectionStart, it) },
                            accentColor = AmberHot,
                            testTag = "selection_out_slider"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onExtractSelection,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("extract_selection_button")
                    ) {
                        Icon(Icons.Filled.ContentCut, contentDescription = null, tint = ObsidianChassis)
                        Text(
                            text = " ${stringResource(R.string.btn_extract)}",
                            color = ObsidianChassis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    OutlinedButton(
                        onClick = onUndo,
                        enabled = editorState.canUndo,
                        border = BorderStroke(1.dp, if (editorState.canUndo) TextSecondary else HairlineDivider),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("undo_extract_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo Edit")
                    }
                    OutlinedButton(
                        onClick = onRedo,
                        enabled = editorState.canRedo,
                        border = BorderStroke(1.dp, if (editorState.canRedo) NeonCyan else HairlineDivider),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("redo_edit_button")
                    ) {
                        Text("REDO", style = MaterialTheme.typography.labelSmall, color = if (editorState.canRedo) NeonCyan else TextSecondary)
                    }
                    OutlinedButton(
                        onClick = onResetToOriginal,
                        border = BorderStroke(1.dp, HairlineDivider),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reset_wav_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset Original WAV")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "AUDACITY EDIT & SIGNAL TOOLS${if (editorState.hasClipboard) " • CLIP ${"%.2f".format(editorState.clipboardDurationSec)}s" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HardwareChipToggle("ZERO-X", false, onZeroCrossSnap, NeonCyan, Modifier.testTag("deck_zero_x_button"))
                    HardwareChipToggle("CUT", false, onCutSelection, TacCoral, Modifier.testTag("deck_cut_button"))
                    HardwareChipToggle("COPY", false, onCopySelection, NeonCyan, Modifier.testTag("deck_copy_button"))
                    HardwareChipToggle(
                        label = if (editorState.hasClipboard) "PASTE" else "PASTE (EMPTY)",
                        selected = editorState.hasClipboard,
                        onClick = onPasteClipboard,
                        accentColor = EmeraldSignal,
                        modifier = Modifier.testTag("deck_paste_button")
                    )
                    HardwareChipToggle("DELETE", false, onDeleteSelection, TacCoral, Modifier.testTag("deck_delete_button"))
                    HardwareChipToggle("SILENCE", false, onSilenceSelection, AmberHot, Modifier.testTag("deck_silence_button"))
                    HardwareChipToggle("NORM -0.3dB", false, onNormalizeDeck, EmeraldSignal, Modifier.testTag("deck_normalize_button"))
                    HardwareChipToggle("REVERSE", false, onReverseDeck, VioletMod, Modifier.testTag("deck_reverse_button"))
                    HardwareChipToggle("DC FIX", false, onRemoveDcDeck, NeonCyan, Modifier.testTag("deck_dc_fix_button"))
                    HardwareChipToggle("INVERT Ø", false, onInvertPhaseDeck, VioletMod, Modifier.testTag("deck_invert_phase_button"))
                    HardwareChipToggle("TRIM SILENCE", false, onTrimSilenceDeck, AmberHot, Modifier.testTag("deck_trim_silence_button"))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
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
                    }
                    HardwareChipToggle(
                        label = "APPLY dB",
                        selected = false,
                        onClick = onApplyAmplify,
                        accentColor = AmberHot,
                        modifier = Modifier.testTag("deck_apply_amplify_button")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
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

        // DJ Transport Review Strip (Always Reviewable)
        HardwarePanel {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTogglePlay,
                    enabled = hasAudio,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (playbackState.isPlaying) AmberHot else EmeraldSignal
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("transport_play_button")
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = ObsidianChassis
                    )
                    Text(
                        text = if (playbackState.isPlaying) " PAUSE" else " PLAY",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onStop,
                    enabled = hasAudio,
                    border = BorderStroke(1.dp, HairlineDivider),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("transport_stop_button")
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = "Stop")
                }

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
        }

        // Live Monitor Mode -> Continuous Capture, Optional Passthrough, & Direct Load to Deck
        HardwarePanel(
            borderColor = if (micTelemetry.isLiveMonitoring) EmeraldSignal.copy(alpha = 0.85f) else HairlineDivider
        ) {
            val bufferedSec = if (micTelemetry.monitorBufferedSamples > 0) {
                micTelemetry.elapsedMs / 1000f
            } else 0f
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Headphones,
                        contentDescription = null,
                        tint = if (micTelemetry.isLiveMonitoring) EmeraldSignal else NeonCyan
                    )
                    Text(
                        text = "LIVE MONITOR -> DECK",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (micTelemetry.isLiveMonitoring) EmeraldSignal else TextPrimary
                    )
                }
                Text(
                    text = if (micTelemetry.isLiveMonitoring) {
                        "STREAMING ${"%.1f".format(bufferedSec)}s / ${micTelemetry.monitorWindowSec}s"
                    } else if (micTelemetry.monitorBufferedSamples > 0) {
                        "RING READY (${micTelemetry.monitorWindowSec}s)"
                    } else {
                        "IDLE • ${micTelemetry.monitorWindowSec}s RING"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (micTelemetry.isLiveMonitoring) EmeraldSignal else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleLiveMonitor,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (micTelemetry.isLiveMonitoring) TacCoral else EmeraldSignal
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("deck_live_monitor_button")
                ) {
                    Icon(
                        imageVector = if (micTelemetry.isLiveMonitoring) Icons.Filled.Stop else Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = ObsidianChassis
                    )
                    Text(
                        text = if (micTelemetry.isLiveMonitoring) " STOP MONITOR" else " LIVE MONITOR",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Button(
                    onClick = onLoadLiveMonitorToDeck,
                    enabled = micTelemetry.monitorBufferedSamples > 0 || micTelemetry.isLiveMonitoring,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("deck_load_monitor_button")
                ) {
                    Text(
                        text = "LOAD -> DECK",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                HardwareChipToggle(
                    label = if (micTelemetry.liveSyncToDeck) "AUTO -> DECK: ON" else "AUTO -> DECK: OFF",
                    selected = micTelemetry.liveSyncToDeck,
                    onClick = { onToggleMonitorSyncToDeck(!micTelemetry.liveSyncToDeck) },
                    accentColor = EmeraldSignal,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("deck_monitor_auto_deck_chip")
                )

                HardwareChipToggle(
                    label = if (micTelemetry.monitorPassthrough) "PASSTHROUGH: ON" else "PASSTHROUGH: OFF",
                    selected = micTelemetry.monitorPassthrough,
                    onClick = { onToggleMonitorPassthrough(!micTelemetry.monitorPassthrough) },
                    accentColor = AmberHot,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("deck_monitor_passthrough_chip")
                )

                listOf(5, 12, 30).forEach { win ->
                    HardwareChipToggle(
                        label = "${win}s RING",
                        selected = micTelemetry.monitorWindowSec == win,
                        onClick = { onMonitorWindowSecChange(win) },
                        accentColor = VioletMod,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("deck_monitor_window_${win}s")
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

        // Tactile Hold-to-Record TAC Pad
        TacHoldPad(
            hasMicPermission = hasMicPermission,
            isRecording = micTelemetry.isRecording,
            elapsedMs = micTelemetry.elapsedMs,
            onRequestMicPermission = onRequestMicPermission,
            onPressStart = onTacPressStart,
            onPressRelease = onTacPressRelease
        )

        // Performance Routing & Local/Network Export
        if (hasAudio) {
            HardwarePanel {
                Text(
                    text = "LIVE ROUTING & EXPORT",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HardwareChipToggle(
                        label = "FX RACK (${fxRack.activeCount})",
                        selected = fxRack.activeCount > 0,
                        onClick = onOpenFxRack,
                        accentColor = VioletMod,
                        modifier = Modifier.testTag("route_fx_rack")
                    )
                    HardwareChipToggle(
                        label = "LOOP A",
                        selected = false,
                        onClick = { onSendToLooperSlot(0) },
                        accentColor = NeonCyan
                    )
                    HardwareChipToggle(
                        label = "LOOP B",
                        selected = false,
                        onClick = { onSendToLooperSlot(1) },
                        accentColor = NeonCyan
                    )
                    HardwareChipToggle(
                        label = "TO SEQ",
                        selected = false,
                        onClick = onSendToSequencer,
                        accentColor = AmberHot
                    )
                    HardwareChipToggle(
                        label = "TO TRACKS",
                        selected = false,
                        onClick = onAddToTimeline,
                        accentColor = EmeraldSignal
                    )
                    HardwareChipToggle(
                        label = if (networkState.isTransmitting) "TX LIVE…" else "NET TX",
                        selected = networkState.isTransmitting,
                        onClick = onStreamTx,
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("route_stream_tx")
                    )
                    HardwareChipToggle(
                        label = "SAVE .WAV",
                        selected = false,
                        onClick = onExportWavClick,
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("route_save_wav")
                    )
                    HardwareChipToggle(
                        label = "SAVE .MP3",
                        selected = false,
                        onClick = onExportMp3Click,
                        accentColor = EmeraldSignal,
                        modifier = Modifier.testTag("route_save_mp3")
                    )
                }
            }
        }

        // Saved .WAV Session Takes Bank
        if (editorState.savedTakes.isNotEmpty()) {
            HardwarePanel {
                Text(
                    text = "CAPTURED & IMPORTED .WAV TAKES",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    editorState.savedTakes.forEach { take ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onLoadSavedTake(take) },
                            color = ElevatedBezel,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, HairlineDivider)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Waves, contentDescription = null, tint = NeonCyan)
                                Column {
                                    Text(take.name, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                    Text("${"%.2f".format(take.durationSec)}s", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
