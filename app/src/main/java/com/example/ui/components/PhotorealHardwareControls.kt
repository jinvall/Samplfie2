package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberHot
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianChassis
import com.example.ui.theme.SegmentedTrackBg
import com.example.ui.theme.TacCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws a photorealistic machined Phillips/hex chassis screw at [center].
 */
fun DrawScope.drawChassisScrew(center: Offset, radius: Float = 5.5f) {
    // Recessed socket shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.65f),
        radius = radius * 1.28f,
        center = Offset(center.x, center.y + 0.8f)
    )
    // Metallic domed cap
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF9EA6B4), Color(0xFF4A505C), Color(0xFF232730)),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.4f
        ),
        radius = radius,
        center = center
    )
    // Specular rim arc
    drawCircle(
        color = Color.White.copy(alpha = 0.24f),
        radius = radius,
        center = center,
        style = Stroke(width = 0.7f)
    )
    // Cross slot
    val slotLen = radius * 0.52f
    val slotColor = Color(0xFF14171D)
    drawLine(
        color = slotColor,
        start = Offset(center.x - slotLen, center.y - slotLen * 0.35f),
        end = Offset(center.x + slotLen, center.y + slotLen * 0.35f),
        strokeWidth = 1.3f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = slotColor,
        start = Offset(center.x + slotLen * 0.35f, center.y - slotLen),
        end = Offset(center.x - slotLen * 0.35f, center.y + slotLen),
        strokeWidth = 1.3f,
        cap = StrokeCap.Round
    )
}

/**
 * Draws subtle horizontal brushed anodized aluminum micro-grain across a panel surface.
 */
fun DrawScope.drawBrushedMetalGrain(
    alpha: Float = 0.032f,
    lineSpacingPx: Float = 3.2f
) {
    var y = 1f
    var row = 0
    while (y < size.height) {
        val bright = (row * 17 + 13) % 7 == 0
        val dark = (row * 31 + 5) % 5 == 0
        if (bright) {
            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 0.9f
            )
        } else if (dark) {
            drawLine(
                color = Color.Black.copy(alpha = alpha * 1.45f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 0.9f
            )
        }
        y += lineSpacingPx
        row++
    }
}

/**
 * Draws warm oiled walnut wood side cheeks on analog synth / outboard rack enclosures.
 */
fun DrawScope.drawWalnutSideCheeks(cheekWidthPx: Float) {
    // Left cheek
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF2B180E), Color(0xFF6B3C1F), Color(0xFF4A2814), Color(0xFF1F110A)),
            startX = 0f,
            endX = cheekWidthPx
        ),
        topLeft = Offset.Zero,
        size = Size(cheekWidthPx, size.height)
    )
    // Right cheek
    val rx = size.width - cheekWidthPx
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF1F110A), Color(0xFF4A2814), Color(0xFF6B3C1F), Color(0xFF2B180E)),
            startX = rx,
            endX = size.width
        ),
        topLeft = Offset(rx, 0f),
        size = Size(cheekWidthPx, size.height)
    )
    // Subtle wood grain vertical streaks
    for (i in 1..4) {
        val gxL = cheekWidthPx * (i / 5f)
        val gxR = rx + cheekWidthPx * (i / 5f)
        val streak = Color(0xFF1E0F07).copy(alpha = if (i % 2 == 0) 0.35f else 0.18f)
        drawLine(streak, Offset(gxL, 0f), Offset(gxL, size.height), strokeWidth = 1.1f)
        drawLine(streak, Offset(gxR, 0f), Offset(gxR, size.height), strokeWidth = 1.1f)
    }
    // Inner bevel shadow
    drawLine(Color.Black.copy(alpha = 0.7f), Offset(cheekWidthPx, 0f), Offset(cheekWidthPx, size.height), 1.5f)
    drawLine(Color.Black.copy(alpha = 0.7f), Offset(rx, 0f), Offset(rx, size.height), 1.5f)
}

/**
 * Edge-faded photorealistic studio room header banner using real bundled studio photography.
 */
@Composable
fun PhotorealStudioBanner(
    @DrawableRes imageResId: Int,
    title: String,
    subtitle: String,
    accentColor: Color = NeonCyan,
    height: Dp = 74.dp,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
        color = ObsidianChassis
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = imageResId),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Smoked-glass optical vignette gradient for high text readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xE80A0C12),
                                Color(0xB80E121B),
                                Color(0x660A0C12)
                            )
                        )
                    )
            )
            // Specular top bevel sheen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.2f))
                    .align(Alignment.TopCenter)
            )
            // Subtle bottom accent glow bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accentColor.copy(alpha = 0.9f), accentColor.copy(alpha = 0.15f))
                        )
                    )
                    .align(Alignment.BottomCenter)
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    HardwareLedIndicator(active = true, color = accentColor, sizeDp = 9)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.0.sp
                            ),
                            color = TextPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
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
    }
}

/**
 * Tactile rubberized Akai/MPC-style silicone drum/sampler pad with molded chamfer shadow,
 * subtle micro-texture, bottom LED bloom, and physical press spring animation.
 */
@Composable
fun PhotorealMpcPad(
    accentColor: Color,
    isLit: Boolean,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "mpc_pad_scale"
    )

    val padTop = when {
        pressed -> accentColor.copy(alpha = 0.42f)
        isLit -> accentColor.copy(alpha = 0.28f)
        isSelected -> Color(0xFF343946)
        else -> Color(0xFF282C36)
    }
    val padBottom = when {
        pressed -> Color(0xFF171A21)
        isLit -> Color(0xFF1B1F27)
        else -> Color(0xFF161920)
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(11.dp))
            // Recessed outer socket rim
            .background(Color(0xFF0A0C10))
            .border(
                width = if (isLit || isSelected) 1.5.dp else 1.dp,
                color = when {
                    pressed -> accentColor
                    isLit -> accentColor.copy(alpha = 0.9f)
                    isSelected -> accentColor.copy(alpha = 0.6f)
                    else -> Color(0xFF3B414E)
                },
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(2.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(Brush.verticalGradient(listOf(padTop, padBottom)))
            .drawBehind {
                // Subtle diagonal silicone sheen
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(size.width * 0.6f, size.height * 0.55f)
                    )
                )
                // Inner beveled rim highlight (top/left light catching rubber edge)
                drawRoundRect(
                    color = Color.White.copy(alpha = if (isLit || pressed) 0.22f else 0.09f),
                    topLeft = Offset(1f, 1f),
                    size = Size(size.width - 2f, size.height - 2f),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 1.1f)
                )
                // Subsurface backlit LED diffusion
                if (isLit || pressed) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = if (pressed) 0.45f else 0.26f), Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.85f),
                            radius = size.width * 0.72f
                        ),
                        radius = size.width * 0.72f,
                        center = Offset(size.width / 2f, size.height * 0.85f)
                    )
                }
                // Molded bottom LED strip bar
                drawRoundRect(
                    color = accentColor.copy(alpha = if (isLit || pressed) 1f else 0.45f),
                    topLeft = Offset(size.width * 0.14f, size.height - 6.dp.toPx()),
                    size = Size(size.width * 0.72f, 3.dp.toPx()),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            },
        content = content
    )
}

/**
 * Interactive drag-to-turn photorealistic machined aluminum rotary potentiometer knob
 * with calibrated LED arc ring, knurled outer rim, metallic conic reflection, and indicator notch.
 */
@Composable
fun PhotorealRotaryKnob(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color = NeonCyan,
    knobSize: Dp = 54.dp,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val rangeSpan = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
    val norm = ((value - valueRange.start) / rangeSpan).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            color = TextSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .size(knobSize)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .pointerInput(valueRange) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val deltaNorm = -dragAmount / 180f
                        val next = (latestValue + deltaNorm * rangeSpan)
                            .coerceIn(valueRange.start, valueRange.endInclusive)
                        latestOnChange(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.46f
                val capR = outerR * 0.72f

                // Track arc (135° to 405°)
                val arcRect = Size(outerR * 2f, outerR * 2f)
                val arcTL = Offset(c.x - outerR, c.y - outerR)
                drawArc(
                    color = Color(0xFF282D38),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = arcTL,
                    size = arcRect,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
                // Illuminated LED collar arc
                if (norm > 0.01f) {
                    drawArc(
                        color = accentColor,
                        startAngle = 135f,
                        sweepAngle = 270f * norm,
                        useCenter = false,
                        topLeft = arcTL,
                        size = arcRect,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Cast shadow underneath knob body
                drawCircle(
                    color = Color.Black.copy(alpha = 0.65f),
                    radius = capR * 1.1f,
                    center = Offset(c.x, c.y + 3.dp.toPx())
                )

                // Knurled rubberized skirt
                val knurlCount = 16
                for (i in 0 until knurlCount) {
                    val ang = i * (2.0 * PI / knurlCount)
                    val p0 = Offset(c.x + (capR * 0.85f * cos(ang)).toFloat(), c.y + (capR * 0.85f * sin(ang)).toFloat())
                    val p1 = Offset(c.x + (capR * 1.04f * cos(ang)).toFloat(), c.y + (capR * 1.04f * sin(ang)).toFloat())
                    drawLine(Color(0xFF3E4554), p0, p1, strokeWidth = 2.1f, cap = StrokeCap.Round)
                }

                // Machined brushed aluminum conic face
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF677080),
                            Color(0xFF2B303A),
                            Color(0xFF8A94A6),
                            Color(0xFF252932),
                            Color(0xFF677080)
                        ),
                        center = c
                    ),
                    radius = capR * 0.92f,
                    center = c
                )
                // Inner beveled top cap
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF454B58), Color(0xFF1E222A)),
                        center = Offset(c.x - capR * 0.22f, c.y - capR * 0.22f),
                        radius = capR * 1.1f
                    ),
                    radius = capR * 0.72f,
                    center = c
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.2f),
                    radius = capR * 0.72f,
                    center = c,
                    style = Stroke(width = 0.9f)
                )

                // Rotating indicator notch
                val angleDeg = 135f + 270f * norm
                val angleRad = angleDeg * PI / 180.0
                val nStart = Offset(
                    c.x + (capR * 0.22f * cos(angleRad)).toFloat(),
                    c.y + (capR * 0.22f * sin(angleRad)).toFloat()
                )
                val nEnd = Offset(
                    c.x + (capR * 0.84f * cos(angleRad)).toFloat(),
                    c.y + (capR * 0.84f * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = accentColor,
                    start = nStart,
                    end = nEnd,
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Surface(
            color = SegmentedTrackBg,
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
    }
}

/**
 * Vintage warm amber-backlit glass Analog VU Needle Meter with curved dB scale,
 * physical needle drop shadow, red overload zone, chrome pivot cap, and glass glare sheen.
 */
@Composable
fun PhotorealAnalogVuMeter(
    peak: Float,
    rms: Float,
    label: String = "VU",
    modifier: Modifier = Modifier
) {
    val normLevel = (maxOf(rms * 1.25f, peak * 0.82f)).coerceIn(0f, 1.15f)
    val smoothLevel by animateFloatAsState(
        targetValue = normLevel,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "vu_needle"
    )
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .height(66.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0B0D11))
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(listOf(Color(0xFF5A6170), Color(0xFF1F232B))),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(3.dp)
            .clip(RoundedCornerShape(7.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Warm vintage tungsten backlit face
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE1A8), Color(0xFFF2BE6A), Color(0xFFBF8336)),
                    center = Offset(w * 0.5f, h * 0.35f),
                    radius = w * 0.65f
                )
            )
            // Subtle inner bezel vignette shadow
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.3f))
                )
            )

            val pivot = Offset(w * 0.5f, h * 1.22f)
            val radius = h * 1.02f

            // Main VU scale arc (-42° to +42° relative to straight up 270°)
            val arcTL = Offset(pivot.x - radius, pivot.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            drawArc(
                color = Color(0xFF281D0F),
                startAngle = 228f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = arcTL,
                size = arcSize,
                style = Stroke(width = 2f)
            )
            // Red overload zone (0 to +3 dB)
            drawArc(
                color = Color(0xFFB71C1C),
                startAngle = 284f,
                sweepAngle = 28f,
                useCenter = false,
                topLeft = arcTL,
                size = arcSize,
                style = Stroke(width = 3.5f)
            )

            // Tick marks
            val ticks = listOf(-20, -10, -7, -5, -3, 0, 3)
            ticks.forEachIndexed { idx, _ ->
                val frac = idx.toFloat() / (ticks.size - 1)
                val deg = 228.0 + frac * 84.0
                val rad = deg * PI / 180.0
                val rIn = radius * 0.87f
                val rOut = radius * 1.01f
                drawLine(
                    color = if (idx >= 5) Color(0xFFB71C1C) else Color(0xFF281D0F),
                    start = Offset(pivot.x + (rIn * cos(rad)).toFloat(), pivot.y + (rIn * sin(rad)).toFloat()),
                    end = Offset(pivot.x + (rOut * cos(rad)).toFloat(), pivot.y + (rOut * sin(rad)).toFloat()),
                    strokeWidth = if (idx == 5) 2.2f else 1.4f
                )
            }

            // Label "VU"
            val vuLayout = textMeasurer.measure(
                text = label,
                style = TextStyle(
                    color = Color(0xFF2F2212),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            )
            drawText(vuLayout, topLeft = Offset(w * 0.5f - vuLayout.size.width / 2f, h * 0.56f))

            // Peak LED inside meter face
            val peakHot = peak >= 0.90f
            drawCircle(
                color = if (peakHot) TacCoral else Color(0xFF5A2518),
                radius = 3.5.dp.toPx(),
                center = Offset(w - 14.dp.toPx(), h - 12.dp.toPx())
            )
            if (peakHot) {
                drawCircle(
                    color = TacCoral.copy(alpha = 0.45f),
                    radius = 7.dp.toPx(),
                    center = Offset(w - 14.dp.toPx(), h - 12.dp.toPx())
                )
            }

            // Needle shadow + crisp dark needle
            val needleDeg = 228.0 + (smoothLevel.coerceIn(0f, 1.06f) * 84.0)
            val needleRad = needleDeg * PI / 180.0
            val tip = Offset(
                pivot.x + (radius * 1.05f * cos(needleRad)).toFloat(),
                pivot.y + (radius * 1.05f * sin(needleRad)).toFloat()
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.28f),
                start = Offset(pivot.x + 2f, pivot.y + 2f),
                end = Offset(tip.x + 2f, tip.y + 2f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF1D140A),
                start = pivot,
                end = tip,
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )

            // Diagonal glass reflection glare
            val glare = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.42f, 0f)
                lineTo(w * 0.16f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(glare, color = Color.White.copy(alpha = 0.16f))
        }
    }
}
