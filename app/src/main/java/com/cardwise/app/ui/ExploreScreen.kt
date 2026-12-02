package com.cardwise.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardwise.app.AppState
import com.cardwise.app.data.Card
import com.cardwise.app.data.CardData
import com.cardwise.app.data.CardType
import com.cardwise.app.engine.Engine
import com.cardwise.app.engine.SortMode

private data class IncomeBracket(val label: String, val maxIncome: Int?)

private val BRACKETS = listOf(
    IncomeBracket("Any income", null),
    IncomeBracket("Up to ₹30K/mo", 30_000),
    IncomeBracket("Up to ₹60K/mo", 60_000),
    IncomeBracket("Up to ₹1.5L/mo", 150_000),
    IncomeBracket("₹1.5L+ /mo", Int.MAX_VALUE)
)

private fun bracketIndexFor(income: Int): Int = when {
    income <= 0 -> 0
    income <= 30_000 -> 1
    income <= 60_000 -> 2
    income <= 150_000 -> 3
    else -> 4
}

@Composable
fun ExploreScreen(state: AppState, onOpen: (Card) -> Unit) {
    var bracketIdx by rememberSaveable { mutableStateOf(bracketIndexFor(state.income)) }
    var typeName by rememberSaveable { mutableStateOf("ALL") }
    var freeOnly by rememberSaveable { mutableStateOf(false) }
    var sortName by rememberSaveable { mutableStateOf(SortMode.BEST_VALUE.name) }

    val type = if (typeName == "ALL") null else CardType.valueOf(typeName)
    val sort = SortMode.valueOf(sortName)
    val bracket = BRACKETS[bracketIdx]

    val list = remember(bracketIdx, typeName, freeOnly, sortName, state.spends) {
        Engine.filterAndSort(CardData.all, bracket.maxIncome, type, freeOnly, sort, state.spends)
    }
    val nets = remember(list, state.spends) { list.map { Engine.netAnnual(it, state.spends) } }
    val maxNet = (nets.maxOrNull() ?: 1.0).coerceAtLeast(1.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GradientHeader(
                "Credit card guide",
                "Ranked by yearly rewards minus the fee you would actually pay on your monthly spends (set them in Profile). ${CardData.DATA_AS_OF} data."
            )
        }
        item {
            ChipRow {
                BRACKETS.forEachIndexed { i, b -> ColorChip(b.label, i == bracketIdx, Pal.Blue) { bracketIdx = i } }
            }
        }
        item {
            ChipRow {
                ColorChip("All types", type == null, Pal.Violet) { typeName = "ALL" }
                CardType.values().forEach { t -> ColorChip(t.label, type == t, Pal.Violet) { typeName = t.name } }
                ColorChip("Lifetime free", freeOnly, Pal.Green) { freeOnly = !freeOnly }
            }
        }
        item {
            ChipRow {
                SortMode.values().forEach { s -> ColorChip("Sort: ${s.label}", s == sort, Pal.Rose) { sortName = s.name } }
            }
        }
        item {
            G { Text("${list.size} cards", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        itemsIndexed(list, key = { _, c -> c.id }) { index, card ->
            val net = nets.getOrElse(index) { 0.0 }
            val badges = buildList {
                if (index < 3) add(Badge(listOf("🥇", "🥈", "🥉")[index], Pal.Amber)) else add(Badge("#${index + 1}"))
                add(Badge(feeText(card)))
                add(Badge("Income ${incomeText(card.minMonthlyIncome)}", Pal.Blue))
                if (!card.detailed) add(Badge("Approximate", Pal.Amber))
            }
            G {
                CardRow(
                    card = card,
                    subtitle = card.bestFor,
                    trailingTop = (if (net < 0) "-" else "") + inr(kotlin.math.abs(net)),
                    trailingBottom = "net / year",
                    badges = badges,
                    bar = (kotlin.math.max(0.0, net) / maxNet).toFloat(),
                    valueColor = if (net < 0) Pal.Rose else Pal.GoodText,
                    onClick = { onOpen(card) }
                )
            }
        }
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}
