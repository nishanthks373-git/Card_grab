package com.cardwise.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card as M3Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardwise.app.data.Card
import java.text.NumberFormat
import java.util.Locale

private val inrFormat: NumberFormat = NumberFormat.getInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }

fun inr(v: Double): String = "₹" + inrFormat.format(v)

fun pctText(v: Double): String {
    val s = String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
    return "$s%"
}

fun incomeText(monthly: Int): String = when {
    monthly >= 100_000 -> "₹" + String.format(Locale.US, "%.1f", monthly / 100_000.0).removeSuffix(".0") + "L/mo"
    else -> "₹" + (monthly / 1000) + "K/mo"
}

fun feeText(card: Card): String =
    if (card.annualFee == 0) "Lifetime free"
    else "₹${inrFormat.format(card.annualFee)} + GST/yr"

fun waiverText(card: Card): String? =
    card.waiverSpend?.let { "Waived at ${inr(it.toDouble())} annual spend" }

val ScreenPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)

/** Side gutter for list items, so the gradient header can run edge to edge. */
@Composable
fun G(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), content = content)
}

/** Click with a quick squash-and-release animation. */
@Composable
fun Modifier.pressClick(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "press")
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

@Composable
fun GradientHeader(title: String, subtitle: String, actions: (@Composable RowScope.() -> Unit)? = null) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
            .background(Pal.headerBrush)
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.13f), radius = 85.dp.toPx(), center = Offset(size.width - 10.dp.toPx(), 0f))
                drawCircle(Color.White.copy(alpha = 0.08f), radius = 60.dp.toPx(), center = Offset(size.width - 90.dp.toPx(), size.height))
            }
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(title, color = Color.White, fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.88f), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            if (actions != null) Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
    }
}

@Composable
fun SectionTitle(text: String, color: Color = Pal.Teal, modifier: Modifier = Modifier) {
    Row(modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(5.dp).height(16.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Elevated(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    M3Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) { content() }
}

/** Filled when selected, tinted when not. Each chip carries its own colour. */
@Composable
fun ColorChip(text: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) color else color.copy(alpha = 0.12f), label = "chipbg")
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .pressClick(onClick)
            .clip(shape)
            .background(bg)
            .border(1.5.dp, if (selected) color else color.copy(alpha = 0.45f), shape)
            .padding(horizontal = 13.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            fontSize = 12.5.sp,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

data class Badge(val text: String, val color: Color? = null)

@Composable
fun Pill(badge: Badge) {
    val c = badge.color ?: Pal.Teal
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(c.copy(alpha = 0.16f))
            .border(1.dp, c.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 2.dp)
    ) { Text(badge.text, fontSize = 11.sp, fontWeight = FontWeight.Medium) }
}

/** Number that counts up from zero whenever [value] changes. */
@Composable
fun CountUp(value: Double, format: (Double) -> String, fontSize: Int = 18, color: Color = Color.Unspecified, fontWeight: FontWeight = FontWeight.Bold, modifier: Modifier = Modifier) {
    val p = remember(value) { Animatable(0f) }
    LaunchedEffect(value) { p.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    Text(format(value * p.value), fontSize = fontSize.sp, color = color, fontWeight = fontWeight, modifier = modifier)
}

/** Horizontal bar that grows to [fraction] of its width. */
@Composable
fun AnimBar(fraction: Float, c1: Color, c2: Color, modifier: Modifier = Modifier) {
    val f = remember(fraction) { Animatable(0f) }
    LaunchedEffect(fraction) { f.animateTo(fraction.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing)) }
    Box(
        modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f))
    ) {
        Box(
            Modifier
                .fillMaxWidth(f.value.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.horizontalGradient(listOf(c1, c2)))
        )
    }
}

/** Card thumbnail used in lists. */
@Composable
fun MiniCard(card: Card, width: androidx.compose.ui.unit.Dp = 52.dp) {
    Box(Modifier.width(width)) { CardVisual(card, size = CardSize.Mini) }
}

/** List row with a card-coloured tint, thumbnail, optional bar and an animated value. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun CardRow(
    card: Card,
    subtitle: String,
    trailingTop: String,
    trailingBottom: String?,
    badges: List<Badge> = emptyList(),
    bar: Float? = null,
    valueColor: Color = Pal.GoodText,
    count: Double? = null,
    onClick: () -> Unit
) {
    val (c1, c2) = toneColors(card.tone)
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .pressClick(onClick)
            .shadow(3.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .background(Brush.horizontalGradient(listOf(c1.copy(alpha = 0.20f), Color.Transparent)))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            MiniCard(card)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(card.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("${card.bank} · ${card.network}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(subtitle, fontSize = 13.sp)
                if (badges.isNotEmpty()) {
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) { badges.forEach { Pill(it) } }
                }
                if (bar != null) AnimBar(bar.coerceAtLeast(0.03f), c1, c2, Modifier.padding(top = 6.dp))
            }
            Column(horizontalAlignment = Alignment.End) {
                if (count != null) CountUp(count, { inr(it) }, 18, valueColor)
                else Text(trailingTop, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = valueColor)
                if (trailingBottom != null) Text(trailingBottom, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Big gradient result card. Uses the card's own colours, or the header gradient when [card] is null. */
@Composable
fun HeroCard(card: Card?, title: String, number: Double?, lines: List<String>) {
    val brush = if (card != null) toneColors(card.tone).let { Brush.linearGradient(listOf(it.first, it.second)) } else Pal.headerBrush
    val inf = rememberInfiniteTransition(label = "float")
    val bob by inf.animateFloat(0f, -6f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(brush)
            .drawBehind { drawCircle(Color.White.copy(alpha = 0.14f), radius = 75.dp.toPx(), center = Offset(size.width - 4.dp.toPx(), 0f)) }
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = Color.White, fontSize = 22.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold)
                if (number != null) CountUp(number, { inr(it) }, 30, Color.White, FontWeight.ExtraBold)
                lines.forEach { Text(it, color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp) }
            }
            if (card != null) {
                Box(Modifier.graphicsLayer { rotationZ = -9f + bob / 2f; translationY = bob }) { MiniCard(card, 96.dp) }
            }
        }
    }
}

/** Panel with a coloured top edge and heading, used on the detail screen. */
@Composable
fun ColorPanel(title: String, color: Color, content: @Composable ColumnScope.() -> Unit) {
    Elevated {
        Column(Modifier.background(Brush.verticalGradient(listOf(color.copy(alpha = 0.12f), Color.Transparent)))) {
            Box(Modifier.fillMaxWidth().height(4.dp).background(color))
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = color)
                content()
            }
        }
    }
}
