package com.kabi.sodium.tracker.ui.salty

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.data.PinchFormat

/**
 * The FAB's QUICK ADD sheet: three shortcut rows that spring up from the FAB.
 * A fourth row reaches the full log sheet, which the design's FAB no longer
 * opens (spec §15.2).
 *
 * Mirror of `QuickAddSheet.swift`.
 * Spec: docs/superpowers/specs/2026-08-09-salty-dashboard-design.md §11.2
 */
@Composable
fun QuickAddSheet(
    items: List<QuickAddItem>,
    onPick: (QuickAddItem, Offset) -> Unit,
    onFullLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalSalty.current

    // fillMaxWidth + padding gives the column a *definite* width, so the rows'
    // fillMaxWidth expands to the sheet rather than collapsing to the widest
    // label. widthIn keeps it from stretching edge-to-edge on tablets.
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .widthIn(max = 320.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "QUICK ADD",
            // On the scrim, not on the screen — ink3 disappears into it.
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(bottom = 2.dp),
        )

        items.forEach { item ->
            var center = Offset.Zero
            SheetRow(
                onClick = { onPick(item, center) },
                modifier = Modifier.onGloballyPositioned { c ->
                    val p = c.positionInRoot()
                    center = Offset(p.x + c.size.width / 2f, p.y + c.size.height / 2f)
                },
            ) {
                Text(item.name, color = s.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Box(Modifier.weight(1f))
                Text(
                    "+${PinchFormat.mg(item.mg)} mg",
                    color = s.blue, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        // Extension: keeps search / scanner / custom foods reachable.
        SheetRow(onClick = onFullLog) {
            Text("Log a food…", color = s.blue, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Box(Modifier.weight(1f))
            Text("+", color = s.blue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** One sheet row: opaque card, comfortable hit area, springy press. */
@Composable
private fun SheetRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val s = LocalSalty.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(150, easing = CubicBezierEasing(0.3f, 1.5f, 0.4f, 1f)),
        label = "sheet row press",
    )

    Row(
        modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(s.card)
            .border(1.dp, s.ink.copy(alpha = if (s.isDark) 0.14f else 0.05f), RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        content = content,
    )
}
