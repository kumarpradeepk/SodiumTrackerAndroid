package com.kabi.sodium.tracker.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.kabi.sodium.tracker.data.FoodItem
import com.kabi.sodium.tracker.data.PinchTab
import com.kabi.sodium.tracker.ui.salty.SaltyReveal

sealed interface PinchOverlay {
    data object Log : PinchOverlay
    data class Portion(val food: FoodItem, val returnToLog: Boolean = true) : PinchOverlay
    data class QuickLog(val prefillName: String = "") : PinchOverlay
    data object ManageShelf : PinchOverlay
    data object CreateFood : PinchOverlay
    data object Calendar : PinchOverlay
    data object Nudges : PinchOverlay
    data object Paywall : PinchOverlay
}

data class PinchToast(val title: String, val subtitle: String)

enum class PlusReason(val title: String, val detail: String) {
    DAILY("Log the rest of your day", "Your first food each day is free. Plus adds unlimited entries so you can see how every meal changes your remaining budget."),
    SHELF("Keep more foods on your shelf", "One custom food is free. Save more recipes and portions with Plus so you can reuse them without typing."),
    SEARCH("Find sodium by serving", "Search the nutrition database with Plus. You can still browse the shelf or enter sodium manually."),
    REMINDERS("Remember your meals", "Choose breakfast, lunch and dinner check-ins with Plus. You decide which reminders to turn on."),
    CALENDAR("Revisit a day", "Jump to a date with Plus to review your foods and daily total."),
    TRENDS("See four weeks together", "Compare four weeks of daily totals with Plus. Your weekly view stays free."),
    EXPORT("Export your food log", "Save a CSV of your daily entries with Plus to share or review later."),
    WIDGET("Check your budget at a glance", "Put your remaining daily sodium on your home screen with Plus."),
}

class UiState {
    var plusReason by mutableStateOf<PlusReason?>(null)
    fun requirePlus(reason: PlusReason) {
        quickAddOpen = false
        plusReason = reason
    }

    var introOffer by mutableStateOf(false)
    var weeklyReviewReady by mutableStateOf(false)
    var tab by mutableStateOf(PinchTab.TODAY)
    var selectedOffset by mutableIntStateOf(0)
    var overlay by mutableStateOf<PinchOverlay?>(null)
    var toast by mutableStateOf<PinchToast?>(null)
    var replayOnboarding by mutableStateOf(false)

    // --- Salty dashboard ---
    /**
     * Load-in reveals that have fired. Scheduled once per launch at the shell,
     * not read from the engine — a per-frame read would recompose the whole
     * screen 60 times a second.
     */
    val revealed = mutableStateListOf<SaltyReveal>()
    /** The FAB's QUICK ADD sheet. */
    var quickAddOpen by mutableStateOf(false)
    /**
     * Entries added this session, newest last — the bubble's Undo link.
     * Deliberately not persisted: Undo is a same-session affordance.
     */
    val undoStack = mutableStateListOf<String>()
    /** Day-switch slide (spec §9.1). */
    var daySlide by mutableFloatStateOf(0f)
    var daySlideAlpha by mutableFloatStateOf(1f)
    var daySwitching by mutableStateOf(false)
    /** Set by the screen, consumed by the shell's day-switch animation. */
    var pendingDaySwitch by mutableStateOf<Int?>(null)
    /** Ring centre in root coordinates — the fly pill's destination. */
    var ringCenter by mutableStateOf(Offset.Zero)

    fun selectedDay() = com.kabi.sodium.tracker.data.PinchFormat.day(selectedOffset)
    fun showToast(title: String, subtitle: String) { toast = PinchToast(title, subtitle) }
}
