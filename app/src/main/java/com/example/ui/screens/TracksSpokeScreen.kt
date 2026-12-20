package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import androidx.compose.runtime.remember
import com.example.studio.SyncedPlayheadState
import com.example.studio.TimelineState
import com.example.ui.components.HardwareChipToggle
import com.example.ui.components.HardwarePanel
import com.example.ui.components.HardwareParameterSlider
import com.example.ui.theme.AmberHot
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

/**
 * TRACKS SPOKE:
 * Multi-track timeline arrangement with globally synced playhead across tracks, looper, and sequencer,
 * waveform clip previews, beat-grid snapping, channel strip Gain/Pan faders, and clip Split/Duplicate.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TracksSpokeScreen(
    timelineState: TimelineState,
    syncedPlayhead: SyncedPlayheadState,
    hasEditorAudio: Boolean,
    onSetBpm: (Float) -> Unit,
    onToggleSyncedPlay: () -> Unit,
    onToggleTimelinePlay: () -> Unit,
    onSeekSyncedPlayhead: (Float) -> Unit,
    onAddEditorClipToTrack: (Int) -> Unit,
    onAddLooperToTimeline: () -> Unit,
    onBounceSequencerToTimeline: () -> Unit,
    onNudgeClip: (Int, String, Float) -> Unit,
    onRemoveClip: (Int, String) -> Unit,
    onToggleTrackMute: (Int) -> Unit,
    onToggleTrackSolo: (Int) -> Unit,
    onBounceTimelineToEditor: () -> Unit,
    onSetTrackGain: (Int, Float) -> Unit = { _, _ -> },
    onSetTrackPan: (Int, Float) -> Unit = { _, _ -> },
    onClearTrack: (Int) -> Unit = {},
    onToggleSnapToBeat: () -> Unit = {},
    onDuplicateClip: (Int, String) -> Unit = { _, _ -> },
    onSplitClipAtPlayhead: (Int, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val totalSec = timelineState.totalDurationSec.coerceAtLeast(4f)
    val effectivePlayhead = if (syncedPlayhead.isPlaying) syncedPlayhead.playheadSec else timelineState.playheadSec
    val playheadFraction = (effectivePlayhead / totalSec).coerceIn(0f, 1f)
    val beatSec = 60f / syncedPlayhead.bpm.coerceIn(60f, 180f)
    val trackColors = listOf(NeonCyan, EmeraldSignal, AmberHot, MagentaFx)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Master Sync Playhead Controller
        HardwarePanel(borderColor = MagentaFx.copy(alpha = 0.5f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Sync, contentDescription = null, tint = MagentaFx, modifier = Modifier.size(18.dp))
                        Text("TRACKS SPOKE · SYNCED PLAYHEAD", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "BAR ${syncedPlayhead.bar}:${syncedPlayhead.beat} • ${"%.2f".format(effectivePlayhead)}s / ${"%.1f".format(totalSec)}s @ ${syncedPlayhead.bpm.toInt()} BPM",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        modifier = Modifier.testTag("tracks_sync_readout")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleSyncedPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (syncedPlayhead.isPlaying) TacCoral else EmeraldSignal
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tracks_master_sync_play")
                ) {
                    Icon(
                        imageVector = if (syncedPlayhead.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = "Master Sync Play/Stop",
                        tint = ObsidianChassis
                    )
                    Text(
                        text = if (syncedPlayhead.isPlaying) " STOP ALL SYNC" else " SYNC ALL PLAY",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Button(
                    onClick = onToggleTimelinePlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (timelineState.isPlaying) TacCoral else NeonCyan
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("timeline_play_button")
                ) {
                    Text(
                        text = if (timelineState.isPlaying) "STOP MIX" else "PLAY TRACKS",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                HardwareChipToggle(
                    label = "MIXDOWN -> DECK",
                    selected = false,
                    onClick = onBounceTimelineToEditor,
                    accentColor = VioletMod,
                    modifier = Modifier.testTag("timeline_mixdown_button")
                )

                HardwareChipToggle(
                    label = if (timelineState.snapToBeat) "SNAP: BEAT" else "SNAP: FREE",
                    selected = timelineState.snapToBeat,
                    onClick = onToggleSnapToBeat,
                    accentColor = AmberHot,
                    modifier = Modifier.testTag("timeline_snap_toggle")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HardwareParameterSlider(
                label = "SYNC CLOCK TEMPO",
                valueText = "${syncedPlayhead.bpm.toInt()} BPM",
                value = syncedPlayhead.bpm,
                valueRange = 60f..180f,
                accentColor = AmberHot,
                onValueChange = onSetBpm,
                testTag = "master_bpm_slider"
            )

            // Interactive Scrubbing Bar/Beat Ruler with Synced Playhead
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianChassis)
                    .border(1.dp, ElevatedBezel, RoundedCornerShape(6.dp))
                    .pointerInput(totalSec, timelineState.snapToBeat, beatSec) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val rawSec = frac * totalSec
                            val target = if (timelineState.snapToBeat) {
                                (kotlin.math.round(rawSec / beatSec) * beatSec).coerceIn(0f, totalSec)
                            } else {
                                rawSec
                            }
                            onSeekSyncedPlayhead(target)
                        }
                    }
                    .testTag("timeline_ruler")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    var t = 0f
                    var beatIdx = 0
                    while (t <= totalSec) {
                        val x = (t / totalSec) * w
                        val isBar = beatIdx % 4 == 0
                        drawLine(
                            color = if (isBar) NeonCyan.copy(alpha = 0.65f) else HairlineDivider.copy(alpha = 0.8f),
                            start = Offset(x, if (isBar) 0f else h * 0.5f),
                            end = Offset(x, h),
                            strokeWidth = if (isBar) 2.2f else 1f
                        )
                        t += beatSec
                        beatIdx++
                    }
                    val px = playheadFraction * w
                    drawLine(TacCoral, Offset(px, 0f), Offset(px, h), strokeWidth = 3f)
                }
                val barDur = beatSec * 4f
                val barCount = max(1, (totalSec / barDur).toInt())
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val rw = maxWidth
                    for (b in 0..barCount) {
                        val barSec = b * barDur
                        if (barSec <= totalSec) {
                            val frac = (barSec / totalSec).coerceIn(0f, 0.94f)
                            Text(
                                text = "B${b + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (b == 0) NeonCyan else TextSecondary,
                                modifier = Modifier.offset(x = rw * frac + 3.dp, y = 2.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0.0s", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted)
                    Text("${"%.1f".format(totalSec / 2f)}s", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted)
                    Text("${"%.1f".format(totalSec)}s", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasEditorAudio) {
                    HardwareChipToggle(
                        label = "+ DECK TO T1",
                        selected = false,
                        onClick = { onAddEditorClipToTrack(0) },
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("timeline_add_sample_t1")
                    )
                    HardwareChipToggle(
                        label = "+ FX CLIP TO T4",
                        selected = false,
                        onClick = { onAddEditorClipToTrack(3) },
                        accentColor = MagentaFx
                    )
                }
                HardwareChipToggle(
                    label = "+ LOOPER TO T2",
                    selected = false,
                    onClick = onAddLooperToTimeline,
                    accentColor = EmeraldSignal
                )
                HardwareChipToggle(
                    label = "+ SEQ BEAT TO T3",
                    selected = false,
                    onClick = onBounceSequencerToTimeline,
                    accentColor = AmberHot
                )
            }
        }

        // Track Lanes & Channel Strips
        timelineState.tracks.forEachIndexed { idx, track ->
            val tColor = trackColors[idx % trackColors.size]
            val panText = when {
                abs(track.pan) < 0.03f -> "C"
                track.pan < 0f -> "L${(-track.pan * 100).toInt()}"
                else -> "R${(track.pan * 100).toInt()}"
            }
            HardwarePanel(borderColor = if (track.isMuted) HairlineDivider else tColor.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = track.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (track.isMuted) TextMuted else tColor,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (hasEditorAudio) {
                            IconButton(
                                onClick = { onAddEditorClipToTrack(track.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add clip to track", tint = tColor)
                            }
                        }
                        HardwareChipToggle(
                            label = "M",
                            selected = track.isMuted,
                            onClick = { onToggleTrackMute(track.id) },
                            accentColor = TacCoral,
                            modifier = Modifier.testTag("track_mute_${track.id}")
                        )
                        HardwareChipToggle(
                            label = "S",
                            selected = track.isSolo,
                            onClick = { onToggleTrackSolo(track.id) },
                            accentColor = AmberHot,
                            modifier = Modifier.testTag("track_solo_${track.id}")
                        )
                        if (track.clips.isNotEmpty()) {
                            HardwareChipToggle(
                                label = "CLR",
                                selected = false,
                                onClick = { onClearTrack(track.id) },
                                accentColor = TacCoral,
                                modifier = Modifier.testTag("track_clear_${track.id}")
                            )
                        }
                    }
                }

                // Channel Strip Fader + Pan
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        HardwareParameterSlider(
                            label = "GAIN",
                            valueText = "${(track.gain * 100).toInt()}%",
                            value = track.gain,
                            valueRange = 0f..1.5f,
                            accentColor = tColor,
                            onValueChange = { onSetTrackGain(track.id, it) },
                            testTag = "track_gain_slider_${track.id}"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        HardwareParameterSlider(
                            label = "PAN",
                            valueText = panText,
                            value = track.pan,
                            valueRange = -1f..1f,
                            accentColor = VioletMod,
                            onValueChange = { onSetTrackPan(track.id, it) },
                            testTag = "track_pan_slider_${track.id}"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianChassis)
                        .border(1.dp, ElevatedBezel, RoundedCornerShape(6.dp))
                ) {
                    val laneWidth = maxWidth
                    // Beat/Bar background gridlines
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var t = 0f
                        var bIdx = 0
                        while (t <= totalSec) {
                            val gx = (t / totalSec) * size.width
                            drawLine(
                                color = if (bIdx % 4 == 0) tColor.copy(alpha = 0.22f) else HairlineDivider.copy(alpha = 0.35f),
                                start = Offset(gx, 0f),
                                end = Offset(gx, size.height),
                                strokeWidth = if (bIdx % 4 == 0) 1.5f else 0.8f
                            )
                            t += beatSec
                            bIdx++
                        }
                        // Center 0-line
                        drawLine(
                            color = HairlineDivider.copy(alpha = 0.25f),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1f
                        )
                    }

                    track.clips.forEach { clip ->
                        val startFrac = (clip.startTimeSec / totalSec).coerceIn(0f, 0.95f)
                        val widthFrac = (clip.buffer.durationSeconds / totalSec).coerceIn(0.08f, 1f - startFrac)
                        val clipPeaks = remember(clip.id, clip.buffer.samples.size) {
                            val src = clip.buffer.samples
                            val ch = clip.buffer.channels.coerceAtLeast(1)
                            val frames = clip.buffer.frameCount
                            val bins = 48
                            if (frames <= 0) FloatArray(0)
                            else FloatArray(bins) { b ->
                                val s0 = (b.toLong() * frames / bins).toInt()
                                val s1 = (((b + 1).toLong() * frames / bins).toInt()).coerceIn(s0 + 1, frames)
                                var peak = 0f
                                val stride = max(1, (s1 - s0) / 16)
                                var f = s0
                                while (f < s1) {
                                    val idxSample = min(src.size - 1, f * ch)
                                    val v = abs(src[idxSample])
                                    if (v > peak) peak = v
                                    f += stride
                                }
                                peak.coerceIn(0f, 1f)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .offset(x = laneWidth * startFrac)
                                .width(laneWidth * widthFrac)
                                .fillMaxHeight()
                                .padding(2.dp),
                            color = tColor.copy(alpha = if (track.isMuted) 0.12f else 0.24f),
                            border = BorderStroke(1.dp, if (track.isMuted) TextMuted else tColor),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 4.dp)) {
                                    val midY = size.height / 2f
                                    val n = clipPeaks.size
                                    if (n > 0) {
                                        val stepX = size.width / n
                                        val waveColor = if (track.isMuted) TextMuted.copy(alpha = 0.45f) else tColor.copy(alpha = 0.85f)
                                        for (i in 0 until n) {
                                            val amp = clipPeaks[i] * (size.height * 0.46f)
                                            val x = i * stepX + stepX * 0.5f
                                            drawLine(
                                                color = waveColor,
                                                start = Offset(x, midY - amp),
                                                end = Offset(x, midY + amp),
                                                strokeWidth = max(1.2f, stepX * 0.62f)
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                        .background(ObsidianChassis.copy(alpha = 0.68f), RoundedCornerShape(3.dp))
                                        .padding(horizontal = 3.dp)
                                ) {
                                    Text(
                                        text = clip.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    // Live Synced Playhead Line
                    Box(
                        modifier = Modifier
                            .offset(x = laneWidth * playheadFraction)
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(TacCoral)
                    )
                }

                if (track.clips.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    track.clips.forEach { clip ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${clip.label} @ ${"%.2f".format(clip.startTimeSec)}s (${"%.2f".format(clip.buffer.durationSeconds)}s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                IconButton(
                                    onClick = { onRemoveClip(track.id, clip.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove Clip", tint = TacCoral)
                                }
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HardwareChipToggle(
                                    label = "SPLIT",
                                    selected = false,
                                    onClick = { onSplitClipAtPlayhead(track.id, clip.id) },
                                    accentColor = AmberHot
                                )
                                HardwareChipToggle(
                                    label = "DUP",
                                    selected = false,
                                    onClick = { onDuplicateClip(track.id, clip.id) },
                                    accentColor = EmeraldSignal
                                )
                                HardwareChipToggle(
                                    label = "-0.5s",
                                    selected = false,
                                    onClick = { onNudgeClip(track.id, clip.id, -0.5f) },
                                    accentColor = tColor
                                )
                                HardwareChipToggle(
                                    label = "-0.1s",
                                    selected = false,
                                    onClick = { onNudgeClip(track.id, clip.id, -0.1f) },
                                    accentColor = tColor
                                )
                                HardwareChipToggle(
                                    label = "+0.1s",
                                    selected = false,
                                    onClick = { onNudgeClip(track.id, clip.id, 0.1f) },
                                    accentColor = tColor
                                )
                                HardwareChipToggle(
                                    label = "+0.5s",
                                    selected = false,
                                    onClick = { onNudgeClip(track.id, clip.id, 0.5f) },
                                    accentColor = tColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
