package com.kabi.sodium.tracker.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.kabi.sodium.tracker.data.Meal
import com.kabi.sodium.tracker.data.PinchTab
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocalDining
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
import com.kabi.sodium.tracker.data.PinchRepository

private data class OnboardingChoice(val id: String, val title: String, val subtitle: String)

const val ONBOARDING_STEPS = 6

internal fun plusRecommendation(repository: PinchRepository): String = when {
    repository.onboardingWhy == "doctor" -> "Export your daily entries as a CSV for your next appointment."
    repository.onboardingDiet == "work" -> "Search for restaurant foods and save your regular orders."
    repository.onboardingDiet == "good" -> "Save your home recipes to an unlimited custom food shelf."
    repository.onboardingWhy == "bp" -> "Compare four weeks of sodium totals against your daily budget."
    else -> "See which foods and routines shape your month with four-week trends."
}

@Composable
fun OnboardingFlow(repository: PinchRepository, ui: UiState, premium: Boolean) {
    val p = LocalPinchPalette.current
    val activity = LocalActivity.current as? MainActivity
    var step by rememberSaveable(ui.replayOnboarding) { mutableIntStateOf(0) }

    fun finish(offer: Boolean) {
        if (offer && !premium && !repository.hasOnboarded) {
            ui.introOffer = true
            ui.overlay = PinchOverlay.Paywall
        }
        repository.finishOnboarding()
        ui.replayOnboarding = false
        ui.tab = PinchTab.TODAY
        ui.selectedOffset = 0
        activity?.refreshReminders()
    }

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
                    0 -> WelcomeStep(onNext = { step = 1 }, onSkip = { finish(false) })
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
                        onNext = { step = 2 },
                        repository = repository,
                    )
                    2 -> BudgetStep(repository) { step = 3 }
                    3 -> FirstLogStep(repository, premium) { step = 4 }
                    else -> PreviewStep(repository, premium) { finish(true) }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = step > 0,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(120)),
                modifier = Modifier.align(Alignment.TopStart).zIndex(10f),
            ) {
                IconButton(onClick = { step = (step - 1).coerceAtLeast(0) }, modifier = Modifier.padding(start = 10.dp, top = 6.dp).size(48.dp)) {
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
        OnboardingProgress(step, Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp))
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
private fun ChoiceStep(title: String, subtitle: String, choices: List<OnboardingChoice>, selected: String, onSelect: (String) -> Unit, onNext: () -> Unit, repository: PinchRepository) {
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
            Text("Where do you eat most often? (Optional)", color = LocalPinchPalette.current.ink)
            listOf("work" to "Eating out", "mid" to "A mix", "good" to "At home").forEach { (id, label) ->
                val active = repository.onboardingDiet == id
                ChoiceCard(active, { repository.updateOnboardingDiet(if (active) "" else id) }) {
                    Text(label, color = LocalPinchPalette.current.ink)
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
private fun FirstLogStep(repository: PinchRepository, premium: Boolean, onNext: () -> Unit) {
    val p = LocalPinchPalette.current
    var food by rememberSaveable { mutableStateOf("") }
    var sodium by rememberSaveable { mutableStateOf("") }
    val saved = repository.entries.isNotEmpty()
    val mg = sodium.toIntOrNull()?.takeIf { it in 0..100000 }
    val hint = when (repository.onboardingDiet) {
        "work" -> "Use the sodium for your portion from the restaurant menu."
        "good" -> "Enter the sodium for one serving of your recipe."
        else -> "Use sodium in mg for the portion you ate."
    }
    val today = System.currentTimeMillis()
    val remaining = repository.goal - repository.totalOn(today) - if (saved) 0 else mg ?: 0
    StepScaffold(
        if (saved) "Your food log" else "Log your first food",
        if (saved) "Your entries are already saved." else hint,
        if (saved) "Continue" else "Save to Today",
        saved || (food.isNotBlank() && mg != null),
        onNext = {
            if (repository.entries.isEmpty() && mg != null && food.isNotBlank()) {
                repository.quickLog(food, mg, Meal.auto(), System.currentTimeMillis(), false, false)
            }
            onNext()
        },
    ) {
        if (!saved) {
            if (!premium) Text("Your first food each day is free. Plus unlocks unlimited entries.", color = p.ink2)
            OutlinedTextField(food, { food = it }, label = { Text("Food name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(sodium, { sodium = it }, label = { Text("Sodium (mg)") }, singleLine = true,
                isError = sodium.isNotEmpty() && mg == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        }
        Text(if (remaining >= 0) "$remaining mg remaining today" else "${-remaining} mg over budget",
            color = p.brand, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(top = 20.dp))
        if (!saved) TextButton(onClick = onNext) { Text("Log later") }
    }
}

@Composable
private fun PreviewStep(repository: PinchRepository, premium: Boolean, onNext: () -> Unit) {
    val showOffer = !premium && !repository.hasOnboarded
    StepScaffold("Your progress with Plus", plusRecommendation(repository),
        if (showOffer) "See Plus plans" else "Open my tracker", true, onNext) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionKicker("EXAMPLES")
            Benefit(Icons.Rounded.Speed, "Four-week trends", "Daily average by week: 1,900 · 1,850 · 1,720 · 1,800 mg")
            Benefit(Icons.Rounded.Search, "Food search", "Search for tomato soup and adjust the serving.")
            Benefit(Icons.Rounded.LocalDining, "CSV export", "Lunch · Tomato soup · 420 mg")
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
