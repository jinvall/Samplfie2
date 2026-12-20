package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.StudioActionStrip
import com.example.ui.components.StudioCompactIconButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberHot
import com.example.ui.theme.ElevatedBezel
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

/**
 * INSTRUMENTS SPOKE:
 * Tactile MPC/Push-style performance pads, modern FL Studio-inspired 16-step channel rack,
 * master tempo/swing controls, single-row preset strip, and MIDI hardware interface.
 */
@OptIn(ExperimentalFoundationApi::class)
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
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 0. Arrangeable & Customizable Electric / Non-Electric Drum Kit Studio
        DrumKitStudioSection(
            kitState = customDrumKitState,
            onSetStyle = onSetDrumStyle,
            onApplyPreset = { onApplyDrumPreset(it) },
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

        // 1. Sequencer Master Console & Tactile Performance Pads
        HardwarePanel(borderColor = AmberHot.copy(alpha = 0.45f)) {
            StudioSectionHeader(
                title = "SEQ & PADS",
                subtitle = "STEP ${sequencerState.currentStep + 1}/16 • ${sequencerState.bpm.toInt()} BPM",
                accentColor = AmberHot,
                trailing = {
                    Button(
                        onClick = onToggleSequencerPlay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sequencerState.isPlaying) TacCoral else EmeraldSignal
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("seq_play_button")
                    ) {
                        Icon(
                            imageVector = if (sequencerState.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = "Sequencer Play/Stop",
                            tint = ObsidianChassis,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = if (sequencerState.isPlaying) " STOP" else " PLAY",
                            color = ObsidianChassis,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))
            // Illuminated MPC-style trigger pads
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sequencerState.lanes.forEachIndexed { idx, lane ->
                    val padColor = laneColors[idx % laneColors.size]
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onTriggerLanePad(lane.id) }
                            .testTag("inst_pad_${lane.id}"),
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, padColor.copy(alpha = 0.65f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            padColor.copy(alpha = 0.24f),
                                            SegmentedTrackBg
                                        )
                                    )
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(padColor.copy(alpha = 0.9f))
                                    .align(Alignment.BottomCenter)
                            )
                            Text(
                                text = lane.name,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    HardwareParameterSlider(
                        label = "TEMPO",
                        valueText = "${sequencerState.bpm.toInt()} BPM",
                        value = sequencerState.bpm,
                        valueRange = 60f..180f,
                        accentColor = AmberHot,
                        onValueChange = onSetBpm
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    HardwareParameterSlider(
                        label = "SWING",
                        valueText = "${(sequencerState.swing * 100).toInt()}%",
                        value = sequencerState.swing,
                        valueRange = 0f..0.45f,
                        accentColor = VioletMod,
                        onValueChange = onSetSwing
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            StudioActionStrip {
                HardwareChipToggle(
                    label = "TO TRACKS",
                    selected = false,
                    onClick = onBounceSequencerToTimeline,
                    accentColor = VioletMod,
                    modifier = Modifier.testTag("seq_bounce_timeline")
                )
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
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Long-press any step pad to cycle velocity",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 2. Modern 16-Step Channel Rack Lanes
        sequencerState.lanes.forEachIndexed { idx, lane ->
            val laneColor = laneColors[idx % laneColors.size]
            val isSilenced = lane.isMuted || (sequencerState.lanes.any { it.isSolo } && !lane.isSolo)
            HardwarePanel(borderColor = if (isSilenced) HairlineDivider else laneColor.copy(alpha = 0.48f)) {
                StudioSectionHeader(
                    title = lane.name,
                    subtitle = "${lane.steps.count { it }} ACTIVE • ${(lane.volume * 100).toInt()}%",
                    accentColor = if (isSilenced) TextMuted else laneColor
                )
                Spacer(modifier = Modifier.height(8.dp))
                StudioActionStrip {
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
                Spacer(modifier = Modifier.height(6.dp))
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
                            val groupBase = if (isOddBeatGroup) ElevatedBezel.copy(alpha = 0.65f) else SegmentedTrackBg
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .combinedClickable(
                                        onClick = { onToggleSequencerStep(lane.id, stepIdx) },
                                        onLongClick = { onCycleStepVelocity(lane.id, stepIdx) }
                                    )
                                    .testTag("seq_step_${lane.id}_$stepIdx"),
                                color = if (isOn) laneColor.copy(alpha = (0.35f + 0.62f * vel).coerceIn(0.35f, 1f)) else groupBase,
                                border = BorderStroke(
                                    width = if (isCursor) 2.dp else 0.75.dp,
                                    color = when {
                                        isCursor -> Color.White
                                        isOn -> laneColor
                                        else -> SurfaceHighlight.copy(alpha = 0.4f)
                                    }
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .background(
                                                when {
                                                    isCursor -> Color.White
                                                    isOn -> Color.White.copy(alpha = 0.85f)
                                                    stepIdx % 4 == 0 -> laneColor.copy(alpha = 0.4f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .align(Alignment.TopCenter)
                                    )
                                    Text(
                                        text = "${stepIdx + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isOn || stepIdx % 4 == 0) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (isOn) ObsidianChassis else if (stepIdx % 4 == 0) TextPrimary else TextMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                    if (isOn) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(vel)
                                                .height(3.dp)
                                                .background(ObsidianChassis.copy(alpha = 0.65f))
                                                .align(Alignment.BottomStart)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (rowBlock == 0) Spacer(modifier = Modifier.height(5.dp))
                }
            }
        }

        // 3. Hardware MIDI Interface Panel
        HardwarePanel(borderColor = if (midiState.connectedDevices.isNotEmpty()) EmeraldSignal else HairlineDivider) {
            StudioSectionHeader(
                title = "MIDI INTERFACE",
                subtitle = if (midiState.isSupported) {
                    "${midiState.connectedDevices.size} DEV • ${midiState.syncedBpm?.let { "CLK ${it.toInt()} BPM" } ?: "INTERNAL CLK"}"
                } else {
                    "UNAVAILABLE"
                },
                accentColor = if (midiState.connectedDevices.isNotEmpty()) EmeraldSignal else NeonCyan,
                trailing = {
                    StudioCompactIconButton(
                        icon = Icons.Filled.Refresh,
                        contentDescription = "Refresh MIDI Devices",
                        onClick = onRefreshMidi,
                        tint = NeonCyan,
                        modifier = Modifier.testTag("midi_refresh_button")
                    )
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            StudioActionStrip {
                HardwareChipToggle(
                    label = "64-CH VMC",
                    selected = false,
                    onClick = onOpenVmc,
                    accentColor = VioletMod,
                    modifier = Modifier.testTag("inst_open_vmc_button")
                )
                HardwareChipToggle(
                    label = "TUNER",
                    selected = false,
                    onClick = onOpenTuner,
                    accentColor = AmberHot,
                    modifier = Modifier.testTag("inst_open_tuner_button")
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "N36–39 Loops • N40–43 Pads • N48–72 Pitch • CC1/74 Wah • CC71 Drive • CC91/93 Space",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextMuted
            )

            if (midiState.connectedDevices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                midiState.connectedDevices.forEach { dev ->
                    Surface(
                        color = SegmentedTrackBg,
                        border = BorderStroke(1.dp, EmeraldSignal.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "${dev.manufacturer} ${dev.name} (IN:${dev.inputPortCount} OUT:${dev.outputPortCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSignal,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            if (midiState.recentLog.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("MIDI LOG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondary)
                midiState.recentLog.take(4).forEach { entry ->
                    Text(
                        text = entry,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
