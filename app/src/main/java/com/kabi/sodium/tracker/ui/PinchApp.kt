package com.kabi.sodium.tracker.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.billing.BillingManager
import com.kabi.sodium.tracker.data.FoodCatalog
import com.kabi.sodium.tracker.data.FatSecretService
import com.kabi.sodium.tracker.data.Meal
import com.kabi.sodium.tracker.data.PinchFormat
import com.kabi.sodium.tracker.data.PinchRepository
import com.kabi.sodium.tracker.data.PinchTab
import com.kabi.sodium.tracker.data.PremiumAccessPolicy
import com.kabi.sodium.tracker.data.PremiumFeature
import com.kabi.sodium.tracker.widget.PinchWidgetSnapshot
import com.kabi.sodium.tracker.ui.salty.LocalSalty
import com.kabi.sodium.tracker.ui.salty.QuickAddItem
import com.kabi.sodium.tracker.ui.salty.QuickAddSheet
import com.kabi.sodium.tracker.ui.salty.SaltyEngine
import com.kabi.sodium.tracker.ui.salty.SaltyModel
import com.kabi.sodium.tracker.ui.salty.SaltyMood
import com.kabi.sodium.tracker.ui.salty.SaltyParticleLayer
import com.kabi.sodium.tracker.ui.salty.SaltyReveal
import com.kabi.sodium.tracker.ui.salty.SaltyTabBar
import com.kabi.sodium.tracker.ui.salty.SaltyTodayScreen
import com.kabi.sodium.tracker.ui.salty.applyAdd
import com.kabi.sodium.tracker.ui.splash.SplashScreen
import com.google.android.play.core.review.ReviewManagerFactory
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PinchApp(repository: PinchRepository, billing: BillingManager, openPaywallFromWidget: Boolean = false) {
    val p = LocalPinchPalette.current
    val salty = LocalSalty.current
    val ui = remember { UiState() }
    val engine = remember { SaltyEngine() }
    var splashDone by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val activity = context as? com.kabi.sodium.tracker.MainActivity
    val onboardingVisible = !repository.hasOnboarded || ui.replayOnboarding

    val reviewPrefs = remember(context) {
        context.getSharedPreferences("pinch", android.content.Context.MODE_PRIVATE)
    }
    var previousCount by remember { mutableStateOf(repository.entries.size) }
    var pendingReview by remember { mutableStateOf(reviewPrefs.getBoolean("reviewPending", false)) }

    fun queueReview() {
        if (pendingReview || onboardingVisible) return
        val elapsed = System.currentTimeMillis() - reviewPrefs.getLong("reviewLastAttempt", 0L)
        if (elapsed < 120L * 86_400_000) return
        pendingReview = true
        reviewPrefs.edit().putBoolean("reviewPending", true)
            .putInt("reviewEligible", reviewPrefs.getInt("reviewEligible", 0) + 1).apply()
    }

    LaunchedEffect(ui.overlay) {
        if (ui.overlay != PinchOverlay.Paywall) ui.introOffer = false
    }
    LaunchedEffect(repository.entries.size) {
        val entries = repository.entries
        if (entries.size > previousCount && entries.size >= 3) {
            val first = PinchFormat.startOfDay(entries.first().loggedAt)
            if (entries.any { PinchFormat.startOfDay(it.loggedAt) != first }) queueReview()
        }
        previousCount = entries.size
    }
    LaunchedEffect(ui.weeklyReviewReady) {
        if (ui.weeklyReviewReady) {
            queueReview()
            ui.weeklyReviewReady = false
        }
    }

    val reviewReady = pendingReview && splashDone && !onboardingVisible && ui.tab == PinchTab.TODAY &&
        ui.overlay == null && ui.plusReason == null && !ui.quickAddOpen && ui.toast == null && repository.entries.isNotEmpty()
    LaunchedEffect(reviewReady) {
        if (!reviewReady || activity == null) return@LaunchedEffect
        delay(2000)
        if (!activity.hasWindowFocus()) return@LaunchedEffect
        val manager = ReviewManagerFactory.create(activity)
        val info = suspendCancellableCoroutine<com.google.android.play.core.review.ReviewInfo?> { continuation ->
            manager.requestReviewFlow().addOnCompleteListener { request ->
                continuation.resume(if (request.isSuccessful) request.result else null)
            }
        }
        if (info != null && activity.hasWindowFocus() && !activity.isFinishing) {
            pendingReview = false
            reviewPrefs.edit().putBoolean("reviewPending", false)
                .putInt("reviewAttempts", reviewPrefs.getInt("reviewAttempts", 0) + 1)
                .putLong("reviewLastAttempt", System.currentTimeMillis()).apply()
            manager.launchReviewFlow(activity, info)
        }
    }

    // Keep the OS widget projection current without exposing any widget data
    // until the Store entitlement is active.
    LaunchedEffect(repository.entries.toList(), repository.goal, billing.isPremium) {
        PinchWidgetSnapshot.update(context, repository, billing.isPremium)
    }

    LaunchedEffect(openPaywallFromWidget) {
        if (openPaywallFromWidget) {
            ui.requirePlus(PlusReason.WIDGET)
            activity?.consumeWidgetPaywallRequest()
        }
    }

    BackHandler(enabled = !onboardingVisible && (ui.quickAddOpen || (ui.overlay == null && ui.tab != PinchTab.TODAY))) {
        if (ui.quickAddOpen) ui.quickAddOpen = false else ui.tab = PinchTab.TODAY
    }

    LaunchedEffect(ui.toast) {
        if (ui.toast != null) {
            delay(2800)
            ui.toast = null
        }
    }

    // The engine's frame clock. One loop for the app's lifetime, so returning
    // to the Today tab never restarts the mascot or replays the load-in.
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) engine.advance((now - last) / 1_000_000_000.0)
                last = now
            }
        }
    }

    // Load-in reveals, once per launch (spec §8).
    LaunchedEffect(Unit) {
        if (ui.revealed.isNotEmpty()) return@LaunchedEffect
        var elapsed = 0.0
        for (stage in SaltyReveal.entries.sortedBy { it.delay }) {
            delay(((stage.delay - elapsed) * 1000).toLong())
            elapsed = stage.delay
            ui.revealed.add(stage)
        }
        delay(((1.9 - elapsed) * 1000).toLong())
        engine.wave(1.3)
        engine.flash(SaltyMood.JOY, 1.5)
    }

    // Day switch: slide out, swap, slide back (spec §9.1).
    LaunchedEffect(ui.pendingDaySwitch) {
        val dir = ui.pendingDaySwitch ?: return@LaunchedEffect
        val out = Animatable(0f)
        val outAlpha = Animatable(1f)
        launch { outAlpha.animateTo(0f, tween(260)) { ui.daySlideAlpha = value } }
        out.animateTo(
            -dir * 38f,
            tween(320, easing = CubicBezierEasing(0.22f, 0.9f, 0.3f, 1f)),
        ) { ui.daySlide = value }

        ui.selectedOffset += dir
        engine.settleFraction()

        ui.daySlide = dir * 38f
        val back = Animatable(dir * 38f)
        launch { Animatable(0f).animateTo(1f, tween(260)) { ui.daySlideAlpha = value } }
        back.animateTo(0f, tween(320, easing = CubicBezierEasing(0.22f, 0.9f, 0.3f, 1f))) {
            ui.daySlide = value
        }
        ui.daySlideAlpha = 1f
        ui.daySwitching = false
        ui.pendingDaySwitch = null
    }

    // Matches iOS's material backdrop: the screen itself blurs behind the
    // quick-add sheet. No-ops below API 31, where the deeper scrim carries it.
    val sheetBlur by animateFloatAsState(
        targetValue = if (ui.quickAddOpen) 14f else 0f,
        animationSpec = tween(250),
        label = "sheet backdrop blur",
    )

    Box(Modifier.fillMaxSize().background(salty.screenBg)) {
        AnimatedContent(
            targetState = ui.tab,
            transitionSpec = {
                // Design's tab switch: ±36px slide + fade (spec §9.2).
                val curve = CubicBezierEasing(0.22f, 0.9f, 0.3f, 1f)
                (fadeIn(tween(260)) + slideInHorizontally(tween(320, easing = curve)) { 36 }) togetherWith
                    (fadeOut(tween(150)) + slideOutHorizontally(tween(320, easing = curve)) { -36 })
            },
            label = "main tab",
            modifier = Modifier
                .fillMaxSize()
                .then(if (sheetBlur > 0.1f) Modifier.blur(sheetBlur.dp) else Modifier),
        ) { tab ->
            when (tab) {
                PinchTab.TODAY -> SaltyTodayScreen(repository, ui, engine, billing.isPremium)
                PinchTab.TRENDS -> TrendsScreen(repository, billing, ui)
                PinchTab.AWARDS -> AwardsScreen(repository)
                PinchTab.SETTINGS -> SettingsScreen(repository, billing, ui)
            }
        }

        // Quick-add scrim + sheet. The scrim sits below the tab bar, per the
        // prototype's z-order; the blur is ours — the design's flat 16% navy
        // was too weak once real content sat behind it (spec §15.13).
        if (!onboardingVisible) {
            val sheetProgress by animateFloatAsState(
                targetValue = if (ui.quickAddOpen) 1f else 0f,
                animationSpec = tween(300, easing = CubicBezierEasing(0.3f, 1.5f, 0.4f, 1f)),
                label = "quick add sheet",
            )
            if (sheetProgress > 0.001f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = sheetProgress }
                        .background(salty.scrim)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { ui.quickAddOpen = false },
                )
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 122.dp)
                        .navigationBarsPadding()
                        .graphicsLayer {
                            alpha = sheetProgress
                            translationY = (1f - sheetProgress) * 16.dp.toPx()
                            scaleX = 0.9f + 0.1f * sheetProgress
                            scaleY = 0.9f + 0.1f * sheetProgress
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        },
                ) {
                    QuickAddSheet(
                        items = SaltyModel.quickAdds(repository.entries) { id ->
                            FoodCatalog.builtIn(id)
                                ?: repository.customFoods.firstOrNull { it.id == id }?.asFoodItem()
                        },
                        onPick = { item, source -> quickAdd(repository, ui, engine, item, source, billing.isPremium) },
                        onFullLog = {
                            ui.quickAddOpen = false
                            if (repository.canLog(ui.selectedDay(), billing.isPremium)) ui.overlay = PinchOverlay.Log
                            else ui.requirePlus(PlusReason.DAILY)
                        },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !onboardingVisible,
            enter = fadeIn(tween(220)) + slideInVertically(tween(300)) { it / 3 },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(220)) { it / 3 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            SaltyTabBar(
                tab = ui.tab,
                sheetOpen = ui.quickAddOpen,
                onTab = { ui.tab = it },
                onFab = {
                    if (!ui.quickAddOpen && ui.selectedOffset == 0 && !repository.canLog(PinchFormat.day(0), billing.isPremium)) {
                        ui.requirePlus(PlusReason.DAILY)
                    } else ui.quickAddOpen = !ui.quickAddOpen
                },
            )
        }

        // The design's fx layer: fly pills and sparkles, above the screen but
        // below modal sheets.
        SaltyParticleLayer(engine)

        when (val overlay = ui.overlay) {
            PinchOverlay.Log -> LogSheet(repository, billing, ui)
            is PinchOverlay.Portion -> PortionSheet(repository, billing, ui, overlay)
            is PinchOverlay.QuickLog -> QuickLogSheet(repository, billing, ui, overlay.prefillName)
            PinchOverlay.ManageShelf -> ManageShelfSheet(repository, billing, ui)
            PinchOverlay.CreateFood -> CreateFoodSheet(repository, billing, ui)
            PinchOverlay.Calendar -> {
                if (PremiumAccessPolicy.allows(PremiumFeature.HISTORY_CALENDAR, billing.isPremium)) {
                    CalendarSheet(repository, ui)
                } else {
                    LaunchedEffect(Unit) { ui.overlay = null; ui.requirePlus(PlusReason.CALENDAR) }
                }
            }
            PinchOverlay.Nudges -> NudgesSheet(repository, ui, billing.isPremium)
            PinchOverlay.Paywall -> PaywallSheet(billing, ui,
                if (ui.introOffer) plusRecommendation(repository) else null)
            null -> Unit
        }

        // Keep the previous sheet composed so declining Plus preserves typed food and portions.
        ui.plusReason?.let { reason -> PaywallSheet(billing, ui, reason = reason) }

        AnimatedVisibility(
            visible = ui.toast != null,
            enter = fadeIn(tween(200)) + slideInVertically(spring(stiffness = 500f, dampingRatio = .76f)) { -it / 2 },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { -it / 3 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            ui.toast?.let { toast ->
                PinchCard(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 48.dp),
                    padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 13.dp),
                ) {
                    Text(toast.title, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(toast.subtitle, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = onboardingVisible,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(300)),
        ) {
            OnboardingFlow(repository, ui, billing.isPremium)
        }

        // The launch splash covers everything until its choreography finishes.
        AnimatedVisibility(visible = !splashDone, exit = fadeOut(tween(450))) {
            SplashScreen(onFinish = { splashDone = true })
        }
    }
}

/**
 * Quick-add routes back to Today (and to today's date) before logging, exactly
 * as the prototype does (spec §9).
 */
private fun quickAdd(
    repository: PinchRepository,
    ui: UiState,
    engine: SaltyEngine,
    item: QuickAddItem,
    source: Offset,
    isPremium: Boolean,
) {
    ui.quickAddOpen = false
    val isRemoteFood = item.food?.id?.startsWith(FatSecretService.ID_PREFIX) == true
    if (isRemoteFood && !PremiumAccessPolicy.allows(PremiumFeature.REMOTE_FOOD_LOGGING, isPremium)) {
        ui.requirePlus(PlusReason.SEARCH)
        return
    }
    if (ui.tab != PinchTab.TODAY) ui.tab = PinchTab.TODAY
    if (ui.selectedOffset != 0) {
        ui.selectedOffset = 0
        engine.settleFraction()
    }

    val day = PinchFormat.day(0)
    if (!repository.canLog(day, isPremium)) { ui.requirePlus(PlusReason.DAILY); return }
    val before = repository.goal - repository.totalOn(day)
    engine.spawnFly(source, ui.ringCenter, "+${PinchFormat.mg(item.mg)} mg") {
        applyAdd(repository, ui, engine, item.mg, before, day) {
            val food = item.food
            if (food != null) {
                repository.logFood(food, 1.0, Meal.auto(), day, isPremium)
            } else {
                repository.quickLog(item.name, item.mg, Meal.auto(), day, pin = false, isPremium = isPremium)
            }
        }
    }
}
