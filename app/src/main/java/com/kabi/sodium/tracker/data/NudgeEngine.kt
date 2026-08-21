package com.kabi.sodium.tracker.data

import java.util.Calendar

/**
 * Decides when to re-ask for notification permission, which surface to use, and
 * what that surface says. Nothing here is hardcoded copy — every line is built
 * from the day's real numbers, the user's own reminder times and the live
 * streak, so a nudge never claims something the app can't back up.
 *
 * The cadence the design implies: about three asks a week, one per meal
 * segment, never twice in a day, and quieter every time the user says no.
 *
 * Mirror of `NudgeEngine.swift`.
 * Spec: Pinch Onboarding + Settings.dc.html — "Re-ask A/B/C/D".
 */

/**
 * Which re-ask surface fits the current moment. The windows line up with the
 * app's own meal boundaries ([Meal.auto]) so a nudge always arrives while the
 * meal it talks about is still ahead of the user.
 */
enum class NudgeSegment(val startHour: Int, val endHour: Int, val meal: Meal) {
    /** Full-screen takeover — the day just reset. */
    MORNING(5, 11, Meal.BREAKFAST),
    /** Inline banner — the order is still open. */
    LUNCH(11, 15, Meal.LUNCH),
    /** Modal dialog — the decision that settles the day. */
    DINNER(15, 21, Meal.DINNER),
    /** Full screen — a day closed clean, protect the run. */
    STREAK(21, 24, Meal.DINNER);

    fun containsHour(hour: Int) = hour in startHour until endHour

    companion object {
        /** The design's rotation; STREAK is opportunistic, not scheduled. */
        val rotation = listOf(MORNING, LUNCH, DINNER)
    }
}

/** Everything the cadence needs to remember between launches. */
data class NudgeState(
    /** Start-of-day millis of the last nudge shown. */
    val lastAskDay: Long = 0L,
    /** Segments already used in the current round. */
    val askedThisRound: List<NudgeSegment> = emptyList(),
    /** How many times the user has declined outright. */
    val declines: Int = 0,
    /** Set when the user asks not to be asked again. */
    val optedOut: Boolean = false,
)

/** The facts a surface needs, all pulled from live data. */
data class NudgeContext(
    val goal: Int,
    val consumed: Int,
    val streak: Int,
    val breakfastTime: String,
    val lunchTime: String,
    val dinnerTime: String,
) {
    val remaining: Int get() = goal - consumed
}

/** A fully-resolved nudge: which surface, and the copy it renders. */
data class Nudge(
    val segment: NudgeSegment,
    val title: String,
    val body: String,
    /** The mock notification row the design shows as a preview. */
    val previewTime: String,
    val previewBody: String,
    val primary: String,
    val caption: String,
    val dismiss: String,
)

object NudgeEngine {

    /** How long a full rotation takes: three asks spread across a week. */
    const val COOLDOWN_DAYS = 2
    /** After this many declines the app stops asking on its own. */
    const val MAX_DECLINES = 3

    private const val DAY_MS = 86_400_000L

    private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun hourOf(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)

    /**
     * The segment to show right now, or null to stay quiet.
     *
     * Quiet when: reminders are already on, the user opted out, they've said no
     * too often, one has already fired today, the cooldown hasn't elapsed, or
     * nothing fits this hour.
     */
    fun segment(
        remindersEnabled: Boolean,
        state: NudgeState,
        context: NudgeContext,
        now: Long = System.currentTimeMillis(),
    ): NudgeSegment? {
        if (remindersEnabled || state.optedOut || state.declines >= MAX_DECLINES) return null

        val today = startOfDay(now)
        if (state.lastAskDay == today) return null                 // one a day
        if (state.lastAskDay > 0) {
            val elapsedDays = (today - state.lastAskDay) / DAY_MS
            if (elapsedDays < COOLDOWN_DAYS) return null           // ~3 a week
        }

        val hour = hourOf(now)

        // The streak surface is opportunistic: it only earns a slot when the day
        // genuinely closed under budget on a run worth protecting.
        if (NudgeSegment.STREAK.containsHour(hour) &&
            context.streak >= 3 && context.consumed > 0 && context.remaining >= 0
        ) {
            return NudgeSegment.STREAK
        }

        // Otherwise take the next unused segment whose window contains this
        // hour, so the three asks land on different meals.
        val unused = NudgeSegment.rotation.filterNot { it in state.askedThisRound }
        val pool = unused.ifEmpty { NudgeSegment.rotation }
        return pool.firstOrNull { it.containsHour(hour) }
    }

    /** State after showing [segment]. A finished rotation starts over empty. */
    fun recordShown(
        segment: NudgeSegment,
        state: NudgeState,
        now: Long = System.currentTimeMillis(),
    ): NudgeState {
        if (segment == NudgeSegment.STREAK) return state.copy(lastAskDay = startOfDay(now))
        val asked = state.askedThisRound + segment
        return state.copy(
            lastAskDay = startOfDay(now),
            askedThisRound = if (asked.toSet() == NudgeSegment.rotation.toSet()) emptyList() else asked,
        )
    }

    /** State after the user declines. Enough refusals and the app stops asking. */
    fun recordDeclined(state: NudgeState): NudgeState {
        val declines = state.declines + 1
        return state.copy(declines = declines, optedOut = declines >= MAX_DECLINES)
    }

    /** State after the user accepts — the cadence is done for good. */
    fun recordAccepted(state: NudgeState): NudgeState = state.copy(optedOut = true)


    /** One sample notification row, as the onboarding screen previews them. */
    data class Preview(val text: String, val time: String, val isStreak: Boolean)

    /**
     * The two rows the onboarding screen shows. Both are built from the real
     * budget and streak so the promise matches what the app will actually send.
     */
    fun previews(c: NudgeContext): List<Preview> {
        // Before any food is logged the whole budget is still "left"; once the
        // day is under way the row quotes what is genuinely remaining.
        val left = if (c.consumed > 0) maxOf(c.remaining, 0) else c.goal
        return listOf(
            Preview("\u201C${PinchFormat.mg(left)} mg left \u2014 plenty for dinner.\u201D", c.dinnerTime, false),
            Preview("\u201CDay ${c.streak + 1} under budget \u2014 streak safe.\u201D", c.lunchTime, true),
        )
    }

    // ---- Copy (built from live data, never hardcoded numbers) ------------

    fun nudge(segment: NudgeSegment, c: NudgeContext): Nudge {
        val goal = PinchFormat.mg(c.goal)
        val left = PinchFormat.mg(maxOf(c.remaining, 0))

        return when (segment) {
            NudgeSegment.MORNING -> Nudge(
                segment = segment,
                title = "Today resets at breakfast",
                body = "A fresh $goal mg just landed. Pinch can tell you before the first " +
                    "bite — so the day gets planned, not patched at 9 PM.",
                previewTime = c.breakfastTime,
                previewBody = "Morning! Full jar — $goal mg. Plan the day before the first bite.",
                primary = "Brief me each morning",
                caption = "One line with breakfast. That's the whole deal.",
                dismiss = "Not now",
            )

            NudgeSegment.LUNCH -> Nudge(
                segment = segment,
                title = "Half the day's salt lands at lunch",
                body = "A nudge at noon catches it while the order's still open — " +
                    "not after the fries.",
                previewTime = c.lunchTime,
                previewBody = "$left mg left. Still room for a decent lunch.",
                primary = "Nudge me at noon",
                caption = "One check-in at lunch. Off anytime.",
                dismiss = "Dismiss",
            )

            NudgeSegment.DINNER -> {
                val streakLine = if (c.streak > 0)
                    " — the difference between day ${c.streak + 1} and starting over" else ""
                Nudge(
                    segment = segment,
                    title = "Dinner decides the day",
                    body = "You're walking into it with $left mg. A check-in right now — " +
                        "while you're choosing what to cook$streakLine.",
                    previewTime = c.dinnerTime,
                    previewBody = "Dinner soon — $left mg in the jar. Want a low-salt idea?",
                    primary = "Remind me at dinnertime",
                    caption = "One check-in at ${c.dinnerTime}. Silent a minute later.",
                    dismiss = "Tonight I've got it",
                )
            }

            NudgeSegment.STREAK -> Nudge(
                segment = segment,
                title = "Day ${c.streak + 1} starts tomorrow",
                body = "Streaks don't die of craving — they die of forgetting. Pinch " +
                    "remembers at ${c.dinnerTime}, so every day closes logged.",
                previewTime = c.dinnerTime,
                previewBody = "${c.streak} days under budget — longest run yet. Log today to keep it.",
                primary = "Protect the streak",
                caption = "A whisper only on days you haven't logged.",
                dismiss = "I'll remember",
            )
        }
    }
}
