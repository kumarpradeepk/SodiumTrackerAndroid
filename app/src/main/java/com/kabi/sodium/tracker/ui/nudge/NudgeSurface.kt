package com.kabi.sodium.tracker.ui.nudge

import android.content.Context
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.data.Meal
import com.kabi.sodium.tracker.data.Nudge
import com.kabi.sodium.tracker.data.NudgeContext
import com.kabi.sodium.tracker.data.NudgeEngine
import com.kabi.sodium.tracker.data.NudgeSegment
import com.kabi.sodium.tracker.data.NudgeState
import com.kabi.sodium.tracker.data.PinchRepository
import com.kabi.sodium.tracker.ui.LocalPinchPalette
import com.kabi.sodium.tracker.ui.salty.LocalSalty
import com.kabi.sodium.tracker.ui.splash.PinchFigure

/**
 * The in-app re-ask. One composable renders all four of the design's surfaces —
 * they share a body (title, copy, a preview of the notification itself, an
 * accept and a decline) and differ only in how they arrive:
 *
 *   Morning / Streak  full-screen takeover
 *   Lunch             banner dropping from the top
 *   Dinner            centred dialog over a scrim
 *
 * All copy comes from [NudgeEngine.nudge], so every number is the user's own.
 *
 * Mirror of `NudgeSurface.swift`.
 * Spec: Pinch Onboarding + Settings.dc.html — "Re-ask A/B/C/D".
 */
@Composable
fun NudgeSurface(nudge: Nudge, onAccept: () -> Unit, onDismiss: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val enter by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(600, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "nudge enter",
    )

    when (nudge.segment) {
        NudgeSegment.MORNING, NudgeSegment.STREAK -> FullScreenNudge(nudge, enter, onAccept, onDismiss)
        NudgeSegment.LUNCH -> BannerNudge(nudge, enter, onAccept, onDismiss)
        NudgeSegment.DINNER -> DialogNudge(nudge, enter, onAccept, onDismiss)
    }
}

@Composable
private fun FullScreenNudge(nudge: Nudge, enter: Float, onAccept: () -> Unit, onDismiss: () -> Unit) {
    val s = LocalSalty.current
    Column(
        Modifier
            .fillMaxSize()
            .background(s.screenBg)
            .graphicsLayer { alpha = enter }
            .padding(start = 24.dp, end = 24.dp, top = 70.dp, bottom = 34.dp),
    ) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PinchFigure(holdingBell = true, width = 130.dp)
        }
        Text(
            nudge.title, color = s.ink, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.64).sp, lineHeight = 38.sp,
            modifier = Modifier.padding(top = 22.dp),
        )
        Text(
            nudge.body, color = s.ink2, fontSize = 16.5.sp, lineHeight = 25.sp,
            modifier = Modifier.padding(top = 10.dp),
        )
        NotificationPreview(nudge, Modifier.padding(top = 20.dp))
        Spacer(Modifier.weight(1f))
        NudgeActions(nudge, onAccept, onDismiss)
    }
}

@Composable
private fun BannerNudge(nudge: Nudge, enter: Float, onAccept: () -> Unit, onDismiss: () -> Unit) {
    val s = LocalSalty.current
    val p = LocalPinchPalette.current
    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                // bannerIn: translateY(-120%) → 0 with the fade.
                .graphicsLayer {
                    alpha = enter
                    translationY = (enter - 1f) * 220.dp.toPx()
                }
                .clip(RoundedCornerShape(20.dp))
                .background(s.card)
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                PinchFigure(width = 54.dp)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(nudge.title, color = s.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        nudge.body, color = s.ink2, fontSize = 14.sp, lineHeight = 19.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Row(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    nudge.primary, color = p.brand, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null, onClick = onAccept,
                    ),
                )
                Text(
                    nudge.dismiss, color = s.ink3, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null, onClick = onDismiss,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DialogNudge(nudge: Nudge, enter: Float, onAccept: () -> Unit, onDismiss: () -> Unit) {
    val s = LocalSalty.current
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = enter }
            .background(s.scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null, onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                // dialogIn: scale .88 + translateY 14 → identity.
                .graphicsLayer {
                    scaleX = 0.88f + 0.12f * enter
                    scaleY = 0.88f + 0.12f * enter
                    translationY = (1f - enter) * 14.dp.toPx()
                }
                .clip(RoundedCornerShape(26.dp))
                .background(s.screenBg)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PinchFigure(holdingBell = true, width = 104.dp)
            Text(
                nudge.title, color = s.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                nudge.body, color = s.ink2, fontSize = 15.sp, lineHeight = 21.sp,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
            )
            NotificationPreview(nudge, Modifier.padding(top = 16.dp))
            NudgeActions(nudge, onAccept, onDismiss, Modifier.padding(top = 18.dp))
        }
    }
}

/**
 * The mock notification the design shows — Pinch's own row, with the time this
 * user would actually receive it.
 */
@Composable
private fun NotificationPreview(nudge: Nudge, modifier: Modifier = Modifier) {
    val s = LocalSalty.current
    val p = LocalPinchPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(s.card)
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(p.brand),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(10.dp)) {
                drawCircle(androidx.compose.ui.graphics.Color.White, size.minDimension / 2,
                    Offset(size.width / 2, size.height / 2))
            }
        }
        Column(Modifier.padding(start = 10.dp).weight(1f)) {
            Row(Modifier.fillMaxWidth()) {
                Text("Pinch", color = s.ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                Text(nudge.previewTime, color = s.ink3, fontSize = 11.sp)
            }
            Text(
                nudge.previewBody, color = s.ink2, fontSize = 13.5.sp, lineHeight = 18.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun NudgeActions(
    nudge: Nudge,
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalSalty.current
    val p = LocalPinchPalette.current
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(p.brand)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null, onClick = onAccept,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(nudge.primary, color = p.onBrand, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            nudge.caption, color = s.ink3, fontSize = 12.5.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            nudge.dismiss, color = s.ink2, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .padding(top = 14.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null, onClick = onDismiss,
                ),
        )
    }
}

// ---- Host ----------------------------------------------------------------

private const val PREFS = "pinch"
private const val KEY_LAST = "nudgeLastAskDay"
private const val KEY_ROUND = "nudgeRound"
private const val KEY_DECLINES = "nudgeDeclines"
private const val KEY_OPTED_OUT = "nudgeOptedOut"

private fun Context.loadNudgeState(): NudgeState {
    val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val round = prefs.getString(KEY_ROUND, "").orEmpty()
        .split(",").filter { it.isNotBlank() }
        .mapNotNull { runCatching { NudgeSegment.valueOf(it) }.getOrNull() }
    return NudgeState(
        lastAskDay = prefs.getLong(KEY_LAST, 0L),
        askedThisRound = round,
        declines = prefs.getInt(KEY_DECLINES, 0),
        optedOut = prefs.getBoolean(KEY_OPTED_OUT, false),
    )
}

private fun Context.saveNudgeState(state: NudgeState) {
    getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putLong(KEY_LAST, state.lastAskDay)
        .putString(KEY_ROUND, state.askedThisRound.joinToString(",") { it.name })
        .putInt(KEY_DECLINES, state.declines)
        .putBoolean(KEY_OPTED_OUT, state.optedOut)
        .apply()
}

/**
 * Asks [NudgeEngine] whether this moment deserves a re-ask, and presents the
 * matching surface if so. Consulted once when Today appears, never mid-session,
 * so a nudge can't interrupt something the user is doing.
 *
 * Mirror of `NudgeHost.swift`.
 */
@Composable
fun NudgeHost(
    repository: PinchRepository,
    onRequestPermission: () -> Unit,
    onRemindersChanged: () -> Unit,
) {
    val appContext = LocalContext.current.applicationContext
    var active by remember { mutableStateOf<Nudge?>(null) }

    fun context(): NudgeContext = NudgeContext(
        goal = repository.goal,
        consumed = repository.totalOn(System.currentTimeMillis()),
        streak = repository.streak(),
        breakfastTime = "8:00 AM",
        lunchTime = "12:30 PM",
        dinnerTime = "6:30 PM",
    )

    LaunchedEffect(Unit) {
        if (!repository.hasOnboarded || active != null) return@LaunchedEffect
        val state = appContext.loadNudgeState()
        val segment = NudgeEngine.segment(
            remindersEnabled = repository.notificationsEnabled,
            state = state,
            context = context(),
        ) ?: return@LaunchedEffect
        appContext.saveNudgeState(NudgeEngine.recordShown(segment, state))
        active = NudgeEngine.nudge(segment, context())
    }

    val nudge = active ?: return
    NudgeSurface(
        nudge = nudge,
        onAccept = {
            repository.updateNotificationsEnabled(true)
            // Switch on the reminder this surface actually promised.
            when (nudge.segment.meal) {
                Meal.BREAKFAST -> repository.updateBreakfastReminder(true)
                Meal.LUNCH -> repository.updateLunchReminder(true)
                else -> repository.updateDinnerReminder(true)
            }
            onRequestPermission()
            onRemindersChanged()
            appContext.saveNudgeState(NudgeEngine.recordAccepted(appContext.loadNudgeState()))
            active = null
        },
        onDismiss = {
            appContext.saveNudgeState(NudgeEngine.recordDeclined(appContext.loadNudgeState()))
            active = null
        },
    )
}
