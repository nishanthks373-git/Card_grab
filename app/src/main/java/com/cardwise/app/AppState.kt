package com.cardwise.app

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cardwise.app.data.Category
import com.cardwise.app.engine.Engine

/** Holds the user's wallet, income and monthly spends, persisted in SharedPreferences. */
class AppState(private val prefs: SharedPreferences) {

    var ownedIds: Set<String> by mutableStateOf(prefs.getStringSet(KEY_OWNED, STARTER_WALLET)?.toSet() ?: STARTER_WALLET)
        private set

    var income: Int by mutableStateOf(prefs.getInt(KEY_INCOME, 0))
        private set

    var spends: Map<Category, Double> by mutableStateOf(loadSpends())
        private set

    var compareA: String by mutableStateOf(prefs.getString(KEY_CMP_A, "sbi_cashback") ?: "sbi_cashback")
        private set
    var compareB: String by mutableStateOf(prefs.getString(KEY_CMP_B, "axis_ace") ?: "axis_ace")
        private set

    fun setCompare(slot: Int, id: String) {
        if (slot == 0) { compareA = id; prefs.edit().putString(KEY_CMP_A, id).apply() }
        else { compareB = id; prefs.edit().putString(KEY_CMP_B, id).apply() }
    }

    fun toggleOwned(id: String) {
        ownedIds = if (id in ownedIds) ownedIds - id else ownedIds + id
        prefs.edit().putStringSet(KEY_OWNED, ownedIds.toSet()).apply()
    }

    fun updateIncome(value: Int) {
        income = value
        prefs.edit().putInt(KEY_INCOME, value).apply()
    }

    fun setSpend(cat: Category, value: Double) {
        spends = spends + (cat to value)
        saveSpends()
    }

    fun resetSpends() {
        spends = Engine.DEFAULT_SPENDS
        saveSpends()
    }

    private fun saveSpends() {
        val encoded = spends.entries.joinToString(";") { "${it.key.name}=${it.value}" }
        prefs.edit().putString(KEY_SPENDS, encoded).apply()
    }

    private fun loadSpends(): Map<Category, Double> {
        val raw = prefs.getString(KEY_SPENDS, null) ?: return Engine.DEFAULT_SPENDS
        val map = HashMap<Category, Double>(Engine.DEFAULT_SPENDS)
        raw.split(";").forEach { part ->
            val kv = part.split("=")
            if (kv.size == 2) {
                val cat = runCatching { Category.valueOf(kv[0]) }.getOrNull()
                val v = kv[1].toDoubleOrNull()
                if (cat != null && v != null) map[cat] = v
            }
        }
        return map
    }

    companion object {
        private const val KEY_OWNED = "owned"
        private const val KEY_INCOME = "income"
        private const val KEY_SPENDS = "spends"
        private const val KEY_CMP_A = "cmpA"
        private const val KEY_CMP_B = "cmpB"
    }
}

/** Wallet used on first launch only; the user can change it in My cards. */
private val STARTER_WALLET: Set<String> = setOf(
    "hsbc_live_plus",
    "icici_coral",
    "flipkart_axis",
    "sbi_tata_star_titanium_sbi",
    "hdfc_regalia_gold",
    "indusind_tiger_indusind",
    "scapia",
    "amazon_icici",
    "au_cheq_au",
    "bank_bobcard_etihad_guest_premium",
    "slice_slice_upi",
    "jupiter_edge_plus_csb_bank_rupay_jupiter_edge"
)
