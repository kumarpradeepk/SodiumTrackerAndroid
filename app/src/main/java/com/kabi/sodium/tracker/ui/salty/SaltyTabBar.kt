package com.kabi.sodium.tracker.ui.salty

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.data.PinchTab

/**
 * The design's bottom bar: four tabs in a 1fr 1fr 84 1fr 1fr grid around a 66dp
 * FAB that hangs 30dp above the bar. Icons come from the design's 26-unit paths.
 *
 * Mirror of `SaltyTabBar.swift`.
 * Spec: docs/superpowers/specs/2026-08-09-salty-dashboard-design.md §11.1
 */
@Composable
fun SaltyTabBar(
    tab: PinchTab,
    sheetOpen: Boolean,
    onTab: (PinchTab) -> Unit,
    onFab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalSalty.current
    val fabRotation by animateFloatAsState(
        targetValue = if (sheetOpen) 45f else 0f,
        animationSpec = tween(300, easing = CubicBezierEasing(0.3f, 1.5f, 0.4f, 1f)),
        label = "fab plus",
    )

    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(s.tabBarBg),
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(s.tabBarLine))
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                TabItem(PinchTab.TODAY, "Today", tab, onTab)
                TabItem(PinchTab.TRENDS, "Trends", tab, onTab)
                Box(Modifier.width(84.dp), contentAlignment = Alignment.TopCenter) {
                    Fab(rotation = fabRotation, onClick = onFab)
                }
                TabItem(PinchTab.AWARDS, "Awards", tab, onTab)
                TabItem(PinchTab.SETTINGS, "Settings", tab, onTab)
            }
        }
    }
}

@Composable
private fun RowScope.TabItem(
    target: PinchTab,
    label: String,
    current: PinchTab,
    onTab: (PinchTab) -> Unit,
) {
    val s = LocalSalty.current
    val active = current == target
    val color = if (active) s.blue else s.tabInactive
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    // Icon pops 1 → 1.22 → 1 when this tab becomes active.
    val pop = remember { Animatable(1f) }
    LaunchedEffect(active) {
        if (active) {
            pop.animateTo(
                1f,
                keyframes {
                    durationMillis = 320
                    1f at 0
                    1.22f at 150 using CubicBezierEasing(0.3f, 1.5f, 0.4f, 1f)
                    1f at 320
                },
            )
        }
    }

    Column(
        Modifier
            .weight(1f)
            .height(52.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .androidClickable(interaction) { if (!active) onTab(target) }
            .alpha(if (pressed) 0.6f else 1f)
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Canvas(Modifier.size(26.dp).scale(pop.value)) { drawTabIcon(target, color) }
        Text(label, color = color, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Fab(rotation: Float, onClick: () -> Unit) {
    val s = LocalSalty.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = tween(250, easing = CubicBezierEasing(0.3f, 1.6f, 0.4f, 1f)),
        label = "fab press",
    )

    Box(
        Modifier
            .offset(y = (-30).dp)
            .size(66.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(s.blue)
            .androidClickable(interaction, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(26.dp).rotate(rotation)) {
            val k = size.width / 26f
            drawLine(Color.White, Offset(13 * k, 3.5f * k), Offset(13 * k, 22.5f * k), 3.4f * k, StrokeCap.Round)
            drawLine(Color.White, Offset(3.5f * k, 13 * k), Offset(22.5f * k, 13 * k), 3.4f * k, StrokeCap.Round)
        }
    }
}

/** Icons in the design's 26-unit viewBox. */
private fun DrawScope.drawTabIcon(tab: PinchTab, color: Color) {
    val k = size.width / 26f
    when (tab) {
        PinchTab.TODAY -> {
            drawCircle(color, radius = 9 * k, center = Offset(13 * k, 13 * k), style = Stroke(2.2f * k))
            // Filled half-disc: M13 4 A 9 9 0 0 1 13 22 Z
            drawArc(
                color = color,
                startAngle = -90f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(4 * k, 4 * k),
                size = Size(18 * k, 18 * k),
            )
        }
        PinchTab.TRENDS -> {
            fun bar(x: Float, y: Float, h: Float) = drawRoundRect(
                color = color,
                topLeft = Offset(x * k, y * k),
                size = Size(4 * k, h * k),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2 * k, 2 * k),
            )
            bar(5f, 13f, 8f); bar(11f, 8f, 13f); bar(17f, 4f, 17f)
        }
        PinchTab.AWARDS -> {
            drawCircle(color, radius = 6 * k, center = Offset(13 * k, 10 * k), style = Stroke(2.2f * k))
            val ribbon = Path().apply {
                moveTo(9.5f * k, 15 * k); lineTo(7.5f * k, 22 * k)
                lineTo(13 * k, 19.2f * k); lineTo(18.5f * k, 22 * k); lineTo(16.5f * k, 15 * k)
            }
            drawPath(ribbon, color, style = Stroke(2.2f * k, join = StrokeJoin.Round))
        }
        PinchTab.SETTINGS -> {
            drawLine(color, Offset(4 * k, 9 * k), Offset(22 * k, 9 * k), 2.2f * k, StrokeCap.Round)
            drawLine(color, Offset(4 * k, 18 * k), Offset(22 * k, 18 * k), 2.2f * k, StrokeCap.Round)
            drawCircle(color, 3.4f * k, Offset(16 * k, 9 * k))
            drawCircle(color, 3.4f * k, Offset(9 * k, 18 * k))
        }
    }
}

/** Clickable without the material ripple, matching the design's flat press. */
private fun Modifier.androidClickable(
    interaction: MutableInteractionSource,
    onClick: () -> Unit,
): Modifier = this.clickable(
    interactionSource = interaction,
    indication = null,
    onClick = onClick,
)
