package com.cardwise.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardwise.app.AppState
import com.cardwise.app.data.Card
import com.cardwise.app.data.CardData
import com.cardwise.app.data.Category
import com.cardwise.app.engine.Engine
import com.cardwise.app.engine.SpendResult

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BestCardScreen(state: AppState, onOpen: (Card) -> Unit) {
    var catName by rememberSaveable { mutableStateOf(Category.AMAZON.name) }
    var amountText by rememberSaveable { mutableStateOf("5000") }
    val cat = Category.valueOf(catName)
    val amount = amountText.toDoubleOrNull() ?: 0.0
    val cc = catColor(cat)

    val results = remember(cat, amount, state.ownedIds) {
        Engine.rankForSpend(CardData.all, cat, amount, state.ownedIds)
    }
    val mine = results.filter { it.inWallet }
    val market = results.filter { !it.inWallet }.take(3)
    val hasWallet = state.ownedIds.isNotEmpty()
    val maxReward = (results.firstOrNull()?.reward ?: 1.0).coerceAtLeast(1.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { GradientHeader("Which card should I swipe?", "Pick what you are buying and how much. Rewards are monthly estimates after caps and exclusions.") }
        item {
            G {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Category.values().forEach { c ->
                        ColorChip("${c.emoji} ${c.label}", c == cat, catColor(c)) { catName = c.name }
                    }
                }
            }
        }
        item {
            G {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { v -> amountText = v.filter { ch -> ch.isDigit() }.take(8) },
                    label = { Text("Spend amount (₹)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = cc, focusedLabelColor = cc, cursorColor = cc),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (amount <= 0.0) {
            item { G { Text("Enter an amount to see the best card.", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        } else {
            item { G { Hero(results, mine, hasWallet, amount, cat) } }

            if (hasWallet) {
                item { G { SectionTitle("Your cards, ranked", Pal.Green) } }
                itemsIndexed(mine, key = { _, r -> "mine_" + r.card.id }) { i, r -> G { ResultRow(r, i, maxReward, onOpen) } }
            }
            item { G { SectionTitle(if (hasWallet) "Best cards you do not have" else "Top cards for this spend", Pal.Violet) } }
            itemsIndexed(market, key = { _, r -> "mkt_" + r.card.id }) { i, r -> G { ResultRow(r, i, maxReward, onOpen) } }
            if (!hasWallet) {
                item {
                    G {
                        Text(
                            "Add the cards you own in the My cards tab and this screen will rank only those first.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Hero(all: List<SpendResult>, mine: List<SpendResult>, hasWallet: Boolean, amount: Double, cat: Category) {
    val bestMarket = all.first()
    val bestMine = mine.firstOrNull()
    if (hasWallet && bestMine != null) {
        if (bestMine.reward <= 0.0) {
            HeroCard(
                bestMarket.card,
                "None of your cards earn rewards on ${cat.label.lowercase()}.",
                null,
                listOf("Best option anywhere: ${bestMarket.card.name} (${inr(bestMarket.reward)} back).")
            )
        } else {
            val extra = bestMarket.reward - bestMine.reward
            HeroCard(
                bestMine.card,
                "Use ${bestMine.card.name}",
                bestMine.reward,
                listOf(
                    "back on ${inr(amount)} (${pctText(bestMine.effectivePct)})",
                    if (!bestMarket.inWallet && extra >= 1.0) "${bestMarket.card.name} would give ${inr(extra)} more." else "The best available card for this spend."
                )
            )
        }
    } else {
        HeroCard(
            bestMarket.card,
            "Best: ${bestMarket.card.name}",
            bestMarket.reward,
            listOf("back on ${inr(amount)} (${pctText(bestMarket.effectivePct)})")
        )
    }
}

@Composable
private fun ResultRow(r: SpendResult, index: Int, maxReward: Double, onOpen: (Card) -> Unit) {
    val badges = buildList {
        if (index < 3 && r.reward > 0.0) add(Badge(listOf("🥇", "🥈", "🥉")[index], Pal.Amber))
        if (r.excluded) add(Badge("No rewards here", Pal.Rose))
        if (r.capped) add(Badge("Monthly cap hit", Pal.Amber))
        if (r.inWallet) add(Badge("In your wallet", Pal.Green))
        add(Badge(feeText(r.card)))
    }
    CardRow(
        card = r.card,
        subtitle = r.card.bestFor,
        trailingTop = inr(r.reward),
        trailingBottom = pctText(r.effectivePct),
        badges = badges,
        bar = (r.reward / maxReward).toFloat(),
        count = r.reward,
        onClick = { onOpen(r.card) }
    )
}
