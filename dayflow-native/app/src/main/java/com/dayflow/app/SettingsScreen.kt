package com.dayflow.app

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

@Composable
fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title.uppercase(), color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp, modifier = Modifier.padding(start = 6.dp, top = 14.dp)
    )
    Panel(content = content)
}

@Composable
fun SRow(label: String, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
fun SettingsScreen() {
    val d = Store.data
    val pr = d.prefs
    val p = pal
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }

    fun upd(f: (Prefs) -> Prefs) {
        Store.update { s -> s.copy(prefs = f(s.prefs)) }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        msg = if (ok) "Notifications are allowed." else "Notifications are blocked. Allow them in your phone's app settings."
    }

    fun setReminders(on: Boolean) {
        upd { it.copy(remOn = on) }
        if (on) {
            if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            Reminders.schedule(ctx, pr.remH, pr.remM)
        } else {
            Reminders.cancel(ctx)
        }
    }

    fun pickTime() {
        TimePickerDialog(
            ctx,
            { _, h, m ->
                upd { it.copy(remH = h, remM = m) }
                if (pr.remOn) Reminders.schedule(ctx, h, m)
            },
            pr.remH, pr.remM, pr.h24
        ).show()
    }

    val sw = SwitchDefaults.colors(
        checkedThumbColor = p.bg, checkedTrackColor = p.ink,
        uncheckedThumbColor = p.bg, uncheckedTrackColor = p.half, uncheckedBorderColor = p.half
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Head("Settings", "Make the app yours")

        Group("Appearance") {
            SRow("Theme") {
                Pill("System", pr.theme == 0) { upd { it.copy(theme = 0) } }
                Pill("Light", pr.theme == 1) { upd { it.copy(theme = 1) } }
                Pill("Dark", pr.theme == 2) { upd { it.copy(theme = 2) } }
            }
        }

        Group("General") {
            Field(pr.name, { v -> upd { it.copy(name = v) } }, "Your name (optional)", Modifier.fillMaxWidth())
            SRow("Time format") {
                Pill("12-hour", !pr.h24) { upd { it.copy(h24 = false) } }
                Pill("24-hour", pr.h24) { upd { it.copy(h24 = true) } }
            }
            SRow("Week starts on") {
                Pill("Sun", !pr.mon) { upd { it.copy(mon = false) } }
                Pill("Mon", pr.mon) { upd { it.copy(mon = true) } }
            }
            SRow("Daily quote") {
                Switch(checked = pr.quote, onCheckedChange = { v -> upd { it.copy(quote = v) } }, colors = sw)
            }
        }

        Group("Reminders") {
            SRow("Daily task reminder") {
                Switch(checked = pr.remOn, onCheckedChange = { v -> setReminders(v) }, colors = sw)
            }
            SRow("Remind me at") {
                Btn("%02d:%02d".format(pr.remH, pr.remM), filled = false) { pickTime() }
            }
            SRow("Test notification") {
                Btn("Send test", filled = false) {
                    if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    Reminders.show(ctx, Reminders.message() ?: "No tasks left. Nice work!")
                }
            }
            if (msg.isNotEmpty()) Text(msg, color = p.muted, fontSize = 13.sp)
        }

        Group("Your data") {
            Text("Everything is stored on this phone only.", color = p.muted, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Btn("Reset everything", filled = false) { confirm = true }
        }

        Text("Dayflow 1.0 (native)", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp, start = 6.dp))
        Spacer(Modifier.height(12.dp))
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = p.bg, titleContentColor = p.ink, textContentColor = p.ink,
            title = { Text("Reset everything?") },
            text = { Text("This deletes all tasks, habits, plans and counters on this phone.") },
            confirmButton = {
                TextButton(onClick = {
                    Reminders.cancel(ctx)
                    Store.reset()
                    confirm = false
                }) { Text("Reset", color = Red) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel", color = p.muted) } }
        )
    }
}
