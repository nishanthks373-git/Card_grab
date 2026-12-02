package com.cardwise.app.engine

import com.cardwise.app.data.Card
import com.cardwise.app.data.Category
import com.cardwise.app.data.CardType
import com.cardwise.app.data.Rate

data class SpendResult(
    val card: Card,
    val reward: Double,
    val effectivePct: Double,
    val capped: Boolean,
    val excluded: Boolean,
    val inWallet: Boolean
)

data class CategoryReach(
    val category: Category,
    val walletBest: Card?,
    val walletPct: Double,
    val marketBest: Card,
    val marketPct: Double
)

data class Suggestion(val card: Card, val annualGain: Double, val helpsWith: List<Category>)

enum class SortMode(val label: String) {
    BEST_VALUE("Best value"),
    LOWEST_FEE("Lowest fee"),
    LOWEST_INCOME("Easiest to get")
}

object Engine {

    const val GST = 1.18
    private const val REFERENCE_SPEND = 10_000.0

    val DEFAULT_SPENDS: Map<Category, Double> = mapOf(
        Category.AMAZON to 4000.0,
        Category.FLIPKART to 2000.0,
        Category.MYNTRA to 1000.0,
        Category.ONLINE_OTHER to 3000.0,
        Category.SWIGGY to 2500.0,
        Category.FOOD_DELIVERY_OTHER to 1500.0,
        Category.DINING to 3000.0,
        Category.GROCERY to 8000.0,
        Category.ENTERTAINMENT to 1000.0,
        Category.TRAVEL to 4000.0,
        Category.FUEL to 4000.0,
        Category.UTILITIES to 3000.0,
        Category.TELECOM to 800.0,
        Category.UPI to 6000.0,
        Category.INSURANCE to 2000.0,
        Category.RENT_EDU to 0.0,
        Category.OFFLINE_OTHER to 5000.0
    )

    fun lookup(card: Card, cat: Category): Rate = when {
        cat in card.excluded -> Rate(0.0)
        else -> card.rates[cat] ?: if (cat.online) card.onlineBase else card.offlineBase
    }

    private fun poolKey(card: Card, cat: Category, rate: Rate): String =
        rate.pool ?: when {
            card.rates.containsKey(cat) -> cat.name
            cat.online -> "BASE_ON"
            else -> "BASE_OFF"
        }

    private fun earn(card: Card, cat: Category, amount: Double, used: MutableMap<String, Double>): Double {
        val rate = lookup(card, cat)
        val raw = amount * rate.pct / 100.0
        val cap = rate.cap ?: return raw
        val key = poolKey(card, cat, rate)
        val alreadyUsed = used[key] ?: 0.0
        val remaining = (cap - alreadyUsed).coerceAtLeast(0.0)
        val got = minOf(raw, remaining)
        used[key] = alreadyUsed + got
        if (got >= raw || rate.pct <= 0.0) return got
        val overflowSpend = amount - got * 100.0 / rate.pct
        val fallback = if (cat in card.excluded) 0.0 else card.fallbackPct
        return got + overflowSpend * fallback / 100.0
    }

    /** Monthly reward value (₹) for a set of monthly spends, respecting shared caps. */
    fun monthlyReward(card: Card, spends: Map<Category, Double>): Double {
        val used = HashMap<String, Double>()
        var total = 0.0
        for ((cat, amt) in spends) {
            if (amt > 0.0) total += earn(card, cat, amt, used)
        }
        return total
    }

    fun rewardFor(card: Card, cat: Category, amount: Double): Double =
        monthlyReward(card, mapOf(cat to amount))

    fun effectiveAnnualFee(card: Card, annualSpend: Double): Double {
        if (card.annualFee == 0) return 0.0
        val w = card.waiverSpend
        if (w != null && annualSpend >= w) return 0.0
        return card.annualFee * GST
    }

    /** Yearly rewards minus the fee actually payable at this spend level. */
    fun netAnnual(card: Card, spends: Map<Category, Double>): Double {
        val yearlySpend = spends.values.sum() * 12.0
        return monthlyReward(card, spends) * 12.0 - effectiveAnnualFee(card, yearlySpend)
    }

    fun rankForSpend(cards: List<Card>, cat: Category, amount: Double, owned: Set<String>): List<SpendResult> {
        return cards.map { c ->
            val reward = rewardFor(c, cat, amount)
            val uncapped = amount * lookup(c, cat).pct / 100.0
            SpendResult(
                card = c,
                reward = reward,
                effectivePct = if (amount > 0) reward / amount * 100.0 else 0.0,
                capped = reward < uncapped - 0.5,
                excluded = c.let { cat in it.excluded },
                inWallet = c.id in owned
            )
        }.sortedWith(compareByDescending<SpendResult> { it.reward }.thenBy { it.card.annualFee })
    }

    fun filterAndSort(
        cards: List<Card>,
        maxIncome: Int?,
        type: CardType?,
        lifetimeFreeOnly: Boolean,
        sort: SortMode,
        spends: Map<Category, Double>
    ): List<Card> {
        val filtered = cards.filter { c ->
            (maxIncome == null || c.minMonthlyIncome <= maxIncome) &&
                (type == null || c.type == type) &&
                (!lifetimeFreeOnly || c.lifetimeFree)
        }
        return when (sort) {
            SortMode.BEST_VALUE -> filtered.sortedByDescending { netAnnual(it, spends) }
            SortMode.LOWEST_FEE -> filtered.sortedWith(compareBy<Card> { it.annualFee }.thenByDescending { netAnnual(it, spends) })
            SortMode.LOWEST_INCOME -> filtered.sortedWith(compareBy<Card> { it.minMonthlyIncome }.thenByDescending { netAnnual(it, spends) })
        }
    }

    // ---------- Wallet reach ----------

    private fun pctFor(card: Card, cat: Category): Double =
        rewardFor(card, cat, REFERENCE_SPEND) / REFERENCE_SPEND * 100.0

    fun categoryReach(all: List<Card>, owned: Set<String>): List<CategoryReach> {
        val mine = all.filter { it.id in owned }
        return Category.values().map { cat ->
            val market = all.maxByOrNull { pctFor(it, cat) }!!
            val wallet = mine.maxByOrNull { pctFor(it, cat) }
            CategoryReach(
                category = cat,
                walletBest = wallet,
                walletPct = wallet?.let { pctFor(it, cat) } ?: 0.0,
                marketBest = market,
                marketPct = pctFor(market, cat)
            )
        }
    }

    /** 0..100: how much of the best-possible reward (weighted by your spends) your wallet captures. */
    fun reachScore(reach: List<CategoryReach>, spends: Map<Category, Double>): Int {
        var mine = 0.0
        var best = 0.0
        val anySpend = spends.values.any { it > 0.0 }
        for (r in reach) {
            val w = if (anySpend) (spends[r.category] ?: 0.0) else 1.0
            mine += w * r.walletPct
            best += w * r.marketPct
        }
        return if (best <= 0.0) 0 else (mine / best * 100.0).toInt().coerceIn(0, 100)
    }

    /** Monthly rewards if every category is paid with your best card for it. */
    fun walletMonthlyEstimate(all: List<Card>, owned: Set<String>, spends: Map<Category, Double>): Double {
        val mine = all.filter { it.id in owned }
        if (mine.isEmpty()) return 0.0
        return spends.entries.sumOf { (cat, amt) ->
            if (amt <= 0.0) 0.0 else mine.maxOf { rewardFor(it, cat, amt) }
        }
    }

    fun walletAnnualFees(all: List<Card>, owned: Set<String>, spends: Map<Category, Double>): Double {
        val yearly = spends.values.sum() * 12.0
        return all.filter { it.id in owned }.sumOf { effectiveAnnualFee(it, yearly / maxOf(1, owned.size)) }
    }

    /** Cards not in the wallet that would add the most yearly value after fees. */
    fun suggestions(all: List<Card>, owned: Set<String>, spends: Map<Category, Double>, limit: Int = 3): List<Suggestion> {
        val mine = all.filter { it.id in owned }
        val yearly = spends.values.sum() * 12.0
        val out = mutableListOf<Suggestion>()
        for (c in all) {
            if (c.id in owned) continue
            var gain = 0.0
            val helps = mutableListOf<Category>()
            for ((cat, amt) in spends) {
                if (amt <= 0.0) continue
                val have = if (mine.isEmpty()) 0.0 else mine.maxOf { rewardFor(it, cat, amt) }
                val cand = rewardFor(c, cat, amt)
                if (cand > have + 1.0) {
                    gain += cand - have
                    helps.add(cat)
                }
            }
            val net = gain * 12.0 - effectiveAnnualFee(c, yearly)
            if (net > 0.0) out.add(Suggestion(c, net, helps))
        }
        return out.sortedByDescending { it.annualGain }.take(limit)
    }
}
