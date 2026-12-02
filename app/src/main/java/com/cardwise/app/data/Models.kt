package com.cardwise.app.data

/** Spend categories the user can ask about. `online` decides which base rate applies. */
enum class Category(val label: String, val emoji: String, val online: Boolean) {
    AMAZON("Amazon", "📦", true),
    FLIPKART("Flipkart", "🛍️", true),
    MYNTRA("Myntra", "👗", true),
    ONLINE_OTHER("Other online shopping", "💻", true),
    SWIGGY("Swiggy (food / Instamart)", "🛵", true),
    FOOD_DELIVERY_OTHER("Zomato / other food delivery", "🍔", true),
    DINING("Dining out", "🍽️", false),
    GROCERY("Groceries & supermarkets", "🛒", false),
    ENTERTAINMENT("Movies & OTT", "🎬", true),
    TRAVEL("Flights, hotels & travel", "✈️", true),
    FUEL("Fuel", "⛽", false),
    UTILITIES("Electricity, gas, water, DTH", "💡", false),
    TELECOM("Mobile & broadband bills", "📱", false),
    UPI("UPI payments (RuPay)", "🔁", false),
    INSURANCE("Insurance premiums", "🛡️", false),
    RENT_EDU("Rent, education, wallets, govt", "🏠", false),
    OFFLINE_OTHER("In-store & everything else", "🏬", false)
}

enum class CardType(val label: String) {
    CASHBACK("Cashback"),
    REWARDS("Rewards"),
    TRAVEL("Travel"),
    FUEL("Fuel"),
    LIFESTYLE("Lifestyle")
}

/**
 * Value-back rate in percent of spend (reward points are converted to an approximate rupee value).
 * [cap] is the maximum rupee value that can be earned per month; [pool] lets several categories share one cap.
 */
data class Rate(val pct: Double, val cap: Double? = null, val pool: String? = null)

data class Card(
    val id: String,
    val name: String,
    val bank: String,
    val network: String,
    val type: CardType,
    val joiningFee: Int,
    val annualFee: Int,
    /** Annual spend (₹) at which the annual fee is waived/reversed, if any. */
    val waiverSpend: Int?,
    /** Approximate minimum monthly income (₹). Issuers decide; this is a guide only. */
    val minMonthlyIncome: Int,
    val onlineBase: Rate,
    val offlineBase: Rate,
    val rates: Map<Category, Rate> = emptyMap(),
    val excluded: Set<Category> = emptySet(),
    val bestFor: String,
    val lounge: String,
    val highlights: List<String>,
    val watchOut: List<String>,
    /** Colour theme of the card visual, see CardVisual. */
    val tone: String = "slate",
    /** False when only headline rates are known; shown as an 'approximate' badge. */
    val detailed: Boolean = true
) {
    val lifetimeFree: Boolean get() = annualFee == 0
    /** Rate used for spend that overflows a capped bucket. */
    val fallbackPct: Double get() = minOf(onlineBase.pct, offlineBase.pct)
}
