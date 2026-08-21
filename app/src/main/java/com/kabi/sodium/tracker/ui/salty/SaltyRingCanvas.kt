package com.kabi.sodium.tracker.ui.salty

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The ring and the mascot riding its tip, drawn together in one Canvas.
 * Everything is authored in the design's 320-unit viewBox and scaled uniformly,
 * so the mascot sits exactly on the arc at any rendered size.
 *
 * `bleed` gives the mascot room to overhang near 12 o'clock without clipping —
 * the prototype's SVG sets `overflow: visible` for exactly this reason.
 *
 * Mirror of `SaltyRingCanvas.swift`.
 * Spec: docs/superpowers/specs/2026-08-09-salty-dashboard-design.md §5.3, §6
 */
private const val CENTER = 160f
private const val ARC_RADIUS = 134f
private const val DISC_RADIUS = 112f
private const val ARC_WIDTH = 23f
private const val BLEED = 44f

@Composable
fun SaltyRingCanvas(engine: SaltyEngine, size: Dp, modifier: Modifier = Modifier) {
    val s = LocalSalty.current

    // Read every per-frame value here so recomposition is correctly tracked.
    val arc = engine.arcFraction
    val over = engine.overFraction
    val pulse = engine.pulseScale
    val point = engine.mascotPoint
    val hop = engine.hopOffset
    val tilt = engine.tilt
    val cap = engine.capOffset
    val arm = engine.armAngle
    val eyeRy = engine.eyeRy
    val f = engine.features

    Canvas(modifier.size(size + (BLEED * 2 * (size.value / 320f)).dp)) {
        val k = this.size.width / (320f + BLEED * 2)
        translate(BLEED * k, BLEED * k) {
            scale(k, k, pivot = Offset.Zero) {
                drawDisc(pulse.toFloat(), s.disc)
                drawTrack(s.track)
                drawArc320(arc.toFloat(), s.blue)
                if (over > 0.001) drawArc320(over.toFloat(), s.amberArc)
                drawMascot(point, hop.toFloat(), tilt.toFloat(), cap.toFloat(), arm.toFloat(), eyeRy.toFloat(), f, s)
            }
        }
    }
}

private fun DrawScope.drawDisc(pulse: Float, color: Color) {
    scale(pulse, pulse, pivot = Offset(CENTER, CENTER)) {
        drawCircle(color, radius = DISC_RADIUS, center = Offset(CENTER, CENTER))
    }
}

/** Dotted salt-grain track: stroke 5, dash `0.1 8.6`, round caps. */
private fun DrawScope.drawTrack(color: Color) {
    drawCircle(
        color = color,
        radius = ARC_RADIUS,
        center = Offset(CENTER, CENTER),
        style = Stroke(
            width = 5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 8.6f), 0f),
        ),
    )
}

/** Progress arc: starts at 12 o'clock, sweeps clockwise, round caps. */
private fun DrawScope.drawArc320(fraction: Float, color: Color) {
    if (fraction <= 0f) return
    drawArc(
        color = color,
        startAngle = -90f,
        sweepAngle = 360f * fraction,
        useCenter = false,
        topLeft = Offset(CENTER - ARC_RADIUS, CENTER - ARC_RADIUS),
        size = Size(ARC_RADIUS * 2, ARC_RADIUS * 2),
        style = Stroke(width = ARC_WIDTH, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawMascot(
    point: Offset, hop: Float, tilt: Float, cap: Float, arm: Float,
    eyeRy: Float, f: MoodFeatures, s: SaltyTokens,
) {
    // Transform stack: ride the arc → hop + bob → lean.
    translate(point.x, point.y + hop) {
        rotate(tilt, pivot = Offset.Zero) {
            // Arm first, so it sits behind the body.
            rotate(arm, pivot = Offset(15f, -2f)) {
                drawRoundRectStroked(12f, -5f, 15f, 6.5f, 3.25f, s.mascotBody, s.mascotStroke)
            }
            drawRoundRectStroked(-17f, -15f, 34f, 33f, 12f, s.mascotBody, s.mascotStroke)

            // Cap: crown + band + three holes. Pops up on a shock impulse.
            translate(0f, cap) {
                drawRoundRect2(-11f, -31f, 22f, 13f, 6.5f, s.blue)
                drawRoundRect2(-16f, -22f, 32f, 8f, 4f, s.blue)
                for (hx in listOf(-5f, 0f, 5f)) {
                    val hy = if (hx == 0f) -25f else -26f
                    drawCircle(s.capHole, radius = 1.5f, center = Offset(hx, hy))
                }
            }
            drawFace(f, eyeRy, s)
        }
    }
}

private fun DrawScope.drawFace(f: MoodFeatures, eyeRy: Float, s: SaltyTokens) {
    if (f.blushOp > 0.001) {
        for (x in listOf(-11f, 11f)) {
            drawCircle(s.blush.copy(alpha = f.blushOp.toFloat()), 2.6f, Offset(x, 3.5f))
        }
    }

    // Open eyes — ry animates for the blink.
    if (f.eyeOp > 0.001) {
        for (x in listOf(-6.5f, 6.5f)) {
            drawOval(
                color = s.mascotInk.copy(alpha = f.eyeOp.toFloat()),
                topLeft = Offset(x - 2.7f, -3f - eyeRy),
                size = Size(5.4f, eyeRy * 2),
            )
        }
    }

    // ^^ joy eyes
    if (f.joyOp > 0.001) {
        val joy = Path().apply {
            moveTo(-9.5f, -2.5f); quadraticTo(-6.5f, -6.5f, -3.5f, -2.5f)
            moveTo(3.5f, -2.5f); quadraticTo(6.5f, -6.5f, 9.5f, -2.5f)
        }
        drawPath(joy, s.mascotInk.copy(alpha = f.joyOp.toFloat()), style = Stroke(2.3f, cap = StrokeCap.Round))
    }

    // Worried brows
    if (f.browOp > 0.001) {
        val c = s.mascotInk.copy(alpha = f.browOp.toFloat())
        drawLine(c, Offset(-9.5f, -8f), Offset(-4f, -10.3f), 1.9f, StrokeCap.Round)
        drawLine(c, Offset(4f, -10.3f), Offset(9.5f, -8f), 1.9f, StrokeCap.Round)
    }

    // Mouth (quad curve, morphs between moods)
    if (f.mouthOp > 0.001) {
        val m = f.mouth
        val mouth = Path().apply {
            moveTo(m.x0.toFloat(), m.y0.toFloat())
            quadraticTo(m.cx.toFloat(), m.cy.toFloat(), m.x1.toFloat(), m.y1.toFloat())
        }
        drawPath(mouth, s.mascotInk.copy(alpha = f.mouthOp.toFloat()), style = Stroke(2.3f, cap = StrokeCap.Round))
    }

    // Shock "O"
    if (f.shockOp > 0.001) {
        drawOval(
            color = s.mascotInk.copy(alpha = f.shockOp.toFloat()),
            topLeft = Offset(-3.1f, 3.5f),
            size = Size(6.2f, 8f),
        )
    }

    // Sweat drop — the prototype's relative `q` path, resolved to absolute.
    if (f.sweatOp > 0.001) {
        val drop = Path().apply {
            moveTo(16.5f, -13f)
            quadraticTo(19.9f, -8.8f, 16.5f, -6.4f)
            quadraticTo(13.1f, -8.8f, 16.5f, -13f)
            close()
        }
        drawPath(drop, s.sweat.copy(alpha = f.sweatOp.toFloat()))
    }
}

private fun DrawScope.drawRoundRect2(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color) {
    val p = Path().apply { addRoundRect(roundRect(x, y, w, h, r)) }
    drawPath(p, color)
}

private fun DrawScope.drawRoundRectStroked(
    x: Float, y: Float, w: Float, h: Float, r: Float, fill: Color, stroke: Color,
) {
    val p = Path().apply { addRoundRect(roundRect(x, y, w, h, r)) }
    drawPath(p, fill)
    drawPath(p, stroke, style = Stroke(1.5f, join = StrokeJoin.Round))
}

private fun roundRect(x: Float, y: Float, w: Float, h: Float, r: Float) =
    androidx.compose.ui.geometry.RoundRect(
        Rect(x, y, x + w, y + h),
        androidx.compose.ui.geometry.CornerRadius(r, r),
    )
