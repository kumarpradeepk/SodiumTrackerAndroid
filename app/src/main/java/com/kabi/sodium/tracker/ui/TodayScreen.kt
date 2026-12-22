package com.kabi.sodium.tracker.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.data.FoodCatalog
import com.kabi.sodium.tracker.data.FoodItem
import com.kabi.sodium.tracker.data.Meal
import com.kabi.sodium.tracker.data.Mood
import com.kabi.sodium.tracker.data.PinchFormat
import com.kabi.sodium.tracker.data.PinchRepository
import com.kabi.sodium.tracker.data.ResolvedEntry
import com.kabi.sodium.tracker.data.toastLine

@Composable
fun TodayScreen(repository: PinchRepository, ui: UiState, isPremium: Boolean) {
    val p = LocalPinchPalette.current
    val day = ui.selectedDay()
    val rows = repository.entriesOn(day)
    val consumed = rows.sumOf { it.totalMg }
    val goal = repository.goal
    val percent = if (goal > 0) consumed.toDouble() / goal * 100 else 0.0
    val remaining = goal - consumed
    val mood = Mood.fromPercent(percent)
    val isToday = ui.selectedOffset == 0

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 48.dp, bottom = 150.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (ui.selectedOffset > -13) ui.selectedOffset-- }, enabled = ui.selectedOffset > -13) {
                Icon(Icons.Rounded.ChevronLeft, PinchLocalization.resolve("Previous day"), tint = if (ui.selectedOffset > -13) p.ink2 else p.ink3.copy(alpha = .3f))
            }
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).clickable { ui.overlay = PinchOverlay.Calendar }.padding(horizontal = 3.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.CalendarMonth, null, tint = p.ink3, modifier = Modifier.size(14.dp))
                Text(PinchFormat.kicker(day), color = p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.2.sp, modifier = Modifier.padding(start = 5.dp))
            }
            IconButton(onClick = { if (ui.selectedOffset < 0) ui.selectedOffset++ }, enabled = ui.selectedOffset < 0) {
                Icon(Icons.Rounded.ChevronRight, PinchLocalization.resolve("Next day"), tint = if (ui.selectedOffset < 0) p.ink2 else p.ink3.copy(alpha = .3f))
            }
            Spacer(Modifier.weight(1f))
            Box {
                IconButton(onClick = { ui.overlay = PinchOverlay.Nudges }, modifier = Modifier.size(36.dp).background(p.chip, CircleShape)) {
                    Icon(Icons.Rounded.NotificationsNone, PinchLocalization.resolve("Nudges"), tint = p.ink2, modifier = Modifier.size(19.dp))
                }
                if (repository.notificationsEnabled) Box(Modifier.align(Alignment.TopEnd).size(8.dp).background(p.coral, CircleShape))
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.Top) {
            AnimatedContent(targetState = PinchFormat.dayTitle(day), transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 3 }) togetherWith
                    (fadeOut(tween(130)) + slideOutVertically(tween(180)) { -it / 3 })
            }, label = "day title") { title ->
                Text(title, color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 30.sp)
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.background(p.amberSoft, RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Star, null, tint = p.amber, modifier = Modifier.size(14.dp))
                Text("${repository.streak()}-day streak", color = p.amber, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(start = 5.dp))
            }
        }

        Box(Modifier.fillMaxWidth().height(270.dp).padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
            ProgressRing(consumed, goal, Modifier.size(250.dp))
            Column(Modifier.padding(top = 59.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(targetState = consumed, transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(spring(stiffness = 480f, dampingRatio = .68f), initialScale = .84f)) togetherWith fadeOut(tween(130))
                }, label = "consumed sodium") { amount ->
                    Text(PinchFormat.mg(amount), color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 46.sp)
                }
                Text(
                    "of ${PinchFormat.mg(goal)} mg",
                    color = p.ink2,
                    fontFamily = PinchBodyFont,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { ui.tab = com.kabi.sodium.tracker.data.PinchTab.SETTINGS },
                )
                Text(
                    if (remaining >= 0) "${PinchFormat.mg(remaining)} mg left" else "over by ${PinchFormat.mg(-remaining)} mg",
                    color = p.remaining(remaining, percent),
                    fontFamily = PinchBodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(top = 7.dp).background(p.chip, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            PinchMascot(mood, Modifier.align(Alignment.BottomCenter).size(104.dp))
        }

        if (repository.chatty) {
            val line = if (isToday) mood.line else Mood.pastLine(rows.isEmpty(), remaining < 0)
            AnimatedContent(targetState = line, transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) }, label = "Pinch message", modifier = Modifier.align(Alignment.CenterHorizontally)) { message ->
                Text(
                    message,
                    color = p.ink2,
                    fontFamily = PinchBodyFont,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 12.dp).background(p.card, RoundedCornerShape(14.dp))
                        .padding(horizontal = 15.dp, vertical = 10.dp),
                )
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(if (remaining >= 0) PinchFormat.mg(remaining) else "−${PinchFormat.mg(-remaining)}", if (remaining >= 0) if (isToday) "mg left today" else "mg was left over" else "mg over budget", p.remaining(remaining, percent))
            StatCard(repository.weekStats().let { "${it.underCount} of ${it.loggedDayCount}" }, "logged days under budget")
        }

        SectionKicker("USUAL SUSPECTS", Modifier.padding(top = 22.dp, bottom = 10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FoodCatalog.usualSuspects.mapNotNull(FoodCatalog::builtIn).forEach { food ->
                Row(
                    Modifier.background(p.card, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).clickable { quickAdd(repository, ui, food, day, isPremium) }
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = p.brand, modifier = Modifier.size(18.dp).background(p.brandSoft, CircleShape).padding(3.dp))
                    Text(food.name, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(start = 7.dp))
                    Text(PinchFormat.mg(food.mg), color = p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, modifier = Modifier.padding(start = 7.dp))
                }
            }
        }

        SectionKicker(if (isToday) "LOGGED TODAY" else "LOGGED THIS DAY", Modifier.padding(top = 22.dp, bottom = 10.dp))
        AnimatedContent(targetState = rows.isEmpty(), transitionSpec = {
            (fadeIn(tween(280)) + slideInVertically(tween(320)) { it / 5 }) togetherWith
                (fadeOut(tween(150)) + slideOutVertically(tween(210)) { -it / 5 })
        }, label = "logged foods", modifier = Modifier.fillMaxWidth()) { empty ->
            if (empty) {
                PinchCard(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.PaddingValues(24.dp)) {
                    PinchMascot(Mood.FRESH, Modifier.align(Alignment.CenterHorizontally).size(82.dp))
                    Text("Nothing logged yet", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
                    Text("Every day starts clean. Add a food when you’re ready.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.5.sp, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp))
                    PinchPrimaryButton("Log a food", { ui.overlay = PinchOverlay.Log }, Modifier.padding(top = 16.dp), height = 48.dp)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Meal.entries.forEach { meal ->
                        val mealRows = rows.filter { it.entry.meal == meal }
                        if (mealRows.isNotEmpty()) MealCard(repository, ui, meal, mealRows, isPremium)
                    }
                }
            }
        }
    }
}

private fun quickAdd(repository: PinchRepository, ui: UiState, food: FoodItem, day: Long, isPremium: Boolean) {
    if (!repository.logFood(food, 1.0, Meal.auto(), day, isPremium)) { ui.requirePlus(PlusReason.DAILY); return }
    ui.showToast("${food.name}, ${PinchFormat.mg(food.mg)} mg", toastLine(food.mg))
}

@Composable
private fun MealCard(repository: PinchRepository, ui: UiState, meal: Meal, rows: List<ResolvedEntry>, isPremium: Boolean) {
    val p = LocalPinchPalette.current
    PinchCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(meal.label, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            Text("${PinchFormat.mg(rows.sumOf { it.totalMg })} mg", color = p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
        rows.forEach { resolved ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FoodIconTile(resolved.category)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(resolved.name, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = if (resolved.entry.servings == 1.0) resolved.serving else "${PinchFormat.servings(resolved.entry.servings)} × ${resolved.serving}"
                    Text(sub, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp, maxLines = 1)
                }
                Text(PinchFormat.mg(resolved.totalMg), color = p.tone(resolved.totalMg), fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                IconButton(onClick = {
                    if (!repository.logAgain(resolved, isPremium)) { ui.requirePlus(PlusReason.DAILY); return@IconButton }
                    ui.showToast("${resolved.name} logged again", "Added to today’s ${Meal.auto().label.lowercase()}.")
                }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Replay, PinchLocalization.resolve("Log again"), tint = p.brand, modifier = Modifier.size(17.dp).background(p.brandSoft, CircleShape).padding(2.dp))
                }
                IconButton(onClick = { repository.deleteEntry(resolved.entry.id) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, PinchLocalization.resolve("Remove"), tint = p.ink3, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
