package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.sp
import com.example.drums.BeaterSide
import com.example.drums.CustomDrumKitState
import com.example.drums.DrumAddonType
import com.example.drums.DrumKitPreset
import com.example.drums.DrumKitStyle
import com.example.midi.MidiState
import com.example.studio.SequencerPreset
import com.example.studio.SequencerState
import com.example.ui.components.DrumKitStudioSection
import com.example.ui.components.HardwareChipToggle
import com.example.ui.components.HardwarePanel
import com.example.ui.components.HardwareParameterSlider
import com.example.ui.theme.AmberHot
import com.example.ui.theme.ElevatedBezel
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianChassis
import com.example.ui.theme.TacCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletMod

/**
 * INSTRUMENTS SPOKE:
 * Live Drum/Sample Performance Pads, FL Studio-grade 16-Step Channel Rack Sequencer,
 * Master BPM/Swing, Genre Presets, Velocity Lanes, Euclidean Fill, and Android MIDI Hardware Interface.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun InstrumentsSpokeScreen(
    sequencerState: SequencerState,
    midiState: MidiState,
    customDrumKitState: CustomDrumKitState = CustomDrumKitState(),
    hasEditorAudio: Boolean,
    onSetBpm: (Float) -> Unit,
    onToggleSequencerPlay: () -> Unit,
    onToggleSequencerStep: (Int, Int) -> Unit,
    onToggleSequencerMute: (Int) -> Unit,
    onAssignEditorToSeqLane: (Int) -> Unit,
    onTriggerLanePad: (Int) -> Unit,
    onSetSwing: (Float) -> Unit,
    onBounceSequencerToTimeline: () -> Unit,
    onRefreshMidi: () -> Unit,
    onOpenVmc: () -> Unit = {},
    onOpenTuner: () -> Unit = {},
    onSetDrumStyle: (DrumKitStyle) -> Unit = {},
    onApplyDrumPreset: (DrumKitPreset) -> Unit = {},
    onToggleDrumArrangeMode: () -> Unit = {},
    onFlipDrumKitLeftHanded: () -> Unit = {},
    onSelectDrumSlot: (String?) -> Unit = {},
    onSetTargetBeater: (BeaterSide) -> Unit = {},
    onHitDrumPiece: (String, BeaterSide) -> Unit = { _, _ -> },
    onHitDrumAddon: (String) -> Unit = {},
    onMoveDrumPiece: (String, Float, Float) -> Unit = { _, _, _ -> },
    onAddDrumPiece: (String) -> Unit = {},
    onSwapDrumPiece: (String, String) -> Unit = { _, _ -> },
    onRemoveDrumPiece: (String) -> Unit = {},
    onUpdateDrumPieceParams: (String, Float?, Float?, Float?, Boolean?) -> Unit = { _, _, _, _, _ -> },
    onAttachDrumAddon: (DrumAddonType, String, BeaterSide) -> Unit = { _, _, _ -> },
    onRemoveDrumAddon: (String) -> Unit = {},
    onToggleDrumAddonCoupled: (String) -> Unit = {},
    onSetDrumAddonStyle: (String, DrumKitStyle) -> Unit = { _, _ -> },
    onSetDrumAddonBeaterSide: (String, BeaterSide) -> Unit = { _, _ -> },
    onRouteDrumPieceToSeqLane: (String, Int, BeaterSide) -> Unit = { _, _, _ -> },
    onSendDrumPieceToDeck: (String, BeaterSide) -> Unit = { _, _ -> },
    onToggleLaneLock: (Int) -> Unit = {},
    onToggleLaneSolo: (Int) -> Unit = {},
    onSetLaneVolume: (Int, Float) -> Unit = { _, _ -> },
    onClearLane: (Int) -> Unit = {},
    onClearPattern: () -> Unit = {},
    onUndoPattern: () -> Unit = {},
    onApplyEuclideanFill: (Int, Int) -> Unit = { _, _ -> },
    onApplySequencerPreset: (SequencerPreset) -> Unit = {},
    onCycleStepVelocity: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val laneColors = listOf(NeonCyan, TacCoral, AmberHot, EmeraldSignal)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 0. Arrangeable & Customizable Electric / Non-Electric Drum Kit Studio (Up to 7 Main + Add-Ons)
        DrumKitStudioSection(
            kitState = customDrumKitState,
            onSetStyle = onSetDrumStyle,
            onApplyPreset = onApplyPreset@{ onApplyDrumPreset(it) },
            onToggleArrangeMode = onToggleDrumArrangeMode,
            onFlipLeftHanded = onFlipDrumKitLeftHanded,
            onSelectSlot = onSelectDrumSlot,
            onSetTargetBeater = onSetTargetBeater,
            onHitPiece = onHitDrumPiece,
            onHitAddon = onHitDrumAddon,
            onMovePiece = onMoveDrumPiece,
            onAddPiece = onAddDrumPiece,
            onSwapPiece = onSwapDrumPiece,
            onRemovePiece = onRemoveDrumPiece,
            onUpdatePieceParams = onUpdateDrumPieceParams,
            onAttachAddon = onAttachDrumAddon,
            onRemoveAddon = onRemoveDrumAddon,
            onToggleAddonCoupled = onToggleDrumAddonCoupled,
            onSetAddonStyle = onSetDrumAddonStyle,
            onSetAddonBeaterSide = onSetDrumAddonBeaterSide,
            onRoutePieceToSeqLane = onRouteDrumPieceToSeqLane,
            onSendPieceToDeck = onSendDrumPieceToDeck
        )

        // 1. Live Performance Trigger Pads + Sequencer Master Transport
        HardwarePanel(borderColor = AmberHot.copy(alpha = 0.5f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("INSTRUMENTS SPOKE · SEQ & PADS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "Step ${sequencerState.currentStep + 1}/16 • ${sequencerState.bpm.toInt()} BPM",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberHot
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onToggleSequencerPlay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sequencerState.isPlaying) TacCoral else EmeraldSignal
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("seq_play_button")
                    ) {
                        Icon(
                            imageVector = if (sequencerState.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = "Sequencer Play/Stop",
                            tint = ObsidianChassis
                        )
                        Text(
                            text = if (sequencerState.isPlaying) " STOP" else " PLAY",
                            color = ObsidianChassis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    HardwareChipToggle(
                        label = "TO TRACKS",
                        selected = false,
                        onClick = onBounceSequencerToTimeline,
                        accentColor = VioletMod,
                        modifier = Modifier.testTag("seq_bounce_timeline")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("LIVE TRIGGER PADS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sequencerState.lanes.forEachIndexed { idx, lane ->
                    val padColor = laneColors[idx % laneColors.size]
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onTriggerLanePad(lane.id) }
                            .testTag("inst_pad_${lane.id}"),
                        color = padColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, padColor)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                            Text(
                                text = lane.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = padColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HardwareParameterSlider(
                label = "TEMPO (BPM)",
                valueText = "${sequencerState.bpm.toInt()} BPM",
                value = sequencerState.bpm,
                valueRange = 60f..180f,
                accentColor = AmberHot,
                onValueChange = onSetBpm
            )
            HardwareParameterSlider(
                label = "GROOVE SWING",
                valueText = "${(sequencerState.swing * 100).toInt()}%",
                value = sequencerState.swing,
                valueRange = 0f..0.45f,
                accentColor = VioletMod,
                onValueChange = onSetSwing
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text("CHANNEL RACK PRESETS & TOOLS (LONG-PRESS STEP FOR VELOCITY)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SequencerPreset.entries.filter { it != SequencerPreset.CLEAR }.forEach { preset ->
                    HardwareChipToggle(
                        label = preset.label,
                        selected = false,
                        onClick = { onApplySequencerPreset(preset) },
                        accentColor = AmberHot,
                        modifier = Modifier.testTag("seq_preset_${preset.name.lowercase()}")
                    )
                }
                HardwareChipToggle(
                    label = "UNDO",
                    selected = sequencerState.canUndoPattern,
                    onClick = onUndoPattern,
                    accentColor = NeonCyan,
                    modifier = Modifier.testTag("seq_undo_button")
                )
                HardwareChipToggle(
                    label = "CLEAR",
                    selected = false,
                    onClick = onClearPattern,
                    accentColor = TacCoral,
                    modifier = Modifier.testTag("seq_clear_button")
                )
            }
        }

        // 2. FL Studio-grade 16-Step Channel Rack Lanes
        sequencerState.lanes.forEachIndexed { idx, lane ->
            val laneColor = laneColors[idx % laneColors.size]
            val isSilenced = lane.isMuted || (sequencerState.lanes.any { it.isSolo } && !lane.isSolo)
            HardwarePanel(borderColor = if (isSilenced) HairlineDivider else laneColor.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lane.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isSilenced) TextMuted else laneColor
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (hasEditorAudio) {
                            HardwareChipToggle(
                                label = "BIND DECK",
                                selected = false,
                                onClick = { onAssignEditorToSeqLane(lane.id) },
                                accentColor = NeonCyan,
                                modifier = Modifier.testTag("seq_bind_${lane.id}")
                            )
                        }
                        HardwareChipToggle(
                            label = "FILL",
                            selected = false,
                            onClick = { onApplyEuclideanFill(lane.id, 5) },
                            accentColor = VioletMod,
                            modifier = Modifier.testTag("seq_fill_${lane.id}")
                        )
                        HardwareChipToggle(
                            label = "CLR",
                            selected = false,
                            onClick = { onClearLane(lane.id) },
                            accentColor = TacCoral,
                            modifier = Modifier.testTag("seq_clear_lane_${lane.id}")
                        )
                        HardwareChipToggle(
                            label = if (lane.isSampleLocked) "LOCKED" else "OPEN",
                            selected = lane.isSampleLocked,
                            onClick = { onToggleLaneLock(lane.id) },
                            accentColor = AmberHot,
                            modifier = Modifier.testTag("seq_lock_${lane.id}")
                        )
                        HardwareChipToggle(
                            label = "S",
                            selected = lane.isSolo,
                            onClick = { onToggleLaneSolo(lane.id) },
                            accentColor = AmberHot,
                            modifier = Modifier.testTag("seq_solo_${lane.id}")
                        )
                        HardwareChipToggle(
                            label = if (lane.isMuted) "MUTED" else "M",
                            selected = lane.isMuted,
                            onClick = { onToggleSequencerMute(lane.id) },
                            accentColor = TacCoral
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                HardwareParameterSlider(
                    label = "CH VOL",
                    valueText = "${(lane.volume * 100).toInt()}%",
                    value = lane.volume,
                    valueRange = 0f..1.2f,
                    accentColor = laneColor,
                    onValueChange = { onSetLaneVolume(lane.id, it) },
                    testTag = "seq_vol_${lane.id}"
                )
                Spacer(modifier = Modifier.height(6.dp))
                for (rowBlock in 0..1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0..7) {
                            val stepIdx = rowBlock * 8 + col
                            val isOn = lane.steps[stepIdx]
                            val vel = lane.stepVelocities.getOrElse(stepIdx) { 0.9f }.coerceIn(0.25f, 1f)
                            val isCursor = sequencerState.isPlaying && sequencerState.currentStep == stepIdx
                            val isOddBeatGroup = ((stepIdx / 4) % 2) == 1
                            val groupBase = if (isOddBeatGroup) ElevatedBezel.copy(alpha = 0.85f) else ObsidianChassis
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .combinedClickable(
                                        onClick = { onToggleSequencerStep(lane.id, stepIdx) },
                                        onLongClick = { onCycleStepVelocity(lane.id, stepIdx) }
                                    )
                                    .testTag("seq_step_${lane.id}_$stepIdx"),
                                color = when {
                                    isOn -> laneColor.copy(alpha = (0.35f + 0.65f * vel).coerceIn(0.35f, 1f))
                                    else -> groupBase
                                },
                                border = BorderStroke(
                                    width = if (isCursor) 2.dp else 1.dp,
                                    color = if (isCursor) Color.White else if (isOn) laneColor else HairlineDivider
                                ),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    // Top LED cap strip (FL Studio hardware feel)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .background(
                                                when {
                                                    isCursor -> Color.White
                                                    isOn -> Color.White.copy(alpha = 0.85f)
                                                    stepIdx % 4 == 0 -> laneColor.copy(alpha = 0.32f)
                                                    else -> HairlineDivider.copy(alpha = 0.35f)
                                                }
                                            )
                                            .align(Alignment.TopCenter)
                                    )
                                    Text(
                                        text = "${stepIdx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOn) ObsidianChassis else if (stepIdx % 4 == 0) TextPrimary else TextSecondary,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                    // Velocity indicator bar along bottom
                                    if (isOn) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(vel)
                                                .height(3.dp)
                                                .background(ObsidianChassis.copy(alpha = 0.72f))
                                                .align(Alignment.BottomStart)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (rowBlock == 0) Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }

        // 3. Hardware MIDI Interface Panel
        HardwarePanel(borderColor = if (midiState.connectedDevices.isNotEmpty()) EmeraldSignal else HairlineDivider) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("MIDI CONTROLLER INTERFACE", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = if (midiState.isSupported) {
                            "${midiState.connectedDevices.size} DEVICE(S) • ${midiState.syncedBpm?.let { "CLK ${it.toInt()} BPM" } ?: "INTERNAL CLOCK"}"
                        } else {
                            "ANDROID MIDI SERVICE NOT AVAILABLE"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (midiState.connectedDevices.isNotEmpty()) EmeraldSignal else TextSecondary
                    )
                }
                IconButton(
                    onClick = onRefreshMidi,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("midi_refresh_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh MIDI Devices", tint = NeonCyan)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "MAP: N36-39 Loops • N40-43 Drum Pads • N48-72 Chromatic Pitch • CC1/74 Wah • CC71 Drive • CC91 Reverb • CC93 Echo • CC7 Gain",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HardwareChipToggle(
                    label = "OPEN 64-CH VMC",
                    selected = false,
                    onClick = onOpenVmc,
                    accentColor = VioletMod,
                    modifier = Modifier.testTag("inst_open_vmc_button")
                )
                HardwareChipToggle(
                    label = "OPEN TUNER",
                    selected = false,
                    onClick = onOpenTuner,
                    accentColor = AmberHot,
                    modifier = Modifier.testTag("inst_open_tuner_button")
                )
            }

            if (midiState.connectedDevices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                midiState.connectedDevices.forEach { dev ->
                    Surface(
                        color = ObsidianChassis,
                        border = BorderStroke(1.dp, EmeraldSignal.copy(alpha = 0.5f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "${dev.manufacturer} ${dev.name} (IN:${dev.inputPortCount} OUT:${dev.outputPortCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSignal,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }

            if (midiState.recentLog.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("LIVE MIDI TELEMETRY", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                midiState.recentLog.take(5).forEach { entry ->
                    Text(entry, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                }
            }
        }
    }
}
