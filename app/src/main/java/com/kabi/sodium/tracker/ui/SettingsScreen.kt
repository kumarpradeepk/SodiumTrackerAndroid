package com.kabi.sodium.tracker.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kabi.sodium.tracker.MainActivity
import com.kabi.sodium.tracker.billing.BillingManager
import com.kabi.sodium.tracker.data.FatSecretService
import com.kabi.sodium.tracker.data.GoalChoice
import com.kabi.sodium.tracker.data.PalettePick
import com.kabi.sodium.tracker.data.PinchFormat
import com.kabi.sodium.tracker.data.PinchRepository
import com.kabi.sodium.tracker.data.PremiumAccessPolicy
import com.kabi.sodium.tracker.data.PremiumFeature

@Composable
fun SettingsScreen(repository: PinchRepository, billing: BillingManager, ui: UiState) {
    val p = LocalPinchPalette.current
    val context = LocalContext.current
    val activity = LocalActivity.current as? MainActivity
    val remaining = repository.goal - repository.totalOn(System.currentTimeMillis())

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 54.dp, bottom = 150.dp)) {
        SectionKicker("YOUR SETUP")
        Text("Settings", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 30.sp, modifier = Modifier.padding(top = 2.dp))

        PinchCard(Modifier.fillMaxWidth().padding(top = 16.dp).clickable { ui.overlay = PinchOverlay.Paywall }, androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WorkspacePremium, null, tint = p.brand, modifier = Modifier.size(42.dp).background(p.brandSoft, RoundedCornerShape(13.dp)).padding(9.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Pinch Plus", color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        if (billing.isPremium) Text("ON", color = p.onBrand, fontFamily = PinchBodyFont, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp, modifier = Modifier.padding(start = 7.dp).background(p.brand, RoundedCornerShape(50)).padding(horizontal = 7.dp, vertical = 3.dp))
                    }
                    Text(if (billing.isPremium) "Active — thanks for keeping Pinch fed." else "4-week trends, unlimited shelf foods, and export.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 2.dp))
                }
                Text(if (billing.isPremium) "Manage" else "See plans", color = p.brand, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.background(p.brandSoft, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }

        SectionKicker("DAILY SALT BUDGET", Modifier.padding(top = 20.dp, bottom = 8.dp))
        PinchCard(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(PinchFormat.mg(repository.goal), color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp)
                Text("mg / day", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp, bottom = 5.dp))
            }
            PinchSegmented(
                listOf(GoalChoice.AHA to "1,500 strict", GoalChoice.FDA to "2,300 standard", GoalChoice.CUSTOM to "Custom"),
                repository.goalChoice,
                repository::updateGoalChoice,
                Modifier.padding(top = 12.dp),
            )
            if (repository.goalChoice == GoalChoice.CUSTOM) {
                Slider(
                    value = repository.customGoal.toFloat(),
                    onValueChange = { repository.updateCustomGoal(it.toInt()) },
                    valueRange = 500f..4000f,
                    steps = 69,
                    colors = SliderDefaults.colors(thumbColor = p.brand, activeTrackColor = p.brand, inactiveTrackColor = p.sunk),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Text("1,500 mg is the AHA limit for heart & kidney care. Ask your doctor what fits you — Pinch just keeps the count.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 10.dp))
        }

        SectionKicker("APPEARANCE", Modifier.padding(top = 20.dp, bottom = 8.dp))
        PinchCard(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.PaddingValues(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DarkMode, null, tint = p.brand, modifier = Modifier.size(34.dp).background(p.brandSoft, RoundedCornerShape(10.dp)).padding(7.dp))
                Text("Theme", color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
                Spacer(Modifier.weight(1f))
                PinchSegmented(listOf("light" to "Light", "dark" to "Dark"), repository.theme, repository::updateTheme, Modifier.fillMaxWidth(.52f))
            }
            Text("Palette", color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            PinchSegmented(PalettePick.entries.map { it to it.name.lowercase().replaceFirstChar { char -> char.uppercase() } }, repository.palette, repository::updatePalette)
        }

        SectionKicker("PINCH & NUDGES", Modifier.padding(top = 20.dp, bottom = 8.dp))
        PinchCard(Modifier.fillMaxWidth()) {
            SettingsToggle(Icons.Rounded.ChatBubbleOutline, "Pinch’s chatter", "Little encouragements under the ring", repository.chatty, repository::updateChatty)
            SettingsToggle(Icons.Rounded.NotificationsNone, "Meal check-ins", "Choose meal reminders with Plus.", repository.notificationsEnabled) { enabled ->
                if (enabled && !billing.isPremium) { ui.requirePlus(PlusReason.REMINDERS); return@SettingsToggle }
                repository.updateNotificationsEnabled(enabled)
                if (enabled) activity?.requestNotificationPermission()
                activity?.refreshReminders()
            }
            if (repository.notificationsEnabled) {
                ReminderRow("Breakfast", "8:00 AM", repository.breakfastReminder) { if (it && !billing.isPremium) ui.requirePlus(PlusReason.REMINDERS) else { repository.updateBreakfastReminder(it); activity?.refreshReminders() } }
                ReminderRow("Lunch", "12:30 PM", repository.lunchReminder) { if (it && !billing.isPremium) ui.requirePlus(PlusReason.REMINDERS) else { repository.updateLunchReminder(it); activity?.refreshReminders() } }
                ReminderRow("Dinner", "6:30 PM", repository.dinnerReminder) { if (it && !billing.isPremium) ui.requirePlus(PlusReason.REMINDERS) else { repository.updateDinnerReminder(it); activity?.refreshReminders() } }
                Row(Modifier.fillMaxWidth().padding(15.dp).background(p.sunk, RoundedCornerShape(14.dp)).padding(12.dp), verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(28.dp).background(p.brand, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { Text("P", color = p.onBrand, fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold) }
                    Column(Modifier.padding(start = 10.dp)) {
                        Text("PINCH   ·   6:30 PM", color = p.ink2, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                        Text("Dinner check-in — ${PinchFormat.mg(remaining.coerceAtLeast(0))} mg still in the budget. You’ve got this.", color = p.ink2, fontFamily = PinchBodyFont, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }

        SectionKicker("DATA & EXTRAS", Modifier.padding(top = 20.dp, bottom = 8.dp))
        PinchCard(Modifier.fillMaxWidth()) {
            SettingsAction(Icons.Rounded.Star, "Manage food shelf", "Reorder foods or build a favorite meal", null) {
                ui.overlay = PinchOverlay.ManageShelf
            }
            SettingsAction(Icons.Rounded.Download, "Export my data", "Every entry, as a CSV", if (!billing.isPremium) "PLUS" else null) {
                if (!PremiumAccessPolicy.allows(PremiumFeature.CSV_EXPORT, billing.isPremium)) ui.requirePlus(PlusReason.EXPORT)
                else shareCsv(context, repository, ui)
            }
            SettingsAction(Icons.Rounded.WorkspacePremium, "Home-screen widget", "A calm glance at today", if (!billing.isPremium) "PLUS" else null) {
                if (!PremiumAccessPolicy.allows(PremiumFeature.WIDGETS, billing.isPremium)) {
                    ui.requirePlus(PlusReason.WIDGET)
                } else {
                    ui.showToast("Widget ready", "Add Pinch from your launcher’s widget picker.")
                }
            }
            SettingsAction(androidx.compose.material.icons.Icons.Rounded.WorkspacePremium, "Rate Pinch", "Open Google Play") {
                val url = android.net.Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, url))
                } catch (_: android.content.ActivityNotFoundException) {
                    ui.showToast("Google Play unavailable", "Open the store to rate Pinch.")
                }
            }
            SettingsAction(Icons.Rounded.PlayArrow, "Replay welcome", "Review the Pinch setup tour") { ui.replayOnboarding = true }
        }

        SectionKicker("ACCOUNT", Modifier.padding(top = 20.dp, bottom = 8.dp))
        PinchCard(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.PaddingValues(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AccountCircle, null, tint = p.brand, modifier = Modifier.size(34.dp).background(p.brandSoft, RoundedCornerShape(10.dp)).padding(6.dp))
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text("User ID", color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(repository.userId, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp)
                }
                Row(Modifier.background(p.sunk, RoundedCornerShape(50)).clickable {
                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Pinch user ID", repository.userId))
                    ui.showToast("User ID copied", "${repository.userId} — handy for support chats.")
                }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ContentCopy, null, tint = p.ink2, modifier = Modifier.size(15.dp))
                    Text("Copy", color = p.ink2, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(start = 5.dp))
                }
            }
        }

        Text("Pinch 1.0, made with a pinch of love", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 22.dp))
        if (FatSecretService.isEnabled) Text("Nutrition search powered by FatSecret", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 10.5.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp))
    }
}

@Composable
private fun SettingsToggle(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPinchPalette.current
    Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = p.brand, modifier = Modifier.size(34.dp).background(p.brandSoft, RoundedCornerShape(10.dp)).padding(7.dp))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(title, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp)
        }
        PinchSwitch(checked, onChange)
    }
}

@Composable
private fun ReminderRow(name: String, time: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPinchPalette.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        Text(time, color = p.ink2, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.background(p.sunk, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp))
        Box(Modifier.padding(start = 8.dp)) { PinchSwitch(checked, onChange) }
    }
}

@Composable
private fun SettingsAction(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, badge: String? = null, onClick: () -> Unit) {
    val p = LocalPinchPalette.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = p.brand, modifier = Modifier.size(34.dp).background(p.brandSoft, RoundedCornerShape(10.dp)).padding(7.dp))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(title, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp)
        }
        badge?.let { Text(it, color = p.brand, fontFamily = PinchBodyFont, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp, modifier = Modifier.background(p.brandSoft, RoundedCornerShape(50)).padding(horizontal = 7.dp, vertical = 3.dp)) }
    }
}

private fun shareCsv(context: Context, repository: PinchRepository, ui: UiState) {
    runCatching {
        val file = repository.exportCsv()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }, "Export Pinch data"))
    }.onFailure { ui.showToast("Export hit a snag", "Could not write the CSV. Try again.") }
}
