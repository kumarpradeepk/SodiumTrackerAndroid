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
    data object CreateFood : PinchOverlay
    data object Calendar : PinchOverlay
    data object Nudges : PinchOverlay
    data object Paywall : PinchOverlay
}

data class PinchToast(val title: String, val subtitle: String)

class UiState {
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
