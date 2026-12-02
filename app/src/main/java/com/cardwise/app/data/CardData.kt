package com.cardwise.app.data

import android.content.Context

/**
 * The card database lives in assets/cards.json. To add or fix a card, edit that file.
 * Reward-point cards are converted to an approximate rupee value. Cards marked "q":"headline"
 * only have headline rates from comparison sites; "q":"detailed" were modelled in more depth.
 */
object CardData {
    var DATA_AS_OF: String = ""
        private set
    var all: List<Card> = emptyList()
        private set
    var byId: Map<String, Card> = emptyMap()
        private set

    fun init(context: Context) {
        if (all.isNotEmpty()) return
        val text = context.assets.open("cards.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        load(text)
    }

    /** Pure parsing entry point (also used by the JVM check). */
    fun load(text: String) {
        @Suppress("UNCHECKED_CAST")
        val root = MiniJson.parse(text) as Map<String, Any?>
        DATA_AS_OF = root["asOf"] as? String ?: ""
        @Suppress("UNCHECKED_CAST")
        val list = (root["cards"] as List<Map<String, Any?>>).map { parseCard(it) }
        all = list
        byId = list.associateBy { it.id }
    }

    private fun num(v: Any?): Double? = (v as? Double)

    @Suppress("UNCHECKED_CAST")
    private fun rate(m: Map<String, Any?>): Rate = Rate(num(m["p"]) ?: 0.0, num(m["c"]), m["k"] as? String)

    @Suppress("UNCHECKED_CAST")
    private fun parseCard(m: Map<String, Any?>): Card {
        val typeLabel = m["type"] as String
        val rates = (m["rates"] as Map<String, Map<String, Any?>>).entries
            .mapNotNull { (k, v) -> runCatching { Category.valueOf(k) }.getOrNull()?.let { it to rate(v) } }.toMap()
        val ex = (m["ex"] as List<String>).mapNotNull { runCatching { Category.valueOf(it) }.getOrNull() }.toSet()
        return Card(
            id = m["id"] as String,
            name = m["name"] as String,
            bank = m["bank"] as String,
            network = m["net"] as String,
            type = CardType.values().firstOrNull { it.label == typeLabel } ?: CardType.REWARDS,
            joiningFee = (num(m["join"]) ?: 0.0).toInt(),
            annualFee = (num(m["fee"]) ?: 0.0).toInt(),
            waiverSpend = num(m["waive"])?.toInt(),
            minMonthlyIncome = (num(m["inc"]) ?: 0.0).toInt(),
            onlineBase = rate(m["on"] as Map<String, Any?>),
            offlineBase = rate(m["off"] as Map<String, Any?>),
            rates = rates,
            excluded = ex,
            bestFor = m["best"] as String,
            lounge = m["lounge"] as String,
            highlights = m["hi"] as List<String>,
            watchOut = m["warn"] as List<String>,
            tone = m["tone"] as? String ?: "slate",
            detailed = (m["q"] as? String) != "headline"
        )
    }
}
