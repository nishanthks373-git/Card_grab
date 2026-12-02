package com.cardwise.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardwise.app.AppState
import com.cardwise.app.data.Card
import com.cardwise.app.data.Rate

private fun rateLine(label: String, rate: Rate): String {
    val cap = rate.cap?.let { ", up to ${inr(it)}/month" } ?: ""
    return "$label: ${pctText(rate.pct)}$cap"
}

@Composable
fun DetailScreen(card: Card, state: AppState, onBack: () -> Unit, onCompare: () -> Unit) {
    val owned = card.id in state.ownedIds
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { OutlinedButton(onClick = onBack) { Text("← Back") } }
        item { Column(Modifier.shadow(14.dp, RoundedCornerShape(22.dp))) { CardVisual(card) } }
        item {
            Text(card.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text("${card.bank} · ${card.network} · ${card.type.label}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(card.bestFor, modifier = Modifier.padding(top = 6.dp))
            if (!card.detailed) {
                Text(
                    "Approximate: only headline rates are known for this card. Confirm caps and exclusions with the bank.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        item {
            ColorPanel("💰 Fees and eligibility", Pal.Blue) {
                Text("Joining fee: " + if (card.joiningFee == 0) "None" else "${inr(card.joiningFee.toDouble())} + GST")
                Text("Annual fee: ${feeText(card)}")
                waiverText(card)?.let { Text(it) }
                Text("Typical income needed: about ${incomeText(card.minMonthlyIncome)}")
                Text("Lounge: ${card.lounge}")
            }
        }
        item {
            ColorPanel("📈 Reward rates (approximate value)", Pal.Teal) {
                card.rates.forEach { (cat, rate) ->
                    if (cat !in card.excluded) Text(rateLine("${cat.emoji} ${cat.label}", rate), fontSize = 14.sp)
                }
                Text(rateLine("Other online", card.onlineBase), fontSize = 14.sp)
                Text(rateLine("Other in-store", card.offlineBase), fontSize = 14.sp)
                if (card.excluded.isNotEmpty()) {
                    Text(
                        "No rewards on: " + card.excluded.joinToString(", ") { it.label },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        item { ColorPanel("✨ Highlights", Pal.Green) { card.highlights.forEach { Text("• $it", fontSize = 14.sp) } } }
        item { ColorPanel("⚠️ Watch out for", Pal.Amber) { card.watchOut.forEach { Text("• $it", fontSize = 14.sp) } } }
        item {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCompare, modifier = Modifier.fillMaxWidth()) { Text("⚖️  Compare with another card", color = Pal.Violet) }
                Button(
                    onClick = { state.toggleOwned(card.id) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (owned) Pal.Rose else Pal.Teal)
                ) {
                    Text(if (owned) "Remove from my cards" else "I have this card")
                }
            }
        }
    }
}
