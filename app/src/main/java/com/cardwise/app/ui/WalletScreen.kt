package com.cardwise.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardwise.app.AppState
import com.cardwise.app.data.Card
import com.cardwise.app.data.CardData
import com.cardwise.app.engine.CategoryReach
import com.cardwise.app.engine.Engine

@Composable
fun WalletScreen(state: AppState, onOpen: (Card) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(if (state.ownedIds.isEmpty()) 1 else 0) }
    Column(modifier = Modifier.fillMaxSize()) {
        GradientHeader("My cards", "Where your wallet is strong, and where it leaves rewards behind.")
        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            WalletTab("Reach", tab == 0, Modifier.weight(1f)) { tab = 0 }
            WalletTab("Manage (${state.ownedIds.size})", tab == 1, Modifier.weight(1f)) { tab = 1 }
        }
        if (tab == 0) ReachTab(state, onOpen, onManage = { tab = 1 }) else ManageTab(state, onOpen)
    }
}

@Composable
private fun WalletTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(46.dp), contentAlignment = Alignment.Center) {
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (selected) Pal.Rose else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(if (selected) Pal.Rose else Color.Transparent))
    }
}

@Composable
private fun ManageTab(state: AppState, onOpen: (Card) -> Unit) {
    val sorted = remember { CardData.all.sortedWith(compareBy({ it.bank }, { it.name })) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query) {
        val terms = query.trim().lowercase().split(" ").filter { it.isNotEmpty() }
        if (terms.isEmpty()) sorted
        else sorted.filter { c ->
            val hay = "${c.name} ${c.bank} ${c.network} ${c.type.label}".lowercase()
            terms.all { it in hay }
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Text("Tick the cards you own", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(
                "Your list stays on this phone. Tap a name for full details.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search by card, bank or network") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Pal.Rose, focusedLabelColor = Pal.Rose, cursorColor = Pal.Rose),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                trailingIcon = {
                    if (query.isNotEmpty()) Text("✕", modifier = Modifier.clickable { query = "" }.padding(12.dp))
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (shown.isEmpty()) {
            item {
                Text(
                    "No card matches \"$query\". The card list is still growing; check the spelling or try the bank name.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(shown, key = { it.id }) { card ->
            val owned = card.id in state.ownedIds
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (owned) Brush.linearGradient(listOf(Pal.Teal, Pal.Blue)) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                        .border(2.dp, if (owned) Color.Transparent else MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(8.dp))
                        .clickable { state.toggleOwned(card.id) },
                    contentAlignment = Alignment.Center
                ) { if (owned) Text("✓", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                MiniCard(card)
                Column(modifier = Modifier.weight(1f).clickable { onOpen(card) }) {
                    Text(card.name, fontWeight = FontWeight.SemiBold)
                    Text("${card.bank} · ${feeText(card)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ReachTab(state: AppState, onOpen: (Card) -> Unit, onManage: () -> Unit) {
    if (state.ownedIds.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("No cards added yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(
                "Add the credit cards you hold and this tab will show where each category is covered, where you leave rewards on the table, and which card to add next.",
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                "Add cards →",
                modifier = Modifier.padding(top = 16.dp).clickable { onManage() },
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        return
    }

    val reach = remember(state.ownedIds) { Engine.categoryReach(CardData.all, state.ownedIds) }
    val score = Engine.reachScore(reach, state.spends)
    val monthly = Engine.walletMonthlyEstimate(CardData.all, state.ownedIds, state.spends)
    val fees = Engine.walletAnnualFees(CardData.all, state.ownedIds, state.spends)
    val suggestions = remember(state.ownedIds, state.spends) { Engine.suggestions(CardData.all, state.ownedIds, state.spends) }
    val maxPct = reach.maxOf { it.marketPct }.coerceAtLeast(1.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ReachHero(score, monthly, fees) }
        if (suggestions.isNotEmpty()) {
            item { SectionTitle("Add one of these next", Pal.Green) }
            items(suggestions, key = { "s_" + it.card.id }) { s ->
                CardRow(
                    card = s.card,
                    subtitle = "Improves: " + s.helpsWith.take(4).joinToString(", ") { it.label },
                    trailingTop = "+" + inr(s.annualGain),
                    trailingBottom = "per year after fee",
                    badges = listOf(Badge(feeText(s.card))),
                    onClick = { onOpen(s.card) }
                )
            }
        }
        item { SectionTitle("Best card in your wallet, by category", Pal.Violet) }
        items(reach, key = { it.category.name }) { r -> ReachRow(r, maxPct) }
    }
}

@Composable
private fun ReachHero(score: Int, monthly: Double, fees: Double) {
    val sweep = remember(score) { Animatable(0f) }
    LaunchedEffect(score) { sweep.animateTo(score / 100f, tween(1100, easing = FastOutSlowInEasing)) }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Pal.headerBrush)
            .drawBehind { drawCircle(Color.White.copy(alpha = 0.14f), radius = 75.dp.toPx(), center = Offset(size.width - 4.dp.toPx(), 0f)) }
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 10.dp.toPx()
                    val tl = Offset(stroke / 2, stroke / 2)
                    val sz = Size(size.width - stroke, size.height - stroke)
                    drawArc(Color.White.copy(alpha = 0.25f), -90f, 360f, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(Color.White, -90f, 360f * sweep.value, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                CountUp(score.toDouble(), { "${it.toInt()}%" }, 26, Color.White, FontWeight.ExtraBold)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Wallet reach", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("of the best reward available for your spending mix is captured by your cards.", color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp)
                Text("Always using the best card earns about ${inr(monthly)}/month. Annual fees payable: about ${inr(fees)}.", color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun ReachRow(r: CategoryReach, maxPct: Double) {
    val col = catColor(r.category)
    val market = remember(r) { Animatable(0f) }
    val mine = remember(r) { Animatable(0f) }
    LaunchedEffect(r) {
        market.animateTo((r.marketPct / maxPct).toFloat().coerceIn(0.02f, 1f), tween(900, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(r) {
        mine.animateTo((r.walletPct / maxPct).toFloat().coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing))
    }
    Elevated {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${r.category.emoji} ${r.category.label}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(
                        r.walletBest?.takeIf { r.walletPct > 0.0 }?.name ?: "No card earns here",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (r.marketPct - r.walletPct >= 1.0) {
                        Text("Better: ${r.marketBest.name} (${pctText(r.marketPct)})", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
                Text(pctText(r.walletPct), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = col)
            }
            Box(
                Modifier.padding(top = 6.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(col.copy(alpha = 0.14f))
            ) {
                Box(Modifier.fillMaxWidth(market.value).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(col.copy(alpha = 0.35f)))
                Box(Modifier.fillMaxWidth(mine.value).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(col))
            }
        }
    }
}
