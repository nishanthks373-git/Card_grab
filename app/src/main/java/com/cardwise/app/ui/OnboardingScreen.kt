package com.cardwise.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardwise.app.AppState
import com.cardwise.app.data.Card
import com.cardwise.app.data.CardData
import com.cardwise.app.data.Category
import com.cardwise.app.engine.Engine
import com.cardwise.app.engine.SortMode

/** One slider question. [split] says which categories the answer feeds and in what share. */
private class SpendQ(val label: String, val hint: String, val emoji: String, val max: Int, val step: Int, val split: List<Pair<Category, Double>>)

private val QUESTIONS = listOf(
    SpendQ("Groceries", "Supermarkets and daily needs", "🛒", 30000, 500, listOf(Category.GROCERY to 1.0)),
    SpendQ("Fuel", "Petrol or diesel", "⛽", 20000, 500, listOf(Category.FUEL to 1.0)),
    SpendQ("Utility bills", "Electricity, water, gas, DTH", "💡", 15000, 500, listOf(Category.UTILITIES to 1.0)),
    SpendQ("Mobile and broadband", "Recharges and internet bills", "📱", 5000, 250, listOf(Category.TELECOM to 1.0)),
    SpendQ("Movies and OTT", "Tickets and subscriptions", "🎬", 5000, 250, listOf(Category.ENTERTAINMENT to 1.0)),
    SpendQ("Dining out", "Restaurants and cafes", "🍽️", 20000, 500, listOf(Category.DINING to 1.0)),
    SpendQ("Food delivery", "Swiggy, Zomato and similar", "🛵", 10000, 250, listOf(Category.SWIGGY to 0.6, Category.FOOD_DELIVERY_OTHER to 0.4)),
    SpendQ("Online shopping", "Amazon, Flipkart, Myntra and others", "📦", 40000, 500,
        listOf(Category.AMAZON to 0.4, Category.FLIPKART to 0.25, Category.MYNTRA to 0.1, Category.ONLINE_OTHER to 0.25)),
    SpendQ("Travel", "Flights, hotels, trains, cabs", "✈️", 50000, 1000, listOf(Category.TRAVEL to 1.0)),
    SpendQ("UPI payments", "Scan and pay from a RuPay card", "🔁", 30000, 500, listOf(Category.UPI to 1.0)),
    SpendQ("Insurance", "Premiums paid by card", "🛡️", 20000, 500, listOf(Category.INSURANCE to 1.0)),
    SpendQ("Rent and education", "Rent, school or college fees", "🏠", 50000, 1000, listOf(Category.RENT_EDU to 1.0)),
    SpendQ("Everything else in stores", "Clothes, electronics, other shops", "🏬", 30000, 500, listOf(Category.OFFLINE_OTHER to 1.0))
)

private const val ASK = 0
private const val PICK = 1
private const val SPEND = 2
private const val SALARY = 3
private const val RESULT = 4

@Composable
fun OnboardingScreen(state: AppState) {
    var step by rememberSaveable { mutableIntStateOf(ASK) }
    var hasCard by rememberSaveable { mutableStateOf(true) }
    var values by rememberSaveable { mutableStateOf(FloatArray(QUESTIONS.size)) }
    var salaryText by rememberSaveable { mutableStateOf(if (state.income > 0) state.income.toString() else "") }

    BackHandler(enabled = step != ASK) {
        step = when (step) {
            PICK -> ASK
            SPEND -> if (hasCard) PICK else ASK
            SALARY -> SPEND
            else -> SALARY
        }
    }

    // Writes the slider answers into the app's spends so every other screen uses them.
    fun applySpends() {
        QUESTIONS.forEachIndexed { i, q -> q.split.forEach { (cat, share) -> state.setSpend(cat, values[i] * share) } }
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        when (step) {
            ASK -> AskStep(
                onYes = { hasCard = true; step = PICK },
                onNo = { hasCard = false; state.clearOwned(); step = SPEND }
            )
            PICK -> PickStep(state, onBack = { step = ASK }, onNext = { step = SPEND })
            SPEND -> SpendStep(
                values = values,
                onChange = { i, v -> values = values.copyOf().also { it[i] = v } },
                onBack = { step = if (hasCard) PICK else ASK },
                onNext = { applySpends(); step = SALARY }
            )
            SALARY -> SalaryStep(
                text = salaryText,
                onText = { salaryText = it },
                onBack = { step = SPEND },
                onNext = { state.updateIncome(salaryText.toIntOrNull() ?: 0); step = RESULT }
            )
            else -> ResultStep(state, onBack = { step = SALARY }, onDone = { state.completeOnboarding() })
        }
    }
}

@Composable
private fun StepHeader(title: String, subtitle: String, step: Int) {
    Column {
        GradientHeader(title, subtitle)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { i ->
                Box(
                    Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp))
                        .background(if (i < step) Pal.Teal else MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
    }
}

@Composable
private fun BottomBar(primary: String, enabled: Boolean = true, onBack: (() -> Unit)?, onPrimary: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) OutlinedButton(onClick = onBack) { Text("Back") }
        Button(
            onClick = onPrimary,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = Pal.Teal)
        ) { Text(primary, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun AskStep(onYes: () -> Unit, onNo: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        GradientHeader("Welcome to CardWise", "Find the credit card that earns you the most. Four quick steps, all stored only on this phone.")
        Column(Modifier.weight(1f).padding(20.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("💳", fontSize = 56.sp)
            Text("Do you have a credit card?", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 12.dp))
            Text(
                "If you do, pick the ones you hold. If not, tell us how you spend and we will suggest cards.",
                fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )
            Button(onClick = onYes, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Pal.Teal)) {
                Text("Yes, I have one or more", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onNo, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("No, I don't have one yet") }
        }
    }
}

@Composable
private fun PickStep(state: AppState, onBack: () -> Unit, onNext: () -> Unit) {
    val sorted = remember { CardData.all.sortedWith(compareBy({ it.bank }, { it.name })) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query) {
        val terms = query.trim().lowercase().split(" ").filter { it.isNotEmpty() }
        sorted.filter { c -> val hay = "${c.name} ${c.bank} ${c.network} ${c.type.label}".lowercase(); terms.all { it in hay } }
    }
    Column(Modifier.fillMaxSize()) {
        StepHeader("Which cards do you have?", "Search and tick every card you hold. You can change this later in My cards.", 1)
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            label = { Text("Search by card, bank or network") },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Pal.Rose, focusedLabelColor = Pal.Rose, cursorColor = Pal.Rose),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(shown, key = { it.id }) { card ->
                val owned = card.id in state.ownedIds
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(if (owned) Pal.Teal.copy(alpha = 0.14f) else Color.Transparent)
                        .pressClick { state.toggleOwned(card.id) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (owned) Brush.linearGradient(listOf(Pal.Teal, Pal.Blue)) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                            .border(2.dp, if (owned) Color.Transparent else MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) { if (owned) Text("✓", color = Color.White, fontWeight = FontWeight.Bold) }
                    MiniCard(card)
                    Column(Modifier.weight(1f)) {
                        Text(card.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(card.bank, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (shown.isEmpty()) item { Text("No card matches that search. Try the bank name.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        val n = state.ownedIds.size
        BottomBar(if (n == 0) "Continue without picking" else "Continue with $n card${if (n == 1) "" else "s"}", onBack = onBack, onPrimary = onNext)
    }
}

@Composable
private fun SpendStep(values: FloatArray, onChange: (Int, Float) -> Unit, onBack: () -> Unit, onNext: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        StepHeader("What do you spend each month?", "Slide to your usual monthly amount. Leave a slider at zero if it does not apply.", 2)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(QUESTIONS.size, key = { it }) { i ->
                val q = QUESTIONS[i]
                val col = catColor(q.split[0].first)
                Elevated {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(q.emoji, fontSize = 22.sp)
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(q.label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(q.hint, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(inr(values[i].toDouble()), fontWeight = FontWeight.ExtraBold, color = col, fontSize = 16.sp)
                        }
                        Slider(
                            value = values[i],
                            onValueChange = { onChange(i, it) },
                            valueRange = 0f..q.max.toFloat(),
                            steps = q.max / q.step - 1,
                            colors = SliderDefaults.colors(thumbColor = col, activeTrackColor = col, inactiveTrackColor = col.copy(alpha = 0.2f))
                        )
                    }
                }
            }
        }
        val total = values.sum().toDouble()
        BottomBar("Next · total ${inr(total)} a month", onBack = onBack, onPrimary = onNext)
    }
}

@Composable
private fun SalaryStep(text: String, onText: (String) -> Unit, onBack: () -> Unit, onNext: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        StepHeader("What is your monthly salary?", "Banks set minimum income for each card, so we only suggest cards you can get.", 3)
        Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = { onText(it.filter { c -> c.isDigit() }.take(8)) },
                label = { Text("Monthly in-hand salary (₹)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Pal.Amber, focusedLabelColor = Pal.Amber, cursorColor = Pal.Amber),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(25000, 50000, 75000, 100000, 200000, 300000).forEach { v ->
                    ColorChip(inr(v.toDouble()), text == v.toString(), Pal.Amber) { onText(v.toString()) }
                }
            }
            Text("You can skip this. We will then show cards for every income level.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BottomBar(if (text.isEmpty()) "Skip and see my cards" else "Show my best card", onBack = onBack, onPrimary = onNext)
    }
}

@Composable
private fun ResultStep(state: AppState, onBack: () -> Unit, onDone: () -> Unit) {
    val spends = state.spends
    val income = state.income
    val picks = remember { Engine.filterAndSort(CardData.all, if (income > 0) income else null, null, false, SortMode.BEST_VALUE, spends).take(5) }
    val owned = remember { CardData.all.filter { it.id in state.ownedIds }.sortedByDescending { Engine.netAnnual(it, spends) } }
    val anySpend = spends.values.any { it > 0.0 }
    val top = picks.firstOrNull()
    Column(Modifier.fillMaxSize()) {
        StepHeader("Your best card", if (anySpend) "Based on your spends and salary, after annual fees." else "You did not enter spends, so these are the lowest-fee cards for your income.", 4)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (top != null) {
                item {
                    val net = Engine.netAnnual(top, spends)
                    HeroCard(top, top.name, if (anySpend) net else null, listOf(if (anySpend) "net value a year after the fee" else feeText(top)))
                }
            }
            if (owned.isNotEmpty()) {
                item { SectionTitle("Best of the cards you have", Pal.Green) }
                item {
                    val c = owned.first()
                    val net = Engine.netAnnual(c, spends)
                    CardRow(c, c.bestFor, (if (net < 0) "-" else "") + inr(kotlin.math.abs(net)), "net / year", onClick = {})
                }
            }
            item { SectionTitle("Top picks for you", Pal.Violet) }
            items(picks, key = { it.id }) { c ->
                val net = Engine.netAnnual(c, spends)
                CardRow(
                    card = c, subtitle = c.bestFor,
                    trailingTop = (if (net < 0) "-" else "") + inr(kotlin.math.abs(net)),
                    trailingBottom = "net / year",
                    badges = listOf(Badge(feeText(c)), Badge("Income ${incomeText(c.minMonthlyIncome)}", Pal.Blue)),
                    valueColor = if (net < 0) Pal.Rose else Pal.GoodText,
                    onClick = {}
                )
            }
            item { Text("Rates are estimates from public sources. Confirm on the bank's site before applying.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        BottomBar("Start using CardWise", onBack = onBack, onPrimary = onDone)
    }
}
