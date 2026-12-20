package com.example.ui.components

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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.config.RigConfig
import com.example.ui.StudioSpoke
import com.example.ui.theme.AmberHot
import com.example.ui.theme.ElevatedBezel
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.GunmetalDeck
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianChassis
import com.example.ui.theme.SegmentedTrackBg
import com.example.ui.theme.SurfaceCardBottom
import com.example.ui.theme.SurfaceCardTop
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.SurfaceRecessed
import com.example.ui.theme.TacCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HardwareTopRack(
    rigConfig: RigConfig,
    selectedSpoke: StudioSpoke,
    activeFxCount: Int,
    isMasterBypass: Boolean,
    isRecording: Boolean,
    hasAudio: Boolean,
    bpm: Float,
    hasDisbandKey: Boolean = false,
    connectedPeerCount: Int = 0,
    isBandRecording: Boolean = false,
    onReturnToBooth: () -> Unit,
    onOpenCollabDialog: () -> Unit = {},
    onOpenSecretsVault: () -> Unit = {},
    onExportMp3Click: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF1A1D26),
                        SurfaceRecessed.copy(alpha = 0.96f)
                    )
                )
            )
            .drawBehind {
                drawLine(
                    color = SurfaceHighlight.copy(alpha = 0.55f),
                    start = Offset(0f, size.height - 1f),
                    end = Offset(size.width, size.height - 1f),
                    strokeWidth = 1f
                )
            }
    ) {
        val showBpmBadge = maxWidth >= 380.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (selectedSpoke != StudioSpoke.BOOTH) {
                    Surface(
                        color = NeonCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onReturnToBooth)
                            .testTag("top_booth_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Hub,
                                contentDescription = "Return to Production Booth Hub",
                                tint = NeonCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "BOOTH",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = NeonCyan,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    HardwareLedIndicator(
                        active = true,
                        color = if (isRecording || isBandRecording) TacCoral else NeonCyan,
                        sizeDp = 9
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedSpoke == StudioSpoke.BOOTH) "SAMPLFIE2" else selectedSpoke.shortLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${rigConfig.sampleRate / 1000}kHz • ${rigConfig.channels}CH • B${rigConfig.bufferSize} • ${rigConfig.protocol.label}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = TextMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("top_rig_summary")
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showBpmBadge) {
                    Surface(
                        color = AmberHot.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AmberHot.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "${bpm.toInt()} BPM",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = AmberHot,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }

                val pillColor = when {
                    isBandRecording -> TacCoral
                    connectedPeerCount > 0 -> EmeraldSignal
                    else -> TextSecondary
                }
                Surface(
                    color = if (connectedPeerCount > 0 || isBandRecording) {
                        pillColor.copy(alpha = 0.16f)
                    } else {
                        SegmentedTrackBg
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (connectedPeerCount > 0 || isBandRecording) pillColor.copy(alpha = 0.6f) else SurfaceHighlight.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenCollabDialog)
                        .testTag("top_collab_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HardwareLedIndicator(
                            active = connectedPeerCount > 0 || isBandRecording,
                            color = if (isBandRecording) TacCoral else if (connectedPeerCount > 0) EmeraldSignal else NeonCyan,
                            sizeDp = 6
                        )
                        Text(
                            text = if (isBandRecording) "REC" else "$connectedPeerCount/4",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = pillColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    color = when {
                        isMasterBypass -> AmberHot.copy(alpha = 0.14f)
                        activeFxCount > 0 -> NeonCyan.copy(alpha = 0.14f)
                        else -> SegmentedTrackBg
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isMasterBypass -> AmberHot.copy(alpha = 0.5f)
                            activeFxCount > 0 -> NeonCyan.copy(alpha = 0.45f)
                            else -> SurfaceHighlight.copy(alpha = 0.4f)
                        }
                    )
                ) {
                    Text(
                        text = if (isMasterBypass) "BYP" else "FX $activeFxCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (isMasterBypass) AmberHot else if (activeFxCount > 0) NeonCyan else TextMuted,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSecretsVault,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("top_secrets_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = "Keys and Secrets Store",
                        tint = if (hasDisbandKey) EmeraldSignal else AmberHot,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onExportMp3Click,
                    enabled = hasAudio,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("top_export_mp3_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "Export MP3",
                        tint = if (hasAudio) EmeraldSignal else TextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HardwareLedIndicator(
    active: Boolean,
    color: Color,
    sizeDp: Int = 8,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(sizeDp.dp)) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        if (active) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.55f), Color.Transparent),
                    center = c,
                    radius = r * 2.1f
                ),
                radius = r * 2.1f,
                center = c
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.9f), color, color.copy(alpha = 0.72f)),
                    center = Offset(c.x - r * 0.2f, c.y - r * 0.2f),
                    radius = r
                ),
                radius = r,
                center = c
            )
        } else {
            drawCircle(color = TextMuted.copy(alpha = 0.26f), radius = r, center = c)
            drawCircle(
                color = SurfaceHighlight.copy(alpha = 0.6f),
                radius = r,
                center = c,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
fun HardwarePanel(
    modifier: Modifier = Modifier,
    borderColor: Color = SurfaceHighlight.copy(alpha = 0.4f),
    showRackScrews: Boolean = false,
    woodCheeks: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val isAccent = borderColor != HairlineDivider && borderColor != SurfaceHighlight.copy(alpha = 0.4f)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isAccent) 1.dp else 0.75.dp,
            color = if (isAccent) borderColor.copy(alpha = 0.58f) else SurfaceHighlight.copy(alpha = 0.36f)
        ),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF21252F).copy(alpha = 0.96f),
                            SurfaceCardBottom.copy(alpha = 0.98f)
                        )
                    )
                )
                .drawBehind {
                    drawBrushedMetalGrain(alpha = 0.03f, lineSpacingPx = 3.5f)
                    if (woodCheeks) {
                        drawWalnutSideCheeks(cheekWidthPx = 8.dp.toPx())
                    }
                    // Top machined specular rim reflection
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(10.dp.toPx(), 1f),
                        end = Offset(size.width - 10.dp.toPx(), 1f),
                        strokeWidth = 1.2f
                    )
                    // Bottom recessed shadow lip
                    drawLine(
                        color = Color.Black.copy(alpha = 0.5f),
                        start = Offset(0f, size.height - 1f),
                        end = Offset(size.width, size.height - 1f),
                        strokeWidth = 1.5f
                    )
                    if (showRackScrews) {
                        val insetX = if (woodCheeks) 16.dp.toPx() else 9.dp.toPx()
                        val insetY = 9.dp.toPx()
                        val sr = 3.6.dp.toPx()
                        drawChassisScrew(Offset(insetX, insetY), sr)
                        drawChassisScrew(Offset(size.width - insetX, insetY), sr)
                        drawChassisScrew(Offset(insetX, size.height - insetY), sr)
                        drawChassisScrew(Offset(size.width - insetX, size.height - insetY), sr)
                    }
                }
                .padding(
                    start = if (woodCheeks) 18.dp else 12.dp,
                    end = if (woodCheeks) 18.dp else 12.dp,
                    top = 12.dp,
                    bottom = 12.dp
                ),
            content = content
        )
    }
}

/**
 * Modern single-row studio header with a glowing vertical accent spine,
 * crisp title/subtitle, and optional trailing control.
 */
@Composable
fun StudioSectionHeader(
    title: String,
    subtitle: String? = null,
    accentColor: Color = NeonCyan,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = if (trailing != null) 8.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (subtitle != null) 28.dp else 16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor.copy(alpha = 0.88f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = trailing
            )
        }
    }
}

/**
 * Single-row horizontally scrollable action rail that replaces cluttered multi-row pill walls.
 */
@Composable
fun StudioActionStrip(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Recessed modern pill-track segmented selector (inspired by Logic Pro for iPad / Ableton Note).
 */
@Composable
fun <T> StudioSegmentedBar(
    items: List<T>,
    selectedItem: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    accentColor: Color = NeonCyan,
    tagOf: ((T) -> String)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SegmentedTrackBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.75.dp, SurfaceHighlight.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item == selectedItem
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(item) }
                        .then(if (tagOf != null) Modifier.testTag(tagOf(item)) else Modifier),
                    color = if (selected) accentColor.copy(alpha = 0.18f) else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)) else null,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = labelOf(item),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) accentColor else TextSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

/**
 * Sleek icon-first tactile control button for transport, track, and lane actions.
 */
@Composable
fun StudioCompactIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = TextPrimary,
    active: Boolean = false,
    accentColor: Color = NeonCyan,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = if (active) accentColor.copy(alpha = 0.2f) else SegmentedTrackBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) accentColor.copy(alpha = 0.7f) else SurfaceHighlight.copy(alpha = 0.4f)
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) accentColor else tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun HardwareParameterSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color = NeonCyan,
    enabled: Boolean = true,
    testTag: String? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp
                ),
                color = if (enabled) TextSecondary else TextMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            )
            Surface(
                color = SegmentedTrackBg,
                shape = RoundedCornerShape(5.dp)
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (enabled) accentColor else TextMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = SegmentedTrackBg,
                disabledThumbColor = TextMuted,
                disabledActiveTrackColor = TextMuted.copy(alpha = 0.35f)
            )
        )
    }
}

@Composable
fun VuPeakMeterBar(
    peak: Float,
    rms: Float,
    label: String = "OUT",
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(34.dp)
            )
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(SegmentedTrackBg)
                    .border(0.75.dp, SurfaceHighlight.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            ) {
                val segments = 28
                val gap = 2.dp.toPx()
                val segW = (size.width - gap * (segments - 1)) / segments
                val litPeak = (peak.coerceIn(0f, 1f) * segments).toInt()
                val litRms = (rms.coerceIn(0f, 1f) * segments).toInt()

                for (i in 0 until segments) {
                    val segColor = when {
                        i >= segments - 3 -> TacCoral
                        i >= segments - 8 -> AmberHot
                        else -> EmeraldSignal
                    }
                    val alpha = when {
                        i < litRms -> 0.96f
                        i < litPeak -> 0.72f
                        else -> 0.12f
                    }
                    drawRoundRect(
                        color = segColor.copy(alpha = alpha),
                        topLeft = Offset(i * (segW + gap), 2f),
                        size = Size(segW, size.height - 4f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
            val dbLabel = if (peak > 0.001f) {
                "${"%.1f".format(20f * kotlin.math.log10(peak.toDouble()))}dB"
            } else {
                "-∞dB"
            }
            Text(
                text = dbLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (peak > 0.92f) TacCoral else TextSecondary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.width(48.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp, end = 56.dp, top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("-36", "-18", "-12", "-6", "0dB").forEach { tick ->
                Text(
                    text = tick,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = if (tick == "0dB") TacCoral.copy(alpha = 0.65f) else TextMuted.copy(alpha = 0.65f),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun HardwareChipToggle(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accentColor: Color = NeonCyan,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = if (selected) accentColor.copy(alpha = 0.18f) else SegmentedTrackBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 1.dp else 0.75.dp,
            color = if (selected) accentColor.copy(alpha = 0.8f) else SurfaceHighlight.copy(alpha = 0.42f)
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 0.4.sp
                ),
                color = if (selected) accentColor else TextSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
