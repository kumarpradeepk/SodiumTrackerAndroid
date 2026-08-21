package com.kabi.sodium.tracker.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.ui.LocalPinchPalette
import com.kabi.sodium.tracker.ui.salty.LocalSalty
import kotlin.math.max

/**
 * The launch splash: Pinch pours himself into existence, the cap drops on, the
 * face wakes up, and the wordmark rises. Every element is a pure function of one
 * elapsed clock, so the whole ~3.5 s choreography stays frame-exact.
 *
 * Mirror of `SplashScreen.swift`. Geometry is authored in the design's own
 * units — a 320dp stage, a 300 ring viewBox and a 120x131 mascot viewBox
 * rendered at 150x164.
 *
 * Spec: Pinch Onboarding + Settings.dc.html — "Splash" screen.
 */
private const val DURATION = 3.6

private val GrainStroke = Color(0xFFA8B4C4)
private val PourStroke = Color(0xFFAAB6C6)
private val Shell = Color(0xFFFDFCF8)
private val ShellLine = Color(0xFFE3E0D6)
private val Ink = Color(0xFF22314A)
private val BrowInk = Color(0xFF39465C)
private val Blush = Color(0xFFF3C8C2)
private val Tongue = Color(0xFFD95F43)
private val PileFill = Color(0xFFF4F2EC)
private val PileLine = Color(0xFFDCD8CC)
private val BurstGrain = Color(0xFFDFE6EE)
private val ShadowInk = Color(0xFF1B2B40)
private val LoaderStroke = Color(0xFFB6BFCB)

@Composable
fun SplashScreen(onFinish: () -> Unit) {
    val s = LocalSalty.current
    val p = LocalPinchPalette.current
    var t by remember { mutableDoubleStateOf(0.0) }

    LaunchedEffect(Unit) {
        val t0 = withFrameNanos { it }
        while (t < DURATION) {
            withFrameNanos { now -> t = (now - t0) / 1_000_000_000.0 }
        }
        onFinish()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(s.screenBg)
            // Let an impatient launch skip ahead.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinish,
            )
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.padding(top = 150.dp).size(320.dp),
            contentAlignment = Alignment.Center,
        ) {
            Glow(t, s.blueSoft)
            DriftingGrains(t)
            Rings(t, s.ink3)
            Mascot(t, p.brand, p.brandDeep, s.blueSoft)
            Pour(t)
        }

        Wordmark(t, s.ink)
        Tagline(t, s.ink2)
        Spacer(Modifier.weight(1f))
        Loader(t)
        Spacer(Modifier.height(56.dp))
    }
}

// ---- Glow (glowIn 1s ease-out 0.1s both) ---------------------------------

@Composable
private fun Glow(t: Double, tint: Color) {
    val a = Track(0.1, 1.0, SplashEase.EaseOut).ramp(t).toFloat()
    Canvas(Modifier.size(300.dp)) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to tint.copy(alpha = tint.alpha * a),
                0.68f to Color.Transparent,
                center = center,
                radius = size.minDimension / 2,
            ),
            radius = size.minDimension / 2,
        )
    }
}

// ---- Drifting grains (grainDrift, staggered, infinite) --------------------

private val DRIFTERS = listOf(
    // leftFraction, top, size, isRound, driftX, opacity, period, phase
    Drifter(0.12, 8.0, 4.0, true, -12.0, 0.85, 6.4, -2.0),
    Drifter(0.26, 0.0, 5.0, false, 9.0, 0.75, 7.6, -5.0),
    Drifter(0.41, 4.0, 3.0, true, -7.0, 0.90, 5.6, -1.0),
    Drifter(0.55, 0.0, 4.0, false, 13.0, 0.70, 8.2, -6.5),
    Drifter(0.68, 6.0, 5.0, true, -10.0, 0.85, 6.9, -3.4),
    Drifter(0.82, 0.0, 4.0, false, 8.0, 0.75, 7.2, -0.6),
    Drifter(0.90, 10.0, 3.0, true, -14.0, 0.70, 5.9, -4.2),
    Drifter(0.05, 2.0, 4.0, false, 11.0, 0.75, 8.6, -7.1),
)

private data class Drifter(
    val left: Double, val top: Double, val dim: Double, val round: Boolean,
    val gsx: Double, val go: Double, val period: Double, val phase: Double,
)

@Composable
private fun DriftingGrains(t: Double) {
    Canvas(Modifier.size(320.dp)) {
        val k = size.width / 320f
        for (d in DRIFTERS) {
            val pr = Track(d.phase, d.period, SplashEase.Linear, repeats = true).progress(t)
            val op = Keyframes(0.0 to 0.0, 0.12 to d.go, 0.82 to d.go, 1.0 to 0.0)
                .value(pr, SplashEase.Linear)
            if (op <= 0.001) continue
            val x = (d.left * 320 + d.gsx * pr).toFloat() * k
            val y = ((d.top - 12) + (260 + 12) * pr).toFloat() * k
            rotate(degrees = (170.0 * pr).toFloat(), pivot = Offset(x, y)) {
                grain(x, y, d.dim.toFloat() * k, d.round, op.toFloat(), GrainStroke)
            }
        }
    }
}

private fun DrawScope.grain(
    x: Float, y: Float, dim: Float, round: Boolean, alpha: Float, stroke: Color,
) {
    val half = dim / 2
    if (round) {
        drawCircle(Color.White, half, Offset(x, y), alpha = alpha)
        drawCircle(stroke, half, Offset(x, y), alpha = alpha, style = Stroke(1f))
    } else {
        val topLeft = Offset(x - half, y - half)
        val sz = Size(dim, dim)
        drawRoundRect(Color.White, topLeft, sz, androidx.compose.ui.geometry.CornerRadius(1f), alpha = alpha)
        drawRoundRect(stroke, topLeft, sz, androidx.compose.ui.geometry.CornerRadius(1f),
            alpha = alpha, style = Stroke(1f))
    }
}

// ---- Rings (ringIn + two counter-rotating dashed circles) ----------------

@Composable
private fun Rings(t: Double, color: Color) {
    val pr = Track(0.15, 0.9, SplashEase.OutQuint).progress(t)
    val eased = SplashEase.OutQuint.transform(pr.toFloat())
    val scale = 0.72f + 0.28f * eased
    val spin = ((t / 80.0) % 1.0 * 360).toFloat()
    val spinBack = -((t / 55.0) % 1.0 * 360).toFloat()

    Canvas(
        Modifier.size(300.dp).graphicsLayer {
            alpha = eased
            scaleX = scale
            scaleY = scale
        },
    ) {
        val k = size.width / 300f
        fun ring(radius: Float, dash: Float, alpha: Float, rotation: Float) {
            rotate(rotation) {
                drawCircle(
                    color = color,
                    radius = radius * k,
                    alpha = alpha,
                    style = Stroke(
                        width = 2f * k,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.5f * k, dash * k)),
                    ),
                )
            }
        }
        ring(122f, 10f, 0.5f, spin)
        ring(88f, 9f, 0.3f, spinBack)
    }
}

// ---- Mascot (120x131 viewBox rendered at 150x164) ------------------------

@Composable
private fun Mascot(t: Double, acc: Color, accD: Color, tint: Color) {
    Canvas(Modifier.width(150.dp).height(164.dp)) {
        val k = size.width / 120f
        scale(k, k, pivot = Offset.Zero) {
            drawMascot(t, acc, accD, tint)
        }
    }
}

private fun DrawScope.drawMascot(t: Double, acc: Color, accD: Color, tint: Color) {
    val shadowIn = Track(0.9, 0.4, SplashEase.EaseOut).ramp(t)
    val pulseP = if (t >= 3.4) Track(3.4, 3.6, SplashEase.InOutSine, true).progress(t) else 0.0
    val shadowScaleX = Keyframes(0.0 to 1.0, 0.5 to 0.94, 1.0 to 1.0)
        .value(pulseP, SplashEase.InOutSine)
    val shadowAlpha = shadowIn * Keyframes(0.0 to 0.10, 0.5 to 0.08, 1.0 to 0.10)
        .value(pulseP, SplashEase.InOutSine)

    if (shadowAlpha > 0.001) {
        scale(shadowScaleX.toFloat(), 1f, pivot = Offset(60f, 124f)) {
            drawOval(ShadowInk, Offset(26f, 119f), Size(68f, 10f), alpha = shadowAlpha.toFloat())
        }
    }

    val pileT = Track(0.3, 1.3, SplashEase.EaseOut)
    val pileP = pileT.progress(t)
    val pileScale = Keyframes(0.0 to 0.0, 0.25 to 1.0, 0.70 to 1.0, 1.0 to 1.12)
        .value(pileP, SplashEase.EaseOut)
    val pileOp = Keyframes(0.0 to 0.0, 0.25 to 1.0, 0.70 to 1.0, 1.0 to 0.0)
        .value(pileP, SplashEase.EaseOut)
    if (pileOp > 0.001) {
        scale(pileScale.toFloat(), pileScale.toFloat(), pivot = Offset(60f, 118f)) {
            drawOval(PileFill, Offset(43f, 112.5f), Size(34f, 11f), alpha = pileOp.toFloat())
            drawOval(PileLine, Offset(43f, 112.5f), Size(34f, 11f),
                alpha = pileOp.toFloat(), style = Stroke(1f))
        }
    }

    val popP = Track(0.5, 1.0, SplashEase.OutQuint).progress(t)
    val popSY = Keyframes(0.0 to 0.06, 0.18 to 0.31, 0.62 to 1.06, 0.82 to 0.97, 1.0 to 1.0)
        .value(popP, SplashEase.OutQuint)
    val popSX = Keyframes(0.0 to 0.5, 0.18 to 0.62, 0.62 to 0.98, 0.82 to 1.01, 1.0 to 1.0)
        .value(popP, SplashEase.OutQuint)
    val popOp = Keyframes(0.0 to 0.0, 0.18 to 1.0, 1.0 to 1.0).value(popP, SplashEase.OutQuint)
    if (popOp <= 0.001) return

    val bobP = if (t >= 3.4) Track(3.4, 3.6, SplashEase.InOutSine, true).progress(t) else 0.0
    val bob = Keyframes(0.0 to 0.0, 0.5 to -4.0, 1.0 to 0.0).value(bobP, SplashEase.InOutSine)

    scale(popSX.toFloat(), popSY.toFloat(), pivot = Offset(60f, 118f)) {
        translate(0f, bob.toFloat()) {
            drawPinch(t, acc, accD, tint, popOp.toFloat())
        }
    }
}

private fun DrawScope.drawPinch(
    t: Double, acc: Color, accD: Color, tint: Color, alpha: Float,
) {
    // Feet
    for (x in listOf(38f, 66f)) {
        drawRoundRect(accD, Offset(x, 114f), Size(16f, 9f),
            androidx.compose.ui.geometry.CornerRadius(4.5f), alpha = alpha)
    }

    // Arms — the right one sways once he's settled.
    fun arm(x: Float, y: Float) {
        drawRoundRect(Shell, Offset(x, y), Size(12f, 26f),
            androidx.compose.ui.geometry.CornerRadius(6f), alpha = alpha)
        drawRoundRect(ShellLine, Offset(x, y), Size(12f, 26f),
            androidx.compose.ui.geometry.CornerRadius(6f), alpha = alpha, style = Stroke(1.5f))
    }
    rotate(18f, pivot = Offset(28f, 79f)) { arm(22f, 66f) }

    val armP = if (t >= 3.4) Track(3.4, 6.0, SplashEase.EaseInOut, true).progress(t) else 0.0
    val sway = Keyframes(0.0 to 0.0, 0.5 to 6.0, 1.0 to 0.0).value(armP, SplashEase.EaseInOut)
    rotate(sway.toFloat(), pivot = Offset(94f, 60f)) {
        rotate(-136f, pivot = Offset(94f, 55f)) { arm(88f, 42f) }
    }

    // Body
    drawRoundRect(Shell, Offset(30f, 34f), Size(60f, 84f),
        androidx.compose.ui.geometry.CornerRadius(24f), alpha = alpha)
    drawRoundRect(ShellLine, Offset(30f, 34f), Size(60f, 84f),
        androidx.compose.ui.geometry.CornerRadius(24f), alpha = alpha, style = Stroke(1.5f))

    // Grains puffing out of the neck, just before the cap lands
    for ((x, delay, gx) in listOf(
        Triple(46f, 1.85, -18f), Triple(60f, 1.94, 3f), Triple(74f, 2.02, 19f),
    )) {
        val pr = Track(delay, 0.7, SplashEase.GrainOut).progress(t)
        val op = Keyframes(0.0 to 0.0, 0.2 to 1.0, 1.0 to 0.0).value(pr, SplashEase.GrainOut)
        if (op <= 0.001) continue
        val e = SplashEase.GrainOut.transform(pr.toFloat())
        val sc = 0.6f + 0.4f * e
        drawCircle(BurstGrain, 1.8f * sc, Offset(x + gx * e, 32f + 32f * e), alpha = op.toFloat())
    }

    // Cap
    val capP = Track(1.5, 0.65, SplashEase.CapBounce).progress(t)
    val capY = Keyframes(0.0 to -44.0, 0.55 to 0.0, 0.72 to -5.0, 0.86 to 1.5, 1.0 to 0.0)
        .value(capP, SplashEase.CapBounce)
    val capOp = Keyframes(0.0 to 0.0, 0.55 to 1.0, 1.0 to 1.0).value(capP, SplashEase.CapBounce)
    if (capOp > 0.001) {
        translate(0f, capY.toFloat()) {
            val a = alpha * capOp.toFloat()
            drawRoundRect(acc, Offset(34f, 8f), Size(52f, 22f),
                androidx.compose.ui.geometry.CornerRadius(10f), alpha = a)
            drawRoundRect(accD, Offset(26f, 26f), Size(68f, 10f),
                androidx.compose.ui.geometry.CornerRadius(5f), alpha = a)
            for ((hx, hy) in listOf(46f to 17f, 55f to 14f, 65f to 14f, 74f to 17f)) {
                drawCircle(Color.Black, 2f, Offset(hx, hy), alpha = a * 0.35f)
            }
        }
    }

    // Brows + blush
    val faceOp = Track(2.0, 0.4, SplashEase.EaseOut).ramp(t).toFloat()
    if (faceOp > 0.001f) {
        for (bx in listOf(42f, 70f)) {
            val brow = Path().apply {
                moveTo(bx, 56f); quadraticTo(bx + 4f, 52f, bx + 8f, 56f)
            }
            drawPath(brow, BrowInk, alpha = faceOp * 0.6f,
                style = Stroke(2f, cap = StrokeCap.Round))
        }
        for (cx in listOf(38f, 82f)) {
            drawCircle(Blush, 4f, Offset(cx, 72f), alpha = faceOp * 0.85f)
        }
    }

    // Eyes
    val eyesIn = Track(1.95, 0.3, SplashEase.OutQuint).ramp(t)
    val blinkP = if (t >= 3.9) Track(3.9, 6.0, SplashEase.Linear, true).progress(t) else 0.0
    val blink = if (t >= 3.9) Keyframes(
        0.0 to 1.0, 0.40 to 1.0, 0.42 to 0.06, 0.44 to 1.0,
        0.90 to 1.0, 0.92 to 0.06, 0.94 to 1.0, 1.0 to 1.0,
    ).value(blinkP, SplashEase.Linear) else 1.0
    val eyeScaleY = (eyesIn * blink).toFloat()
    if (eyeScaleY > 0.001f) {
        for (cx in listOf(48f, 72f)) {
            scale(1f, max(eyeScaleY, 0.0001f), pivot = Offset(cx, 64f)) {
                drawOval(Ink, Offset(cx - 3.3f, 64f - 4.2f), Size(6.6f, 8.4f), alpha = alpha)
                drawCircle(Color.White, 1.2f, Offset(cx - 1.2f, 62.2f), alpha = alpha * 0.9f)
            }
        }
    }

    // Mouth + tongue
    val mouthP = Track(2.1, 0.35, SplashEase.OutQuint).progress(t)
    val mouthScale = Keyframes(0.0 to 0.4, 0.7 to 1.12, 1.0 to 1.0)
        .value(mouthP, SplashEase.OutQuint)
    val mouthOp = Keyframes(0.0 to 0.0, 0.7 to 1.0, 1.0 to 1.0)
        .value(mouthP, SplashEase.OutQuint)
    if (mouthOp > 0.001) {
        scale(mouthScale.toFloat(), mouthScale.toFloat(), pivot = Offset(60f, 79f)) {
            val mouth = Path().apply {
                moveTo(48f, 76f)
                quadraticTo(60f, 92f, 72f, 76f)
                quadraticTo(60f, 83f, 48f, 76f)
                close()
            }
            drawPath(mouth, Ink, alpha = mouthOp.toFloat() * alpha)
            drawOval(Tongue, Offset(54f, 78.6f), Size(12f, 6.8f),
                alpha = mouthOp.toFloat() * alpha)
        }
    }

    // Chest diamond
    rotate(45f, pivot = Offset(60f, 102f)) {
        drawRoundRect(tint, Offset(56f, 98f), Size(8f, 8f),
            androidx.compose.ui.geometry.CornerRadius(2f), alpha = alpha)
    }
}

// ---- Pour (14 falling grains + 4 splash grains) --------------------------

private val FALLING = listOf(
    // leftOffset, size, isRound, jitterX, delay
    listOf(-7.0, 5.0, 1.0, 4.0, 0.02), listOf(1.0, 4.0, 0.0, -5.0, 0.10),
    listOf(-3.0, 6.0, 1.0, 2.0, 0.17), listOf(5.0, 4.0, 1.0, -3.0, 0.24),
    listOf(-9.0, 5.0, 0.0, 6.0, 0.32), listOf(2.0, 5.0, 1.0, -6.0, 0.39),
    listOf(-5.0, 4.0, 0.0, 3.0, 0.47), listOf(6.0, 6.0, 1.0, -4.0, 0.54),
    listOf(-8.0, 4.0, 1.0, 5.0, 0.62), listOf(0.0, 5.0, 0.0, -2.0, 0.70),
    listOf(-4.0, 4.0, 1.0, 4.0, 0.78), listOf(4.0, 5.0, 1.0, -5.0, 0.86),
    listOf(-6.0, 4.0, 0.0, 2.0, 0.94), listOf(1.0, 5.0, 1.0, -3.0, 1.02),
)

private val SPLASHES = listOf(
    listOf(-2.0, 1.0, -20.0, 0.75), listOf(0.0, 0.0, -9.0, 0.92),
    listOf(2.0, 1.0, 12.0, 1.08), listOf(4.0, 0.0, 22.0, 1.22),
)

@Composable
private fun Pour(t: Double) {
    Canvas(Modifier.size(320.dp)) {
        val k = size.width / 320f
        val ox = size.width / 2
        val oy = 150f * k

        for (f in FALLING) {
            val (left, dim, roundF, jx, delay) = f
            val pr = Track(delay, 0.55, SplashEase.PourIn).progress(t)
            if (pr <= 0.0 || pr >= 1.0) continue
            val e = SplashEase.PourIn.transform(pr.toFloat())
            val op = Keyframes(0.0 to 0.0, 0.10 to 1.0, 0.88 to 1.0, 1.0 to 0.0)
                .value(pr, SplashEase.PourIn)
            grain(
                x = ox + (left + jx * (1 - e)).toFloat() * k,
                y = oy - 240f * (1 - e) * k,
                dim = dim.toFloat() * k, round = roundF > 0.5,
                alpha = op.toFloat(), stroke = PourStroke,
            )
        }

        for (sp in SPLASHES) {
            val (left, roundF, sx, delay) = sp
            val pr = Track(delay, 0.5, SplashEase.EaseOut).progress(t)
            if (pr <= 0.0 || pr >= 1.0) continue
            val pos = Keyframes(0.0 to 0.0, 0.30 to sx * 0.6, 1.0 to sx).value(pr, SplashEase.EaseOut)
            val dy = Keyframes(0.0 to 0.0, 0.30 to -9.0, 1.0 to 5.0).value(pr, SplashEase.EaseOut)
            val op = Keyframes(0.0 to 0.0, 0.30 to 1.0, 1.0 to 0.0).value(pr, SplashEase.EaseOut)
            val sc = Keyframes(0.0 to 0.7, 0.30 to 1.0, 1.0 to 1.0).value(pr, SplashEase.EaseOut)
            grain(
                x = ox + (left + pos).toFloat() * k,
                y = oy + (18 + dy).toFloat() * k,
                dim = (4 * sc).toFloat() * k, round = roundF > 0.5,
                alpha = op.toFloat(), stroke = PourStroke,
            )
        }
    }
}

// ---- Wordmark, tagline, loader -------------------------------------------

@Composable
private fun Wordmark(t: Double, ink: Color) {
    Row(
        Modifier.padding(top = 26.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        "Pinch".forEachIndexed { i, ch ->
            val pr = Track(2.2 + i * 0.07, 0.5, SplashEase.OutQuint).ramp(t).toFloat()
            Text(
                ch.toString(),
                color = ink,
                fontSize = 46.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.92).sp,
                modifier = Modifier.graphicsLayer {
                    alpha = pr
                    translationY = (1 - pr) * 14.dp.toPx()
                },
            )
        }
    }
}

@Composable
private fun Tagline(t: Double, sub: Color) {
    val pr = Track(2.75, 0.5, SplashEase.OutQuint).ramp(t).toFloat()
    Text(
        "One number a day.",
        color = sub,
        fontSize = 16.sp,
        modifier = Modifier.padding(top = 8.dp).graphicsLayer {
            alpha = pr
            translationY = (1 - pr) * 14.dp.toPx()
        },
    )
}

@Composable
private fun Loader(t: Double) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(3) { i ->
            val delay = 2.9 + i * 0.15
            val on = t >= delay
            val pr = if (on) Track(delay, 1.2, SplashEase.EaseInOut, true).progress(t) else 0.0
            val op = if (on) Keyframes(0.0 to 0.25, 0.5 to 0.9, 1.0 to 0.25)
                .value(pr, SplashEase.EaseInOut) else 0.0
            val sc = if (on) Keyframes(0.0 to 0.8, 0.5 to 1.0, 1.0 to 0.8)
                .value(pr, SplashEase.EaseInOut) else 0.8
            Canvas(
                Modifier.size(7.dp).graphicsLayer {
                    alpha = op.toFloat()
                    scaleX = sc.toFloat(); scaleY = sc.toFloat()
                    rotationZ = 45f
                },
            ) {
                drawRoundRect(Color.White, Offset.Zero, size,
                    androidx.compose.ui.geometry.CornerRadius(1.5f))
                drawRoundRect(LoaderStroke, Offset.Zero, size,
                    androidx.compose.ui.geometry.CornerRadius(1.5f), style = Stroke(1f))
            }
        }
    }
}

private operator fun <T> List<T>.component4(): T = this[3]
private operator fun <T> List<T>.component5(): T = this[4]
