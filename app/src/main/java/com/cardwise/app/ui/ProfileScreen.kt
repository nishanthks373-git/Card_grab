package com.cardwise.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardwise.app.AppState
import com.cardwise.app.data.CardData
import com.cardwise.app.data.Category

@Composable
fun ProfileScreen(state: AppState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { GradientHeader("Your profile", "Used to rank cards and measure your wallet. Stored only on this phone.") }
        item {
            G {
                var text by remember { mutableStateOf(if (state.income > 0) state.income.toString() else "") }
                OutlinedTextField(
                    value = text,
                    onValueChange = { v ->
                        val clean = v.filter { it.isDigit() }.take(8)
                        text = clean
                        state.updateIncome(clean.toIntOrNull() ?: 0)
                    },
                    label = { Text("Monthly in-hand income (₹)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Pal.Amber, focusedLabelColor = Pal.Amber, cursorColor = Pal.Amber),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item { G { SectionTitle("Typical monthly spends (₹)", Pal.Amber) } }
        items(Category.values().toList(), key = { it.name }) { cat ->
            G {
                var text by remember(cat) { mutableStateOf((state.spends[cat] ?: 0.0).toLong().toString()) }
                val col = catColor(cat)
                OutlinedTextField(
                    value = text,
                    onValueChange = { v ->
                        val clean = v.filter { it.isDigit() }.take(7)
                        text = clean
                        state.setSpend(cat, clean.toDoubleOrNull() ?: 0.0)
                    },
                    label = { Text("${cat.emoji} ${cat.label}", color = col) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = col, focusedLabelColor = col, cursorColor = col, unfocusedBorderColor = col.copy(alpha = 0.45f)),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            G {
                OutlinedButton(onClick = { state.restartOnboarding() }, modifier = Modifier.fillMaxWidth()) { Text("Run the setup questions again") }
            }
        }
        item {
            G {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = { state.resetSpends() }) { Text("Clear all spends") }
                }
            }
        }
        item {
            G {
                Text(
                    "Read this: card data is compiled from public information as of ${CardData.DATA_AS_OF}. " +
                        "Reward points are converted to approximate rupee value, income limits are indicative, and banks change rates, caps and fees often. " +
                        "Always confirm on the issuer's website before applying. This app is a comparison aid, not financial advice.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
