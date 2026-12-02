package com.cardwise.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardwise.app.data.Card

/** Gradient pair for each card tone. Cards are drawn in code, so no bank artwork or logos are used. */
fun toneColors(tone: String): Pair<Color, Color> = when (tone) {
    "navy" -> Color(0xFF0B2A5B) to Color(0xFF1D5FA8)
    "blue" -> Color(0xFF0B4AA2) to Color(0xFF3A8FE0)
    "maroon" -> Color(0xFF5A0F2A) to Color(0xFFB3263F)
    "orange" -> Color(0xFFB34700) to Color(0xFFFF9D3B)
    "wine" -> Color(0xFF4A1030) to Color(0xFF9B2C6F)
    "teal" -> Color(0xFF0B5C57) to Color(0xFF2BB5A6)
    "violet" -> Color(0xFF3B1A78) to Color(0xFF8A5CF0)
    "black" -> Color(0xFF0D0D10) to Color(0xFF3A3A44)
    "gold" -> Color(0xFF6B4A0C) to Color(0xFFE0B04A)
    "green" -> Color(0xFF0F5B2E) to Color(0xFF3DBB6B)
    "red" -> Color(0xFF8A0F14) to Color(0xFFEF4A45)
    "rose" -> Color(0xFF8A1A4A) to Color(0xFFF06C9B)
    "indigo" -> Color(0xFF1A237E) to Color(0xFF5C6BC0)
    else -> Color(0xFF2B3340) to Color(0xFF6B7A90)
}

enum class CardSize { Big, Half, Mini }

/** Credit card face. [CardSize.Half] is for two cards side by side, [CardSize.Mini] is a text-free thumbnail. */
@Composable
fun CardVisual(card: Card, modifier: Modifier = Modifier, size: CardSize = CardSize.Big) {
    val (c1, c2) = toneColors(card.tone)
    val corner = when (size) { CardSize.Big -> 22.dp; CardSize.Half -> 16.dp; CardSize.Mini -> 6.dp }
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(c1, c2)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = 0.12f), radius = this.size.width * 0.55f, center = Offset(this.size.width * 0.98f, this.size.height * 0.05f))
            drawCircle(Color.White.copy(alpha = 0.08f), radius = this.size.width * 0.42f, center = Offset(this.size.width * 0.10f, this.size.height * 1.08f))
            val mini = size == CardSize.Mini
            val cw = this.size.width * (if (mini) 0.22f else 0.14f)
            val ch = cw * 0.75f
            val top = Offset(this.size.width * (if (mini) 0.10f else 0.08f), this.size.height * (if (mini) 0.30f else 0.36f))
            drawRoundRect(Color(0xFFE6C36A), topLeft = top, size = Size(cw, ch), cornerRadius = CornerRadius(cw * 0.15f))
            drawLine(Color(0x55000000), Offset(top.x, top.y + ch / 2), Offset(top.x + cw, top.y + ch / 2), strokeWidth = this.size.width * 0.004f)
            drawLine(Color(0x55000000), Offset(top.x + cw / 2, top.y), Offset(top.x + cw / 2, top.y + ch), strokeWidth = this.size.width * 0.004f)
        }
        if (size != CardSize.Mini) {
            val half = size == CardSize.Half
            Column(
                Modifier.fillMaxSize().padding(if (half) 10.dp else 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Text(card.bank.uppercase(), color = Color.White.copy(alpha = 0.9f), fontSize = if (half) 8.sp else 11.sp, letterSpacing = if (half) 1.sp else 1.6.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (!half) Text(card.type.label.uppercase(), color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, letterSpacing = 1.2.sp)
                }
                Column {
                    Text("••••  ••••  ••••  4821", color = Color.White.copy(alpha = 0.85f), fontSize = if (half) 8.sp else 13.sp, letterSpacing = if (half) 1.sp else 2.sp, maxLines = 1)
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Text(card.name, color = Color.White, fontSize = if (half) 13.sp else 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, lineHeight = if (half) 15.sp else 21.sp, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 6.dp))
                        Text(card.network.substringBefore(" /").uppercase(), color = Color.White, fontSize = if (half) 9.sp else 13.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Black, maxLines = 1)
                    }
                }
            }
        }
    }
}
