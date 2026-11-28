package com.dayflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(applicationContext)
        Reminders.channel(applicationContext)
        setContent { App() }
    }
}

@Composable
fun App() {
    val d = Store.data
    val pr = d.prefs
    val dark = when (pr.theme) {
        2 -> true
        0 -> isSystemInDarkTheme()
        else -> false
    }
    val ctx = LocalContext.current
    LaunchedEffect(Unit) {
        while (true) {
            Timers.tick(ctx)
            delay(250)
        }
    }
    DayflowTheme(dark, pr.accent, pr.font, pr.size) {
        val p = pal
        var tab by remember { mutableStateOf(0) }
        var splash by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            delay(1100)
            splash = false
        }
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = p.bg,
                contentColor = p.ink,
                bottomBar = { NavBar(tab) { tab = it } }
            ) { pad ->
                Box(Modifier.padding(pad).fillMaxSize()) {
                    AnimatedContent(
                        targetState = tab,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (slideInHorizontally(tween(320)) { w -> dir * w / 6 } + fadeIn(tween(320))) togetherWith
                                (slideOutHorizontally(tween(220)) { w -> -dir * w / 6 } + fadeOut(tween(220)))
                        },
                        label = "tabs"
                    ) { t ->
                        when (t) {
                            0 -> HomeScreen()
                            1 -> CalendarScreen()
                            2 -> HabitsScreen()
                            3 -> TimeScreen()
                            else -> SettingsScreen()
                        }
                    }
                }
            }
            AnimatedVisibility(visible = splash, exit = fadeOut(tween(500))) { Splash() }
        }
    }
}

@Composable
fun Splash() {
    val p = pal
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val s by animateFloatAsState(if (go) 1f else 0.8f, tween(700), label = "splash")
    Box(Modifier.fillMaxSize().background(p.bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.scale(s)) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(p.accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = p.onAccent, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("Dayflow", fontSize = 26.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun NavBar(tab: Int, onTab: (Int) -> Unit) {
    val p = pal
    val items = listOf(
        "Home" to Icons.Filled.Home,
        "Calendar" to Icons.Filled.DateRange,
        "Habits" to Icons.Filled.CheckCircle,
        "Time" to Icons.Filled.PlayArrow,
        "Settings" to Icons.Filled.Settings
    )
    Surface(color = p.bg) {
        Column {
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
            BoxWithConstraints(Modifier.fillMaxWidth().height(68.dp)) {
                val slot = maxWidth / items.size
                val x by animateDpAsState(slot * tab, tween(380), label = "pill")
                Box(
                    Modifier
                        .offset(x = x + 6.dp, y = 10.dp)
                        .width(slot - 12.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.accent)
                )
                Row(Modifier.fillMaxSize()) {
                    items.forEachIndexed { i, item ->
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onTab(i) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                item.second, contentDescription = item.first,
                                tint = if (tab == i) p.onAccent else p.muted, modifier = Modifier.size(22.dp)
                            )
                            Text(
                                item.first, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                color = if (tab == i) p.onAccent else p.muted
                            )
                        }
                    }
                }
            }
        }
    }
}
