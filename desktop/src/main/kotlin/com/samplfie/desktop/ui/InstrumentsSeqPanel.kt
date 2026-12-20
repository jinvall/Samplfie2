package com.samplfie.desktop.ui

import com.samplfie.desktop.drums.BeaterSide
import com.samplfie.desktop.drums.CustomDrumKitState
import com.samplfie.desktop.drums.DrumAddonType
import com.samplfie.desktop.drums.DrumKitPreset
import com.samplfie.desktop.drums.DrumKitStyle
import com.samplfie.desktop.midi.VmcEngineState
import com.samplfie.desktop.studio.DesktopSequencerPreset
import com.samplfie.desktop.studio.DesktopSequencerState
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.GridLayout
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JSlider

/**
 * Instruments Spoke Panel for Desktop:
 * - 4 Live One-Shot Trigger Pads (Sample, 808 Kick, 909 Snare, Hi-Hat)
 * - FL Studio-grade 16-Step Sequencer Grid (4 lanes x 16 steps + Volume + Solo + Mute + Fill + Clear + Presets)
 * - Right-click any step pad to cycle velocity (48% / 80% / 100%)
 * - Linux Hardware MIDI / VMC quick summary & Jump to 64-Ch VMC Mapper
 */
class InstrumentsSeqPanel(
    private val onToggleSeqPlay: () -> Unit,
    private val onTriggerPad: (Int) -> Unit,
    private val onToggleStep: (Int, Int) -> Unit,
    private val onToggleLaneMute: (Int) -> Unit,
    private val onAssignDeckToLane: (Int) -> Unit,
    private val onSetBpm: (Float) -> Unit,
    private val onSetSwing: (Float) -> Unit,
    private val onBounceSeqToTimeline: () -> Unit,
    private val onRefreshMidi: () -> Unit,
    private val onOpenVmcMapper: () -> Unit,
    private val onToggleCompanionOverdubRx: () -> Unit = {},
    private val onClearPattern: () -> Unit = {},
    private val onUndoPattern: () -> Unit = {},
    private val onSetDrumStyle: (DrumKitStyle) -> Unit = {},
    private val onApplyDrumPreset: (DrumKitPreset) -> Unit = {},
    private val onToggleDrumArrangeMode: () -> Unit = {},
    private val onFlipDrumKitLeftHanded: () -> Unit = {},
    private val onSelectDrumSlot: (String?) -> Unit = {},
    private val onSetTargetBeater: (BeaterSide) -> Unit = {},
    private val onHitDrumPiece: (String, BeaterSide) -> Unit = { _, _ -> },
    private val onHitDrumAddon: (String) -> Unit = {},
    private val onMoveDrumPiece: (String, Float, Float) -> Unit = { _, _, _ -> },
    private val onAddDrumPiece: (String) -> Unit = {},
    private val onSwapDrumPiece: (String, String) -> Unit = { _, _ -> },
    private val onRemoveDrumPiece: (String) -> Unit = {},
    private val onUpdateDrumPieceParams: (String, Float?, Float?, Float?, Boolean?) -> Unit = { _, _, _, _, _ -> },
    private val onAttachDrumAddon: (DrumAddonType, String, BeaterSide) -> Unit = { _, _, _ -> },
    private val onRemoveDrumAddon: (String) -> Unit = {},
    private val onToggleDrumAddonCoupled: (String) -> Unit = {},
    private val onSetDrumAddonStyle: (String, DrumKitStyle) -> Unit = { _, _ -> },
    private val onSetDrumAddonBeaterSide: (String, BeaterSide) -> Unit = { _, _ -> },
    private val onRouteDrumPieceToSeqLane: (String, Int, BeaterSide) -> Unit = { _, _, _ -> },
    private val onSendDrumPieceToDeck: (String, BeaterSide) -> Unit = { _, _ -> },
    private val onToggleLaneLock: (Int) -> Unit = {},
    private val onToggleLaneSolo: (Int) -> Unit = {},
    private val onSetLaneVolume: (Int, Float) -> Unit = { _, _ -> },
    private val onClearLane: (Int) -> Unit = {},
    private val onApplyEuclideanFill: (Int, Int) -> Unit = { _, _ -> },
    private val onApplySequencerPreset: (DesktopSequencerPreset) -> Unit = {},
    private val onCycleStepVelocity: (Int, Int) -> Unit = { _, _ -> }
) : JPanel() {

    private val drumKitPanel = DesktopDrumKitPanel(
        onSetStyle = onSetDrumStyle,
        onApplyPreset = onApplyDrumPreset,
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
        onRouteToSeqLane = onRouteDrumPieceToSeqLane,
        onSendToDeck = onSendDrumPieceToDeck
    )

    private var updating = false
    private var lastSeqState = DesktopSequencerState()

    private val playSeqBtn = StudioTheme.hardwareButton("RUN SEQ", StudioTheme.AmberHot, filled = true) { onToggleSeqPlay() }
    private val bpmLabel = StudioTheme.hardwareLabel("124 BPM", StudioTheme.AmberHot, StudioTheme.MonoFont)
    private val bpmSlider = StudioTheme.hardwareSlider(60, 180, 124)
    private val swingLabel = StudioTheme.hardwareLabel("SWING 8%", StudioTheme.NeonCyan, StudioTheme.MonoFont)
    private val swingSlider = StudioTheme.hardwareSlider(0, 45, 8)
    private val companionRxBtn = StudioTheme.hardwareButton("COMPANION OVERDUB RX: ON", StudioTheme.EmeraldSignal, filled = true) {
        onToggleCompanionOverdubRx()
    }
    private val midiSummary = StudioTheme.hardwareLabel("MIDI PORTS: 0 IN / 0 OUT", StudioTheme.NeonCyan, StudioTheme.MonoFont)

    private val stepButtons = Array(4) { arrayOfNulls<JButton>(16) }
    private val laneNameLabels = arrayOfNulls<javax.swing.JLabel>(4)
    private val laneMuteButtons = arrayOfNulls<JButton>(4)
    private val laneSoloButtons = arrayOfNulls<JButton>(4)
    private val laneLockButtons = arrayOfNulls<JButton>(4)
    private val laneVolSliders = arrayOfNulls<JSlider>(4)

    init {
        background = StudioTheme.ObsidianChassis
        layout = BorderLayout()

        val root = JPanel().apply {
            background = StudioTheme.ObsidianChassis
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            StudioTheme.setScaledPadding(this, 10, 12, 10, 12)
        }

        root.add(drumKitPanel)
        root.add(Box.createVerticalStrut(StudioTheme.s(10)))

        // Top Sequencer Controls
        val ctrlBar = StudioTheme.hardwarePanel(StudioTheme.AmberHot).apply {
            layout = StudioWrapLayout(FlowLayout.LEFT, 10, 4)
            add(StudioTheme.hardwareLabel("16-STEP SEQUENCER & PADS", StudioTheme.AmberHot, StudioTheme.TitleFont))
            add(playSeqBtn)
            add(bpmLabel)
            bpmSlider.addChangeListener {
                bpmLabel.text = "${bpmSlider.value} BPM"
                if (!updating && !bpmSlider.valueIsAdjusting) onSetBpm(bpmSlider.value.toFloat())
            }
            add(bpmSlider)
            add(swingLabel)
            swingSlider.addChangeListener {
                swingLabel.text = "SWING ${swingSlider.value}%"
                if (!updating && !swingSlider.valueIsAdjusting) onSetSwing(swingSlider.value / 100f)
            }
            add(swingSlider)
            add(StudioTheme.hardwareButton("BOUNCE BEAT -> TRACK 3", StudioTheme.VioletMod) { onBounceSeqToTimeline() })
            add(companionRxBtn)
            add(StudioTheme.hardwareButton("UNDO PASS", StudioTheme.NeonCyan) { onUndoPattern() })
            add(StudioTheme.hardwareButton("CLEAR PAT", StudioTheme.TacCoral) { onClearPattern() })
        }
        root.add(ctrlBar)
        root.add(Box.createVerticalStrut(StudioTheme.s(8)))

        // Live Performance Trigger Pads
        val padPanel = StudioTheme.hardwarePanel(StudioTheme.NeonCyan).apply {
            layout = BorderLayout(0, StudioTheme.s(6))
            add(StudioTheme.hardwareLabel("LIVE DRUM & SAMPLE PADS (CLICK TO TRIGGER ONE-SHOT)", StudioTheme.NeonCyan, StudioTheme.LabelFont), BorderLayout.NORTH)
            val grid = JPanel(GridLayout(1, 4, StudioTheme.s(10), 0)).apply {
                isOpaque = false
                val labels = listOf("PAD 1 · DECK/SAMPLE", "PAD 2 · 808 KICK", "PAD 3 · 909 SNARE", "PAD 4 · HI-HAT")
                val colors = listOf(StudioTheme.NeonCyan, StudioTheme.TacCoral, StudioTheme.AmberHot, StudioTheme.EmeraldSignal)
                for (i in 0 until 4) {
                    add(StudioTheme.hardwareButton(labels[i], colors[i], filled = true) { onTriggerPad(i) }.apply {
                        StudioTheme.setScaledPrefSize(this, 140, 48)
                    })
                }
            }
            add(grid, BorderLayout.CENTER)
        }
        root.add(padPanel)
        root.add(Box.createVerticalStrut(StudioTheme.s(10)))

        // 4 x 16 Step Matrix (FL Studio Channel Rack style)
        val matrixPanel = StudioTheme.hardwarePanel(StudioTheme.AmberHot).apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            val matHeader = StudioTheme.wrapRowPanel(FlowLayout.LEFT, 8, 2).apply {
                add(StudioTheme.hardwareLabel("16-STEP CHANNEL RACK", StudioTheme.AmberHot, StudioTheme.TitleFont))
                DesktopSequencerPreset.entries.filter { it != DesktopSequencerPreset.CLEAR }.forEach { preset ->
                    add(StudioTheme.hardwareButton(preset.label, StudioTheme.AmberHot) { onApplySequencerPreset(preset) })
                }
                add(StudioTheme.hardwareLabel("• RIGHT-CLICK STEP = VELOCITY", StudioTheme.TextMuted, StudioTheme.LabelFont))
            }
            add(matHeader)
            add(Box.createVerticalStrut(StudioTheme.s(6)))

            for (laneId in 0 until 4) {
                val laneRow = object : JPanel(BorderLayout(StudioTheme.s(8), 0)) {
                    override fun getMaximumSize(): Dimension =
                        Dimension(Int.MAX_VALUE, preferredSize.height.coerceAtLeast(StudioTheme.s(54)))
                }.apply {
                    isOpaque = false
                    val leftCtrl = StudioTheme.wrapRowPanel(FlowLayout.LEFT, 4, 2).apply {
                        StudioTheme.setScaledPrefSize(this, 440, 50)
                        val nameLbl = StudioTheme.hardwareLabel("LANE ${laneId + 1}", StudioTheme.TextPrimary, StudioTheme.MonoFont).apply {
                            StudioTheme.setScaledPrefSize(this, 88, 24)
                        }
                        laneNameLabels[laneId] = nameLbl
                        val muteBtn = StudioTheme.hardwareButton("M", StudioTheme.TacCoral) { onToggleLaneMute(laneId) }.apply {
                            StudioTheme.setScaledPrefSize(this, 42, 26)
                        }
                        laneMuteButtons[laneId] = muteBtn
                        val soloBtn = StudioTheme.hardwareButton("S", StudioTheme.AmberHot) { onToggleLaneSolo(laneId) }.apply {
                            StudioTheme.setScaledPrefSize(this, 36, 26)
                        }
                        laneSoloButtons[laneId] = soloBtn
                        val fillBtn = StudioTheme.hardwareButton("FILL", StudioTheme.VioletMod) { onApplyEuclideanFill(laneId, 5) }.apply {
                            StudioTheme.setScaledPrefSize(this, 52, 26)
                        }
                        val clrBtn = StudioTheme.hardwareButton("CLR", StudioTheme.TacCoral) { onClearLane(laneId) }.apply {
                            StudioTheme.setScaledPrefSize(this, 48, 26)
                        }
                        val useDeckBtn = StudioTheme.hardwareButton("DECK", StudioTheme.NeonCyan) { onAssignDeckToLane(laneId) }.apply {
                            StudioTheme.setScaledPrefSize(this, 56, 26)
                        }
                        val lockBtn = StudioTheme.hardwareButton("OPEN", StudioTheme.TextSecondary) { onToggleLaneLock(laneId) }.apply {
                            StudioTheme.setScaledPrefSize(this, 54, 26)
                        }
                        laneLockButtons[laneId] = lockBtn
                        val volSlider = StudioTheme.hardwareSlider(0, 120, 85).apply {
                            StudioTheme.setScaledPrefSize(this, 68, 20)
                            addChangeListener {
                                if (!updating && !valueIsAdjusting) onSetLaneVolume(laneId, value / 100f)
                            }
                        }
                        laneVolSliders[laneId] = volSlider
                        add(nameLbl); add(muteBtn); add(soloBtn); add(fillBtn); add(clrBtn); add(useDeckBtn); add(lockBtn); add(volSlider)
                    }

                    val stepsGrid = JPanel(GridLayout(1, 16, StudioTheme.s(4), 0)).apply {
                        isOpaque = false
                        for (step in 0 until 16) {
                            val btn = JButton("${step + 1}").apply {
                                StudioTheme.trackFont(this, "SansSerif", java.awt.Font.BOLD, 11f)
                                margin = java.awt.Insets(2, 1, 2, 1)
                                StudioTheme.setScaledMinSize(this, 28, 38)
                                StudioTheme.setScaledPrefSize(this, 36, 42)
                                isFocusPainted = false
                                foreground = StudioTheme.TextPrimary
                                background = StudioTheme.GunmetalDeck
                                addActionListener { onToggleStep(laneId, step) }
                                addMouseListener(object : MouseAdapter() {
                                    override fun mousePressed(e: MouseEvent) {
                                        if (javax.swing.SwingUtilities.isRightMouseButton(e)) {
                                            onCycleStepVelocity(laneId, step)
                                        }
                                    }
                                })
                            }
                            stepButtons[laneId][step] = btn
                            add(btn)
                        }
                    }

                    add(leftCtrl, BorderLayout.WEST)
                    add(stepsGrid, BorderLayout.CENTER)
                }
                add(laneRow)
                add(Box.createVerticalStrut(StudioTheme.s(6)))
            }
        }
        root.add(matrixPanel)
        root.add(Box.createVerticalStrut(StudioTheme.s(10)))

        // Linux HW MIDI + Open 64-Ch VMC
        val midiBar = StudioTheme.hardwarePanel(StudioTheme.NeonCyan).apply {
            layout = StudioWrapLayout(FlowLayout.LEFT, 10, 4)
            add(StudioTheme.hardwareLabel("ALSA / HARDWARE MIDI & 64-CH VMC:", StudioTheme.NeonCyan, StudioTheme.TitleFont))
            add(midiSummary)
            add(StudioTheme.hardwareButton("SCAN MIDI PORTS", StudioTheme.EmeraldSignal) { onRefreshMidi() })
            add(StudioTheme.hardwareButton("OPEN 64-CH VMC MAPPER", StudioTheme.NeonCyan, filled = true) { onOpenVmcMapper() })
        }
        root.add(midiBar)
        root.add(Box.createVerticalGlue())

        add(StudioTheme.styleScrollPane(JScrollPane(root)), BorderLayout.CENTER)
    }

    fun updateState(seq: DesktopSequencerState, vmc: VmcEngineState, drumKit: CustomDrumKitState = CustomDrumKitState()) {
        drumKitPanel.updateState(drumKit)
        updating = true
        try {
            lastSeqState = seq
            playSeqBtn.text = if (seq.isPlaying) "STOP SEQ" else "RUN SEQ"
            if (!bpmSlider.valueIsAdjusting) {
                bpmSlider.value = seq.bpm.toInt().coerceIn(60, 180)
            }
            bpmLabel.text = "${seq.bpm.toInt()} BPM"
            if (!swingSlider.valueIsAdjusting) {
                swingSlider.value = (seq.swing * 100f).toInt().coerceIn(0, 45)
            }
            swingLabel.text = "SWING ${(seq.swing * 100f).toInt()}%"
            companionRxBtn.text = if (seq.companionOverdubRx) {
                "COMPANION RX: ON (STEP ${seq.companionStepCursor + 1})"
            } else {
                "COMPANION RX: OFF"
            }
            midiSummary.text = "MIDI PORTS: ${vmc.hardwareInputs.size} IN / ${vmc.hardwareOutputs.size} OUT • ${vmc.lastEventSummary}"

            val laneColors = listOf(StudioTheme.NeonCyan, StudioTheme.TacCoral, StudioTheme.AmberHot, StudioTheme.EmeraldSignal)
            seq.lanes.forEachIndexed { laneIdx, lane ->
                val laneColor = laneColors.getOrElse(laneIdx) { StudioTheme.NeonCyan }
                laneNameLabels[laneIdx]?.text = lane.name
                laneMuteButtons[laneIdx]?.text = if (lane.isMuted) "MUT" else "M"
                laneSoloButtons[laneIdx]?.let { sb ->
                    sb.foreground = if (lane.isSolo) StudioTheme.AmberHot else StudioTheme.TextSecondary
                }
                laneLockButtons[laneIdx]?.let { lb ->
                    lb.text = if (lane.isSampleLocked) "LOCK" else "OPEN"
                    lb.foreground = if (lane.isSampleLocked) StudioTheme.AmberHot else StudioTheme.TextSecondary
                }
                laneVolSliders[laneIdx]?.let { vs ->
                    if (!vs.valueIsAdjusting) vs.value = (lane.volume * 100f).toInt().coerceIn(0, 120)
                }
                for (step in 0 until 16) {
                    val btn = stepButtons[laneIdx][step] ?: continue
                    val on = lane.steps.getOrElse(step) { false }
                    val vel = lane.stepVelocities.getOrElse(step) { 0.9f }.coerceIn(0.35f, 1f)
                    val isHead = seq.isPlaying && seq.currentStep == step
                    val oddBeatGroup = ((step / 4) % 2) == 1
                    btn.background = when {
                        isHead && on -> StudioTheme.EmeraldSignal
                        isHead -> StudioTheme.ElevatedBezel
                        on -> Color(
                            (laneColor.red * vel).toInt().coerceIn(0, 255),
                            (laneColor.green * vel).toInt().coerceIn(0, 255),
                            (laneColor.blue * vel).toInt().coerceIn(0, 255)
                        )
                        oddBeatGroup -> StudioTheme.BrushedPanel
                        else -> StudioTheme.ObsidianChassis
                    }
                    btn.text = if (on && vel < 0.65f) "${step + 1}·" else if (on && vel > 0.95f) "${step + 1}!" else "${step + 1}"
                    btn.foreground = if (on || isHead) Color.BLACK else if (step % 4 == 0) StudioTheme.TextPrimary else StudioTheme.TextSecondary
                }
            }
        } finally {
            updating = false
        }
    }
}
