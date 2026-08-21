package com.kabi.sodium.tracker.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.data.BadgeState
import com.kabi.sodium.tracker.data.PinchFormat
import com.kabi.sodium.tracker.data.PinchRepository

@Composable
fun AwardsScreen(repository: PinchRepository) {
    val p = LocalPinchPalette.current
    val streak = repository.streak()
    val badges = repository.badges()
    val next = when {
        streak < 3 -> Triple(3, "Hat Trick", 3 - streak)
        streak < 7 -> Triple(7, "Salt Week", 7 - streak)
        streak < 30 -> Triple(30, "Steady Shaker", 30 - streak)
        else -> null
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 54.dp, bottom = 150.dp)) {
        SectionKicker("SMALL WINS")
        Text("Awards", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 30.sp, modifier = Modifier.padding(top = 2.dp))
        Text("Quiet proof that showing up counts.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.5.sp, modifier = Modifier.padding(top = 3.dp))

        PinchCard(Modifier.fillMaxWidth().padding(top = 16.dp), androidx.compose.foundation.layout.PaddingValues(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(64.dp).background(p.amberSoft, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = p.amber, modifier = Modifier.size(34.dp))
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text("$streak", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp)
                    Text("day logging streak", color = p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                (-6..0).forEach { offset ->
                    val day = PinchFormat.day(offset)
                    val logged = repository.entriesOn(day).isNotEmpty()
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(29.dp).background(if (logged) p.brand else p.sunk, CircleShape), contentAlignment = Alignment.Center) {
                            if (logged) Icon(Icons.Rounded.Check, null, tint = p.onBrand, modifier = Modifier.size(16.dp))
                        }
                        Text(PinchFormat.weekday(day).take(1), color = if (offset == 0) p.brand else p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp))
                    }
                }
            }
            if (next != null) {
                Text("${next.third} day${if (next.third == 1) "" else "s"} until ${next.second}", color = p.ink2, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp))
                val progress by animateFloatAsState((streak.toFloat() / next.first).coerceIn(0f, 1f), tween(680), label = "award progress")
                Box(Modifier.fillMaxWidth().padding(top = 7.dp).height(7.dp).background(p.sunk, CircleShape)) {
                    Box(Modifier.fillMaxWidth(progress).height(7.dp).background(p.brand, CircleShape))
                }
            } else {
                Text("Thirty steady days — Pinch is impressed.", color = p.brand, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp))
            }
        }

        SectionKicker("YOUR BADGES", Modifier.padding(top = 22.dp, bottom = 10.dp))
        badges.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { badge -> BadgeCard(badge, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BadgeCard(badge: BadgeState, modifier: Modifier = Modifier) {
    val p = LocalPinchPalette.current
    val earned = badge.earnedDate != null
    PinchCard(modifier.alpha(if (earned) 1f else .62f), androidx.compose.foundation.layout.PaddingValues(15.dp)) {
        Box(
            Modifier.size(54.dp).background(if (earned) p.brandSoft else p.sunk, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(badge.iconText, color = if (earned) p.brand else p.ink3, fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = if (badge.iconText.length > 1) 18.sp else 23.sp)
        }
        Text(badge.name, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.padding(top = 11.dp))
        Text(badge.detail, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 3.dp))
        Text(
            badge.earnedDate?.let { "Earned ${PinchFormat.shortDate(it)}" } ?: badge.progressNote.orEmpty(),
            color = if (earned) p.brand else p.ink3,
            fontFamily = PinchBodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            modifier = Modifier.padding(top = 9.dp),
        )
    }
}
