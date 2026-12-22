package com.kabi.sodium.tracker.billing

import com.kabi.sodium.tracker.data.PlusPlan
import java.text.NumberFormat
import java.util.Currency
import kotlin.math.roundToInt

data class PlanOffer(val plan: PlusPlan, val token: String, val terms: String, val threeDayTrial: Boolean,
    val price: String, val equivalent: String? = null, val savings: Int? = null)

internal data class PricePhase(
    val period: String,
    val price: String,
    val micros: Long,
    val cycles: Int,
    val recurring: Boolean,
    val currency: String,
)

internal data class OfferCandidate(
    val plan: PlusPlan,
    val id: String,
    val token: String,
    val phases: List<PricePhase>,
) {
    val priority: Int get() = when {
        phases.dropLast(1).any { it.micros == 0L } -> 0
        phases.size > 1 -> 1
        else -> 2
    }

    fun displayOffer(): PlanOffer? {
        val renewal = phases.lastOrNull() ?: return null
        val yearly = plan == PlusPlan.YEARLY
        val expected = if (yearly) "P1Y" else "P1W"
        if (token.isBlank() || !renewal.recurring || renewal.period != expected ||
            renewal.price.isBlank() || renewal.micros <= 0) return null
        val trial = phases.first()
        val threeDays = yearly && phases.size == 2 && trial.period == "P3D" &&
            trial.micros == 0L && !trial.recurring && trial.cycles == 1
        // Only the ordinary base plan or the exact annual trial can reach checkout.
        if (!threeDays && (phases.size != 1 || id.isNotEmpty())) return null
        val price = renewal.price + if (yearly) "/year" else "/week"
        val terms = when {
            threeDays -> "3-day free trial, then $price"
            yearly -> "Billed today"
            else -> "No trial · billed today"
        }
        return PlanOffer(plan, token, terms, threeDays, price)
    }
}

// Prefer the eligible annual trial over the regular plan.
// An offer ID tie-break keeps the selection stable if Play reorders results.
internal fun selectPlanOffers(candidates: List<OfferCandidate>): List<PlanOffer> {
    val selected = PlusPlan.entries.mapNotNull { plan ->
        candidates.filter { it.plan == plan }
            .sortedWith(compareBy({ it.priority }, { it.id }))
            .firstNotNullOfOrNull { candidate ->
                candidate.displayOffer()?.let { it to candidate.phases.last() }
            }
    }
    val weekly = selected.find { it.first.plan == PlusPlan.WEEKLY }?.second
    return selected.map { (offer, renewal) ->
        if (offer.plan != PlusPlan.YEARLY) return@map offer
        val savings = weekly?.takeIf { it.currency == renewal.currency }?.let {
            (100 * (1 - renewal.micros / (52.0 * it.micros))).roundToInt().takeIf { it in 1..99 }
        }
        val currency = runCatching { Currency.getInstance(renewal.currency) }.getOrNull() ?: return@map offer
        val format = NumberFormat.getCurrencyInstance().apply {
            this.currency = currency
            maximumFractionDigits = currency.defaultFractionDigits
            minimumFractionDigits = currency.defaultFractionDigits
        }
        val equivalent = format.format(renewal.micros / 52_000_000.0)
        offer.copy(equivalent = "($equivalent/week)", savings = savings)
    }
}
