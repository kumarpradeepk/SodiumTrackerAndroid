package com.kabi.sodium.tracker

import com.kabi.sodium.tracker.billing.OfferCandidate
import com.kabi.sodium.tracker.billing.PricePhase
import com.kabi.sodium.tracker.billing.selectPlanOffers
import com.kabi.sodium.tracker.data.PlusPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanOfferTest {
    private val weekly = PricePhase("P1W", "€4", 4_000_000, 0, true, "EUR")
    private val regular = OfferCandidate(PlusPlan.WEEKLY, "", "base", listOf(weekly))
    private val trial = PricePhase("P3D", "€0", 0, 1, false, "EUR")
    private val discount = PricePhase("P1W", "€1", 1_000_000, 3, false, "EUR")

    @Test fun unavailableAndMismatchedPlansAreHidden() {
        val invalid = listOf(regular.copy(token = ""), regular.copy(plan = PlusPlan.YEARLY),
            regular.copy(phases = emptyList()), regular.copy(phases = listOf(trial)))
        assertTrue(selectPlanOffers(invalid).isEmpty())
        assertEquals(PlusPlan.WEEKLY, selectPlanOffers(invalid + regular).single().plan)
    }

    private val annual = PricePhase("P1Y", "€24.99", 24_990_000, 0, true, "EUR")
    private val year = OfferCandidate(PlusPlan.YEARLY, "trial", "year", listOf(trial, annual))
    private val week = regular.copy(phases = listOf(weekly.copy(micros = 3_990_000, price = "€3.99")))

    @Test fun weeklyAlwaysUsesImmediateBasePlan() {
        val promo = regular.copy(id = "promo", token = "intro", phases = listOf(discount, weekly))
        val free = regular.copy(id = "trial", token = "free", phases = listOf(trial, weekly))
        assertTrue(selectPlanOffers(listOf(free, promo)).isEmpty())
        val result = selectPlanOffers(listOf(free, promo, week)).single()
        assertEquals("base", result.token)
        assertTrue(!result.threeDayTrial && result.terms.contains("billed today"))
    }

    @Test fun onlyThreeDayAnnualTrialIsSelectedOverBase() {
        val base = year.copy(token = "full", id = "", phases = listOf(annual))
        val broken = year.copy(phases = listOf(trial.copy(period = "P7D"), annual))
        assertEquals("full", selectPlanOffers(listOf(broken, base)).single().token)
        assertEquals("year", selectPlanOffers(listOf(base, year)).single().token)
        assertTrue(!selectPlanOffers(listOf(base)).single().threeDayTrial)
    }

    @Test fun annualFirstAndTrialTermsUseLiveRenewalAmounts() {
        val result = selectPlanOffers(listOf(week, year))
        assertEquals(PlusPlan.YEARLY, result.first().plan)
        assertTrue(result.first().threeDayTrial)
        assertTrue(result.first().terms.contains("€24.99/year"))
        assertEquals(88, result.first().savings)
        assertTrue(result.first().equivalent!!.replace(',', '.').contains("0.48"))
        assertEquals("€3.99/week", result.last().price)
        assertEquals(null, selectPlanOffers(listOf(year)).single().savings)
    }

    @Test fun noMisleadingSavingsForOtherCurrenciesOrCheaperWeekly() {
        for (phase in listOf(weekly.copy(currency = "USD"), weekly.copy(micros = 400_000))) {
            assertEquals(null, selectPlanOffers(listOf(year, regular.copy(phases = listOf(phase)))).first().savings)
        }
    }
}
