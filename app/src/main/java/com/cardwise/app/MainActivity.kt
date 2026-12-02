package com.cardwise.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.cardwise.app.data.CardData
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cardwise.app.ui.Pal
import com.cardwise.app.ui.BestCardScreen
import com.cardwise.app.ui.CompareScreen
import com.cardwise.app.ui.DetailScreen
import com.cardwise.app.ui.ExploreScreen
import com.cardwise.app.ui.ProfileScreen
import com.cardwise.app.ui.WalletScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CardData.init(applicationContext)
        val prefs = getSharedPreferences("cardwise", MODE_PRIVATE)
        setContent {
            CardWiseTheme {
                val state = remember { AppState(prefs) }
                App(state)
            }
        }
    }
}

@Composable
fun CardWiseTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFF5EEAD4), onPrimary = Color(0xFF00201C),
            background = Color(0xFF0D1426), onBackground = Color(0xFFE7EDFC),
            surface = Color(0xFF16203A), onSurface = Color(0xFFE7EDFC),
            surfaceVariant = Color(0xFF1C2A4C), onSurfaceVariant = Color(0xFF9EADCD),
            outlineVariant = Color(0xFF2D3D66), error = Color(0xFFFB7185),
            secondaryContainer = Color(0xFF1E3A8A), onSecondaryContainer = Color(0xFFDBEAFE)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF0F766E), onPrimary = Color.White,
            background = Color(0xFFF6F9FF), onBackground = Color(0xFF121A2B),
            surface = Color.White, onSurface = Color(0xFF121A2B),
            surfaceVariant = Color(0xFFEAF0FB), onSurfaceVariant = Color(0xFF54627C),
            outlineVariant = Color(0xFFD0DAEE), error = Color(0xFFD11A4A),
            secondaryContainer = Color(0xFFDBEAFE), onSecondaryContainer = Color(0xFF1E3A8A)
        )
    }
    MaterialTheme(colorScheme = colors) {
        Surface(modifier = Modifier.fillMaxSize().statusBarsPadding(), color = MaterialTheme.colorScheme.background) { content() }
    }
}

private data class Tab(val label: String, val icon: String)

private val TABS = listOf(
    Tab("Best card", "🎯"),
    Tab("Guide", "📊"),
    Tab("Compare", "⚖️"),
    Tab("My cards", "💳"),
    Tab("Profile", "👤")
)

@Composable
fun App(state: AppState) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    val detail = detailId?.let { CardData.byId[it] }

    if (!state.onboarded) {
        com.cardwise.app.ui.OnboardingScreen(state)
        return
    }

    if (detail != null) {
        BackHandler { detailId = null }
        DetailScreen(detail, state, onBack = { detailId = null }, onCompare = { state.setCompare(0, detail.id); detailId = null; tab = 2 })
    } else {
        Scaffold(
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    TABS.forEachIndexed { i, t ->
                        val tc = Pal.tabColors[i]
                        val selected = tab == i
                        val bounce by animateFloatAsState(if (selected) 1.2f else 1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium), label = "navbounce")
                        NavigationBarItem(
                            selected = selected,
                            onClick = { tab = i },
                            icon = { Text(t.icon, modifier = Modifier.graphicsLayer { scaleX = bounce; scaleY = bounce }) },
                            label = { Text(t.label, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = tc,
                                selectedTextColor = tc,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { inner ->
            Box(modifier = Modifier.padding(inner).fillMaxSize()) {
                val open: (com.cardwise.app.data.Card) -> Unit = { detailId = it.id }
                when (tab) {
                    0 -> BestCardScreen(state, open)
                    1 -> ExploreScreen(state, open)
                    2 -> CompareScreen(state, open)
                    3 -> WalletScreen(state, open)
                    else -> ProfileScreen(state)
                }
            }
        }
    }
}
