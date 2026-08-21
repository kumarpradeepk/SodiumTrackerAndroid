package com.kabi.sodium.tracker

import com.kabi.sodium.tracker.data.FoodItem
import com.kabi.sodium.tracker.data.FoodCategory
import com.kabi.sodium.tracker.ui.salty.SaltyModel
import com.kabi.sodium.tracker.ui.salty.SaltyMood
import com.kabi.sodium.tracker.ui.salty.SaltySpring
import com.kabi.sodium.tracker.ui.salty.SpringValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The Salty dashboard's physics and copy. These lock the values that make the
 * port faithful — if a constant drifts from the prototype, one of these fails.
 */
class SaltyTests {

    private fun food(mg: Int) = FoodItem("f$mg", "Food $mg", "1 serving", mg, FoodCategory.MEAL)

    // ---- Integrator ------------------------------------------------------

    @Test
    fun `ring spring converges to its target`() {
        val s = SpringValue(0.0, SaltySpring.FRAC_K, SaltySpring.FRAC_C)
        s.target = 0.645
        repeat(120) { s.step(1.0 / 60) } // 2 seconds
        assertTrue(
            "expected settle near 0.645, got ${s.x}",
            abs(s.x - 0.645) < 0.645 * 0.01,
        )
    }

    @Test
    fun `ring spring overshoots — the design wants the slight bounce`() {
        val s = SpringValue(0.0, SaltySpring.FRAC_K, SaltySpring.FRAC_C)
        s.target = 1.0
        var peak = 0.0
        repeat(240) { s.step(1.0 / 60); peak = maxOf(peak, s.x) }
        assertTrue("k40/c8.5 must be underdamped, peak was $peak", peak > 1.0)
    }

    @Test
    fun `impulse changes velocity without moving position`() {
        val s = SpringValue(0.0, SaltySpring.HOP_K, SaltySpring.HOP_C)
        s.impulse(-230.0)
        assertEquals(-230.0, s.v, 1e-9)
        assertEquals(0.0, s.x, 1e-9)
    }

    @Test
    fun `settle kills motion`() {
        val s = SpringValue(0.0, SaltySpring.FRAC_K, SaltySpring.FRAC_C)
        s.target = 1.0
        repeat(10) { s.step(1.0 / 60) }
        s.settle(0.5)
        assertEquals(0.5, s.x, 1e-9)
        assertEquals(0.0, s.v, 1e-9)
    }

    @Test
    fun `spring constants match the prototype`() {
        assertEquals(40.0, SaltySpring.FRAC_K, 0.0)
        assertEquals(8.5, SaltySpring.FRAC_C, 0.0)
        assertEquals(190.0, SaltySpring.HOP_K, 0.0)
        assertEquals(12.0, SaltySpring.HOP_C, 0.0)
        assertEquals(160.0, SaltySpring.PULSE_K, 0.0)
        assertEquals(10.0, SaltySpring.PULSE_C, 0.0)
        assertEquals(120.0, SaltySpring.TILT_K, 0.0)
        assertEquals(11.0, SaltySpring.TILT_C, 0.0)
        assertEquals(200.0, SaltySpring.CAP_K, 0.0)
        assertEquals(12.0, SaltySpring.CAP_C, 0.0)
        assertEquals(90.0, SaltySpring.ARM_K, 0.0)
        assertEquals(7.0, SaltySpring.ARM_C, 0.0)
        assertEquals(30.0, SaltySpring.ARM_REST, 0.0)
        assertEquals(0.033, SaltySpring.MAX_TIMESTEP, 0.0)
        assertEquals(0.42, SaltySpring.LOAD_IN_DELAY, 0.0)
    }

    // ---- Resting mood (spec §6) -----------------------------------------

    @Test
    fun `resting mood follows the design's thresholds`() {
        assertEquals(SaltyMood.WORRIED, SaltyModel.restingMood(-1, isToday = true))
        assertEquals(SaltyMood.CONCERN, SaltyModel.restingMood(149, isToday = true))
        assertEquals(SaltyMood.HAPPY, SaltyModel.restingMood(150, isToday = true))
        // Past days never show concern — only over-budget worries Salty.
        assertEquals(SaltyMood.HAPPY, SaltyModel.restingMood(10, isToday = false))
        assertEquals(SaltyMood.WORRIED, SaltyModel.restingMood(-10, isToday = false))
    }

    // ---- Bubble copy (spec §12, verbatim) --------------------------------

    @Test
    fun `today bubble covers every branch verbatim`() {
        assertEquals(
            "77 mg over budget. Ease up tonight — tomorrow resets.",
            SaltyModel.todayBubble(-77, fits = 0),
        )
        assertEquals(
            "533 mg left — under every usual pick. Go fresh for dinner.",
            SaltyModel.todayBubble(533, fits = 0),
        )
        assertEquals(
            "250 mg left — a light bite still fits.",
            SaltyModel.todayBubble(250, fits = 1),
        )
        assertEquals(
            "1,000 mg left — 3 of your usual picks fit.",
            SaltyModel.todayBubble(1000, fits = 3),
        )
    }

    @Test
    fun `past bubble covers every branch`() {
        assertEquals("A quiet page in the log book.", SaltyModel.pastBubble(0, 100, isEmpty = true))
        assertEquals(
            "Finished 340 mg over budget.",
            SaltyModel.pastBubble(1840, -340, isEmpty = false),
        )
        assertEquals(
            "Closed at 1,320 — 180 mg under budget. Nice save.",
            SaltyModel.pastBubble(1320, 180, isEmpty = false),
        )
    }

    // ---- Chips -----------------------------------------------------------

    @Test
    fun `chips only fit on today and only within budget`() {
        assertTrue(SaltyModel.fits(mg = 610, remaining = 610, isToday = true))
        assertFalse(SaltyModel.fits(mg = 611, remaining = 610, isToday = true))
        assertFalse(SaltyModel.fits(mg = 10, remaining = 610, isToday = false))
    }

    @Test
    fun `fit count drives the usual-picks line`() {
        val foods = listOf(food(610), food(740), food(680), food(890), food(960))
        assertEquals(0, SaltyModel.fitCount(foods, remaining = 533))
        assertEquals(3, SaltyModel.fitCount(foods, remaining = 740))
        assertEquals(5, SaltyModel.fitCount(foods, remaining = 1000))
    }

    // ---- Quick add (spec §11.2) -----------------------------------------

    @Test
    fun `quick adds fall back to the design's defaults with no history`() {
        val picks = SaltyModel.quickAdds(emptyList()) { null }
        assertEquals(listOf("Fresh dinner", "Soup cup", "Light snack"), picks.map { it.name })
        assertEquals(listOf(380, 290, 150), picks.map { it.mg })
    }
}
