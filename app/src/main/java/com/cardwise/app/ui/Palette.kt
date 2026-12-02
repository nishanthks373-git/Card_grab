package com.cardwise.app.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.cardwise.app.data.Category

/** Shared colours: one hue per tab, one per spend category, plus the header gradient. */
object Pal {
    val Teal = Color(0xFF0F766E)
    val Blue = Color(0xFF2563EB)
    val Violet = Color(0xFF7C3AED)
    val Rose = Color(0xFFE11D48)
    val Amber = Color(0xFFD97706)
    val Green = Color(0xFF10B981)
    val GoodText = Color(0xFF0B8F5F)
    val headerBrush: Brush get() = Brush.linearGradient(listOf(Teal, Blue, Violet))
    val tabColors = listOf(Teal, Blue, Violet, Rose, Amber)
}

fun catColor(cat: Category): Color = when (cat) {
    Category.AMAZON -> Color(0xFFF59E0B)
    Category.FLIPKART -> Color(0xFF2563EB)
    Category.MYNTRA -> Color(0xFFEC4899)
    Category.ONLINE_OTHER -> Color(0xFF6366F1)
    Category.SWIGGY -> Color(0xFFF97316)
    Category.FOOD_DELIVERY_OTHER -> Color(0xFFEF4444)
    Category.DINING -> Color(0xFFE11D48)
    Category.GROCERY -> Color(0xFF16A34A)
    Category.ENTERTAINMENT -> Color(0xFF9333EA)
    Category.TRAVEL -> Color(0xFF0284C7)
    Category.FUEL -> Color(0xFFCA8A04)
    Category.UTILITIES -> Color(0xFF0D9488)
    Category.TELECOM -> Color(0xFF0891B2)
    Category.UPI -> Color(0xFF059669)
    Category.INSURANCE -> Color(0xFF4F46E5)
    Category.RENT_EDU -> Color(0xFFA16207)
    Category.OFFLINE_OTHER -> Color(0xFF7C3AED)
}
