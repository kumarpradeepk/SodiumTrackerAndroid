package com.kabi.sodium.tracker.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kabi.sodium.tracker.MainActivity
import com.kabi.sodium.tracker.data.GoalChoice
import com.kabi.sodium.tracker.data.Mood
import com.kabi.sodium.tracker.data.PinchFormat
import com.kabi.sodium.tracker.data.NudgeContext
import com.kabi.sodium.tracker.data.PinchRepository
import com.kabi.sodium.tracker.ui.nudge.NotificationsOnboardingScreen

private data class OnboardingChoice(val id: String, val title: String, val subtitle: String)

/** One more than the design's 8 because this flow keeps the fast-logging step. */
const val ONBOARDING_STEPS = 9

@Composable
fun OnboardingFlow(repository: PinchRepository, ui: UiState) {
    val p = LocalPinchPalette.current
    val activity = LocalActivity.current as? MainActivity
    var step by remember(ui.replayOnboarding) { mutableIntStateOf(0) }

    BackHandler(enabled = step > 0 || ui.replayOnboarding) {
        if (step > 0) step-- else ui.replayOnboarding = false
    }

    val touchBlocker = remember { MutableInteractionSource() }
    Column(
        Modifier.fillMaxSize().background(p.bg)
            .clickable(interactionSource = touchBlocker, indication = null) { }
            .statusBarsPadding().navigationBarsPadding(),
    ) {
        Box(Modifier.weight(1f)) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(360)) { it * direction / 3 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(300)) { -it * direction / 4 } + fadeOut(tween(180))) using
                        SizeTransform(clip = false)
                },
                label = "onboarding step",
                modifier = Modifier.fillMaxSize(),
            ) { visibleStep ->
                when (visibleStep) {
                    0 -> WelcomeStep(onNext = { step++ }, onSkip = {
                        if (!repository.hasOnboarded) repository.updateNotificationsEnabled(false)
                        repository.finishOnboarding()
                        ui.replayOnboarding = false
                        activity?.refreshReminders()
                    })
                    1 -> ChoiceStep(
                        title = "Why count sodium?",
                        subtitle = "So Pinch knows how to help — and what to suggest.",
                        choices = listOf(
                            OnboardingChoice("doctor", "Doctor recommended", "A clinician gave me a number"),
                            OnboardingChoice("bp", "Blood pressure", "Keeping BP in a friendly range"),
                            OnboardingChoice("healthy", "Healthy lifestyle", "Just eating smarter"),
                            OnboardingChoice("curious", "Curious", "Exploring what I actually eat"),
                        ),
                        selected = repository.onboardingWhy,
                        onSelect = repository::updateOnboardingWhy,
                        onNext = { step++ },
                    )
                    2 -> ChoiceStep(
                        title = "How’s the plate lately?",
                        subtitle = "No judgment — it just tunes Pinch’s tips.",
                        choices = listOf(
                            OnboardingChoice("work", "Could use some work", "Lots of takeout and quick fixes"),
                            OnboardingChoice("mid", "Somewhere in the middle", "Trying, most days"),
                            OnboardingChoice("good", "Pretty healthy", "Mostly home-cooked"),
                        ),
                        selected = repository.onboardingDiet,
                        onSelect = repository::updateOnboardingDiet,
                        onNext = { step++ },
                    )
                    3 -> BudgetStep(repository) { step++ }
                    4 -> CheckinsStep(repository, activity) { step++ }
                    5 -> LabelStep { step++ }
                    6 -> NotificationsOnboardingScreen(
                        context = NudgeContext(
                            goal = repository.goal,
                            consumed = 0,
                            streak = 0,
                            breakfastTime = "8:00 AM",
                            lunchTime = "12:30 PM",
                            dinnerTime = "6:30 PM",
                        ),
                        step = 7,
                        totalSteps = ONBOARDING_STEPS,
                        onBack = { step-- },
                        onAllow = {
                            repository.updateNotificationsEnabled(true)
                            activity?.requestNotificationPermission()
                            activity?.refreshReminders()
                            step++
                        },
                        onLater = {
                            repository.updateNotificationsEnabled(false)
                            activity?.getSharedPreferences("pinch", Context.MODE_PRIVATE)?.edit()
                                ?.putLong("nudgeLastAskDay", PinchFormat.startOfDay(System.currentTimeMillis()))
                                ?.apply()
                            activity?.refreshReminders()
                            step++
                        },
                    )
                    7 -> FastLoggingStep { step++ }
                    else -> AllSetStep(repository) {
                        repository.finishOnboarding()
                        ui.replayOnboarding = false
                        activity?.refreshReminders()
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = step > 0 && step != 6,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(120)),
                modifier = Modifier.align(Alignment.TopStart).zIndex(10f),
            ) {
                IconButton(onClick = { step-- }, modifier = Modifier.padding(start = 10.dp, top = 6.dp).size(48.dp)) {
                    Box(
                        Modifier.size(40.dp).shadow(2.dp, CircleShape, ambientColor = p.ink.copy(alpha = .04f), spotColor = p.ink.copy(alpha = .07f))
                            .background(p.sunk, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, PinchLocalization.resolve("Back"), tint = p.ink2, modifier = Modifier.size(21.dp))
                    }
                }
            }
        }
        if (step != 6) {
            OnboardingProgress(step, Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp))
        }
    }
}

@Composable
private fun OnboardingProgress(step: Int, modifier: Modifier = Modifier) {
    val p = LocalPinchPalette.current
    Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        repeat(ONBOARDING_STEPS) { index ->
            val active = index == step
            val width by animateDpAsState(if (active) 22.dp else 7.dp, spring(stiffness = 520f, dampingRatio = .78f), label = "progress width")
            val color by androidx.compose.animation.animateColorAsState(if (active) p.brand else p.grain, tween(220), label = "progress color")
            Box(Modifier.padding(horizontal = 3.dp).size(width, 7.dp).background(color, RoundedCornerShape(50)))
        }
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit, onSkip: () -> Unit) {
    val p = LocalPinchPalette.current
    Column(Modifier.fillMaxSize().padding(horizontal = 32.dp).padding(top = 26.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(28.dp))
        PinchMascot(Mood.FRESH, Modifier.size(160.dp))
        Text("Meet Pinch", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, modifier = Modifier.padding(top = 25.dp))
        Text("The kindest way to watch your sodium. One number a day, a friend who keeps count with you.", color = p.ink2, fontFamily = PinchBodyFont, fontSize = 15.sp, lineHeight = 21.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.weight(1f))
        PinchPrimaryButton("Nice to meet you", onNext)
        Text("Skip the tour", color = p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp).clickable(onClick = onSkip))
    }
}

@Composable
private fun ChoiceStep(title: String, subtitle: String, choices: List<OnboardingChoice>, selected: String, onSelect: (String) -> Unit, onNext: () -> Unit) {
    StepScaffold(title, subtitle, "Continue", selected.isNotBlank(), onNext) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            choices.forEach { choice ->
                ChoiceCard(selected == choice.id, { onSelect(choice.id) }) {
                    Column {
                        Text(choice.title, color = LocalPinchPalette.current.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(choice.subtitle, color = LocalPinchPalette.current.ink3, fontFamily = PinchBodyFont, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetStep(repository: PinchRepository, onNext: () -> Unit) {
    val p = LocalPinchPalette.current
    StepScaffold("Set your salt budget", "Milligrams of sodium per day. You can change it anytime.", "Set ${PinchFormat.mg(repository.goal)} mg budget", true, onNext, "Not medical advice. Ask your doctor what’s right for you.") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GoalChoiceCard(GoalChoice.AHA, repository.goalChoice, "Heart & kidney care", "AHA strict — doctor-ordered limits", "1,500") { repository.updateGoalChoice(it) }
            GoalChoiceCard(GoalChoice.FDA, repository.goalChoice, "Standard budget", "FDA guideline for most adults", "2,300") { repository.updateGoalChoice(it) }
            GoalChoiceCard(GoalChoice.CUSTOM, repository.goalChoice, "Custom", "Slide to your prescribed number", PinchFormat.mg(repository.customGoal)) { repository.updateGoalChoice(it) }
            if (repository.goalChoice == GoalChoice.CUSTOM) Slider(
                value = repository.customGoal.toFloat(),
                onValueChange = { repository.updateCustomGoal(it.toInt()) },
                valueRange = 500f..4000f,
                steps = 69,
                colors = SliderDefaults.colors(thumbColor = p.brand, activeTrackColor = p.brand, inactiveTrackColor = p.sunk),
            )
        }
    }
}

@Composable
private fun GoalChoiceCard(choice: GoalChoice, selected: GoalChoice, title: String, subtitle: String, mg: String, onSelect: (GoalChoice) -> Unit) {
    val p = LocalPinchPalette.current
    ChoiceCard(choice == selected, { onSelect(choice) }) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
            Text(subtitle, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp)
        }
        Text("$mg mg", color = p.brand, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun CheckinsStep(repository: PinchRepository, activity: MainActivity?, onNext: () -> Unit) {
    StepScaffold("Gentle check-ins?", "Pinch can wave at mealtimes. Nothing pushy.", "Keep these check-ins", true, onNext) {
        val p = LocalPinchPalette.current
        Column {
            Row(Modifier.fillMaxWidth().background(p.brandSoft, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Meal check-ins", color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("A gentle wave at the times below", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp)
                }
                PinchSwitch(repository.notificationsEnabled) {
                    repository.updateNotificationsEnabled(it)
                    if (it) activity?.requestNotificationPermission()
                }
            }
            AnimatedVisibility(repository.notificationsEnabled, enter = fadeIn(tween(220)), exit = fadeOut(tween(160))) {
                PinchCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    OnboardingReminder("Breakfast", "8:00 AM", repository.breakfastReminder) { repository.updateBreakfastReminder(it) }
                    OnboardingReminder("Lunch", "12:30 PM", repository.lunchReminder) { repository.updateLunchReminder(it) }
                    OnboardingReminder("Dinner", "6:30 PM", repository.dinnerReminder) { repository.updateDinnerReminder(it) }
                }
            }
        }
    }
}

@Composable
private fun OnboardingReminder(name: String, time: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPinchPalette.current
    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(time, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.sp, modifier = Modifier.padding(end = 8.dp))
        PinchSwitch(checked, onChange)
    }
}

@Composable
private fun LabelStep(onNext: () -> Unit) {
    val p = LocalPinchPalette.current
    StepScaffold("Read either label unit", "Pinch stores sodium in milligrams, even when the label gives salt in grams.", "Got it", true, onNext) {
        PinchCard(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.PaddingValues(18.dp)) {
            Icon(Icons.Rounded.Scale, null, tint = p.brand, modifier = Modifier.align(Alignment.CenterHorizontally).size(52.dp).background(p.brandSoft, CircleShape).padding(12.dp))
            Text("1 g salt ≈ 393 mg sodium", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp))
            Text("Choose Sodium mg or Salt g in Quick log and New food. Pinch does the conversion before saving.", color = p.ink2, fontFamily = PinchBodyFont, fontSize = 12.5.sp, lineHeight = 17.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun FastLoggingStep(onNext: () -> Unit) {
    val p = LocalPinchPalette.current
    StepScaffold("Logging stays quick", "Use the path that matches what’s in front of you.", "One more step", true, onNext) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Benefit(Icons.Rounded.Search, "Search the shelf", "Pick a serving and meal")
            Benefit(Icons.Rounded.Add, "Quick log", "Enter the number from a label")
            Benefit(Icons.Rounded.FavoriteBorder, "Pin regulars", "Keep everyday foods one tap away")
        }
    }
}

@Composable
private fun Benefit(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    val p = LocalPinchPalette.current
    PinchCard(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = p.brand, modifier = Modifier.size(38.dp).background(p.brandSoft, RoundedCornerShape(11.dp)).padding(8.dp))
            Column(Modifier.padding(start = 11.dp)) {
                Text(title, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(subtitle, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun AllSetStep(repository: PinchRepository, onFinish: () -> Unit) {
    val p = LocalPinchPalette.current
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(top = 42.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            PinchMascot(Mood.OK, Modifier.size(128.dp))
            Text("You’re all set", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, modifier = Modifier.padding(top = 16.dp))
            Text("A clean page, a clear number, and Pinch beside you.", color = p.ink2, fontFamily = PinchBodyFont, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 7.dp))
            PinchCard(Modifier.fillMaxWidth().padding(top = 20.dp), androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                SummaryRow("Daily budget", "${PinchFormat.mg(repository.goal)} mg")
                SummaryRow("Why", onboardingWhyLabel(repository.onboardingWhy))
                SummaryRow("Check-ins", listOf(repository.breakfastReminder, repository.lunchReminder, repository.dinnerReminder).count { it }.toString())
            }
        }
        PinchPrimaryButton("Start tracking", onFinish, Modifier.padding(top = 16.dp))
    }
}

private fun onboardingWhyLabel(id: String): String = when (id) {
    "doctor" -> "Doctor recommended"
    "bp" -> "Blood pressure"
    "healthy" -> "Healthy lifestyle"
    "curious" -> "Curious"
    else -> "Just keeping count"
}

@Composable
private fun SummaryRow(label: String, value: String) {
    val p = LocalPinchPalette.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(label, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
        Text(value, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
    }
}

@Composable
private fun StepScaffold(
    title: String,
    subtitle: String,
    cta: String,
    enabled: Boolean,
    onNext: () -> Unit,
    footnote: String? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val p = LocalPinchPalette.current
    Column(Modifier.fillMaxSize().padding(horizontal = 26.dp).padding(top = 72.dp, bottom = 8.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(title, color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 29.sp)
            Text(subtitle, color = p.ink2, fontFamily = PinchBodyFont, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 7.dp))
            Column(Modifier.padding(top = 22.dp), content = content)
            Spacer(Modifier.height(20.dp))
        }
        PinchPrimaryButton(cta, onNext, enabled = enabled, modifier = Modifier.padding(top = 12.dp))
        footnote?.let { Text(it, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 10.5.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) }
    }
}
