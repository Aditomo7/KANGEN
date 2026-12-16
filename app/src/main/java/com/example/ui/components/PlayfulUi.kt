package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FreshMint
import com.example.ui.theme.KangenTheme
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.TangerineCoral
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile stationery card with a warm chunky bottom lip — adapts automatically to Light & Dark modes.
 */
@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    containerColor: Color = KangenTheme.colors.card.copy(alpha = 0.94f),
    borderColor: Color = KangenTheme.colors.border,
    shadowColor: Color = KangenTheme.colors.shadow,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(shadowColor)
            .padding(bottom = 4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(1.4.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Tactile spring-squish button with chunky 3D lip.
 */
@Composable
fun BouncyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = KangenTheme.colors.tangerine,
    lipColor: Color = KangenTheme.colors.tangerinePressed,
    contentColor: Color = CrispWhite,
    height: Dp = 52.dp,
    cornerRadius: Dp = 18.dp,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bouncy_btn_scale"
    )
    val lipHeight = if (isPressed && enabled) 1.dp else 4.dp
    val effectiveContainer = if (enabled) containerColor else containerColor.copy(alpha = 0.45f)
    val effectiveLip = if (enabled) lipColor else lipColor.copy(alpha = 0.25f)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(effectiveLip)
            .padding(bottom = lipHeight)
            .clip(RoundedCornerShape(cornerRadius))
            .background(effectiveContainer)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            CompositionLocalProvider(
                LocalContentColor provides contentColor
            ) {
                content()
            }
        }
    }
}

/**
 * Interactive smiling duo mascots connected by an animated gliding paper airplane.
 */
@Composable
fun AnimatedSunnyCompanionBanner(
    myName: String,
    partnerName: String,
    isConnected: Boolean,
    modifier: Modifier = Modifier,
    onPoke: () -> Unit = {}
) {
    val p = KangenTheme.colors
    val scope = rememberCoroutineScope()
    val hopAnim = remember { Animatable(0f) }
    val burstAnim = remember { Animatable(1f) }
    var tapCount by remember { mutableIntStateOf(0) }

    val infinite = rememberInfiniteTransition(label = "sunny_duo")
    val bobPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bob_phase"
    )
    val planeProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "plane_t"
    )
    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )
    val isBlinking = blinkCycle > 0.93f

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = p.softButter.copy(alpha = 0.92f),
        border = BorderStroke(1.3.dp, p.border),
        modifier = modifier
            .fillMaxWidth()
            .height(124.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable {
                tapCount++
                onPoke()
                scope.launch {
                    hopAnim.snapTo(0f)
                    hopAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    hopAnim.animateTo(0f, tween(220))
                }
                scope.launch {
                    burstAnim.snapTo(0f)
                    burstAnim.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
                }
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Soft sky clouds in background
                drawCircle(p.skySoft, radius = h * 0.42f, center = Offset(w * 0.2f, h * 0.22f))
                drawCircle(p.skySoft, radius = h * 0.34f, center = Offset(w * 0.82f, h * 0.25f))

                // Rolling fresh mint meadow floor
                val hillPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.78f)
                    quadraticTo(w * 0.28f, h * 0.62f, w * 0.55f, h * 0.78f)
                    quadraticTo(w * 0.80f, h * 0.90f, w, h * 0.72f)
                    lineTo(w, h)
                    close()
                }
                drawPath(hillPath, color = p.mint.copy(alpha = if (p.isDark) 0.20f else 0.22f))

                val hopOffset = -sin(hopAnim.value * PI).toFloat() * 16f
                val leftCenter = Offset(w * 0.21f, h * 0.52f + sin(bobPhase) * 5f + hopOffset)
                val rightCenter = Offset(w * 0.79f, h * 0.52f + cos(bobPhase) * 5f + hopOffset)

                // Dotted tangerine flight arc between both buddies
                val ctrl = Offset(w * 0.5f, h * 0.08f)
                val arcPath = Path().apply {
                    moveTo(leftCenter.x + 28f, leftCenter.y - 6f)
                    quadraticTo(ctrl.x, ctrl.y, rightCenter.x - 28f, rightCenter.y - 6f)
                }
                drawPath(
                    path = arcPath,
                    color = p.tangerine.copy(alpha = if (isConnected) 0.78f else 0.45f),
                    style = Stroke(
                        width = 3.2f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                )

                // Animated gliding paper airplane along quadratic curve
                val t = planeProgress
                val oneMinusT = 1f - t
                val p0 = Offset(leftCenter.x + 28f, leftCenter.y - 6f)
                val p2 = Offset(rightCenter.x - 28f, rightCenter.y - 6f)
                val planeX = oneMinusT * oneMinusT * p0.x + 2 * oneMinusT * t * ctrl.x + t * t * p2.x
                val planeY = oneMinusT * oneMinusT * p0.y + 2 * oneMinusT * t * ctrl.y + t * t * p2.y
                val dx = 2 * oneMinusT * (ctrl.x - p0.x) + 2 * t * (p2.x - ctrl.x)
                val dy = 2 * oneMinusT * (ctrl.y - p0.y) + 2 * t * (p2.y - ctrl.y)
                val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()

                rotate(degrees = angleDeg, pivot = Offset(planeX, planeY)) {
                    val plane = Path().apply {
                        moveTo(planeX + 12f, planeY)
                        lineTo(planeX - 9f, planeY - 7f)
                        lineTo(planeX - 5f, planeY)
                        lineTo(planeX - 9f, planeY + 7f)
                        close()
                    }
                    drawPath(plane, color = CrispWhite)
                    drawPath(plane, color = p.tangerine, style = Stroke(width = 2.4f, cap = StrokeCap.Round))
                }

                // Left Buddy
                drawCuteBuddy(
                    center = leftCenter,
                    bodyColor = SkyCerulean,
                    cheekColor = SunnyYellow,
                    blinking = isBlinking,
                    excited = hopAnim.value > 0.2f
                )

                // Right Buddy
                drawCuteBuddy(
                    center = rightCenter,
                    bodyColor = if (isConnected) TangerineCoral else SunnyYellow,
                    cheekColor = if (isConnected) SunnyYellow else TangerineCoral,
                    blinking = isBlinking,
                    excited = hopAnim.value > 0.2f
                )

                // Interactive confetti sparkles when tapped
                if (burstAnim.value < 0.99f) {
                    val prog = burstAnim.value
                    val alpha = (1f - prog).coerceIn(0f, 1f)
                    val colors = listOf(TangerineCoral, SunnyYellow, FreshMint, SkyCerulean)
                    for (i in 0 until 12) {
                        val ang = (i * (2.0 * PI / 12.0)).toFloat()
                        val dist = 16f + prog * 68f
                        val px = w * 0.5f + cos(ang) * dist
                        val py = h * 0.45f + sin(ang) * dist * 0.65f
                        drawCircle(
                            color = colors[i % colors.size].copy(alpha = alpha),
                            radius = (5.5f * (1f - prog * 0.5f)).coerceAtLeast(1.5f),
                            center = Offset(px, py)
                        )
                    }
                }
            }

            Text(
                text = if (isConnected) "$myName ✈ $partnerName · ketuk untuk menyapa" else "$myName · ketuk untuk menyapa",
                style = MaterialTheme.typography.labelSmall,
                color = p.mutedInk,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCuteBuddy(
    center: Offset,
    bodyColor: Color,
    cheekColor: Color,
    blinking: Boolean,
    excited: Boolean
) {
    val r = 24f
    drawOval(
        color = EspressoInk.copy(alpha = 0.14f),
        topLeft = Offset(center.x - 16f, center.y + r + 4f),
        size = Size(32f, 8f)
    )
    drawCircle(color = CrispWhite, radius = r + 3.5f, center = center)
    drawCircle(color = bodyColor, radius = r, center = center)
    drawCircle(color = cheekColor.copy(alpha = 0.7f), radius = 4f, center = Offset(center.x - 10f, center.y + 4f))
    drawCircle(color = cheekColor.copy(alpha = 0.7f), radius = 4f, center = Offset(center.x + 10f, center.y + 4f))

    if (blinking) {
        drawLine(EspressoInk, Offset(center.x - 10f, center.y - 3f), Offset(center.x - 4f, center.y - 3f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(EspressoInk, Offset(center.x + 4f, center.y - 3f), Offset(center.x + 10f, center.y - 3f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    } else {
        drawCircle(EspressoInk, radius = 2.8f, center = Offset(center.x - 7f, center.y - 3f))
        drawCircle(EspressoInk, radius = 2.8f, center = Offset(center.x + 7f, center.y - 3f))
        drawCircle(CrispWhite, radius = 1f, center = Offset(center.x - 8f, center.y - 4f))
        drawCircle(CrispWhite, radius = 1f, center = Offset(center.x + 6f, center.y - 4f))
    }

    val smilePath = Path().apply {
        val mouthWidth = if (excited) 8f else 6f
        val mouthDepth = if (excited) 7f else 4.5f
        moveTo(center.x - mouthWidth, center.y + 3f)
        quadraticTo(center.x, center.y + 3f + mouthDepth, center.x + mouthWidth, center.y + 3f)
    }
    drawPath(
        path = smilePath,
        color = EspressoInk,
        style = Stroke(width = 2.4f, cap = StrokeCap.Round)
    )
}

/**
 * Full-overlay sunny sparkle celebration burst triggered whenever a user sends notes or I'm Safe.
 */
@Composable
fun SparkleBurstOverlay(
    triggerId: Int,
    modifier: Modifier = Modifier
) {
    if (triggerId <= 0) return
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerId) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing))
    }

    if (progress.value >= 0.99f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        val alpha = (1f - p).coerceIn(0f, 1f)
        val cx = size.width * 0.5f
        val cy = size.height * 0.42f
        val palette = listOf(TangerineCoral, SunnyYellow, FreshMint, SkyCerulean)
        val count = 20

        for (i in 0 until count) {
            val angle = (i * (2.0 * PI / count) + (i % 3) * 0.12).toFloat()
            val speed = if (i % 2 == 0) 210f else 145f
            val x = cx + cos(angle) * speed * p
            val y = cy + sin(angle) * speed * p + (p * p * 110f)
            val color = palette[i % palette.size].copy(alpha = alpha)
            val r = (7.5f * (1f - p * 0.45f)).coerceAtLeast(2f)

            if (i % 3 == 0) {
                val star = Path().apply {
                    moveTo(x, y - r * 1.5f)
                    lineTo(x + r * 0.6f, y - r * 0.6f)
                    lineTo(x + r * 1.5f, y)
                    lineTo(x + r * 0.6f, y + r * 0.6f)
                    lineTo(x, y + r * 1.5f)
                    lineTo(x - r * 0.6f, y + r * 0.6f)
                    lineTo(x - r * 1.5f, y)
                    lineTo(x - r * 0.6f, y - r * 0.6f)
                    close()
                }
                drawPath(star, color = color)
            } else {
                drawCircle(color = color, radius = r, center = Offset(x, y))
            }
        }
    }
}

@Composable
fun sunnyTextFieldColors() = with(KangenTheme.colors) {
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tangerine,
        unfocusedBorderColor = border,
        focusedLabelColor = tangerine,
        unfocusedLabelColor = mutedInk,
        focusedTextColor = ink,
        unfocusedTextColor = ink,
        focusedPlaceholderColor = subtleInk,
        unfocusedPlaceholderColor = subtleInk,
        cursorColor = tangerine,
        focusedContainerColor = card,
        unfocusedContainerColor = canvas.copy(alpha = 0.78f)
    )
}

/**
 * Real Google profile photo badge with a cheerful sunlit ring and clean initial fallback.
 */
@Composable
fun UserAvatarBadge(
    photoUrl: String?,
    name: String,
    accentColor: Color,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "K"
    Surface(
        shape = CircleShape,
        color = p.card,
        border = BorderStroke(2.dp, accentColor),
        shadowElevation = 2.dp,
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                color = p.ink
            )
            if (!photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "Foto profil $name",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Interactive expanding concentric wave ripples triggered on Quick Poke actions.
 */
@Composable
fun PokeRippleOverlay(
    triggerId: Int,
    accentColor: Color = TangerineCoral,
    modifier: Modifier = Modifier
) {
    if (triggerId <= 0) return
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerId) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
        )
    }

    if (progress.value >= 0.99f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        val cx = size.width * 0.5f
        val cy = size.height * 0.52f
        val maxRadius = size.minDimension * 0.62f
        val ringColors = listOf(accentColor, SunnyYellow, SkyCerulean)

        for (i in 0 until 3) {
            val localP = ((p - i * 0.14f) / 0.72f).coerceIn(0f, 1f)
            if (localP > 0f && localP < 1f) {
                val radius = 24f + localP * maxRadius
                val alpha = (1f - localP) * 0.65f
                drawCircle(
                    color = ringColors[i % ringColors.size].copy(alpha = alpha),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = (8f * (1f - localP * 0.6f)).coerceAtLeast(2f))
                )
            }
        }
    }
}

/**
 * Celebratory spring pop-in banner for live Quick Pokes, Arrival Alerts, and I'm Safe notifications.
 */
@Composable
fun LiveReactionBanner(
    title: String?,
    body: String?,
    accentColor: Color,
    containerColor: Color,
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    LaunchedEffect(visible, title, body) {
        if (visible) {
            delay(3800L)
            onDismiss()
        }
    }

    androidx.compose.animation.AnimatedVisibility(
        visible = visible && !title.isNullOrBlank(),
        enter = androidx.compose.animation.slideInVertically(
            initialOffsetY = { -it - 40 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + androidx.compose.animation.fadeIn(tween(180)),
        exit = androidx.compose.animation.slideOutVertically(
            targetOffsetY = { -it - 40 },
            animationSpec = tween(220)
        ) + androidx.compose.animation.fadeOut(tween(180)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = containerColor,
            border = BorderStroke(1.8.dp, accentColor),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onDismiss)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = p.ink
                    )
                    if (!body.isNullOrBlank()) {
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.mutedInk
                        )
                    }
                }
            }
        }
    }
}
