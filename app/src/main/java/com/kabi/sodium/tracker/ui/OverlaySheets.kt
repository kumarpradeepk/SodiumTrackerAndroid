package com.kabi.sodium.tracker.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.border
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.kabi.sodium.tracker.billing.PlanOffer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.MainActivity
import com.kabi.sodium.tracker.billing.BillingManager
import com.kabi.sodium.tracker.data.PlusPlan
import com.kabi.sodium.tracker.data.PinchFormat
import com.kabi.sodium.tracker.data.PinchRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarSheet(repository: PinchRepository, ui: UiState) {
    val p = LocalPinchPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val calendar = Calendar.getInstance()
    val monthName = SimpleDateFormat("MMMM yyyy", Locale.US).format(Date(calendar.timeInMillis))
    val days = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    calendar.set(Calendar.DAY_OF_MONTH, 1)
    val leading = calendar.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    val cells = List<Long?>(leading) { null } + (1..days).map { day -> (calendar.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }.timeInMillis }

    ModalBottomSheet(onDismissRequest = { ui.overlay = null }, sheetState = sheetState, containerColor = p.card, contentColor = p.ink, scrimColor = p.scrim) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 30.dp)) {
            SheetHeader("Jump to a day") { ui.overlay = null }
            Text(monthName, color = p.ink2, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, bottom = 12.dp))
            Row(Modifier.fillMaxWidth()) { listOf("S", "M", "T", "W", "T", "F", "S").forEach { Text(it, color = p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth().padding(top = 7.dp)) {
                    week.forEach { time ->
                        if (time == null) Spacer(Modifier.weight(1f).height(44.dp)) else {
                            val offset = PinchFormat.dayDifference(time, System.currentTimeMillis())
                            val selectable = offset in -13..0 && time >= repository.trackedStart
                            val total = repository.totalOn(time)
                            Column(
                                Modifier.weight(1f).height(44.dp).clickable(enabled = selectable) {
                                    ui.selectedOffset = offset
                                    ui.overlay = null
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(Calendar.getInstance().apply { timeInMillis = time }.get(Calendar.DAY_OF_MONTH).toString(), color = if (selectable) p.ink2 else p.ink3.copy(alpha = .35f), fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Box(Modifier.padding(top = 4.dp).size(6.dp).background(if (!selectable) p.grain.copy(alpha = .35f) else if (total == 0) p.grain else if (total > repository.goal) p.coral else p.brand, CircleShape))
                            }
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Text("Pinch keeps the most recent 14 days close at hand.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NudgesSheet(repository: PinchRepository, ui: UiState, isPremium: Boolean) {
    val p = LocalPinchPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val activity = LocalActivity.current as? MainActivity
    val remaining = repository.goal - repository.totalOn(System.currentTimeMillis())

    ModalBottomSheet(onDismissRequest = { ui.overlay = null }, sheetState = sheetState, containerColor = p.card, contentColor = p.ink, scrimColor = p.scrim) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp)) {
            SheetHeader("Pinch & nudges") { ui.overlay = null }
            Text("Gentle reminders. Never guilt.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.5.sp)
            if (!repository.notificationsEnabled) {
                Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.NotificationsOff, null, tint = p.ink3, modifier = Modifier.size(44.dp).background(p.sunk, CircleShape).padding(10.dp))
                    Text("Meal check-ins are off", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(top = 12.dp))
                    Text("Turn them on for quiet reminders at breakfast, lunch, and dinner.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.5.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 5.dp))
                    PinchPrimaryButton(if (isPremium) "Turn on check-ins" else "Unlock reminders with Plus", {
                        if (!isPremium) { ui.requirePlus(PlusReason.REMINDERS); return@PinchPrimaryButton }
                        repository.updateNotificationsEnabled(true)
                        activity?.requestNotificationPermission()
                        activity?.refreshReminders()
                    }, Modifier.padding(top = 16.dp), height = 48.dp)
                }
            } else {
                SectionKicker("TODAY’S CHECK-INS", Modifier.padding(top = 18.dp, bottom = 8.dp))
                PinchCard(Modifier.fillMaxWidth()) {
                    NudgeRow("Breakfast", "8:00 AM", repository.breakfastReminder) { if (it && !isPremium) ui.requirePlus(PlusReason.REMINDERS) else { repository.updateBreakfastReminder(it); activity?.refreshReminders() } }
                    NudgeRow("Lunch", "12:30 PM", repository.lunchReminder) { if (it && !isPremium) ui.requirePlus(PlusReason.REMINDERS) else { repository.updateLunchReminder(it); activity?.refreshReminders() } }
                    NudgeRow("Dinner", "6:30 PM", repository.dinnerReminder) { if (it && !isPremium) ui.requirePlus(PlusReason.REMINDERS) else { repository.updateDinnerReminder(it); activity?.refreshReminders() } }
                }
                SectionKicker("RECENT", Modifier.padding(top = 18.dp, bottom = 8.dp))
                PinchCard(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.PaddingValues(15.dp)) {
                    Text("Dinner check-in", color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text("${PinchFormat.mg(remaining.coerceAtLeast(0))} mg still in the budget. You’ve got this.", color = p.ink2, fontFamily = PinchBodyFont, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 4.dp))
                }
                PinchCard(Modifier.fillMaxWidth().padding(top = 10.dp), androidx.compose.foundation.layout.PaddingValues(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = p.amber, modifier = Modifier.size(28.dp).background(p.amberSoft, RoundedCornerShape(9.dp)).padding(5.dp))
                        Column(Modifier.padding(start = 10.dp)) {
                            Text("Streak check", color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text("${repository.streak()} days on the books. Quiet consistency counts.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NudgeRow(name: String, time: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPinchPalette.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Text(time, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.sp)
        }
        PinchSwitch(checked, onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallSheet(billing: BillingManager, ui: UiState, introduction: String? = null, reason: PlusReason? = null) {
    fun dismiss() {
        if (reason != null) ui.plusReason = null else ui.overlay = null
    }
    val p = LocalPinchPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val activity = LocalActivity.current as? MainActivity
    androidx.compose.runtime.LaunchedEffect(billing) {
        if (!billing.isPremium) {
            billing.reloadPlans()
            kotlinx.coroutines.delay(1800)
            if (!billing.isPremium && billing.availableOffers().isEmpty()) billing.reloadPlans()
        }
    }
    val offers = remember(billing) { androidx.compose.runtime.derivedStateOf { billing.availableOffers() } }.value
    var selectedPlan by remember { mutableStateOf(PlusPlan.YEARLY) }
    val selected = offers.find { it.plan == selectedPlan } ?: offers.firstOrNull()
    androidx.compose.runtime.LaunchedEffect(billing.isPremium, introduction) {
        if (billing.isPremium && (introduction != null || reason != null)) dismiss()
    }

    ModalBottomSheet(onDismissRequest = { dismiss() }, sheetState = sheetState, containerColor = p.card, contentColor = p.ink, scrimColor = p.scrim) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (introduction != null) {
                    androidx.compose.material3.TextButton(onClick = { dismiss() }) {
                        Text("Continue free", color = p.brand)
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { dismiss() }, modifier = Modifier.background(p.chip, CircleShape)) { Icon(Icons.Rounded.Close, PinchLocalization.resolve("Close"), tint = p.ink2) }
            }
            Icon(Icons.Rounded.WorkspacePremium, null, tint = p.brand, modifier = Modifier.size(68.dp).background(p.brandSoft, RoundedCornerShape(22.dp)).padding(14.dp))
            Text(if (billing.isPremium) "Pinch Plus is active" else reason?.title ?: "A little more Pinch", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp))
            Text(if (billing.isPremium) "Your four-week view, unlimited shelf, and export are ready." else reason?.detail ?: "Log one food per day free. Plus adds unlimited logging, food search and meal reminders.", color = p.ink2, fontFamily = PinchBodyFont, fontSize = 13.5.sp, lineHeight = 19.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 7.dp))

            if (introduction != null) Text(introduction, color = p.ink, textAlign = TextAlign.Center)
            if (!billing.isPremium) {
                Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    offers.forEach { offer ->
                        PlanCard(offer, selected == offer, !billing.isPurchasing) { selectedPlan = offer.plan }
                    }
                    if (offers.any { it.savings != null }) {
                        Text("Savings compare one year with 52 weekly payments at regular prices.", color = p.ink2, fontSize = 12.sp)
                    }
                    if (offers.isEmpty() && billing.loadingPlans) {
                        Text("Checking Google Play for plans…", color = p.ink2)
                    } else if (offers.isEmpty()) {
                        androidx.compose.material3.TextButton(onClick = billing::reloadPlans) { Text("Reload plans") }
                    }
                }
                billing.errorMessage?.let { Text(it, color = p.coral, fontFamily = PinchBodyFont, fontSize = 11.5.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp)) }
                selected?.let { offer ->
                    val renewal = if (offer.threeDayTrial) "After 3 days, renews at " else "Renews at "
                    Text(renewal + offer.price + " until canceled.", color = p.ink2, fontSize = 13.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
                }
                PinchPrimaryButton(
                    when {
                        billing.isPurchasing -> "Opening Google Play…"
                        billing.loadingPlans -> "Loading plans…"
                        selected == null -> "Plans unavailable"
                        selected?.threeDayTrial == true -> "Start 3 free days"
                        else -> "Subscribe for ${selected?.price}"
                    },
                    { selected?.let { offer -> activity?.let { billing.purchase(it, offer) } } },
                    Modifier.padding(top = 16.dp),
                    enabled = activity != null && !billing.loadingPlans && !billing.isPurchasing && selected != null,
                )
                Row(Modifier.padding(top = 14.dp).clickable { billing.refresh(userRequested = true) }, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Restore, null, tint = p.brand, modifier = Modifier.size(17.dp))
                    Text("Restore purchases", color = p.brand, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.padding(start = 6.dp))
                }
            } else {
                PinchPrimaryButton("Manage subscription", {
                    val url = "https://play.google.com/store/account/subscriptions?sku=${BillingManager.PLUS_PRODUCT_ID}&package=${context.packageName}"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }, Modifier.padding(top = 18.dp))
            }

            Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Perk("Unlimited daily entries and meal reminders")
                Perk("Four-week trends and calendar")
                Perk("FatSecret food search and logging")
                Perk("Unlimited custom shelf foods")
                Perk("CSV export for every logged entry")
                Perk("Sodium widget for your home screen")
            }

            Text("Cancel anytime in Google Play subscriptions.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 10.5.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp))
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("Google Play terms", color = p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, modifier = Modifier.clickable { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/about/play-terms/"))) })
                Text("Manage plans", color = p.ink3, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, modifier = Modifier.clickable { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions"))) })
            }
        }
    }
}

@Composable
private fun Perk(text: String) {
    val p = LocalPinchPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Check, null, tint = p.onBrand, modifier = Modifier.size(22.dp).background(p.brand, CircleShape).padding(4.dp))
        Text(text, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
private fun PlanCard(offer: PlanOffer, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalPinchPalette.current
    val shape = RoundedCornerShape(18.dp)
    val marker by animateColorAsState(if (selected) p.brand else p.sunk, tween(220), label = "plan marker")
    Row(Modifier.fillMaxWidth().background(if (selected) p.brandSoft else p.card, shape)
        .border(if (selected) 2.dp else 1.dp, if (selected) p.brand else p.ink3, shape)
        .selectable(selected = selected, enabled = enabled, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick)
        .padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(21.dp).background(marker, CircleShape).border(1.dp, if (selected) p.brand else p.ink2, CircleShape), contentAlignment = Alignment.Center) {
            if (selected) Icon(Icons.Rounded.Check, null, tint = p.onBrand, modifier = Modifier.size(15.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (offer.plan == PlusPlan.YEARLY) "Annual Plan" else "Weekly Plan",
                    color = p.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                offer.savings?.let {
                    Text("Save $it%", color = p.onBrand, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(p.brand, RoundedCornerShape(12.dp)).padding(horizontal = 9.dp, vertical = 4.dp))
                }
            }
            Text(offer.price + (offer.equivalent?.let { " $it" } ?: ""), color = p.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp)
            Text(offer.terms, color = if (offer.threeDayTrial) p.brand else p.ink2, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}
