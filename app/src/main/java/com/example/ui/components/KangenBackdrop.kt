package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.AppBackdropStyle
import com.example.ui.theme.KangenTheme
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed bespoke animated backdrop that adapts smoothly to both Light & Dark modes
 * and all 5 curated KANGEN editorial background designs. Strictly zero purple.
 */
@Composable
fun KangenBackdrop(
    style: AppBackdropStyle = KangenTheme.backdropStyle,
    isDark: Boolean = KangenTheme.colors.isDark,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val driftPhase: Float
    val slowLoop: Float
    if (animate) {
        val infinite = rememberInfiniteTransition(label = "kangen_backdrop_motion")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "backdrop_breath"
        )
        val l by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "backdrop_flight"
        )
        driftPhase = p
        slowLoop = l
    } else {
        driftPhase = 0.8f
        slowLoop = 0.62f
    }

    Box(modifier = modifier) {
        Crossfade(
            targetState = style,
            animationSpec = tween(durationMillis = 360),
            label = "backdrop_style_crossfade"
        ) { activeStyle ->
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (activeStyle) {
                    AppBackdropStyle.SURAT_SENJA -> drawSuratSenja(isDark, driftPhase, slowLoop)
                    AppBackdropStyle.PETA_GARIS -> drawPetaGaris(isDark, driftPhase)
                    AppBackdropStyle.TAMAN_EMBUN -> drawTamanEmbun(isDark, driftPhase)
                    AppBackdropStyle.LANGIT_RINDU -> drawLangitRindu(isDark, driftPhase)
                    AppBackdropStyle.KERTAS_JURNAL -> drawKertasJurnal(isDark, driftPhase)
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 1. SURAT SENJA — Warm sunlit stationery, topographic rings & gliding airmail
// -----------------------------------------------------------------------------
private fun DrawScope.drawSuratSenja(isDark: Boolean, breath: Float, flightT: Float) {
    val w = size.width
    val h = size.height

    val baseTop = if (isDark) Color(0xFF1A1411) else Color(0xFFFFF8EC)
    val baseMid = if (isDark) Color(0xFF16110E) else Color(0xFFFFFDF7)
    val baseBot = if (isDark) Color(0xFF1C1510) else Color(0xFFFFF3E4)

    drawRect(
        brush = Brush.verticalGradient(listOf(baseTop, baseMid, baseBot))
    )

    // Warm apricot-honey sunlit corner blooms
    val bloom1 = if (isDark) Color(0xFFFF8C5A).copy(alpha = 0.14f) else Color(0xFFFFC83D).copy(alpha = 0.24f)
    val bloom2 = if (isDark) Color(0xFFFFC85A).copy(alpha = 0.09f) else Color(0xFFFF8C5A).copy(alpha = 0.16f)
    val bloom3 = if (isDark) Color(0xFF42CF9B).copy(alpha = 0.07f) else Color(0xFF3B9EE8).copy(alpha = 0.08f)

    val shiftY = sin(breath) * h * 0.015f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(bloom1, Color.Transparent),
            center = Offset(w * 0.88f, h * 0.11f + shiftY),
            radius = w * 0.68f
        ),
        radius = w * 0.68f,
        center = Offset(w * 0.88f, h * 0.11f + shiftY)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(bloom2, Color.Transparent),
            center = Offset(w * 0.10f, h * 0.84f - shiftY),
            radius = w * 0.62f
        ),
        radius = w * 0.62f,
        center = Offset(w * 0.10f, h * 0.84f - shiftY)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(bloom3, Color.Transparent),
            center = Offset(w * 0.85f, h * 0.72f),
            radius = w * 0.45f
        ),
        radius = w * 0.45f,
        center = Offset(w * 0.85f, h * 0.72f)
    )

    // Delicate editorial dot stationery pattern
    val dotColor = if (isDark) Color(0xFFF5DFC6).copy(alpha = 0.08f) else Color(0xFFB89578).copy(alpha = 0.18f)
    val step = (w / 14f).coerceIn(22f, 52f)
    var y = step * 0.6f
    while (y < h) {
        var x = step * 0.5f
        while (x < w) {
            drawCircle(color = dotColor, radius = 1.6f, center = Offset(x, y))
            x += step
        }
        y += step
    }

    // Concentric organic contour rings (top-left & bottom-right)
    val contourColor = if (isDark) Color(0xFFFFA573).copy(alpha = 0.14f) else Color(0xFFD9A37C).copy(alpha = 0.24f)
    val strokeW = (w * 0.0032f).coerceIn(1.2f, 2.2f)
    for (i in 1..4) {
        val r = w * (0.14f + i * 0.095f)
        drawOval(
            color = contourColor,
            topLeft = Offset(-r * 0.55f, -r * 0.32f),
            size = Size(r * 1.45f, r * 1.12f),
            style = Stroke(width = strokeW)
        )
    }
    for (i in 1..3) {
        val r = w * (0.16f + i * 0.11f)
        drawOval(
            color = contourColor.copy(alpha = contourColor.alpha * 0.85f),
            topLeft = Offset(w - r * 0.82f, h - r * 0.72f),
            size = Size(r * 1.35f, r * 1.1f),
            style = Stroke(width = strokeW)
        )
    }

    // Sweeping airmail dashed arc & gently gliding tiny origami paper-plane
    val p0 = Offset(-w * 0.04f, h * 0.26f)
    val ctrl = Offset(w * 0.48f, h * 0.06f)
    val p2 = Offset(w * 1.04f, h * 0.22f)
    val flightPath = Path().apply {
        moveTo(p0.x, p0.y)
        quadraticTo(ctrl.x, ctrl.y, p2.x, p2.y)
    }
    val arcColor = if (isDark) Color(0xFFFF8C5A).copy(alpha = 0.26f) else Color(0xFFE07A4D).copy(alpha = 0.30f)
    drawPath(
        path = flightPath,
        color = arcColor,
        style = Stroke(
            width = strokeW * 1.15f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
        )
    )

    val t = flightT
    val omt = 1f - t
    val px = omt * omt * p0.x + 2f * omt * t * ctrl.x + t * t * p2.x
    val py = omt * omt * p0.y + 2f * omt * t * ctrl.y + t * t * p2.y
    val dx = 2f * omt * (ctrl.x - p0.x) + 2f * t * (p2.x - ctrl.x)
    val dy = 2f * omt * (ctrl.y - p0.y) + 2f * t * (p2.y - ctrl.y)
    val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    val planeScale = (w * 0.024f).coerceIn(6f, 13f)

    rotate(degrees = deg, pivot = Offset(px, py)) {
        val plane = Path().apply {
            moveTo(px + planeScale, py)
            lineTo(px - planeScale * 0.8f, py - planeScale * 0.58f)
            lineTo(px - planeScale * 0.42f, py)
            lineTo(px - planeScale * 0.8f, py + planeScale * 0.58f)
            close()
        }
        drawPath(plane, color = if (isDark) Color(0xFFFFC85A).copy(alpha = 0.55f) else Color(0xFFFF7A45).copy(alpha = 0.55f))
    }
}

// -----------------------------------------------------------------------------
// 2. PETA GARIS — Archival nautical cartography, meridians & compass rose
// -----------------------------------------------------------------------------
private fun DrawScope.drawPetaGaris(isDark: Boolean, breath: Float) {
    val w = size.width
    val h = size.height

    val bgTop = if (isDark) Color(0xFF10171D) else Color(0xFFF6F9FC)
    val bgBot = if (isDark) Color(0xFF161C1F) else Color(0xFFFAF6EE)
    drawRect(Brush.verticalGradient(listOf(bgTop, bgBot)))

    val skyWash = if (isDark) Color(0xFF5CB4F2).copy(alpha = 0.13f) else Color(0xFF3B9EE8).copy(alpha = 0.14f)
    val sandWash = if (isDark) Color(0xFFFFC85A).copy(alpha = 0.08f) else Color(0xFFFFC83D).copy(alpha = 0.14f)
    drawCircle(
        brush = Brush.radialGradient(listOf(skyWash, Color.Transparent), Offset(w * 0.86f, h * 0.15f), w * 0.65f),
        radius = w * 0.65f,
        center = Offset(w * 0.86f, h * 0.15f)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(sandWash, Color.Transparent), Offset(w * 0.14f, h * 0.82f), w * 0.58f),
        radius = w * 0.58f,
        center = Offset(w * 0.14f, h * 0.82f)
    )

    val lineColor = if (isDark) Color(0xFF8CCBF6).copy(alpha = 0.12f) else Color(0xFF4D89B5).copy(alpha = 0.16f)
    val strokeW = (w * 0.0028f).coerceIn(1f, 2f)

    // Sweeping latitude & longitude meridian arcs
    for (i in 0..4) {
        val yOffset = h * (0.14f + i * 0.19f)
        val latPath = Path().apply {
            moveTo(0f, yOffset)
            quadraticTo(w * 0.5f, yOffset + h * 0.06f * (if (i % 2 == 0) 1f else -1f), w, yOffset - h * 0.02f)
        }
        drawPath(latPath, color = lineColor, style = Stroke(width = strokeW))
    }
    for (i in 1..3) {
        val xPos = w * (i * 0.25f)
        val lonPath = Path().apply {
            moveTo(xPos, 0f)
            quadraticTo(xPos + w * 0.08f, h * 0.5f, xPos - w * 0.04f, h)
        }
        drawPath(lonPath, color = lineColor, style = Stroke(width = strokeW))
    }

    // Dashed postal trade-route with two tiny beacon rings
    val a = Offset(w * 0.16f, h * 0.72f)
    val b = Offset(w * 0.78f, h * 0.36f)
    val route = Path().apply {
        moveTo(a.x, a.y)
        quadraticTo(w * 0.40f, h * 0.42f, b.x, b.y)
    }
    val accentRoute = if (isDark) Color(0xFFFF8C5A).copy(alpha = 0.30f) else Color(0xFFFF7A45).copy(alpha = 0.34f)
    drawPath(
        path = route,
        color = accentRoute,
        style = Stroke(
            width = strokeW * 1.4f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )
    )
    drawCircle(accentRoute, radius = (w * 0.015f).coerceIn(4f, 8f), center = a, style = Stroke(width = strokeW * 1.4f))
    drawCircle(accentRoute, radius = (w * 0.015f).coerceIn(4f, 8f), center = b, style = Stroke(width = strokeW * 1.4f))

    // Minimalist compass rose watermark in upper-right corner
    val compassCenter = Offset(w * 0.84f, h * 0.16f)
    val compassR = (w * 0.16f).coerceIn(28f, 92f)
    val compassColor = if (isDark) Color(0xFFAAD9FB).copy(alpha = 0.19f) else Color(0xFF2F78B0).copy(alpha = 0.22f)
    drawCircle(compassColor, radius = compassR, center = compassCenter, style = Stroke(width = strokeW))
    drawCircle(
        compassColor.copy(alpha = compassColor.alpha * 0.75f),
        radius = compassR * 0.74f,
        center = compassCenter,
        style = Stroke(width = strokeW, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f))
    )
    val swayDeg = sin(breath) * 4f
    rotate(degrees = swayDeg, pivot = compassCenter) {
        val star = Path().apply {
            moveTo(compassCenter.x, compassCenter.y - compassR * 0.9f)
            lineTo(compassCenter.x + compassR * 0.14f, compassCenter.y - compassR * 0.14f)
            lineTo(compassCenter.x + compassR * 0.9f, compassCenter.y)
            lineTo(compassCenter.x + compassR * 0.14f, compassCenter.y + compassR * 0.14f)
            lineTo(compassCenter.x, compassCenter.y + compassR * 0.9f)
            lineTo(compassCenter.x - compassR * 0.14f, compassCenter.y + compassR * 0.14f)
            lineTo(compassCenter.x - compassR * 0.9f, compassCenter.y)
            lineTo(compassCenter.x - compassR * 0.14f, compassCenter.y - compassR * 0.14f)
            close()
        }
        drawPath(star, color = compassColor.copy(alpha = compassColor.alpha * 0.85f), style = Stroke(width = strokeW * 1.1f))
    }

    // Subtle coordinate crosshairs (+)
    val crossLen = (w * 0.014f).coerceIn(4f, 9f)
    val crossPoints = listOf(
        Offset(w * 0.22f, h * 0.24f),
        Offset(w * 0.68f, h * 0.62f),
        Offset(w * 0.30f, h * 0.86f)
    )
    crossPoints.forEach { pt ->
        drawLine(lineColor.copy(alpha = lineColor.alpha * 1.6f), Offset(pt.x - crossLen, pt.y), Offset(pt.x + crossLen, pt.y), strokeW)
        drawLine(lineColor.copy(alpha = lineColor.alpha * 1.6f), Offset(pt.x, pt.y - crossLen), Offset(pt.x, pt.y + crossLen), strokeW)
    }
}

// -----------------------------------------------------------------------------
// 3. TAMAN EMBUN — Organic botanical washes, swaying leaf stems & dew specks
// -----------------------------------------------------------------------------
private fun DrawScope.drawTamanEmbun(isDark: Boolean, breath: Float) {
    val w = size.width
    val h = size.height

    val bgTop = if (isDark) Color(0xFF101814) else Color(0xFFF6FCF8)
    val bgBot = if (isDark) Color(0xFF151C16) else Color(0xFFFFFAF0)
    drawRect(Brush.verticalGradient(listOf(bgTop, bgBot)))

    val mintWash = if (isDark) Color(0xFF42CF9B).copy(alpha = 0.14f) else Color(0xFF2EB886).copy(alpha = 0.16f)
    val honeyWash = if (isDark) Color(0xFFFFD35C).copy(alpha = 0.09f) else Color(0xFFFFC83D).copy(alpha = 0.19f)

    // Organic soft hill/meadow silhouettes
    val sway = sin(breath) * w * 0.015f
    val bottomHill = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.78f)
        quadraticTo(w * 0.34f + sway, h * 0.68f, w * 0.64f, h * 0.82f)
        quadraticTo(w * 0.86f, h * 0.90f, w, h * 0.77f)
        lineTo(w, h)
        close()
    }
    drawPath(bottomHill, color = mintWash)

    drawCircle(
        brush = Brush.radialGradient(listOf(honeyWash, Color.Transparent), Offset(w * 0.16f, h * 0.14f), w * 0.62f),
        radius = w * 0.62f,
        center = Offset(w * 0.16f, h * 0.14f)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(mintWash, Color.Transparent), Offset(w * 0.92f, h * 0.36f), w * 0.50f),
        radius = w * 0.50f,
        center = Offset(w * 0.92f, h * 0.36f)
    )

    // Delicate botanical line-art stems along edges
    val stemColor = if (isDark) Color(0xFF7BE3BA).copy(alpha = 0.22f) else Color(0xFF26946B).copy(alpha = 0.22f)
    val strokeW = (w * 0.0032f).coerceIn(1.2f, 2.2f)

    drawBotanicalSprig(
        origin = Offset(w * 0.96f, h * 0.05f),
        tip = Offset(w * 0.72f + sway * 0.4f, h * 0.26f),
        color = stemColor,
        strokeWidth = strokeW
    )
    drawBotanicalSprig(
        origin = Offset(w * 0.03f, h * 0.92f),
        tip = Offset(w * 0.28f - sway * 0.4f, h * 0.68f),
        color = stemColor,
        strokeWidth = strokeW
    )

    // Floating sunlit dew drops
    val dewColor = if (isDark) Color(0xFFFFE59E).copy(alpha = 0.22f) else Color(0xFF2EB886).copy(alpha = 0.24f)
    val dews = listOf(
        Triple(0.24f, 0.28f, 0.011f),
        Triple(0.76f, 0.54f, 0.015f),
        Triple(0.45f, 0.18f, 0.009f),
        Triple(0.62f, 0.84f, 0.012f),
        Triple(0.18f, 0.56f, 0.010f)
    )
    dews.forEachIndexed { idx, (fx, fy, fr) ->
        val dy = sin(breath + idx * 1.3f) * h * 0.008f
        drawCircle(
            color = dewColor,
            radius = (w * fr).coerceIn(3f, 8f),
            center = Offset(w * fx, h * fy + dy),
            style = Stroke(width = strokeW)
        )
    }
}

private fun DrawScope.drawBotanicalSprig(
    origin: Offset,
    tip: Offset,
    color: Color,
    strokeWidth: Float
) {
    val ctrl = Offset((origin.x + tip.x) * 0.5f, origin.y + (tip.y - origin.y) * 0.22f)
    val stem = Path().apply {
        moveTo(origin.x, origin.y)
        quadraticTo(ctrl.x, ctrl.y, tip.x, tip.y)
    }
    drawPath(stem, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))

    val leafSize = (size.width * 0.045f).coerceIn(10f, 28f)
    val fractions = listOf(0.28f, 0.52f, 0.76f)
    fractions.forEachIndexed { idx, t ->
        val omt = 1f - t
        val lx = omt * omt * origin.x + 2f * omt * t * ctrl.x + t * t * tip.x
        val ly = omt * omt * origin.y + 2f * omt * t * ctrl.y + t * t * tip.y
        val side = if (idx % 2 == 0) 1f else -1f
        val leafEnd = Offset(lx + side * leafSize * 0.85f, ly - leafSize * 0.45f)
        val leafPath = Path().apply {
            moveTo(lx, ly)
            quadraticTo(lx + side * leafSize * 0.5f, ly - leafSize * 0.7f, leafEnd.x, leafEnd.y)
            quadraticTo(lx + side * leafSize * 0.25f, ly + leafSize * 0.12f, lx, ly)
        }
        drawPath(leafPath, color = color.copy(alpha = color.alpha * 0.45f))
        drawPath(leafPath, color = color, style = Stroke(width = strokeWidth * 0.9f))
    }
}

// -----------------------------------------------------------------------------
// 4. LANGIT RINDU — Crescent moon, orbital rings & softly twinkling starlight
// -----------------------------------------------------------------------------
private fun DrawScope.drawLangitRindu(isDark: Boolean, breath: Float) {
    val w = size.width
    val h = size.height

    val skyColors = if (isDark) {
        listOf(Color(0xFF0E1620), Color(0xFF131B24), Color(0xFF211915))
    } else {
        listOf(Color(0xFFEEF6FD), Color(0xFFFDFBF6), Color(0xFFFFF2E2))
    }
    drawRect(Brush.verticalGradient(skyColors))

    // Warm horizon lantern glow at bottom
    val horizonGlow = if (isDark) Color(0xFFFF9B5A).copy(alpha = 0.16f) else Color(0xFFFFB26B).copy(alpha = 0.22f)
    drawCircle(
        brush = Brush.radialGradient(listOf(horizonGlow, Color.Transparent), Offset(w * 0.5f, h * 0.96f), w * 0.85f),
        radius = w * 0.85f,
        center = Offset(w * 0.5f, h * 0.96f)
    )

    // Orbital rings around crescent moon (upper-right)
    val moonCenter = Offset(w * 0.82f, h * 0.15f)
    val moonR = (w * 0.062f).coerceIn(14f, 34f)
    val strokeW = (w * 0.0028f).coerceIn(1f, 2f)
    val orbitColor = if (isDark) Color(0xFFFFD35C).copy(alpha = 0.14f) else Color(0xFF3B9EE8).copy(alpha = 0.16f)
    drawCircle(orbitColor, radius = moonR * 1.9f, center = moonCenter, style = Stroke(width = strokeW))
    drawCircle(
        orbitColor.copy(alpha = orbitColor.alpha * 0.75f),
        radius = moonR * 3.1f,
        center = moonCenter,
        style = Stroke(width = strokeW, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f))
    )

    // Clean editorial crescent moon
    val moonColor = if (isDark) Color(0xFFFFDC7A).copy(alpha = 0.72f) else Color(0xFFFFB73B).copy(alpha = 0.65f)
    val moonBgMask = if (isDark) Color(0xFF101822) else Color(0xFFF3F8FC)
    drawCircle(color = moonColor, radius = moonR, center = moonCenter)
    drawCircle(
        color = moonBgMask,
        radius = moonR * 0.84f,
        center = Offset(moonCenter.x + moonR * 0.36f, moonCenter.y - moonR * 0.20f)
    )

    // Soft shooting star arc
    val meteorStart = Offset(w * 0.14f, h * 0.20f)
    val meteorEnd = Offset(w * 0.36f, h * 0.28f)
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, moonColor.copy(alpha = 0.55f)),
            start = meteorStart,
            end = meteorEnd
        ),
        start = meteorStart,
        end = meteorEnd,
        strokeWidth = strokeW * 1.4f,
        cap = StrokeCap.Round
    )

    // Curated gently twinkling 4-point editorial stars
    val starBaseColor = if (isDark) Color(0xFFFFE7A8) else Color(0xFFE09738)
    val stars = listOf(
        Triple(0.18f, 0.14f, 1.0f),
        Triple(0.46f, 0.11f, 0.75f),
        Triple(0.64f, 0.27f, 0.85f),
        Triple(0.24f, 0.44f, 0.7f),
        Triple(0.86f, 0.48f, 0.9f),
        Triple(0.14f, 0.70f, 0.8f),
        Triple(0.72f, 0.78f, 0.75f),
        Triple(0.42f, 0.86f, 0.65f)
    )
    stars.forEachIndexed { idx, (fx, fy, scale) ->
        val twinkle = 0.32f + 0.42f * ((sin(breath + idx * 1.15f) + 1f) * 0.5f)
        val r = (w * 0.016f * scale).coerceIn(3.5f, 9.5f)
        val cx = w * fx
        val cy = h * fy
        val star = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.26f, cy - r * 0.26f)
            lineTo(cx + r, cy)
            lineTo(cx + r * 0.26f, cy + r * 0.26f)
            lineTo(cx, cy + r)
            lineTo(cx - r * 0.26f, cy + r * 0.26f)
            lineTo(cx - r, cy)
            lineTo(cx - r * 0.26f, cy - r * 0.26f)
            close()
        }
        drawPath(star, color = starBaseColor.copy(alpha = twinkle * (if (isDark) 0.75f else 0.55f)))
    }
}

// -----------------------------------------------------------------------------
// 5. KERTAS JURNAL — Warm craft notebook grid, margin rule & postage stamp
// -----------------------------------------------------------------------------
private fun DrawScope.drawKertasJurnal(isDark: Boolean, breath: Float) {
    val w = size.width
    val h = size.height

    val paperColor = if (isDark) Color(0xFF191512) else Color(0xFFFDF8EE)
    drawRect(paperColor)

    // Fine notebook grid
    val gridColor = if (isDark) Color(0xFFE5D2BE).copy(alpha = 0.06f) else Color(0xFFCBB8A4).copy(alpha = 0.22f)
    val cell = (w / 13f).coerceIn(18f, 44f)
    val gridW = 1.1f
    var gx = cell
    while (gx < w) {
        drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), gridW)
        gx += cell
    }
    var gy = cell
    while (gy < h) {
        drawLine(gridColor, Offset(0f, gy), Offset(w, gy), gridW)
        gy += cell
    }

    // Classic double editorial vertical margin rule on the left
    val marginX = w * 0.11f
    val marginColor = if (isDark) Color(0xFFFF8C5A).copy(alpha = 0.18f) else Color(0xFFE57A54).copy(alpha = 0.24f)
    drawLine(marginColor, Offset(marginX, 0f), Offset(marginX, h), 1.4f)
    drawLine(marginColor.copy(alpha = marginColor.alpha * 0.6f), Offset(marginX + 5f, 0f), Offset(marginX + 5f, h), 1f)

    // Subtle postage-stamp corner motif top-right
    val stampW = (w * 0.17f).coerceIn(26f, 82f)
    val stampH = stampW * 1.18f
    val stampTopLeft = Offset(w - stampW - w * 0.06f, h * 0.055f)
    val stampStroke = if (isDark) Color(0xFFFFC85A).copy(alpha = 0.22f) else Color(0xFFD68D56).copy(alpha = 0.28f)
    drawRoundRect(
        color = stampStroke,
        topLeft = stampTopLeft,
        size = Size(stampW, stampH),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(
            width = 1.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
        )
    )
    drawCircle(
        color = stampStroke.copy(alpha = stampStroke.alpha * 0.9f),
        radius = stampW * 0.24f,
        center = Offset(stampTopLeft.x + stampW * 0.5f, stampTopLeft.y + stampH * 0.5f),
        style = Stroke(width = 1.4f)
    )

    // Playful ink dots & warm corner wash at bottom
    val drift = sin(breath) * w * 0.01f
    val warmCorner = if (isDark) Color(0xFFFF8C5A).copy(alpha = 0.10f) else Color(0xFFFFC83D).copy(alpha = 0.16f)
    drawCircle(
        brush = Brush.radialGradient(listOf(warmCorner, Color.Transparent), Offset(w * 0.85f, h * 0.88f), w * 0.55f),
        radius = w * 0.55f,
        center = Offset(w * 0.85f, h * 0.88f)
    )

    val inkPalette = listOf(
        Color(0xFFFF7A45),
        Color(0xFF2EB886),
        Color(0xFF3B9EE8),
        Color(0xFFFFC83D)
    )
    val accents = listOf(
        Offset(w * 0.82f + drift, h * 0.84f),
        Offset(w * 0.89f, h * 0.78f - drift),
        Offset(w * 0.74f, h * 0.90f),
        Offset(w * 0.22f - drift, h * 0.88f)
    )
    accents.forEachIndexed { i, pt ->
        drawCircle(
            color = inkPalette[i % inkPalette.size].copy(alpha = if (isDark) 0.28f else 0.34f),
            radius = (w * 0.014f).coerceIn(3.5f, 8f),
            center = pt
        )
    }
}
