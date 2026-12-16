package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppBackdropStyle
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.KangenTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Flagship branded launch splash overlay modeled after top consumer apps (Airbnb / Spotify / Grab):
 * draws a living two-city geodesic arc connecting Sky & Tangerine pins with concentric warm radar
 * pulses, bouncy typography entrance, and a silky scale-fade reveal into the live app.
 */
@Composable
fun KangenLaunchSplashOverlay(
    visible: Boolean,
    backdropStyle: AppBackdropStyle,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val emblemScale = remember { Animatable(0.72f) }
    val arcProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(18f) }

    LaunchedEffect(visible) {
        if (visible) {
            launch {
                emblemScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                delay(120L)
                arcProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(240L)
                textAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
            }
            launch {
                delay(240L)
                textOffsetY.animateTo(
                    0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val pulse = rememberInfiniteTransition(label = "splash_radar_pulse")
    val ringPhase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_ring_phase"
    )
    val heartBreath by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_heart_breath"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(360, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.07f, animationSpec = tween(360, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(p.canvas)
        ) {
            KangenBackdrop(
                style = backdropStyle,
                isDark = p.isDark,
                animate = true,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Iconic Animated Two-City Connection Emblem
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(168.dp)
                        .graphicsLayer {
                            scaleX = emblemScale.value
                            scaleY = emblemScale.value
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val minDim = size.minDimension

                        // Two staggered warm radar rings
                        listOf(ringPhase, (ringPhase + 0.5f) % 1f).forEach { phase ->
                            val r = minDim * (0.20f + 0.29f * phase)
                            val alpha = (1f - phase).coerceIn(0f, 1f) * 0.34f
                            drawCircle(
                                color = p.tangerine.copy(alpha = alpha),
                                radius = r,
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.6.dp.toPx())
                            )
                        }

                        // Soft warm medallion halo
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    p.sunnySoft.copy(alpha = 0.92f),
                                    p.tangerineSoft.copy(alpha = 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = minDim * 0.44f
                            ),
                            radius = minDim * 0.44f,
                            center = Offset(cx, cy)
                        )

                        // Left (Sky) & Right (Tangerine) city pins + golden connecting arc
                        val leftPin = Offset(cx - minDim * 0.24f, cy + minDim * 0.06f)
                        val rightPin = Offset(cx + minDim * 0.24f, cy - minDim * 0.05f)
                        val ctrl = Offset(cx, cy - minDim * 0.26f)

                        val prog = arcProgress.value
                        if (prog > 0.02f) {
                            val steps = 28
                            val maxStep = (steps * prog).toInt().coerceAtLeast(1)
                            val path = Path()
                            for (i in 0..maxStep) {
                                val t = i.toFloat() / steps.toFloat()
                                val omt = 1f - t
                                val px = omt * omt * leftPin.x + 2f * omt * t * ctrl.x + t * t * rightPin.x
                                val py = omt * omt * leftPin.y + 2f * omt * t * ctrl.y + t * t * rightPin.y
                                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            drawPath(
                                path = path,
                                color = p.tangerine,
                                style = Stroke(
                                    width = 3.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
                                )
                            )

                            // Traveling warm spark along the arc
                            val st = prog.coerceIn(0f, 1f)
                            val somt = 1f - st
                            val sx = somt * somt * leftPin.x + 2f * somt * st * ctrl.x + st * st * rightPin.x
                            val sy = somt * somt * leftPin.y + 2f * somt * st * ctrl.y + st * st * rightPin.y
                            drawCircle(
                                color = p.sunny,
                                radius = 7.dp.toPx() * heartBreath,
                                center = Offset(sx, sy)
                            )
                            drawCircle(
                                color = CrispWhite,
                                radius = 3.2.dp.toPx(),
                                center = Offset(sx, sy)
                            )
                        }

                        // Sky City Pin (You)
                        drawCircle(color = CrispWhite, radius = 12.5.dp.toPx(), center = leftPin)
                        drawCircle(color = p.sky, radius = 9.dp.toPx(), center = leftPin)
                        drawCircle(color = CrispWhite, radius = 3.2.dp.toPx(), center = leftPin)

                        // Tangerine City Pin (Partner)
                        drawCircle(color = CrispWhite, radius = 12.5.dp.toPx(), center = rightPin)
                        drawCircle(color = p.tangerine, radius = 9.dp.toPx(), center = rightPin)
                        drawCircle(color = CrispWhite, radius = 3.2.dp.toPx(), center = rightPin)

                        // Center tactile heart badge when arc converges
                        if (prog > 0.55f) {
                            val badgeScale = ((prog - 0.55f) / 0.45f).coerceIn(0f, 1f) * heartBreath
                            val rBadge = 16.dp.toPx() * badgeScale
                            val centerPt = Offset(cx, cy - minDim * 0.08f)
                            drawCircle(color = p.tangerine, radius = rBadge, center = centerPt)
                            drawCircle(
                                color = CrispWhite,
                                radius = rBadge,
                                center = centerPt,
                                style = Stroke(width = 2.4.dp.toPx())
                            )
                            // Crisp minimalist heart inside medallion
                            val hs = rBadge * 0.48f
                            val hp = Path().apply {
                                moveTo(centerPt.x, centerPt.y + hs * 0.85f)
                                cubicTo(
                                    centerPt.x - hs * 1.35f, centerPt.y + hs * 0.1f,
                                    centerPt.x - hs * 1.1f, centerPt.y - hs * 0.95f,
                                    centerPt.x, centerPt.y - hs * 0.30f
                                )
                                cubicTo(
                                    centerPt.x + hs * 1.1f, centerPt.y - hs * 0.95f,
                                    centerPt.x + hs * 1.35f, centerPt.y + hs * 0.1f,
                                    centerPt.x, centerPt.y + hs * 0.85f
                                )
                                close()
                            }
                            drawPath(path = hp, color = CrispWhite)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = textAlpha.value
                        translationY = textOffsetY.value
                    }
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge,
                        color = p.ink,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.titleMedium,
                        color = p.tangerine,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom bouncing dots loader like modern flagship apps
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 54.dp)
            ) {
                KangenBouncingDots(
                    colors = listOf(p.sky, p.tangerine, p.sunny),
                    dotSize = 9.dp
                )
            }
        }
    }
}

/**
 * Tactile 3-dot spring wave loader (inspired by Duolingo / Grab / iMessage)
 * for inline buttons, search inputs, and floating status pills.
 */
@Composable
fun KangenBouncingDots(
    colors: List<Color>? = null,
    color: Color? = null,
    dotSize: Dp = 7.dp,
    spacing: Dp = 5.dp,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val palette = colors ?: if (color != null) {
        listOf(color, color.copy(alpha = 0.86f), color.copy(alpha = 0.72f))
    } else {
        listOf(p.tangerine, p.sunny, p.sky)
    }

    val inf = rememberInfiniteTransition(label = "kangen_bouncing_dots")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 960, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dots_wave_phase"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        for (i in 0 until 3) {
            val wave = sin((phase - i * 0.95f).toDouble()).toFloat()
            val lift = (-wave.coerceAtLeast(0f)) * 5.5f
            val scale = 0.82f + 0.30f * wave.coerceAtLeast(0f)
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .graphicsLayer {
                        translationY = lift
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .background(palette[i % palette.size])
            )
        }
    }
}

/**
 * Compact dual-orbit couple emblem spinner — Sky & Tangerine pins orbiting smoothly
 * around a warm sun-dot center. Ideal for map HUDs and async sync banners.
 */
@Composable
fun KangenOrbitLoader(
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val inf = rememberInfiniteTransition(label = "kangen_orbit_loader")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val orbitR = this.size.minDimension * 0.34f
        val dotR = this.size.minDimension * 0.14f

        drawCircle(
            color = p.border.copy(alpha = 0.65f),
            radius = orbitR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawCircle(
            color = p.sunny,
            radius = dotR * 0.72f,
            center = Offset(cx, cy)
        )

        val x1 = cx + cos(angle.toDouble()).toFloat() * orbitR
        val y1 = cy + sin(angle.toDouble()).toFloat() * orbitR
        val x2 = cx + cos((angle + PI).toDouble()).toFloat() * orbitR
        val y2 = cy + sin((angle + PI).toDouble()).toFloat() * orbitR

        drawCircle(color = p.tangerine, radius = dotR, center = Offset(x1, y1))
        drawCircle(color = p.sky, radius = dotR, center = Offset(x2, y2))
    }
}

/**
 * Sleek floating frosted pill loader (like Apple Maps / Grab / Airbnb) for
 * background map tiles, GPS acquisition, or Firestore write feedback.
 */
@Composable
fun KangenFloatingStatusPill(
    visible: Boolean,
    label: String,
    accentColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val accent = accentColor ?: p.tangerine
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it / 2 }) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut(tween(160)),
        modifier = modifier
    ) {
        Surface(
            shape = CircleShape,
            color = p.card.copy(alpha = 0.96f),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
            shadowElevation = 4.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                KangenOrbitLoader(size = 18.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = p.ink
                )
            }
        }
    }
}

/**
 * Radar pulse indicator shown over the map while acquiring an initial GPS lock.
 */
@Composable
fun KangenGpsRadarBadge(
    label: String = "Mencari sinyal GPS…",
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val inf = rememberInfiniteTransition(label = "gps_radar_badge")
    val wave by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gps_wave"
    )

    Surface(
        shape = CircleShape,
        color = p.card.copy(alpha = 0.96f),
        border = BorderStroke(1.3.dp, p.sky),
        shadowElevation = 5.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val maxR = size.minDimension * 0.48f
                drawCircle(
                    color = p.sky.copy(alpha = (1f - wave) * 0.55f),
                    radius = maxR * (0.35f + 0.65f * wave),
                    center = c,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = p.sky,
                    radius = size.minDimension * 0.22f,
                    center = c
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = p.skyDeep
            )
        }
    }
}

/**
 * Warm diagonal shimmer brush matching KangenTheme (Light & Dark), used for
 * Instagram/Airbnb-style skeleton loading cards.
 */
@Composable
fun rememberKangenShimmerBrush(): Brush {
    val p = KangenTheme.colors
    val inf = rememberInfiniteTransition(label = "kangen_shimmer")
    val shift by inf.animateFloat(
        initialValue = -350f,
        targetValue = 1150f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val base = if (p.isDark) p.softButter else p.softButter
    val highlight = if (p.isDark) p.border.copy(alpha = 0.85f) else CrispWhite.copy(alpha = 0.92f)
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift - 260f, 0f),
        end = Offset(shift + 260f, 260f)
    )
}

/**
 * Shimmer skeleton card list for Notes & Places initial cloud sync.
 */
@Composable
fun KangenFeedSkeletonList(
    count: Int = 3,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val brush = rememberKangenShimmerBrush()
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        repeat(count) { idx ->
            TactileCard(
                containerColor = p.card.copy(alpha = 0.94f),
                borderColor = p.border,
                shadowColor = p.shadow,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .width(if (idx % 2 == 0) 136.dp else 112.dp)
                                .height(13.dp)
                                .clip(CircleShape)
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(brush)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(brush)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (idx % 2 == 0) 0.72f else 0.86f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(brush)
                )
                if (idx == 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(88.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(brush)
                    )
                }
            }
        }
    }
}

/**
 * Shimmer skeleton cards for TimeTogetherScreen (countdown + milestone + daily question).
 */
@Composable
fun KangenTimeSkeleton(modifier: Modifier = Modifier) {
    val p = KangenTheme.colors
    val brush = rememberKangenShimmerBrush()
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        TactileCard(
            containerColor = p.card.copy(alpha = 0.94f),
            borderColor = p.border,
            shadowColor = p.shadow,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(148.dp)
                    .height(22.dp)
                    .clip(CircleShape)
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.48f)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(brush)
            )
        }
        KangenFeedSkeletonList(count = 2)
    }
}
