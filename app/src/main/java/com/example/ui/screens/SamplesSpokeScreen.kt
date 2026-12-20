package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.SAMPLER_MODULE_COUNT
import com.example.audio.SamplerModuleSlot
import com.example.studio.LooperState
import com.example.ui.LoopEditorState
import com.example.ui.SavedTakeItem
import com.example.ui.components.HardwareChipToggle
import com.example.ui.components.HardwarePanel
import com.example.ui.components.HardwareParameterSlider
import com.example.ui.components.StudioActionStrip
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberHot
import com.example.ui.theme.ElevatedBezel
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.MagentaFx
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianChassis
import com.example.ui.theme.SegmentedTrackBg
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TacCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletMod

/**
 * SAMPLES SPOKE:
 * Modern 4-Slot DJ Looper, Loop Sample Refinement Editor, Koala/MPC-inspired
 * 12-Module Hardware Sampler grid, and horizontal Saved .WAV Bank.
 */
@Composable
fun SamplesSpokeScreen(
    looperState: LooperState,
    loopEditorState: LoopEditorState,
    savedTakes: List<SavedTakeItem>,
    hasEditorAudio: Boolean,
    onSetBpm: (Float) -> Unit,
    onToggleLooperPlay: () -> Unit,
    onAssignEditorToLoop: (Int) -> Unit,
    onToggleLoopSlot: (Int) -> Unit,
    onToggleLoopMute: (Int) -> Unit,
    onClearLoopSlot: (Int) -> Unit,
    onSetLoopBars: (Int, Int) -> Unit,
    onBounceLooperToEditor: () -> Unit,
    onImportAudioClick: () -> Unit,
    onLoadSavedTake: (SavedTakeItem) -> Unit,
    onLoadSlotIntoRefiner: (Int) -> Unit,
    onUpdateLoopSelection: (Float, Float) -> Unit,
    onSnapZeroCrossing: () -> Unit,
    onTrimLoop: () -> Unit,
    onSetLoopFades: (Float, Float) -> Unit,
    onApplyFades: () -> Unit,
    onReverseLoop: () -> Unit,
    onNormalizeLoop: () -> Unit,
    onRemoveDcLoop: () -> Unit,
    onTuneLoopPitchSpeed: (Float, Float) -> Unit,
    onResetLoopRefiner: () -> Unit,
    onAuditionLoopRefiner: () -> Unit,
    onCommitRefinerToSlot: () -> Unit,
    onSendRefinerToDeck: () -> Unit,
    onToggleLoopSlotLock: (Int) -> Unit = {},
    samplerSlots: List<SamplerModuleSlot> = List(SAMPLER_MODULE_COUNT) { idx ->
        SamplerModuleSlot(index = idx, label = "M${idx + 1}")
    },
    onTriggerSamplerModule: (Int) -> Unit = {},
    onStopSamplerModule: (Int) -> Unit = {},
    onStopAllSamplerModules: () -> Unit = {},
    onLoadDeckToSamplerModule: (Int) -> Unit = {},
    onImportFileToSamplerModule: (Int) -> Unit = {},
    onToggleSamplerLock: (Int) -> Unit = {},
    onToggleSamplerLoop: (Int) -> Unit = {},
    onUpdateSamplerParams: (Int, Float?, Float?, Float?) -> Unit = { _, _, _, _ -> },
    onClearSamplerModule: (Int) -> Unit = {},
    onBounceSamplerToDeck: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedSamplerIdx by remember { mutableIntStateOf(0) }
    val normalizedSamplerSlots = if (samplerSlots.size == SAMPLER_MODULE_COUNT) {
        samplerSlots
    } else {
        List(SAMPLER_MODULE_COUNT) { idx ->
            samplerSlots.getOrNull(idx) ?: SamplerModuleSlot(index = idx, label = "M${idx + 1}")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Looper Master Console
        HardwarePanel(borderColor = EmeraldSignal.copy(alpha = 0.45f)) {
            StudioSectionHeader(
                title = "4-SLOT LOOPER",
                subtitle = "${looperState.bpm.toInt()} BPM • TAP REFINE TO EDIT",
                accentColor = EmeraldSignal,
                trailing = {
                    Button(
                        onClick = onToggleLooperPlay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (looperState.isRunning) TacCoral else EmeraldSignal
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("looper_play_button")
                    ) {
                        Icon(
                            imageVector = if (looperState.isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = "Looper Play/Stop",
                            tint = ObsidianChassis,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = if (looperState.isRunning) " STOP" else " RUN",
                            color = ObsidianChassis,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { looperState.barProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = EmeraldSignal,
                trackColor = SegmentedTrackBg
            )

            Spacer(modifier = Modifier.height(8.dp))
            HardwareParameterSlider(
                label = "LOOPER TEMPO",
                valueText = "${looperState.bpm.toInt()} BPM",
                value = looperState.bpm,
                valueRange = 60f..180f,
                accentColor = AmberHot,
                onValueChange = onSetBpm
            )

            StudioActionStrip {
                HardwareChipToggle(
                    label = "MIX -> DECK",
                    selected = false,
                    onClick = onBounceLooperToEditor,
                    accentColor = VioletMod,
                    modifier = Modifier.testTag("looper_bounce_button")
                )
                HardwareChipToggle(
                    label = "IMPORT AUDIO",
                    selected = false,
                    onClick = onImportAudioClick,
                    accentColor = NeonCyan,
                    modifier = Modifier.testTag("samples_import_button")
                )
            }
        }

        // 2. Compact Looper Slots A–D
        looperState.slots.forEach { slot ->
            val slotLoaded = slot.buffer != null
            val isRefiningThis = loopEditorState.selectedSlotId == slot.id && loopEditorState.workingBuffer != null
            val slotAccent = when {
                isRefiningThis -> AmberHot
                slot.isActive && !slot.isMuted && looperState.isRunning -> EmeraldSignal
                slot.isActive -> NeonCyan
                else -> TextMuted
            }
            HardwarePanel(
                borderColor = when {
                    isRefiningThis -> AmberHot.copy(alpha = 0.7f)
                    slot.isActive && !slot.isMuted && looperState.isRunning -> EmeraldSignal.copy(alpha = 0.65f)
                    slot.isActive -> NeonCyan.copy(alpha = 0.5f)
                    else -> HairlineDivider
                }
            ) {
                val buf = slot.buffer
                StudioSectionHeader(
                    title = "${slot.label} ${if (buf != null) "(${"%.2f".format(buf.durationSeconds)}s)" else "(EMPTY)"}",
                    subtitle = "${slot.bars} BAR CYCLE${if (slot.isSampleLocked) " • LOCKED" else ""}",
                    accentColor = slotAccent
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasEditorAudio) {
                        HardwareChipToggle(
                            label = if (slot.isSampleLocked) "REBIND" else "BIND",
                            selected = false,
                            onClick = { onAssignEditorToLoop(slot.id) },
                            accentColor = NeonCyan,
                            modifier = Modifier.testTag("loop_load_${slot.id}")
                        )
                    }
                    HardwareChipToggle(
                        label = "REFINE",
                        selected = isRefiningThis,
                        onClick = { onLoadSlotIntoRefiner(slot.id) },
                        accentColor = AmberHot,
                        modifier = Modifier.testTag("loop_refine_${slot.id}")
                    )
                    HardwareChipToggle(
                        label = if (slot.isActive) "ON" else "OFF",
                        selected = slot.isActive,
                        onClick = { onToggleLoopSlot(slot.id) },
                        accentColor = EmeraldSignal,
                        modifier = Modifier.testTag("loop_toggle_${slot.id}")
                    )
                    HardwareChipToggle(
                        label = "M",
                        selected = slot.isMuted,
                        onClick = { onToggleLoopMute(slot.id) },
                        accentColor = TacCoral
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                StudioActionStrip {
                    listOf(1, 2, 4).forEach { barCount ->
                        HardwareChipToggle(
                            label = "${barCount}B",
                            selected = slot.bars == barCount,
                            onClick = { onSetLoopBars(slot.id, barCount) },
                            accentColor = AmberHot
                        )
                    }
                    if (slotLoaded) {
                        HardwareChipToggle(
                            label = if (slot.isSampleLocked) "LOCKED" else "OPEN",
                            selected = slot.isSampleLocked,
                            onClick = { onToggleLoopSlotLock(slot.id) },
                            accentColor = AmberHot,
                            modifier = Modifier.testTag("loop_lock_${slot.id}")
                        )
                        HardwareChipToggle(
                            label = "CLR",
                            selected = false,
                            onClick = { onClearLoopSlot(slot.id) },
                            accentColor = TacCoral
                        )
                    }
                }
            }
        }

        // 3. Dedicated Loop Sample Refinement Editor
        val working = loopEditorState.workingBuffer
        HardwarePanel(
            borderColor = if (working != null) AmberHot.copy(alpha = 0.65f) else HairlineDivider,
            modifier = Modifier.testTag("loop_refiner_panel")
        ) {
            StudioSectionHeader(
                title = "LOOP REFINER • SLOT ${'A' + loopEditorState.selectedSlotId}",
                subtitle = loopEditorState.statusNote,
                accentColor = AmberHot
            )

            if (working != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SegmentedTrackBg)
                        .border(0.75.dp, SurfaceHighlight.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val midY = h / 2f
                        val sX = loopEditorState.loopStartFrac * w
                        val eX = loopEditorState.loopEndFrac * w

                        drawRect(
                            color = AmberHot.copy(alpha = 0.14f),
                            topLeft = Offset(sX, 0f),
                            size = Size((eX - sX).coerceAtLeast(2f), h)
                        )
                        val maxPeaks = loopEditorState.peaks.maxPeaks
                        val minPeaks = loopEditorState.peaks.minPeaks
                        if (maxPeaks.isNotEmpty()) {
                            val colW = w / maxPeaks.size
                            for (i in maxPeaks.indices) {
                                val x = i * colW + colW * 0.5f
                                val topY = midY - maxPeaks[i] * (midY * 0.85f)
                                val botY = midY - minPeaks[i] * (midY * 0.85f)
                                val inRange = (i.toFloat() / maxPeaks.size) in loopEditorState.loopStartFrac..loopEditorState.loopEndFrac
                                drawLine(
                                    color = if (inRange) NeonCyan else TextMuted.copy(alpha = 0.55f),
                                    start = Offset(x, topY),
                                    end = Offset(x, botY),
                                    strokeWidth = (colW * 0.72f).coerceAtLeast(1.5f)
                                )
                            }
                        }
                        drawLine(NeonCyan, Offset(sX, 0f), Offset(sX, h), strokeWidth = 2.dp.toPx())
                        drawLine(AmberHot, Offset(eX, 0f), Offset(eX, h), strokeWidth = 2.dp.toPx())
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        HardwareParameterSlider(
                            label = "LOOP IN",
                            valueText = "${"%.2f".format(loopEditorState.loopStartFrac * working.durationSeconds)}s",
                            value = loopEditorState.loopStartFrac,
                            valueRange = 0f..0.95f,
                            accentColor = NeonCyan,
                            onValueChange = { onUpdateLoopSelection(it, loopEditorState.loopEndFrac) }
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        HardwareParameterSlider(
                            label = "LOOP OUT",
                            valueText = "${"%.2f".format(loopEditorState.loopEndFrac * working.durationSeconds)}s",
                            value = loopEditorState.loopEndFrac,
                            valueRange = 0.05f..1f,
                            accentColor = AmberHot,
                            onValueChange = { onUpdateLoopSelection(loopEditorState.loopStartFrac, it) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        HardwareParameterSlider(
                            label = "FADE IN",
                            valueText = "${loopEditorState.fadeInMs.toInt()} ms",
                            value = loopEditorState.fadeInMs,
                            valueRange = 0f..2000f,
                            accentColor = EmeraldSignal,
                            onValueChange = { onSetLoopFades(it, loopEditorState.fadeOutMs) }
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        HardwareParameterSlider(
                            label = "FADE OUT",
                            valueText = "${loopEditorState.fadeOutMs.toInt()} ms",
                            value = loopEditorState.fadeOutMs,
                            valueRange = 0f..2000f,
                            accentColor = EmeraldSignal,
                            onValueChange = { onSetLoopFades(loopEditorState.fadeInMs, it) }
                        )
                    }
                }
                HardwareParameterSlider(
                    label = "FINE PITCH",
                    valueText = "${if (loopEditorState.pitchSemitones >= 0) "+" else ""}${"%.1f".format(loopEditorState.pitchSemitones)} st",
                    value = loopEditorState.pitchSemitones,
                    valueRange = -12f..12f,
                    accentColor = VioletMod,
                    onValueChange = { onTuneLoopPitchSpeed(it, loopEditorState.speedFactor) }
                )

                StudioActionStrip {
                    HardwareChipToggle("ZERO-X", false, onSnapZeroCrossing, NeonCyan, Modifier.testTag("loop_refine_zerocross"))
                    HardwareChipToggle("TRIM", false, onTrimLoop, AmberHot, Modifier.testTag("loop_refine_trim"))
                    HardwareChipToggle("FADES", false, onApplyFades, EmeraldSignal, Modifier.testTag("loop_refine_fade"))
                    HardwareChipToggle("REV", loopEditorState.isReversed, onReverseLoop, MagentaFx, Modifier.testTag("loop_refine_reverse"))
                    HardwareChipToggle("NORM", false, onNormalizeLoop, EmeraldSignal, Modifier.testTag("loop_refine_normalize"))
                    HardwareChipToggle("DC FIX", false, onRemoveDcLoop, VioletMod)
                    HardwareChipToggle("RESET", false, onResetLoopRefiner, TacCoral)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onAuditionLoopRefiner,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSignal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("loop_refine_audition")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = ObsidianChassis, modifier = Modifier.size(16.dp))
                        Text(
                            text = " AUDITION",
                            color = ObsidianChassis,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onCommitRefinerToSlot,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberHot),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("loop_refine_commit")
                    ) {
                        Icon(Icons.Filled.ContentCut, contentDescription = null, tint = ObsidianChassis, modifier = Modifier.size(16.dp))
                        Text(
                            text = " COMMIT ${'A' + loopEditorState.selectedSlotId}",
                            color = ObsidianChassis,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HardwareChipToggle(
                        label = "DECK",
                        selected = false,
                        onClick = onSendRefinerToDeck,
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("loop_refine_to_deck")
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                HardwareChipToggle(
                    label = "LOAD SLOT A TO REFINER",
                    selected = false,
                    onClick = { onLoadSlotIntoRefiner(0) },
                    accentColor = AmberHot,
                    modifier = Modifier.testTag("loop_refine_quickstart")
                )
            }
        }

        // 4. Illuminated 12-Module MPC/Koala Sampler Grid
        val activeModule = normalizedSamplerSlots[selectedSamplerIdx.coerceIn(0, SAMPLER_MODULE_COUNT - 1)]
        HardwarePanel(
            borderColor = NeonCyan.copy(alpha = 0.5f),
            modifier = Modifier.testTag("hardware_sampler_12_panel")
        ) {
            val loadedCount = normalizedSamplerSlots.count { it.hasSample }
            val playingCount = normalizedSamplerSlots.count { it.isPlaying }
            StudioSectionHeader(
                title = "12-MODULE SAMPLER",
                subtitle = "$loadedCount/12 LOADED • $playingCount ACTIVE • MP3/WAV",
                accentColor = NeonCyan
            )
            Spacer(modifier = Modifier.height(8.dp))
            StudioActionStrip {
                HardwareChipToggle(
                    label = "STOP ALL",
                    selected = false,
                    onClick = onStopAllSamplerModules,
                    accentColor = TacCoral,
                    modifier = Modifier.testTag("sampler_stop_all")
                )
                HardwareChipToggle(
                    label = "BOUNCE -> DECK",
                    selected = false,
                    onClick = onBounceSamplerToDeck,
                    accentColor = VioletMod,
                    modifier = Modifier.testTag("sampler_bounce_deck")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 580.dp) 4 else 3
                val rows = normalizedSamplerSlots.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    rows.forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            rowSlots.forEach { modSlot ->
                                val isSel = modSlot.index == selectedSamplerIdx
                                val padAccent = when {
                                    modSlot.isPlaying -> EmeraldSignal
                                    isSel -> NeonCyan
                                    modSlot.hasSample -> AmberHot
                                    else -> SurfaceHighlight
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(80.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedSamplerIdx = modSlot.index
                                            if (modSlot.hasSample) {
                                                if (modSlot.isPlaying) {
                                                    onStopSamplerModule(modSlot.index)
                                                } else {
                                                    onTriggerSamplerModule(modSlot.index)
                                                }
                                            }
                                        }
                                        .testTag("sampler_pad_${modSlot.index}"),
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (isSel || modSlot.isPlaying) 1.5.dp else 0.75.dp,
                                        color = padAccent.copy(alpha = if (modSlot.hasSample || isSel) 0.8f else 0.35f)
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        if (modSlot.isPlaying) EmeraldSignal.copy(alpha = 0.24f)
                                                        else if (isSel) NeonCyan.copy(alpha = 0.16f)
                                                        else ElevatedBezel.copy(alpha = 0.5f),
                                                        SegmentedTrackBg
                                                    )
                                                )
                                            )
                                    ) {
                                        if (modSlot.isPlaying || modSlot.hasSample) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(3.dp)
                                                    .background(padAccent.copy(alpha = if (modSlot.isPlaying) 1f else 0.55f))
                                                    .align(Alignment.BottomCenter)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 8.dp, vertical = 7.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = modSlot.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (modSlot.isPlaying) EmeraldSignal else if (isSel) NeonCyan else TextPrimary,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (modSlot.isLocked) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Lock,
                                                            contentDescription = "Locked",
                                                            tint = AmberHot,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(
                                                                when {
                                                                    modSlot.isPlaying -> EmeraldSignal
                                                                    modSlot.hasSample -> AmberHot
                                                                    else -> HairlineDivider.copy(alpha = 0.5f)
                                                                }
                                                            )
                                                    )
                                                }
                                            }
                                            Text(
                                                text = modSlot.sampleName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (modSlot.hasSample) TextPrimary else TextMuted,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (modSlot.hasSample) {
                                                    "${modSlot.sourceFormatTag} · ${"%.1f".format(modSlot.buffer?.durationSeconds ?: 0f)}s"
                                                } else {
                                                    "EMPTY"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (modSlot.isPlaying) EmeraldSignal else TextMuted,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowSlots.size < columns) {
                                repeat(columns - rowSlots.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            // Selected Module Detail Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SegmentedTrackBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, SurfaceHighlight.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${activeModule.label} • ${activeModule.sampleName}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = NeonCyan,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                        )
                        Text(
                            text = if (activeModule.hasSample) activeModule.sourceFormatTag else "NO SAMPLE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberHot,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    StudioActionStrip {
                        Button(
                            onClick = {
                                if (activeModule.isPlaying) onStopSamplerModule(activeModule.index)
                                else onTriggerSamplerModule(activeModule.index)
                            },
                            enabled = activeModule.hasSample,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activeModule.isPlaying) TacCoral else EmeraldSignal
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sampler_trigger_selected")
                        ) {
                            Icon(
                                imageVector = if (activeModule.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = "Trigger or stop module",
                                tint = ObsidianChassis,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (activeModule.isPlaying) "STOP" else "TRIG",
                                color = ObsidianChassis,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        if (hasEditorAudio) {
                            HardwareChipToggle(
                                label = "DECK -> ${activeModule.label}",
                                selected = false,
                                onClick = { onLoadDeckToSamplerModule(activeModule.index) },
                                accentColor = NeonCyan,
                                modifier = Modifier.testTag("sampler_bind_deck")
                            )
                        }
                        HardwareChipToggle(
                            label = "IMPORT",
                            selected = false,
                            onClick = { onImportFileToSamplerModule(activeModule.index) },
                            accentColor = AmberHot,
                            modifier = Modifier.testTag("sampler_import_file")
                        )
                        HardwareChipToggle(
                            label = if (activeModule.isLocked) "LOCKED" else "OPEN",
                            selected = activeModule.isLocked,
                            onClick = { onToggleSamplerLock(activeModule.index) },
                            accentColor = AmberHot,
                            modifier = Modifier.testTag("sampler_toggle_lock")
                        )
                        HardwareChipToggle(
                            label = if (activeModule.isLooping) "LOOP ON" else "LOOP OFF",
                            selected = activeModule.isLooping,
                            onClick = { onToggleSamplerLoop(activeModule.index) },
                            accentColor = EmeraldSignal,
                            modifier = Modifier.testTag("sampler_toggle_loop")
                        )
                        if (activeModule.hasSample) {
                            HardwareChipToggle(
                                label = "CLR",
                                selected = false,
                                onClick = { onClearSamplerModule(activeModule.index) },
                                accentColor = TacCoral,
                                modifier = Modifier.testTag("sampler_clear_selected")
                            )
                        }
                    }

                    HardwareParameterSlider(
                        label = "GAIN",
                        valueText = "${(activeModule.gain * 100).toInt()}%",
                        value = activeModule.gain,
                        valueRange = 0f..1.5f,
                        accentColor = EmeraldSignal,
                        onValueChange = { onUpdateSamplerParams(activeModule.index, it, null, null) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            HardwareParameterSlider(
                                label = "PAN",
                                valueText = "${(activeModule.pan * 100).toInt()}%",
                                value = activeModule.pan,
                                valueRange = -1f..1f,
                                accentColor = NeonCyan,
                                onValueChange = { onUpdateSamplerParams(activeModule.index, null, it, null) }
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            HardwareParameterSlider(
                                label = "PITCH",
                                valueText = "${if (activeModule.pitchSemitones >= 0f) "+" else ""}${"%.1f".format(activeModule.pitchSemitones)} st",
                                value = activeModule.pitchSemitones,
                                valueRange = -12f..12f,
                                accentColor = VioletMod,
                                onValueChange = { onUpdateSamplerParams(activeModule.index, null, null, it) }
                            )
                        }
                    }
                }
            }
        }

        // 5. Horizontal Saved .WAV Sample Bank
        if (savedTakes.isNotEmpty()) {
            HardwarePanel {
                StudioSectionHeader(
                    title = "LOCAL .WAV BANK",
                    subtitle = "${savedTakes.size} FILES",
                    accentColor = NeonCyan
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    savedTakes.forEach { take ->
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
                                Icon(Icons.Filled.Waves, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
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
