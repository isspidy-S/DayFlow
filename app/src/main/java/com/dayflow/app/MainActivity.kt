package com.dayflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    val dark = when (d.prefs.theme) {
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
    DayflowTheme(dark) {
        val p = pal
        var tab by remember { mutableStateOf(0) }
        Scaffold(
            containerColor = p.bg,
            contentColor = p.ink,
            bottomBar = { NavBar(tab) { tab = it } }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    0 -> HomeScreen()
                    1 -> CalendarScreen()
                    2 -> HabitsScreen()
                    3 -> TimeScreen()
                    else -> SettingsScreen()
                }
            }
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
    NavigationBar(containerColor = p.bg, contentColor = p.ink) {
        items.forEachIndexed { i, item ->
            NavigationBarItem(
                selected = tab == i,
                onClick = { onTab(i) },
                icon = { Icon(item.second, contentDescription = item.first) },
                label = { Text(item.first, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = p.bg,
                    selectedTextColor = p.ink,
                    indicatorColor = p.ink,
                    unselectedIconColor = p.muted,
                    unselectedTextColor = p.muted
                )
            )
        }
    }
}
