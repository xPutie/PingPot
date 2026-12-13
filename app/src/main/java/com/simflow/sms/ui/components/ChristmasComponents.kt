package com.simflow.sms.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SnowflakeSeed(
    val xFraction: Float,
    val yOffset: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val swayAmplitude: Float,
    val phase: Float,
    val alpha: Float
)

private data class BurstParticle(
    val angleRad: Float,
    val distanceFactor: Float,
    val radiusDp: Float,
    val color: Color
)

/**
 * Animated vector Christmas tree badge with swaying branches, twinkling star, and ornaments.
 */
@Composable
fun AnimatedChristmasTreeBadge(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "christmas_tree")
    val swayAngle by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tree_sway"
    )
    val twinkle by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_twinkle"
    )

    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Trunk stays anchored at the bottom
        drawRoundRect(
            color = Color(0xFF7A4E2D),
            topLeft = Offset(cx - w * 0.08f, h * 0.78f),
            size = Size(w * 0.16f, h * 0.18f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )

        // Tree tiers + ornaments sway gently around the trunk base
        rotate(degrees = swayAngle, pivot = Offset(cx, h * 0.80f)) {
            val pineDark = Color(0xFF008B3D)
            val pineBright = Color(0xFF00B14F)
            val pineLight = Color(0xFF28CC6E)

            val bottomTier = Path().apply {
                moveTo(cx, h * 0.40f)
                lineTo(w * 0.12f, h * 0.80f)
                lineTo(w * 0.88f, h * 0.80f)
                close()
            }
            drawPath(bottomTier, color = pineDark)

            val midTier = Path().apply {
                moveTo(cx, h * 0.25f)
                lineTo(w * 0.20f, h * 0.58f)
                lineTo(w * 0.80f, h * 0.58f)
                close()
            }
            drawPath(midTier, color = pineBright)

            val topTier = Path().apply {
                moveTo(cx, h * 0.13f)
                lineTo(w * 0.29f, h * 0.39f)
                lineTo(w * 0.71f, h * 0.39f)
                close()
            }
            drawPath(topTier, color = pineLight)

            val crimson = Color(0xFFE60012)
            val gold = Color(0xFFFFD54F)
            drawCircle(
                color = crimson.copy(alpha = 0.85f + 0.15f * twinkle),
                radius = w * 0.055f,
                center = Offset(cx - w * 0.12f, h * 0.49f)
            )
            drawCircle(
                color = gold.copy(alpha = 0.75f + 0.25f * (1f - twinkle)),
                radius = w * 0.05f,
                center = Offset(cx + w * 0.11f, h * 0.53f)
            )
            drawCircle(
                color = gold.copy(alpha = twinkle),
                radius = w * 0.055f,
                center = Offset(cx - w * 0.16f, h * 0.71f)
            )
            drawCircle(
                color = crimson.copy(alpha = 0.75f + 0.25f * (1f - twinkle)),
                radius = w * 0.055f,
                center = Offset(cx + w * 0.17f, h * 0.70f)
            )

            val starRadius = w * (0.11f + 0.025f * twinkle)
            val innerRadius = starRadius * 0.42f
            val starCenterY = h * 0.11f
            val starPath = Path()
            for (i in 0 until 8) {
                val r = if (i % 2 == 0) starRadius else innerRadius
                val angle = (i * PI / 4.0) - PI / 2.0
                val px = cx + (r * cos(angle)).toFloat()
                val py = starCenterY + (r * sin(angle)).toFloat()
                if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
            }
            starPath.close()
            drawPath(starPath, color = gold.copy(alpha = 0.8f + 0.2f * twinkle))
        }
    }
}

/**
 * Lightweight 60fps falling snowflakes overlay drawn on Canvas.
 */
@Composable
fun SnowfallOverlay(modifier: Modifier = Modifier) {
    val flakes = remember {
        listOf(
            SnowflakeSeed(0.08f, 0.10f, 2.0f, 1f, 8f, 0.2f, 0.45f),
            SnowflakeSeed(0.18f, 0.55f, 1.5f, 2f, 6f, 1.4f, 0.35f),
            SnowflakeSeed(0.28f, 0.30f, 2.4f, 1f, 10f, 2.1f, 0.50f),
            SnowflakeSeed(0.37f, 0.80f, 1.6f, 2f, 7f, 0.8f, 0.32f),
            SnowflakeSeed(0.47f, 0.18f, 2.1f, 1f, 9f, 3.0f, 0.42f),
            SnowflakeSeed(0.58f, 0.65f, 1.4f, 2f, 5f, 1.9f, 0.30f),
            SnowflakeSeed(0.67f, 0.42f, 2.5f, 1f, 11f, 0.5f, 0.48f),
            SnowflakeSeed(0.76f, 0.88f, 1.7f, 2f, 6f, 2.6f, 0.36f),
            SnowflakeSeed(0.85f, 0.24f, 2.0f, 1f, 8f, 1.1f, 0.40f),
            SnowflakeSeed(0.93f, 0.52f, 1.5f, 2f, 7f, 3.5f, 0.34f),
            SnowflakeSeed(0.14f, 0.72f, 1.8f, 1f, 6f, 4.1f, 0.38f),
            SnowflakeSeed(0.62f, 0.05f, 2.2f, 1f, 9f, 2.4f, 0.44f)
        )
    }

    val transition = rememberInfiniteTransition(label = "snowfall")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow_progress"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        flakes.forEach { flake ->
            val yNorm = (flake.yOffset + progress * flake.speedFactor) % 1f
            val sway = sin((progress * 2.0 * PI * flake.speedFactor) + flake.phase).toFloat() *
                flake.swayAmplitude.dp.toPx()
            val x = (flake.xFraction * w + sway).coerceIn(0f, w)
            val y = yNorm * h

            drawCircle(
                color = Color.White.copy(alpha = flake.alpha),
                radius = flake.radiusDp.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

/**
 * Subtle glowing Christmas fairy lights garland for the top header.
 */
@Composable
fun FestiveFairyLights(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "fairy_lights")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lights_phase"
    )

    val bulbColors = remember {
        listOf(
            Color(0xFFFFD54F), // Warm Gold
            Color(0xFFE60012), // VPBank Crimson
            Color(0xFF00B14F), // VPBank Emerald
            Color(0xFFFFD54F),
            Color(0xFF38BDF8), // Ice Blue
            Color(0xFFE60012),
            Color(0xFF00B14F),
            Color(0xFFFFD54F),
            Color(0xFFE60012),
            Color(0xFF00B14F),
            Color(0xFFFFD54F)
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f) return@Canvas

        // Gentle scalloped wire across the header
        val wirePath = Path().apply {
            moveTo(0f, h * 0.18f)
            val segments = 5
            val segW = w / segments
            for (i in 0 until segments) {
                val startX = i * segW
                val midX = startX + segW / 2f
                val endX = startX + segW
                quadraticTo(midX, h * 0.56f, endX, h * 0.18f)
            }
        }
        drawPath(
            path = wirePath,
            color = Color(0xFF0F3E7A).copy(alpha = 0.28f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )

        val count = bulbColors.size
        bulbColors.forEachIndexed { idx, color ->
            val frac = (idx + 0.5f) / count
            val x = frac * w
            val wireDip = sin(frac * 5.0 * PI).toFloat().let { kotlin.math.abs(it) }
            val y = h * (0.24f + 0.30f * wireDip) + 2.dp.toPx()

            val glow = 0.45f + 0.55f * ((sin(phase + idx * 0.85f) + 1f) / 2f)

            // Soft outer halo
            drawCircle(
                color = color.copy(alpha = 0.26f * glow),
                radius = 6.dp.toPx(),
                center = Offset(x, y)
            )
            // Bulb cap
            drawRect(
                color = Color(0xFF0F3E7A).copy(alpha = 0.65f),
                topLeft = Offset(x - 1.2.dp.toPx(), y - 3.2.dp.toPx()),
                size = Size(2.4.dp.toPx(), 2.dp.toPx())
            )
            // Bright bulb core
            drawCircle(
                color = color.copy(alpha = 0.55f + 0.45f * glow),
                radius = 2.6.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

/**
 * Soft organic snow drift hugging the top edge of Hero / Telemetry cards.
 */
@Composable
fun SnowCapOverlay(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f) return@Canvas

        val snowPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.55f)
            cubicTo(w * 0.88f, h * 0.92f, w * 0.78f, h * 0.30f, w * 0.65f, h * 0.62f)
            cubicTo(w * 0.52f, h * 0.96f, w * 0.40f, h * 0.28f, w * 0.27f, h * 0.58f)
            cubicTo(w * 0.16f, h * 0.86f, w * 0.08f, h * 0.35f, 0f, h * 0.64f)
            close()
        }
        drawPath(
            path = snowPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color(0xFFE0F2FE).copy(alpha = 0.62f)
                )
            )
        )
    }
}

/**
 * Sleek "Merry X'Mas" ribbon badge with a crisp vector snowflake icon.
 */
@Composable
fun MerryXmasRibbonBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color(0xFFE60012).copy(alpha = 0.90f),
        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.75f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Vector 6-point snowflake
            Canvas(modifier = Modifier.size(11.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension / 2f * 0.9f
                val strokeW = 1.3.dp.toPx()
                for (i in 0 until 3) {
                    val angle = i * PI / 3.0
                    val dx = (r * cos(angle)).toFloat()
                    val dy = (r * sin(angle)).toFloat()
                    drawLine(
                        color = Color(0xFFFFF8E1),
                        start = Offset(cx - dx, cy - dy),
                        end = Offset(cx + dx, cy + dy),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }
            Text(
                text = "Merry X'Mas",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp
            )
        }
    }
}

/**
 * Tiny twinkling gold 4-point star accent for the active Bottom Bar icon.
 */
@Composable
fun ChristmasStarAccent(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "nav_star")
    val scale by transition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nav_star_scale"
    )
    Canvas(modifier = modifier.size(10.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = (size.minDimension / 2f) * scale
        val innerR = outerR * 0.38f
        val path = Path()
        for (i in 0 until 8) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (i * PI / 4.0) - PI / 2.0
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, color = Color(0xFFFFD54F))
    }
}

/**
 * Celebratory gold, crimson, and emerald particle burst when an SMS campaign reaches 100%.
 */
@Composable
fun FestiveCompletionBurst(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2600, easing = FastOutSlowInEasing)
            )
        } else {
            progress.snapTo(0f)
        }
    }

    if (!visible || progress.value >= 1f) return

    val particles = remember {
        val palette = listOf(
            Color(0xFFFFD54F), // Gold
            Color(0xFFE60012), // Crimson
            Color(0xFF34D399), // Mint
            Color.White
        )
        List(22) { idx ->
            BurstParticle(
                angleRad = ((idx * 360f / 22f) * PI / 180.0).toFloat(),
                distanceFactor = 0.45f + (idx % 4) * 0.16f,
                radiusDp = 2.4f + (idx % 3) * 1.1f,
                color = palette[idx % palette.size]
            )
        }
    }

    Canvas(modifier = modifier) {
        val t = progress.value
        val alpha = (1f - t).coerceIn(0f, 1f)
        val cx = size.width / 2f
        val cy = size.height * 0.42f
        val maxDist = size.minDimension * 0.55f

        particles.forEach { p ->
            val dist = maxDist * p.distanceFactor * t
            val x = cx + cos(p.angleRad) * dist
            val y = cy + sin(p.angleRad) * dist + (t * t * 28.dp.toPx())
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.radiusDp.dp.toPx() * (1f - 0.35f * t),
                center = Offset(x, y)
            )
        }
    }
}

/**
 * Spinning winter snow-ring progress gauge for Step 3 when Hohoho Mode is enabled.
 */
@Composable
fun SpinningSnowGauge(
    animatedRatio: Float,
    orbitAngle: Float,
    rippleScale: Float,
    isLive: Boolean,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val snowBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color.White,
                Color(0xFFBAE6FD), // Ice Cyan
                Color(0xFF34D399), // Mint
                Color(0xFFFFD54F), // Warm Gold
                Color.White
            )
        )
    }
    val pausedBrush = remember {
        Brush.sweepGradient(
            colors = listOf(Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFFFBBF24))
        )
    }
    val splashTransition = rememberInfiniteTransition(label = "snow_splash")
    val splashPhase by splashTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow_splash_phase"
    )

    Canvas(modifier = modifier) {
        val strokePx = 12.dp.toPx()
        val outerRadius = size.minDimension / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f

        // Subtle icy breathing halo when actively sending
        if (isLive) {
            drawCircle(
                color = Color(0xFFBAE6FD).copy(alpha = (1f - rippleScale) * 0.42f),
                radius = outerRadius * rippleScale
            )
        }

        // Counter-rotating faint background snowflake mandala inside the ring
        rotate(degrees = -orbitAngle * 0.45f, pivot = Offset(cx, cy)) {
            val mandalaR = outerRadius * 0.60f
            val mandalaColor = Color.White.copy(alpha = if (isLive) 0.22f else 0.11f)
            for (i in 0 until 6) {
                val angle = i * PI / 3.0
                val dx = (mandalaR * cos(angle)).toFloat()
                val dy = (mandalaR * sin(angle)).toFloat()
                drawLine(
                    color = mandalaColor,
                    start = Offset(cx, cy),
                    end = Offset(cx + dx, cy + dy),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val branchStart = 0.65f
                val bx = cx + dx * branchStart
                val by = cy + dy * branchStart
                val branchLen = mandalaR * 0.24f
                for (side in listOf(-0.65, 0.65)) {
                    val bAngle = angle + side
                    drawLine(
                        color = mandalaColor,
                        start = Offset(bx, by),
                        end = Offset(
                            bx + (branchLen * cos(bAngle)).toFloat(),
                            by + (branchLen * sin(bAngle)).toFloat()
                        ),
                        strokeWidth = 1.3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Frosty background track
        drawArc(
            color = Color.White.copy(alpha = 0.16f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        // Inner swirling dashed ice-wind vortex arcs
        rotate(degrees = -orbitAngle * 1.35f, pivot = Offset(cx, cy)) {
            drawCircle(
                color = Color(0xFFBAE6FD).copy(alpha = if (isLive) 0.55f else 0.22f),
                radius = outerRadius - strokePx * 0.95f,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 22f), 0f)
                )
            )
        }

        // Outer spinning ring of vector snowflakes & ice sparkles
        rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
            val ringR = outerRadius - 3.dp.toPx()
            val flakeCount = 10
            for (i in 0 until flakeCount) {
                val theta = (i * 2.0 * PI / flakeCount)
                val fx = cx + (ringR * cos(theta)).toFloat()
                val fy = cy + (ringR * sin(theta)).toFloat()
                val flakeSize = if (i % 2 == 0) 6.dp.toPx() else 4.2.dp.toPx()
                val flakeColor = when (i % 3) {
                    0 -> Color.White
                    1 -> Color(0xFFBAE6FD)
                    else -> Color(0xFFFFD54F)
                }.copy(alpha = if (isLive) 0.96f else 0.60f)

                for (arm in 0 until 3) {
                    val armAngle = arm * PI / 3.0 + theta
                    val adx = (flakeSize * cos(armAngle)).toFloat()
                    val ady = (flakeSize * sin(armAngle)).toFloat()
                    drawLine(
                        color = flakeColor,
                        start = Offset(fx - adx, fy - ady),
                        end = Offset(fx + adx, fy + ady),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Tangential snow splash / spray particles shooting outward when actively sending
        if (isLive) {
            val tipRad = ((-90f + 360f * animatedRatio) * PI / 180.0).toFloat()
            val splashCount = 20
            for (i in 0 until splashCount) {
                val localT = (splashPhase + i / splashCount.toFloat()) % 1f
                val sourceAngle = if (i < 8) {
                    // 8 particles spray right off the moving progress tip
                    tipRad + ((i - 4) * 0.14f)
                } else {
                    // 12 particles spray from around the swirling snow ring
                    ((orbitAngle * PI / 180.0) + (i * 2.0 * PI / 12.0)).toFloat()
                }
                val swirlOffset = localT * 0.42f
                val angle = sourceAngle + swirlOffset
                val dist = outerRadius + localT * 26.dp.toPx()
                val px = cx + cos(angle) * dist
                val py = cy + sin(angle) * dist
                val particleAlpha = (1f - localT).coerceIn(0f, 1f) * 0.92f
                val particleRadius = (3.0.dp.toPx() * (1f - 0.55f * localT)).coerceAtLeast(0.8.dp.toPx())
                val particleColor = when (i % 3) {
                    0 -> Color.White
                    1 -> Color(0xFFBAE6FD)
                    else -> Color(0xFFFFD54F)
                }
                drawCircle(
                    color = particleColor.copy(alpha = particleAlpha),
                    radius = particleRadius,
                    center = Offset(px, py)
                )
            }
        }

        // Main icy-emerald-gold progress arc
        if (animatedRatio > 0f) {
            drawArc(
                brush = if (isPaused) pausedBrush else snowBrush,
                startAngle = -90f,
                sweepAngle = 360f * animatedRatio,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}
