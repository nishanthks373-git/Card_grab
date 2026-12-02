package com.cardwise.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardwise.app.AppState
import com.cardwise.app.data.Card
import com.cardwise.app.data.CardData
import com.cardwise.app.engine.Engine
import kotlinx.coroutines.delay

private data class CmpRow(val label: String, val a: String, val b: String, val xa: Double?, val xb: Double?, val win: Int)

private fun higher(a: Double, b: Double): Int = if (a > b + 0.005) 1 else if (b > a + 0.005) 2 else 0
private fun lower(a: Double, b: Double): Int = higher(b, a)

private fun buildRows(a: Card, b: Card, state: AppState): List<CmpRow> {
    val sp = state.spends
    val ra = Engine.monthlyReward(a, sp)
    val rb = Engine.monthlyReward(b, sp)
    val na = Engine.netAnnual(a, sp)
    val nb = Engine.netAnnual(b, sp)
    fun signed(n: Double) = (if (n < 0) "-" else "") + inr(kotlin.math.abs(n))
    fun waiveVal(c: Card): Double? = if (c.annualFee == 0) 0.0 else c.waiverSpend?.toDouble()
    fun waiveTxt(c: Card): String = if (c.annualFee == 0) "Not needed" else c.waiverSpend?.let { inr(it.toDouble()) } ?: "No waiver"
    val wa = waiveVal(a)
    val wb = waiveVal(b)
    val waiveWin = when {
        wa == null && wb == null -> 0
        wa == null -> 2
        wb == null -> 1
        else -> lower(wa, wb)
    }
    val rows = mutableListOf(
        CmpRow("Rewards on your spends / month", inr(ra), inr(rb), ra, rb, higher(ra, rb)),
        CmpRow("Net value per year after fee", signed(na), signed(nb), maxOf(0.0, na), maxOf(0.0, nb), higher(na, nb)),
        CmpRow("Annual fee", feeText(a), feeText(b), a.annualFee.toDouble(), b.annualFee.toDouble(), lower(a.annualFee.toDouble(), b.annualFee.toDouble())),
        CmpRow("Joining fee", if (a.joiningFee == 0) "None" else inr(a.joiningFee.toDouble()), if (b.joiningFee == 0) "None" else inr(b.joiningFee.toDouble()), a.joiningFee.toDouble(), b.joiningFee.toDouble(), lower(a.joiningFee.toDouble(), b.joiningFee.toDouble())),
        CmpRow("Fee waived at spend of", waiveTxt(a), waiveTxt(b), wa, wb, waiveWin),
        CmpRow("Income usually needed", incomeText(a.minMonthlyIncome), incomeText(b.minMonthlyIncome), a.minMonthlyIncome.toDouble(), b.minMonthlyIncome.toDouble(), lower(a.minMonthlyIncome.toDouble(), b.minMonthlyIncome.toDouble())),
        CmpRow("Base reward, online", pctText(a.onlineBase.pct), pctText(b.onlineBase.pct), a.onlineBase.pct, b.onlineBase.pct, higher(a.onlineBase.pct, b.onlineBase.pct)),
        CmpRow("Base reward, in store", pctText(a.offlineBase.pct), pctText(b.offlineBase.pct), a.offlineBase.pct, b.offlineBase.pct, higher(a.offlineBase.pct, b.offlineBase.pct))
    )
    sp.entries.filter { it.value > 0.0 }.sortedByDescending { it.value }.take(6).forEach { (cat, amt) ->
        val pa = Engine.rewardFor(a, cat, amt) / amt * 100.0
        val pb = Engine.rewardFor(b, cat, amt) / amt * 100.0
        rows += CmpRow("${cat.emoji} ${cat.label} (${inr(amt)}/mo)", pctText(pa), pctText(pb), pa, pb, higher(pa, pb))
    }
    rows += CmpRow("Network", a.network, b.network, null, null, 0)
    rows += CmpRow("Type", a.type.label, b.type.label, null, null, 0)
    rows += CmpRow("Lounge", a.lounge, b.lounge, null, null, 0)
    rows += CmpRow("Data quality", if (a.detailed) "Detailed" else "Approximate", if (b.detailed) "Detailed" else "Approximate", null, null, 0)
    return rows
}

@Composable
fun CompareScreen(state: AppState, onOpen: (Card) -> Unit) {
    var picking by rememberSaveable { mutableIntStateOf(-1) }
    if (picking >= 0) {
        BackHandler { picking = -1 }
        CardPicker(
            title = if (picking == 0) "Choose the first card" else "Choose the second card",
            onPick = { id -> state.setCompare(picking, id); picking = -1 },
            onCancel = { picking = -1 }
        )
        return
    }
    val a = CardData.byId[state.compareA] ?: CardData.all[0]
    val b = CardData.byId[state.compareB] ?: CardData.all[1]
    val key = a.id + "|" + b.id
    val rows = remember(key, state.spends) { buildRows(a, b, state) }
    val winsA = rows.count { it.win == 1 }
    val winsB = rows.count { it.win == 2 }
    val lead = if (winsA == winsB) null else if (winsA > winsB) a else b

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GradientHeader("Compare cards", "Tap a card to swap it. Rows use your monthly spends from Profile.") {
                OutlinedButton(
                    onClick = { val x = state.compareA; state.setCompare(0, state.compareB); state.setCompare(1, x) },
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f))
                ) { Text("⇄ Swap cards", color = Color.White) }
            }
        }
        item {
            G {
                Box(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SlideInCard(a, true, Modifier.weight(1f)) { picking = 0 }
                        SlideInCard(b, false, Modifier.weight(1f)) { picking = 1 }
                    }
                    VsBadge(key, Modifier.align(Alignment.Center))
                }
            }
        }
        item {
            G {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(a, b).forEach { c ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(c.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center)
                            Text("tap card to change", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item {
            G {
                Reveal(key, 0) {
                    HeroCard(
                        lead,
                        if (lead == null) "Evenly matched" else "${lead.name} leads",
                        null,
                        listOf("${a.name} wins $winsA, ${b.name} wins $winsB of ${winsA + winsB} measurable rows.")
                    )
                }
            }
        }
        items(rows.size, key = { key + rows[it].label }) { i ->
            G { Reveal(key, i + 1) { CompareRow(rows[i], a, b) } }
        }
        item {
            G {
                Reveal(key, rows.size + 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle("Why pick each", Pal.Green)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BulletColumn(a.name, a.highlights, toneColors(a.tone).second, Modifier.weight(1f))
                            BulletColumn(b.name, b.highlights, toneColors(b.tone).second, Modifier.weight(1f))
                        }
                        SectionTitle("Watch out for", Pal.Amber)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BulletColumn(a.name, a.watchOut, Pal.Amber, Modifier.weight(1f))
                            BulletColumn(b.name, b.watchOut, Pal.Amber, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { onOpen(a) }, modifier = Modifier.weight(1f)) { Text("Details", maxLines = 1) }
                            OutlinedButton(onClick = { onOpen(b) }, modifier = Modifier.weight(1f)) { Text("Details", maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BulletColumn(title: String, lines: List<String>, color: Color, modifier: Modifier) {
    Box(modifier) {
        ColorPanel(title, color) { lines.forEach { Text("• $it", fontSize = 12.sp) } }
    }
}

@Composable
private fun CompareRow(r: CmpRow, a: Card, b: Card) {
    val mx = maxOf(r.xa ?: 0.0, r.xb ?: 0.0)
    Elevated {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(r.label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Cell(a, r.a, r.xa, mx, r.win == 1, Modifier.weight(1f))
                Cell(b, r.b, r.xb, mx, r.win == 2, Modifier.weight(1f))
            }
        }
    }
}

/** One side of a row, tinted in that card's colour. The winner gets a border and a tick. */
@Composable
private fun Cell(card: Card, text: String, x: Double?, max: Double, win: Boolean, modifier: Modifier) {
    val (c1, c2) = toneColors(card.tone)
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(shape)
            .background(c1.copy(alpha = if (win) 0.28f else 0.14f))
            .then(if (win) Modifier.border(2.dp, c1, shape) else Modifier)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            if (win) "✓ $text" else text,
            fontSize = 14.sp,
            fontWeight = if (win) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center
        )
        if (x != null && max > 0.0) AnimBar((x / max).toFloat().coerceAtLeast(0.06f), c1, c2)
    }
}

/** Card that springs in from its side whenever the chosen card changes. */
@Composable
private fun SlideInCard(card: Card, fromLeft: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = remember(card.id) { Animatable(1f) }
    LaunchedEffect(card.id) {
        p.snapTo(1f)
        p.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
    }
    val dir = if (fromLeft) -1f else 1f
    Column(
        modifier
            .graphicsLayer {
                translationX = dir * p.value * size.width * 1.3f
                rotationZ = dir * p.value * 10f
                alpha = (1.4f - p.value * 1.4f).coerceIn(0f, 1f)
            }
            .shadow(12.dp, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        CardVisual(card, size = CardSize.Half)
    }
}

/** Small, still VS badge: a thin-outlined disc sitting on the seam between the two cards. */
@Composable
private fun VsBadge(@Suppress("UNUSED_PARAMETER") key: String, modifier: Modifier) {
    Box(
        modifier
            .size(34.dp)
            .shadow(3.dp, CircleShape)
            .background(MaterialTheme.colorScheme.surface, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text("VS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
    }
}

/** Fades and slides a block in after a short, index-based delay. Restarts when [key] changes. */
@Composable
private fun Reveal(key: Any, index: Int, content: @Composable () -> Unit) {
    var shown by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        delay(450L + index * 55L)
        shown = true
    }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(280)) + slideInVertically(tween(280)) { it / 3 }
    ) { content() }
}

@Composable
private fun CardPicker(title: String, onPick: (String) -> Unit, onCancel: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val sorted = remember { CardData.all.sortedWith(compareBy({ it.bank }, { it.name })) }
    val shown = remember(query) {
        val terms = query.trim().lowercase().split(" ").filter { it.isNotEmpty() }
        sorted.filter { c -> val hay = "${c.name} ${c.bank} ${c.network} ${c.type.label}".lowercase(); terms.all { it in hay } }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            GradientHeader(title, "Search by card, bank or network.") {
                OutlinedButton(onClick = onCancel, border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f))) { Text("← Back", color = Color.White) }
            }
        }
        item {
            G {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    label = { Text("Search by card, bank or network") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Pal.Violet, focusedLabelColor = Pal.Violet, cursorColor = Pal.Violet),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        items(shown, key = { it.id }) { c ->
            G {
                Row(
                    Modifier.fillMaxWidth().pressClick { onPick(c.id) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MiniCard(c)
                    Column(Modifier.weight(1f)) {
                        Text(c.name, fontWeight = FontWeight.SemiBold)
                        Text("${c.bank} · ${feeText(c)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
