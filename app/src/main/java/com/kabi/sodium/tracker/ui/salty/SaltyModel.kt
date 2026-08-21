package com.kabi.sodium.tracker.ui.salty

import com.kabi.sodium.tracker.data.FoodItem
import com.kabi.sodium.tracker.data.LogEntry
import com.kabi.sodium.tracker.data.PinchFormat

/**
 * Pure derivations for the Salty dashboard: bubble copy, resting mood, chip fit
 * badges and the quick-add shortlist. No Compose — so every branch in the
 * design's copy table is unit-testable.
 *
 * Mirror of `SaltyModel.swift`.
 * Spec: docs/superpowers/specs/2026-08-09-salty-dashboard-design.md §6, §11.2, §12
 */
object SaltyModel {

    // ---- Mood (spec §6 resting-mood rule) --------------------------------

    /**
     * Today: over → worried, under 150 mg left → concern, else happy.
     * Past days: over → worried, else happy.
     */
    fun restingMood(remaining: Int, isToday: Boolean): SaltyMood = when {
        remaining < 0 -> SaltyMood.WORRIED
        !isToday -> SaltyMood.HAPPY
        remaining < 150 -> SaltyMood.CONCERN
        else -> SaltyMood.HAPPY
    }

    // ---- Bubble copy (spec §12, verbatim) --------------------------------

    /** Today's line. [fits] is how many usual-suspect chips still fit. */
    fun todayBubble(remaining: Int, fits: Int): String = when {
        remaining < 0 ->
            "${PinchFormat.mg(-remaining)} mg over budget. Ease up tonight — tomorrow resets."
        fits == 0 ->
            "${PinchFormat.mg(remaining)} mg left — under every usual pick. Go fresh for dinner."
        remaining < 300 ->
            "${PinchFormat.mg(remaining)} mg left — a light bite still fits."
        else ->
            "${PinchFormat.mg(remaining)} mg left — $fits of your usual picks fit."
    }

    /** A past day's line. Generic templates in the design's voice (spec §15.5). */
    fun pastBubble(total: Int, remaining: Int, isEmpty: Boolean): String = when {
        isEmpty -> "A quiet page in the log book."
        remaining < 0 -> "Finished ${PinchFormat.mg(-remaining)} mg over budget."
        else -> "Closed at ${PinchFormat.mg(total)} — ${PinchFormat.mg(remaining)} mg under budget. Nice save."
    }

    /** The bubble for whichever day is showing. */
    fun bubble(total: Int, remaining: Int, isToday: Boolean, isEmpty: Boolean, fits: Int): String =
        if (isToday) todayBubble(remaining, fits) else pastBubble(total, remaining, isEmpty)

    // ---- Chips -----------------------------------------------------------

    /** A chip fits only on today, and only if it still lands inside the budget. */
    fun fits(mg: Int, remaining: Int, isToday: Boolean): Boolean = isToday && mg <= remaining

    /** How many of [foods] fit — drives the "N of your usual picks fit" line. */
    fun fitCount(foods: List<FoodItem>, remaining: Int): Int = foods.count { it.mg <= remaining }

    // ---- Quick add (spec §11.2) ------------------------------------------

    /** The design's fallbacks, used when there's not enough history. */
    val defaultQuickAdds = listOf(
        QuickAddItem("qa-fresh", "Fresh dinner", 380, null),
        QuickAddItem("qa-soup", "Soup cup", 290, null),
        QuickAddItem("qa-snack", "Light snack", 150, null),
    )

    /**
     * Three most-frequently-logged foods, ties broken by most recent; topped up
     * from the design's defaults when history is thin.
     */
    fun quickAdds(entries: List<LogEntry>, resolveFood: (String) -> FoodItem?): List<QuickAddItem> {
        val counts = mutableMapOf<String, Int>()
        val latest = mutableMapOf<String, Long>()
        for (e in entries) {
            val id = e.foodId ?: continue
            counts[id] = (counts[id] ?: 0) + 1
            latest[id] = maxOf(latest[id] ?: 0L, e.loggedAt)
        }

        val ranked = counts.keys.sortedWith(
            compareByDescending<String> { counts[it] ?: 0 }.thenByDescending { latest[it] ?: 0L },
        )

        val picks = mutableListOf<QuickAddItem>()
        for (id in ranked) {
            if (picks.size >= 3) break
            val food = resolveFood(id) ?: continue
            picks += QuickAddItem(food.id, food.name, food.mg, food)
        }
        for (fallback in defaultQuickAdds) {
            if (picks.size >= 3) break
            picks += fallback
        }
        return picks
    }
}

/**
 * One row in the QUICK ADD sheet. [food] is null for the design's ad-hoc
 * defaults, which log as quick entries.
 */
data class QuickAddItem(
    val id: String,
    val name: String,
    val mg: Int,
    val food: FoodItem?,
)
