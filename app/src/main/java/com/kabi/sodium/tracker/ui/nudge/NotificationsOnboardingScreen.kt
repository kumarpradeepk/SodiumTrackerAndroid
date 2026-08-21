package com.kabi.sodium.tracker.ui.nudge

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.data.NudgeContext
import com.kabi.sodium.tracker.data.NudgeEngine
import com.kabi.sodium.tracker.ui.LocalPinchPalette
import com.kabi.sodium.tracker.ui.salty.LocalSalty
import com.kabi.sodium.tracker.ui.splash.Keyframes
import com.kabi.sodium.tracker.ui.splash.PinchFigure
import com.kabi.sodium.tracker.ui.splash.SplashEase
import com.kabi.sodium.tracker.ui.splash.Track

/**
 * The onboarding ask for notification permission. Pinch rings a bell inside two
 * expanding ripples, and two sample rows preview what a real check-in looks like
 * — built from the user's own budget, streak and reminder times, not fixed copy.
 *
 * Declining here isn't the end: `NudgeEngine` picks the re-ask back up later.
 *
 * Mirror of `NotificationsOnboardingScreen.swift`.
 * Spec: Pinch Onboarding + Settings.dc.html — "Onboarding Notifications".
 */
@Composable
fun NotificationsOnboardingScreen(
    context: NudgeContext,
    step: Int,
    totalSteps: Int,
    onBack: () -> Unit,
    onAllow: () -> Unit,
    onLater: () -> Unit,
) {
    val s = LocalSalty.current
    val p = LocalPinchPalette.current

    Column(
        Modifier
            .fillMaxSize()
            .background(s.screenBg)
            .padding(start = 24.dp, end = 24.dp, top = 62.dp, bottom = 30.dp),
    ) {
        // Header: back, progress bar, step counter
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(s.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onBack,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(16.dp)) {
                    val k = size.width / 16f
                    val chevron = Path().apply {
                        moveTo(10 * k, 3 * k); lineTo(5 * k, 8 * k); lineTo(10 * k, 13 * k)
                    }
                    drawPath(chevron, s.ink,
                        style = Stroke(2.2f * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(s.track),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(step.toFloat() / totalSteps)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(p.brand),
                )
            }
            Text(
                "$step OF $totalSteps",
                color = s.ink3, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp, maxLines = 1,
            )
        }

        // Stage: glow + two ripples + bell-ringing Pinch
        Box(
            Modifier.fillMaxWidth().height(230.dp).padding(top = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            var t by remember { mutableDoubleStateOf(0.0) }
            LaunchedEffect(Unit) {
                val t0 = withFrameNanos { it }
                while (true) withFrameNanos { now -> t = (now - t0) / 1_000_000_000.0 }
            }

            Canvas(Modifier.size(210.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to s.blueSoft, 0.68f to Color.Transparent,
                        center = center, radius = size.minDimension / 2,
                    ),
                    radius = size.minDimension / 2,
                )
            }

            // Two ripples on a 5 s cycle, the second a third of a beat behind.
            for (delay in listOf(0.0, 0.35)) {
                val pr = Track(delay, 5.0, SplashEase.EaseOut, repeats = true).progress(t)
                val scale = Keyframes(0.0 to 0.55, 0.5 to 0.55, 1.0 to 1.25)
                    .value(pr, SplashEase.EaseOut)
                val op = Keyframes(0.0 to 0.0, 0.5 to 0.0, 0.62 to 0.55, 1.0 to 0.0)
                    .value(pr, SplashEase.EaseOut)
                Canvas(
                    Modifier.size(150.dp).graphicsLayer {
                        alpha = op.toFloat()
                        scaleX = scale.toFloat(); scaleY = scale.toFloat()
                    },
                ) {
                    drawCircle(p.brand, size.minDimension / 2 - 1f, style = Stroke(2f))
                }
            }

            PinchFigure(holdingBell = true, width = 130.dp)
        }

        Text(
            "A tap on the shoulder, not a siren",
            color = s.ink, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.68).sp, lineHeight = 40.sp,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            "Pinch checks in around meals so dinner doesn't spend what breakfast " +
                "forgot. You stay under budget; he stays quiet the rest of the day.",
            color = s.ink2, fontSize = 17.sp, lineHeight = 25.5.sp,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp),
        )

        Column(
            Modifier.padding(top = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NudgeEngine.previews(context).forEach { preview ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(s.card)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (preview.isStreak) s.amberSoft else s.blueSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (preview.isStreak) {
                            Canvas(Modifier.size(15.dp)) {
                                val k = size.width / 16f
                                val star = Path().apply {
                                    moveTo(8 * k, 0f); lineTo(9.8f * k, 6.2f * k)
                                    lineTo(16 * k, 8 * k); lineTo(9.8f * k, 9.8f * k)
                                    lineTo(8 * k, 16 * k); lineTo(6.2f * k, 9.8f * k)
                                    lineTo(0f, 8 * k); lineTo(6.2f * k, 6.2f * k); close()
                                }
                                drawPath(star, s.star)
                            }
                        } else {
                            Canvas(Modifier.size(11.dp)) {
                                drawCircle(p.brand, size.minDimension / 2, Offset(size.width / 2, size.height / 2))
                            }
                        }
                    }
                    Text(
                        preview.text,
                        color = s.ink2, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                    )
                    Text(
                        preview.time,
                        color = s.ink3, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(p.brand)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onAllow,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text("Let Pinch check in", color = p.onBrand, fontSize = 17.sp,
                fontWeight = FontWeight.Bold)
        }

        Text(
            "Maybe later",
            color = s.ink2, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 16.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onLater,
                ),
        )
    }
}
