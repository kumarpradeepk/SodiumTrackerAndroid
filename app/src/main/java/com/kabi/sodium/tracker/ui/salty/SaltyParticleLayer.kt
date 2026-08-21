package com.kabi.sodium.tracker.ui.salty

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

/**
 * Flying "+N mg" pills and sparkle bursts. Sits above the screen content and
 * below modal sheets, non-interactive — the prototype's `fxEl` layer.
 *
 * Mirror of `SaltyParticleLayer.swift`.
 * Spec: docs/superpowers/specs/2026-08-09-salty-dashboard-design.md §10
 */
@Composable
fun SaltyParticleLayer(engine: SaltyEngine, modifier: Modifier = Modifier) {
    val s = LocalSalty.current
    val density = LocalDensity.current

    // Sparks mutate plain fields; this makes their motion recompose.
    @Suppress("UNUSED_EXPRESSION") engine.particleTick

    Box(modifier.fillMaxSize()) {
        for (p in engine.particles) {
            val u = engine.progress(p)
            if (p.isFly) {
                // The prototype eases the curve with smoothstep.
                val e = (u * u * (3 - 2 * u)).toFloat()
                val i = 1 - e
                val x = i * i * p.source.x + 2 * i * e * p.control.x + e * e * p.target.x
                val y = i * i * p.source.y + 2 * i * e * p.control.y + e * e * p.target.y
                Text(
                    text = p.label.orEmpty(),
                    color = s.blue,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = x
                            translationY = y
                            scaleX = 1 - 0.3f * e
                            scaleY = 1 - 0.3f * e
                            // Holds full opacity, then fades over the last 15%.
                            alpha = if (u > 0.85) ((1 - u) / 0.15).toFloat() else 1f
                        }
                        .background(s.card, RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                )
            } else {
                Text(
                    text = "✦",
                    color = s.sparkleColors[p.colorIndex],
                    fontSize = with(density) { p.size.toSp() },
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = p.position.x
                            translationY = p.position.y
                            rotationZ = p.rotation.toFloat()
                            alpha = max(0.0, 1.0 - u).toFloat()
                        },
                )
            }
        }
    }
}
