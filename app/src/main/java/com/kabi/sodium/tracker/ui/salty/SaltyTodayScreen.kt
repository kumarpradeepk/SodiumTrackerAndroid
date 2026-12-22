package com.kabi.sodium.tracker.ui.salty

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.data.FoodCatalog
import com.kabi.sodium.tracker.data.FoodItem
import com.kabi.sodium.tracker.data.Meal
import com.kabi.sodium.tracker.data.PinchFormat
import com.kabi.sodium.tracker.data.PinchRepository
import com.kabi.sodium.tracker.data.PinchTab
import com.kabi.sodium.tracker.data.ResolvedEntry
import com.kabi.sodium.tracker.ui.PinchOverlay
import com.kabi.sodium.tracker.ui.PlusReason
import com.kabi.sodium.tracker.ui.UiState
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The Salty dashboard. Day nav, streak pill, the 316dp ring with Salty riding
 * its tip, the tail-tracking speech bubble, stat cards, FITS / WON'T FIT chips,
 * and the day's log.
 *
 * Per-frame engine values are read only inside the leaf composables at the
 * bottom of this file — reading them here would re-resolve the whole day's log
 * on every frame.
 *
 * Mirror of `SaltyTodayScreen.swift`.
 * Spec: docs/superpowers/specs/2026-08-09-salty-dashboard-design.md §5, §8, §9
 */
@Composable
fun SaltyTodayScreen(repository: PinchRepository, ui: UiState, engine: SaltyEngine, isPremium: Boolean) {
    val s = LocalSalty.current
    val density = LocalDensity.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val ringSize = min(316f, screenWidth.value - 40f).dp

    val day = ui.selectedDay()
    val isToday = ui.selectedOffset == 0
    val goal = repository.goal

    // Resolved once per composition, not per property read.
    val rows = repository.entriesOn(day)
    val consumed = rows.sumOf { it.totalMg }
    val remaining = goal - consumed
    val suspects = remember { FoodCatalog.usualSuspects.mapNotNull(FoodCatalog::builtIn) }
    val fits = SaltyModel.fitCount(suspects, remaining)

    val chipCenters = remember { mutableMapOf<String, Offset>() }

    // Push live data into the engine (spec §7.2, §6).
    LaunchedEffect(consumed, goal, isToday) {
        engine.fracTarget = if (goal > 0) consumed.toDouble() / goal else 0.0
        engine.setRestingMood(SaltyModel.restingMood(remaining, isToday))
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .graphicsLayer {
                translationX = ui.daySlide
                alpha = ui.daySlideAlpha
            }
            .padding(horizontal = 20.dp)
            .padding(top = 6.dp, bottom = 150.dp),
    ) {
        NavRow(ui, repository, engine, isToday)
        Spacer(Modifier.height(12.dp))
        TitleRow(day, repository.streak(), engine)

        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(ringSize), contentAlignment = Alignment.Center) {
            SaltyRingCanvas(engine, ringSize)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.onGloballyPositioned { c ->
                    val p = c.positionInRoot()
                    ui.ringCenter = Offset(p.x + c.size.width / 2f, p.y + c.size.height / 2f)
                },
            ) {
                RingCounter(engine, goal, s.ink)
                Text(
                    "of ${PinchFormat.mg(goal)} mg",
                    color = s.inkCenterSub, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { ui.tab = PinchTab.SETTINGS }
                        .drawDottedUnderline(s.dottedUnderline),
                )
                Text(
                    if (remaining >= 0) "${PinchFormat.mg(remaining)} mg left"
                    else "${PinchFormat.mg(-remaining)} mg over",
                    color = if (remaining >= 0) s.blue else s.amberText,
                    fontSize = 19.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        if (repository.chatty) {
            Spacer(Modifier.height(10.dp))
            SaltyReveal(ui, SaltyReveal.BUBBLE, offsetY = 12f, startScale = 0.94f) {
                Bubble(
                    text = SaltyModel.bubble(consumed, remaining, isToday, rows.isEmpty(), fits),
                    showUndo = isToday && ui.undoStack.isNotEmpty(),
                    engine = engine,
                    ringSize = ringSize,
                    screenWidth = screenWidth,
                    onUndo = { undoLast(repository, ui, engine, rows, remaining, ui.ringCenter) },
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        SaltyReveal(ui, SaltyReveal.CARDS, offsetY = 14f) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SaltyStatCard(
                    PinchFormat.mg(abs(remaining)),
                    if (remaining >= 0) (if (isToday) "mg left today" else "mg left that day")
                    else (if (isToday) "mg over today" else "mg over that day"),
                    if (remaining >= 0) s.blue else s.amberText,
                )
                SaltyStatCard(repository.weekStats().let { "${it.underCount} of ${it.loggedDayCount}" }, "logged days under budget", s.ink)
            }
        }

        Spacer(Modifier.height(24.dp))
        SaltyReveal(ui, SaltyReveal.SECTION_HEADER, offsetY = 14f) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.Bottom) {
                Text(
                    "USUAL SUSPECTS", color = s.ink3, fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = 1.7.sp,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "vs. ${PinchFormat.mg(max(remaining, 0))} mg left",
                    color = s.inkFaint, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        SaltyReveal(ui, SaltyReveal.CHIPS, offsetY = 16f) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .alpha(if (isToday) 1f else 0.45f)
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                suspects.forEach { food ->
                    SaltyChip(
                        food = food,
                        fits = SaltyModel.fits(food.mg, remaining, isToday),
                        enabled = isToday,
                        onPositioned = { chipCenters[food.id] = it },
                        onTap = tap@{
                            if (!repository.canLog(day, isPremium)) {
                                ui.requirePlus(PlusReason.DAILY)
                                return@tap
                            }
                            if (!isPremium && food.id.startsWith(com.kabi.sodium.tracker.data.FatSecretService.ID_PREFIX)) {
                                ui.requirePlus(PlusReason.SEARCH)
                                return@tap
                            }
                            val src = chipCenters[food.id] ?: ui.ringCenter
                            engine.spawnFly(src, ui.ringCenter, "+${PinchFormat.mg(food.mg)} mg") {
                                applyAdd(repository, ui, engine, food.mg, remaining, day) {
                                    repository.logFood(food, 1.0, Meal.auto(), day, isPremium)
                                }
                            }
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        SaltyReveal(ui, SaltyReveal.CHIPS, offsetY = 16f) {
            LoggedSection(repository, ui, rows, isToday)
        }
    }
}

// ---- Sections ------------------------------------------------------------

@Composable
private fun NavRow(ui: UiState, repository: PinchRepository, engine: SaltyEngine, isToday: Boolean) {
    val s = LocalSalty.current
    var bellSwing by remember { mutableStateOf(0) }
    val swing = remember { Animatable(0f) }

    LaunchedEffect(bellSwing) {
        if (bellSwing == 0) return@LaunchedEffect
        swing.animateTo(
            0f,
            keyframes {
                durationMillis = 650
                0f at 0; 16f at 130; -13f at 260; 9f at 390; -6f at 520; 0f at 650
            },
        )
    }

    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        Chevron(leading = true, enabled = ui.selectedOffset > -13) {
            switchDay(ui, engine, -1)
        }
        Text(
            PinchFormat.kicker(ui.selectedDay()),
            color = s.ink, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.9.sp, textAlign = TextAlign.Center, maxLines = 1,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { ui.overlay = PinchOverlay.Calendar },
        )
        Chevron(leading = false, enabled = ui.selectedOffset < 0) {
            switchDay(ui, engine, 1)
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(s.card)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    engine.impulse(hopDv = -90.0)
                    engine.flash(SaltyMood.JOY, 0.9)
                    bellSwing++
                    ui.overlay = PinchOverlay.Nudges
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(20.dp, 22.dp).rotate(swing.value)) {
                val kx = size.width / 20f
                val ky = size.height / 22f
                val bell = Path().apply {
                    moveTo(10 * kx, 1.6f * ky)
                    cubicTo(6.2f * kx, 1.6f * ky, 4.2f * kx, 4.6f * ky, 4.2f * kx, 7.8f * ky)
                    lineTo(4.2f * kx, 11.8f * ky); lineTo(2.6f * kx, 14.8f * ky)
                    lineTo(17.4f * kx, 14.8f * ky); lineTo(15.8f * kx, 11.8f * ky)
                    lineTo(15.8f * kx, 7.8f * ky)
                    cubicTo(15.8f * kx, 4.6f * ky, 13.8f * kx, 1.6f * ky, 10 * kx, 1.6f * ky)
                    close()
                    moveTo(7.8f * kx, 17.8f * ky)
                    cubicTo(8.1f * kx, 19.2f * ky, 9 * kx, 20 * ky, 10 * kx, 20 * ky)
                    cubicTo(11 * kx, 20 * ky, 11.9f * kx, 19.2f * ky, 12.2f * kx, 17.8f * ky)
                }
                drawPath(bell, s.ink, style = Stroke(1.9f * kx, join = StrokeJoin.Round))
            }
            if (repository.notificationsEnabled) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 9.dp, end = 10.dp)
                        .size(9.dp)
                        .background(s.alertRed, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun Chevron(leading: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val s = LocalSalty.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.82f else 1f, tween(150), label = "chevron")

    Box(
        Modifier
            .size(44.dp)
            .alpha(if (enabled) 1f else 0.22f)
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(11.dp, 18.dp)) {
            val kx = size.width / 11f
            val ky = size.height / 18f
            val p = Path().apply {
                if (leading) {
                    moveTo(9.5f * kx, 1.5f * ky); lineTo(2 * kx, 9 * ky); lineTo(9.5f * kx, 16.5f * ky)
                } else {
                    moveTo(1.5f * kx, 1.5f * ky); lineTo(9 * kx, 9 * ky); lineTo(1.5f * kx, 16.5f * ky)
                }
            }
            drawPath(p, s.ink, style = Stroke(3f * kx, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun TitleRow(day: Long, streak: Int, engine: SaltyEngine) {
    val s = LocalSalty.current
    var pop by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (pop) 1.12f else 1f,
        tween(360, easing = CubicBezierEasing(0.3f, 1.6f, 0.4f, 1f)),
        label = "streak pop",
    )
    LaunchedEffect(pop) {
        if (pop) { delay(180); pop = false }
    }
    var center by remember { mutableStateOf(Offset.Zero) }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            PinchFormat.dayTitle(day),
            color = s.ink, fontSize = 45.sp, fontWeight = FontWeight.Black,
            letterSpacing = (-0.9).sp, maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .scale(scale)
                .clip(RoundedCornerShape(999.dp))
                .background(s.amberSoft)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    engine.impulse(hopDv = -170.0)
                    engine.wave(1.0)
                    engine.flash(SaltyMood.JOY, 1.4)
                    engine.burst(center, 10)
                    pop = true
                }
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .onGloballyPositioned { c ->
                    val p = c.positionInRoot()
                    center = Offset(p.x + c.size.width / 2f, p.y + c.size.height / 2f)
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Canvas(Modifier.size(15.dp)) {
                val k = size.width / 16f
                val star = Path().apply {
                    moveTo(8 * k, 0f); lineTo(9.8f * k, 6.2f * k); lineTo(16 * k, 8 * k)
                    lineTo(9.8f * k, 9.8f * k); lineTo(8 * k, 16 * k); lineTo(6.2f * k, 9.8f * k)
                    lineTo(0f, 8 * k); lineTo(6.2f * k, 6.2f * k); close()
                }
                drawPath(star, s.star)
            }
            Text(
                "$streak-day streak",
                color = s.amberStreak, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
            )
        }
    }
}

@Composable
private fun Bubble(
    text: String,
    showUndo: Boolean,
    engine: SaltyEngine,
    ringSize: androidx.compose.ui.unit.Dp,
    screenWidth: androidx.compose.ui.unit.Dp,
    onUndo: () -> Unit,
) {
    val s = LocalSalty.current
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(s.card)
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                color = s.inkBody, fontSize = 16.5.sp, fontWeight = FontWeight.Medium,
                lineHeight = 24.sp, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (showUndo) {
                Text(
                    "Undo",
                    color = s.blue, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onUndo,
                        ),
                )
            }
        }
        BubbleTail(engine, ringSize, screenWidth, s.card)
    }
}

@Composable
private fun RowScope.SaltyStatCard(value: String, caption: String, valueColor: Color) {
    val s = LocalSalty.current
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(s.card)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(value, color = valueColor, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        Text(caption, color = s.ink2, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
    }
}

@Composable
private fun SaltyChip(
    food: FoodItem,
    fits: Boolean,
    enabled: Boolean,
    onPositioned: (Offset) -> Unit,
    onTap: () -> Unit,
) {
    val s = LocalSalty.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.93f else 1f,
        tween(160, easing = CubicBezierEasing(0.3f, 1.5f, 0.4f, 1f)),
        label = "chip press",
    )

    Row(
        Modifier
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .background(s.card)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onTap)
            .padding(start = 12.dp, end = 14.dp, top = 12.dp, bottom = 12.dp)
            .onGloballyPositioned { c ->
                val p = c.positionInRoot()
                onPositioned(Offset(p.x + c.size.width / 2f, p.y + c.size.height / 2f))
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box(Modifier.size(32.dp).background(s.blueSoft, CircleShape), contentAlignment = Alignment.Center) {
            Text("+", color = s.blue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text(food.name, color = s.ink, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(
            PinchFormat.mg(food.mg),
            color = if (fits) s.blue else s.amberText,
            fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold,
        )
        Text(
            if (fits) "FITS" else "WON'T FIT",
            color = if (fits) s.blue else s.amberBadge,
            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp, maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (fits) s.fitsBg else s.amberSoft)
                .padding(horizontal = 9.dp, vertical = 5.dp),
        )
    }
}

/** Logged list — kept from the app; the design has no entry list (spec §15.1). */
@Composable
private fun LoggedSection(
    repository: PinchRepository,
    ui: UiState,
    rows: List<ResolvedEntry>,
    isToday: Boolean,
) {
    val s = LocalSalty.current
    Column(Modifier.fillMaxWidth()) {
        Text(
            if (isToday) "LOGGED TODAY" else "LOGGED THIS DAY",
            color = s.ink3, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.7.sp,
            modifier = Modifier.padding(start = 2.dp, bottom = 12.dp),
        )
        if (rows.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .border(1.dp, s.track, RoundedCornerShape(22.dp))
                    .padding(vertical = 26.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Nothing logged this day", color = s.ink2, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Meal.entries.forEach { meal ->
                    val mealRows = rows.filter { it.entry.meal == meal }
                    if (mealRows.isEmpty()) return@forEach
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(s.card),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp)) {
                            Text(meal.label, color = s.ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.weight(1f))
                            Text(
                                "${PinchFormat.mg(mealRows.sumOf { it.totalMg })} mg",
                                color = s.ink3, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                        mealRows.forEach { resolved ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    resolved.name, color = s.ink, fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold, maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    PinchFormat.mg(resolved.totalMg),
                                    color = s.ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                                )
                                var moveMenu by remember(resolved.entry.id) { mutableStateOf(false) }
                                Box {
                                    androidx.compose.material3.TextButton(onClick = { moveMenu = true }) { Text("Move") }
                                    androidx.compose.material3.DropdownMenu(expanded = moveMenu, onDismissRequest = { moveMenu = false }) {
                                        Meal.entries.filter { it != resolved.entry.meal }.forEach { meal ->
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = { Text(meal.label) },
                                                onClick = { repository.moveEntry(resolved.entry.id, meal); moveMenu = false },
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "×", color = s.ink3, fontSize = 17.sp,
                                    modifier = Modifier
                                        .padding(start = 11.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            ui.undoStack.remove(resolved.entry.id)
                                            repository.deleteEntry(resolved.entry.id)
                                        },
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

// ---- Actions (spec §9) ---------------------------------------------------

/** Shared add path — chips and quick-add both land here. */
fun applyAdd(
    repository: PinchRepository,
    ui: UiState,
    engine: SaltyEngine,
    mg: Int,
    remainingBefore: Int,
    day: Long,
    insert: () -> Boolean,
) {
    val after = remainingBefore - mg
    if (!insert()) { ui.requirePlus(PlusReason.DAILY); return }
    repository.entries.lastOrNull()?.let { ui.undoStack.add(it.id) }

    engine.impulse(pulseDv = 2.4)
    when {
        after < 0 && remainingBefore >= 0 -> {
            engine.flash(SaltyMood.SHOCK, 1.6)
            if (engine.energyFull) engine.impulse(hopDv = -130.0, capDv = -130.0, tiltDv = 200.0)
        }
        after < 0 -> {
            engine.flash(SaltyMood.WORRIED, 1.4)
            if (engine.energyFull) engine.impulse(tiltDv = 160.0)
        }
        else -> {
            engine.flash(SaltyMood.JOY, 1.7)
            engine.impulse(hopDv = if (engine.energyFull) -230.0 else -90.0)
            engine.wave(1.0)
        }
    }
}

private fun undoLast(
    repository: PinchRepository,
    ui: UiState,
    engine: SaltyEngine,
    rows: List<ResolvedEntry>,
    remaining: Int,
    ringCenter: Offset,
) {
    val id = ui.undoStack.removeLastOrNull() ?: return
    val restored = rows.firstOrNull { it.entry.id == id }?.totalMg ?: 0
    repository.deleteEntry(id)

    engine.impulse(hopDv = if (engine.energyFull) -150.0 else -60.0, pulseDv = 1.4)
    val after = remaining + restored
    engine.flash(if (after >= 0) SaltyMood.JOY else SaltyMood.WORRIED, 1.3)
    if (after >= 0) engine.burst(ringCenter, 7)
}

/** Slide the content out, swap the day, slide it back (spec §9.1). */
private fun switchDay(ui: UiState, engine: SaltyEngine, direction: Int) {
    val target = ui.selectedOffset + direction
    if (ui.daySwitching || target < -13 || target > 0) return
    ui.daySwitching = true
    ui.pendingDaySwitch = direction
}

// ---- Per-frame leaf composables ------------------------------------------
//
// These are the only composables that read the engine's 60 Hz state. Keeping
// them separate means a frame tick repaints a number and a 15dp triangle, not
// the whole screen (which would re-resolve the day's log every frame).

/**
 * The counter under the ring. The design ties it to the arc spring, so it
 * counts up as a side-effect of the ring filling rather than its own tween.
 */
@Composable
private fun RingCounter(engine: SaltyEngine, goal: Int, color: Color) {
    Text(
        PinchFormat.mg(engine.shown(goal)),
        color = color, fontSize = 58.sp, fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-1.2).sp, lineHeight = 58.sp,
    )
}

/** The bubble's tail, which tracks the mascot's x position around the ring. */
@Composable
private fun BubbleTail(
    engine: SaltyEngine,
    ringSize: androidx.compose.ui.unit.Dp,
    screenWidth: androidx.compose.ui.unit.Dp,
    color: Color,
) {
    val density = LocalDensity.current
    val scale = ringSize.value / 320f
    val x = min(
        max((screenWidth.value - ringSize.value) / 2 + engine.mascotPoint.x * scale - 20f - 7.5f, 18f),
        screenWidth.value - 73f,
    )
    Box(
        Modifier
            .graphicsLayer {
                translationX = with(density) { x.dp.toPx() }
                translationY = with(density) { (-6).dp.toPx() }
                rotationZ = 45f
            }
            .size(15.dp)
            .background(color, RoundedCornerShape(3.dp)),
    )
}

/** Load-in reveal (spec §8), keyed off shell-scheduled state, not the clock. */
@Composable
private fun SaltyReveal(
    ui: UiState,
    stage: SaltyReveal,
    offsetY: Float,
    startScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val shown = stage in ui.revealed
    val density = LocalDensity.current
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(500), label = "reveal alpha")
    val offset by animateFloatAsState(
        if (shown) 0f else offsetY,
        tween(600, easing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)),
        label = "reveal offset",
    )
    val scale by animateFloatAsState(
        if (shown) 1f else startScale,
        tween(600, easing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)),
        label = "reveal scale",
    )
    Box(
        Modifier.graphicsLayer {
            this.alpha = alpha
            translationY = with(density) { offset.dp.toPx() }
            scaleX = scale
            scaleY = scale
        },
    ) { content() }
}

/** The 2dp dotted rule under "of N mg". */
private fun Modifier.drawDottedUnderline(color: Color) = this.drawBehind {
    drawLine(
        color = color,
        start = Offset(0f, size.height + 3f),
        end = Offset(size.width, size.height + 3f),
        strokeWidth = 2f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 3f), 0f),
    )
}
