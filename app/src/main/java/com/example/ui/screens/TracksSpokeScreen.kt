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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.studio.SyncedPlayheadState
import com.example.studio.TimelineState
import com.example.ui.components.HardwareChipToggle
import com.example.ui.components.HardwarePanel
import com.example.ui.components.HardwareParameterSlider
import com.example.ui.components.PhotorealStudioBanner
import com.example.ui.components.StudioActionStrip
import com.example.ui.components.StudioCompactIconButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberHot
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * TRACKS SPOKE:
 * Modern multi-track timeline arrangement console with synced playhead, beat-grid snapping,
 * waveform clip previews, compact single-row action rails, and channel strip Gain/Pan faders.
 */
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
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PhotorealStudioBanner(
            imageResId = R.drawable.img_console_bay,
            title = "MULTI-TRACK CONSOLE BAY",
            subtitle = "Synced Timeline Arrangement · Beat Grid · Channel Strips",
            accentColor = MagentaFx
        )
        // 1. Master Sync Playhead Controller
        HardwarePanel(borderColor = MagentaFx.copy(alpha = 0.45f), showRackScrews = true) {
            StudioSectionHeader(
                title = "SYNCED TIMELINE",
                subtitle = "BAR ${syncedPlayhead.bar}:${syncedPlayhead.beat} • ${"%.2f".format(effectivePlayhead)}s / ${"%.1f".format(totalSec)}s @ ${syncedPlayhead.bpm.toInt()} BPM",
                accentColor = MagentaFx,
                trailing = {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = null,
                        tint = if (syncedPlayhead.isPlaying) EmeraldSignal else MagentaFx,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier.testTag("tracks_sync_readout")
            )

            Spacer(modifier = Modifier.height(10.dp))
            StudioActionStrip {
                Button(
                    onClick = onToggleSyncedPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (syncedPlayhead.isPlaying) TacCoral else EmeraldSignal
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tracks_master_sync_play")
                ) {
                    Icon(
                        imageVector = if (syncedPlayhead.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = "Master Sync Play/Stop",
                        tint = ObsidianChassis,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (syncedPlayhead.isPlaying) " STOP SYNC" else " SYNC PLAY",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Button(
                    onClick = onToggleTimelinePlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (timelineState.isPlaying) TacCoral else NeonCyan
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("timeline_play_button")
                ) {
                    Text(
                        text = if (timelineState.isPlaying) "STOP MIX" else "PLAY MIX",
                        color = ObsidianChassis,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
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
                label = "SYNC TEMPO",
                valueText = "${syncedPlayhead.bpm.toInt()} BPM",
                value = syncedPlayhead.bpm,
                valueRange = 60f..180f,
                accentColor = AmberHot,
                onValueChange = onSetBpm,
                testTag = "master_bpm_slider"
            )

            // Recessed Interactive Bar/Beat Scrub Ruler
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SegmentedTrackBg)
                    .border(0.75.dp, SurfaceHighlight.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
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
                            color = if (isBar) NeonCyan.copy(alpha = 0.65f) else HairlineDivider.copy(alpha = 0.6f),
                            start = Offset(x, if (isBar) 0f else h * 0.55f),
                            end = Offset(x, h),
                            strokeWidth = if (isBar) 2f else 1f
                        )
                        t += beatSec
                        beatIdx++
                    }
                    val px = playheadFraction * w
                    drawLine(TacCoral, Offset(px, 0f), Offset(px, h), strokeWidth = 2.5f)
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
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.offset(x = rw * frac + 4.dp, y = 2.dp)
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
                    Text("0.0s", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted, maxLines = 1, softWrap = false)
                    Text("${"%.1f".format(totalSec / 2f)}s", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted, maxLines = 1, softWrap = false)
                    Text("${"%.1f".format(totalSec)}s", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted, maxLines = 1, softWrap = false)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            StudioActionStrip {
                if (hasEditorAudio) {
                    HardwareChipToggle(
                        label = "+ DECK -> T1",
                        selected = false,
                        onClick = { onAddEditorClipToTrack(0) },
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("timeline_add_sample_t1")
                    )
                    HardwareChipToggle(
                        label = "+ FX -> T4",
                        selected = false,
                        onClick = { onAddEditorClipToTrack(3) },
                        accentColor = MagentaFx
                    )
                }
                HardwareChipToggle(
                    label = "+ LOOP -> T2",
                    selected = false,
                    onClick = onAddLooperToTimeline,
                    accentColor = EmeraldSignal
                )
                HardwareChipToggle(
                    label = "+ SEQ -> T3",
                    selected = false,
                    onClick = onBounceSequencerToTimeline,
                    accentColor = AmberHot
                )
            }
        }

        // 2. Modern Track Lanes & Channel Strips
        timelineState.tracks.forEachIndexed { idx, track ->
            val tColor = trackColors[idx % trackColors.size]
            val panText = when {
                abs(track.pan) < 0.03f -> "C"
                track.pan < 0f -> "L${(-track.pan * 100).toInt()}"
                else -> "R${(track.pan * 100).toInt()}"
            }
            HardwarePanel(borderColor = if (track.isMuted) HairlineDivider else tColor.copy(alpha = 0.45f)) {
                StudioSectionHeader(
                    title = track.name,
                    subtitle = "${track.clips.size} CLIP(S) • ${(track.gain * 100).toInt()}% • $panText",
                    accentColor = if (track.isMuted) TextMuted else tColor
                )
                Spacer(modifier = Modifier.height(8.dp))
                StudioActionStrip {
                    if (hasEditorAudio) {
                        StudioCompactIconButton(
                            icon = Icons.Filled.Add,
                            contentDescription = "Add clip to track",
                            onClick = { onAddEditorClipToTrack(track.id) },
                            tint = tColor,
                            accentColor = tColor
                        )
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

                Spacer(modifier = Modifier.height(6.dp))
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
                        .clip(RoundedCornerShape(8.dp))
                        .background(SegmentedTrackBg)
                        .border(0.75.dp, SurfaceHighlight.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                ) {
                    val laneWidth = maxWidth
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var t = 0f
                        var bIdx = 0
                        while (t <= totalSec) {
                            val gx = (t / totalSec) * size.width
                            drawLine(
                                color = if (bIdx % 4 == 0) tColor.copy(alpha = 0.2f) else HairlineDivider.copy(alpha = 0.28f),
                                start = Offset(gx, 0f),
                                end = Offset(gx, size.height),
                                strokeWidth = if (bIdx % 4 == 0) 1.5f else 0.8f
                            )
                            t += beatSec
                            bIdx++
                        }
                        drawLine(
                            color = HairlineDivider.copy(alpha = 0.22f),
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
                            color = tColor.copy(alpha = if (track.isMuted) 0.1f else 0.22f),
                            border = BorderStroke(1.dp, if (track.isMuted) TextMuted else tColor.copy(alpha = 0.85f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 4.dp)) {
                                    val midY = size.height / 2f
                                    val n = clipPeaks.size
                                    if (n > 0) {
                                        val stepX = size.width / n
                                        val waveColor = if (track.isMuted) TextMuted.copy(alpha = 0.45f) else tColor.copy(alpha = 0.88f)
                                        for (i in 0 until n) {
                                            val amp = clipPeaks[i] * (size.height * 0.45f)
                                            val x = i * stepX + stepX * 0.5f
                                            drawLine(
                                                color = waveColor,
                                                start = Offset(x, midY - amp),
                                                end = Offset(x, midY + amp),
                                                strokeWidth = max(1.2f, stepX * 0.6f)
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .background(ObsidianChassis.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = clip.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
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
                                    text = "${clip.label} • ${"%.2f".format(clip.startTimeSec)}s (${"%.2f".format(clip.buffer.durationSeconds)}s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StudioCompactIconButton(
                                    icon = Icons.Filled.Close,
                                    contentDescription = "Remove Clip",
                                    onClick = { onRemoveClip(track.id, clip.id) },
                                    tint = TacCoral
                                )
                            }
                            StudioActionStrip {
                                HardwareChipToggle("SPLIT", false, { onSplitClipAtPlayhead(track.id, clip.id) }, AmberHot)
                                HardwareChipToggle("DUP", false, { onDuplicateClip(track.id, clip.id) }, EmeraldSignal)
                                HardwareChipToggle("-0.5s", false, { onNudgeClip(track.id, clip.id, -0.5f) }, tColor)
                                HardwareChipToggle("-0.1s", false, { onNudgeClip(track.id, clip.id, -0.1f) }, tColor)
                                HardwareChipToggle("+0.1s", false, { onNudgeClip(track.id, clip.id, 0.1f) }, tColor)
                                HardwareChipToggle("+0.5s", false, { onNudgeClip(track.id, clip.id, 0.5f) }, tColor)
                            }
                        }
                    }
                }
            }
        }
    }
}
