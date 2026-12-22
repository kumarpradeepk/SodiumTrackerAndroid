package com.kabi.sodium.tracker.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.billing.BillingManager
import com.kabi.sodium.tracker.data.PinchFormat
import com.kabi.sodium.tracker.data.PinchRepository
import com.kabi.sodium.tracker.data.PinchTab
import com.kabi.sodium.tracker.data.PremiumAccessPolicy
import com.kabi.sodium.tracker.data.PremiumFeature
import com.kabi.sodium.tracker.data.TrendsMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

@Composable
fun TrendsScreen(repository: PinchRepository, billing: BillingManager, ui: UiState) {
    val p = LocalPinchPalette.current
    var requestedMode by remember { mutableStateOf(TrendsMode.WEEK) }
    var weekEndOffset by remember { mutableIntStateOf(0) }
    val shownMode = if (requestedMode == TrendsMode.MONTH && !PremiumAccessPolicy.allows(PremiumFeature.MONTH_TRENDS, billing.isPremium)) TrendsMode.WEEK else requestedMode

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 54.dp, bottom = 150.dp)) {
        SectionKicker("YOUR PATTERN")
        Text("Trends", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 30.sp, modifier = Modifier.padding(top = 2.dp))
        Text("The numbers, with the edges softened.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.5.sp, modifier = Modifier.padding(top = 3.dp))

        PinchSegmented(
            listOf(TrendsMode.WEEK to "Week", TrendsMode.MONTH to if (billing.isPremium) "4 weeks" else "4 weeks (Plus)"),
            shownMode,
            { mode ->
                if (mode == TrendsMode.MONTH && !billing.isPremium) ui.requirePlus(PlusReason.TRENDS)
                else requestedMode = mode
            },
            Modifier.padding(top = 16.dp),
        )

        AnimatedContent(
            targetState = shownMode,
            transitionSpec = {
                (fadeIn(tween(250)) + slideInHorizontally(tween(300)) { it / 5 }) togetherWith
                    (fadeOut(tween(150)) + slideOutHorizontally(tween(220)) { -it / 6 })
            },
            label = "trend range",
        ) { mode ->
            Column {
                if (mode == TrendsMode.WEEK) WeekContent(repository, ui, weekEndOffset) { weekEndOffset = it }
                else MonthContent(repository, ui)
            }
        }
    }
}

@Composable
private fun WeekContent(repository: PinchRepository, ui: UiState, endOffset: Int, setEndOffset: (Int) -> Unit) {
    val p = LocalPinchPalette.current
    val stats = repository.weekStats(endOffset)
    androidx.compose.runtime.LaunchedEffect(endOffset, ui.tab, ui.overlay) {
        if (ui.tab == PinchTab.TRENDS && ui.overlay == null && endOffset < 0 &&
            stats.loggedDayCount >= 2) {
            kotlinx.coroutines.delay(2000)
            ui.weeklyReviewReady = true
        }
    }
    val previous = repository.weekStats(endOffset - 7)
    val maxBar = max(repository.goal * 1.15, stats.dayTotals.maxOrNull()?.toDouble() ?: 1.0)
    val delta = if (previous.average > 0) (((stats.average - previous.average) / previous.average) * 100).toInt() else null

    Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { setEndOffset(endOffset - 7) }) { Icon(Icons.Rounded.ChevronLeft, PinchLocalization.resolve("Previous week"), tint = p.ink2) }
        Text(
            if (endOffset == 0) "This week" else if (endOffset == -7) "Last week" else "Week of ${PinchFormat.shortDate(stats.dayDates.first())}",
            color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { setEndOffset((endOffset + 7).coerceAtMost(0)) }, enabled = endOffset < 0) {
            Icon(Icons.Rounded.ChevronRight, PinchLocalization.resolve("Next week"), tint = if (endOffset < 0) p.ink2 else p.ink3.copy(alpha = .3f))
        }
    }

    PinchCard(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Box(Modifier.fillMaxWidth().height(210.dp)) {
            val goalFraction = (repository.goal / maxBar).toFloat().coerceIn(0f, 1f)
            Canvas(Modifier.fillMaxSize()) {
                val y = size.height - 28.dp.toPx() - (size.height - 45.dp.toPx()) * goalFraction
                drawLine(p.ink3.copy(alpha = .55f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            Row(Modifier.fillMaxSize().padding(top = 8.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                stats.dayTotals.forEachIndexed { index, total ->
                    val live = PinchFormat.dayKey(stats.dayDates[index]) == PinchFormat.dayKey(System.currentTimeMillis())
                    val over = total > repository.goal
                    val targetHeight = ((total / maxBar) * 145).toFloat().coerceAtLeast(if (total > 0) 6f else 2f).dp
                    val height by animateDpAsState(targetHeight, tween(520, delayMillis = index * 38), label = "trend bar")
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (total > 0) PinchFormat.mg(total) else "", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 8.5.sp, maxLines = 1)
                        Box(
                            Modifier.padding(top = 3.dp).fillMaxWidth(.72f).height(height).background(
                                Brush.verticalGradient(
                                    if (live) listOf(if (over) p.coral else p.barNowTop, if (over) p.coral else p.barNowBottom)
                                    else listOf(if (over) p.barOverTop else p.barUnderTop, if (over) p.barOverBottom else p.barUnderBottom),
                                ),
                                RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp),
                            ),
                        )
                        Text(PinchFormat.weekday(stats.dayDates[index]).take(1), color = if (live) p.brand else p.ink3, fontFamily = PinchBodyFont, fontWeight = if (live) FontWeight.Bold else FontWeight.Medium, fontSize = 10.5.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendDot(p.brand, "current")
            LegendDot(p.barUnderBottom, "under budget")
            LegendDot(p.coral, "over budget")
        }
    }

    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard(PinchFormat.mg(stats.average.toInt()), "average mg / day")
        StatCard("${stats.underCount} of ${stats.loggedDayCount}", "logged days under budget")
    }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard(stats.lightestDate?.let(PinchFormat::weekday) ?: "—", "lightest completed day")
        StatCard(delta?.let { if (it > 0) "+$it%" else "$it%" } ?: "—", "vs previous week", if (delta != null && delta > 0) p.coral else p.brand)
    }

    SectionKicker("RECENT DAYS", Modifier.padding(top = 22.dp, bottom = 9.dp))
    PinchCard(Modifier.fillMaxWidth()) {
        (0 downTo -13).forEach { offset ->
            val date = PinchFormat.day(offset)
            val total = repository.totalOn(date)
            Row(
                Modifier.fillMaxWidth().clickable {
                    ui.selectedOffset = offset
                    ui.tab = PinchTab.TODAY
                }.padding(horizontal = 15.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(9.dp).background(if (total == 0) p.grain else if (total > repository.goal) p.coral else p.brand, CircleShape))
                Column(Modifier.weight(1f).padding(start = 11.dp)) {
                    Text(if (offset == 0) "Today" else PinchFormat.weekday(date), color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    Text(PinchFormat.shortDate(date), color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.sp)
                }
                Text(if (total > 0) "${PinchFormat.mg(total)} mg" else "No entries", color = if (total > 0) p.tone(total) else p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Icon(Icons.Rounded.OpenInNew, null, tint = p.ink3, modifier = Modifier.padding(start = 8.dp).size(15.dp))
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val p = LocalPinchPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Text(label, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 9.5.sp, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun MonthContent(repository: PinchRepository, ui: UiState) {
    val p = LocalPinchPalette.current
    val calendar = Calendar.getInstance()
    val monthName = SimpleDateFormat("MMMM yyyy", Locale.US).format(Date(calendar.timeInMillis))
    val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    calendar.set(Calendar.DAY_OF_MONTH, 1)
    val leading = calendar.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    val cells = List(leading) { null } + (1..maxDay).map { day ->
        (calendar.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }.timeInMillis
    }
    val totals = cells.filterNotNull().map(repository::totalOn)
    val tracked = totals.filter { it > 0 }

    Text(monthName, color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 19.sp, modifier = Modifier.padding(top = 18.dp, bottom = 10.dp))
    PinchCard(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(Modifier.fillMaxWidth()) { listOf("S", "M", "T", "W", "T", "F", "S").forEach { Text(it, color = p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                week.forEach { time ->
                    if (time == null) Spacer(Modifier.weight(1f).height(42.dp))
                    else {
                        val total = repository.totalOn(time)
                        Column(
                            Modifier.weight(1f).height(42.dp).clickable {
                                ui.selectedOffset = PinchFormat.dayDifference(time, System.currentTimeMillis()).coerceIn(-13, 0)
                                ui.tab = PinchTab.TODAY
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(Calendar.getInstance().apply { timeInMillis = time }.get(Calendar.DAY_OF_MONTH).toString(), color = p.ink2, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Box(Modifier.padding(top = 4.dp).size(6.dp).background(if (total == 0) p.grain else if (total > repository.goal) p.coral else if (total >= repository.goal * .78) p.amber else p.brand, CircleShape))
                        }
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard(if (tracked.isEmpty()) "—" else PinchFormat.mg(tracked.average().toInt()), "average on logged days")
        StatCard("${totals.count { it in 1..repository.goal }}", "days under budget")
    }
    PinchCard(Modifier.fillMaxWidth().padding(top = 12.dp), androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lock, null, tint = p.brand, modifier = Modifier.size(20.dp))
            Text("Pinch Plus keeps your full four-week pattern visible and exportable.", color = p.ink2, fontFamily = PinchBodyFont, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(start = 10.dp))
        }
    }
}
