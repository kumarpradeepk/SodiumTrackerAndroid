package com.kabi.sodium.tracker.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kabi.sodium.tracker.ui.LocalPinchPalette
import com.kabi.sodium.tracker.ui.salty.LocalSalty
import kotlin.math.max

/**
 * Pinch standing still — the settled pose the notification screens use, as
 * opposed to the splash's pour-in. Same 120x131 viewBox and body geometry; the
 * difference is the raised hand, which can hold a bell that rings on a 5 s cycle.
 *
 * Mirror of `PinchFigure.swift`.
 * Spec: Pinch Onboarding + Settings.dc.html — "Onboarding Notifications".
 */
private val Shell = Color(0xFFFDFCF8)
private val ShellLine = Color(0xFFE3E0D6)
private val FaceInk = Color(0xFF22314A)
private val BrowInk = Color(0xFF39465C)
private val Blush = Color(0xFFF3C8C2)
private val Tongue = Color(0xFFD95F43)
private val ShadowInk = Color(0xFF1B2B40)
private val BellFill = Color(0xFFF3C94E)
private val BellLine = Color(0xFFC9962E)

@Composable
fun PinchFigure(
    holdingBell: Boolean = false,
    width: Dp = 130.dp,
    modifier: Modifier = Modifier,
) {
    val p = LocalPinchPalette.current
    val s = LocalSalty.current
    var t by remember { mutableDoubleStateOf(0.0) }

    LaunchedEffect(Unit) {
        val t0 = withFrameNanos { it }
        while (true) withFrameNanos { now -> t = (now - t0) / 1_000_000_000.0 }
    }

    Canvas(modifier.width(width).height(width * 142f / 130f)) {
        val k = size.width / 120f
        scale(k, k, pivot = Offset.Zero) {
            drawFigure(t, holdingBell, p.brand, p.brandDeep, s.blueSoft)
        }
    }
}

private fun DrawScope.drawFigure(
    t: Double, holdingBell: Boolean, acc: Color, accD: Color, tint: Color,
) {
    val bobP = Track(0.0, 3.6, SplashEase.InOutSine, repeats = true).progress(t)
    val bob = Keyframes(0.0 to 0.0, 0.5 to -4.0, 1.0 to 0.0).value(bobP, SplashEase.InOutSine)
    val shadowScale = Keyframes(0.0 to 1.0, 0.5 to 0.94, 1.0 to 1.0)
        .value(bobP, SplashEase.InOutSine)
    val shadowAlpha = Keyframes(0.0 to 0.10, 0.5 to 0.08, 1.0 to 0.10)
        .value(bobP, SplashEase.InOutSine)

    scale(shadowScale.toFloat(), 1f, pivot = Offset(60f, 124f)) {
        drawOval(ShadowInk, Offset(26f, 119f), Size(68f, 10f), alpha = shadowAlpha.toFloat())
    }

    translate(0f, bob.toFloat()) {
        // Feet
        for (x in listOf(38f, 66f)) {
            drawRoundRect(accD, Offset(x, 114f), Size(16f, 9f), CornerRadius(4.5f))
        }

        fun arm(x: Float, y: Float) {
            drawRoundRect(Shell, Offset(x, y), Size(12f, 26f), CornerRadius(6f))
            drawRoundRect(ShellLine, Offset(x, y), Size(12f, 26f), CornerRadius(6f),
                style = Stroke(1.5f))
        }
        rotate(18f, pivot = Offset(28f, 79f)) { arm(22f, 66f) }

        // Right arm jitters sideways as the bell rings.
        val ringP = Track(0.0, 5.0, SplashEase.EaseInOut, repeats = true).progress(t)
        val shake = if (holdingBell) Keyframes(
            0.0 to 0.0, 0.55 to 0.0, 0.62 to 2.4, 0.69 to -2.4,
            0.76 to 1.6, 0.82 to -1.0, 0.88 to 0.0, 1.0 to 0.0,
        ).value(ringP, SplashEase.EaseInOut) else 0.0
        translate(shake.toFloat(), 0f) {
            rotate(-136f, pivot = Offset(94f, 55f)) { arm(88f, 42f) }
        }

        if (holdingBell) {
            val swing = Keyframes(
                0.0 to 0.0, 0.54 to 0.0, 0.62 to 14.0, 0.70 to -11.0,
                0.78 to 7.0, 0.86 to -3.0, 0.92 to 1.0, 1.0 to 0.0,
            ).value(ringP, SplashEase.EaseInOut)
            rotate(swing.toFloat(), pivot = Offset(99f, 34f)) {
                val bell = Path().apply {
                    moveTo(99f, 24f)
                    cubicTo(92f, 24f, 87.5f, 29f, 87.5f, 35.5f)
                    lineTo(87.5f, 43f); lineTo(84.5f, 48.5f)
                    cubicTo(84f, 49.5f, 84.7f, 50.5f, 85.8f, 50.5f)
                    lineTo(112.2f, 50.5f)
                    cubicTo(113.3f, 50.5f, 114f, 49.5f, 113.5f, 48.5f)
                    lineTo(110.5f, 43f); lineTo(110.5f, 35.5f)
                    cubicTo(110.5f, 29f, 106f, 24f, 99f, 24f)
                    close()
                }
                drawPath(bell, BellFill)
                drawPath(bell, BellLine, style = Stroke(2f, join = StrokeJoin.Round))
                drawCircle(BellLine, 3f, Offset(99f, 54f))
            }
        }

        // Body + cap
        drawRoundRect(Shell, Offset(30f, 34f), Size(60f, 84f), CornerRadius(24f))
        drawRoundRect(ShellLine, Offset(30f, 34f), Size(60f, 84f), CornerRadius(24f),
            style = Stroke(1.5f))
        drawRoundRect(acc, Offset(34f, 8f), Size(52f, 22f), CornerRadius(10f))
        drawRoundRect(accD, Offset(26f, 26f), Size(68f, 10f), CornerRadius(5f))
        for ((hx, hy) in listOf(46f to 17f, 55f to 14f, 65f to 14f, 74f to 17f)) {
            drawCircle(Color.Black, 2f, Offset(hx, hy), alpha = 0.35f)
        }

        // Brows
        for (bx in listOf(42f, 70f)) {
            val brow = Path().apply { moveTo(bx, 56f); quadraticTo(bx + 4f, 52f, bx + 8f, 56f) }
            drawPath(brow, BrowInk, alpha = 0.6f, style = Stroke(2f, cap = StrokeCap.Round))
        }

        // Eyes, blinking on the shared 6 s cycle
        val blinkP = Track(0.0, 6.0, SplashEase.Linear, repeats = true).progress(t)
        val blink = Keyframes(
            0.0 to 1.0, 0.40 to 1.0, 0.42 to 0.06, 0.44 to 1.0,
            0.90 to 1.0, 0.92 to 0.06, 0.94 to 1.0, 1.0 to 1.0,
        ).value(blinkP, SplashEase.Linear)
        for (cx in listOf(48f, 72f)) {
            scale(1f, max(blink.toFloat(), 0.0001f), pivot = Offset(cx, 64f)) {
                drawOval(FaceInk, Offset(cx - 3.3f, 59.8f), Size(6.6f, 8.4f))
                drawCircle(Color.White, 1.2f, Offset(cx - 1.2f, 62.2f), alpha = 0.9f)
            }
        }

        // Blush, mouth, tongue, chest diamond
        for (cx in listOf(38f, 82f)) drawCircle(Blush, 4f, Offset(cx, 72f), alpha = 0.85f)
        val mouth = Path().apply {
            moveTo(48f, 76f)
            quadraticTo(60f, 92f, 72f, 76f)
            quadraticTo(60f, 83f, 48f, 76f)
            close()
        }
        drawPath(mouth, FaceInk)
        drawOval(Tongue, Offset(54f, 78.6f), Size(12f, 6.8f))
        rotate(45f, pivot = Offset(60f, 102f)) {
            drawRoundRect(tint, Offset(56f, 98f), Size(8f, 8f), CornerRadius(2f))
        }
    }
}
