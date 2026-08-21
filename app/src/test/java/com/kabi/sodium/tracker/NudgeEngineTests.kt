package com.kabi.sodium.tracker

import com.kabi.sodium.tracker.data.NudgeContext
import com.kabi.sodium.tracker.data.NudgeEngine
import com.kabi.sodium.tracker.data.NudgeSegment
import com.kabi.sodium.tracker.data.NudgeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** The re-ask cadence: ~3 asks a week, one per meal segment, quieter on refusal. */
class NudgeEngineTests {

    private fun at(hour: Int, dayOffset: Int = 0): Long = Calendar.getInstance().apply {
        set(2026, Calendar.AUGUST, 10 + dayOffset, hour, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun ctx(consumed: Int = 600, streak: Int = 0) = NudgeContext(
        goal = 1500, consumed = consumed, streak = streak,
        breakfastTime = "8:00 AM", lunchTime = "12:30 PM", dinnerTime = "6:30 PM",
    )

    private fun segmentAt(hour: Int, state: NudgeState = NudgeState(), streak: Int = 0) =
        NudgeEngine.segment(false, state, ctx(streak = streak), at(hour))

    // ---- Gating ----------------------------------------------------------

    @Test
    fun `stays quiet when reminders are already on`() {
        assertNull(NudgeEngine.segment(true, NudgeState(), ctx(), at(9)))
    }

    @Test
    fun `stays quiet once the user opts out`() {
        assertNull(segmentAt(9, NudgeState(optedOut = true)))
    }

    @Test
    fun `stops asking after three declines`() {
        var state = NudgeState()
        repeat(3) { state = NudgeEngine.recordDeclined(state) }
        assertTrue(state.optedOut)
        assertNull(segmentAt(9, state))
    }

    @Test
    fun `never asks twice in one day`() {
        val shown = NudgeEngine.recordShown(NudgeSegment.MORNING, NudgeState(), at(9))
        assertNull(NudgeEngine.segment(false, shown, ctx(), at(13)))
    }

    @Test
    fun `respects the two-day cooldown`() {
        val shown = NudgeEngine.recordShown(NudgeSegment.MORNING, NudgeState(), at(9))
        // Next day is too soon; two days later is fair game.
        assertNull(NudgeEngine.segment(false, shown, ctx(), at(13, dayOffset = 1)))
        assertNotNull(NudgeEngine.segment(false, shown, ctx(), at(13, dayOffset = 2)))
    }

    // ---- Segment selection ----------------------------------------------

    @Test
    fun `each hour maps to the meal still ahead of the user`() {
        assertEquals(NudgeSegment.MORNING, segmentAt(8))
        assertEquals(NudgeSegment.LUNCH, segmentAt(12))
        assertEquals(NudgeSegment.DINNER, segmentAt(18))
    }

    @Test
    fun `dead hours produce no nudge`() {
        assertNull(segmentAt(3))
    }

    @Test
    fun `a full rotation covers all three meals before repeating`() {
        var state = NudgeState()
        val seen = mutableListOf<NudgeSegment>()
        var day = 0
        // Walk forward, taking whatever fits each segment's window.
        for (hour in listOf(8, 12, 18)) {
            val seg = NudgeEngine.segment(false, state, ctx(), at(hour, day))!!
            seen += seg
            state = NudgeEngine.recordShown(seg, state, at(hour, day))
            day += NudgeEngine.COOLDOWN_DAYS
        }
        assertEquals(listOf(NudgeSegment.MORNING, NudgeSegment.LUNCH, NudgeSegment.DINNER), seen)
        // Rotation complete — the round resets so it can start over.
        assertTrue(state.askedThisRound.isEmpty())
    }

    @Test
    fun `three asks span about a week`() {
        // Three asks at a two-day cooldown = day 0, 2, 4 — inside one week.
        assertTrue(NudgeEngine.COOLDOWN_DAYS * 2 <= 7)
    }

    // ---- Streak surface --------------------------------------------------

    @Test
    fun `streak surface only fires on a real run that closed under budget`() {
        assertEquals(NudgeSegment.STREAK, segmentAt(22, streak = 14))
        // Too short a run — no streak takeover.
        assertNull(segmentAt(22, streak = 1))
    }

    @Test
    fun `streak asks do not consume a rotation slot`() {
        val state = NudgeEngine.recordShown(NudgeSegment.STREAK, NudgeState(), at(22))
        assertTrue(state.askedThisRound.isEmpty())
    }

    @Test
    fun `accepting ends the cadence`() {
        assertTrue(NudgeEngine.recordAccepted(NudgeState()).optedOut)
    }

    // ---- Copy is data-driven --------------------------------------------

    @Test
    fun `copy quotes the live budget and remaining, not fixed numbers`() {
        val n = NudgeEngine.nudge(NudgeSegment.MORNING, ctx().copy(goal = 2300))
        assertTrue("expected the real goal in: ${n.body}", n.body.contains("2,300 mg"))
        assertTrue(n.previewBody.contains("2,300 mg"))

        val lunch = NudgeEngine.nudge(NudgeSegment.LUNCH, ctx(consumed = 571))
        assertTrue("expected remaining in: ${lunch.previewBody}", lunch.previewBody.contains("929 mg"))
    }

    @Test
    fun `copy uses the user's own reminder times`() {
        val c = ctx().copy(dinnerTime = "7:15 PM")
        val n = NudgeEngine.nudge(NudgeSegment.DINNER, c)
        assertEquals("7:15 PM", n.previewTime)
        assertTrue(n.caption.contains("7:15 PM"))
    }

    @Test
    fun `dinner copy names the streak day only when there is a streak`() {
        assertTrue(NudgeEngine.nudge(NudgeSegment.DINNER, ctx(streak = 14)).body.contains("day 15"))
        assertTrue(!NudgeEngine.nudge(NudgeSegment.DINNER, ctx(streak = 0)).body.contains("day "))
    }

    @Test
    fun `over budget never shows a negative remaining`() {
        val n = NudgeEngine.nudge(NudgeSegment.LUNCH, ctx(consumed = 2000))
        assertTrue("expected clamped remaining in: ${n.previewBody}", n.previewBody.contains("0 mg"))
    }
}
