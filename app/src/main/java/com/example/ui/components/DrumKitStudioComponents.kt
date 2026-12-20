package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.drums.BeaterSide
import com.example.drums.CustomDrumKitState
import com.example.drums.DrumAddonType
import com.example.drums.DrumComponentLibrary
import com.example.drums.DrumKitPreset
import com.example.drums.DrumKitStyle
import com.example.drums.DrumPieceCategory
import com.example.drums.MAX_MAIN_KIT_PIECES
import com.example.drums.MountedAddonPiece
import com.example.drums.PlacedKitPiece
import com.example.ui.theme.AmberHot
import com.example.ui.theme.BrushedPanel
import com.example.ui.theme.ElevatedBezel
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.MagentaFx
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianChassis
import com.example.ui.theme.TacCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletMod
import kotlin.math.hypot
import kotlin.math.min

/**
 * Interactive Electric & Non-Electric Arrangeable Drum Kit Studio:
 * - Supports selecting & customizing up to 7 main kit pieces
 * - Drag-to-arrange 2D drum rug coordinates + left/right-handed mirror
 * - Mounts optional add-ons onto kit hosts (Cowbell on Snare, Tambourine on Hi-Hat,
 *   Maraca on Double-Pedal L/R Beater, Jam Block, Bar Chime)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrumKitStudioSection(
    kitState: CustomDrumKitState,
    onSetStyle: (DrumKitStyle) -> Unit,
    onApplyPreset: (DrumKitPreset) -> Unit,
    onToggleArrangeMode: () -> Unit,
    onFlipLeftHanded: () -> Unit,
    onSelectSlot: (String?) -> Unit,
    onSetTargetBeater: (BeaterSide) -> Unit,
    onHitPiece: (String, BeaterSide) -> Unit,
    onHitAddon: (String) -> Unit,
    onMovePiece: (String, Float, Float) -> Unit,
    onAddPiece: (String) -> Unit,
    onSwapPiece: (String, String) -> Unit,
    onRemovePiece: (String) -> Unit,
    onUpdatePieceParams: (String, Float?, Float?, Float?, Boolean?) -> Unit,
    onAttachAddon: (DrumAddonType, String, BeaterSide) -> Unit,
    onRemoveAddon: (String) -> Unit,
    onToggleAddonCoupled: (String) -> Unit,
    onSetAddonStyle: (String, DrumKitStyle) -> Unit,
    onSetAddonBeaterSide: (String, BeaterSide) -> Unit,
    onRoutePieceToSeqLane: (String, Int, BeaterSide) -> Unit,
    onSendPieceToDeck: (String, BeaterSide) -> Unit,
    modifier: Modifier = Modifier
) {
    var libraryFilter by remember { mutableStateOf<DrumKitStyle?>(null) }
    var showLibrary by remember { mutableStateOf(false) }

    val selectedPiece = kitState.selectedPiece
    val accent = if (kitState.kitStyle == DrumKitStyle.ACOUSTIC) AmberHot else NeonCyan

    HardwarePanel(
        borderColor = accent.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        // 1. Header & Style / Mode Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ARRANGEABLE DRUM KIT STUDIO",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = kitState.lastHitSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (kitState.statusError != null) TacCoral else accent,
                    maxLines = 1
                )
            }
            Surface(
                color = if (kitState.canAddMainPiece) EmeraldSignal.copy(alpha = 0.16f) else AmberHot.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (kitState.canAddMainPiece) EmeraldSignal else AmberHot)
            ) {
                Text(
                    text = "${kitState.mainPieceCount}/$MAX_MAIN_KIT_PIECES MAIN",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (kitState.canAddMainPiece) EmeraldSignal else AmberHot,
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("drum_piece_count")
                )
            }
        }

        if (kitState.statusError != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = TacCoral.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, TacCoral),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = kitState.statusError,
                    style = MaterialTheme.typography.labelSmall,
                    color = TacCoral,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Style Toggle (Non-Electric Acoustic vs Electric E-Kit) + Arrange / Mirror
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HardwareChipToggle(
                label = "NON-ELECTRIC (ACOUSTIC)",
                selected = kitState.kitStyle == DrumKitStyle.ACOUSTIC,
                onClick = { onSetStyle(DrumKitStyle.ACOUSTIC) },
                accentColor = AmberHot,
                modifier = Modifier.testTag("drum_style_acoustic")
            )
            HardwareChipToggle(
                label = "ELECTRIC (SYNTH E-KIT)",
                selected = kitState.kitStyle == DrumKitStyle.ELECTRIC,
                onClick = { onSetStyle(DrumKitStyle.ELECTRIC) },
                accentColor = NeonCyan,
                modifier = Modifier.testTag("drum_style_electric")
            )
            HardwareChipToggle(
                label = if (kitState.arrangeMode) "ARRANGE: ON (DRAG)" else "ARRANGE STAGE",
                selected = kitState.arrangeMode,
                onClick = onToggleArrangeMode,
                accentColor = EmeraldSignal,
                modifier = Modifier.testTag("drum_mode_arrange")
            )
            HardwareChipToggle(
                label = if (kitState.isLeftHanded) "LEFTY KIT" else "FLIP L/R",
                selected = kitState.isLeftHanded,
                onClick = onFlipLeftHanded,
                accentColor = VioletMod,
                modifier = Modifier.testTag("drum_flip_lr")
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Starter Kit Presets
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DrumKitPreset.entries.forEach { preset ->
                val presetAccent = if (preset.style == DrumKitStyle.ACOUSTIC) AmberHot else NeonCyan
                HardwareChipToggle(
                    label = preset.label,
                    selected = kitState.activePresetId == preset.id,
                    onClick = { onApplyPreset(preset) },
                    accentColor = presetAccent,
                    modifier = Modifier.testTag("drum_preset_${preset.id}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Interactive 2D Circular Drum Rug Stage
        DrumKitInteractiveStageCanvas(
            kitState = kitState,
            onHitPiece = onHitPiece,
            onHitAddon = onHitAddon,
            onSelectSlot = onSelectSlot,
            onMovePiece = onMovePiece
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 3. Direct Piece & Double-Pedal Beater Quick Pads (Accessible 48dp+ touch targets)
        Text(
            text = if (kitState.arrangeMode) "SELECT PIECE ON STAGE TO INSPECT / DRAG" else "KIT PIECES & MOUNTED ADD-ONS (TAP TO PLAY)",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            kitState.mainPieces.forEach { piece ->
                val isSel = piece.slotId == selectedPiece?.slotId
                val pColor = if (piece.style == DrumKitStyle.ACOUSTIC) AmberHot else NeonCyan
                val addonCount = kitState.mountedAddons.count { it.targetSlotId == piece.slotId }
                val suffix = if (addonCount > 0) " +$addonCount" else ""
                HardwareChipToggle(
                    label = "${piece.customLabel}$suffix",
                    selected = isSel,
                    onClick = {
                        onSelectSlot(piece.slotId)
                        if (!kitState.arrangeMode) {
                            onHitPiece(piece.slotId, BeaterSide.NONE)
                        }
                    },
                    accentColor = pColor,
                    modifier = Modifier.testTag("drum_piece_chip_${piece.slotId}")
                )
            }
            val dblPedal = kitState.mainPieces.firstOrNull { it.category == DrumPieceCategory.DOUBLE_PEDAL }
            if (dblPedal != null) {
                HardwareChipToggle(
                    label = "L-BEATER",
                    selected = kitState.lastHitSlotId == dblPedal.slotId && kitState.lastHitBeater == BeaterSide.LEFT,
                    onClick = { onHitPiece(dblPedal.slotId, BeaterSide.LEFT) },
                    accentColor = EmeraldSignal,
                    modifier = Modifier.testTag("drum_beater_left")
                )
                HardwareChipToggle(
                    label = "R-BEATER",
                    selected = kitState.lastHitSlotId == dblPedal.slotId && kitState.lastHitBeater == BeaterSide.RIGHT,
                    onClick = { onHitPiece(dblPedal.slotId, BeaterSide.RIGHT) },
                    accentColor = VioletMod,
                    modifier = Modifier.testTag("drum_beater_right")
                )
            }
        }

        // 4. Selected Piece Inspector + Optional Mounted Add-On Controls
        if (selectedPiece != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = ObsidianChassis,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HairlineDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SELECTED: ${selectedPiece.customLabel} (${selectedPiece.style.shortTag} · ${selectedPiece.category.label})",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selectedPiece.style == DrumKitStyle.ACOUSTIC) AmberHot else NeonCyan
                            )
                            Text(
                                text = "Pos (${(selectedPiece.xNorm * 100).toInt()}%, ${(selectedPiece.yNorm * 100).toInt()}%) • MIDI N${selectedPiece.midiNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            HardwareChipToggle(
                                label = if (selectedPiece.isMuted) "MUTED" else "MUTE",
                                selected = selectedPiece.isMuted,
                                onClick = {
                                    onUpdatePieceParams(selectedPiece.slotId, null, null, null, !selectedPiece.isMuted)
                                },
                                accentColor = TacCoral
                            )
                            Surface(
                                color = TacCoral.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, TacCoral),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onRemovePiece(selectedPiece.slotId) }
                                    .testTag("drum_remove_selected")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove Kit Piece", tint = TacCoral)
                                }
                            }
                        }
                    }

                    HardwareParameterSlider(
                        label = "PITCH TUNE",
                        valueText = "${if (selectedPiece.pitchSemitones >= 0) "+" else ""}${"%.1f".format(selectedPiece.pitchSemitones)} st",
                        value = selectedPiece.pitchSemitones,
                        valueRange = -12f..12f,
                        accentColor = accent,
                        onValueChange = { onUpdatePieceParams(selectedPiece.slotId, it, null, null, null) }
                    )
                    HardwareParameterSlider(
                        label = "DECAY / DAMPING",
                        valueText = "${"%.2f".format(selectedPiece.decayScale)}x",
                        value = selectedPiece.decayScale,
                        valueRange = 0.4f..2.0f,
                        accentColor = VioletMod,
                        onValueChange = { onUpdatePieceParams(selectedPiece.slotId, null, it, null, null) }
                    )
                    HardwareParameterSlider(
                        label = "PIECE LEVEL",
                        valueText = "${(selectedPiece.volume * 100).toInt()}%",
                        value = selectedPiece.volume,
                        valueRange = 0.1f..1.2f,
                        accentColor = EmeraldSignal,
                        onValueChange = { onUpdatePieceParams(selectedPiece.slotId, null, null, it, null) }
                    )

                    // Route selected kit sound to 16-Step Sequencer Lanes or Deck
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SEND TO SEQ:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        for (laneIdx in 0..3) {
                            HardwareChipToggle(
                                label = "L${laneIdx + 1}",
                                selected = false,
                                onClick = {
                                    val beater = if (selectedPiece.category.supportsDoubleBeater) kitState.targetBeaterForMount else BeaterSide.NONE
                                    onRoutePieceToSeqLane(selectedPiece.slotId, laneIdx, beater)
                                },
                                accentColor = NeonCyan,
                                modifier = Modifier.testTag("drum_route_lane_$laneIdx")
                            )
                        }
                        HardwareChipToggle(
                            label = "TO DECK",
                            selected = false,
                            onClick = {
                                val beater = if (selectedPiece.category.supportsDoubleBeater) kitState.targetBeaterForMount else BeaterSide.NONE
                                onSendPieceToDeck(selectedPiece.slotId, beater)
                            },
                            accentColor = AmberHot
                        )
                    }

                    // Mount Add-On Percussion onto Selected Main Piece (e.g. Cowbell -> Snare, Tambourine -> Hi-Hat, Maraca -> Double Pedal L/R Beater)
                    Text(
                        text = "MOUNT OPTIONAL ADD-ON TO ${selectedPiece.customLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MagentaFx
                    )
                    if (selectedPiece.category.supportsDoubleBeater) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HardwareChipToggle(
                                label = "TARGET: LEFT BEATER",
                                selected = kitState.targetBeaterForMount == BeaterSide.LEFT,
                                onClick = { onSetTargetBeater(BeaterSide.LEFT) },
                                accentColor = EmeraldSignal,
                                modifier = Modifier.testTag("drum_target_beater_left")
                            )
                            HardwareChipToggle(
                                label = "TARGET: RIGHT BEATER",
                                selected = kitState.targetBeaterForMount == BeaterSide.RIGHT,
                                onClick = { onSetTargetBeater(BeaterSide.RIGHT) },
                                accentColor = VioletMod,
                                modifier = Modifier.testTag("drum_target_beater_right")
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DrumAddonType.entries.forEach { addonType ->
                            val beater = if (selectedPiece.category.supportsDoubleBeater) kitState.targetBeaterForMount else BeaterSide.NONE
                            HardwareChipToggle(
                                label = "+ ${addonType.label.uppercase()}",
                                selected = false,
                                onClick = { onAttachAddon(addonType, selectedPiece.slotId, beater) },
                                accentColor = MagentaFx,
                                modifier = Modifier.testTag("drum_mount_${addonType.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // 5. Mounted Add-On Percussion List
        if (kitState.mountedAddons.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "MOUNTED ADD-ON PERCUSSION (${kitState.mountedAddons.size} ATTACHED · DOES NOT COUNT TOWARD 7 MAIN PIECES)",
                style = MaterialTheme.typography.labelSmall,
                color = MagentaFx
            )
            Spacer(modifier = Modifier.height(4.dp))
            kitState.mountedAddons.forEach { addon ->
                val hostPiece = kitState.mainPieces.firstOrNull { it.slotId == addon.targetSlotId }
                val beaterTag = if (hostPiece?.category?.supportsDoubleBeater == true && addon.beaterSide != BeaterSide.NONE) {
                    " [${addon.beaterSide.shortTag}]"
                } else ""
                Surface(
                    color = ElevatedBezel,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MagentaFx.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${addon.addonType.label} -> ${hostPiece?.customLabel ?: "?"}$beaterTag",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${addon.style.shortTag} • ${if (addon.triggerCoupledWithHost) "Coupled w/ Host Hit" else "Standalone Trigger"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            HardwareChipToggle(
                                label = "HIT",
                                selected = false,
                                onClick = { onHitAddon(addon.instanceId) },
                                accentColor = NeonCyan,
                                modifier = Modifier.testTag("drum_addon_play_${addon.instanceId}")
                            )
                            HardwareChipToggle(
                                label = if (addon.triggerCoupledWithHost) "COUPLED" else "SOLO",
                                selected = addon.triggerCoupledWithHost,
                                onClick = { onToggleAddonCoupled(addon.instanceId) },
                                accentColor = EmeraldSignal,
                                modifier = Modifier.testTag("drum_addon_couple_${addon.instanceId}")
                            )
                            HardwareChipToggle(
                                label = if (addon.style == DrumKitStyle.ACOUSTIC) "AC" else "EL",
                                selected = true,
                                onClick = {
                                    val next = if (addon.style == DrumKitStyle.ACOUSTIC) DrumKitStyle.ELECTRIC else DrumKitStyle.ACOUSTIC
                                    onSetAddonStyle(addon.instanceId, next)
                                },
                                accentColor = if (addon.style == DrumKitStyle.ACOUSTIC) AmberHot else NeonCyan,
                                modifier = Modifier.testTag("drum_addon_style_${addon.instanceId}")
                            )
                            if (hostPiece?.category?.supportsDoubleBeater == true) {
                                HardwareChipToggle(
                                    label = addon.beaterSide.shortTag,
                                    selected = true,
                                    onClick = {
                                        val next = if (addon.beaterSide == BeaterSide.LEFT) BeaterSide.RIGHT else BeaterSide.LEFT
                                        onSetAddonBeaterSide(addon.instanceId, next)
                                    },
                                    accentColor = VioletMod
                                )
                            }
                            HardwareChipToggle(
                                label = "X",
                                selected = false,
                                onClick = { onRemoveAddon(addon.instanceId) },
                                accentColor = TacCoral,
                                modifier = Modifier.testTag("drum_addon_remove_${addon.instanceId}")
                            )
                        }
                    }
                }
            }
        }

        // 6. Acoustic & Electric Component Library Drawer Toggle
        Spacer(modifier = Modifier.height(8.dp))
        HardwareChipToggle(
            label = if (showLibrary) "HIDE KIT COMPONENT LIBRARY" else "CUSTOMIZE KIT LIBRARY (ACOUSTIC & ELECTRIC · ${DrumComponentLibrary.catalog.size} PIECES)",
            selected = showLibrary,
            onClick = { showLibrary = !showLibrary },
            accentColor = accent,
            modifier = Modifier.testTag("drum_toggle_library")
        )

        if (showLibrary) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HardwareChipToggle(
                    label = "ALL (${DrumComponentLibrary.catalog.size})",
                    selected = libraryFilter == null,
                    onClick = { libraryFilter = null },
                    accentColor = TextPrimary,
                    modifier = Modifier.testTag("drum_lib_filter_all")
                )
                HardwareChipToggle(
                    label = "NON-ELECTRIC (ACOUSTIC)",
                    selected = libraryFilter == DrumKitStyle.ACOUSTIC,
                    onClick = { libraryFilter = DrumKitStyle.ACOUSTIC },
                    accentColor = AmberHot,
                    modifier = Modifier.testTag("drum_lib_filter_acoustic")
                )
                HardwareChipToggle(
                    label = "ELECTRIC (E-KIT)",
                    selected = libraryFilter == DrumKitStyle.ELECTRIC,
                    onClick = { libraryFilter = DrumKitStyle.ELECTRIC },
                    accentColor = NeonCyan,
                    modifier = Modifier.testTag("drum_lib_filter_electric")
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            val items = DrumComponentLibrary.forStyle(libraryFilter)
            items.forEach { comp ->
                val itemColor = if (comp.style == DrumKitStyle.ACOUSTIC) AmberHot else NeonCyan
                Surface(
                    color = BrushedPanel,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, itemColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = comp.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${comp.style.shortTag} · ${comp.category.label} · MIDI N${comp.defaultMidiNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = itemColor
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = if (kitState.canAddMainPiece) EmeraldSignal.copy(alpha = 0.18f) else HairlineDivider,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (kitState.canAddMainPiece) EmeraldSignal else TextMuted),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onAddPiece(comp.id) }
                                    .testTag("drum_lib_add_${comp.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Add ${comp.displayName}", tint = if (kitState.canAddMainPiece) EmeraldSignal else TextMuted)
                                    Text(
                                        text = if (kitState.canAddMainPiece) "ADD" else "FULL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (kitState.canAddMainPiece) EmeraldSignal else TextMuted
                                    )
                                }
                            }
                            if (selectedPiece != null) {
                                Surface(
                                    color = itemColor.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, itemColor),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSwapPiece(selectedPiece.slotId, comp.id) }
                                        .testTag("drum_lib_swap_${comp.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap Selected With ${comp.displayName}", tint = itemColor)
                                        Text("SWAP", style = MaterialTheme.typography.labelSmall, color = itemColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrumKitInteractiveStageCanvas(
    kitState: CustomDrumKitState,
    onHitPiece: (String, BeaterSide) -> Unit,
    onHitAddon: (String) -> Unit,
    onSelectSlot: (String?) -> Unit,
    onMovePiece: (String, Float, Float) -> Unit
) {
    val latestState by rememberUpdatedState(kitState)
    val latestOnHitPiece by rememberUpdatedState(onHitPiece)
    val latestOnHitAddon by rememberUpdatedState(onHitAddon)
    val latestOnSelectSlot by rememberUpdatedState(onSelectSlot)
    val latestOnMovePiece by rememberUpdatedState(onMovePiece)
    val textMeasurer = rememberTextMeasurer()

    var draggingSlotId by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(276.dp)
    ) {
        Surface(
            color = Color(0xFF101218),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                width = if (kitState.arrangeMode) 2.dp else 1.5.dp,
                color = if (kitState.arrangeMode) EmeraldSignal else Color(0xFF3E4452)
            ),
            modifier = Modifier
                .fillMaxSize()
                .testTag("drum_stage_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val st = latestState
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val nx = offset.x / w

                            // Check mounted add-on badge centers first if in play mode
                            if (!st.arrangeMode) {
                                st.mountedAddons.forEach { addon ->
                                    val host = st.mainPieces.firstOrNull { it.slotId == addon.targetSlotId } ?: return@forEach
                                    val badgeCenter = computeAddonOffset(host, addon, w, h)
                                    if (hypot(offset.x - badgeCenter.x, offset.y - badgeCenter.y) <= min(w, h) * 0.085f) {
                                        latestOnHitAddon(addon.instanceId)
                                        return@detectTapGestures
                                    }
                                }
                            }

                            val hitPiece = st.mainPieces.minByOrNull { p ->
                                hypot(offset.x - p.xNorm * w, offset.y - p.yNorm * h)
                            }
                            if (hitPiece != null && hypot(offset.x - hitPiece.xNorm * w, offset.y - hitPiece.yNorm * h) <= min(w, h) * 0.19f) {
                                latestOnSelectSlot(hitPiece.slotId)
                                if (!st.arrangeMode) {
                                    val beater = if (hitPiece.category == DrumPieceCategory.DOUBLE_PEDAL) {
                                        if (nx < hitPiece.xNorm) BeaterSide.LEFT else BeaterSide.RIGHT
                                    } else BeaterSide.NONE
                                    latestOnHitPiece(hitPiece.slotId, beater)
                                }
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val st = latestState
                                if (!st.arrangeMode) return@detectDragGestures
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val target = st.mainPieces.minByOrNull { p ->
                                    hypot(start.x - p.xNorm * w, start.y - p.yNorm * h)
                                }
                                if (target != null && hypot(start.x - target.xNorm * w, start.y - target.yNorm * h) <= min(w, h) * 0.22f) {
                                    draggingSlotId = target.slotId
                                    latestOnSelectSlot(target.slotId)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                val slot = draggingSlotId ?: return@detectDragGestures
                                if (!latestState.arrangeMode) return@detectDragGestures
                                change.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val curPiece = latestState.mainPieces.firstOrNull { it.slotId == slot } ?: return@detectDragGestures
                                latestOnMovePiece(
                                    slot,
                                    (curPiece.xNorm + dragAmount.x / w).coerceIn(0.08f, 0.92f),
                                    (curPiece.yNorm + dragAmount.y / h).coerceIn(0.12f, 0.88f)
                                )
                            },
                            onDragEnd = { draggingSlotId = null },
                            onDragCancel = { draggingSlotId = null }
                        )
                    }
            ) {
                drawDrumStage(
                    state = kitState,
                    textMeasurer = textMeasurer
                )
            }
        }
    }
}

private fun computeAddonOffset(
    host: PlacedKitPiece,
    addon: MountedAddonPiece,
    width: Float,
    height: Float
): Offset {
    val hx = host.xNorm * width
    val hy = host.yNorm * height
    val unit = min(width, height)
    if (host.category == DrumPieceCategory.DOUBLE_PEDAL) {
        val dx = when (addon.beaterSide) {
            BeaterSide.LEFT -> -unit * 0.085f
            BeaterSide.RIGHT -> unit * 0.085f
            BeaterSide.NONE -> 0f
        }
        return Offset(hx + dx, hy - unit * 0.095f)
    }
    return Offset(hx + unit * 0.075f, hy - unit * 0.072f)
}

private fun DrawScope.drawDrumStage(
    state: CustomDrumKitState,
    textMeasurer: TextMeasurer
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val isAcousticStage = state.kitStyle == DrumKitStyle.ACOUSTIC

    // 1. Studio wood floor surround + warm overhead stage spotlight
    drawRect(
        brush = androidx.compose.ui.graphics.Brush.radialGradient(
            colors = if (isAcousticStage) {
                listOf(Color(0xFF33271D), Color(0xFF1E1712), Color(0xFF0E0C0B))
            } else {
                listOf(Color(0xFF182231), Color(0xFF10151E), Color(0xFF090B10))
            },
            center = Offset(w * 0.5f, h * 0.48f),
            radius = w * 0.65f
        )
    )

    // Subtle hardwood plank lines
    var plankY = 14f
    while (plankY < h) {
        drawLine(
            color = Color.Black.copy(alpha = 0.2f),
            start = Offset(0f, plankY),
            end = Offset(w, plankY),
            strokeWidth = 1f
        )
        plankY += 22f
    }

    // 2. Woven circular studio drum rug with stitched border
    val rugCenter = Offset(w * 0.5f, h * 0.54f)
    val rugR = unit * 0.46f
    drawCircle(
        color = Color.Black.copy(alpha = 0.55f),
        radius = rugR + 4f,
        center = Offset(rugCenter.x, rugCenter.y + 4f)
    )
    drawCircle(
        brush = androidx.compose.ui.graphics.Brush.radialGradient(
            colors = if (isAcousticStage) {
                listOf(Color(0xFF3A2D28), Color(0xFF261E1B), Color(0xFF1A1412))
            } else {
                listOf(Color(0xFF232833), Color(0xFF181C24), Color(0xFF12151B))
            },
            center = rugCenter,
            radius = rugR
        ),
        radius = rugR,
        center = rugCenter
    )
    // Woven rug rings & stitching
    drawCircle(
        color = if (isAcousticStage) Color(0xFF8C5A34).copy(alpha = 0.35f) else NeonCyan.copy(alpha = 0.2f),
        radius = rugR * 0.96f,
        center = rugCenter,
        style = Stroke(width = 2.2f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.06f),
        radius = rugR * 0.62f,
        center = rugCenter,
        style = Stroke(width = 1f)
    )

    // 3. Draw realistic hardware stands connecting to pieces (subtle dark chrome tripod lines)
    state.mainPieces.forEach { piece ->
        if (piece.category == DrumPieceCategory.CRASH || piece.category == DrumPieceCategory.RIDE ||
            piece.category == DrumPieceCategory.HIHAT || piece.category == DrumPieceCategory.FX_CYMBAL
        ) {
            val cx = piece.xNorm * w
            val cy = piece.yNorm * h
            drawLine(
                color = Color(0xFF565E6E).copy(alpha = 0.45f),
                start = Offset(cx, cy),
                end = Offset(cx + (cx - w * 0.5f) * 0.08f, cy + unit * 0.14f),
                strokeWidth = 3f
            )
        }
    }

    // 4. Draw main kit pieces with photorealistic materials
    state.mainPieces.forEach { piece ->
        val cx = piece.xNorm * w
        val cy = piece.yNorm * h
        val center = Offset(cx, cy)
        val isSelected = piece.slotId == state.selectedSlotId
        val isHit = piece.slotId == state.lastHitSlotId
        val isAcoustic = piece.style == DrumKitStyle.ACOUSTIC
        val isCymbal = piece.category == DrumPieceCategory.CRASH ||
            piece.category == DrumPieceCategory.RIDE ||
            piece.category == DrumPieceCategory.HIHAT ||
            piece.category == DrumPieceCategory.FX_CYMBAL

        val baseRadius = when (piece.category) {
            DrumPieceCategory.KICK, DrumPieceCategory.DOUBLE_PEDAL -> unit * 0.132f
            DrumPieceCategory.RIDE, DrumPieceCategory.CRASH -> unit * 0.122f
            DrumPieceCategory.SNARE, DrumPieceCategory.FLOOR_TOM -> unit * 0.112f
            DrumPieceCategory.HIHAT -> unit * 0.098f
            DrumPieceCategory.RACK_TOM, DrumPieceCategory.FX_CYMBAL -> unit * 0.092f
        }

        // Cast drop shadow onto drum rug
        drawCircle(
            color = Color.Black.copy(alpha = 0.6f),
            radius = baseRadius * 1.06f,
            center = Offset(cx + 2.5f, cy + 5f)
        )

        if (isCymbal) {
            // Photorealistic lathed brass cymbal (or dark electric rubber pad)
            if (isAcoustic) {
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFB5862A),
                            Color(0xFFF6D97A),
                            Color(0xFF94681C),
                            Color(0xFFFFEA9E),
                            Color(0xFFAA7C24),
                            Color(0xFFF2CF6A),
                            Color(0xFFB5862A)
                        ),
                        center = center
                    ),
                    radius = baseRadius,
                    center = center
                )
                // Concentric lathe grooves
                for (rFrac in listOf(0.84f, 0.70f, 0.56f)) {
                    drawCircle(
                        color = Color(0xFF5A3C0D).copy(alpha = 0.25f),
                        radius = baseRadius * rFrac,
                        center = center,
                        style = Stroke(width = 0.9f)
                    )
                }
                // Raised bell dome
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF3C4), Color(0xFFD8A842), Color(0xFF7D5817)),
                        center = Offset(cx - baseRadius * 0.08f, cy - baseRadius * 0.08f),
                        radius = baseRadius * 0.34f
                    ),
                    radius = baseRadius * 0.28f,
                    center = center
                )
                // Felt washer + chrome wingnut
                drawCircle(Color(0xFF1F1E1C), radius = baseRadius * 0.12f, center = center)
                drawCircle(Color(0xFFD0D6E0), radius = baseRadius * 0.06f, center = center)
            } else {
                // Rubberized electronic V-drum cymbal pad
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF232730),
                            Color(0xFF3E4554),
                            Color(0xFF1C2028),
                            Color(0xFF475061),
                            Color(0xFF232730)
                        ),
                        center = center
                    ),
                    radius = baseRadius,
                    center = center
                )
                drawCircle(
                    color = NeonCyan.copy(alpha = if (isHit) 0.9f else 0.35f),
                    radius = baseRadius * 0.88f,
                    center = center,
                    style = Stroke(width = 1.6f)
                )
                drawCircle(Color(0xFF14171D), radius = baseRadius * 0.24f, center = center)
                drawCircle(Color(0xFFB5BCC9), radius = baseRadius * 0.06f, center = center)
            }
        } else if (piece.category == DrumPieceCategory.DOUBLE_PEDAL) {
            // Bass drum shell + maple hoop + realistic twin chrome footboards
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = if (isAcoustic) {
                        listOf(Color(0xFF8C4A22), Color(0xFF4D2611), Color(0xFF241107))
                    } else {
                        listOf(Color(0xFF2C3444), Color(0xFF181C26), Color(0xFF0E1016))
                    },
                    center = Offset(cx - baseRadius * 0.2f, cy - baseRadius * 0.2f),
                    radius = baseRadius * 1.15f
                ),
                radius = baseRadius,
                center = center
            )
            drawCircle(
                color = if (isAcoustic) Color(0xFFD5A96A) else Color(0xFF63708A),
                radius = baseRadius * 0.94f,
                center = center,
                style = Stroke(width = 3.2f)
            )
            val pedalY = cy + baseRadius * 0.26f
            val pedalW = baseRadius * 0.56f
            val pedalH = baseRadius * 0.98f
            val leftX = cx - baseRadius * 0.72f
            val rightX = cx + baseRadius * 0.16f

            listOf(
                Triple(leftX, BeaterSide.LEFT, EmeraldSignal),
                Triple(rightX, BeaterSide.RIGHT, VioletMod)
            ).forEach { (px, side, glow) ->
                val hitThis = isHit && state.lastHitBeater == side
                drawRoundRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            if (hitThis) glow else Color(0xFF8B93A3),
                            if (hitThis) glow.copy(alpha = 0.5f) else Color(0xFF393E4A)
                        ),
                        startY = pedalY - pedalH * 0.35f,
                        endY = pedalY + pedalH * 0.65f
                    ),
                    topLeft = Offset(px, pedalY - pedalH * 0.35f),
                    size = Size(pedalW, pedalH),
                    cornerRadius = CornerRadius(7f, 7f)
                )
                drawRoundRect(
                    color = if (hitThis) Color.White else Color(0xFF1B1E26),
                    topLeft = Offset(px + 2f, pedalY - pedalH * 0.28f),
                    size = Size(pedalW - 4f, pedalH * 0.85f),
                    cornerRadius = CornerRadius(5f, 5f),
                    style = Stroke(width = 1.2f)
                )
                // White felt beater head
                drawCircle(
                    color = if (hitThis) Color.White else Color(0xFFEBE4D6),
                    radius = 5.5f,
                    center = Offset(px + pedalW / 2f, pedalY - pedalH * 0.42f)
                )
                drawText(
                    textMeasurer = textMeasurer,
                    text = if (side == BeaterSide.LEFT) "L" else "R",
                    topLeft = Offset(px + pedalW * 0.32f, pedalY + pedalH * 0.05f),
                    style = TextStyle(color = Color(0xFF101318), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                )
            }
        } else {
            // Photorealistic snare / tom / kick drum shell + chrome hoop + tension lugs + coated/mesh head
            val rimChrome = androidx.compose.ui.graphics.Brush.sweepGradient(
                colors = listOf(Color(0xFFD5DCE6), Color(0xFF565E6B), Color(0xFFF0F4F8), Color(0xFF444B57), Color(0xFFD5DCE6)),
                center = center
            )
            // Outer chrome counter-hoop
            drawCircle(brush = rimChrome, radius = baseRadius, center = center)
            // Inner drumhead
            val headR = baseRadius * 0.86f
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = when {
                        piece.isMuted -> listOf(Color(0xFF4A4E57), Color(0xFF2B2E35))
                        isAcoustic -> listOf(Color(0xFFFAF5EA), Color(0xFFE6DAC3), Color(0xFFCBBBA0))
                        else -> listOf(Color(0xFF2F3747), Color(0xFF1B202A), Color(0xFF12151C))
                    },
                    center = Offset(cx - headR * 0.22f, cy - headR * 0.22f),
                    radius = headR * 1.25f
                ),
                radius = headR,
                center = center
            )
            // Tension lugs around the chrome hoop (8 lugs)
            val lugCount = if (piece.category == DrumPieceCategory.SNARE || piece.category == DrumPieceCategory.FLOOR_TOM) 8 else 6
            for (i in 0 until lugCount) {
                val ang = i * (2.0 * kotlin.math.PI / lugCount)
                val lx = cx + (baseRadius * 0.94f * kotlin.math.cos(ang)).toFloat()
                val ly = cy + (baseRadius * 0.94f * kotlin.math.sin(ang)).toFloat()
                drawCircle(color = Color(0xFF1D2026), radius = 3.2f, center = Offset(lx, ly))
                drawCircle(color = Color(0xFFE6ECF5), radius = 1.9f, center = Offset(lx - 0.4f, ly - 0.4f))
            }
            // Electric trigger ring or acoustic snare logo dot
            if (!isAcoustic) {
                drawCircle(
                    color = NeonCyan.copy(alpha = if (isHit) 0.95f else 0.45f),
                    radius = headR * 0.82f,
                    center = center,
                    style = Stroke(width = 1.8f)
                )
            }
        }

        // Hit shockwave glow or selection ring
        if (isHit) {
            drawCircle(
                color = EmeraldSignal.copy(alpha = 0.55f),
                radius = baseRadius * 1.12f,
                center = center,
                style = Stroke(width = 4f)
            )
        } else if (isSelected) {
            drawCircle(
                color = if (state.arrangeMode) EmeraldSignal else Color.White.copy(alpha = 0.9f),
                radius = baseRadius * 1.07f,
                center = center,
                style = Stroke(width = 2.6f)
            )
        }

        // Crisp high-contrast label pill on drumhead
        val labelLayout = textMeasurer.measure(
            piece.customLabel,
            TextStyle(
                color = if (isAcoustic && !isCymbal && piece.category != DrumPieceCategory.DOUBLE_PEDAL) {
                    Color(0xFF23180E)
                } else {
                    Color.White
                },
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold
            )
        )
        val lblOffset = if (piece.category == DrumPieceCategory.DOUBLE_PEDAL) {
            Offset(cx - labelLayout.size.width / 2f, cy - baseRadius * 0.62f)
        } else {
            Offset(cx - labelLayout.size.width / 2f, cy - labelLayout.size.height / 2f)
        }
        drawText(textLayoutResult = labelLayout, topLeft = lblOffset)
    }

    // 5. Mounted glossy add-on percussion pieces
    state.mountedAddons.forEach { addon ->
        val host = state.mainPieces.firstOrNull { it.slotId == addon.targetSlotId } ?: return@forEach
        val badgeCenter = computeAddonOffset(host, addon, w, h)
        val badgeRadius = unit * 0.058f
        val isAddonHit = addon.instanceId == state.lastHitAddonId
        val badgeColor = when (addon.addonType) {
            DrumAddonType.COWBELL -> Color(0xFF2B2F38)
            DrumAddonType.TAMBOURINE -> Color(0xFFD0D6E0)
            DrumAddonType.MARACA -> EmeraldSignal
            DrumAddonType.JAM_BLOCK -> MagentaFx
            DrumAddonType.CHIME_SPLASHER -> AmberHot
        }

        // Chrome mounting rod
        drawLine(
            color = Color(0xFFB8C0CE),
            start = Offset(host.xNorm * w, host.yNorm * h),
            end = badgeCenter,
            strokeWidth = 3f
        )
        if (addon.addonType == DrumAddonType.COWBELL) {
            val bellPath = Path().apply {
                moveTo(badgeCenter.x - badgeRadius * 0.55f, badgeCenter.y - badgeRadius * 0.68f)
                lineTo(badgeCenter.x + badgeRadius * 0.55f, badgeCenter.y - badgeRadius * 0.68f)
                lineTo(badgeCenter.x + badgeRadius * 0.85f, badgeCenter.y + badgeRadius * 0.68f)
                lineTo(badgeCenter.x - badgeRadius * 0.85f, badgeCenter.y + badgeRadius * 0.68f)
                close()
            }
            drawPath(
                bellPath,
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = if (isAddonHit) listOf(Color.White, AmberHot) else listOf(Color(0xFF5D6472), Color(0xFF1D2026)),
                    start = Offset(badgeCenter.x - badgeRadius, badgeCenter.y - badgeRadius),
                    end = Offset(badgeCenter.x + badgeRadius, badgeCenter.y + badgeRadius)
                )
            )
            drawPath(bellPath, color = AmberHot, style = Stroke(width = 1.4f))
        } else {
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = if (isAddonHit) listOf(Color.White, EmeraldSignal) else listOf(badgeColor, Color(0xFF20242C)),
                    center = Offset(badgeCenter.x - badgeRadius * 0.25f, badgeCenter.y - badgeRadius * 0.25f),
                    radius = badgeRadius * 1.3f
                ),
                radius = badgeRadius,
                center = badgeCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = badgeRadius,
                center = badgeCenter,
                style = Stroke(width = 1.2f)
            )
        }
        val tag = addon.addonType.shortTag.take(4)
        val tagLayout = textMeasurer.measure(
            tag,
            TextStyle(color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold)
        )
        drawText(
            textLayoutResult = tagLayout,
            topLeft = Offset(badgeCenter.x - tagLayout.size.width / 2f, badgeCenter.y - tagLayout.size.height / 2f)
        )
    }

    if (state.arrangeMode) {
        val hintLayout = textMeasurer.measure(
            "ARRANGE MODE: DRAG ANY PIECE",
            TextStyle(color = EmeraldSignal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        )
        drawText(hintLayout, topLeft = Offset(12f, 10f))
    }
}
